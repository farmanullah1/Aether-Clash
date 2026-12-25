package com.example.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.AmbientParticleType
import com.example.model.ColorblindPaletteId
import com.example.model.CombatBox
import com.example.model.CombatBoxKind
import com.example.model.StageSpec
import com.example.model.StageThemeType
import com.example.model.VisualStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class ArenaRenderer3D(
    private val meshes: MeshLibrary,
    private val pbrShader: MainPbrShader,
    private val skyboxShader: SkyboxShader,
    private val particleShader: ParticleShader,
    private val shadowShader: ShadowDepthShader,
    private val debugBoxShader: DebugBoxShader
) {
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val normalMat = FloatArray(9)

    @Volatile
    var colorblindPalette: ColorblindPaletteId = ColorblindPaletteId.STANDARD

    // Object pool for ambient stage particles + hit sparks & dust puffs
    private val maxAmbient = 140
    private val px = FloatArray(maxAmbient)
    private val py = FloatArray(maxAmbient)
    private val pz = FloatArray(maxAmbient)
    private val pvx = FloatArray(maxAmbient)
    private val pvy = FloatArray(maxAmbient)
    private val pvz = FloatArray(maxAmbient)
    private var currentStageId: String = ""

    private val sparkCount = 72
    private val sx = FloatArray(sparkCount)
    private val sy = FloatArray(sparkCount)
    private val sz = FloatArray(sparkCount)
    private val svx = FloatArray(sparkCount)
    private val svy = FloatArray(sparkCount)
    private val svz = FloatArray(sparkCount)
    private val sLife = FloatArray(sparkCount)
    private val sMaxLife = FloatArray(sparkCount)
    private val sSize = FloatArray(sparkCount)
    private val sIsStreak = BooleanArray(sparkCount)
    private val sColor = Array(sparkCount) { floatArrayOf(1f, 0.8f, 0.2f) }
    private var sparkCursor = 0

    // Shockwave rings pool
    private val maxShockwaves = 12
    private val swX = FloatArray(maxShockwaves)
    private val swY = FloatArray(maxShockwaves)
    private val swZ = FloatArray(maxShockwaves)
    private val swScale = FloatArray(maxShockwaves)
    private val swLife = FloatArray(maxShockwaves)
    private val swMaxLife = FloatArray(maxShockwaves)
    private val swColor = Array(maxShockwaves) { floatArrayOf(1f, 1f, 1f) }
    private var swCursor = 0

    // Floor cracks / fissure decal pool
    private val maxCracks = 10
    private val crX = FloatArray(maxCracks)
    private val crZ = FloatArray(maxCracks)
    private val crRot = FloatArray(maxCracks)
    private val crScale = FloatArray(maxCracks)
    private val crLife = FloatArray(maxCracks)
    private val crColor = Array(maxCracks) { floatArrayOf(1f, 0.45f, 0.1f) }
    private var crCursor = 0

    // Single pre-allocated instanced buffer: 10 floats per instance (x, y, z, scale, r, g, b, alpha, dirX, dirY)
    private val instanceStrideFloats = 10
    private val maxTotalParticles = maxAmbient + sparkCount
    private val instanceData = FloatArray(maxTotalParticles * instanceStrideFloats)
    private val instanceBuf: FloatBuffer = ByteBuffer.allocateDirect(instanceData.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val particleVao: Int
    private val quadVbo: Int
    private val instanceVbo: Int

    init {
        val quadData = floatArrayOf(
            -1f, -1f,
             1f, -1f,
             1f,  1f,
            -1f, -1f,
             1f,  1f,
            -1f,  1f
        )
        val quadBuf = ByteBuffer.allocateDirect(quadData.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(quadData)
        quadBuf.position(0)

        val vaos = IntArray(1)
        val vbos = IntArray(2)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(2, vbos, 0)
        particleVao = vaos[0]
        quadVbo = vbos[0]
        instanceVbo = vbos[1]

        GLES30.glBindVertexArray(particleVao)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quadData.size * 4, quadBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glVertexAttribDivisor(0, 0)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instanceVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, instanceData.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
        val stride = instanceStrideFloats * 4
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glVertexAttribDivisor(1, 1)

        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 4 * 4)
        GLES30.glVertexAttribDivisor(2, 1)

        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, stride, 8 * 4)
        GLES30.glVertexAttribDivisor(3, 1)

        GLES30.glBindVertexArray(0)
    }

    fun spawnHitSparks(x: Float, y: Float, z: Float, rgb: FloatArray, count: Int, speed: Float) {
        val n = count.coerceIn(4, 18)
        for (i in 0 until n) {
            val idx = sparkCursor
            sparkCursor = (sparkCursor + 1) % sparkCount
            val angle = Random.nextFloat() * 6.283f
            val mag = (0.4f + Random.nextFloat() * 0.8f) * speed
            sx[idx] = x
            sy[idx] = y
            sz[idx] = z + (Random.nextFloat() - 0.5f) * 0.35f
            svx[idx] = cos(angle) * mag
            svy[idx] = sin(angle) * mag + 0.04f
            svz[idx] = (Random.nextFloat() - 0.5f) * 0.05f
            sMaxLife[idx] = 14f + Random.nextFloat() * 14f
            sLife[idx] = sMaxLife[idx]
            val isHotCore = i == 0 || i == 1
            sSize[idx] = if (isHotCore) 3.2f else 1.7f
            sIsStreak[idx] = true
            sColor[idx][0] = if (isHotCore) 1f else rgb[0]
            sColor[idx][1] = if (isHotCore) 0.96f else rgb[1]
            sColor[idx][2] = if (isHotCore) 0.86f else rgb[2]
        }
    }

    fun spawnDustPuff(x: Float, y: Float, z: Float, rgb: FloatArray, scale: Float) {
        val n = 10
        for (i in 0 until n) {
            val idx = sparkCursor
            sparkCursor = (sparkCursor + 1) % sparkCount
            val angle = (i.toFloat() / n) * 6.283f + Random.nextFloat() * 0.3f
            val mag = (0.04f + Random.nextFloat() * 0.07f) * scale
            sx[idx] = x + cos(angle) * 0.14f
            sy[idx] = y.coerceAtLeast(0.05f)
            sz[idx] = z + sin(angle) * 0.14f
            svx[idx] = cos(angle) * mag
            svy[idx] = 0.015f + Random.nextFloat() * 0.025f
            svz[idx] = sin(angle) * mag * 0.7f
            sMaxLife[idx] = 18f + Random.nextFloat() * 8f
            sLife[idx] = sMaxLife[idx]
            sSize[idx] = 2.4f * scale
            sIsStreak[idx] = false
            sColor[idx][0] = (rgb[0] * 0.5f + 0.45f).coerceAtMost(1f)
            sColor[idx][1] = (rgb[1] * 0.5f + 0.45f).coerceAtMost(1f)
            sColor[idx][2] = (rgb[2] * 0.5f + 0.45f).coerceAtMost(1f)
        }
    }

    fun spawnShockwave(x: Float, y: Float, z: Float, rgb: FloatArray, scale: Float) {
        val idx = swCursor
        swCursor = (swCursor + 1) % maxShockwaves
        swX[idx] = x
        swY[idx] = y
        swZ[idx] = z
        swScale[idx] = scale
        swMaxLife[idx] = 18f
        swLife[idx] = 18f
        swColor[idx][0] = rgb[0]
        swColor[idx][1] = rgb[1]
        swColor[idx][2] = rgb[2]
    }

    fun spawnFloorCrack(x: Float, z: Float, rgb: FloatArray, scale: Float) {
        val idx = crCursor
        crCursor = (crCursor + 1) % maxCracks
        crX[idx] = x
        crZ[idx] = z
        crRot[idx] = Random.nextFloat() * 360f
        crScale[idx] = scale
        crLife[idx] = 340f
        crColor[idx][0] = rgb[0]
        crColor[idx][1] = rgb[1]
        crColor[idx][2] = rgb[2]
    }

    fun clearTransientVfx() {
        for (i in 0 until maxShockwaves) swLife[i] = 0f
        for (i in 0 until maxCracks) crLife[i] = 0f
        for (i in 0 until sparkCount) sLife[i] = 0f
    }

    fun drawSkybox(
        stage: StageSpec,
        timeSec: Float,
        hdrEncodeScale: Float = 1f,
        lightShaftStrength: Float = 1f
    ) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        skyboxShader.use()
        GLES30.glUniform3f(skyboxShader.uTopColorLoc, stage.skyTopRgb[0], stage.skyTopRgb[1], stage.skyTopRgb[2])
        GLES30.glUniform3f(skyboxShader.uBottomColorLoc, stage.skyBottomRgb[0], stage.skyBottomRgb[1], stage.skyBottomRgb[2])
        GLES30.glUniform3f(skyboxShader.uRimColorLoc, stage.rimLightRgb[0], stage.rimLightRgb[1], stage.rimLightRgb[2])
        GLES30.glUniform1f(skyboxShader.uTimeLoc, timeSec)
        val mode = when (stage.themeType) {
            StageThemeType.ARCTIC_BASE -> 1
            StageThemeType.SPACE_STATION, StageThemeType.FINAL_THRONE -> 2
            StageThemeType.SKY_DOJO, StageThemeType.DESERT_RUINS, StageThemeType.ANCIENT_TEMPLE -> 3
            else -> 0
        }
        GLES30.glUniform1i(skyboxShader.uThemeModeLoc, mode)
        GLES30.glUniform1f(skyboxShader.uHdrEncodeScaleLoc, hdrEncodeScale)
        GLES30.glUniform1f(skyboxShader.uLightShaftStrengthLoc, lightShaftStrength)
        meshes.fullscreenQuad.draw()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    fun bindStageLighting(
        stage: StageSpec,
        camX: Float, camY: Float, camZ: Float,
        timeSec: Float,
        visualStyle: VisualStyle,
        lightSpaceMatrix: FloatArray,
        shadowMapTexId: Int,
        shadowEnabled: Boolean,
        pointPos0: FloatArray? = null,
        pointCol0: FloatArray? = null,
        pointPos1: FloatArray? = null,
        pointCol1: FloatArray? = null,
        hdrEncodeScale: Float = 1f,
        shadowFilterMode: Int = 1,
        groundAoStrength: Float = 0.85f,
        rimBoostScale: Float = 1.0f
    ) {
        pbrShader.use()
        GLES30.glUniform3f(pbrShader.uCameraPosLoc, camX, camY, camZ)
        GLES30.glUniform3f(pbrShader.uKeyLightDirLoc, 0.35f, 0.85f, 0.45f)

        val flicker = if (stage.themeType == StageThemeType.FIGHT_CLUB && sin(timeSec * 31f) > 0.92f) 0.55f else 1.0f
        GLES30.glUniform3f(
            pbrShader.uKeyLightColorLoc,
            stage.keyLightRgb[0] * flicker,
            stage.keyLightRgb[1] * flicker,
            stage.keyLightRgb[2] * flicker
        )
        GLES30.glUniform3f(pbrShader.uRimLightColorLoc, stage.rimLightRgb[0], stage.rimLightRgb[1], stage.rimLightRgb[2])
        GLES30.glUniform3f(pbrShader.uAmbientColorLoc, stage.ambientRgb[0], stage.ambientRgb[1], stage.ambientRgb[2])
        GLES30.glUniform3f(pbrShader.uSkyTopColorLoc, stage.skyTopRgb[0], stage.skyTopRgb[1], stage.skyTopRgb[2])
        GLES30.glUniform3f(pbrShader.uSkyBottomColorLoc, stage.skyBottomRgb[0], stage.skyBottomRgb[1], stage.skyBottomRgb[2])

        if (pointPos0 != null && pointCol0 != null) {
            GLES30.glUniform3f(pbrShader.uPointLightPos0Loc, pointPos0[0], pointPos0[1], pointPos0[2])
            GLES30.glUniform3f(pbrShader.uPointLightColor0Loc, pointCol0[0], pointCol0[1], pointCol0[2])
        } else {
            GLES30.glUniform3f(pbrShader.uPointLightPos0Loc, 0f, 0f, 0f)
            GLES30.glUniform3f(pbrShader.uPointLightColor0Loc, 0f, 0f, 0f)
        }
        if (pointPos1 != null && pointCol1 != null) {
            GLES30.glUniform3f(pbrShader.uPointLightPos1Loc, pointPos1[0], pointPos1[1], pointPos1[2])
            GLES30.glUniform3f(pbrShader.uPointLightColor1Loc, pointCol1[0], pointCol1[1], pointCol1[2])
        } else {
            GLES30.glUniform3f(pbrShader.uPointLightPos1Loc, 0f, 0f, 0f)
            GLES30.glUniform3f(pbrShader.uPointLightColor1Loc, 0f, 0f, 0f)
        }

        GLES30.glUniform3f(pbrShader.uFogColorLoc, stage.fogColorRgb[0], stage.fogColorRgb[1], stage.fogColorRgb[2])
        GLES30.glUniform1f(pbrShader.uFogDensityLoc, stage.fogDensity)
        GLES30.glUniform1f(pbrShader.uTimeLoc, timeSec)
        GLES30.glUniform1i(pbrShader.uVisualStyleLoc, visualStyle.shaderIndex)
        GLES30.glUniformMatrix4fv(pbrShader.uLightSpaceMatrixLoc, 1, false, lightSpaceMatrix, 0)
        GLES30.glUniform1f(pbrShader.uShadowEnabledLoc, if (shadowEnabled && shadowMapTexId != 0) 1.0f else 0.0f)
        GLES30.glUniform1f(pbrShader.uHdrEncodeScaleLoc, hdrEncodeScale)
        GLES30.glUniform1i(pbrShader.uShadowFilterModeLoc, shadowFilterMode)
        GLES30.glUniform1f(pbrShader.uGroundAoStrengthLoc, groundAoStrength)
        GLES30.glUniform1f(pbrShader.uRimBoostScaleLoc, rimBoostScale)

        if (shadowMapTexId != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowMapTexId)
            GLES30.glUniform1i(pbrShader.uShadowMapLoc, 2)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        }
    }

    fun drawStageShadowCasters(stage: StageSpec, lightVp: FloatArray, timeSec: Float) {
        when (stage.themeType) {
            StageThemeType.NEON_ROOFTOP -> {
                val towers = floatArrayOf(-6f, -3.2f, 0.4f, 4.2f)
                for (i in towers.indices) {
                    val h = 4.5f + (i % 3) * 2.4f
                    drawShadowMesh(meshes.box, towers[i], h * 0.5f - 1.5f, -7.8f - (i % 2) * 2.2f, 0f, 0f, 0f, 1.9f, h, 1.8f, lightVp)
                }
            }
            StageThemeType.FIGHT_CLUB -> {
                for (x in floatArrayOf(-7.2f, -3.6f, 0f, 3.6f, 7.2f)) {
                    drawShadowMesh(meshes.cylinder, x, 1.8f, -4.4f, 0f, 0f, 0f, 0.16f, 3.6f, 0.16f, lightVp)
                }
            }
            StageThemeType.ANCIENT_TEMPLE -> {
                for (side in floatArrayOf(-3.2f, 3.2f)) {
                    drawShadowMesh(meshes.cylinder, side, 2.2f, -4.8f, 0f, 0f, 0f, 0.42f, 4.4f, 0.42f, lightVp)
                }
                drawShadowMesh(meshes.box, 0f, 4.2f, -4.8f, 0f, 0f, 0f, 8.6f, 0.42f, 0.55f, lightVp)
            }
            StageThemeType.CYBER_STREET -> {
                for (i in -3..3) {
                    drawShadowMesh(meshes.box, i * 2.8f, 2.6f, -6.5f, 0f, 0f, 0f, 2.2f, 5.4f, 1.8f, lightVp)
                }
            }
            StageThemeType.DESERT_RUINS -> {
                val heights = floatArrayOf(3.8f, 2.4f, 4.4f, 1.9f, 3.4f)
                val xs = floatArrayOf(-6.8f, -3.5f, 0f, 3.8f, 7.0f)
                for (i in xs.indices) {
                    drawShadowMesh(meshes.cylinder, xs[i], heights[i] * 0.5f, -5.0f - (i % 2) * 1.2f, 0f, 0f, (i - 2) * 3f, 0.72f, heights[i], 0.72f, lightVp)
                }
            }
            StageThemeType.ARCTIC_BASE -> {
                for (i in -3..3) {
                    val h = 2.4f + abs(i % 2) * 1.8f
                    drawShadowMesh(meshes.cone, i * 2.7f, h * 0.5f, -5.6f, 0f, i * 25f, 0f, 1.3f, h, 1.3f, lightVp)
                }
            }
            StageThemeType.VOLCANIC_FORGE -> {
                for (x in floatArrayOf(-6.4f, -2.6f, 2.6f, 6.4f)) {
                    drawShadowMesh(meshes.box, x, 2.2f, -5.2f, 0f, 12f, 0f, 1.1f, 4.8f, 1.1f, lightVp)
                }
            }
            StageThemeType.SKY_DOJO -> {
                for (x in floatArrayOf(-6.2f, 6.2f)) {
                    drawShadowMesh(meshes.cylinder, x, 1.2f, -4.2f, 0f, 0f, 0f, 0.26f, 2.4f, 0.26f, lightVp)
                }
            }
            StageThemeType.INDUSTRIAL_FACTORY -> {
                drawShadowMesh(meshes.box, 0f, 0.35f, -4.3f, 0f, 0f, 0f, 16f, 0.5f, 1.4f, lightVp)
                for (i in 0..4) {
                    val crateX = (((timeSec * 2.2f + i * 3.4f) % 17f) - 8.5f)
                    drawShadowMesh(meshes.box, crateX, 0.92f, -4.3f, 0f, 0f, 0f, 0.85f, 0.75f, 0.85f, lightVp)
                }
            }
            StageThemeType.JUNGLE_SHRINE -> {
                drawShadowMesh(meshes.box, 0f, 1.4f, -5.6f, 0f, 0f, 0f, 3.6f, 2.8f, 1.8f, lightVp)
                for (i in -3..3) {
                    if (i == 0) continue
                    val sway = sin(timeSec * 1.4f + i) * 2.5f
                    drawShadowMesh(meshes.cylinder, i * 2.4f, 2.4f, -5.0f - abs(i) * 0.4f, 0f, 0f, sway, 0.42f, 5.2f, 0.42f, lightVp)
                }
            }
            StageThemeType.SPACE_STATION -> {
                for (x in floatArrayOf(-6.8f, 6.8f)) {
                    drawShadowMesh(meshes.box, x, 2.4f, -4.6f, 0f, 0f, if (x < 0) 14f else -14f, 0.48f, 5.2f, 0.48f, lightVp)
                }
            }
            StageThemeType.FINAL_THRONE -> {
                drawShadowMesh(meshes.box, 0f, 1.6f, -5.8f, 0f, 0f, 0f, 2.2f, 3.4f, 1.2f, lightVp)
            }
            StageThemeType.RUINED_SECTOR -> {
                val xs = floatArrayOf(-8.6f, -5.6f, -2.8f, 0.2f, 3.1f, 6.0f, 8.8f)
                val hs = floatArrayOf(6.2f, 4.8f, 7.6f, 4.2f, 8.0f, 5.2f, 6.8f)
                val tilts = floatArrayOf(7f, -11f, 4f, -6f, -8f, 12f, -5f)
                for (i in xs.indices) {
                    drawShadowMesh(meshes.box, xs[i], hs[i] * 0.5f - 0.6f, -6.8f - (i % 2) * 1.9f, 0f, (i - 3) * 4f, tilts[i], 2.1f, hs[i], 1.9f, lightVp)
                }
                for (side in floatArrayOf(-4.8f, 4.8f)) {
                    drawShadowMesh(meshes.cylinder, side, 1.35f, -4.6f, 0f, 0f, if (side < 0) -18f else 22f, 0.36f, 2.9f, 0.36f, lightVp)
                }
            }
        }
    }

    private fun drawShadowMesh(
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
        lightVp: FloatArray
    ) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMat, 0, lightVp, 0, modelMat, 0)
        GLES30.glUniformMatrix4fv(shadowShader.uLightMvpLoc, 1, false, mvpMat, 0)
        mesh.draw()
    }

    fun drawStageFloorAndProps(
        stage: StageSpec,
        vp: FloatArray,
        timeSec: Float,
        floorAlpha: Float = if (stage.floorReflectivity > 0.45f) 0.78f else 1.0f
    ) {
        drawMesh(
            mesh = meshes.floorPlane,
            tx = 0f, ty = 0f, tz = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 22f, sy = 1f, sz = 12f,
            vp = vp,
            baseColor = stage.floorColorRgb,
            secondaryColor = stage.floorGridRgb,
            emissiveColor = stage.floorGridRgb,
            emissiveStrength = if (stage.themeType == StageThemeType.VOLCANIC_FORGE) 0.25f else 0.10f,
            metalness = stage.floorReflectivity,
            roughness = stage.floorRoughness,
            patternType = 2,
            alpha = floorAlpha
        )

        when (stage.themeType) {
            StageThemeType.NEON_ROOFTOP -> drawNeonRooftop(stage, vp, timeSec)
            StageThemeType.FIGHT_CLUB -> drawFightClub(stage, vp, timeSec)
            StageThemeType.ANCIENT_TEMPLE -> drawAncientTemple(stage, vp, timeSec)
            StageThemeType.CYBER_STREET -> drawCyberStreet(stage, vp, timeSec)
            StageThemeType.DESERT_RUINS -> drawDesertRuins(stage, vp)
            StageThemeType.ARCTIC_BASE -> drawArcticBase(stage, vp, timeSec)
            StageThemeType.VOLCANIC_FORGE -> drawVolcanicForge(stage, vp, timeSec)
            StageThemeType.SKY_DOJO -> drawSkyDojo(stage, vp, timeSec)
            StageThemeType.INDUSTRIAL_FACTORY -> drawIndustrialFactory(stage, vp, timeSec)
            StageThemeType.JUNGLE_SHRINE -> drawJungleShrine(stage, vp, timeSec)
            StageThemeType.SPACE_STATION -> drawSpaceStation(stage, vp, timeSec)
            StageThemeType.FINAL_THRONE -> drawFinalThrone(stage, vp, timeSec)
            StageThemeType.RUINED_SECTOR -> drawRuinedSector(stage, vp, timeSec)
        }
    }

    fun drawTransientVfx(vp: FloatArray, updatePhysics: Boolean, isBloomPass: Boolean) {
        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)

        if (!isBloomPass) {
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            for (i in 0 until maxCracks) {
                if (crLife[i] <= 0f) continue
                if (updatePhysics) crLife[i] -= 1f
                val alpha = (crLife[i] / 95f).coerceIn(0f, 0.88f)
                val emberGlow = (crLife[i] / 220f).coerceIn(0.25f, 1.0f)
                val s = crScale[i] * 1.95f
                drawMesh(
                    mesh = meshes.floorPlane,
                    tx = crX[i], ty = 0.018f, tz = crZ[i],
                    rx = 0f, ry = crRot[i], rz = 0f,
                    sx = s, sy = 1f, sz = s,
                    vp = vp,
                    baseColor = floatArrayOf(0.05f, 0.04f, 0.04f),
                    secondaryColor = crColor[i],
                    emissiveColor = crColor[i],
                    emissiveStrength = 1.45f * alpha * emberGlow,
                    metalness = 0f, roughness = 0.9f, patternType = 6, alpha = alpha
                )
            }
        }

        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        for (i in 0 until maxShockwaves) {
            if (swLife[i] <= 0f) continue
            if (updatePhysics) swLife[i] -= 1f
            val t = 1f - (swLife[i] / swMaxLife[i]).coerceIn(0f, 1f)
            val radius = swScale[i] * (0.45f + t * 2.20f)
            val alpha = (1f - t) * (if (isBloomPass) 0.92f else 0.74f)
            drawMesh(
                mesh = meshes.ring,
                tx = swX[i], ty = swY[i], tz = swZ[i],
                rx = 90f, ry = 0f, rz = t * 80f,
                sx = radius, sy = radius, sz = 0.25f * (1f - t * 0.5f),
                vp = vp,
                baseColor = swColor[i],
                secondaryColor = swColor[i],
                emissiveColor = swColor[i],
                emissiveStrength = if (isBloomPass) 2.55f else 1.75f,
                metalness = 0.1f, roughness = 0.2f, patternType = 4, alpha = alpha
            )
            // Secondary crisp inner shockwave ring trailing behind outer wave
            if (t < 0.78f) {
                val innerT = (t / 0.78f).coerceIn(0f, 1f)
                val innerR = radius * 0.68f
                val innerAlpha = (1f - innerT) * (if (isBloomPass) 0.78f else 0.62f)
                val innerCol = floatArrayOf(
                    (swColor[i][0] * 0.6f + 0.4f).coerceAtMost(1f),
                    (swColor[i][1] * 0.6f + 0.4f).coerceAtMost(1f),
                    (swColor[i][2] * 0.6f + 0.4f).coerceAtMost(1f)
                )
                drawMesh(
                    mesh = meshes.ring,
                    tx = swX[i], ty = swY[i], tz = swZ[i],
                    rx = 90f, ry = 0f, rz = -t * 110f,
                    sx = innerR, sy = innerR, sz = 0.16f * (1f - innerT * 0.4f),
                    vp = vp,
                    baseColor = innerCol,
                    secondaryColor = innerCol,
                    emissiveColor = innerCol,
                    emissiveStrength = if (isBloomPass) 2.95f else 2.15f,
                    metalness = 0.15f, roughness = 0.12f, patternType = 4, alpha = innerAlpha
                )
            }
        }

        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
    }

    private fun drawNeonRooftop(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        drawMesh(meshes.ring, 0f, 0.03f, 0f, 90f, 0f, 0f, 3.8f, 3.8f, 0.25f, vp,
            stage.floorGridRgb, stage.floorGridRgb, stage.floorGridRgb, 0.9f, 0.4f, 0.2f, 4, 1f)
        for (edgeSide in floatArrayOf(-6.6f, 6.6f)) {
            drawMesh(meshes.cylinder, edgeSide, 1.35f, -3.1f, 0f, 0f, 0f, 0.14f, 2.7f, 0.14f, vp,
                floatArrayOf(0.14f, 0.16f, 0.24f), stage.floorGridRgb, stage.floorGridRgb, 0.95f, 0.85f, 0.2f, 4, 1f)
        }
        val towers = floatArrayOf(-9f, -6f, -3.2f, 0.4f, 4.2f, 7.8f, 10.5f)
        for (i in towers.indices) {
            val h = 4.5f + (i % 3) * 2.4f
            drawMesh(meshes.box, towers[i], h * 0.5f - 1.5f, -7.8f - (i % 2) * 2.2f, 0f, 0f, 0f,
                1.9f, h, 1.8f, vp, floatArrayOf(0.08f, 0.10f, 0.16f), stage.floorGridRgb,
                stage.floorGridRgb, 0.18f, 0.7f, 0.3f, 3, 1f)
            val pulse = 0.7f + 0.35f * sin(timeSec * 3f + i)
            val holoColor = if (i % 2 == 0) stage.floorGridRgb else stage.rimLightRgb
            drawMesh(meshes.box, towers[i], 2.8f + (i % 2) * 1.1f, -6.7f - (i % 2) * 2.2f, 0f, 0f, 0f,
                1.3f, 0.7f, 0.12f, vp, holoColor, holoColor, holoColor, pulse * 1.4f, 0.2f, 0.2f, 4, 0.9f)
        }
    }

    private fun drawFightClub(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        for (x in floatArrayOf(-7.2f, -3.6f, 0f, 3.6f, 7.2f)) {
            drawMesh(meshes.cylinder, x, 1.8f, -4.4f, 0f, 0f, 0f, 0.16f, 3.6f, 0.16f, vp,
                floatArrayOf(0.32f, 0.34f, 0.38f), stage.rimLightRgb, stage.rimLightRgb, 0.1f, 0.9f, 0.25f, 3, 1f)
        }
        for (y in floatArrayOf(1.1f, 2.2f, 3.3f)) {
            drawMesh(meshes.box, 0f, y, -4.4f, 0f, 0f, 0f, 14.6f, 0.08f, 0.08f, vp,
                floatArrayOf(0.45f, 0.45f, 0.48f), stage.rimLightRgb, stage.rimLightRgb, 0.05f, 0.85f, 0.3f, 3, 1f)
        }
        for (i in -6..6) {
            val bob = abs(sin(timeSec * 4.2f + i * 1.3f)) * 0.22f
            drawMesh(meshes.limb, i * 1.15f, 0.95f + bob, -6.2f - (abs(i) % 2) * 0.7f, 0f, 0f, 0f,
                0.55f, 1.5f, 0.4f, vp, floatArrayOf(0.05f, 0.04f, 0.06f), stage.rimLightRgb, stage.rimLightRgb, 0.04f, 0.1f, 0.8f, 0, 1f)
        }
        drawMesh(meshes.box, 0f, 4.8f, -1.2f, 0f, 0f, 0f, 8.5f, 0.16f, 0.8f, vp,
            stage.keyLightRgb, stage.keyLightRgb, stage.keyLightRgb, 1.8f, 0.5f, 0.2f, 4, 1f)
    }

    private fun drawAncientTemple(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        for (side in floatArrayOf(-3.2f, 3.2f)) {
            drawMesh(meshes.cylinder, side, 2.2f, -4.8f, 0f, 0f, 0f, 0.42f, 4.4f, 0.42f, vp,
                floatArrayOf(0.72f, 0.16f, 0.14f), stage.floorGridRgb, stage.rimLightRgb, 0.08f, 0.1f, 0.65f, 1, 1f)
        }
        drawMesh(meshes.box, 0f, 4.2f, -4.8f, 0f, 0f, 0f, 8.6f, 0.42f, 0.55f, vp,
            floatArrayOf(0.76f, 0.18f, 0.14f), stage.floorGridRgb, stage.rimLightRgb, 0.08f, 0.1f, 0.6f, 1, 1f)
        drawMesh(meshes.box, 0f, 3.4f, -4.8f, 0f, 0f, 0f, 7.2f, 0.26f, 0.40f, vp,
            floatArrayOf(0.18f, 0.16f, 0.18f), stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0.2f, 0.7f, 0, 1f)
        for (i in -1..1) {
            val sway = sin(timeSec * 0.5f + i) * 2f
            drawMesh(meshes.cylinder, i * 3.4f, 3.2f, -3.5f, 0f, 0f, -18f + sway, 1.1f, 7.5f, 1.1f, vp,
                stage.keyLightRgb, stage.keyLightRgb, stage.keyLightRgb, 0.85f, 0f, 0.9f, 4, 0.14f)
        }
    }

    private fun drawCyberStreet(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        for (i in -3..3) {
            drawMesh(meshes.box, i * 2.8f, 2.6f, -6.5f, 0f, 0f, 0f, 2.2f, 5.4f, 1.8f, vp,
                floatArrayOf(0.08f, 0.06f, 0.14f), stage.floorGridRgb, stage.rimLightRgb, 0.15f, 0.6f, 0.3f, 3, 1f)
            drawMesh(meshes.box, i * 2.8f, 2.1f + abs(i % 2) * 0.8f, -5.5f, 0f, 0f, 0f, 1.4f, 0.45f, 0.12f, vp,
                stage.rimLightRgb, stage.floorGridRgb, if (i % 2 == 0) stage.floorGridRgb else stage.rimLightRgb,
                1.5f, 0.3f, 0.2f, 4, 1f)
        }
        for (lane in 0..1) {
            val speed = if (lane == 0) 5.5f else -7.2f
            val carX = (((timeSec * speed + lane * 8f) % 22f) + 22f) % 22f - 11f
            val carZ = -3.8f - lane * 1.1f
            val carY = 1.0f + lane * 0.7f + sin(timeSec * 4f + lane) * 0.08f
            drawMesh(meshes.box, carX, carY, carZ, 0f, 0f, 0f, 1.6f, 0.42f, 0.72f, vp,
                floatArrayOf(0.18f, 0.20f, 0.28f), stage.rimLightRgb, stage.rimLightRgb, 0.6f, 0.88f, 0.2f, 3, 1f)
            drawMesh(meshes.sphere, carX + (if (speed > 0) 0.75f else -0.75f), carY, carZ, 0f, 0f, 0f,
                0.24f, 0.16f, 0.55f, vp, stage.rimLightRgb, stage.rimLightRgb, stage.rimLightRgb, 1.8f, 0.2f, 0.2f, 4, 1f)
        }
    }

    private fun drawDesertRuins(stage: StageSpec, vp: FloatArray) {
        val heights = floatArrayOf(3.8f, 2.4f, 4.4f, 1.9f, 3.4f)
        val xs = floatArrayOf(-6.8f, -3.5f, 0f, 3.8f, 7.0f)
        for (i in xs.indices) {
            drawMesh(meshes.cylinder, xs[i], heights[i] * 0.5f, -5.0f - (i % 2) * 1.2f, 0f, 0f, (i - 2) * 3f,
                0.72f, heights[i], 0.72f, vp, floatArrayOf(0.66f, 0.50f, 0.34f), stage.floorGridRgb,
                stage.rimLightRgb, 0.05f, 0.05f, 0.88f, 0, 1f)
        }
        drawMesh(meshes.cone, -5.5f, 3.5f, -12f, 0f, 45f, 0f, 9f, 7f, 9f, vp,
            floatArrayOf(0.62f, 0.46f, 0.30f), stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0.05f, 0.9f, 0, 1f)
    }

    private fun drawArcticBase(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        for (i in -3..3) {
            val h = 2.4f + abs(i % 2) * 1.8f
            drawMesh(meshes.cone, i * 2.7f, h * 0.5f, -5.6f, 0f, i * 25f, 0f, 1.3f, h, 1.3f, vp,
                floatArrayOf(0.56f, 0.84f, 0.96f), stage.rimLightRgb, stage.rimLightRgb, 0.22f, 0.65f, 0.14f, 3, 0.92f)
        }
        drawMesh(meshes.cylinder, 5.8f, 1.8f, -4.6f, 0f, 0f, 0f, 0.36f, 3.6f, 0.36f, vp,
            floatArrayOf(0.35f, 0.42f, 0.48f), stage.rimLightRgb, stage.rimLightRgb, 0.2f, 0.85f, 0.3f, 3, 1f)
        drawMesh(meshes.box, 5.8f, 3.7f, -4.6f, 20f, timeSec * 45f, 0f, 1.6f, 0.55f, 0.18f, vp,
            stage.rimLightRgb, stage.floorGridRgb, stage.rimLightRgb, 0.9f, 0.8f, 0.2f, 3, 1f)
    }

    private fun drawVolcanicForge(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        drawMesh(meshes.floorPlane, 0f, -0.35f, -4.5f, 0f, 0f, 0f, 26f, 1f, 14f, vp,
            floatArrayOf(1.0f, 0.28f, 0.03f), floatArrayOf(1.0f, 0.68f, 0.12f),
            floatArrayOf(1.0f, 0.34f, 0.04f), 1.6f + 0.3f * sin(timeSec * 3f), 0.1f, 0.3f, 4, 1f)
        for (x in floatArrayOf(-6.4f, -2.6f, 2.6f, 6.4f)) {
            drawMesh(meshes.box, x, 2.2f, -5.2f, 0f, 12f, 0f, 1.1f, 4.8f, 1.1f, vp,
                floatArrayOf(0.14f, 0.11f, 0.11f), stage.floorGridRgb, stage.rimLightRgb, 0.3f, 0.3f, 0.7f, 4, 1f)
        }
    }

    private fun drawSkyDojo(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        for (x in floatArrayOf(-6.2f, 6.2f)) {
            drawMesh(meshes.cylinder, x, 1.2f, -4.2f, 0f, 0f, 0f, 0.26f, 2.4f, 0.26f, vp,
                floatArrayOf(0.46f, 0.22f, 0.14f), stage.floorGridRgb, stage.keyLightRgb, 0.1f, 0.1f, 0.65f, 1, 1f)
        }
        for (i in -4..4) {
            val cx = (((i * 3.5f + timeSec * 0.9f + 12f) % 24f) - 12f)
            drawMesh(meshes.sphere, cx, -1.3f - abs(i % 2) * 0.4f, -5.5f - (abs(i) % 3) * 1.4f, 0f, 0f, 0f,
                3.4f, 0.9f, 2.2f, vp, floatArrayOf(0.98f, 0.86f, 0.82f), stage.keyLightRgb,
                stage.keyLightRgb, 0.18f, 0f, 0.9f, 0, 0.86f)
        }
    }

    private fun drawIndustrialFactory(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        drawMesh(meshes.box, 0f, 0.35f, -4.3f, 0f, 0f, 0f, 16f, 0.5f, 1.4f, vp,
            floatArrayOf(0.22f, 0.23f, 0.26f), stage.floorGridRgb, stage.floorGridRgb, 0.15f, 0.85f, 0.35f, 3, 1f)
        for (i in 0..4) {
            val crateX = (((timeSec * 2.2f + i * 3.4f) % 17f) - 8.5f)
            drawMesh(meshes.box, crateX, 0.92f, -4.3f, 0f, 0f, 0f, 0.85f, 0.75f, 0.85f, vp,
                floatArrayOf(0.68f, 0.48f, 0.12f), stage.floorGridRgb, stage.floorGridRgb, 0.12f, 0.7f, 0.4f, 3, 1f)
        }
        for (side in floatArrayOf(-4.5f, 4.5f)) {
            drawMesh(meshes.ring, side, 2.9f, -6.2f, 90f, 0f, timeSec * 38f * if (side > 0) 1f else -1f,
                1.8f, 1.8f, 0.35f, vp, floatArrayOf(0.32f, 0.34f, 0.38f), stage.floorGridRgb,
                stage.rimLightRgb, 0.2f, 0.9f, 0.28f, 3, 1f)
        }
    }

    private fun drawJungleShrine(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        drawMesh(meshes.box, 0f, 1.4f, -5.6f, 0f, 0f, 0f, 3.6f, 2.8f, 1.8f, vp,
            floatArrayOf(0.24f, 0.30f, 0.24f), stage.floorGridRgb, stage.rimLightRgb, 0.18f, 0.1f, 0.82f, 1, 1f)
        for (i in -3..3) {
            if (i == 0) continue
            val sway = sin(timeSec * 1.4f + i) * 2.5f
            drawMesh(meshes.cylinder, i * 2.4f, 2.4f, -5.0f - abs(i) * 0.4f, 0f, 0f, sway,
                0.42f, 5.2f, 0.42f, vp, floatArrayOf(0.24f, 0.17f, 0.12f), stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0f, 0.9f, 0, 1f)
            drawMesh(meshes.sphere, i * 2.4f, 4.9f, -5.0f - abs(i) * 0.4f, 0f, 0f, 0f,
                2.5f, 1.6f, 2.2f, vp, floatArrayOf(0.14f, 0.46f, 0.20f), stage.floorGridRgb, stage.rimLightRgb, 0.15f, 0f, 0.8f, 1, 1f)
        }
    }

    private fun drawSpaceStation(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        drawMesh(meshes.sphere, 3.8f, 2.6f, -13.5f, 12f, timeSec * 6f, 0f,
            8.2f, 8.2f, 8.2f, vp, floatArrayOf(0.10f, 0.42f, 0.86f), floatArrayOf(0.22f, 0.78f, 0.45f),
            floatArrayOf(0.18f, 0.74f, 1.0f), 0.55f, 0.15f, 0.45f, 4, 1f)
        drawMesh(meshes.ring, 0f, 2.6f, -6.4f, 75f, timeSec * 14f, 0f,
            4.8f, 4.8f, 0.18f, vp, floatArrayOf(0.32f, 0.40f, 0.52f), stage.floorGridRgb,
            stage.rimLightRgb, 0.55f, 0.88f, 0.24f, 3, 1f)
        for (x in floatArrayOf(-6.8f, 6.8f)) {
            drawMesh(meshes.box, x, 2.4f, -4.6f, 0f, 0f, if (x < 0) 14f else -14f,
                0.48f, 5.2f, 0.48f, vp, floatArrayOf(0.45f, 0.50f, 0.58f), stage.floorGridRgb,
                stage.rimLightRgb, 0.35f, 0.92f, 0.22f, 3, 1f)
        }
    }

    private fun drawFinalThrone(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        drawMesh(meshes.box, 0f, 1.6f, -5.8f, 0f, 0f, 0f, 2.2f, 3.4f, 1.2f, vp,
            floatArrayOf(0.08f, 0.06f, 0.14f), stage.rimLightRgb, stage.rimLightRgb, 0.55f, 0.85f, 0.18f, 3, 1f)
        drawMesh(meshes.ring, 0f, 3.0f, -5.8f, 0f, timeSec * 36f, 25f, 2.4f, 2.4f, 0.25f, vp,
            stage.rimLightRgb, stage.floorGridRgb, stage.rimLightRgb, 1.6f, 0.4f, 0.2f, 4, 0.95f)
        for (i in 0 until 6) {
            val angle = timeSec * 0.55f + i * 1.05f
            val rx = cos(angle) * 6.4f
            val ry = 2.0f + sin(timeSec * 1.4f + i) * 0.55f
            val rz = -4.5f + sin(angle) * 2.2f
            drawMesh(meshes.cone, rx, ry, rz, timeSec * 25f, timeSec * 40f, 0f, 0.48f, 1.1f, 0.48f, vp,
                floatArrayOf(0.14f, 0.10f, 0.24f), stage.rimLightRgb, stage.rimLightRgb, 0.7f, 0.8f, 0.22f, 4, 1f)
        }
    }

    private fun drawRuinedSector(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        val cyanNeon = floatArrayOf(0.10f, 0.86f, 1.0f)
        val blueNeon = floatArrayOf(0.22f, 0.56f, 1.0f)
        val crimsonNeon = floatArrayOf(1.0f, 0.18f, 0.34f)
        val magentaNeon = floatArrayOf(0.92f, 0.20f, 0.82f)
        val wetConcrete = floatArrayOf(0.09f, 0.10f, 0.14f)
        val darkTower = floatArrayOf(0.05f, 0.06f, 0.10f)
        val rebarSteel = floatArrayOf(0.32f, 0.34f, 0.38f)

        // Broken street lane markings and wet reflective puddle trim
        for (i in -4..4) {
            drawMesh(
                meshes.box, i * 2.1f, 0.015f, -0.4f, 0f, (i % 2) * 2f, 0f,
                1.05f, 0.02f, 0.12f, vp,
                floatArrayOf(0.24f, 0.28f, 0.34f), stage.floorGridRgb,
                if (i < 0) cyanNeon else crimsonNeon, 0.18f, 0.45f, 0.22f, 0, 0.85f
            )
        }

        // Fractured concrete curb barriers and angled rubble along perimeter
        val curbXs = floatArrayOf(-7.4f, -4.6f, -1.6f, 1.8f, 4.9f, 7.6f)
        for (i in curbXs.indices) {
            drawMesh(
                meshes.box, curbXs[i], 0.24f, -3.55f + (i % 2) * 0.22f,
                (i % 3 - 1) * 4f, (i - 2) * 7f, (i % 2 * 2 - 1) * 8f,
                1.65f, 0.46f, 0.38f, vp,
                wetConcrete, rebarSteel, if (curbXs[i] < 0f) blueNeon else crimsonNeon,
                0.08f, 0.35f, 0.58f, 0, 1f
            )
        }

        // Toppled fractured concrete columns with exposed rebar at mid-depth
        val colXs = floatArrayOf(-6.2f, -2.9f, 3.2f, 6.4f)
        val colTilts = floatArrayOf(-24f, 18f, -19f, 26f)
        val colHs = floatArrayOf(2.8f, 2.2f, 2.6f, 3.1f)
        for (i in colXs.indices) {
            drawMesh(
                meshes.cylinder, colXs[i], colHs[i] * 0.48f, -4.7f - (i % 2) * 0.7f,
                6f, 0f, colTilts[i], 0.38f, colHs[i], 0.38f, vp,
                wetConcrete, rebarSteel, stage.rimLightRgb, 0.05f, 0.3f, 0.65f, 0, 1f
            )
            drawMesh(
                meshes.box, colXs[i], colHs[i] * 0.96f, -4.7f - (i % 2) * 0.7f,
                12f, 0f, colTilts[i] * 1.3f, 0.04f, 0.65f, 0.04f, vp,
                rebarSteel, rebarSteel, rebarSteel, 0.05f, 0.88f, 0.32f, 3, 1f
            )
        }

        // Jagged tilted shattered skyscrapers with broken lit strips & flickering neon signs
        val xs = floatArrayOf(-10.8f, -8.2f, -5.4f, -2.7f, 0.1f, 3.0f, 5.8f, 8.5f, 11.2f)
        val hs = floatArrayOf(7.2f, 6.0f, 4.9f, 7.8f, 4.3f, 8.2f, 5.1f, 6.9f, 7.6f)
        val tilts = floatArrayOf(4f, 8f, -11f, 5f, -6f, -8f, 12f, -5f, -4f)
        for (i in xs.indices) {
            val z = -7.0f - (i % 3) * 1.8f
            val sideColor = when {
                i < 4 -> if (i % 2 == 0) cyanNeon else blueNeon
                else -> if (i % 2 == 0) crimsonNeon else magentaNeon
            }
            drawMesh(
                meshes.box, xs[i], hs[i] * 0.5f - 0.7f, z,
                0f, (i - 4) * 3.5f, tilts[i], 2.15f, hs[i], 1.95f, vp,
                darkTower, sideColor, sideColor, 0.14f, 0.72f, 0.24f, 3, 1f
            )
            // Snapped jagged rooftop slab + protruding rebar
            drawMesh(
                meshes.box, xs[i] + tilts[i] * 0.04f, hs[i] - 0.55f, z + 0.1f,
                10f, 18f, tilts[i] * 1.6f, 1.35f, 0.75f, 1.15f, vp,
                wetConcrete, sideColor, sideColor, 0.08f, 0.55f, 0.42f, 3, 1f
            )
            drawMesh(
                meshes.box, xs[i] + tilts[i] * 0.05f, hs[i] + 0.1f, z + 0.1f,
                -8f, 0f, tilts[i] * 1.8f, 0.05f, 0.95f, 0.05f, vp,
                rebarSteel, rebarSteel, rebarSteel, 0.05f, 0.90f, 0.28f, 3, 1f
            )
            // Flickering tilted neon billboard/sign frame
            val rawFlicker = sin(timeSec * (5.5f + i * 2.1f) + i * 1.7f)
            val flicker = if (i % 3 == 1 && rawFlicker > 0.78f) 0.28f else 0.95f + 0.25f * sin(timeSec * 2.4f + i)
            drawMesh(
                meshes.box, xs[i], 2.5f + (i % 2) * 1.25f, z + 1.05f,
                0f, (i - 4) * 3.5f, tilts[i] + if (i % 2 == 0) 9f else -13f,
                1.38f, 0.52f, 0.10f, vp,
                sideColor, sideColor, sideColor, 1.55f * flicker, 0.2f, 0.18f, 4, 0.94f
            )
        }

        // Translucent diagonal volumetric light shafts descending through the ruins
        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        val shaftXs = floatArrayOf(-4.8f, -1.2f, 2.2f, 5.4f)
        for (i in shaftXs.indices) {
            val shaftRgb = if (i < 2) blueNeon else crimsonNeon
            val drift = sin(timeSec * 0.45f + i) * 1.5f
            drawMesh(
                meshes.cylinder, shaftXs[i], 3.8f, -4.6f - (i % 2) * 0.8f,
                0f, 0f, (if (i < 2) -20f else 20f) + drift,
                0.95f, 8.8f, 0.95f, vp,
                shaftRgb, shaftRgb, shaftRgb, 0.85f, 0f, 0.95f, 4, 0.085f
            )
        }
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
    }

    fun drawDebugCombatBoxes(boxes: List<CombatBox>, vp: FloatArray) {
        if (boxes.isEmpty()) return

        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glLineWidth(2.5f)

        debugBoxShader.use()
        for (b in boxes) {
            val cx = (b.minX + b.maxX) * 0.5f
            val cy = (b.minY + b.maxY) * 0.5f
            val sx = (b.maxX - b.minX).coerceAtLeast(0.08f)
            val sy = (b.maxY - b.minY).coerceAtLeast(0.08f)
            val sz = (b.halfDepth * 2f).coerceAtLeast(0.45f)

            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, cx, cy, b.z)
            Matrix.scaleM(modelMat, 0, sx, sy, sz)
            Matrix.multiplyMM(mvpMat, 0, vp, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(debugBoxShader.uMvpLoc, 1, false, mvpMat, 0)

            val palette = colorblindPalette
            val r: Float
            val g: Float
            val bl: Float
            val hex = when (b.kind) {
                CombatBoxKind.HURTBOX -> palette.hurtboxHex
                CombatBoxKind.HITBOX -> palette.hitboxHex
                CombatBoxKind.STARTUP -> palette.startupHex
                CombatBoxKind.INVULNERABLE -> 0xFF38BDF8L
                CombatBoxKind.THROW -> 0xFFF472B6L
            }
            r = ((hex shr 16) and 0xFF) / 255f
            g = ((hex shr 8) and 0xFF) / 255f
            bl = (hex and 0xFF) / 255f

            GLES30.glUniform4f(debugBoxShader.uColorLoc, r, g, bl, 0.18f)
            meshes.box.draw()

            GLES30.glUniform4f(debugBoxShader.uColorLoc, r, g, bl, 0.94f)
            meshes.wireBox.draw()
        }

        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    fun updateAndDrawParticles(
        stage: StageSpec,
        vp: FloatArray,
        camRightX: Float, camRightY: Float, camRightZ: Float,
        camUpX: Float, camUpY: Float, camUpZ: Float,
        dtSec: Float,
        particleScale: Float,
        updatePhysics: Boolean = true,
        hdrEncodeScale: Float = 1f,
        sparkStreakEnabled: Boolean = true
    ) {
        if (currentStageId != stage.id) {
            currentStageId = stage.id
            initAmbientParticles(stage)
        }

        val activeCount = (maxAmbient * particleScale).toInt().coerceIn(20, maxAmbient)
        val c = stage.particleRgb
        val isShatter = stage.particleType == AmbientParticleType.SHATTER_SPARKS
        val isStreak = stage.particleType == AmbientParticleType.RAIN || stage.particleType == AmbientParticleType.SANDSTORM || isShatter
        val sizeW = when {
            isShatter -> 0.032f
            isStreak -> 0.025f
            else -> 0.065f
        }
        val sizeH = when (stage.particleType) {
            AmbientParticleType.RAIN -> 0.34f
            AmbientParticleType.SHATTER_SPARKS -> 0.14f
            else -> 0.065f
        }

        var instCount = 0
        for (i in 0 until activeCount) {
            if (updatePhysics) {
                px[i] += pvx[i] * dtSec
                py[i] += pvy[i] * dtSec
                pz[i] += pvz[i] * dtSec

                if (py[i] < 0f) py[i] = 6.5f
                if (py[i] > 6.6f) py[i] = 0.05f
                if (px[i] < -9.5f) px[i] = 9.5f
                if (px[i] > 9.5f) px[i] = -9.5f
            }

            val base = instCount * instanceStrideFloats
            instanceData[base] = px[i]
            instanceData[base + 1] = py[i]
            instanceData[base + 2] = pz[i]
            instanceData[base + 3] = if (isShatter) (0.75f + (i % 3) * 0.28f) else 1.0f
            if (isShatter) {
                when (i % 4) {
                    0 -> { instanceData[base + 4] = 1.0f; instanceData[base + 5] = 0.72f; instanceData[base + 6] = 0.24f } // amber spark
                    1 -> { instanceData[base + 4] = 0.78f; instanceData[base + 5] = 0.94f; instanceData[base + 6] = 1.0f } // glass shard
                    2 -> { instanceData[base + 4] = 0.20f; instanceData[base + 5] = 0.88f; instanceData[base + 6] = 1.0f } // cyan spark
                    else -> { instanceData[base + 4] = 1.0f; instanceData[base + 5] = 0.26f; instanceData[base + 6] = 0.34f } // crimson ember
                }
            } else {
                instanceData[base + 4] = c[0]
                instanceData[base + 5] = c[1]
                instanceData[base + 6] = c[2]
            }
            instanceData[base + 7] = if (isShatter) 0.78f else 0.62f
            instanceData[base + 8] = 0f
            instanceData[base + 9] = 0f
            instCount++
        }

        for (i in 0 until sparkCount) {
            if (sLife[i] <= 0f) continue
            if (updatePhysics) {
                sLife[i] -= 1f
                sx[i] += svx[i]
                sy[i] += svy[i]
                sz[i] += svz[i]
                svy[i] -= 0.006f
            }
            val alpha = (sLife[i] / sMaxLife[i]).coerceIn(0f, 1f)
            val base = instCount * instanceStrideFloats
            instanceData[base] = sx[i]
            instanceData[base + 1] = sy[i]
            instanceData[base + 2] = sz[i]
            instanceData[base + 3] = (sSize[i] * alpha + 0.55f)
            instanceData[base + 4] = sColor[i][0]
            instanceData[base + 5] = sColor[i][1]
            instanceData[base + 6] = sColor[i][2]
            instanceData[base + 7] = alpha
            if (sparkStreakEnabled && sIsStreak[i]) {
                instanceData[base + 8] = svx[i] * camRightX + svy[i] * camRightY + svz[i] * camRightZ
                instanceData[base + 9] = svx[i] * camUpX + svy[i] * camUpY + svz[i] * camUpZ
            } else {
                instanceData[base + 8] = 0f
                instanceData[base + 9] = 0f
            }
            instCount++
        }

        if (instCount == 0) return

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glDepthMask(false)

        particleShader.use()
        GLES30.glUniformMatrix4fv(particleShader.uMvpLoc, 1, false, vp, 0)
        GLES30.glUniform2f(particleShader.uSizeLoc, sizeW, sizeH)
        GLES30.glUniform3f(particleShader.uCamRightLoc, camRightX, camRightY, camRightZ)
        GLES30.glUniform3f(particleShader.uCamUpLoc, camUpX, camUpY, camUpZ)
        GLES30.glUniform1f(particleShader.uHdrEncodeScaleLoc, hdrEncodeScale)

        val floatCount = instCount * instanceStrideFloats
        instanceBuf.clear()
        instanceBuf.put(instanceData, 0, floatCount)
        instanceBuf.position(0)

        GLES30.glBindVertexArray(particleVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instanceVbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, floatCount * 4, instanceBuf)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, 6, instCount)

        GLES30.glBindVertexArray(0)
        GLES30.glDepthMask(true)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun initAmbientParticles(stage: StageSpec) {
        for (i in 0 until maxAmbient) {
            px[i] = (Random.nextFloat() - 0.5f) * 18f
            py[i] = Random.nextFloat() * 6.5f
            pz[i] = (Random.nextFloat() - 0.5f) * 8f - 1.5f
            when (stage.particleType) {
                AmbientParticleType.RAIN -> { pvx[i] = -1.2f; pvy[i] = -11.5f; pvz[i] = 0f }
                AmbientParticleType.SANDSTORM -> { pvx[i] = 6.5f; pvy[i] = -0.6f; pvz[i] = 0.2f }
                AmbientParticleType.EMBERS, AmbientParticleType.STEAM_SPARKS -> {
                    pvx[i] = (Random.nextFloat() - 0.5f) * 0.8f
                    pvy[i] = 1.4f + Random.nextFloat() * 1.6f
                    pvz[i] = (Random.nextFloat() - 0.5f) * 0.4f
                }
                AmbientParticleType.CHERRY_BLOSSOM, AmbientParticleType.SNOW -> {
                    pvx[i] = 0.45f + (Random.nextFloat() - 0.5f) * 0.4f
                    pvy[i] = -0.9f - Random.nextFloat() * 0.7f
                    pvz[i] = (Random.nextFloat() - 0.5f) * 0.3f
                }
                AmbientParticleType.SHATTER_SPARKS -> {
                    pvx[i] = (Random.nextFloat() - 0.5f) * 2.8f
                    pvy[i] = if (i % 4 == 1) (-1.8f - Random.nextFloat() * 1.6f) else (0.9f + Random.nextFloat() * 2.1f)
                    pvz[i] = (Random.nextFloat() - 0.5f) * 0.6f
                }
                else -> {
                    pvx[i] = (Random.nextFloat() - 0.5f) * 0.55f
                    pvy[i] = (Random.nextFloat() - 0.5f) * 0.45f
                    pvz[i] = (Random.nextFloat() - 0.5f) * 0.35f
                }
            }
        }
    }

    fun drawMesh(
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
        vp: FloatArray,
        baseColor: FloatArray,
        secondaryColor: FloatArray,
        emissiveColor: FloatArray,
        emissiveStrength: Float,
        metalness: Float,
        roughness: Float,
        patternType: Int,
        alpha: Float
    ) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, sx, sy, sz)

        Matrix.multiplyMM(mvpMat, 0, vp, 0, modelMat, 0)

        val a00 = modelMat[0]; val a01 = modelMat[1]; val a02 = modelMat[2]
        val a10 = modelMat[4]; val a11 = modelMat[5]; val a12 = modelMat[6]
        val a20 = modelMat[8]; val a21 = modelMat[9]; val a22 = modelMat[10]
        val b01 = a22 * a11 - a12 * a21
        val b11 = -a22 * a10 + a12 * a20
        val b21 = a21 * a10 - a11 * a20
        var det = a00 * b01 + a01 * b11 + a02 * b21
        if (abs(det) < 1e-6f) {
            normalMat[0] = 1f; normalMat[4] = 1f; normalMat[8] = 1f
            normalMat[1] = 0f; normalMat[2] = 0f; normalMat[3] = 0f
            normalMat[5] = 0f; normalMat[6] = 0f; normalMat[7] = 0f
        } else {
            det = 1f / det
            normalMat[0] = b01 * det; normalMat[1] = b11 * det; normalMat[2] = b21 * det
            normalMat[3] = (-a22 * a01 + a02 * a21) * det
            normalMat[4] = (a22 * a00 - a02 * a20) * det
            normalMat[5] = (-a21 * a00 + a01 * a20) * det
            normalMat[6] = (a12 * a01 - a02 * a11) * det
            normalMat[7] = (-a12 * a00 + a02 * a10) * det
            normalMat[8] = (a11 * a00 - a01 * a10) * det
        }

        GLES30.glUniformMatrix4fv(pbrShader.uMvpLoc, 1, false, mvpMat, 0)
        GLES30.glUniformMatrix4fv(pbrShader.uModelLoc, 1, false, modelMat, 0)
        GLES30.glUniformMatrix3fv(pbrShader.uNormalMatLoc, 1, false, normalMat, 0)
        GLES30.glUniform3f(pbrShader.uBaseColorLoc, baseColor[0], baseColor[1], baseColor[2])
        GLES30.glUniform3f(pbrShader.uSecondaryColorLoc, secondaryColor[0], secondaryColor[1], secondaryColor[2])
        GLES30.glUniform3f(pbrShader.uEmissiveColorLoc, emissiveColor[0], emissiveColor[1], emissiveColor[2])
        GLES30.glUniform1f(pbrShader.uEmissiveStrengthLoc, emissiveStrength)
        GLES30.glUniform1f(pbrShader.uMetalnessLoc, metalness)
        GLES30.glUniform1f(pbrShader.uRoughnessLoc, roughness)
        GLES30.glUniform1f(pbrShader.uSubsurfaceLoc, 0f)
        GLES30.glUniform1i(pbrShader.uPatternTypeLoc, patternType)
        GLES30.glUniform1f(pbrShader.uAlphaLoc, alpha)
        mesh.draw()
    }

    fun release() {
        GLES30.glDeleteBuffers(2, intArrayOf(quadVbo, instanceVbo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(particleVao), 0)
    }
}
