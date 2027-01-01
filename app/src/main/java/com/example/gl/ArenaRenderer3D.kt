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

    // Reusable per-frame scratch buffers to avoid GC allocations during combat
    private val windScratch = FloatArray(3)
    private val rotScratch16 = FloatArray(16)
    private val bannerLeft = VerletClothBanner(anchorX = -6.4f, anchorY = 3.25f, anchorZ = -3.85f, nodeCount = 6, segmentLength = 0.28f, phaseOffset = 0.0f)
    private val bannerRight = VerletClothBanner(anchorX = 6.4f, anchorY = 3.25f, anchorZ = -3.85f, nodeCount = 6, segmentLength = 0.28f, phaseOffset = 1.85f)
    private val scratchCrackBase = floatArrayOf(0.05f, 0.04f, 0.04f)
    private val scratchInnerCol = FloatArray(3)
    private val scratchSlate = floatArrayOf(0.14f, 0.16f, 0.24f)
    private val scratchDarkTower = floatArrayOf(0.08f, 0.10f, 0.16f)
    private val scratchSteel = floatArrayOf(0.32f, 0.34f, 0.38f)
    private val scratchRopeGray = floatArrayOf(0.45f, 0.45f, 0.48f)
    private val scratchCrowdDark = floatArrayOf(0.05f, 0.04f, 0.06f)
    private val scratchToriiRed = floatArrayOf(0.72f, 0.16f, 0.14f)
    private val scratchToriiTop = floatArrayOf(0.76f, 0.18f, 0.14f)
    private val scratchToriiBeam = floatArrayOf(0.18f, 0.16f, 0.18f)
    private val scratchStoneDark = floatArrayOf(0.24f, 0.26f, 0.28f)
    private val scratchLanternWarm = floatArrayOf(1.0f, 0.72f, 0.28f)
    private val scratchCyberWall = floatArrayOf(0.08f, 0.06f, 0.14f)
    private val scratchCarBody = floatArrayOf(0.18f, 0.20f, 0.28f)
    private val scratchSandstone = floatArrayOf(0.66f, 0.50f, 0.34f)
    private val scratchDuneRock = floatArrayOf(0.62f, 0.46f, 0.30f)
    private val scratchGoldRune = floatArrayOf(1.0f, 0.80f, 0.24f)
    private val scratchIceBlue = floatArrayOf(0.56f, 0.84f, 0.96f)
    private val scratchGlacierPale = floatArrayOf(0.72f, 0.90f, 1.0f)
    private val scratchRadarSteel = floatArrayOf(0.35f, 0.42f, 0.48f)
    private val scratchMagmaCore = floatArrayOf(1.0f, 0.28f, 0.03f)
    private val scratchMagmaGold = floatArrayOf(1.0f, 0.68f, 0.12f)
    private val scratchMagmaEmis = floatArrayOf(1.0f, 0.34f, 0.04f)
    private val scratchObsidian = floatArrayOf(0.14f, 0.11f, 0.11f)
    private val scratchDojoWood = floatArrayOf(0.46f, 0.22f, 0.14f)
    private val scratchCloudWarm = floatArrayOf(0.98f, 0.86f, 0.82f)
    private val scratchSunHalo = floatArrayOf(1.0f, 0.78f, 0.48f)
    private val scratchFactoryMetal = floatArrayOf(0.22f, 0.23f, 0.26f)
    private val scratchCrateAmber = floatArrayOf(0.68f, 0.48f, 0.12f)
    private val scratchHazardYellow = floatArrayOf(0.95f, 0.74f, 0.12f)
    private val scratchJungleStone = floatArrayOf(0.24f, 0.30f, 0.24f)
    private val scratchBark = floatArrayOf(0.24f, 0.17f, 0.12f)
    private val scratchFoliage = floatArrayOf(0.14f, 0.46f, 0.20f)
    private val scratchJadeGlow = floatArrayOf(0.24f, 0.96f, 0.62f)
    private val scratchPlanetBlue = floatArrayOf(0.10f, 0.42f, 0.86f)
    private val scratchPlanetLand = floatArrayOf(0.22f, 0.78f, 0.45f)
    private val scratchPlanetRim = floatArrayOf(0.18f, 0.74f, 1.0f)
    private val scratchStationHull = floatArrayOf(0.32f, 0.40f, 0.52f)
    private val scratchStationStrut = floatArrayOf(0.45f, 0.50f, 0.58f)
    private val scratchSolarPanel = floatArrayOf(0.10f, 0.22f, 0.48f)
    private val scratchThroneDark = floatArrayOf(0.08f, 0.06f, 0.14f)
    private val scratchVoidShard = floatArrayOf(0.14f, 0.10f, 0.24f)
    private val scratchBeaconRed = floatArrayOf(1.0f, 0.18f, 0.22f)
    private val scratchCyanNeon = floatArrayOf(0.10f, 0.86f, 1.0f)
    private val scratchBlueNeon = floatArrayOf(0.22f, 0.56f, 1.0f)
    private val scratchCrimsonNeon = floatArrayOf(1.0f, 0.18f, 0.34f)
    private val scratchMagentaNeon = floatArrayOf(0.92f, 0.20f, 0.82f)
    private val scratchWetConcrete = floatArrayOf(0.09f, 0.10f, 0.14f)
    private val scratchRuinedTower = floatArrayOf(0.05f, 0.06f, 0.10f)
    private val scratchLaneMark = floatArrayOf(0.24f, 0.28f, 0.34f)

    private val rooftopTowers = floatArrayOf(-9f, -6f, -3.2f, 0.4f, 4.2f, 7.8f, 10.5f)
    private val fightClubPosts = floatArrayOf(-7.2f, -3.6f, 0f, 3.6f, 7.2f)
    private val fightClubRopes = floatArrayOf(1.1f, 2.2f, 3.3f)
    private val desertHeights = floatArrayOf(3.8f, 2.4f, 4.4f, 1.9f, 3.4f)
    private val desertXs = floatArrayOf(-6.8f, -3.5f, 0f, 3.8f, 7.0f)
    private val forgePillars = floatArrayOf(-6.4f, -2.6f, 2.6f, 6.4f)
    private val pairEdgesWide = floatArrayOf(-6.6f, 6.6f)
    private val pairEdgesTemple = floatArrayOf(-3.2f, 3.2f)
    private val pairEdgesDojo = floatArrayOf(-6.2f, 6.2f)
    private val pairEdgesFactory = floatArrayOf(-4.5f, 4.5f)
    private val pairEdgesSpace = floatArrayOf(-6.8f, 6.8f)
    private val ruinedCurbXs = floatArrayOf(-7.4f, -4.6f, -1.6f, 1.8f, 4.9f, 7.6f)
    private val ruinedColXs = floatArrayOf(-6.2f, -2.9f, 3.2f, 6.4f)
    private val ruinedColTilts = floatArrayOf(-24f, 18f, -19f, 26f)
    private val ruinedColHs = floatArrayOf(2.8f, 2.2f, 2.6f, 3.1f)
    private val ruinedTowerXs = floatArrayOf(-10.8f, -8.2f, -5.4f, -2.7f, 0.1f, 3.0f, 5.8f, 8.5f, 11.2f)
    private val ruinedTowerHs = floatArrayOf(7.2f, 6.0f, 4.9f, 7.8f, 4.3f, 8.2f, 5.1f, 6.9f, 7.6f)
    private val ruinedTowerTilts = floatArrayOf(4f, 8f, -11f, 5f, -6f, -8f, 12f, -5f, -4f)
    private val ruinedShaftXs = floatArrayOf(-4.8f, -1.2f, 2.2f, 5.4f)
    private val ruinedShadowXs = floatArrayOf(-8.6f, -5.6f, -2.8f, 0.2f, 3.1f, 6.0f, 8.8f)
    private val ruinedShadowHs = floatArrayOf(6.2f, 4.8f, 7.6f, 4.2f, 8.0f, 5.2f, 6.8f)
    private val ruinedShadowTilts = floatArrayOf(7f, -11f, 4f, -6f, -8f, 12f, -5f)
    private val ruinedShadowPair = floatArrayOf(-4.8f, 4.8f)
    private val rooftopShadowTowers = floatArrayOf(-6f, -3.2f, 0.4f, 4.2f)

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
        crLife[idx] = 1800f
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
        lightShaftStrength: Float = 1f,
        weatherIntensity: Float = 0.25f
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
        GLES30.glUniform1f(skyboxShader.uWeatherIntensityLoc, weatherIntensity.coerceIn(0f, 1f))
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
        rimBoostScale: Float = 1.0f,
        weatherIntensity: Float = 0.25f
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
        GLES30.glUniform1f(pbrShader.uWeatherIntensityLoc, weatherIntensity.coerceIn(0f, 1f))

        if (shadowMapTexId != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowMapTexId)
            GLES30.glUniform1i(pbrShader.uShadowMapLoc, 2)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        }
    }

    fun setShadowEnabled(enabled: Boolean) {
        pbrShader.use()
        GLES30.glUniform1f(pbrShader.uShadowEnabledLoc, if (enabled) 1.0f else 0.0f)
    }

    fun drawStageShadowCasters(stage: StageSpec, lightVp: FloatArray, timeSec: Float) {
        when (stage.themeType) {
            StageThemeType.NEON_ROOFTOP -> {
                for (i in rooftopShadowTowers.indices) {
                    val h = 4.5f + (i % 3) * 2.4f
                    drawShadowMesh(meshes.box, rooftopShadowTowers[i], h * 0.5f - 1.5f, -7.8f - (i % 2) * 2.2f, 0f, 0f, 0f, 1.9f, h, 1.8f, lightVp)
                }
            }
            StageThemeType.FIGHT_CLUB -> {
                for (x in fightClubPosts) {
                    drawShadowMesh(meshes.cylinder, x, 1.8f, -4.4f, 0f, 0f, 0f, 0.16f, 3.6f, 0.16f, lightVp)
                }
            }
            StageThemeType.ANCIENT_TEMPLE -> {
                for (side in pairEdgesTemple) {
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
                for (i in desertXs.indices) {
                    drawShadowMesh(meshes.cylinder, desertXs[i], desertHeights[i] * 0.5f, -5.0f - (i % 2) * 1.2f, 0f, 0f, (i - 2) * 3f, 0.72f, desertHeights[i], 0.72f, lightVp)
                }
            }
            StageThemeType.ARCTIC_BASE -> {
                for (i in -3..3) {
                    val h = 2.4f + abs(i % 2) * 1.8f
                    drawShadowMesh(meshes.cone, i * 2.7f, h * 0.5f, -5.6f, 0f, i * 25f, 0f, 1.3f, h, 1.3f, lightVp)
                }
            }
            StageThemeType.VOLCANIC_FORGE -> {
                for (x in forgePillars) {
                    drawShadowMesh(meshes.box, x, 2.2f, -5.2f, 0f, 12f, 0f, 1.1f, 4.8f, 1.1f, lightVp)
                }
            }
            StageThemeType.SKY_DOJO -> {
                for (x in pairEdgesDojo) {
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
                for (x in pairEdgesSpace) {
                    drawShadowMesh(meshes.box, x, 2.4f, -4.6f, 0f, 0f, if (x < 0) 14f else -14f, 0.48f, 5.2f, 0.48f, lightVp)
                }
            }
            StageThemeType.FINAL_THRONE -> {
                drawShadowMesh(meshes.box, 0f, 1.6f, -5.8f, 0f, 0f, 0f, 2.2f, 3.4f, 1.2f, lightVp)
            }
            StageThemeType.RUINED_SECTOR -> {
                for (i in ruinedShadowXs.indices) {
                    drawShadowMesh(meshes.box, ruinedShadowXs[i], ruinedShadowHs[i] * 0.5f - 0.6f, -6.8f - (i % 2) * 1.9f, 0f, (i - 3) * 4f, ruinedShadowTilts[i], 2.1f, ruinedShadowHs[i], 1.9f, lightVp)
                }
                for (side in ruinedShadowPair) {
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
        drawPerimeterSetDressing(stage, vp, timeSec)
    }

    private fun drawPerimeterSetDressing(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        val pulse = 0.78f + 0.22f * sin(timeSec * 3.1f)
        // Beveled corner bollards & subtle stone rubble framing the duel zone without blocking fighters
        for (side in pairEdgesWide) {
            val s = if (side < 0f) -1f else 1f
            drawMesh(
                meshes.box, side * 1.04f, 0.16f, -3.15f,
                0f, s * 14f, 0f, 0.72f, 0.32f, 0.42f, vp,
                scratchStoneDark, stage.floorGridRgb, stage.rimLightRgb,
                0.08f, 0.55f, 0.48f, 3, 1f
            )
            drawMesh(
                meshes.sphere, side * 1.04f, 0.38f, -3.15f,
                0f, 0f, 0f, 0.11f, 0.11f, 0.11f, vp,
                stage.rimLightRgb, stage.floorGridRgb, stage.rimLightRgb,
                1.25f * pulse, 0.2f, 0.2f, 4, 0.96f
            )
            // Scattered ground-level rubble/debris chips outside play lane
            drawMesh(
                meshes.box, side * 0.92f, 0.08f, -2.55f,
                12f, s * 28f, -8f, 0.24f, 0.16f, 0.22f, vp,
                stage.floorColorRgb, scratchStoneDark, stage.rimLightRgb,
                0.02f, 0.18f, 0.84f, 3, 1f
            )
            drawMesh(
                meshes.box, side * 1.12f, 0.06f, -2.15f,
                -10f, s * 42f, 14f, 0.18f, 0.12f, 0.19f, vp,
                scratchStoneDark, stage.floorGridRgb, stage.rimLightRgb,
                0.0f, 0.22f, 0.88f, 0, 1f
            )
        }
        // Subtle recessed stage edge lighting bar behind combat depth plane
        drawMesh(
            meshes.box, 0f, 0.02f, -3.35f,
            0f, 0f, 0f, 12.8f, 0.03f, 0.08f, vp,
            stage.floorGridRgb, stage.rimLightRgb, stage.floorGridRgb,
            0.48f * pulse, 0.4f, 0.26f, 4, 0.85f
        )
    }

    fun drawBreakablePillarsAndDebris(
        stage: StageSpec,
        pillars: List<com.example.model.StagePillarState>,
        debris: List<com.example.model.DebrisParticle>,
        vp: FloatArray,
        timeSec: Float
    ) {
        val baseRgb = stage.floorColorRgb
        val trimRgb = stage.floorGridRgb
        for (p in pillars) {
            val isFlashing = p.flashFrames > 0 && (p.flashFrames % 2 == 0)
            val flashTint = if (isFlashing) floatArrayOf(1f, 0.85f, 0.35f) else baseRgb
            when (p.integrity) {
                com.example.model.PillarIntegrity.INTACT -> {
                    // Base plinth
                    drawMesh(meshes.box, p.worldX, 0.22f, p.worldZ, 0f, 0f, 0f, 0.68f, 0.44f, 0.68f, vp, flashTint, trimRgb, trimRgb, 0.14f, 0.42f, 0.52f, 1, alpha = 1f)
                    // Main shaft
                    drawMesh(meshes.cylinder, p.worldX, 1.55f, p.worldZ, 0f, timeSec * 0.05f, 0f, 0.42f, 2.35f, 0.42f, vp, flashTint, trimRgb, trimRgb, 0.20f, 0.35f, 0.56f, 0, alpha = 1f)
                    // Neon crown band
                    drawMesh(meshes.box, p.worldX, 2.82f, p.worldZ, 0f, 0f, 0f, 0.72f, 0.22f, 0.72f, vp, flashTint, trimRgb, trimRgb, 0.85f, 0.6f, 0.32f, 1, alpha = 1f)
                }
                com.example.model.PillarIntegrity.CRACKED -> {
                    val pulse = 0.65f + 0.35f * kotlin.math.sin(timeSec * 14f)
                    val crackGlow = floatArrayOf(1f, 0.46f, 0.12f)
                    drawMesh(meshes.box, p.worldX, 0.22f, p.worldZ, 0f, 0f, 0f, 0.68f, 0.44f, 0.68f, vp, flashTint, crackGlow, crackGlow, 0.35f * pulse, 0.35f, 0.68f, 1, alpha = 1f)
                    drawMesh(meshes.cylinder, p.worldX, 1.02f, p.worldZ, 0.06f, 0.2f, -0.09f, 0.40f, 1.38f, 0.40f, vp, flashTint, crackGlow, crackGlow, 0.72f * pulse, 0.28f, 0.72f, 0, alpha = 1f)
                }
                com.example.model.PillarIntegrity.SHATTERED -> {
                    // Jagged shattered rubble base only
                    drawMesh(meshes.box, p.worldX, 0.16f, p.worldZ, 0.08f, 0.35f, -0.06f, 0.66f, 0.30f, 0.66f, vp, baseRgb, trimRgb, trimRgb, 0.05f, 0.22f, 0.85f, 0, alpha = 1f)
                    drawMesh(meshes.box, p.worldX + 0.18f, 0.14f, p.worldZ + 0.14f, 0.4f, 0.8f, 0.2f, 0.24f, 0.20f, 0.22f, vp, baseRgb, trimRgb, trimRgb, 0.0f, 0.2f, 0.9f, 0, alpha = 1f)
                }
            }
        }

        for (d in debris) {
            val fade = (d.framesLeft / 24f).coerceIn(0f, 1f)
            val spinRad = d.spin * 0.01745329f
            val q = Quaternion.fromAxisAngle(0.58f, 0.72f, 0.38f, spinRad)
            drawMeshQuaternion(
                mesh = meshes.box,
                tx = d.x, ty = d.y, tz = d.z,
                rotation = q,
                sx = d.scale, sy = d.scale * 0.78f, sz = d.scale * 0.9f,
                vp = vp,
                baseColor = baseRgb,
                secondaryColor = d.rgb,
                emissiveColor = d.rgb,
                emissiveStrength = 0.45f * fade,
                metalness = 0.25f,
                roughness = 0.75f,
                patternType = 3,
                alpha = fade
            )
        }
    }

    /**
     * Renders unified wind-driven cloth banners flanking the arena backdrop, escalating
     * velocity-stretched rain streaks during storm weather, and swirling backlit petals/embers.
     */
    fun drawAtmosphericWeatherAndCloth(
        stage: StageSpec,
        vp: FloatArray,
        dtSec: Float,
        timeSec: Float,
        weatherIntensity: Float,
        updatePhysics: Boolean = true
    ) {
        val w = weatherIntensity.coerceIn(0f, 1f)
        if (updatePhysics) {
            bannerLeft.step(dtSec, timeSec, w)
            bannerRight.step(dtSec, timeSec, w)
        }
        WindField.sampleInto(timeSec, w, 0f, windScratch)
        val bannerTrim = stage.rimLightRgb
        val bannerBase = stage.floorColorRgb

        // Flanking hanging cloth banners with Verlet physics swaying in wind gusts
        val banners = arrayOf(bannerLeft, bannerRight)
        for (b in banners) {
            // Mounting crossbar rod
            drawMesh(
                meshes.cylinder, b.anchorX, b.anchorY + 0.04f, b.anchorZ,
                0f, 0f, 90f, 0.04f, 0.62f, 0.04f, vp,
                scratchSteel, bannerTrim, bannerTrim, 0.10f, 0.85f, 0.28f, 3, 1f
            )
            for (i in 0 until b.nodeCount - 1) {
                val mx = (b.x[i] + b.x[i + 1]) * 0.5f
                val my = (b.y[i] + b.y[i + 1]) * 0.5f
                val mz = (b.z[i] + b.z[i + 1]) * 0.5f
                val taper = 1f - (i.toFloat() / b.nodeCount.toFloat()) * 0.28f
                val rx = b.segmentTiltXDeg(i)
                val rz = b.segmentTiltZDeg(i)
                val isTrimSeg = i == b.nodeCount - 2
                drawMesh(
                    meshes.box, mx, my, mz,
                    rx, 0f, rz,
                    0.46f * taper, b.segmentLength * 1.12f, 0.025f, vp,
                    if (isTrimSeg) bannerTrim else bannerBase,
                    bannerTrim, bannerTrim,
                    if (isTrimSeg) 0.42f else 0.08f,
                    0.10f, 0.82f, 1, 0.94f
                )
            }
        }

        // Dynamic velocity-stretched rain streaks & swirling atmospheric debris scaled by weatherIntensity
        val rainActive = w > 0.28f || stage.particleType == AmbientParticleType.RAIN
        if (!rainActive) return
        val streakCount = ((12 + (w * 32f)).toInt()).coerceIn(12, 44)
        val slantDeg = (Math.toDegrees(kotlin.math.atan2(windScratch[0].toDouble(), 11.5)).toFloat()).coerceIn(-24f, 24f)
        val streakAlpha = ((w - 0.15f) * 0.55f).coerceIn(0.14f, 0.46f)

        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        for (i in 0 until streakCount) {
            val seed = i * 1.73205f
            val fallSpeed = 9.5f + (i % 5) * 1.4f + w * 4.5f
            val rawY = 7.2f - ((timeSec * fallSpeed + seed * 4.3f) % 8.0f)
            val rx = (((i * 2.13f - 8.5f + windScratch[0] * (timeSec * 0.65f + (i % 3))) % 17.5f) + 17.5f) % 17.5f - 8.75f
            val rz = -4.8f + (i % 7) * 1.1f
            val len = 0.42f + (i % 3) * 0.14f + w * 0.25f
            drawMesh(
                meshes.box, rx, rawY, rz,
                0f, 0f, slantDeg,
                0.016f, len, 0.016f, vp,
                stage.rimLightRgb, stage.skyTopRgb, stage.rimLightRgb,
                0.65f, 0f, 0.15f, 4, streakAlpha
            )
        }
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
    }

    private fun drawMeshQuaternion(
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        rotation: Quaternion,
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
        rotation.normalized().toRotationMatrix(rotScratch16)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, ty, tz)
        Matrix.multiplyMM(mvpMat, 0, modelMat, 0, rotScratch16, 0)
        System.arraycopy(mvpMat, 0, modelMat, 0, 16)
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
                    baseColor = scratchCrackBase,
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
                scratchInnerCol[0] = (swColor[i][0] * 0.6f + 0.4f).coerceAtMost(1f)
                scratchInnerCol[1] = (swColor[i][1] * 0.6f + 0.4f).coerceAtMost(1f)
                scratchInnerCol[2] = (swColor[i][2] * 0.6f + 0.4f).coerceAtMost(1f)
                drawMesh(
                    mesh = meshes.ring,
                    tx = swX[i], ty = swY[i], tz = swZ[i],
                    rx = 90f, ry = 0f, rz = -t * 110f,
                    sx = innerR, sy = innerR, sz = 0.16f * (1f - innerT * 0.4f),
                    vp = vp,
                    baseColor = scratchInnerCol,
                    secondaryColor = scratchInnerCol,
                    emissiveColor = scratchInnerCol,
                    emissiveStrength = if (isBloomPass) 2.95f else 2.15f,
                    metalness = 0.15f, roughness = 0.12f, patternType = 4, alpha = innerAlpha
                )
            }
            // Rising horizontal ground pressure wave for heavy impacts, parries, EX & KO blasts
            if (swScale[i] >= 0.85f && t < 0.65f) {
                val pT = (t / 0.65f).coerceIn(0f, 1f)
                val pR = swScale[i] * (0.65f + pT * 1.85f)
                val pAlpha = (1f - pT) * (if (isBloomPass) 0.56f else 0.42f)
                drawMesh(
                    mesh = meshes.ring,
                    tx = swX[i], ty = 0.08f + pT * 0.95f, tz = swZ[i],
                    rx = 0f, ry = t * 140f, rz = 0f,
                    sx = pR, sy = 0.18f, sz = pR,
                    vp = vp,
                    baseColor = swColor[i],
                    secondaryColor = scratchInnerCol,
                    emissiveColor = swColor[i],
                    emissiveStrength = if (isBloomPass) 2.2f else 1.5f,
                    metalness = 0.1f, roughness = 0.18f, patternType = 4, alpha = pAlpha
                )
            }
        }

        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
    }

    private fun drawNeonRooftop(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Helipad dual concentric ring + pulsing H bars
        drawMesh(meshes.ring, 0f, 0.03f, 0f, 90f, 0f, 0f, 3.8f, 3.8f, 0.25f, vp,
            stage.floorGridRgb, stage.floorGridRgb, stage.floorGridRgb, 0.9f, 0.4f, 0.2f, 4, 1f)
        val padPulse = 0.72f + 0.28f * sin(timeSec * 2.6f)
        drawMesh(meshes.ring, 0f, 0.025f, 0f, 90f, 0f, 0f, 2.2f, 2.2f, 0.12f, vp,
            stage.rimLightRgb, stage.rimLightRgb, stage.rimLightRgb, 0.55f * padPulse, 0.3f, 0.2f, 4, 0.85f)
        // Perimeter corner landing pylons + HVAC roof boxes
        for (edgeSide in pairEdgesWide) {
            drawMesh(meshes.cylinder, edgeSide, 1.35f, -3.1f, 0f, 0f, 0f, 0.14f, 2.7f, 0.14f, vp,
                scratchSlate, stage.floorGridRgb, stage.floorGridRgb, 0.95f, 0.85f, 0.2f, 4, 1f)
            val beaconBlink = if (sin(timeSec * 5.2f + edgeSide) > 0.25f) 1.85f else 0.32f
            drawMesh(meshes.sphere, edgeSide, 2.78f, -3.1f, 0f, 0f, 0f, 0.16f, 0.16f, 0.16f, vp,
                scratchBeaconRed, scratchBeaconRed, scratchBeaconRed, beaconBlink, 0.2f, 0.2f, 4, 1f)
            drawMesh(meshes.box, edgeSide * 0.78f, 0.42f, -4.4f, 0f, 0f, 0f, 1.35f, 0.82f, 0.92f, vp,
                scratchFactoryMetal, scratchSteel, stage.floorGridRgb, 0.08f, 0.78f, 0.34f, 3, 1f)
        }
        // Alternating runway beacon studs along back edge
        for (i in -3..3) {
            val seq = 0.55f + 0.45f * sin(timeSec * 6f - i * 0.8f)
            drawMesh(meshes.sphere, i * 1.8f, 0.08f, -3.0f, 0f, 0f, 0f, 0.09f, 0.09f, 0.09f, vp,
                stage.floorGridRgb, stage.floorGridRgb, stage.floorGridRgb, 1.45f * seq, 0.2f, 0.2f, 4, 1f)
        }
        // Layered skyline towers, radio spires, and holographic billboards
        for (i in rooftopTowers.indices) {
            val tx = rooftopTowers[i]
            val tz = -7.8f - (i % 2) * 2.2f
            val h = 4.5f + (i % 3) * 2.4f
            drawMesh(meshes.box, tx, h * 0.5f - 1.5f, tz, 0f, 0f, 0f,
                1.9f, h, 1.8f, vp, scratchDarkTower, stage.floorGridRgb,
                stage.floorGridRgb, 0.28f, 0.78f, 0.20f, 8, 1f)
            // Rooftop spire + blinking aviation warning light
            if (i % 2 == 1) {
                drawMesh(meshes.cylinder, tx, h - 0.5f, tz, 0f, 0f, 0f, 0.06f, 2.2f, 0.06f, vp,
                    scratchSteel, scratchSteel, scratchSteel, 0.1f, 0.9f, 0.25f, 3, 1f)
                val spireBlink = if (sin(timeSec * 3.8f + i * 2f) > 0.3f) 1.9f else 0.25f
                drawMesh(meshes.sphere, tx, h + 0.62f, tz, 0f, 0f, 0f, 0.12f, 0.12f, 0.12f, vp,
                    scratchBeaconRed, scratchBeaconRed, scratchBeaconRed, spireBlink, 0.2f, 0.2f, 4, 1f)
            }
            val pulse = 0.7f + 0.35f * sin(timeSec * 3f + i)
            val holoColor = if (i % 2 == 0) stage.floorGridRgb else stage.rimLightRgb
            drawMesh(meshes.box, tx, 2.8f + (i % 2) * 1.1f, tz + 1.1f, 0f, 0f, 0f,
                1.3f, 0.7f, 0.12f, vp, holoColor, holoColor, holoColor, pulse * 1.4f, 0.2f, 0.2f, 4, 0.9f)
        }
    }

    private fun drawFightClub(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Steel cage uprights with glowing corner turnbuckle pads
        for (i in fightClubPosts.indices) {
            val x = fightClubPosts[i]
            drawMesh(meshes.cylinder, x, 1.8f, -4.4f, 0f, 0f, 0f, 0.16f, 3.6f, 0.16f, vp,
                scratchSteel, stage.rimLightRgb, stage.rimLightRgb, 0.1f, 0.9f, 0.25f, 3, 1f)
            if (i == 0 || i == fightClubPosts.lastIndex) {
                for (y in fightClubRopes) {
                    drawMesh(meshes.box, x, y, -4.24f, 0f, 0f, 0f, 0.32f, 0.28f, 0.22f, vp,
                        scratchToriiRed, stage.rimLightRgb, scratchToriiRed, 0.18f, 0.2f, 0.65f, 0, 1f)
                }
            }
        }
        // Horizontal tension cables
        for (y in fightClubRopes) {
            drawMesh(meshes.box, 0f, y, -4.4f, 0f, 0f, 0f, 14.6f, 0.08f, 0.08f, vp,
                scratchRopeGray, stage.rimLightRgb, stage.rimLightRgb, 0.05f, 0.85f, 0.3f, 3, 1f)
        }
        // Floor perimeter hazard strip framing the fighting ring
        drawMesh(meshes.box, 0f, 0.015f, -3.55f, 0f, 0f, 0f, 13.8f, 0.02f, 0.14f, vp,
            scratchHazardYellow, stage.rimLightRgb, scratchHazardYellow, 0.14f, 0.3f, 0.55f, 0, 0.9f)
        // Animated cheering crowd silhouettes in two staggered tiers
        for (i in -6..6) {
            val bob = abs(sin(timeSec * 4.2f + i * 1.3f)) * 0.22f
            drawMesh(meshes.limb, i * 1.15f, 0.95f + bob, -6.2f - (abs(i) % 2) * 0.7f, 0f, 0f, 0f,
                0.55f, 1.5f, 0.4f, vp, scratchCrowdDark, stage.rimLightRgb, stage.rimLightRgb, 0.04f, 0.1f, 0.8f, 0, 1f)
        }
        // Overhead industrial lighting truss & dual chain hangers
        drawMesh(meshes.box, 0f, 4.8f, -1.2f, 0f, 0f, 0f, 8.5f, 0.16f, 0.8f, vp,
            stage.keyLightRgb, stage.keyLightRgb, stage.keyLightRgb, 1.8f, 0.5f, 0.2f, 4, 1f)
        for (side in pairEdgesTemple) {
            drawMesh(meshes.cylinder, side, 6.2f, -1.2f, 0f, 0f, 0f, 0.07f, 2.8f, 0.07f, vp,
                scratchSteel, scratchSteel, scratchSteel, 0.08f, 0.92f, 0.28f, 3, 1f)
        }
    }

    private fun drawAncientTemple(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Stepped stone sanctuary base plinths + torii pillars
        for (side in pairEdgesTemple) {
            drawMesh(meshes.box, side, 0.28f, -4.8f, 0f, 0f, 0f, 1.25f, 0.56f, 1.25f, vp,
                scratchStoneDark, stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0.1f, 0.85f, 1, 1f)
            drawMesh(meshes.cylinder, side, 2.2f, -4.8f, 0f, 0f, 0f, 0.42f, 4.4f, 0.42f, vp,
                scratchToriiRed, stage.floorGridRgb, stage.rimLightRgb, 0.08f, 0.1f, 0.65f, 1, 1f)
            // Hanging swaying shrine lantern under the crossbeam
            val sway = sin(timeSec * 1.6f + side) * 4f
            drawMesh(meshes.cylinder, side * 0.62f, 2.85f, -4.35f, 0f, 0f, sway, 0.22f, 0.46f, 0.22f, vp,
                scratchLanternWarm, stage.keyLightRgb, scratchLanternWarm, 1.25f + 0.2f * sin(timeSec * 4.5f + side), 0.1f, 0.4f, 4, 0.96f)
        }
        // Main torii lintel + secondary tie beam + upturned end caps
        drawMesh(meshes.box, 0f, 4.2f, -4.8f, 0f, 0f, 0f, 8.6f, 0.42f, 0.55f, vp,
            scratchToriiTop, stage.floorGridRgb, stage.rimLightRgb, 0.08f, 0.1f, 0.6f, 1, 1f)
        drawMesh(meshes.box, 0f, 4.52f, -4.8f, 0f, 0f, 0f, 9.2f, 0.18f, 0.72f, vp,
            scratchToriiBeam, stage.floorGridRgb, stage.rimLightRgb, 0.06f, 0.2f, 0.68f, 0, 1f)
        drawMesh(meshes.box, 0f, 3.4f, -4.8f, 0f, 0f, 0f, 7.2f, 0.26f, 0.40f, vp,
            scratchToriiBeam, stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0.2f, 0.7f, 0, 1f)
        // Flanking stone braziers with flickering ember flame cores
        for (side in pairEdgesDojo) {
            drawMesh(meshes.cylinder, side, 0.58f, -4.2f, 0f, 0f, 0f, 0.48f, 1.16f, 0.48f, vp,
                scratchStoneDark, stage.floorGridRgb, scratchLanternWarm, 0.08f, 0.12f, 0.84f, 1, 1f)
            val flicker = 1.35f + 0.35f * sin(timeSec * 8.5f + side * 2f)
            drawMesh(meshes.cone, side, 1.38f, -4.2f, 0f, timeSec * 25f, 0f, 0.32f, 0.58f, 0.32f, vp,
                scratchMagmaGold, scratchMagmaCore, scratchMagmaEmis, flicker, 0f, 0.2f, 4, 0.92f)
        }
        // Subtle diagonal sanctuary sunbeams
        for (i in -1..1) {
            val sway = sin(timeSec * 0.5f + i) * 2f
            drawMesh(meshes.cylinder, i * 3.4f, 3.2f, -3.5f, 0f, 0f, -18f + sway, 1.1f, 7.5f, 1.1f, vp,
                stage.keyLightRgb, stage.keyLightRgb, stage.keyLightRgb, 0.85f, 0f, 0.9f, 4, 0.14f)
        }
    }

    private fun drawCyberStreet(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Wet asphalt lane divider reflectors
        for (i in -4..4) {
            val glowCol = if (i % 2 == 0) stage.floorGridRgb else stage.rimLightRgb
            drawMesh(meshes.box, i * 2.0f, 0.015f, -0.35f, 0f, 0f, 0f, 0.72f, 0.02f, 0.10f, vp,
                glowCol, glowCol, glowCol, 0.55f, 0.5f, 0.22f, 4, 0.9f)
        }
        // Layered neon storefronts + vertical signboard strips
        for (i in -3..3) {
            val bx = i * 2.8f
            val signColor = if (i % 2 == 0) stage.floorGridRgb else stage.rimLightRgb
            drawMesh(meshes.box, bx, 2.6f, -6.5f, 0f, 0f, 0f, 2.2f, 5.4f, 1.8f, vp,
                scratchCyberWall, stage.floorGridRgb, stage.rimLightRgb, 0.32f, 0.74f, 0.22f, 8, 1f)
            drawMesh(meshes.box, bx, 2.1f + abs(i % 2) * 0.8f, -5.5f, 0f, 0f, 0f, 1.4f, 0.45f, 0.12f, vp,
                stage.rimLightRgb, stage.floorGridRgb, signColor, 1.5f, 0.3f, 0.2f, 4, 1f)
            // Vertical neon accent banner on alternating buildings
            if (i % 2 != 0) {
                val pulse = 0.8f + 0.3f * sin(timeSec * 4f + i)
                drawMesh(meshes.box, bx + 0.95f, 2.9f, -5.35f, 0f, 0f, 0f, 0.26f, 2.2f, 0.10f, vp,
                    signColor, signColor, signColor, 1.45f * pulse, 0.2f, 0.2f, 4, 0.95f)
            }
        }
        // Overhead street gantry bar spanning the alley
        drawMesh(meshes.box, 0f, 4.9f, -4.6f, 0f, 0f, 0f, 17.5f, 0.12f, 0.16f, vp,
            scratchSteel, stage.floorGridRgb, stage.floorGridRgb, 0.35f, 0.86f, 0.28f, 3, 1f)
        // Hovercars gliding in opposing elevated lanes
        for (lane in 0..1) {
            val speed = if (lane == 0) 5.5f else -7.2f
            val carX = (((timeSec * speed + lane * 8f) % 22f) + 22f) % 22f - 11f
            val carZ = -3.8f - lane * 1.1f
            val carY = 1.0f + lane * 0.7f + sin(timeSec * 4f + lane) * 0.08f
            drawMesh(meshes.box, carX, carY, carZ, 0f, 0f, 0f, 1.6f, 0.42f, 0.72f, vp,
                scratchCarBody, stage.rimLightRgb, stage.rimLightRgb, 0.6f, 0.88f, 0.2f, 3, 1f)
            drawMesh(meshes.sphere, carX + (if (speed > 0) 0.75f else -0.75f), carY, carZ, 0f, 0f, 0f,
                0.24f, 0.16f, 0.55f, vp, stage.rimLightRgb, stage.rimLightRgb, stage.rimLightRgb, 1.8f, 0.2f, 0.2f, 4, 1f)
        }
    }

    private fun drawDesertRuins(stage: StageSpec, vp: FloatArray) {
        // Ancient sandstone colonnade with stepped bases & broken capitals
        for (i in desertXs.indices) {
            val x = desertXs[i]
            val h = desertHeights[i]
            val z = -5.0f - (i % 2) * 1.2f
            val tilt = (i - 2) * 3f
            drawMesh(meshes.box, x, 0.2f, z, 0f, 0f, 0f, 1.2f, 0.4f, 1.2f, vp,
                scratchDuneRock, stage.floorGridRgb, stage.rimLightRgb, 0.04f, 0.05f, 0.9f, 0, 1f)
            drawMesh(meshes.cylinder, x, h * 0.5f, z, 0f, 0f, tilt,
                0.72f, h, 0.72f, vp, scratchSandstone, stage.floorGridRgb,
                stage.rimLightRgb, 0.05f, 0.05f, 0.88f, 0, 1f)
        }
        // Central weathered sun obelisk with glowing gold apex rune
        drawMesh(meshes.box, 0f, 2.2f, -8.2f, 0f, 18f, 0f, 0.95f, 4.4f, 0.95f, vp,
            scratchSandstone, scratchGoldRune, scratchGoldRune, 0.10f, 0.12f, 0.82f, 1, 1f)
        drawMesh(meshes.cone, 0f, 4.9f, -8.2f, 0f, 18f, 0f, 0.65f, 1.05f, 0.65f, vp,
            scratchGoldRune, scratchGoldRune, scratchGoldRune, 1.05f, 0.75f, 0.22f, 4, 1f)
        // Distant pyramids framing the horizon
        drawMesh(meshes.cone, -5.5f, 3.5f, -12f, 0f, 45f, 0f, 9f, 7f, 9f, vp,
            scratchDuneRock, stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0.05f, 0.9f, 0, 1f)
        drawMesh(meshes.cone, 7.2f, 2.4f, -13.5f, 0f, 32f, 0f, 6.4f, 4.8f, 6.4f, vp,
            scratchSandstone, stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0.05f, 0.9f, 0, 1f)
    }

    private fun drawArcticBase(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Layered jagged glacier spires + pale snow ridge
        for (i in -3..3) {
            val h = 2.4f + abs(i % 2) * 1.8f
            val x = i * 2.7f
            drawMesh(meshes.cone, x, h * 0.5f, -5.6f, 0f, i * 25f, 0f, 1.3f, h, 1.3f, vp,
                scratchIceBlue, stage.rimLightRgb, stage.rimLightRgb, 0.22f, 0.65f, 0.14f, 3, 0.92f)
            drawMesh(meshes.cone, x + 0.95f, h * 0.28f, -4.6f, 0f, -i * 19f, 10f, 0.68f, h * 0.56f, 0.68f, vp,
                scratchGlacierPale, stage.rimLightRgb, stage.rimLightRgb, 0.14f, 0.55f, 0.18f, 3, 0.88f)
        }
        // Perimeter cryo bollards with cyan safety beacons
        for (x in pairEdgesFactory) {
            drawMesh(meshes.box, x, 0.36f, -3.7f, 0f, 0f, 0f, 0.42f, 0.72f, 0.32f, vp,
                scratchRadarSteel, stage.rimLightRgb, stage.rimLightRgb, 0.22f, 0.82f, 0.3f, 3, 1f)
            val pulse = 0.7f + 0.3f * sin(timeSec * 3.8f + x)
            drawMesh(meshes.box, x, 0.66f, -3.52f, 0f, 0f, 0f, 0.32f, 0.12f, 0.08f, vp,
                stage.rimLightRgb, stage.rimLightRgb, stage.rimLightRgb, 1.4f * pulse, 0.3f, 0.2f, 4, 1f)
        }
        // Rotating polar radar array + blinking mast beacon
        drawMesh(meshes.cylinder, 5.8f, 1.8f, -4.6f, 0f, 0f, 0f, 0.36f, 3.6f, 0.36f, vp,
            scratchRadarSteel, stage.rimLightRgb, stage.rimLightRgb, 0.2f, 0.85f, 0.3f, 3, 1f)
        drawMesh(meshes.box, 5.8f, 3.7f, -4.6f, 20f, timeSec * 45f, 0f, 1.6f, 0.55f, 0.18f, vp,
            stage.rimLightRgb, stage.floorGridRgb, stage.rimLightRgb, 0.9f, 0.8f, 0.2f, 3, 1f)
        drawMesh(meshes.sphere, 5.8f, 4.18f, -4.6f, 0f, 0f, 0f, 0.14f, 0.14f, 0.14f, vp,
            stage.rimLightRgb, stage.rimLightRgb, stage.rimLightRgb, 1.5f + 0.4f * sin(timeSec * 6f), 0.2f, 0.2f, 4, 1f)
    }

    private fun drawVolcanicForge(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        val lavaPulse = 1.6f + 0.35f * sin(timeSec * 3f)
        // Molten magma river bed glowing below the arena ledge
        drawMesh(meshes.floorPlane, 0f, -0.35f, -4.5f, 0f, 0f, 0f, 26f, 1f, 14f, vp,
            scratchMagmaCore, scratchMagmaGold, scratchMagmaEmis, lavaPulse, 0.1f, 0.3f, 4, 1f)
        // Basalt foundry pillars + glowing furnace ribs & hanging chains
        for (i in forgePillars.indices) {
            val x = forgePillars[i]
            drawMesh(meshes.box, x, 2.2f, -5.2f, 0f, 12f, 0f, 1.1f, 4.8f, 1.1f, vp,
                scratchObsidian, stage.floorGridRgb, stage.rimLightRgb, 0.3f, 0.3f, 0.7f, 4, 1f)
            drawMesh(meshes.box, x, 1.4f + (i % 2) * 0.9f, -4.6f, 0f, 12f, 0f, 0.72f, 0.14f, 0.12f, vp,
                scratchMagmaGold, scratchMagmaCore, scratchMagmaEmis, lavaPulse * 1.15f, 0.2f, 0.3f, 4, 1f)
            if (i == 0 || i == forgePillars.lastIndex) {
                drawMesh(meshes.cylinder, x * 0.76f, 4.4f, -4.0f, 0f, 0f, 0f, 0.08f, 4.2f, 0.08f, vp,
                    scratchSteel, scratchMagmaEmis, scratchMagmaEmis, 0.28f, 0.88f, 0.35f, 3, 1f)
            }
        }
        // Central elevated obsidian forge anvil monolith
        drawMesh(meshes.box, 0f, 0.55f, -4.6f, 0f, 0f, 0f, 2.4f, 1.1f, 1.2f, vp,
            scratchObsidian, scratchMagmaCore, scratchMagmaEmis, 0.45f, 0.55f, 0.58f, 3, 1f)
        drawMesh(meshes.ring, 0f, 2.2f, -6.2f, 12f, timeSec * 12f, 0f, 2.4f, 2.4f, 0.16f, vp,
            scratchMagmaCore, scratchMagmaGold, scratchMagmaEmis, lavaPulse * 0.85f, 0.3f, 0.25f, 4, 0.9f)
    }

    private fun drawSkyDojo(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Rising solar sanctuary halo resting behind drifting cloud banks
        drawMesh(meshes.ring, 0f, 2.8f, -11.5f, 0f, 0f, timeSec * 4f, 4.2f, 4.2f, 0.12f, vp,
            scratchSunHalo, stage.keyLightRgb, scratchSunHalo, 0.85f, 0.1f, 0.3f, 4, 0.72f)
        // Twin wooden balustrade pillars with warm paper lanterns & crimson banners
        for (x in pairEdgesDojo) {
            drawMesh(meshes.cylinder, x, 1.2f, -4.2f, 0f, 0f, 0f, 0.26f, 2.4f, 0.26f, vp,
                scratchDojoWood, stage.floorGridRgb, stage.keyLightRgb, 0.1f, 0.1f, 0.65f, 1, 1f)
            val sway = sin(timeSec * 1.4f + x) * 3.5f
            drawMesh(meshes.sphere, x, 2.58f, -4.2f, 0f, 0f, 0f, 0.30f, 0.36f, 0.30f, vp,
                scratchLanternWarm, stage.keyLightRgb, scratchLanternWarm, 1.15f + 0.15f * sin(timeSec * 3f + x), 0.1f, 0.45f, 4, 0.95f)
            drawMesh(meshes.box, x * 0.86f, 1.65f, -4.3f, 0f, 0f, sway, 0.42f, 1.45f, 0.05f, vp,
                scratchToriiRed, scratchSunHalo, scratchToriiRed, 0.12f, 0.05f, 0.8f, 1, 0.94f)
        }
        // Horizontal wooden railing connecting the terrace
        drawMesh(meshes.box, 0f, 0.65f, -4.2f, 0f, 0f, 0f, 12.6f, 0.14f, 0.16f, vp,
            scratchDojoWood, stage.keyLightRgb, stage.keyLightRgb, 0.06f, 0.1f, 0.72f, 1, 1f)
        // Drifting layered cloud banks beneath the sky platform
        for (i in -4..4) {
            val cx = (((i * 3.5f + timeSec * 0.9f + 12f) % 24f) - 12f)
            drawMesh(meshes.sphere, cx, -1.3f - abs(i % 2) * 0.4f, -5.5f - (abs(i) % 3) * 1.4f, 0f, 0f, 0f,
                3.4f, 0.9f, 2.2f, vp, scratchCloudWarm, stage.keyLightRgb,
                stage.keyLightRgb, 0.18f, 0f, 0.9f, 0, 0.86f)
        }
    }

    private fun drawIndustrialFactory(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Conveyor bed + hazard-yellow front trim bollards
        drawMesh(meshes.box, 0f, 0.35f, -4.3f, 0f, 0f, 0f, 16f, 0.5f, 1.4f, vp,
            scratchFactoryMetal, stage.floorGridRgb, stage.floorGridRgb, 0.15f, 0.85f, 0.35f, 3, 1f)
        drawMesh(meshes.box, 0f, 0.16f, -3.55f, 0f, 0f, 0f, 16f, 0.10f, 0.12f, vp,
            scratchHazardYellow, stage.floorGridRgb, scratchHazardYellow, 0.16f, 0.4f, 0.45f, 0, 1f)
        for (i in 0..4) {
            val crateX = (((timeSec * 2.2f + i * 3.4f) % 17f) - 8.5f)
            drawMesh(meshes.box, crateX, 0.92f, -4.3f, 0f, 0f, 0f, 0.85f, 0.75f, 0.85f, vp,
                scratchCrateAmber, stage.floorGridRgb, stage.floorGridRgb, 0.12f, 0.7f, 0.4f, 3, 1f)
        }
        // Dual counter-rotating turbine gears + overhead pressure pipe
        drawMesh(meshes.cylinder, 0f, 4.7f, -6.0f, 0f, 0f, 90f, 0.28f, 16.5f, 0.28f, vp,
            scratchSteel, stage.floorGridRgb, stage.rimLightRgb, 0.12f, 0.88f, 0.32f, 3, 1f)
        for (side in pairEdgesFactory) {
            drawMesh(meshes.ring, side, 2.9f, -6.2f, 90f, 0f, timeSec * 38f * if (side > 0) 1f else -1f,
                1.8f, 1.8f, 0.35f, vp, scratchSteel, stage.floorGridRgb,
                stage.rimLightRgb, 0.2f, 0.9f, 0.28f, 3, 1f)
            val strobe = if (sin(timeSec * 7f + side) > 0.4f) 1.75f else 0.25f
            drawMesh(meshes.sphere, side, 4.25f, -5.8f, 0f, 0f, 0f, 0.16f, 0.16f, 0.16f, vp,
                scratchHazardYellow, scratchMagmaGold, scratchHazardYellow, strobe, 0.2f, 0.2f, 4, 1f)
        }
    }

    private fun drawJungleShrine(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Mossy stepped shrine dais + glowing jade monolith rune
        drawMesh(meshes.box, 0f, 0.32f, -5.6f, 0f, 0f, 0f, 4.8f, 0.64f, 2.6f, vp,
            scratchJungleStone, stage.floorGridRgb, stage.rimLightRgb, 0.12f, 0.08f, 0.86f, 1, 1f)
        drawMesh(meshes.box, 0f, 1.4f, -5.6f, 0f, 0f, 0f, 3.6f, 2.8f, 1.8f, vp,
            scratchJungleStone, stage.floorGridRgb, stage.rimLightRgb, 0.18f, 0.1f, 0.82f, 1, 1f)
        val runePulse = 0.95f + 0.45f * sin(timeSec * 2.2f)
        drawMesh(meshes.box, 0f, 1.75f, -4.64f, 0f, 0f, 0f, 0.45f, 1.45f, 0.12f, vp,
            scratchJadeGlow, stage.floorGridRgb, scratchJadeGlow, 1.35f * runePulse, 0.25f, 0.2f, 4, 0.95f)
        // Orbiting emerald spirit firefly orbs around the altar
        for (i in 0 until 3) {
            val ang = timeSec * 0.9f + i * 2.094f
            drawMesh(meshes.sphere, cos(ang) * 2.15f, 2.0f + sin(timeSec * 2.1f + i) * 0.45f, -4.6f + sin(ang) * 0.55f,
                0f, 0f, 0f, 0.12f, 0.12f, 0.12f, vp, scratchJadeGlow, scratchJadeGlow, scratchJadeGlow, 1.85f, 0.1f, 0.2f, 4, 1f)
        }
        // Swaying canopy trunks & layered foliage crowns
        for (i in -3..3) {
            if (i == 0) continue
            val sway = sin(timeSec * 1.4f + i) * 2.5f
            drawMesh(meshes.cylinder, i * 2.4f, 2.4f, -5.0f - abs(i) * 0.4f, 0f, 0f, sway,
                0.42f, 5.2f, 0.42f, vp, scratchBark, stage.floorGridRgb, stage.rimLightRgb, 0.05f, 0f, 0.9f, 0, 1f)
            drawMesh(meshes.sphere, i * 2.4f, 4.9f, -5.0f - abs(i) * 0.4f, 0f, 0f, 0f,
                2.5f, 1.6f, 2.2f, vp, scratchFoliage, stage.floorGridRgb, stage.rimLightRgb, 0.15f, 0f, 0.8f, 1, 1f)
        }
    }

    private fun drawSpaceStation(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Rotating orbital planet + glowing atmospheric horizon rim
        drawMesh(meshes.sphere, 3.8f, 2.6f, -13.5f, 12f, timeSec * 6f, 0f,
            8.2f, 8.2f, 8.2f, vp, scratchPlanetBlue, scratchPlanetLand,
            scratchPlanetRim, 0.55f, 0.15f, 0.45f, 4, 1f)
        // Concentric rotating station docking ring + inner cyan halo
        drawMesh(meshes.ring, 0f, 2.6f, -6.4f, 75f, timeSec * 14f, 0f,
            4.8f, 4.8f, 0.18f, vp, scratchStationHull, stage.floorGridRgb,
            stage.rimLightRgb, 0.55f, 0.88f, 0.24f, 3, 1f)
        drawMesh(meshes.ring, 0f, 2.6f, -6.3f, 75f, -timeSec * 22f, 0f,
            3.1f, 3.1f, 0.08f, vp, stage.floorGridRgb, stage.rimLightRgb,
            stage.floorGridRgb, 1.15f, 0.4f, 0.18f, 4, 0.82f)
        // Cantilevered viewport struts + angled solar collector wings
        for (x in pairEdgesSpace) {
            drawMesh(meshes.box, x, 2.4f, -4.6f, 0f, 0f, if (x < 0) 14f else -14f,
                0.48f, 5.2f, 0.48f, vp, scratchStationStrut, stage.floorGridRgb,
                stage.rimLightRgb, 0.35f, 0.92f, 0.22f, 3, 1f)
            drawMesh(meshes.box, x * 1.28f, 3.0f, -6.6f, 18f, if (x < 0) 16f else -16f, 0f,
                3.0f, 0.12f, 1.4f, vp, scratchSolarPanel, stage.floorGridRgb,
                stage.rimLightRgb, 0.28f, 0.88f, 0.18f, 3, 0.96f)
        }
        // Subtle cyan floor airlock docking bar
        drawMesh(meshes.box, 0f, 0.02f, -3.5f, 0f, 0f, 0f, 11.4f, 0.03f, 0.18f, vp,
            stage.floorGridRgb, stage.floorGridRgb, stage.floorGridRgb, 0.95f, 0.5f, 0.2f, 4, 0.92f)
    }

    private fun drawFinalThrone(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Stepped obsidian dais + monolith throne backrest
        drawMesh(meshes.box, 0f, 0.35f, -5.8f, 0f, 0f, 0f, 4.6f, 0.7f, 2.8f, vp,
            scratchThroneDark, stage.rimLightRgb, stage.rimLightRgb, 0.25f, 0.82f, 0.24f, 3, 1f)
        drawMesh(meshes.box, 0f, 1.6f, -5.8f, 0f, 0f, 0f, 2.2f, 3.4f, 1.2f, vp,
            scratchThroneDark, stage.rimLightRgb, stage.rimLightRgb, 0.55f, 0.85f, 0.18f, 3, 1f)
        // Counter-rotating astral halo rings framing the throne
        drawMesh(meshes.ring, 0f, 3.0f, -5.8f, 0f, timeSec * 36f, 25f, 2.4f, 2.4f, 0.25f, vp,
            stage.rimLightRgb, stage.floorGridRgb, stage.rimLightRgb, 1.6f, 0.4f, 0.2f, 4, 0.95f)
        drawMesh(meshes.ring, 0f, 3.0f, -5.8f, 22f, -timeSec * 24f, -30f, 3.3f, 3.3f, 0.12f, vp,
            stage.floorGridRgb, stage.rimLightRgb, stage.floorGridRgb, 1.2f, 0.4f, 0.2f, 4, 0.80f)
        // Twin flanking crown monolith spires
        for (side in pairEdgesFactory) {
            drawMesh(meshes.box, side, 2.6f, -5.6f, 0f, 0f, if (side < 0) -6f else 6f, 0.72f, 5.2f, 0.72f, vp,
                scratchThroneDark, stage.rimLightRgb, stage.rimLightRgb, 0.28f, 0.86f, 0.22f, 3, 1f)
            drawMesh(meshes.box, side, 4.3f, -5.6f, 0f, 0f, if (side < 0) -6f else 6f, 0.82f, 0.22f, 0.82f, vp,
                stage.rimLightRgb, stage.floorGridRgb, stage.rimLightRgb, 1.45f, 0.5f, 0.2f, 4, 1f)
        }
        // Orbiting void crystal shards
        for (i in 0 until 6) {
            val angle = timeSec * 0.55f + i * 1.05f
            val rx = cos(angle) * 6.4f
            val ry = 2.0f + sin(timeSec * 1.4f + i) * 0.55f
            val rz = -4.5f + sin(angle) * 2.2f
            drawMesh(meshes.cone, rx, ry, rz, timeSec * 25f, timeSec * 40f, 0f, 0.48f, 1.1f, 0.48f, vp,
                scratchVoidShard, stage.rimLightRgb, stage.rimLightRgb, 0.7f, 0.8f, 0.22f, 4, 1f)
        }
    }

    private fun drawRuinedSector(stage: StageSpec, vp: FloatArray, timeSec: Float) {
        // Broken street lane markings and wet reflective puddle trim
        for (i in -4..4) {
            drawMesh(
                meshes.box, i * 2.1f, 0.015f, -0.4f, 0f, (i % 2) * 2f, 0f,
                1.05f, 0.02f, 0.12f, vp,
                scratchLaneMark, stage.floorGridRgb,
                if (i < 0) scratchCyanNeon else scratchCrimsonNeon, 0.18f, 0.45f, 0.22f, 0, 0.85f
            )
        }

        // Fractured concrete curb barriers and angled rubble along perimeter
        for (i in ruinedCurbXs.indices) {
            val cx = ruinedCurbXs[i]
            drawMesh(
                meshes.box, cx, 0.24f, -3.55f + (i % 2) * 0.22f,
                (i % 3 - 1) * 4f, (i - 2) * 7f, (i % 2 * 2 - 1) * 8f,
                1.65f, 0.46f, 0.38f, vp,
                scratchWetConcrete, scratchSteel, if (cx < 0f) scratchBlueNeon else scratchCrimsonNeon,
                0.08f, 0.35f, 0.58f, 0, 1f
            )
        }

        // Toppled fractured concrete columns with exposed rebar at mid-depth
        for (i in ruinedColXs.indices) {
            val colX = ruinedColXs[i]
            val colH = ruinedColHs[i]
            val colTilt = ruinedColTilts[i]
            drawMesh(
                meshes.cylinder, colX, colH * 0.48f, -4.7f - (i % 2) * 0.7f,
                6f, 0f, colTilt, 0.38f, colH, 0.38f, vp,
                scratchWetConcrete, scratchSteel, stage.rimLightRgb, 0.05f, 0.3f, 0.65f, 0, 1f
            )
            drawMesh(
                meshes.box, colX, colH * 0.96f, -4.7f - (i % 2) * 0.7f,
                12f, 0f, colTilt * 1.3f, 0.04f, 0.65f, 0.04f, vp,
                scratchSteel, scratchSteel, scratchSteel, 0.05f, 0.88f, 0.32f, 3, 1f
            )
        }

        // Jagged tilted shattered skyscrapers with broken lit strips & flickering neon signs
        for (i in ruinedTowerXs.indices) {
            val tx = ruinedTowerXs[i]
            val th = ruinedTowerHs[i]
            val tilt = ruinedTowerTilts[i]
            val z = -7.0f - (i % 3) * 1.8f
            val sideColor = when {
                i < 4 -> if (i % 2 == 0) scratchCyanNeon else scratchBlueNeon
                else -> if (i % 2 == 0) scratchCrimsonNeon else scratchMagentaNeon
            }
            drawMesh(
                meshes.box, tx, th * 0.5f - 0.7f, z,
                0f, (i - 4) * 3.5f, tilt, 2.15f, th, 1.95f, vp,
                scratchRuinedTower, sideColor, sideColor, 0.24f, 0.78f, 0.20f, 8, 1f
            )
            // Snapped jagged rooftop slab + protruding rebar
            drawMesh(
                meshes.box, tx + tilt * 0.04f, th - 0.55f, z + 0.1f,
                10f, 18f, tilt * 1.6f, 1.35f, 0.75f, 1.15f, vp,
                scratchWetConcrete, sideColor, sideColor, 0.08f, 0.55f, 0.42f, 3, 1f
            )
            drawMesh(
                meshes.box, tx + tilt * 0.05f, th + 0.1f, z + 0.1f,
                -8f, 0f, tilt * 1.8f, 0.05f, 0.95f, 0.05f, vp,
                scratchSteel, scratchSteel, scratchSteel, 0.05f, 0.90f, 0.28f, 3, 1f
            )
            // Flickering tilted neon billboard/sign frame
            val rawFlicker = sin(timeSec * (5.5f + i * 2.1f) + i * 1.7f)
            val flicker = if (i % 3 == 1 && rawFlicker > 0.78f) 0.28f else 0.95f + 0.25f * sin(timeSec * 2.4f + i)
            drawMesh(
                meshes.box, tx, 2.5f + (i % 2) * 1.25f, z + 1.05f,
                0f, (i - 4) * 3.5f, tilt + if (i % 2 == 0) 9f else -13f,
                1.38f, 0.52f, 0.10f, vp,
                sideColor, sideColor, sideColor, 1.55f * flicker, 0.2f, 0.18f, 4, 0.94f
            )
        }

        // Translucent diagonal volumetric light shafts descending through the ruins
        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        for (i in ruinedShaftXs.indices) {
            val shaftRgb = if (i < 2) scratchBlueNeon else scratchCrimsonNeon
            val drift = sin(timeSec * 0.45f + i) * 1.5f
            drawMesh(
                meshes.cylinder, ruinedShaftXs[i], 3.8f, -4.6f - (i % 2) * 0.8f,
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
        val hasOrganicSway = stage.particleType == AmbientParticleType.SNOW ||
            stage.particleType == AmbientParticleType.CHERRY_BLOSSOM ||
            stage.particleType == AmbientParticleType.EMBERS ||
            stage.particleType == AmbientParticleType.STEAM_SPARKS ||
            isShatter
        for (i in 0 until activeCount) {
            if (updatePhysics) {
                val swayX = if (hasOrganicSway) sin(py[i] * 1.6f + i * 0.73f) * 0.36f else 0f
                val swayZ = if (hasOrganicSway) cos(px[i] * 0.9f + i * 0.41f) * 0.18f else 0f
                px[i] += (pvx[i] + swayX) * dtSec
                py[i] += pvy[i] * dtSec
                pz[i] += (pvz[i] + swayZ) * dtSec

                if (py[i] < 0f) py[i] = 6.5f
                if (py[i] > 6.6f) py[i] = 0.05f
                if (px[i] < -9.5f) px[i] = 9.5f
                if (px[i] > 9.5f) px[i] = -9.5f
                if (pz[i] < -6.5f) pz[i] = 3.0f
                if (pz[i] > 3.2f) pz[i] = -6.2f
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
