package com.example.gl

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES30
import android.opengl.Matrix
import android.view.TextureView
import com.example.model.ActionType
import com.example.model.CameraCueType
import com.example.model.CombatSnapshot
import com.example.model.CombatVfxEvent
import com.example.model.CombatVfxType
import com.example.model.FighterSkinId
import com.example.model.FighterSpec
import com.example.model.FighterState
import com.example.model.GraphicsQuality
import com.example.model.GraphicsQualityPolicy
import com.example.model.HitSparkEvent
import com.example.model.MatchPhase
import com.example.model.PlayerCustomization
import com.example.model.StageSpec
import com.example.model.VisualStyle
import com.example.model.applySkinAndVfx
import com.example.model.applyStageMood
import com.example.model.resolveMirrorP2Skin
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

sealed interface RenderSceneMode {
    data class MenuShowcase(val fighter: FighterSpec, val stage: StageSpec) : RenderSceneMode
    data class CharacterTurntable(
        val fighter: FighterSpec,
        val stage: StageSpec,
        val previewAction: ActionType = ActionType.IDLE,
        val previewFrame: Int = 0
    ) : RenderSceneMode
    data class LiveCombat(val snapshot: CombatSnapshot) : RenderSceneMode
}

data class ProjectedFloatingText(
    val id: Int,
    val normX: Float,
    val normY: Float,
    val label: String,
    val colorRgb: FloatArray,
    val scale: Float
)

class CombatGLSurfaceView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private val renderer: AetherRenderer
    private val glThread: GlTextureThread
    private var currentQuality = GraphicsQuality.HIGH
    private var isRenderActive = false

    var onProjectedFloatingText: ((ProjectedFloatingText) -> Unit)?
        get() = renderer.onProjectedFloatingText
        set(value) { renderer.onProjectedFloatingText = value }

    init {
        isOpaque = true
        renderer = AetherRenderer { projected ->
            post { renderer.onProjectedFloatingText?.invoke(projected) }
        }
        glThread = GlTextureThread(
            object : GlTextureThread.Callbacks {
                override fun onSurfaceCreated() = renderer.onSurfaceCreated()
                override fun onSurfaceChanged(width: Int, height: Int) = renderer.onSurfaceChanged(width, height)
                override fun onDrawFrame(): Boolean = renderer.onDrawFrame()
                override fun onRelease() = renderer.release()
                override fun onResetAfterContextLost() = renderer.resetAfterContextLost()
            }
        )
        surfaceTextureListener = this
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val st = surfaceTexture
        if (isAvailable && st != null && width > 0 && height > 0) {
            glThread.onSurfaceAvailable(st, width, height)
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        glThread.onSurfaceAvailable(surface, width, height)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        glThread.onSurfaceSizeChanged(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        return glThread.onSurfaceDestroyed(surface)
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    fun onResume() {
        glThread.onResume()
    }

    fun onPause() {
        glThread.onPause()
    }

    fun updateScene(mode: RenderSceneMode) {
        renderer.sceneMode = mode
    }

    fun updateQuality(quality: GraphicsQuality) {
        if (currentQuality == quality && renderer.quality == quality) return
        currentQuality = quality
        renderer.quality = quality
    }

    fun updateAltPalettes(palettes: Map<String, String>) {
        renderer.altPalettes = palettes
    }

    fun updatePhotoMode(photo: com.example.model.PhotoModeState) {
        renderer.photoMode = photo
    }

    fun updateVisualStyle(style: VisualStyle) {
        renderer.visualStyle = style
    }

    fun updateCustomization(customization: PlayerCustomization) {
        renderer.customization = customization
    }

    fun setRenderActive(active: Boolean) {
        if (isRenderActive == active) return
        isRenderActive = active
        glThread.setRenderActive(active)
    }

    fun enqueueHitSpark(event: HitSparkEvent) {
        renderer.pendingSparks.offer(event)
    }

    fun enqueueVfxEvent(event: CombatVfxEvent) {
        renderer.pendingVfx.offer(event)
    }

    fun releaseGl() {
        glThread.requestExitAndRelease()
    }
}

private const val OBSIDIAN_R = 0.027f
private const val OBSIDIAN_G = 0.035f
private const val OBSIDIAN_B = 0.059f
private const val SOFTWARE_RENDERER_MAX_DIM = 960
private const val SOFTWARE_RENDERER_MAX_SHADOW = 512

private class RenderTarget(
    val width: Int,
    val height: Int,
    withDepth: Boolean,
    tryHalfFloat: Boolean = true,
    checkStatus: Boolean = true
) {
    val fboId: Int
    val texId: Int
    val depthRboId: Int
    val isHalfFloat: Boolean
    val hdrEncodeScale: Float

    init {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        fboId = fbos[0]
        texId = texs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        if (tryHalfFloat) {
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA16F,
                width, height, 0, GLES30.GL_RGBA, GLES30.GL_HALF_FLOAT, null
            )
        } else {
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8,
                width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
            )
        }
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboId)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
            GLES30.GL_TEXTURE_2D, texId, 0
        )

        if (withDepth) {
            val rbos = IntArray(1)
            GLES30.glGenRenderbuffers(1, rbos, 0)
            depthRboId = rbos[0]
            GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, depthRboId)
            GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, width, height)
            GLES30.glFramebufferRenderbuffer(
                GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
                GLES30.GL_RENDERBUFFER, depthRboId
            )
        } else {
            depthRboId = 0
        }

        val halfFloatFallback = tryHalfFloat &&
            checkStatus &&
            GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE
        if (halfFloatFallback) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8,
                width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
            )
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glFramebufferTexture2D(
                GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
                GLES30.GL_TEXTURE_2D, texId, 0
            )
            isHalfFloat = false
        } else {
            isHalfFloat = tryHalfFloat
        }
        hdrEncodeScale = if (isHalfFloat) 1.0f else 0.5f

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    fun release() {
        GLES30.glDeleteTextures(1, intArrayOf(texId), 0)
        if (depthRboId != 0) GLES30.glDeleteRenderbuffers(1, intArrayOf(depthRboId), 0)
        GLES30.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
    }
}

private class ShadowMapTarget(val size: Int) {
    val fboId: Int
    val depthTexId: Int

    init {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        fboId = fbos[0]
        depthTexId = texs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, depthTexId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT16,
            size, size, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_SHORT, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_COMPARE_MODE, GLES30.GL_NONE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboId)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_TEXTURE_2D, depthTexId, 0
        )
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    fun release() {
        GLES30.glDeleteTextures(1, intArrayOf(depthTexId), 0)
        GLES30.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
    }
}

