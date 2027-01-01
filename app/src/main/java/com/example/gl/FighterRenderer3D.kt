package com.example.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.ActionType
import com.example.model.FighterSilhouette
import com.example.model.FighterSpec
import com.example.model.FighterState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class FighterRenderer3D(
    private val meshes: MeshLibrary,
    private val shader: MainPbrShader,
    private val shadowShader: ShadowDepthShader,
    private val outlineShader: OutlineShader
) {
    private enum class RenderPass {
        PBR,
        SHADOW,
        OUTLINE
    }

    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val normalMat = FloatArray(9)
    private val rootMat = FloatArray(16)
    private val torsoMat = FloatArray(16)
    private val headMat = FloatArray(16)
    private val limbMat = FloatArray(16)

    private val pose = FighterPose()
    private val prevPose = FighterPose()
    private val scratchExGold = floatArrayOf(1f, 0.86f, 0.25f)
    private val scratchHotCore = FloatArray(3)
    private val scratchShadowBase = floatArrayOf(0.01f, 0.01f, 0.02f)
    private val scratchZeroRgb = floatArrayOf(0f, 0f, 0f)
    private val scratchLowGuard = floatArrayOf(1.0f, 0.32f, 0.12f)
    private val scratchShatter = floatArrayOf(1.0f, 0.25f, 0.15f)
    private val scratchBurstCyan = floatArrayOf(0.2f, 0.95f, 1f)
    private val scratchExRingGold = floatArrayOf(1f, 0.84f, 0.22f)
    private val scratchSteelTrim = floatArrayOf(0.75f, 0.78f, 0.84f)
    private val scratchGoldTrim = floatArrayOf(0.95f, 0.78f, 0.22f)
    private val scratchChromeRod = floatArrayOf(0.76f, 0.80f, 0.86f)
    private val scratchChromeArmRod = floatArrayOf(0.78f, 0.82f, 0.88f)
    private val scratchDarkBrow = floatArrayOf(0.08f, 0.08f, 0.11f)
    private val scratchDarkHair = floatArrayOf(0.08f, 0.08f, 0.10f)
    private val scratchDarkEye = floatArrayOf(0.07f, 0.07f, 0.09f)
    private val scratchTapeMuay = floatArrayOf(0.86f, 0.80f, 0.64f)
    private val scratchTapeBoxer = floatArrayOf(0.92f, 0.92f, 0.94f)
    private val scratchHotCyanCore = floatArrayOf(0.86f, 0.98f, 1.0f)
    private val scratchPairSides = floatArrayOf(-1f, 1f)

    fun drawGroundContactShadow(
        state: FighterState,
        vpMatrix: FloatArray,
        turntableAngle: Float? = null,
        hdrEncodeScale: Float = 1f,
        groundAoStrength: Float = 1.0f
    ) {
        val x = state.x
        val heightFade = (1f - state.y * 0.34f).coerceIn(0.28f, 1.0f)
        val radius = 0.72f * state.fighter.bodyScale[0] * (1f + state.y * 0.14f)
        val aoScale = 0.65f + 0.35f * groundAoStrength.coerceIn(0f, 1f)

        Matrix.setIdentityM(rootMat, 0)
        Matrix.translateM(rootMat, 0, x, 0.014f, state.z)
        turntableAngle?.let { Matrix.rotateM(rootMat, 0, it, 0f, 1f, 0f) }

        shader.use()
        GLES30.glUniform1f(shader.uHdrEncodeScaleLoc, hdrEncodeScale)

        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        drawPartPbr(
            parent = rootMat,
            mesh = meshes.floorPlane,
            tx = 0f, ty = 0f, tz = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = radius * 1.95f, sy = 1f, sz = radius * 1.35f,
            vp = vpMatrix,
            baseColor = scratchShadowBase,
            secondaryColor = scratchZeroRgb,
            emissiveColor = scratchZeroRgb,
            emissiveStrength = 0f,
            metalness = 0f,
            roughness = 1f,
            subsurface = 0f,
            patternType = 7,
            alpha = 0.62f * heightFade * aoScale
        )
        GLES30.glDepthMask(true)
    }

    fun drawFighterTrails(
        state: FighterState,
        vpMatrix: FloatArray,
        timeSec: Float
    ) {
        val samples = state.trailSamples
        if (samples.isEmpty()) return

        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

        for (sample in samples) {
            FighterPoseSolver.solvePoseAtSample(sample.action, sample.actionFrame, state, timeSec, pose)
            pose.auraGlow = maxOf(pose.auraGlow, 1.15f)
            drawFighterGeometry(
                state = state,
                vpMatrix = vpMatrix,
                timeSec = timeSec,
                isReflection = false,
                alpha = (sample.alpha * 0.42f).coerceIn(0.05f, 0.45f),
                turntableAngle = null,
                pass = RenderPass.PBR,
                solvePose = false,
                ghostTint = true,
                overrideX = sample.x,
                overrideY = sample.y,
                overrideZ = sample.z,
                overrideFacing = sample.facing
            )
        }

        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
    }

    fun drawFighter(
        state: FighterState,
        vpMatrix: FloatArray,
        timeSec: Float,
        isReflection: Boolean = false,
        alpha: Float = 1f,
        turntableAngle: Float? = null
    ) {
        drawFighterGeometry(
            state = state,
            vpMatrix = vpMatrix,
            timeSec = timeSec,
            isReflection = isReflection,
            alpha = alpha,
            turntableAngle = turntableAngle,
            pass = RenderPass.PBR,
            solvePose = true,
            ghostTint = false
        )
    }

    fun drawFighterShadow(
        state: FighterState,
        lightVpMatrix: FloatArray,
        timeSec: Float,
        turntableAngle: Float? = null
    ) {
        drawFighterGeometry(
            state = state,
            vpMatrix = lightVpMatrix,
            timeSec = timeSec,
            isReflection = false,
            alpha = 1f,
            turntableAngle = turntableAngle,
            pass = RenderPass.SHADOW,
            solvePose = true,
            ghostTint = false
        )
    }

    fun drawFighterOutline(
        state: FighterState,
        vpMatrix: FloatArray,
        timeSec: Float,
        outlineWidth: Float = 0.018f,
        turntableAngle: Float? = null,
        hdrEncodeScale: Float = 1f
    ) {
        outlineShader.use()
        GLES30.glUniformMatrix4fv(outlineShader.uVpLoc, 1, false, vpMatrix, 0)
        GLES30.glUniform1f(outlineShader.uOutlineWidthLoc, outlineWidth)
        GLES30.glUniform3f(outlineShader.uOutlineColorLoc, 0.04f, 0.04f, 0.07f)
        GLES30.glUniform1f(outlineShader.uHdrEncodeScaleLoc, hdrEncodeScale)

        GLES30.glCullFace(GLES30.GL_FRONT)
        drawFighterGeometry(
            state = state,
            vpMatrix = vpMatrix,
            timeSec = timeSec,
            isReflection = false,
            alpha = 1f,
            turntableAngle = turntableAngle,
            pass = RenderPass.OUTLINE,
            solvePose = true,
            ghostTint = false
        )
        GLES30.glCullFace(GLES30.GL_BACK)
    }

    fun drawSlashRibbon(
        state: FighterState,
        vpMatrix: FloatArray,
        isBloomPass: Boolean = false,
        turntableAngle: Float? = null
    ) {
        val action = state.action
        if (!action.isAttack || action == ActionType.GRAB) return

        val start = (action.startupFrames - 1).coerceAtLeast(0)
        val end = action.startupFrames + action.activeFrames + 2
        if (state.actionFrame !in start..end) return

        val progress = ((state.actionFrame - start).toFloat() / (end - start).coerceAtLeast(1)).coerceIn(0f, 1f)
        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
        if (fade <= 0.05f) return

        val spec = state.fighter
        val isEx = action == ActionType.EX_SPECIAL
        val energy = if (isEx) scratchExGold else spec.energyRgb
        val trim = if (isEx) spec.energyRgb else spec.secondaryTrimRgb
        val sy = spec.bodyScale[1]

        var offsetY = 1.15f * sy
        var tiltX = 0f
        var tiltZ = 0f
        var scale = 1.15f
        var sweepSpin = progress * 38f

        when (action) {
            ActionType.LIGHT_1, ActionType.LIGHT_2 -> {
                offsetY = 1.24f * sy
                tiltX = 12f
                tiltZ = if (action == ActionType.LIGHT_1) 14f else -18f
                scale = 0.95f
            }
            ActionType.LIGHT_3 -> {
                offsetY = 1.10f * sy
                tiltX = -16f
                tiltZ = 22f
                scale = 1.22f
            }
            ActionType.HEAVY -> {
                offsetY = 1.22f * sy
                tiltX = 20f
                tiltZ = -28f
                scale = 1.48f
            }
            ActionType.LOW_SWEEP -> {
                offsetY = 0.28f
                tiltX = 6f
                tiltZ = 8f
                scale = 1.32f
            }
            ActionType.ANTI_AIR_LAUNCHER -> {
                offsetY = 1.38f * sy
                tiltX = 72f
                tiltZ = 18f
                scale = 1.35f
            }
            ActionType.AIR_LIGHT, ActionType.AIR_HEAVY -> {
                offsetY = 0.98f * sy
                tiltX = -24f
                tiltZ = if (action == ActionType.AIR_HEAVY) 54f else -14f
                scale = if (action == ActionType.AIR_HEAVY) 1.38f else 1.05f
            }
            ActionType.AIR_SPECIAL, ActionType.SPECIAL, ActionType.EX_SPECIAL, ActionType.ULTIMATE -> {
                offsetY = 1.16f * sy
                tiltX = 18f
                tiltZ = 34f
                scale = when (action) {
                    ActionType.ULTIMATE -> 1.88f
                    ActionType.EX_SPECIAL -> 1.65f
                    else -> 1.45f
                }
                sweepSpin = progress * 90f
            }
            else -> {}
        }

        when (spec.silhouette) {
            FighterSilhouette.BLADE_ANDROID -> scale *= 1.22f
            FighterSilhouette.WAR_MACHINE -> scale *= 1.15f
            else -> {}
        }

        val yaw = turntableAngle ?: (if (state.facing >= 0f) 90f else -90f)
        val yawRad = Math.toRadians(yaw.toDouble())
        val forwardX = kotlin.math.sin(yawRad).toFloat()
        val forwardZ = kotlin.math.cos(yawRad).toFloat()
        Matrix.setIdentityM(rootMat, 0)
        Matrix.translateM(rootMat, 0, state.x + forwardX * 0.22f, state.y + offsetY, state.z + forwardZ * 0.22f)
        Matrix.rotateM(rootMat, 0, yaw + sweepSpin * (if (state.facing >= 0f) 1f else -1f), 0f, 1f, 0f)

        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(false)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

        drawPartPbr(
            parent = rootMat,
            mesh = meshes.slashArc,
            tx = 0f, ty = 0f, tz = 0f,
            rx = tiltX, ry = 0f, rz = tiltZ,
            sx = scale, sy = scale, sz = scale,
            vp = vpMatrix,
            baseColor = trim,
            secondaryColor = energy,
            emissiveColor = energy,
            emissiveStrength = if (isBloomPass) 2.7f else 1.8f,
            metalness = 0.1f,
            roughness = 0.15f,
            subsurface = 0f,
            patternType = 5,
            alpha = fade * 0.85f
        )

        // Crisp hot inner core ribbon for high-impact swings, launchers, EX, and ultimates
        if (action == ActionType.HEAVY ||
            action == ActionType.ANTI_AIR_LAUNCHER ||
            action == ActionType.AIR_HEAVY ||
            action == ActionType.EX_SPECIAL ||
            action == ActionType.ULTIMATE
        ) {
            scratchHotCore[0] = (energy[0] * 0.45f + 0.55f).coerceAtMost(1f)
            scratchHotCore[1] = (energy[1] * 0.45f + 0.55f).coerceAtMost(1f)
            scratchHotCore[2] = (energy[2] * 0.45f + 0.55f).coerceAtMost(1f)
            drawPartPbr(
                parent = rootMat,
                mesh = meshes.slashArc,
                tx = 0f, ty = 0f, tz = 0f,
                rx = tiltX, ry = -6f, rz = tiltZ,
                sx = scale * 0.82f, sy = scale * 0.72f, sz = scale * 0.82f,
                vp = vpMatrix,
                baseColor = scratchHotCore,
                secondaryColor = energy,
                emissiveColor = scratchHotCore,
                emissiveStrength = if (isBloomPass) 3.1f else 2.25f,
                metalness = 0.1f,
                roughness = 0.1f,
                subsurface = 0f,
                patternType = 5,
                alpha = fade * 0.74f
            )
            // Secondary trailing energy echo arc on heavy swings, launchers, EX Specials & Ultimates for cinematic impact depth
            if (action == ActionType.EX_SPECIAL ||
                action == ActionType.ULTIMATE ||
                action == ActionType.HEAVY ||
                action == ActionType.ANTI_AIR_LAUNCHER
            ) {
                val isSuper = action == ActionType.EX_SPECIAL || action == ActionType.ULTIMATE
                drawPartPbr(
                    parent = rootMat,
                    mesh = meshes.slashArc,
                    tx = 0f, ty = 0f, tz = 0f,
                    rx = tiltX + 10f, ry = if (isSuper) -20f else -14f, rz = tiltZ - 14f,
                    sx = scale * (if (isSuper) 1.18f else 1.09f),
                    sy = scale * (if (isSuper) 1.12f else 1.04f),
                    sz = scale * (if (isSuper) 1.18f else 1.09f),
                    vp = vpMatrix,
                    baseColor = trim,
                    secondaryColor = energy,
                    emissiveColor = energy,
                    emissiveStrength = if (isBloomPass) (if (isSuper) 2.25f else 1.65f) else (if (isSuper) 1.45f else 1.05f),
                    metalness = 0.1f,
                    roughness = 0.16f,
                    subsurface = 0f,
                    patternType = 5,
                    alpha = fade * (if (isSuper) 0.48f else 0.30f)
                )
            }
        }

        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawFighterGeometry(
        state: FighterState,
        vpMatrix: FloatArray,
        timeSec: Float,
        isReflection: Boolean,
        alpha: Float,
        turntableAngle: Float?,
        pass: RenderPass,
        solvePose: Boolean,
        ghostTint: Boolean,
        overrideX: Float? = null,
        overrideY: Float? = null,
        overrideZ: Float? = null,
        overrideFacing: Float? = null
    ) {
        val spec = state.fighter
        if (solvePose) {
            FighterPoseSolver.solveBlendedPose(state, timeSec, pose, prevPose)
        }

        val fx = overrideX ?: state.x
        val fy = overrideY ?: state.y
        val fz = overrideZ ?: state.z
        val fFacing = overrideFacing ?: state.facing

        Matrix.setIdentityM(rootMat, 0)
        if (isReflection) {
            Matrix.translateM(rootMat, 0, fx, -fy - 0.02f, fz)
            Matrix.scaleM(rootMat, 0, 1f, -1f, 1f)
        } else {
            Matrix.translateM(rootMat, 0, fx, fy, fz)
        }

        val yaw = turntableAngle ?: (if (fFacing >= 0f) 90f else -90f)
        Matrix.rotateM(rootMat, 0, yaw + pose.bodyYawExtra, 0f, 1f, 0f)

        val sx = spec.bodyScale[0]
        val sy = spec.bodyScale[1]
        val sz = spec.bodyScale[2]

        val hitFlash = if (state.action == ActionType.HITSTUN && (state.actionFrame % 4 < 2)) 0.65f else 0f
        val counterGlow = if (state.counterHitFrames > 0) 0.75f else 0f
        val guardBreakFlash = if (state.action == ActionType.GUARD_BREAK && (state.actionFrame % 6 < 3)) 0.55f else 0f
        val ultBoost = if (state.action == ActionType.ULTIMATE) 1.4f else if (state.action == ActionType.EX_SPECIAL) 1.0f else 0f
        val glow = (pose.auraGlow + state.auraPulse + ultBoost).coerceIn(0f, 2.6f)
        val ghostBoost = if (ghostTint) 1.3f else 0f

        val skin = if (ghostTint) spec.energyRgb else spec.skinRgb
        val primary = if (ghostTint) spec.energyRgb else spec.primaryOutfitRgb
        val trim = if (ghostTint) spec.energyRgb else spec.secondaryTrimRgb
        val energy = spec.energyRgb

        // 1. Pelvis / Belt
        System.arraycopy(rootMat, 0, torsoMat, 0, 16)
        Matrix.translateM(torsoMat, 0, 0f, pose.hipY * sy, 0f)
        Matrix.rotateM(torsoMat, 0, pose.hipPitch, 1f, 0f, 0f)
        drawPart(
            pass = pass,
            parent = torsoMat,
            mesh = meshes.box,
            tx = 0f, ty = 0f, tz = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 0.42f * sx, sy = 0.22f * sy, sz = 0.28f * sz,
            vp = vpMatrix,
            baseColor = if (spec.silhouette == FighterSilhouette.BARE_BOXER || spec.silhouette == FighterSilhouette.TRIBAL_MMA) primary else trim,
            secondaryColor = trim,
            emissiveColor = energy,
            emissiveStrength = hitFlash + guardBreakFlash + ghostBoost,
            metalness = spec.metalness * 0.5f,
            roughness = spec.roughness,
            subsurface = 0f,
            patternType = 1,
            alpha = alpha
        )

        // 2. Sculpted Athletic Torso
        Matrix.rotateM(torsoMat, 0, pose.torsoTwist, 0f, 1f, 0f)
        Matrix.rotateM(torsoMat, 0, pose.torsoLean, 1f, 0f, 0f)

        val chestBaseColor = when (spec.silhouette) {
            FighterSilhouette.BARE_BOXER, FighterSilhouette.TRIBAL_MMA -> skin
            else -> primary
        }
        val chestSss = if (!ghostTint && (spec.silhouette == FighterSilhouette.BARE_BOXER || spec.silhouette == FighterSilhouette.TRIBAL_MMA)) 0.7f else 0f
        val chestPattern = when (spec.silhouette) {
            FighterSilhouette.ARMORED_WRESTLER, FighterSilhouette.MECH_BRAWLER,
            FighterSilhouette.BLADE_ANDROID, FighterSilhouette.WAR_MACHINE -> 3
            FighterSilhouette.KARATE_GI, FighterSilhouette.TAEKWONDO_DOBOK, FighterSilhouette.CYBER_NINJA -> 1
            else -> 0
        }

        drawPart(
            pass = pass,
            parent = torsoMat,
            mesh = meshes.torsoArmor,
            tx = 0f, ty = 0.34f * sy, tz = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 0.52f * sx, sy = 0.50f * sy, sz = 0.36f * sz,
            vp = vpMatrix,
            baseColor = chestBaseColor,
            secondaryColor = trim,
            emissiveColor = energy,
            emissiveStrength = hitFlash + guardBreakFlash + counterGlow + ghostBoost + if (spec.silhouette == FighterSilhouette.ARMORED_WRESTLER) 0.25f else 0f,
            metalness = if (chestPattern == 3) spec.metalness else 0.08f,
            roughness = spec.roughness,
            subsurface = chestSss,
            patternType = chestPattern,
            alpha = alpha
        )

        drawTorsoAccessories(pass, state, spec, sx, sy, sz, vpMatrix, timeSec, glow + ghostBoost, alpha, ghostTint)

        // 3. Sculpted Head + Jaw/Brow/Visor/Cloth Tails
        System.arraycopy(torsoMat, 0, headMat, 0, 16)
        Matrix.translateM(headMat, 0, 0f, 0.70f * sy, 0.02f)
        Matrix.rotateM(headMat, 0, pose.headYaw, 0f, 1f, 0f)
        Matrix.rotateM(headMat, 0, pose.headPitch, 1f, 0f, 0f)

        val isAndroidHead = spec.silhouette == FighterSilhouette.BLADE_ANDROID || spec.silhouette == FighterSilhouette.WAR_MACHINE
        val headColor = if (spec.silhouette == FighterSilhouette.CYBER_NINJA || isAndroidHead) primary else skin
        drawPart(
            pass = pass,
            parent = headMat,
            mesh = meshes.sculptedHead,
            tx = 0f, ty = 0f, tz = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 0.28f, sy = 0.31f, sz = 0.29f,
            vp = vpMatrix,
            baseColor = headColor,
            secondaryColor = trim,
            emissiveColor = energy,
            emissiveStrength = hitFlash + guardBreakFlash + ghostBoost,
            metalness = if (isAndroidHead) spec.metalness else if (spec.silhouette == FighterSilhouette.CYBER_NINJA) 0.4f else 0.02f,
            roughness = if (isAndroidHead) spec.roughness else if (spec.silhouette == FighterSilhouette.CYBER_NINJA) 0.35f else 0.58f,
            subsurface = if (ghostTint || spec.silhouette == FighterSilhouette.CYBER_NINJA || isAndroidHead) 0f else 0.85f,
            patternType = if (isAndroidHead) 3 else 0,
            alpha = alpha
        )
        drawHeadAccessories(pass, state, spec, vpMatrix, timeSec, glow + ghostBoost, alpha)

        // 4. Arms & Gauntlets
        val bladeSurge = when (state.action) {
            ActionType.ULTIMATE, ActionType.EX_SPECIAL -> 1.85f
            ActionType.SPECIAL, ActionType.AIR_SPECIAL -> 1.65f
            ActionType.HEAVY, ActionType.AIR_HEAVY, ActionType.ANTI_AIR_LAUNCHER -> 1.45f
            ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.LIGHT_3, ActionType.AIR_LIGHT, ActionType.LOW_SWEEP -> 1.25f
            else -> 1.0f
        }
        drawArm(
            pass = pass, isFront = true, spec = spec, sx = sx, sy = sy, sz = sz,
            shoulderPitch = pose.frontShoulderPitch, shoulderRoll = pose.frontShoulderRoll,
            elbowPitch = pose.frontElbowPitch, wristPitch = pose.frontWristPitch,
            vp = vpMatrix, glow = glow, hitFlash = hitFlash + guardBreakFlash + ghostBoost,
            alpha = alpha, ghostTint = ghostTint, bladeSurge = bladeSurge
        )
        drawArm(
            pass = pass, isFront = false, spec = spec, sx = sx, sy = sy, sz = sz,
            shoulderPitch = pose.backShoulderPitch, shoulderRoll = pose.backShoulderRoll,
            elbowPitch = pose.backElbowPitch, wristPitch = pose.backWristPitch,
            vp = vpMatrix, glow = glow, hitFlash = hitFlash + guardBreakFlash + ghostBoost,
            alpha = alpha, ghostTint = ghostTint, bladeSurge = 1.0f
        )

        // 5. Legs & Combat Boots
        drawLeg(
            pass = pass, isFront = true, spec = spec, sx = sx, sy = sy, sz = sz,
            hipPitch = pose.frontHipPitch, kneePitch = pose.frontKneePitch, anklePitch = pose.frontAnklePitch,
            vp = vpMatrix, glow = glow, hitFlash = hitFlash + guardBreakFlash + ghostBoost, alpha = alpha, ghostTint = ghostTint
        )
        drawLeg(
            pass = pass, isFront = false, spec = spec, sx = sx, sy = sy, sz = sz,
            hipPitch = pose.backHipPitch, kneePitch = pose.backKneePitch, anklePitch = pose.backAnklePitch,
            vp = vpMatrix, glow = glow, hitFlash = hitFlash + guardBreakFlash + ghostBoost, alpha = alpha, ghostTint = ghostTint
        )

        // 6. Block Energy Shield / Guard Break Shatter / EX & Ultimate Ring
        if (pass == RenderPass.PBR && !isReflection && !ghostTint) {
            if (state.action == ActionType.BLOCK) {
                val lowGuard = state.guardMeter < 35f
                val shieldColor = if (lowGuard) scratchLowGuard else energy
                val pulse = if (lowGuard) 1.5f + 0.8f * abs(sin(timeSec * 14f)) else 1.4f
                val isPerfect = state.perfectBlockFlashFrames > 0
                drawPart(
                    pass = pass,
                    parent = rootMat,
                    mesh = meshes.ring,
                    tx = 0f, ty = 1.15f * sy, tz = 0.58f,
                    rx = 90f, ry = 0f, rz = timeSec * 120f,
                    sx = 0.62f, sy = 0.62f, sz = 0.62f,
                    vp = vpMatrix,
                    baseColor = shieldColor,
                    secondaryColor = shieldColor,
                    emissiveColor = shieldColor,
                    emissiveStrength = if (isPerfect) 2.6f else pulse,
                    metalness = 0.1f,
                    roughness = 0.2f,
                    subsurface = 0f,
                    patternType = 4,
                    alpha = 0.72f
                )
                if (isPerfect) {
                    drawPart(
                        pass = pass,
                        parent = rootMat,
                        mesh = meshes.ring,
                        tx = 0f, ty = 1.15f * sy, tz = 0.62f,
                        rx = 90f, ry = 0f, rz = -timeSec * 220f,
                        sx = 0.88f, sy = 0.88f, sz = 0.48f,
                        vp = vpMatrix,
                        baseColor = scratchHotCyanCore,
                        secondaryColor = energy,
                        emissiveColor = scratchHotCyanCore,
                        emissiveStrength = 2.9f,
                        metalness = 0.2f,
                        roughness = 0.12f,
                        subsurface = 0f,
                        patternType = 4,
                        alpha = 0.78f
                    )
                }
            } else if (state.action == ActionType.GUARD_BREAK) {
                val shatterColor = scratchShatter
                val expand = 0.85f + (state.actionFrame / 72f) * 0.45f
                val fade = (1f - state.actionFrame / 72f).coerceIn(0.15f, 0.9f)
                drawPart(
                    pass = pass,
                    parent = rootMat,
                    mesh = meshes.ring,
                    tx = 0f, ty = 1.08f * sy, tz = 0.1f,
                    rx = 18f, ry = timeSec * 240f, rz = 24f,
                    sx = expand, sy = 0.35f, sz = expand,
                    vp = vpMatrix,
                    baseColor = shatterColor,
                    secondaryColor = shatterColor,
                    emissiveColor = shatterColor,
                    emissiveStrength = 2.0f,
                    metalness = 0.1f,
                    roughness = 0.2f,
                    subsurface = 0f,
                    patternType = 4,
                    alpha = fade * 0.75f
                )
            } else if (state.action == ActionType.AETHER_BURST) {
                val p = (state.actionFrame.toFloat() / ActionType.AETHER_BURST.totalFrames.coerceAtLeast(1)).coerceIn(0f, 1f)
                val shellScale = 0.85f + p * 2.25f
                val fade = (1f - p).coerceIn(0.1f, 0.9f)
                drawPart(
                    pass = pass,
                    parent = rootMat,
                    mesh = meshes.ring,
                    tx = 0f, ty = 1.05f * sy, tz = 0f,
                    rx = 22f, ry = timeSec * 360f, rz = -22f,
                    sx = shellScale, sy = 0.42f, sz = shellScale,
                    vp = vpMatrix,
                    baseColor = scratchBurstCyan,
                    secondaryColor = energy,
                    emissiveColor = scratchBurstCyan,
                    emissiveStrength = 2.6f,
                    metalness = 0.2f,
                    roughness = 0.15f,
                    subsurface = 0f,
                    patternType = 4,
                    alpha = fade * 0.85f
                )
                drawPart(
                    pass = pass,
                    parent = rootMat,
                    mesh = meshes.ring,
                    tx = 0f, ty = 1.05f * sy, tz = 0f,
                    rx = -34f, ry = -timeSec * 320f, rz = 28f,
                    sx = shellScale * 0.78f, sy = 0.30f, sz = shellScale * 0.78f,
                    vp = vpMatrix,
                    baseColor = scratchHotCyanCore,
                    secondaryColor = scratchBurstCyan,
                    emissiveColor = scratchHotCyanCore,
                    emissiveStrength = 2.85f,
                    metalness = 0.2f,
                    roughness = 0.12f,
                    subsurface = 0f,
                    patternType = 4,
                    alpha = fade * 0.65f
                )
            } else if (state.isUltimateReady || state.action == ActionType.ULTIMATE || state.action == ActionType.EX_SPECIAL || state.auraPulse > 0.35f || state.overdriveActive) {
                val isEx = state.action == ActionType.EX_SPECIAL || state.overdriveActive
                val isActivePower = state.action == ActionType.ULTIMATE || isEx || state.auraPulse > 0.7f
                val ringCol = if (isEx) scratchExRingGold else energy
                val pulseScale = 0.95f + 0.12f * sin(timeSec * 6f)
                drawPart(
                    pass = pass,
                    parent = rootMat,
                    mesh = meshes.ring,
                    tx = 0f, ty = 0.08f, tz = 0f,
                    rx = 0f, ry = timeSec * 90f, rz = 0f,
                    sx = pulseScale, sy = 0.45f, sz = pulseScale,
                    vp = vpMatrix,
                    baseColor = ringCol,
                    secondaryColor = ringCol,
                    emissiveColor = ringCol,
                    emissiveStrength = if (isActivePower) 2.3f else 1.1f,
                    metalness = 0.2f,
                    roughness = 0.2f,
                    subsurface = 0f,
                    patternType = 4,
                    alpha = 0.85f
                )
                if (isActivePower) {
                    val haloScale = (if (state.action == ActionType.ULTIMATE) 1.18f else 1.02f) + 0.08f * sin(timeSec * 12f)
                    drawPart(
                        pass = pass,
                        parent = rootMat,
                        mesh = meshes.ring,
                        tx = 0f, ty = 1.12f * sy, tz = 0f,
                        rx = 16f, ry = -timeSec * 220f, rz = -14f,
                        sx = haloScale, sy = 0.24f, sz = haloScale,
                        vp = vpMatrix,
                        baseColor = ringCol,
                        secondaryColor = energy,
                        emissiveColor = ringCol,
                        emissiveStrength = 2.15f,
                        metalness = 0.2f,
                        roughness = 0.15f,
                        subsurface = 0f,
                        patternType = 4,
                        alpha = 0.56f
                    )
                    // Rising elemental aura energy spires orbiting fighter during Overdrive/EX/Ultimate
                    for (idx in 0..2) {
                        val orbitRad = timeSec * 4.2f + idx * 2.094395f
                        val ox = kotlin.math.cos(orbitRad) * 0.62f
                        val oz = kotlin.math.sin(orbitRad) * 0.52f
                        val oy = 0.65f * sy + sin(timeSec * 7.5f + idx * 1.9f) * 0.28f
                        drawPart(
                            pass = pass,
                            parent = rootMat,
                            mesh = meshes.cone,
                            tx = ox, ty = oy, tz = oz,
                            rx = 0f, ry = timeSec * 180f, rz = sin(orbitRad) * 18f,
                            sx = 0.085f, sy = 0.52f, sz = 0.085f,
                            vp = vpMatrix,
                            baseColor = ringCol,
                            secondaryColor = scratchHotCyanCore,
                            emissiveColor = ringCol,
                            emissiveStrength = 2.45f,
                            metalness = 0.1f,
                            roughness = 0.15f,
                            subsurface = 0.65f,
                            patternType = 4,
                            alpha = 0.54f
                        )
                    }
                }
            }
        }
    }

    private fun drawTorsoAccessories(
        pass: RenderPass,
        state: FighterState,
        spec: FighterSpec,
        sx: Float, sy: Float, sz: Float,
        vp: FloatArray,
        timeSec: Float,
        glow: Float,
        alpha: Float,
        ghostTint: Boolean
    ) {
        val velPitch = (-abs(state.vx) * 230f - abs(state.vz) * 140f - state.vy * 85f).coerceIn(-56f, 34f)
        val velRoll = (state.vz * 190f + sin(timeSec * 5.2f) * 8f).coerceIn(-28f, 28f)
        val fabricAlpha = alpha
        val cBase = if (ghostTint) spec.energyRgb else spec.secondaryTrimRgb

        when (spec.silhouette) {
            FighterSilhouette.KARATE_GI, FighterSilhouette.TAEKWONDO_DOBOK -> {
                drawPart(
                    pass, torsoMat, meshes.cylinder,
                    0f, 0.12f * sy, 0f, 0f, 0f, 0f,
                    0.46f * sx, 0.08f, 0.31f * sz, vp,
                    cBase, cBase, spec.energyRgb, glow * 0.2f,
                    0.15f, 0.6f, 0f, 1, fabricAlpha
                )
                // Layered crossed martial-arts chest lapel trim
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.box,
                        side * 0.08f * sx, 0.36f * sy, 0.165f * sz, 0f, 0f, side * -26f,
                        0.055f, 0.42f * sy, 0.03f, vp,
                        cBase, spec.energyRgb, spec.energyRgb, glow * 0.22f,
                        0.12f, 0.58f, 0f, 1, fabricAlpha
                    )
                }
                // Flowing belt tails via capeStrip
                GLES30.glDisable(GLES30.GL_CULL_FACE)
                drawPart(
                    pass, torsoMat, meshes.capeStrip,
                    0.10f * sx, 0.12f * sy, 0.16f * sz,
                    16f + velPitch * 0.55f, 0f, 10f + velRoll * 0.6f,
                    0.16f, 0.38f, 0.22f, vp,
                    cBase, spec.energyRgb, spec.energyRgb, glow * 0.35f,
                    0.1f, 0.6f, 0f, 1, fabricAlpha
                )
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }
            FighterSilhouette.ARMORED_WRESTLER -> {
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.shoulderPauldron,
                        side * 0.34f * sx, 0.50f * sy, 0f, 0f, 0f, side * -22f,
                        0.32f, 0.24f, 0.30f, vp,
                        spec.primaryOutfitRgb, cBase, spec.energyRgb, glow * 0.25f,
                        0.88f, 0.24f, 0f, 3, alpha
                    )
                }
                drawPart(
                    pass, torsoMat, meshes.box,
                    0f, 0.38f * sy, 0.17f * sz, 0f, 0f, 45f,
                    0.12f, 0.12f, 0.04f, vp,
                    spec.energyRgb, spec.energyRgb, spec.energyRgb, 1.4f + glow,
                    0.2f, 0.2f, 0f, 4, alpha
                )
                // Short battle waist cape
                GLES30.glDisable(GLES30.GL_CULL_FACE)
                drawPart(
                    pass, torsoMat, meshes.capeStrip,
                    0f, 0.14f * sy, -0.17f * sz,
                    -10f + velPitch * 0.65f, 0f, velRoll,
                    0.46f * sx, 0.52f * sy, 0.45f, vp,
                    cBase, spec.primaryOutfitRgb, spec.energyRgb, glow * 0.2f,
                    0.2f, 0.55f, 0f, 1, fabricAlpha
                )
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }
            FighterSilhouette.CYBER_NINJA -> {
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.shoulderPauldron,
                        side * 0.31f * sx, 0.52f * sy, 0f, 0f, 0f, side * -18f,
                        0.23f, 0.16f, 0.24f, vp,
                        spec.primaryOutfitRgb, cBase, spec.energyRgb, glow * 0.45f,
                        0.72f, 0.26f, 0f, 3, alpha
                    )
                }
                GLES30.glDisable(GLES30.GL_CULL_FACE)
                drawPart(
                    pass, torsoMat, meshes.capeStrip,
                    0f, 0.52f * sy, -0.18f * sz,
                    -18f + velPitch, 0f, velRoll,
                    0.34f, 0.85f * sy, 0.42f, vp,
                    cBase, spec.energyRgb, spec.energyRgb, 0.85f + glow,
                    0.28f, 0.32f, 0f, 4, fabricAlpha
                )
                GLES30.glEnable(GLES30.GL_CULL_FACE)
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.box,
                        side * 0.12f, 0.42f * sy, -0.18f * sz, 0f, 0f, side * 24f,
                        0.04f, 0.56f, 0.04f, vp,
                        scratchSteelTrim, spec.energyRgb, spec.energyRgb, 0.4f,
                        0.95f, 0.18f, 0f, 3, alpha
                    )
                }
            }
            FighterSilhouette.TRIBAL_MMA -> {
                drawPart(
                    pass, torsoMat, meshes.box,
                    0f, 0.40f * sy, 0.17f * sz, 0f, 0f, 25f,
                    0.26f * sx, 0.06f, 0.03f, vp,
                    cBase, spec.energyRgb, spec.energyRgb, 0.8f + glow,
                    0.1f, 0.4f, 0f, 4, alpha
                )
                // Crossed tribal totem sash & twin back dagger hilts
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.box,
                        side * 0.14f, 0.42f * sy, -0.175f * sz, 0f, 0f, side * -32f,
                        0.042f, 0.44f, 0.042f, vp,
                        scratchGoldTrim, spec.energyRgb, spec.energyRgb, 0.35f + glow * 0.25f,
                        0.76f, 0.28f, 0f, 3, alpha
                    )
                }
            }
            FighterSilhouette.MECH_BRAWLER -> {
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.shoulderPauldron,
                        side * 0.34f * sx, 0.52f * sy, 0f, 0f, 0f, side * -14f,
                        0.32f, 0.25f, 0.32f, vp,
                        spec.primaryOutfitRgb, cBase, spec.energyRgb, 0.65f + glow,
                        0.92f, 0.20f, 0f, 3, alpha
                    )
                    drawPart(
                        pass, torsoMat, meshes.cylinder,
                        side * 0.30f * sx, 0.54f * sy, -0.10f, 20f, 0f, side * -12f,
                        0.15f, 0.22f, 0.15f, vp,
                        spec.primaryOutfitRgb, cBase, spec.energyRgb, 0.8f + glow,
                        0.92f, 0.20f, 0f, 3, alpha
                    )
                }
            }
            FighterSilhouette.MUAY_THAI -> {
                drawPart(
                    pass, torsoMat, meshes.cylinder,
                    0f, 0.11f * sy, 0f, 0f, 0f, 0f,
                    0.44f * sx, 0.09f, 0.30f * sz, vp,
                    cBase, cBase, spec.energyRgb, 0.35f + glow * 0.2f,
                    0.5f, 0.35f, 0f, 1, alpha
                )
                GLES30.glDisable(GLES30.GL_CULL_FACE)
                drawPart(
                    pass, torsoMat, meshes.capeStrip,
                    0f, 0.11f * sy, -0.16f * sz,
                    -12f + velPitch * 0.55f, 0f, velRoll,
                    0.24f, 0.42f, 0.3f, vp,
                    cBase, spec.energyRgb, spec.energyRgb, 0.25f + glow * 0.3f,
                    0.2f, 0.45f, 0f, 1, fabricAlpha
                )
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }
            FighterSilhouette.BARE_BOXER -> {
                drawPart(
                    pass, torsoMat, meshes.cylinder,
                    0f, 0.10f * sy, 0f, 0f, 0f, 0f,
                    0.45f * sx, 0.09f, 0.30f * sz, vp,
                    scratchGoldTrim, spec.primaryOutfitRgb, spec.energyRgb, 0.2f,
                    0.85f, 0.25f, 0f, 3, alpha
                )
                // Championship belt center crest medallion
                drawPart(
                    pass, torsoMat, meshes.sphere,
                    0f, 0.10f * sy, 0.165f * sz, 0f, 0f, 0f,
                    0.12f, 0.09f, 0.05f, vp,
                    scratchGoldTrim, spec.energyRgb, spec.energyRgb, 0.65f + glow * 0.4f,
                    0.96f, 0.16f, 0f, 3, alpha
                )
            }
            FighterSilhouette.BLADE_ANDROID -> {
                // Sleek gold-trimmed ceramic pauldrons
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.shoulderPauldron,
                        side * 0.30f * sx, 0.52f * sy, 0f, -6f, 0f, side * -18f,
                        0.24f, 0.16f, 0.25f, vp,
                        spec.primaryOutfitRgb, cBase, spec.energyRgb, 0.25f + glow * 0.35f,
                        0.82f, 0.18f, 0f, 3, alpha
                    )
                    // Swept aerodynamic back winglet fins
                    drawPart(
                        pass, torsoMat, meshes.box,
                        side * 0.15f * sx, 0.48f * sy, -0.20f * sz, -26f, side * 18f, side * 22f,
                        0.045f, 0.46f, 0.14f, vp,
                        cBase, spec.primaryOutfitRgb, spec.energyRgb, 0.45f + glow * 0.4f,
                        0.88f, 0.18f, 0f, 3, alpha
                    )
                }
                // High sculpted gold neck collar
                drawPart(
                    pass, torsoMat, meshes.cylinder,
                    0f, 0.57f * sy, 0f, 0f, 0f, 0f,
                    0.22f * sx, 0.08f, 0.22f * sz, vp,
                    cBase, spec.primaryOutfitRgb, spec.energyRgb, 0.25f,
                    0.90f, 0.18f, 0f, 3, alpha
                )
                // Gold chest chevron + glowing blue energy core
                drawPart(
                    pass, torsoMat, meshes.box,
                    0f, 0.40f * sy, 0.175f * sz, 0f, 0f, 45f,
                    0.16f, 0.16f, 0.035f, vp,
                    cBase, cBase, spec.energyRgb, 0.4f,
                    0.92f, 0.16f, 0f, 3, alpha
                )
                drawPart(
                    pass, torsoMat, meshes.box,
                    0f, 0.40f * sy, 0.19f * sz, 0f, 0f, 45f,
                    0.095f, 0.095f, 0.03f, vp,
                    spec.energyRgb, spec.energyRgb, spec.energyRgb, 1.85f + glow,
                    0.15f, 0.12f, 0f, 4, alpha
                )
            }
            FighterSilhouette.WAR_MACHINE -> {
                val chromeRod = scratchChromeRod
                // Massive layered dark-chrome angular pauldrons + exposed shoulder hydraulic pistons
                for (side in scratchPairSides) {
                    drawPart(
                        pass, torsoMat, meshes.shoulderPauldron,
                        side * 0.37f * sx, 0.54f * sy, 0f, 0f, 0f, side * -12f,
                        0.38f, 0.28f, 0.36f, vp,
                        spec.primaryOutfitRgb, cBase, spec.energyRgb, 0.35f + glow * 0.4f,
                        0.95f, 0.18f, 0f, 3, alpha
                    )
                    drawPart(
                        pass, torsoMat, meshes.box,
                        side * 0.34f * sx, 0.66f * sy, 0f, 0f, 0f, side * -20f,
                        0.26f, 0.10f, 0.30f, vp,
                        cBase, spec.primaryOutfitRgb, spec.energyRgb, 0.25f,
                        0.94f, 0.16f, 0f, 3, alpha
                    )
                    // Exposed neck-to-shoulder hydraulic piston sleeve & bright chrome shaft
                    drawPart(
                        pass, torsoMat, meshes.cylinder,
                        side * 0.20f * sx, 0.58f * sy, 0.06f, 18f, 0f, side * -32f,
                        0.065f, 0.20f, 0.065f, vp,
                        cBase, spec.primaryOutfitRgb, spec.energyRgb, 0.15f,
                        0.92f, 0.22f, 0f, 3, alpha
                    )
                    drawPart(
                        pass, torsoMat, meshes.cylinder,
                        side * 0.25f * sx, 0.62f * sy, 0.05f, 18f, 0f, side * -32f,
                        0.036f, 0.24f, 0.036f, vp,
                        chromeRod, chromeRod, spec.energyRgb, 0.2f,
                        0.98f, 0.10f, 0f, 3, alpha
                    )
                    // Dorsal hydraulic cylinder pack
                    drawPart(
                        pass, torsoMat, meshes.cylinder,
                        side * 0.18f * sx, 0.46f * sy, -0.21f * sz, 14f, 0f, side * -8f,
                        0.10f, 0.34f, 0.10f, vp,
                        cBase, spec.primaryOutfitRgb, spec.energyRgb, 0.55f + glow * 0.4f,
                        0.94f, 0.18f, 0f, 3, alpha
                    )
                }
                // Broad chest reactor armor plate & glowing red core vent
                drawPart(
                    pass, torsoMat, meshes.box,
                    0f, 0.39f * sy, 0.18f * sz, 0f, 0f, 0f,
                    0.30f * sx, 0.16f, 0.06f, vp,
                    cBase, spec.primaryOutfitRgb, spec.energyRgb, 0.25f,
                    0.94f, 0.18f, 0f, 3, alpha
                )
                drawPart(
                    pass, torsoMat, meshes.box,
                    0f, 0.39f * sy, 0.205f * sz, 0f, 0f, 0f,
                    0.18f * sx, 0.065f, 0.03f, vp,
                    spec.energyRgb, spec.energyRgb, spec.energyRgb, 2.1f + glow,
                    0.15f, 0.12f, 0f, 4, alpha
                )
            }
        }
    }

    private fun drawHeadAccessories(
        pass: RenderPass,
        state: FighterState,
        spec: FighterSpec,
        vp: FloatArray,
        timeSec: Float,
        glow: Float,
        alpha: Float
    ) {
        val velTrail = (-abs(state.vx) * 210f - abs(state.vz) * 140f - state.vy * 70f).coerceIn(-48f, 32f)
        when (spec.silhouette) {
            FighterSilhouette.KARATE_GI, FighterSilhouette.TAEKWONDO_DOBOK, FighterSilhouette.MUAY_THAI -> {
                drawPart(
                    pass, headMat, meshes.cylinder,
                    0f, 0.06f, 0f, 0f, 0f, 0f,
                    0.26f, 0.055f, 0.27f, vp,
                    spec.secondaryTrimRgb, spec.energyRgb, spec.energyRgb, 0.3f + glow * 0.3f,
                    0.1f, 0.6f, 0f, 1, alpha
                )
                // Sculpted athletic hair spikes / swept crown above headband
                drawPart(
                    pass, headMat, meshes.sphere,
                    0f, 0.09f, -0.02f, 0f, 0f, 0f,
                    0.24f, 0.17f, 0.25f, vp,
                    scratchDarkHair, spec.secondaryTrimRgb, spec.energyRgb, 0f,
                    0.08f, 0.68f, 0f, 0, alpha
                )
                for (side in scratchPairSides) {
                    drawPart(
                        pass, headMat, meshes.cone,
                        side * 0.095f, 0.16f, -0.04f, -24f, 0f, side * -18f,
                        0.085f, 0.15f, 0.09f, vp,
                        scratchDarkHair, spec.secondaryTrimRgb, spec.energyRgb, 0f,
                        0.08f, 0.68f, 0f, 0, alpha
                    )
                }
                // Brow shadow ridge for sharper facial silhouette
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.03f, 0.115f, 8f, 0f, 0f,
                    0.17f, 0.025f, 0.06f, vp,
                    scratchDarkBrow, spec.secondaryTrimRgb, spec.energyRgb, 0f,
                    0.05f, 0.7f, 0f, 0, alpha
                )
                GLES30.glDisable(GLES30.GL_CULL_FACE)
                drawPart(
                    pass, headMat, meshes.capeStrip,
                    0f, 0.05f, -0.14f,
                    -20f + sin(timeSec * 6f) * 10f + velTrail, 0f, state.vz * 140f,
                    0.12f, 0.34f, 0.18f, vp,
                    spec.secondaryTrimRgb, spec.energyRgb, spec.energyRgb, 0.25f,
                    0.1f, 0.6f, 0f, 1, alpha
                )
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }
            FighterSilhouette.CYBER_NINJA, FighterSilhouette.MECH_BRAWLER -> {
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.03f, 0.11f, 0f, 0f, 0f,
                    0.22f, 0.065f, 0.09f, vp,
                    spec.energyRgb, spec.energyRgb, spec.energyRgb, 1.9f + glow,
                    0.4f, 0.15f, 0f, 4, alpha
                )
                // Ear antenna fins
                for (side in scratchPairSides) {
                    drawPart(
                        pass, headMat, meshes.cone,
                        side * 0.135f, 0.08f, -0.02f, -18f, 0f, side * -18f,
                        0.05f, 0.15f, 0.05f, vp,
                        spec.primaryOutfitRgb, spec.energyRgb, spec.energyRgb, 0.6f + glow * 0.4f,
                        0.85f, 0.2f, 0f, 3, alpha
                    )
                }
            }
            FighterSilhouette.ARMORED_WRESTLER -> {
                drawPart(
                    pass, headMat, meshes.cone,
                    0f, 0.15f, 0.02f, 15f, 0f, 0f,
                    0.10f, 0.14f, 0.14f, vp,
                    spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, 0.5f,
                    0.8f, 0.25f, 0f, 3, alpha
                )
                // Twin armored helmet side horns
                for (side in scratchPairSides) {
                    drawPart(
                        pass, headMat, meshes.cone,
                        side * 0.15f, 0.12f, 0.0f, 12f, 0f, side * -38f,
                        0.055f, 0.16f, 0.055f, vp,
                        scratchGoldTrim, spec.secondaryTrimRgb, spec.energyRgb, 0.35f,
                        0.92f, 0.20f, 0f, 3, alpha
                    )
                }
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.02f, 0.115f, 6f, 0f, 0f,
                    0.18f, 0.045f, 0.07f, vp,
                    spec.primaryOutfitRgb, spec.energyRgb, spec.energyRgb, 0.35f,
                    0.8f, 0.28f, 0f, 3, alpha
                )
            }
            FighterSilhouette.BLADE_ANDROID -> {
                // Sleek glowing blue twin-optic visor strip
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.025f, 0.118f, 4f, 0f, 0f,
                    0.22f, 0.042f, 0.075f, vp,
                    spec.energyRgb, spec.energyRgb, spec.energyRgb, 2.35f + glow,
                    0.15f, 0.10f, 0f, 4, alpha
                )
                // Swept gold crown crest
                drawPart(
                    pass, headMat, meshes.cone,
                    0f, 0.145f, -0.01f, -34f, 0f, 0f,
                    0.045f, 0.17f, 0.12f, vp,
                    spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, 0.35f,
                    0.92f, 0.16f, 0f, 3, alpha
                )
                // Slim gold temple stabilizers
                for (side in scratchPairSides) {
                    drawPart(
                        pass, headMat, meshes.box,
                        side * 0.135f, 0.03f, -0.01f, -14f, 0f, side * -12f,
                        0.03f, 0.13f, 0.07f, vp,
                        spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, 0.3f,
                        0.92f, 0.16f, 0f, 3, alpha
                    )
                }
            }
            FighterSilhouette.WAR_MACHINE -> {
                // Heavy angled brow armor plate & menacing jaw guard
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.095f, 0.04f, 12f, 0f, 0f,
                    0.28f, 0.085f, 0.28f, vp,
                    spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, 0.15f,
                    0.95f, 0.18f, 0f, 3, alpha
                )
                drawPart(
                    pass, headMat, meshes.box,
                    0f, -0.065f, 0.075f, -6f, 0f, 0f,
                    0.24f, 0.075f, 0.20f, vp,
                    spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, 0.15f,
                    0.94f, 0.20f, 0f, 3, alpha
                )
                // Glowing red visor slit
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.025f, 0.13f, 0f, 0f, 0f,
                    0.24f, 0.052f, 0.075f, vp,
                    spec.energyRgb, spec.energyRgb, spec.energyRgb, 2.65f + glow,
                    0.15f, 0.10f, 0f, 4, alpha
                )
                // Rugged side ear sensor pods
                for (side in scratchPairSides) {
                    drawPart(
                        pass, headMat, meshes.cylinder,
                        side * 0.155f, 0.02f, -0.01f, 0f, 0f, 90f,
                        0.085f, 0.065f, 0.085f, vp,
                        spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, 0.35f,
                        0.94f, 0.20f, 0f, 3, alpha
                    )
                }
            }
            else -> {
                drawPart(
                    pass, headMat, meshes.sphere,
                    0f, 0.06f, -0.02f, 0f, 0f, 0f,
                    0.255f, 0.20f, 0.26f, vp,
                    scratchDarkHair, spec.secondaryTrimRgb, spec.energyRgb, 0f,
                    0.05f, 0.72f, 0f, 0, alpha
                )
                // Swept crest tuft for distinct fighter silhouette
                drawPart(
                    pass, headMat, meshes.cone,
                    0f, 0.16f, 0.02f, 22f, 0f, 0f,
                    0.10f, 0.14f, 0.18f, vp,
                    scratchDarkHair, spec.secondaryTrimRgb, spec.energyRgb, 0f,
                    0.08f, 0.68f, 0f, 0, alpha
                )
                drawPart(
                    pass, headMat, meshes.box,
                    0f, 0.02f, 0.115f, 8f, 0f, 0f,
                    0.16f, 0.025f, 0.05f, vp,
                    scratchDarkEye, spec.secondaryTrimRgb, spec.energyRgb, 0f,
                    0.05f, 0.7f, 0f, 0, alpha
                )
            }
        }
    }

    private fun drawArm(
        pass: RenderPass,
        isFront: Boolean,
        spec: FighterSpec,
        sx: Float, sy: Float, sz: Float,
        shoulderPitch: Float,
        shoulderRoll: Float,
        elbowPitch: Float,
        wristPitch: Float,
        vp: FloatArray,
        glow: Float,
        hitFlash: Float,
        alpha: Float,
        ghostTint: Boolean,
        bladeSurge: Float = 1.0f
    ) {
        val side = if (isFront) 1f else -1f
        System.arraycopy(torsoMat, 0, limbMat, 0, 16)
        Matrix.translateM(limbMat, 0, side * 0.30f * sx, 0.50f * sy, 0f)
        Matrix.rotateM(limbMat, 0, shoulderPitch, 1f, 0f, 0f)
        Matrix.rotateM(limbMat, 0, shoulderRoll, 0f, 0f, 1f)

        val isMechArm = spec.silhouette == FighterSilhouette.MECH_BRAWLER || spec.silhouette == FighterSilhouette.WAR_MACHINE
        val isAndroidArm = spec.silhouette == FighterSilhouette.BLADE_ANDROID
        val armColor = when {
            ghostTint -> spec.energyRgb
            isMechArm || isAndroidArm -> spec.primaryOutfitRgb
            spec.silhouette == FighterSilhouette.CYBER_NINJA -> spec.primaryOutfitRgb
            else -> spec.skinRgb
        }
        val armThickness = when (spec.silhouette) {
            FighterSilhouette.WAR_MACHINE -> 0.17f
            FighterSilhouette.MECH_BRAWLER -> 0.155f
            FighterSilhouette.BLADE_ANDROID -> 0.118f
            else -> 0.125f
        }
        val chromeRod = scratchChromeArmRod

        drawPart(
            pass, limbMat, meshes.sphere,
            0f, 0f, 0f, 0f, 0f, 0f,
            armThickness * 1.12f * sx, armThickness * 1.12f, armThickness * 1.12f * sz, vp,
            if (isAndroidArm && !ghostTint) spec.secondaryTrimRgb else armColor,
            spec.secondaryTrimRgb, spec.energyRgb, hitFlash,
            if (isMechArm || isAndroidArm) spec.metalness else 0.08f,
            if (isMechArm || isAndroidArm) spec.roughness else 0.5f,
            if (ghostTint || isMechArm || isAndroidArm) 0f else 0.7f, 0, alpha
        )

        drawPart(
            pass, limbMat, meshes.limb,
            0f, -0.15f, 0f, 0f, 0f, 0f,
            armThickness * sx, 0.30f, armThickness * sz, vp,
            armColor, spec.secondaryTrimRgb, spec.energyRgb, hitFlash,
            if (isMechArm || isAndroidArm) spec.metalness else 0.08f,
            if (isMechArm || isAndroidArm) spec.roughness else 0.55f,
            if (ghostTint || isMechArm || isAndroidArm) 0f else 0.7f,
            if (isMechArm || isAndroidArm) 3 else 0, alpha
        )

        // Exposed upper-arm hydraulic piston for WAR_MACHINE
        if (spec.silhouette == FighterSilhouette.WAR_MACHINE) {
            drawPart(
                pass, limbMat, meshes.cylinder,
                side * 0.105f * sx, -0.10f, -0.04f, 0f, 0f, 0f,
                0.048f, 0.13f, 0.048f, vp,
                spec.secondaryTrimRgb, spec.primaryOutfitRgb, spec.energyRgb, hitFlash,
                0.94f, 0.20f, 0f, 3, alpha
            )
            drawPart(
                pass, limbMat, meshes.cylinder,
                side * 0.105f * sx, -0.20f, -0.04f, 0f, 0f, 0f,
                0.028f, 0.15f, 0.028f, vp,
                chromeRod, chromeRod, spec.energyRgb, hitFlash,
                0.98f, 0.10f, 0f, 3, alpha
            )
        }

        Matrix.translateM(limbMat, 0, 0f, -0.30f, 0f)
        Matrix.rotateM(limbMat, 0, elbowPitch, 1f, 0f, 0f)

        val forearmColor = when {
            ghostTint -> spec.energyRgb
            spec.silhouette == FighterSilhouette.MECH_BRAWLER -> spec.secondaryTrimRgb
            spec.silhouette == FighterSilhouette.WAR_MACHINE -> spec.primaryOutfitRgb
            spec.silhouette == FighterSilhouette.BLADE_ANDROID -> spec.primaryOutfitRgb
            spec.silhouette == FighterSilhouette.MUAY_THAI -> scratchTapeMuay
            spec.silhouette == FighterSilhouette.BARE_BOXER -> scratchTapeBoxer
            spec.silhouette == FighterSilhouette.ARMORED_WRESTLER -> spec.primaryOutfitRgb
            else -> armColor
        }
        drawPart(
            pass, limbMat, meshes.sphere,
            0f, 0f, 0f, 0f, 0f, 0f,
            armThickness * 1.05f * sx, armThickness * 1.05f, armThickness * 1.05f * sz, vp,
            if ((isAndroidArm || spec.silhouette == FighterSilhouette.WAR_MACHINE) && !ghostTint) spec.secondaryTrimRgb else forearmColor,
            spec.energyRgb, spec.energyRgb, hitFlash,
            if (isMechArm || isAndroidArm) spec.metalness else 0.2f,
            if (isMechArm || isAndroidArm) spec.roughness else 0.45f,
            if (isMechArm || isAndroidArm || ghostTint) 0f else 0.2f, 0, alpha
        )

        drawPart(
            pass, limbMat, meshes.limb,
            0f, -0.14f, 0f, 0f, 0f, 0f,
            (armThickness + 0.02f) * sx, 0.28f, (armThickness + 0.02f) * sz, vp,
            forearmColor, if (isAndroidArm) spec.secondaryTrimRgb else spec.energyRgb, spec.energyRgb, hitFlash + glow * 0.35f,
            if (isMechArm || isAndroidArm) spec.metalness else 0.25f,
            if (isMechArm || isAndroidArm) spec.roughness else 0.35f,
            if (isMechArm || isAndroidArm || ghostTint) 0f else 0.2f,
            if (isMechArm || isAndroidArm) 3 else 1, alpha
        )

        // Exposed forearm hydraulic piston for WAR_MACHINE
        if (spec.silhouette == FighterSilhouette.WAR_MACHINE) {
            drawPart(
                pass, limbMat, meshes.cylinder,
                side * 0.115f * sx, -0.13f, -0.03f, 0f, 0f, 0f,
                0.034f, 0.22f, 0.034f, vp,
                chromeRod, spec.secondaryTrimRgb, spec.energyRgb, hitFlash,
                0.98f, 0.10f, 0f, 3, alpha
            )
        }

        // Gold forearm blade emitter cuff for BLADE_ANDROID
        if (isAndroidArm) {
            drawPart(
                pass, limbMat, meshes.cylinder,
                0f, -0.22f, 0f, 0f, 0f, 0f,
                (armThickness + 0.038f) * sx, 0.07f, (armThickness + 0.038f) * sz, vp,
                if (ghostTint) spec.energyRgb else spec.secondaryTrimRgb, spec.energyRgb, spec.energyRgb, hitFlash + 0.35f,
                0.94f, 0.16f, 0f, 3, alpha
            )
        }

        // Articulated Gauntlet / Knuckle Fist with wrist rotation
        Matrix.translateM(limbMat, 0, 0f, -0.28f, 0f)
        Matrix.rotateM(limbMat, 0, wristPitch, 1f, 0f, 0f)
        val fistScale = when (spec.silhouette) {
            FighterSilhouette.BARE_BOXER -> 0.19f
            FighterSilhouette.WAR_MACHINE -> 0.23f
            FighterSilhouette.MECH_BRAWLER -> 0.21f
            FighterSilhouette.ARMORED_WRESTLER -> 0.18f
            FighterSilhouette.BLADE_ANDROID -> 0.135f
            else -> 0.145f
        }
        val fistColor = when {
            ghostTint -> spec.energyRgb
            spec.silhouette == FighterSilhouette.BARE_BOXER -> spec.primaryOutfitRgb
            spec.silhouette == FighterSilhouette.MECH_BRAWLER -> spec.energyRgb
            spec.silhouette == FighterSilhouette.WAR_MACHINE -> spec.secondaryTrimRgb
            else -> spec.secondaryTrimRgb
        }
        drawPart(
            pass, limbMat, meshes.gauntletHand,
            0f, -0.04f, 0.02f, 0f, 0f, 0f,
            fistScale * sx, fistScale * 1.15f, fistScale * sz, vp,
            fistColor, spec.energyRgb, spec.energyRgb, hitFlash + glow * 0.9f,
            if (isMechArm || isAndroidArm) spec.metalness else 0.32f, 0.22f, 0f, 3, alpha
        )

        // Glowing red knuckle vent on WAR_MACHINE heavy gauntlets
        if (spec.silhouette == FighterSilhouette.WAR_MACHINE && pass == RenderPass.PBR) {
            drawPartPbr(
                limbMat, meshes.box,
                0f, -0.09f, 0.09f * sz, 0f, 0f, 0f,
                fistScale * 0.85f * sx, 0.045f, 0.04f, vp,
                spec.energyRgb, spec.energyRgb, spec.energyRgb, 2.2f + glow,
                0.15f, 0.12f, 0f, 4, alpha
            )
        }

        // Permanently rendered glowing blue forearm energy blade on BLADE_ANDROID lead arm
        if (isAndroidArm && isFront && pass == RenderPass.PBR) {
            val bladeLen = 0.68f * bladeSurge
            val bladeEmissive = 2.65f + glow * 0.9f
            val hotCore = scratchHotCyanCore
            // Outer cyan plasma sheath
            drawPartPbr(
                limbMat, meshes.box,
                side * 0.068f * sx, -bladeLen * 0.42f, 0.02f, 0f, 0f, 0f,
                0.028f, bladeLen * 0.78f, 0.095f, vp,
                spec.energyRgb, hotCore, spec.energyRgb, bladeEmissive,
                0.1f, 0.08f, 0f, 4, (alpha * 0.92f).coerceIn(0.2f, 0.95f)
            )
            // Razor hot white-cyan inner spine
            drawPartPbr(
                limbMat, meshes.box,
                side * 0.068f * sx, -bladeLen * 0.42f, 0.02f, 0f, 0f, 0f,
                0.036f, bladeLen * 0.74f, 0.036f, vp,
                hotCore, hotCore, hotCore, bladeEmissive + 0.9f,
                0.05f, 0.05f, 0f, 4, alpha
            )
            // Tapered blade tip pointing along forearm extension (-Y)
            drawPartPbr(
                limbMat, meshes.cone,
                side * 0.068f * sx, -bladeLen * 0.89f, 0.02f, 180f, 0f, 0f,
                0.032f, bladeLen * 0.28f, 0.098f, vp,
                spec.energyRgb, hotCore, spec.energyRgb, bladeEmissive + 0.5f,
                0.1f, 0.08f, 0f, 4, (alpha * 0.94f).coerceIn(0.2f, 0.96f)
            )
        }
    }

    private fun drawLeg(
        pass: RenderPass,
        isFront: Boolean,
        spec: FighterSpec,
        sx: Float, sy: Float, sz: Float,
        hipPitch: Float,
        kneePitch: Float,
        anklePitch: Float,
        vp: FloatArray,
        glow: Float,
        hitFlash: Float,
        alpha: Float,
        ghostTint: Boolean
    ) {
        val side = if (isFront) 1f else -1f
        System.arraycopy(rootMat, 0, limbMat, 0, 16)
        Matrix.translateM(limbMat, 0, side * 0.14f * sx, (pose.hipY - 0.06f) * sy, 0f)
        Matrix.rotateM(limbMat, 0, hipPitch, 1f, 0f, 0f)

        val pantsColor = when {
            ghostTint -> spec.energyRgb
            spec.silhouette == FighterSilhouette.MUAY_THAI ||
                spec.silhouette == FighterSilhouette.BARE_BOXER ||
                spec.silhouette == FighterSilhouette.TRIBAL_MMA -> spec.skinRgb
            else -> spec.primaryOutfitRgb
        }
        val legSss = if (!ghostTint && pantsColor === spec.skinRgb) 0.6f else 0f

        drawPart(
            pass, limbMat, meshes.limb,
            0f, -0.22f * sy, 0f, 0f, 0f, 0f,
            0.175f * sx, 0.44f * sy, 0.175f * sz, vp,
            pantsColor, spec.secondaryTrimRgb, spec.energyRgb, hitFlash,
            spec.metalness * 0.4f, spec.roughness, legSss,
            if (legSss > 0f) 0 else 1, alpha
        )

        Matrix.translateM(limbMat, 0, 0f, -0.44f * sy, 0f)
        Matrix.rotateM(limbMat, 0, kneePitch, 1f, 0f, 0f)

        val shinColor = when {
            ghostTint -> spec.energyRgb
            spec.silhouette == FighterSilhouette.MUAY_THAI -> scratchTapeMuay
            spec.silhouette == FighterSilhouette.TAEKWONDO_DOBOK || spec.silhouette == FighterSilhouette.CYBER_NINJA -> spec.secondaryTrimRgb
            else -> pantsColor
        }
        val isAndroidLeg = spec.silhouette == FighterSilhouette.BLADE_ANDROID || spec.silhouette == FighterSilhouette.WAR_MACHINE
        drawPart(
            pass, limbMat, meshes.sphere,
            0f, 0f, 0f, 0f, 0f, 0f,
            0.15f * sx, 0.15f, 0.15f * sz, vp,
            if (isAndroidLeg && !ghostTint) spec.secondaryTrimRgb else shinColor,
            spec.energyRgb, spec.energyRgb, hitFlash,
            if (isAndroidLeg) spec.metalness else spec.metalness * 0.5f, spec.roughness, legSss * 0.5f, 0, alpha
        )

        drawPart(
            pass, limbMat, meshes.limb,
            0f, -0.22f * sy, 0f, 0f, 0f, 0f,
            0.14f * sx, 0.44f * sy, 0.14f * sz, vp,
            shinColor, spec.energyRgb, spec.energyRgb, hitFlash + glow * 0.25f,
            if (isAndroidLeg) spec.metalness else spec.metalness * 0.5f, spec.roughness, legSss * 0.5f,
            if (isAndroidLeg) 3 else 1, alpha
        )

        // Exposed calf hydraulic piston for WAR_MACHINE; glowing cyan shin trim for BLADE_ANDROID
        if (spec.silhouette == FighterSilhouette.WAR_MACHINE) {
            drawPart(
                pass, limbMat, meshes.cylinder,
                0f, -0.21f * sy, -0.095f * sz, 0f, 0f, 0f,
                0.042f, 0.30f * sy, 0.042f, vp,
                scratchChromeRod, spec.secondaryTrimRgb, spec.energyRgb, hitFlash,
                0.98f, 0.10f, 0f, 3, alpha
            )
        } else if (spec.silhouette == FighterSilhouette.BLADE_ANDROID && pass == RenderPass.PBR) {
            drawPartPbr(
                limbMat, meshes.box,
                side * 0.072f * sx, -0.20f * sy, 0.02f, 0f, 0f, 0f,
                0.018f, 0.24f * sy, 0.024f, vp,
                spec.energyRgb, spec.energyRgb, spec.energyRgb, 1.35f + glow * 0.4f,
                0.15f, 0.12f, 0f, 4, alpha
            )
        }

        // Ankle guard cuff + Sculpted Combat Boot with ankle pitch
        Matrix.translateM(limbMat, 0, 0f, -0.42f * sy, 0f)
        Matrix.rotateM(limbMat, 0, anklePitch, 1f, 0f, 0f)
        drawPart(
            pass, limbMat, meshes.cylinder,
            0f, 0.01f * sy, 0f, 0f, 0f, 0f,
            0.145f * sx, 0.08f, 0.145f * sz, vp,
            if (ghostTint) spec.energyRgb else spec.secondaryTrimRgb, spec.energyRgb, spec.energyRgb, hitFlash,
            0.35f, 0.4f, 0f, 3, alpha
        )
        drawPart(
            pass, limbMat, meshes.bootFoot,
            0f, -0.04f * sy, 0.06f, 0f, 0f, 0f,
            0.155f * sx, 0.12f, 0.27f * sz, vp,
            if (ghostTint) spec.energyRgb else spec.secondaryTrimRgb, spec.energyRgb, spec.energyRgb, hitFlash + glow * 0.25f,
            0.35f, 0.40f, 0f, 3, alpha
        )
    }

    private fun drawPart(
        pass: RenderPass,
        parent: FloatArray,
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
        subsurface: Float,
        patternType: Int,
        alpha: Float
    ) {
        when (pass) {
            RenderPass.PBR -> drawPartPbr(
                parent, mesh, tx, ty, tz, rx, ry, rz, sx, sy, sz, vp,
                baseColor, secondaryColor, emissiveColor, emissiveStrength,
                metalness, roughness, subsurface, patternType, alpha
            )
            RenderPass.SHADOW -> {
                buildModelMatrix(parent, tx, ty, tz, rx, ry, rz, sx, sy, sz)
                Matrix.multiplyMM(mvpMat, 0, vp, 0, modelMat, 0)
                GLES30.glUniformMatrix4fv(shadowShader.uLightMvpLoc, 1, false, mvpMat, 0)
                mesh.draw()
            }
            RenderPass.OUTLINE -> {
                buildModelMatrix(parent, tx, ty, tz, rx, ry, rz, sx, sy, sz)
                computeNormalMatrix(modelMat, normalMat)
                GLES30.glUniformMatrix4fv(outlineShader.uModelLoc, 1, false, modelMat, 0)
                GLES30.glUniformMatrix3fv(outlineShader.uNormalMatLoc, 1, false, normalMat, 0)
                mesh.draw()
            }
        }
    }

    private fun buildModelMatrix(
        parent: FloatArray,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        System.arraycopy(parent, 0, modelMat, 0, 16)
        Matrix.translateM(modelMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, sx, sy, sz)
    }

    private fun drawPartPbr(
        parent: FloatArray,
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
        subsurface: Float,
        patternType: Int,
        alpha: Float
    ) {
        buildModelMatrix(parent, tx, ty, tz, rx, ry, rz, sx, sy, sz)
        Matrix.multiplyMM(mvpMat, 0, vp, 0, modelMat, 0)
        computeNormalMatrix(modelMat, normalMat)

        GLES30.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMat, 0)
        GLES30.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMat, 0)
        GLES30.glUniformMatrix3fv(shader.uNormalMatLoc, 1, false, normalMat, 0)

        GLES30.glUniform3f(shader.uBaseColorLoc, baseColor[0], baseColor[1], baseColor[2])
        GLES30.glUniform3f(shader.uSecondaryColorLoc, secondaryColor[0], secondaryColor[1], secondaryColor[2])
        GLES30.glUniform3f(shader.uEmissiveColorLoc, emissiveColor[0], emissiveColor[1], emissiveColor[2])
        GLES30.glUniform1f(shader.uEmissiveStrengthLoc, emissiveStrength)
        GLES30.glUniform1f(shader.uMetalnessLoc, metalness)
        GLES30.glUniform1f(shader.uRoughnessLoc, roughness)
        GLES30.glUniform1f(shader.uSubsurfaceLoc, subsurface)
        GLES30.glUniform1i(shader.uPatternTypeLoc, patternType)
        GLES30.glUniform1f(shader.uAlphaLoc, alpha)

        mesh.draw()
    }

    private fun computeNormalMatrix(m: FloatArray, out: FloatArray) {
        val a00 = m[0]; val a01 = m[1]; val a02 = m[2]
        val a10 = m[4]; val a11 = m[5]; val a12 = m[6]
        val a20 = m[8]; val a21 = m[9]; val a22 = m[10]
        val b01 = a22 * a11 - a12 * a21
        val b11 = -a22 * a10 + a12 * a20
        val b21 = a21 * a10 - a11 * a20
        var det = a00 * b01 + a01 * b11 + a02 * b21
        if (abs(det) < 1e-6f) {
            out[0] = 1f; out[1] = 0f; out[2] = 0f
            out[3] = 0f; out[4] = 1f; out[5] = 0f
            out[6] = 0f; out[7] = 0f; out[8] = 1f
            return
        }
        det = 1f / det
        out[0] = b01 * det
        out[1] = b11 * det
        out[2] = b21 * det
        out[3] = (-a22 * a01 + a02 * a21) * det
        out[4] = (a22 * a00 - a02 * a20) * det
        out[5] = (-a21 * a00 + a01 * a20) * det
        out[6] = (a12 * a01 - a02 * a11) * det
        out[7] = (-a12 * a00 + a02 * a10) * det
        out[8] = (a11 * a00 - a01 * a10) * det
    }
}