private class AetherRenderer(
    private val dispatchProjectedText: (ProjectedFloatingText) -> Unit
) {
    @Volatile var sceneMode: RenderSceneMode? = null
    @Volatile var quality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var visualStyle: VisualStyle = VisualStyle.PBR_REALISTIC
    @Volatile var customization: PlayerCustomization = PlayerCustomization()
    @Volatile var altPalettes: Map<String, String> = emptyMap()
    @Volatile var photoMode: com.example.model.PhotoModeState = com.example.model.PhotoModeState()
    @Volatile var onProjectedFloatingText: ((ProjectedFloatingText) -> Unit)? = null

    private val fighterTintCache = HashMap<String, FighterSpec>()
    private val stageMoodCache = HashMap<String, StageSpec>()
    private var lastTintCustomizationRef: PlayerCustomization? = null
    private var lastTintCustomizationKey = ""

    private fun ensureTintCacheFresh(c: PlayerCustomization) {
        val altKey = com.example.model.AltPaletteCatalog.encodeMap(altPalettes)
        val key = "${c.vfxHue.name}|${c.stageMood.name}|${PlayerCustomization.serializeFighterSkins(c.fighterSkins)}|$altKey"
        if (c === lastTintCustomizationRef && key == lastTintCustomizationKey) return
        lastTintCustomizationRef = c
        if (key != lastTintCustomizationKey) {
            lastTintCustomizationKey = key
            fighterTintCache.clear()
            stageMoodCache.clear()
        }
    }

    private fun tintedFighter(spec: FighterSpec, skinId: FighterSkinId, c: PlayerCustomization): FighterSpec {
        val altId = altPalettes[spec.id] ?: com.example.model.AltPaletteCatalog.DEFAULT_ID
        val cacheKey = "${spec.id}|${skinId.name}|$altId"
        return fighterTintCache.getOrPut(cacheKey) {
            val base = applySkinAndVfx(spec, skinId, c.vfxHue)
            if (altId == com.example.model.AltPaletteCatalog.DEFAULT_ID) {
                base
            } else {
                val pal = com.example.model.AltPaletteCatalog.byId(altId)
                base.copy(
                    primaryOutfitRgb = floatArrayOf(
                        (base.primaryOutfitRgb[0] * pal.primaryTintRgb[0]).coerceIn(0.05f, 1f),
                        (base.primaryOutfitRgb[1] * pal.primaryTintRgb[1]).coerceIn(0.05f, 1f),
                        (base.primaryOutfitRgb[2] * pal.primaryTintRgb[2]).coerceIn(0.05f, 1f)
                    ),
                    secondaryTrimRgb = floatArrayOf(
                        (base.secondaryTrimRgb[0] * pal.accentTintRgb[0]).coerceIn(0.05f, 1f),
                        (base.secondaryTrimRgb[1] * pal.accentTintRgb[1]).coerceIn(0.05f, 1f),
                        (base.secondaryTrimRgb[2] * pal.accentTintRgb[2]).coerceIn(0.05f, 1f)
                    )
                )
            }
        }
    }

    private fun tintedStage(stage: StageSpec, c: PlayerCustomization): StageSpec =
        stageMoodCache.getOrPut(stage.id) {
            applyStageMood(stage, c.stageMood)
        }

    val pendingSparks = ConcurrentLinkedQueue<HitSparkEvent>()
    val pendingVfx = ConcurrentLinkedQueue<CombatVfxEvent>()

    private var meshes: MeshLibrary? = null
    private var pbrShader: MainPbrShader? = null
    private var shadowShader: ShadowDepthShader? = null
    private var outlineShader: OutlineShader? = null
    private var debugBoxShader: DebugBoxShader? = null
    private var skyboxShader: SkyboxShader? = null
    private var particleShader: ParticleShader? = null
    private var bloomBlurShader: BloomBlurShader? = null
    private var bloomCompositeShader: BloomCompositeShader? = null
    private var fighterRenderer: FighterRenderer3D? = null
    private var arenaRenderer: ArenaRenderer3D? = null

    private var shadowTarget: ShadowMapTarget? = null
    private var sceneTarget: RenderTarget? = null
    private var emissiveTarget: RenderTarget? = null
    private var blurTargetA: RenderTarget? = null
    private var blurTargetB: RenderTarget? = null
    private var quarterBlurTargetA: RenderTarget? = null
    private var quarterBlurTargetB: RenderTarget? = null

    private var surfaceW = 1280
    private var surfaceH = 720
    private var initStage = 0
    private var isSoftwareRenderer = false
    private var supportsHalfFloatColor = false

    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val lightProjMat = FloatArray(16)
    private val lightViewMat = FloatArray(16)
    private val lightSpaceMat = FloatArray(16)
    private val scratchVec4 = FloatArray(4)
    private val scratchClipVec4 = FloatArray(4)
    private val scratchProj2 = FloatArray(2)
    private val queuedTextScratch = ArrayList<CombatVfxEvent>(4)
    private val exGoldRgb = floatArrayOf(1.0f, 0.85f, 0.25f)
    private val lowGuardRgb = floatArrayOf(1.0f, 0.32f, 0.12f)
    private val guardShatterRgb = floatArrayOf(1.0f, 0.25f, 0.15f)
    private val burstCyanRgb = floatArrayOf(0.25f, 0.92f, 1.0f)

    private var aspectRatio = 16f / 9f
    private var lastFrameNs = System.nanoTime()
    private var totalTimeSec = 0f

    private var camTargetX = 0f
    private var camTargetY = 1.25f
    private var camDistZ = 6.2f
    private var camPosY = 2.15f
    private var camAzimuthDeg = 0f
    private var camFovDeg = 44f
    private var camRollQuat = Quaternion.IDENTITY
    private val camUpScratch = FloatArray(3)
    private var lastRoundSeen = -1
    private var lastMatchFrameSeen = -1L

    private val pLight0Pos = FloatArray(3)
    private val pLight0Col = FloatArray(3)
    private val pLight1Pos = FloatArray(3)
    private val pLight1Col = FloatArray(3)
    private val sparkLightPos = FloatArray(3)
    private val sparkLightCol = FloatArray(3)
    private var sparkLightTimer = 0f
    private val sparkLightMaxSec = 0.22f

    fun onSurfaceCreated() {
        GLES30.glClearColor(OBSIDIAN_R, OBSIDIAN_G, OBSIDIAN_B, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        val rendererStr = GLES30.glGetString(GLES30.GL_RENDERER).orEmpty().lowercase()
        isSoftwareRenderer = "swiftshader" in rendererStr ||
            "llvmpipe" in rendererStr ||
            "softpipe" in rendererStr
        supportsHalfFloatColor = !isSoftwareRenderer && hasHalfFloatColorAttachmentSupport()

        Matrix.orthoM(lightProjMat, 0, -9.5f, 9.5f, -5.5f, 7.5f, 1.5f, 24f)
        Matrix.setLookAtM(lightViewMat, 0, 4.2f, 10.5f, 5.5f, 0f, 1.0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(lightSpaceMat, 0, lightProjMat, 0, lightViewMat, 0)
        initStage = 0
    }

    private fun hasHalfFloatColorAttachmentSupport(): Boolean {
        val countArr = IntArray(1)
        GLES30.glGetIntegerv(GLES30.GL_NUM_EXTENSIONS, countArr, 0)
        val count = countArr[0].coerceAtLeast(0)
        for (i in 0 until count) {
            val ext = GLES30.glGetStringi(GLES30.GL_EXTENSIONS, i).orEmpty()
            if (ext.equals("GL_EXT_color_buffer_float", ignoreCase = true) ||
                ext.equals("GL_EXT_color_buffer_half_float", ignoreCase = true)
            ) {
                return true
            }
        }
        return false
    }

    fun onSurfaceChanged(width: Int, height: Int) {
        surfaceW = width.coerceAtLeast(1)
        surfaceH = height.coerceAtLeast(1)
        aspectRatio = surfaceW.toFloat() / surfaceH.toFloat()
        Matrix.perspectiveM(projMat, 0, camFovDeg, aspectRatio, 0.25f, 90f)
    }

    private fun ensureRenderTargets() {
        val activeQuality = quality
        val scale = activeQuality.renderScale.coerceIn(0.5f, 1.0f)
        var targetW = (surfaceW * scale).toInt().coerceAtLeast(320)
        var targetH = (surfaceH * scale).toInt().coerceAtLeast(180)
        if (isSoftwareRenderer) {
            val longest = max(targetW, targetH)
            if (longest > SOFTWARE_RENDERER_MAX_DIM) {
                val factor = SOFTWARE_RENDERER_MAX_DIM.toFloat() / longest.toFloat()
                targetW = (targetW * factor).toInt().coerceAtLeast(320)
                targetH = (targetH * factor).toInt().coerceAtLeast(180)
            }
        }

        if (sceneTarget?.width != targetW || sceneTarget?.height != targetH) {
            releaseColorRenderTargets()
            val halfW = (targetW / 2).coerceAtLeast(64)
            val halfH = (targetH / 2).coerceAtLeast(64)
            val scene = RenderTarget(
                width = targetW,
                height = targetH,
                withDepth = true,
                tryHalfFloat = supportsHalfFloatColor,
                checkStatus = supportsHalfFloatColor
            )
            sceneTarget = scene
            emissiveTarget = RenderTarget(
                width = halfW,
                height = halfH,
                withDepth = false,
                tryHalfFloat = scene.isHalfFloat,
                checkStatus = false
            )
            blurTargetA = RenderTarget(
                width = halfW,
                height = halfH,
                withDepth = false,
                tryHalfFloat = scene.isHalfFloat,
                checkStatus = false
            )
            blurTargetB = RenderTarget(
                width = halfW,
                height = halfH,
                withDepth = false,
                tryHalfFloat = scene.isHalfFloat,
                checkStatus = false
            )
        }

        val policy = GraphicsQualityPolicy.resolve(activeQuality, isSoftwareRenderer)
        val sceneRef = sceneTarget
        if (policy.enableQuarterBloom && sceneRef != null) {
            val qW = (targetW / 4).coerceAtLeast(32)
            val qH = (targetH / 4).coerceAtLeast(32)
            if (quarterBlurTargetA?.width != qW || quarterBlurTargetA?.height != qH) {
                quarterBlurTargetA?.release()
                quarterBlurTargetB?.release()
                quarterBlurTargetA = RenderTarget(
                    width = qW,
                    height = qH,
                    withDepth = false,
                    tryHalfFloat = sceneRef.isHalfFloat,
                    checkStatus = false
                )
                quarterBlurTargetB = RenderTarget(
                    width = qW,
                    height = qH,
                    withDepth = false,
                    tryHalfFloat = sceneRef.isHalfFloat,
                    checkStatus = false
                )
            }
        } else if (quarterBlurTargetA != null || quarterBlurTargetB != null) {
            quarterBlurTargetA?.release()
            quarterBlurTargetB?.release()
            quarterBlurTargetA = null
            quarterBlurTargetB = null
        }

        val desiredShadowSize = if (isSoftwareRenderer) {
            activeQuality.shadowMapSize.coerceAtMost(SOFTWARE_RENDERER_MAX_SHADOW)
        } else {
            activeQuality.shadowMapSize
        }
        if (shadowTarget?.size != desiredShadowSize) {
            shadowTarget?.release()
            shadowTarget = ShadowMapTarget(desiredShadowSize)
        }
    }

    private fun releaseColorRenderTargets() {
        sceneTarget?.release()
        emissiveTarget?.release()
        blurTargetA?.release()
        blurTargetB?.release()
        quarterBlurTargetA?.release()
        quarterBlurTargetB?.release()
        sceneTarget = null
        emissiveTarget = null
        blurTargetA = null
        blurTargetB = null
        quarterBlurTargetA = null
        quarterBlurTargetB = null
    }

    private fun releaseRenderTargets() {
        shadowTarget?.release()
        shadowTarget = null
        releaseColorRenderTargets()
    }

    private fun clearBackbuffer() {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, surfaceW, surfaceH)
        GLES30.glClearColor(OBSIDIAN_R, OBSIDIAN_G, OBSIDIAN_B, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
    }

    /** Returns true while incremental startup compilation/allocation is still executing. */
    fun onDrawFrame(): Boolean {
        if (initStage < 7) {
            when (initStage) {
                0 -> Unit // Present an ObsidianVoid frame immediately before shader compilation
                1 -> meshes = MeshLibrary()
                2 -> pbrShader = MainPbrShader()
                3 -> {
                    skyboxShader = SkyboxShader()
                    shadowShader = ShadowDepthShader()
                }
                4 -> {
                    particleShader = ParticleShader()
                    bloomBlurShader = BloomBlurShader()
                    bloomCompositeShader = BloomCompositeShader()
                }
                5 -> {
                    val out = OutlineShader()
                    val dbg = DebugBoxShader()
                    outlineShader = out
                    debugBoxShader = dbg
                    val m = meshes
                    val pbr = pbrShader
                    val shd = shadowShader
                    val sky = skyboxShader
                    val part = particleShader
                    if (m != null && pbr != null && shd != null && sky != null && part != null) {
                        fighterRenderer = FighterRenderer3D(m, pbr, shd, out)
                        arenaRenderer = ArenaRenderer3D(m, pbr, sky, part, shd, dbg)
                    }
                }
                6 -> ensureRenderTargets()
            }
            clearBackbuffer()
            initStage++
            lastFrameNs = System.nanoTime()
            return true
        }

        val now = System.nanoTime()
        val dtSec = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        totalTimeSec += dtSec

        ensureRenderTargets()

        val arena = arenaRenderer ?: return false
        val fighters = fighterRenderer ?: return false
        val meshLib = meshes ?: return false
        val shdShader = shadowShader ?: return false
        val sceneFbo = sceneTarget ?: return false
        val emissiveFbo = emissiveTarget ?: return false
        val blurA = blurTargetA ?: return false
        val blurB = blurTargetB ?: return false
        val blurShader = bloomBlurShader ?: return false
        val compShader = bloomCompositeShader ?: return false
        val shadowFbo = shadowTarget ?: return false
        val policy = GraphicsQualityPolicy.resolve(quality, isSoftwareRenderer)

        val activeCust = customization
        ensureTintCacheFresh(activeCust)
        arena.colorblindPalette = activeCust.colorblindPalette
        val vfxOverrideRgb = activeCust.vfxHue.rgb

        if (sparkLightTimer > 0f) {
            sparkLightTimer = (sparkLightTimer - dtSec).coerceAtLeast(0f)
        }
        while (true) {
            val ev = pendingSparks.poll() ?: break
            val count = if (ev.isPerfectBlock) 18 else (9 + (ev.intensity * 9f).toInt())
            val sparkRgb = if (vfxOverrideRgb != null && !ev.isPerfectBlock) vfxOverrideRgb else ev.colorRgb
            arena.spawnHitSparks(ev.x, ev.y, ev.z, sparkRgb, count, 0.15f + ev.intensity * 0.14f)
            if (ev.isPerfectBlock || ev.intensity >= 0.68f) {
                val ringScale = if (ev.isPerfectBlock) 0.92f else (0.58f + ev.intensity * 0.46f)
                arena.spawnShockwave(ev.x, ev.y, ev.z, sparkRgb, ringScale)
            }
            sparkLightPos[0] = ev.x
            sparkLightPos[1] = ev.y
            sparkLightPos[2] = ev.z + 0.35f
            val boost = if (ev.isPerfectBlock) 2.25f else (1.20f + ev.intensity * 0.90f)
            sparkLightCol[0] = sparkRgb[0] * boost
            sparkLightCol[1] = sparkRgb[1] * boost
            sparkLightCol[2] = sparkRgb[2] * boost
            sparkLightTimer = sparkLightMaxSec
        }

        val mode = sceneMode
        if (mode == null) {
            clearBackbuffer()
            return false
        }
        val style = visualStyle
        var postFxPulse = 0f
        var motionBlurStrength = 0f
        var activeWeatherIntensity = 0.25f
        val colorGradeFilter = if (photoMode.enabled) {
            when (photoMode.filter) {
                com.example.model.PhotoColorFilter.RAW -> 0
                com.example.model.PhotoColorFilter.NOIR -> 1
                com.example.model.PhotoColorFilter.WARM_FILM -> 2
                com.example.model.PhotoColorFilter.CYBER_NEON -> 3
                com.example.model.PhotoColorFilter.COMIC_INK -> 4
            }
        } else {
            0
        }

        // Consume non-text 3D VFX queued by simulation
        queuedTextScratch.clear()
        while (true) {
            val vfx = pendingVfx.poll() ?: break
            when (vfx.type) {
                CombatVfxType.SHOCKWAVE_RING -> arena.spawnShockwave(vfx.x, vfx.y, vfx.z, vfx.colorRgb, vfx.scale)
                CombatVfxType.DUST_PUFF -> arena.spawnDustPuff(vfx.x, vfx.y, vfx.z, vfx.colorRgb, vfx.scale)
                CombatVfxType.FLOOR_CRACK -> arena.spawnFloorCrack(vfx.x, vfx.z, vfx.colorRgb, vfx.scale)
                CombatVfxType.FLOATING_TEXT -> queuedTextScratch.add(vfx)
            }
        }

        // PASS 0: Directional Shadow Map Depth Pass
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo.fboId)
        GLES30.glViewport(0, 0, shadowFbo.size, shadowFbo.size)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glColorMask(false, false, false, false)
        GLES30.glCullFace(GLES30.GL_FRONT)
        shdShader.use()

        val hdrScale = sceneFbo.hdrEncodeScale
        val previewState: FighterState? = when (mode) {
            is RenderSceneMode.MenuShowcase -> {
                val skin = activeCust.skinFor(mode.fighter.id)
                FighterState(fighter = tintedFighter(mode.fighter, skin, activeCust), x = 0f, facing = 1f)
            }
            is RenderSceneMode.CharacterTurntable -> {
                val skin = activeCust.skinFor(mode.fighter.id)
                FighterState(
                    fighter = tintedFighter(mode.fighter, skin, activeCust),
                    x = -0.35f,
                    facing = 1f,
                    action = mode.previewAction,
                    actionFrame = mode.previewFrame
                )
            }
            is RenderSceneMode.LiveCombat -> null
        }
        val tintedLiveSnap = if (mode is RenderSceneMode.LiveCombat) {
            val raw = mode.snapshot
            val p1Skin = activeCust.skinFor(raw.p1.fighter.id)
            val isMirror = raw.p1.fighter.id == raw.p2.fighter.id
            val p2Skin = resolveMirrorP2Skin(p1Skin, activeCust.skinFor(raw.p2.fighter.id), isMirror)
            raw.copy(
                p1 = raw.p1.copy(fighter = tintedFighter(raw.p1.fighter, p1Skin, activeCust)),
                p2 = raw.p2.copy(fighter = tintedFighter(raw.p2.fighter, p2Skin, activeCust)),
                stage = tintedStage(raw.stage, activeCust)
            )
        } else null
        val effectiveStageForMode: StageSpec? = when (mode) {
            is RenderSceneMode.MenuShowcase -> tintedStage(mode.stage, activeCust)
            is RenderSceneMode.CharacterTurntable -> tintedStage(mode.stage, activeCust)
            is RenderSceneMode.LiveCombat -> tintedLiveSnap?.stage
        }
        val previewSpinAngle = when (mode) {
            is RenderSceneMode.MenuShowcase -> totalTimeSec * 22f
            is RenderSceneMode.CharacterTurntable -> if (mode.previewAction == ActionType.IDLE) totalTimeSec * 36f else 62f
            is RenderSceneMode.LiveCombat -> 0f
        }

        when (mode) {
            is RenderSceneMode.MenuShowcase -> {
                lastRoundSeen = -1
                lastMatchFrameSeen = -1L
                arena.drawStageShadowCasters(effectiveStageForMode!!, lightSpaceMat, totalTimeSec)
                fighters.drawFighterShadow(previewState!!, lightSpaceMat, totalTimeSec, turntableAngle = previewSpinAngle)
            }
            is RenderSceneMode.CharacterTurntable -> {
                lastRoundSeen = -1
                lastMatchFrameSeen = -1L
                arena.drawStageShadowCasters(effectiveStageForMode!!, lightSpaceMat, totalTimeSec)
                fighters.drawFighterShadow(previewState!!, lightSpaceMat, totalTimeSec, turntableAngle = previewSpinAngle)
            }
            is RenderSceneMode.LiveCombat -> {
                val snap = tintedLiveSnap!!
                val isNewMatch = snap.frameTick < lastMatchFrameSeen
                val isNewRoundIntro = snap.roundNumber != lastRoundSeen && snap.phase == MatchPhase.INTRO
                if (isNewMatch || isNewRoundIntro) {
                    lastRoundSeen = snap.roundNumber
                    arena.clearTransientVfx()
                    sparkLightTimer = 0f
                }
                lastMatchFrameSeen = snap.frameTick
                arena.drawStageShadowCasters(snap.stage, lightSpaceMat, totalTimeSec)
                fighters.drawFighterShadow(snap.p1, lightSpaceMat, totalTimeSec)
                fighters.drawFighterShadow(snap.p2, lightSpaceMat, totalTimeSec)
            }
        }
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glColorMask(true, true, true, true)

        // PASS 1: Main 3D Scene -> Linear HDR sceneFbo
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo.fboId)
        GLES30.glViewport(0, 0, sceneFbo.width, sceneFbo.height)
        GLES30.glClearColor(0.002f, 0.003f, 0.006f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        var activeStage: StageSpec? = null
        var activeCamX = 0f
        var activeCamY = 2.1f
        var activeCamZ = 6.2f

        when (mode) {
            is RenderSceneMode.MenuShowcase -> {
                val stg = effectiveStageForMode!!
                activeStage = stg
                Matrix.perspectiveM(projMat, 0, 44f, aspectRatio, 0.25f, 90f)
                activeCamX = -1.25f + sin(totalTimeSec * 0.25f) * 1.45f
                activeCamY = 2.2f
                activeCamZ = 6.4f + cos(totalTimeSec * 0.2f) * 0.6f
                Matrix.setLookAtM(viewMat, 0, activeCamX, activeCamY, activeCamZ, -1.25f, 1.25f, -0.8f, 0f, 1f, 0f)
                Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

                arena.drawSkybox(stg, totalTimeSec, hdrScale, policy.lightShaftStrength)
                val state = previewState!!
                if (policy.enablePlanarReflections && stg.floorReflectivity > 0.45f) {
                    arena.bindStageLighting(
                        stg, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                        lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = false,
                        hdrEncodeScale = hdrScale,
                        shadowFilterMode = policy.shadowFilterMode,
                        groundAoStrength = policy.groundAoStrength,
                        rimBoostScale = policy.rimBoostScale
                    )
                    GLES30.glCullFace(GLES30.GL_FRONT)
                    fighters.drawFighter(
                        state, vpMat, totalTimeSec, isReflection = true,
                        alpha = 0.28f * policy.reflectionAlphaScale,
                        turntableAngle = previewSpinAngle
                    )
                    GLES30.glCullFace(GLES30.GL_BACK)
                }
                arena.bindStageLighting(
                    stg, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                    lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = true,
                    hdrEncodeScale = hdrScale,
                    shadowFilterMode = policy.shadowFilterMode,
                    groundAoStrength = policy.groundAoStrength,
                    rimBoostScale = policy.rimBoostScale
                )
                arena.drawStageFloorAndProps(
                    stg, vpMat, totalTimeSec,
                    floorAlpha = GraphicsQualityPolicy.computeFloorAlpha(stg.floorReflectivity, policy)
                )
                fighters.drawGroundContactShadow(
                    state, vpMat, turntableAngle = previewSpinAngle,
                    hdrEncodeScale = hdrScale, groundAoStrength = policy.groundAoStrength
                )
                fighters.drawFighter(state, vpMat, totalTimeSec, turntableAngle = previewSpinAngle)
                if (style == VisualStyle.CEL_ANIME) {
                    fighters.drawFighterOutline(
                        state, vpMat, totalTimeSec,
                        outlineWidth = GraphicsQualityPolicy.computeOutlineWidth(activeCamZ),
                        turntableAngle = previewSpinAngle,
                        hdrEncodeScale = hdrScale
                    )
                }
                arena.updateAndDrawParticles(
                    stg, vpMat,
                    viewMat[0], viewMat[4], viewMat[8],
                    viewMat[1], viewMat[5], viewMat[9],
                    dtSec, quality.particleScale, updatePhysics = true,
                    hdrEncodeScale = hdrScale, sparkStreakEnabled = policy.sparkStreakEnabled
                )
                arena.drawAtmosphericWeatherAndCloth(stg, vpMat, dtSec, totalTimeSec, weatherIntensity = 0.22f, updatePhysics = true)
            }

            is RenderSceneMode.CharacterTurntable -> {
                val stg = effectiveStageForMode!!
                val state = previewState!!
                activeStage = stg
                Matrix.perspectiveM(projMat, 0, 42f, aspectRatio, 0.25f, 90f)
                activeCamX = 0.6f
                activeCamY = 1.65f
                activeCamZ = 4.1f
                Matrix.setLookAtM(viewMat, 0, activeCamX, activeCamY, activeCamZ, 0.45f, 1.15f, 0f, 0f, 1f, 0f)
                Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

                val eRgb = state.fighter.energyRgb
                if (mode.previewAction != ActionType.IDLE) {
                    pLight0Pos[0] = -0.35f + sin(totalTimeSec * 9f) * 0.85f
                    pLight0Pos[1] = 1.45f
                    pLight0Pos[2] = 1.15f + cos(totalTimeSec * 9f) * 0.45f
                    pLight0Col[0] = eRgb[0] * 1.45f
                    pLight0Col[1] = eRgb[1] * 1.45f
                    pLight0Col[2] = eRgb[2] * 1.45f
                } else {
                    pLight0Pos[0] = -1.45f + sin(totalTimeSec * 0.9f) * 0.35f
                    pLight0Pos[1] = 1.85f
                    pLight0Pos[2] = 0.75f
                    pLight0Col[0] = eRgb[0] * 0.55f
                    pLight0Col[1] = eRgb[1] * 0.55f
                    pLight0Col[2] = eRgb[2] * 0.55f
                }

                arena.drawSkybox(stg, totalTimeSec, hdrScale, policy.lightShaftStrength)
                if (policy.enablePlanarReflections && stg.floorReflectivity > 0.45f) {
                    arena.bindStageLighting(
                        stg, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                        lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = false,
                        pointPos0 = pLight0Pos, pointCol0 = pLight0Col, hdrEncodeScale = hdrScale,
                        shadowFilterMode = policy.shadowFilterMode,
                        groundAoStrength = policy.groundAoStrength,
                        rimBoostScale = policy.rimBoostScale
                    )
                    GLES30.glCullFace(GLES30.GL_FRONT)
                    fighters.drawFighter(
                        state, vpMat, totalTimeSec, isReflection = true,
                        alpha = 0.28f * policy.reflectionAlphaScale,
                        turntableAngle = previewSpinAngle
                    )
                    GLES30.glCullFace(GLES30.GL_BACK)
                }
                arena.bindStageLighting(
                    stg, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                    lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = true,
                    pointPos0 = pLight0Pos, pointCol0 = pLight0Col, hdrEncodeScale = hdrScale,
                    shadowFilterMode = policy.shadowFilterMode,
                    groundAoStrength = policy.groundAoStrength,
                    rimBoostScale = policy.rimBoostScale
                )
                arena.drawStageFloorAndProps(
                    stg, vpMat, totalTimeSec,
                    floorAlpha = GraphicsQualityPolicy.computeFloorAlpha(stg.floorReflectivity, policy)
                )
                fighters.drawGroundContactShadow(
                    state, vpMat, turntableAngle = previewSpinAngle,
                    hdrEncodeScale = hdrScale, groundAoStrength = policy.groundAoStrength
                )
                fighters.drawFighter(state, vpMat, totalTimeSec, turntableAngle = previewSpinAngle)
                if (style == VisualStyle.CEL_ANIME) {
                    fighters.drawFighterOutline(
                        state, vpMat, totalTimeSec,
                        outlineWidth = GraphicsQualityPolicy.computeOutlineWidth(activeCamZ),
                        turntableAngle = previewSpinAngle,
                        hdrEncodeScale = hdrScale
                    )
                }
                if (mode.previewAction != ActionType.IDLE) {
                    arena.setShadowEnabled(false)
                    fighters.drawSlashRibbon(state, vpMat, isBloomPass = false, turntableAngle = previewSpinAngle)
                }
                arena.updateAndDrawParticles(
                    stg, vpMat,
                    viewMat[0], viewMat[4], viewMat[8],
                    viewMat[1], viewMat[5], viewMat[9],
                    dtSec, quality.particleScale, updatePhysics = true,
                    hdrEncodeScale = hdrScale, sparkStreakEnabled = policy.sparkStreakEnabled
                )
                arena.drawAtmosphericWeatherAndCloth(stg, vpMat, dtSec, totalTimeSec, weatherIntensity = 0.18f, updatePhysics = true)
            }

            is RenderSceneMode.LiveCombat -> {
                val snap = tintedLiveSnap!!
                activeStage = snap.stage
                postFxPulse = snap.postFxPulse
                activeWeatherIntensity = snap.weatherIntensity.coerceIn(0f, 1f)
                motionBlurStrength = if (!snap.isPaused && !photoMode.enabled && !isSoftwareRenderer) {
                    var mb = snap.postFxPulse * 0.26f
                    if (snap.rageArtCutIn.active || snap.ultimateCutInFrames > 0) mb = max(mb, 0.24f)
                    if (snap.driveCancelFlashFrames > 0) mb = max(mb, 0.20f)
                    if (snap.cameraCue == CameraCueType.GUARD_BREAK && snap.cameraCueFrames > 0) mb = max(mb, 0.16f)
                    mb.coerceIn(0f, 0.34f)
                } else {
                    0f
                }
                val p1 = snap.p1
                val p2 = snap.p2

                val midX = (p1.x + p2.x) * 0.5f
                val midY = max(p1.y, p2.y) * 0.45f + 1.18f
                val dist = abs(p1.x - p2.x)

                val desiredTargetX: Float
                val desiredTargetY: Float
                val desiredZ: Float
                val desiredCamY: Float
                val desiredAzimuth: Float
                val desiredFov: Float

                when {
                    snap.phase == MatchPhase.INTRO -> {
                        val t = snap.introProgress.coerceIn(0f, 1f)
                        val ease = t * t * (3f - 2f * t)
                        if (snap.introFlyInActive) {
                            desiredTargetX = midX + sin(t * kotlin.math.PI.toFloat()) * 0.9f
                            desiredTargetY = 1.40f - ease * 0.20f
                            desiredZ = 8.9f - ease * (8.9f - (4.9f + dist * 0.72f).coerceIn(5.0f, 8.6f))
                            desiredCamY = 3.15f - ease * 1.05f
                            desiredAzimuth = -44f * (1f - ease) + sin(t * kotlin.math.PI.toFloat()) * 10f
                            desiredFov = 50f - ease * 6f
                        } else {
                            desiredTargetX = midX
                            desiredTargetY = 1.25f
                            desiredZ = 7.6f - ease * (7.6f - (4.9f + dist * 0.72f).coerceIn(5.0f, 8.6f))
                            desiredCamY = 2.65f - ease * 0.55f
                            desiredAzimuth = -28f * (1f - ease)
                            desiredFov = 46f - ease * 2f
                        }
                    }
                    snap.cornerBreakFlashFrames > 10 -> {
                        desiredTargetX = midX
                        desiredTargetY = 1.20f
                        desiredZ = 4.25f
                        desiredCamY = 1.66f
                        desiredAzimuth = sin(totalTimeSec * 2.1f) * 26f
                        desiredFov = 38.5f
                    }
                    snap.cameraCue == CameraCueType.ULTIMATE_CUTIN || snap.ultimateCutInFrames > 0 -> {
                        val caster = if (snap.ultimateCasterIsP1) p1 else p2
                        desiredTargetX = caster.x
                        desiredTargetY = caster.y + 1.25f
                        desiredZ = 3.55f
                        desiredCamY = 1.72f
                        desiredAzimuth = if (snap.ultimateCasterIsP1) -24f else 24f
                        desiredFov = 38f
                    }
                    snap.cameraCue == CameraCueType.GRAB_THROW && snap.cameraCueFrames > 0 -> {
                        desiredTargetX = snap.cameraFocusX
                        desiredTargetY = 1.20f
                        desiredZ = 4.15f
                        desiredCamY = 1.75f
                        desiredAzimuth = 28f
                        desiredFov = 40f
                    }
                    snap.cameraCue == CameraCueType.GUARD_BREAK && snap.cameraCueFrames > 0 -> {
                        desiredTargetX = snap.cameraFocusX
                        desiredTargetY = 1.18f
                        desiredZ = 4.35f
                        desiredCamY = 1.68f
                        desiredAzimuth = -22f
                        desiredFov = 41f
                    }
                    snap.cameraCue == CameraCueType.KO_FINISH || snap.koSlowMoFrames > 0 ||
                        snap.phase == MatchPhase.ROUND_END || snap.phase == MatchPhase.MATCH_OVER -> {
                        val victor = when {
                            snap.koSlowMoFrames > 0 -> null
                            p1.action == ActionType.VICTORY -> p1
                            p2.action == ActionType.VICTORY -> p2
                            else -> null
                        }
                        if (victor != null) {
                            desiredTargetX = victor.x
                            desiredTargetY = 1.18f
                            desiredZ = 3.75f
                            desiredCamY = 1.48f
                            val baseAz = if (victor.facing > 0f) -18f else 18f
                            desiredAzimuth = baseAz + sin(totalTimeSec * 0.65f) * 14f
                            desiredFov = 37f
                        } else {
                            desiredTargetX = midX
                            desiredTargetY = 1.12f
                            val isKoSlowMo = snap.koSlowMoFrames > 0 || snap.lastHitSlowMoActive
                            desiredZ = if (isKoSlowMo) {
                                (3.25f + dist * 0.34f).coerceIn(3.15f, 5.6f)
                            } else {
                                (4.35f + dist * 0.48f).coerceIn(4.05f, 6.9f)
                            }
                            desiredCamY = if (isKoSlowMo) 1.44f else 1.82f
                            desiredAzimuth = sin(totalTimeSec * (if (isKoSlowMo) 1.65f else 0.9f)) * (if (isKoSlowMo) 38f else 24f)
                            desiredFov = if (isKoSlowMo) 33f else 40f
                        }
                    }
                    else -> {
                        desiredTargetX = midX
                        desiredTargetY = midY
                        desiredZ = (4.65f + dist * 0.72f).coerceIn(4.75f, 8.4f)
                        desiredCamY = 1.98f + (desiredZ - 4.75f) * 0.14f
                        desiredAzimuth = 0f
                        desiredFov = 43.5f - (snap.postFxPulse * 4.2f).coerceAtMost(4.6f)
                    }
                }

                val lerp = (dtSec * 8.5f).coerceIn(0.05f, 0.35f)
                camTargetX += (desiredTargetX - camTargetX) * lerp
                camTargetY += (desiredTargetY - camTargetY) * lerp
                camDistZ += (desiredZ - camDistZ) * lerp
                camPosY += (desiredCamY - camPosY) * lerp
                camAzimuthDeg += (desiredAzimuth - camAzimuthDeg) * (dtSec * 6.5f).coerceIn(0.05f, 0.30f)
                camFovDeg += (desiredFov - camFovDeg) * (dtSec * 6.5f).coerceIn(0.05f, 0.30f)

                Matrix.perspectiveM(projMat, 0, camFovDeg, aspectRatio, 0.25f, 90f)

                val isVerticalImpact = snap.cameraCue == CameraCueType.GUARD_BREAK || snap.cameraCue == CameraCueType.KO_FINISH
                val isSnapImpact = snap.calloutText == "COUNTER!" ||
                    snap.calloutText == "EX BURST!" ||
                    snap.calloutText == "WALL BOUNCE!" ||
                    snap.calloutText == "TECH!"
                val shakeScaleX = when {
                    isVerticalImpact -> 0.65f
                    isSnapImpact -> 1.28f
                    else -> 1.0f
                }
                val shakeScaleY = when {
                    isVerticalImpact -> 1.25f
                    isSnapImpact -> 0.55f
                    else -> 0.70f
                }
                val shakeX = if (snap.cameraShake > 0.01f) sin(totalTimeSec * 85f) * snap.cameraShake * shakeScaleX else 0f
                val shakeY = if (snap.cameraShake > 0.01f) cos(totalTimeSec * 97f) * snap.cameraShake * shakeScaleY else 0f
                val azRad = Math.toRadians(camAzimuthDeg.toDouble())
                activeCamX = camTargetX + sin(azRad).toFloat() * camDistZ + shakeX
                activeCamZ = cos(azRad).toFloat() * camDistZ
                activeCamY = camPosY + shakeY
                val targetRollRad = when {
                    snap.cameraCue == CameraCueType.ULTIMATE_CUTIN || snap.ultimateCutInFrames > 0 ->
                        if (snap.ultimateCasterIsP1) -0.052f else 0.052f
                    snap.cameraCue == CameraCueType.GUARD_BREAK && snap.cameraCueFrames > 0 -> 0.042f
                    snap.koSlowMoFrames > 0 -> -0.038f
                    else -> 0f
                } + (if (snap.cameraShake > 0.04f) sin(totalTimeSec * 72f) * snap.cameraShake * 0.08f else 0f)
                val targetRollQuat = Quaternion.fromAxisAngle(0f, 0f, 1f, targetRollRad)
                camRollQuat = camRollQuat.slerp(targetRollQuat, (dtSec * 10f).coerceIn(0.08f, 0.45f))
                camRollQuat.rotateVectorInto(0f, 1f, 0f, camUpScratch)
                val upX = camUpScratch[0]
                val upY = camUpScratch[1]
                val upZ = camUpScratch[2]

                val activePhoto = photoMode
                if (activePhoto.enabled) {
                    val yawRad = Math.toRadians(activePhoto.yawDeg.toDouble())
                    val pitchRad = Math.toRadians(activePhoto.pitchDeg.toDouble())
                    val orbitDist = ((4.8f + dist * 0.45f) * activePhoto.zoom).coerceIn(2.6f, 10.5f)
                    val targetY = 1.15f
                    activeCamX = midX + (kotlin.math.sin(yawRad) * kotlin.math.cos(pitchRad) * orbitDist).toFloat()
                    activeCamZ = (kotlin.math.cos(yawRad) * kotlin.math.cos(pitchRad) * orbitDist).toFloat()
                    activeCamY = (targetY + (kotlin.math.sin(pitchRad) * orbitDist).toFloat()).coerceIn(0.65f, 6.2f)
                    Matrix.perspectiveM(projMat, 0, 39f, aspectRatio, 0.25f, 90f)
                    Matrix.setLookAtM(
                        viewMat, 0,
                        activeCamX, activeCamY, activeCamZ,
                        midX, targetY, 0f,
                        0f, 1f, 0f
                    )
                } else {
                    Matrix.setLookAtM(
                        viewMat, 0,
                        activeCamX, activeCamY, activeCamZ,
                        camTargetX + shakeX * 0.4f, camTargetY + shakeY * 0.4f, 0f,
                        upX, upY, upZ
                    )
                }
                Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

                updateDynamicPointLights(snap)

                arena.drawSkybox(snap.stage, totalTimeSec, hdrScale, policy.lightShaftStrength, activeWeatherIntensity)
                if (policy.enablePlanarReflections && snap.stage.floorReflectivity > 0.45f) {
                    arena.bindStageLighting(
                        snap.stage, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                        lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = false,
                        pLight0Pos, pLight0Col, pLight1Pos, pLight1Col, hdrScale,
                        shadowFilterMode = policy.shadowFilterMode,
                        groundAoStrength = policy.groundAoStrength,
                        rimBoostScale = policy.rimBoostScale,
                        weatherIntensity = activeWeatherIntensity
                    )
                    GLES30.glCullFace(GLES30.GL_FRONT)
                    val reflAlpha = 0.27f * policy.reflectionAlphaScale
                    fighters.drawFighter(p1, vpMat, totalTimeSec, isReflection = true, alpha = reflAlpha)
                    fighters.drawFighter(p2, vpMat, totalTimeSec, isReflection = true, alpha = reflAlpha)
                    GLES30.glCullFace(GLES30.GL_BACK)
                }

                val destructionHeat = snap.stageDestructionLevel * 0.12f
                val weatherPulse = if (snap.lightningFlashFrames > 0) 0.65f else snap.weatherIntensity * 0.14f
                val overdriveBoost = if (snap.p1.overdriveActive || snap.p2.overdriveActive) 0.18f else 0f
                val tensionPulse = when {
                    snap.armorClashFlashFrames > 0 -> 1.64f
                    snap.cornerBreakFlashFrames > 0 -> 1.52f
                    snap.driveCancelFlashFrames > 0 -> 1.38f
                    snap.lastHitSlowMoActive -> 1.42f
                    snap.clutchZoneActive -> 1.18f + kotlin.math.sin(totalTimeSec * 7.5f) * 0.14f
                    snap.isFinalRound -> 1.14f + kotlin.math.sin(totalTimeSec * 3.2f) * 0.06f
                    else -> 1.0f
                } + destructionHeat + weatherPulse + overdriveBoost
                val liveRimBoost = policy.rimBoostScale * tensionPulse
                arena.bindStageLighting(
                    snap.stage, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                    lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = true,
                    pLight0Pos, pLight0Col, pLight1Pos, pLight1Col, hdrScale,
                    shadowFilterMode = policy.shadowFilterMode,
                    groundAoStrength = policy.groundAoStrength,
                    rimBoostScale = liveRimBoost,
                    weatherIntensity = activeWeatherIntensity
                )
                arena.drawStageFloorAndProps(
                    snap.stage, vpMat, totalTimeSec,
                    floorAlpha = GraphicsQualityPolicy.computeFloorAlpha(snap.stage.floorReflectivity, policy)
                )
                arena.drawBreakablePillarsAndDebris(snap.stage, snap.pillars, snap.debrisParticles, vpMat, totalTimeSec)
                arena.drawAtmosphericWeatherAndCloth(
                    snap.stage, vpMat, dtSec, totalTimeSec, activeWeatherIntensity,
                    updatePhysics = !snap.isPaused && !photoMode.enabled
                )
                arena.drawTransientVfx(vpMat, updatePhysics = !snap.isPaused && !photoMode.enabled, isBloomPass = false)
                fighters.drawGroundContactShadow(p1, vpMat, hdrEncodeScale = hdrScale, groundAoStrength = policy.groundAoStrength)
                fighters.drawGroundContactShadow(p2, vpMat, hdrEncodeScale = hdrScale, groundAoStrength = policy.groundAoStrength)
                fighters.drawFighterTrails(p1, vpMat, totalTimeSec)
                fighters.drawFighterTrails(p2, vpMat, totalTimeSec)
                fighters.drawFighter(p1, vpMat, totalTimeSec)
                fighters.drawFighter(p2, vpMat, totalTimeSec)

                if (style == VisualStyle.CEL_ANIME) {
                    val liveOutline = GraphicsQualityPolicy.computeOutlineWidth(camDistZ)
                    fighters.drawFighterOutline(p1, vpMat, totalTimeSec, outlineWidth = liveOutline, hdrEncodeScale = hdrScale)
                    fighters.drawFighterOutline(p2, vpMat, totalTimeSec, outlineWidth = liveOutline, hdrEncodeScale = hdrScale)
                }

                arena.setShadowEnabled(false)
                fighters.drawSlashRibbon(p1, vpMat, isBloomPass = false)
                fighters.drawSlashRibbon(p2, vpMat, isBloomPass = false)

                drawProjectiles(arena, meshLib, snap)
                arena.updateAndDrawParticles(
                    snap.stage, vpMat,
                    viewMat[0], viewMat[4], viewMat[8],
                    viewMat[1], viewMat[5], viewMat[9],
                    dtSec, quality.particleScale, updatePhysics = !snap.isPaused,
                    hdrEncodeScale = hdrScale, sparkStreakEnabled = policy.sparkStreakEnabled
                )

                // Project queued FLOATING_TEXT events using current frame's vpMat
                for (i in 0 until queuedTextScratch.size) {
                    val textVfx = queuedTextScratch[i]
                    if (projectWorldToScreen(textVfx.x, textVfx.y, textVfx.z, scratchProj2)) {
                        dispatchProjectedText(
                            ProjectedFloatingText(
                                id = textVfx.id,
                                normX = scratchProj2[0],
                                normY = scratchProj2[1],
                                label = textVfx.label,
                                colorRgb = textVfx.colorRgb,
                                scale = textVfx.scale
                            )
                        )
                    }
                }
            }
        }

        // PASS 2: Emissive Bloom Target
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, emissiveFbo.fboId)
        GLES30.glViewport(0, 0, emissiveFbo.width, emissiveFbo.height)
        GLES30.glClearColor(0f, 0f, 0f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)

        if (mode is RenderSceneMode.LiveCombat) {
            val snap = tintedLiveSnap!!
            arena.bindStageLighting(
                snap.stage, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = false,
                pLight0Pos, pLight0Col, pLight1Pos, pLight1Col, hdrScale,
                shadowFilterMode = policy.shadowFilterMode,
                groundAoStrength = policy.groundAoStrength,
                rimBoostScale = policy.rimBoostScale
            )
            arena.drawTransientVfx(vpMat, updatePhysics = false, isBloomPass = true)
            drawEmissiveRings(arena, meshLib, snap.p1)
            drawEmissiveRings(arena, meshLib, snap.p2)
            fighters.drawSlashRibbon(snap.p1, vpMat, isBloomPass = true)
            fighters.drawSlashRibbon(snap.p2, vpMat, isBloomPass = true)
            drawProjectiles(arena, meshLib, snap)
        } else if (mode is RenderSceneMode.CharacterTurntable && mode.previewAction != ActionType.IDLE && previewState != null) {
            arena.bindStageLighting(
                effectiveStageForMode ?: mode.stage, activeCamX, activeCamY, activeCamZ, totalTimeSec, style,
                lightSpaceMat, shadowFbo.depthTexId, shadowEnabled = false, hdrEncodeScale = hdrScale,
                shadowFilterMode = policy.shadowFilterMode,
                groundAoStrength = policy.groundAoStrength,
                rimBoostScale = policy.rimBoostScale
            )
            drawEmissiveRings(arena, meshLib, previewState)
            fighters.drawSlashRibbon(previewState, vpMat, isBloomPass = true, turntableAngle = previewSpinAngle)
        }
        arena.updateAndDrawParticles(
            activeStage, vpMat,
            viewMat[0], viewMat[4], viewMat[8],
            viewMat[1], viewMat[5], viewMat[9],
            dtSec, quality.particleScale, updatePhysics = false,
            hdrEncodeScale = hdrScale, sparkStreakEnabled = policy.sparkStreakEnabled
        )

        // PASS 3: 2-tier Gaussian blur (half-res tight halo + optional quarter-res wide halo)
        blurShader.use()
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glUniform1i(blurShader.uTexLoc, 0)

        val halfStep = 1.35f * policy.bloomSpreadScale
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, blurA.fboId)
        GLES30.glViewport(0, 0, blurA.width, blurA.height)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, emissiveFbo.texId)
        GLES30.glUniform2f(blurShader.uTexelStepLoc, halfStep / blurA.width, 0f)
        meshLib.fullscreenQuad.draw()

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, blurB.fboId)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, blurA.texId)
        GLES30.glUniform2f(blurShader.uTexelStepLoc, 0f, halfStep / blurB.height)
        meshLib.fullscreenQuad.draw()

        val qBlurA = quarterBlurTargetA
        val qBlurB = quarterBlurTargetB
        val hasQuarterBloom = policy.enableQuarterBloom && qBlurA != null && qBlurB != null
        if (hasQuarterBloom) {
            val wideStep = 1.95f * policy.bloomSpreadScale
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, qBlurA.fboId)
            GLES30.glViewport(0, 0, qBlurA.width, qBlurA.height)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, blurB.texId)
            GLES30.glUniform2f(blurShader.uTexelStepLoc, wideStep / qBlurA.width, 0f)
            meshLib.fullscreenQuad.draw()

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, qBlurB.fboId)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, qBlurA.texId)
            GLES30.glUniform2f(blurShader.uTexelStepLoc, 0f, wideStep / qBlurB.height)
            meshLib.fullscreenQuad.draw()
        }

        // PASS 4: Composite + FXAA + 2-tier Bloom + Split-Tone Grade + ACES Tone Map
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, surfaceW, surfaceH)
        compShader.use()

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneFbo.texId)
        GLES30.glUniform1i(compShader.uSceneTexLoc, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, blurB.texId)
        GLES30.glUniform1i(compShader.uBloomTexLoc, 1)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, if (hasQuarterBloom) qBlurB.texId else blurB.texId)
        GLES30.glUniform1i(compShader.uBloomWideTexLoc, 2)
        GLES30.glUniform1f(compShader.uWideBloomWeightLoc, if (hasQuarterBloom) 0.58f else 0f)

        GLES30.glUniform1f(compShader.uBloomStrengthLoc, 0.92f)
        GLES30.glUniform1i(compShader.uVisualStyleLoc, style.shaderIndex)
        GLES30.glUniform1f(compShader.uPostFxPulseLoc, postFxPulse)
        GLES30.glUniform1f(compShader.uHdrDecodeScaleLoc, 1.0f / hdrScale)
        GLES30.glUniform1i(compShader.uFxaaModeLoc, policy.fxaaMode)
        GLES30.glUniform2f(compShader.uInvResolutionLoc, 1f / sceneFbo.width, 1f / sceneFbo.height)
        GLES30.glUniform1f(compShader.uMotionBlurStrengthLoc, motionBlurStrength)
        GLES30.glUniform1i(compShader.uColorGradeFilterLoc, colorGradeFilter)
        meshLib.fullscreenQuad.draw()

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)

        // PASS 5: Training Mode Hitboxes
        if (mode is RenderSceneMode.LiveCombat && mode.snapshot.debugBoxes.isNotEmpty()) {
            arena.drawDebugCombatBoxes(mode.snapshot.debugBoxes, vpMat)
        }
        return false
    }

    private fun updateDynamicPointLights(snap: CombatSnapshot) {
        pLight0Col[0] = 0f; pLight0Col[1] = 0f; pLight0Col[2] = 0f
        pLight1Col[0] = 0f; pLight1Col[1] = 0f; pLight1Col[2] = 0f

        var slot = 0
        val sparkFresh = sparkLightTimer > sparkLightMaxSec * 0.35f
        if (sparkFresh) {
            val rawDecay = (sparkLightTimer / sparkLightMaxSec).coerceIn(0f, 1f)
            val decay = rawDecay * rawDecay
            pLight0Pos[0] = sparkLightPos[0]; pLight0Pos[1] = sparkLightPos[1]; pLight0Pos[2] = sparkLightPos[2]
            pLight0Col[0] = sparkLightCol[0] * decay
            pLight0Col[1] = sparkLightCol[1] * decay
            pLight0Col[2] = sparkLightCol[2] * decay
            slot++
        }
        for (proj in snap.projectiles) {
            if (slot == 0) {
                pLight0Pos[0] = proj.x; pLight0Pos[1] = proj.y; pLight0Pos[2] = proj.z
                val boost = if (proj.isEx) 1.55f else 1.15f
                pLight0Col[0] = proj.colorRgb[0] * boost
                pLight0Col[1] = proj.colorRgb[1] * boost
                pLight0Col[2] = proj.colorRgb[2] * boost
                slot++
            } else if (slot == 1) {
                pLight1Pos[0] = proj.x; pLight1Pos[1] = proj.y; pLight1Pos[2] = proj.z
                val boost = if (proj.isEx) 1.4f else 1.15f
                pLight1Col[0] = proj.colorRgb[0] * boost
                pLight1Col[1] = proj.colorRgb[1] * boost
                pLight1Col[2] = proj.colorRgb[2] * boost
                slot++
                break
            }
        }
        if (!sparkFresh && sparkLightTimer > 0f && slot < 2) {
            val rawDecay = (sparkLightTimer / sparkLightMaxSec).coerceIn(0f, 1f)
            val decay = rawDecay * rawDecay
            if (slot == 0) {
                pLight0Pos[0] = sparkLightPos[0]; pLight0Pos[1] = sparkLightPos[1]; pLight0Pos[2] = sparkLightPos[2]
                pLight0Col[0] = sparkLightCol[0] * decay
                pLight0Col[1] = sparkLightCol[1] * decay
                pLight0Col[2] = sparkLightCol[2] * decay
            } else {
                pLight1Pos[0] = sparkLightPos[0]; pLight1Pos[1] = sparkLightPos[1]; pLight1Pos[2] = sparkLightPos[2]
                pLight1Col[0] = sparkLightCol[0] * decay
                pLight1Col[1] = sparkLightCol[1] * decay
                pLight1Col[2] = sparkLightCol[2] * decay
            }
            slot++
        }
        fun addFighterGlow(f: FighterState) {
            if (slot >= 2) return
            val activeEnergy = f.auraPulse > 0.25f ||
                f.action == ActionType.EX_SPECIAL ||
                f.action == ActionType.AETHER_BURST ||
                f.action == ActionType.ULTIMATE ||
                f.perfectBlockFlashFrames > 0
            if (!activeEnergy) return
            val c = when (f.action) {
                ActionType.EX_SPECIAL -> exGoldRgb
                ActionType.AETHER_BURST -> burstCyanRgb
                else -> f.fighter.energyRgb
            }
            val boost = (f.auraPulse + if (f.action == ActionType.ULTIMATE || f.action == ActionType.AETHER_BURST) 1.4f else 0.7f).coerceAtMost(1.8f)
            if (slot == 0) {
                pLight0Pos[0] = f.x; pLight0Pos[1] = f.y + 1.2f; pLight0Pos[2] = f.z + 0.35f
                pLight0Col[0] = c[0] * boost; pLight0Col[1] = c[1] * boost; pLight0Col[2] = c[2] * boost
            } else {
                pLight1Pos[0] = f.x; pLight1Pos[1] = f.y + 1.2f; pLight1Pos[2] = f.z + 0.35f
                pLight1Col[0] = c[0] * boost; pLight1Col[1] = c[1] * boost; pLight1Col[2] = c[2] * boost
            }
            slot++
        }
        addFighterGlow(snap.p1)
        addFighterGlow(snap.p2)
    }

    private fun projectWorldToScreen(x: Float, y: Float, z: Float, out: FloatArray): Boolean {
        val v = scratchVec4
        v[0] = x; v[1] = y; v[2] = z; v[3] = 1f
        val res = scratchClipVec4
        Matrix.multiplyMV(res, 0, vpMat, 0, v, 0)
        val w = res[3]
        if (w <= 0.05f) return false
        val ndcX = res[0] / w
        val ndcY = res[1] / w
        out[0] = (ndcX * 0.5f + 0.5f).coerceIn(0.08f, 0.92f)
        out[1] = (0.5f - ndcY * 0.5f).coerceIn(0.12f, 0.84f)
        return true
    }

    private fun drawProjectiles(arena: ArenaRenderer3D, meshLib: MeshLibrary, snap: CombatSnapshot) {
        for (proj in snap.projectiles) {
            val scaleX = if (proj.isBeam) 1.35f else proj.radius * 2.1f
            val scaleY = if (proj.isBeam) 0.26f else proj.radius * 2.1f
            val scaleZ = if (proj.isBeam) 0.26f else proj.radius * 2.1f
            val rotZ = if (proj.isBeam) {
                90f
            } else if (abs(proj.vy) > 0.01f) {
                Math.toDegrees(atan2(proj.vy.toDouble(), proj.vx.toDouble())).toFloat()
            } else {
                totalTimeSec * 240f
            }
            arena.drawMesh(
                mesh = if (proj.isBeam) meshLib.cylinder else meshLib.sphere,
                tx = proj.x, ty = proj.y, tz = proj.z,
                rx = 0f, ry = 0f, rz = rotZ,
                sx = scaleX, sy = scaleY, sz = scaleZ,
                vp = vpMat,
                baseColor = proj.colorRgb,
                secondaryColor = proj.colorRgb,
                emissiveColor = proj.colorRgb,
                emissiveStrength = if (proj.isEx) 2.8f else 2.4f,
                metalness = 0.2f,
                roughness = 0.1f,
                patternType = 4,
                alpha = 0.92f
            )
        }
    }

    private fun drawEmissiveRings(arena: ArenaRenderer3D, meshLib: MeshLibrary, state: FighterState) {
        val energy = state.fighter.energyRgb
        val sy = state.fighter.bodyScale[1]
        if (state.action == ActionType.BLOCK) {
            val lowGuard = state.guardMeter < 35f
            val shieldColor = if (lowGuard) lowGuardRgb else energy
            arena.drawMesh(
                meshLib.ring,
                state.x + state.facing * 0.58f, state.y + 1.15f * sy, state.z,
                0f, 90f, totalTimeSec * 120f,
                0.62f, 0.62f, 0.62f,
                vpMat, shieldColor, shieldColor, shieldColor,
                if (state.perfectBlockFlashFrames > 0) 2.5f else 1.4f,
                0.1f, 0.2f, 4, 0.85f
            )
        } else if (state.action == ActionType.GUARD_BREAK) {
            val expand = 0.85f + (state.actionFrame / 72f) * 0.45f
            arena.drawMesh(
                meshLib.ring,
                state.x, state.y + 1.08f * sy, state.z,
                18f, totalTimeSec * 240f, 24f,
                expand, 0.35f, expand,
                vpMat, guardShatterRgb, guardShatterRgb, guardShatterRgb,
                2.0f, 0.1f, 0.2f, 4, 0.72f
            )
        } else if (state.action == ActionType.AETHER_BURST) {
            val progress = (state.actionFrame / ActionType.AETHER_BURST.totalFrames.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val expand = 0.75f + progress * 1.95f
            val ringAlpha = (1f - progress * 0.7f).coerceIn(0.2f, 0.92f)
            arena.drawMesh(
                meshLib.ring,
                state.x, state.y + 1.05f * sy, state.z,
                0f, totalTimeSec * 280f, 0f,
                expand, 0.42f, expand,
                vpMat, burstCyanRgb, burstCyanRgb, burstCyanRgb,
                2.6f, 0.1f, 0.2f, 4, ringAlpha
            )
        } else if (state.isUltimateReady || state.action == ActionType.ULTIMATE || state.action == ActionType.EX_SPECIAL) {
            val ringCol = if (state.action == ActionType.EX_SPECIAL) exGoldRgb else energy
            val pulseScale = 0.95f + 0.12f * sin(totalTimeSec * 6f)
            arena.drawMesh(
                meshLib.ring,
                state.x, state.y + 0.08f, state.z,
                0f, totalTimeSec * 90f, 0f,
                pulseScale, 0.45f, pulseScale,
                vpMat, ringCol, ringCol, ringCol,
                if (state.action == ActionType.ULTIMATE || state.action == ActionType.EX_SPECIAL) 2.3f else 1.1f,
                0.2f, 0.2f, 4, 0.85f
            )
        }
    }

    fun release() {
        releaseRenderTargets()
        arenaRenderer?.release()
        meshes?.release()
        pbrShader?.release()
        shadowShader?.release()
        outlineShader?.release()
        debugBoxShader?.release()
        skyboxShader?.release()
        particleShader?.release()
        bloomBlurShader?.release()
        bloomCompositeShader?.release()
        arenaRenderer = null
        fighterRenderer = null
        meshes = null
        pbrShader = null
        shadowShader = null
        outlineShader = null
        debugBoxShader = null
        skyboxShader = null
        particleShader = null
        bloomBlurShader = null
        bloomCompositeShader = null
        initStage = 0
    }

    fun resetAfterContextLost() {
        shadowTarget = null
        sceneTarget = null
        emissiveTarget = null
        blurTargetA = null
        blurTargetB = null
        quarterBlurTargetA = null
        quarterBlurTargetB = null
        arenaRenderer = null
        fighterRenderer = null
        meshes = null
        pbrShader = null
        shadowShader = null
        outlineShader = null
        debugBoxShader = null
        skyboxShader = null
        particleShader = null
        bloomBlurShader = null
        bloomCompositeShader = null
        initStage = 0
    }
}
