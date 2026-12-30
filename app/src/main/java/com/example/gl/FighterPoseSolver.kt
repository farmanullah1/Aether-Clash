package com.example.gl

import com.example.model.ActionType
import com.example.model.FighterSilhouette
import com.example.model.FighterState
import com.example.model.SpecialStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class FighterPose(
    var hipY: Float = 0.92f,
    var hipPitch: Float = 0f,
    var torsoTwist: Float = 18f,
    var torsoLean: Float = 6f,
    var headPitch: Float = 0f,
    var headYaw: Float = 0f,
    var frontShoulderPitch: Float = -42f,
    var frontShoulderRoll: Float = 18f,
    var frontElbowPitch: Float = -78f,
    var frontWristPitch: Float = 0f,
    var backShoulderPitch: Float = -35f,
    var backShoulderRoll: Float = -18f,
    var backElbowPitch: Float = -88f,
    var backWristPitch: Float = 0f,
    var frontHipPitch: Float = -18f,
    var frontKneePitch: Float = 26f,
    var frontAnklePitch: Float = 0f,
    var backHipPitch: Float = 20f,
    var backKneePitch: Float = 18f,
    var backAnklePitch: Float = 0f,
    var auraGlow: Float = 0.15f,
    var bodyYawExtra: Float = 0f
)

object FighterPoseSolver {

    fun solveBlendedPose(
        state: FighterState,
        timeSec: Float,
        poseOut: FighterPose,
        prevOut: FighterPose
    ) {
        solvePoseForAction(state.action, state.actionFrame, state, timeSec, poseOut)
        if (state.blendFrames > 0 && state.prevAction != state.action) {
            solvePoseForAction(state.prevAction, state.prevActionFrame, state, timeSec, prevOut)
            val weight = (1f - state.blendFrames / 5f).coerceIn(0f, 1f)
            lerpPose(prevOut, poseOut, weight)
        }
    }

    fun solvePoseAtSample(
        action: ActionType,
        actionFrame: Int,
        state: FighterState,
        timeSec: Float,
        poseOut: FighterPose
    ) {
        solvePoseForAction(action, actionFrame, state, timeSec, poseOut)
    }

    private fun lerpPose(from: FighterPose, to: FighterPose, t: Float) {
        fun mix(a: Float, b: Float) = a + (b - a) * t
        to.hipY = mix(from.hipY, to.hipY)
        to.hipPitch = mix(from.hipPitch, to.hipPitch)
        to.torsoTwist = mix(from.torsoTwist, to.torsoTwist)
        to.torsoLean = mix(from.torsoLean, to.torsoLean)
        to.headPitch = mix(from.headPitch, to.headPitch)
        to.headYaw = mix(from.headYaw, to.headYaw)
        to.frontShoulderPitch = mix(from.frontShoulderPitch, to.frontShoulderPitch)
        to.frontShoulderRoll = mix(from.frontShoulderRoll, to.frontShoulderRoll)
        to.frontElbowPitch = mix(from.frontElbowPitch, to.frontElbowPitch)
        to.frontWristPitch = mix(from.frontWristPitch, to.frontWristPitch)
        to.backShoulderPitch = mix(from.backShoulderPitch, to.backShoulderPitch)
        to.backShoulderRoll = mix(from.backShoulderRoll, to.backShoulderRoll)
        to.backElbowPitch = mix(from.backElbowPitch, to.backElbowPitch)
        to.backWristPitch = mix(from.backWristPitch, to.backWristPitch)
        to.frontHipPitch = mix(from.frontHipPitch, to.frontHipPitch)
        to.frontKneePitch = mix(from.frontKneePitch, to.frontKneePitch)
        to.frontAnklePitch = mix(from.frontAnklePitch, to.frontAnklePitch)
        to.backHipPitch = mix(from.backHipPitch, to.backHipPitch)
        to.backKneePitch = mix(from.backKneePitch, to.backKneePitch)
        to.backAnklePitch = mix(from.backAnklePitch, to.backAnklePitch)
        to.auraGlow = mix(from.auraGlow, to.auraGlow)
        to.bodyYawExtra = mix(from.bodyYawExtra, to.bodyYawExtra)
    }

    private fun solvePoseForAction(
        action: ActionType,
        f: Int,
        state: FighterState,
        timeSec: Float,
        out: FighterPose
    ) {
        val breath = sin(timeSec * 3.8f)

        out.hipY = 0.94f + breath * 0.015f
        out.hipPitch = 0f
        out.torsoTwist = 18f
        out.torsoLean = 8f
        out.headPitch = 0f
        out.headYaw = -10f
        out.frontShoulderPitch = -56f
        out.frontShoulderRoll = 16f
        out.frontElbowPitch = -82f
        out.frontWristPitch = 0f
        out.backShoulderPitch = -42f
        out.backShoulderRoll = -16f
        out.backElbowPitch = -92f
        out.backWristPitch = 0f
        out.frontHipPitch = -22f
        out.frontKneePitch = 28f
        out.frontAnklePitch = -6f
        out.backHipPitch = 24f
        out.backKneePitch = 22f
        out.backAnklePitch = -4f
        out.auraGlow = 0.15f
        out.bodyYawExtra = 0f

        when (action) {
            ActionType.IDLE -> {
                when (state.fighter.silhouette) {
                    FighterSilhouette.BARE_BOXER -> {
                        val weave = sin(timeSec * 5.2f)
                        out.hipY = 0.90f + abs(weave) * 0.025f
                        out.torsoTwist = 24f + weave * 12f
                        out.torsoLean = 12f
                        out.headYaw = -18f - weave * 6f
                        out.frontShoulderPitch = -74f + breath * 4f
                        out.frontShoulderRoll = -10f
                        out.frontElbowPitch = -108f
                        out.backShoulderPitch = -70f - breath * 4f
                        out.backShoulderRoll = 12f
                        out.backElbowPitch = -112f
                    }
                    FighterSilhouette.CYBER_NINJA, FighterSilhouette.TAEKWONDO_DOBOK -> {
                        out.hipY = 0.87f + breath * 0.014f
                        out.torsoTwist = 28f
                        out.torsoLean = 14f
                        out.headYaw = -22f
                        out.frontHipPitch = -32f
                        out.frontKneePitch = 42f
                        out.backHipPitch = 30f
                        out.backKneePitch = 26f
                        out.frontShoulderPitch = -48f + breath * 5f
                        out.frontElbowPitch = -64f
                        out.backShoulderPitch = -28f - breath * 4f
                        out.backElbowPitch = -98f
                    }
                    FighterSilhouette.ARMORED_WRESTLER, FighterSilhouette.MECH_BRAWLER, FighterSilhouette.TRIBAL_MMA -> {
                        out.hipY = 0.89f + breath * 0.012f
                        out.torsoTwist = 14f
                        out.torsoLean = 10f
                        out.headYaw = -10f
                        out.frontHipPitch = -28f
                        out.frontKneePitch = 36f
                        out.backHipPitch = 26f
                        out.backKneePitch = 28f
                        out.frontShoulderPitch = -50f + breath * 3f
                        out.frontShoulderRoll = 26f
                        out.frontElbowPitch = -76f
                        out.backShoulderPitch = -44f - breath * 3f
                        out.backShoulderRoll = -24f
                    }
                    FighterSilhouette.BLADE_ANDROID -> {
                        val poise = sin(timeSec * 4.4f)
                        out.hipY = 0.91f + poise * 0.014f
                        out.torsoTwist = 34f
                        out.torsoLean = 12f
                        out.headYaw = -26f
                        out.frontHipPitch = -28f
                        out.frontKneePitch = 36f
                        out.backHipPitch = 28f
                        out.backKneePitch = 22f
                        // Lead blade arm extended low-forward in sleek duelist guard
                        out.frontShoulderPitch = -74f + poise * 3f
                        out.frontShoulderRoll = 12f
                        out.frontElbowPitch = -32f
                        out.frontWristPitch = 10f
                        out.backShoulderPitch = -22f - poise * 3f
                        out.backShoulderRoll = -24f
                        out.backElbowPitch = -88f
                    }
                    FighterSilhouette.WAR_MACHINE -> {
                        val rumble = sin(timeSec * 3.1f)
                        out.hipY = 0.87f + rumble * 0.01f
                        out.torsoTwist = 12f
                        out.torsoLean = 16f
                        out.headPitch = 6f
                        out.headYaw = -8f
                        out.frontHipPitch = -30f
                        out.frontKneePitch = 38f
                        out.backHipPitch = 26f
                        out.backKneePitch = 30f
                        out.frontShoulderPitch = -48f + rumble * 2f
                        out.frontShoulderRoll = 34f
                        out.frontElbowPitch = -72f
                        out.backShoulderPitch = -38f - rumble * 2f
                        out.backShoulderRoll = -34f
                        out.backElbowPitch = -84f
                    }
                    else -> {
                        out.frontShoulderPitch = -54f + breath * 4f
                        out.backShoulderPitch = -44f - breath * 3f
                    }
                }
            }
            ActionType.WALK_FORWARD, ActionType.WALK_BACKWARD -> {
                val speed = if (action == ActionType.WALK_FORWARD) 9f else -8f
                val stride = sin(timeSec * speed)
                out.hipY = 0.93f + abs(stride) * 0.03f
                out.frontHipPitch = stride * 34f
                out.frontKneePitch = (20f + (-stride * 22f)).coerceAtLeast(4f)
                out.backHipPitch = -stride * 34f
                out.backKneePitch = (20f + (stride * 22f)).coerceAtLeast(4f)
                out.frontShoulderPitch = -50f - stride * 18f
                out.backShoulderPitch = -44f + stride * 18f
            }
            ActionType.RUN -> {
                val stride = sin(timeSec * 15f)
                out.hipY = 0.88f + abs(stride) * 0.04f
                out.torsoLean = 24f
                out.frontHipPitch = stride * 48f
                out.frontKneePitch = (32f - stride * 26f).coerceAtLeast(5f)
                out.backHipPitch = -stride * 48f
                out.backKneePitch = (32f + stride * 26f).coerceAtLeast(5f)
                out.frontShoulderPitch = -32f - stride * 32f
                out.backShoulderPitch = -32f + stride * 32f
            }
            ActionType.JUMP -> {
                out.hipY = 0.90f
                out.torsoLean = 10f
                out.frontHipPitch = -48f
                out.frontKneePitch = 76f
                out.backHipPitch = -26f
                out.backKneePitch = 64f
                out.frontShoulderPitch = -84f
                out.backShoulderPitch = -74f
            }
            ActionType.CROUCH -> {
                out.hipY = 0.62f
                out.torsoLean = 24f
                out.frontHipPitch = -64f
                out.frontKneePitch = 102f
                out.backHipPitch = -46f
                out.backKneePitch = 96f
                out.frontShoulderPitch = -68f
                out.frontElbowPitch = -98f
            }
            ActionType.BLOCK -> {
                out.hipY = 0.86f
                out.torsoTwist = 6f
                out.torsoLean = -6f
                out.frontShoulderPitch = -76f
                out.frontShoulderRoll = -24f
                out.frontElbowPitch = -95f
                out.backShoulderPitch = -76f
                out.backShoulderRoll = 24f
                out.backElbowPitch = -95f
                out.auraGlow = 0.7f
            }
            ActionType.DODGE -> {
                out.hipY = 0.74f
                out.torsoLean = 32f
                out.bodyYawExtra = (f.toFloat() / 14f) * 360f
                out.auraGlow = 0.85f
            }
            ActionType.SIDESTEP -> {
                val p = attackCurve(f, ActionType.SIDESTEP)
                out.hipY = 0.84f
                out.torsoLean = 16f
                out.torsoTwist = 34f * p
                out.bodyYawExtra = 46f * p
                out.frontHipPitch = -34f * p
                out.backHipPitch = 32f * p
                out.frontShoulderPitch = -72f
                out.backShoulderPitch = -64f
                out.auraGlow = 0.95f
            }
            ActionType.LIGHT_1 -> {
                val p = attackCurve(f, ActionType.LIGHT_1)
                out.torsoTwist = -22f * p
                out.torsoLean = 14f * p
                out.frontShoulderPitch = -56f - 44f * p
                out.frontElbowPitch = -82f + 78f * p
                out.frontWristPitch = 14f * p
                out.auraGlow = 0.45f * p
            }
            ActionType.LIGHT_2 -> {
                val p = attackCurve(f, ActionType.LIGHT_2)
                out.torsoTwist = 46f * p
                out.torsoLean = 16f * p
                out.backShoulderPitch = -42f - 58f * p
                out.backElbowPitch = -92f + 86f * p
                out.backWristPitch = 16f * p
                out.auraGlow = 0.65f * p
            }
            ActionType.LIGHT_3 -> {
                val p = attackCurve(f, ActionType.LIGHT_3)
                out.hipY = 0.96f + 0.14f * p
                out.torsoTwist = -45f * p
                out.frontHipPitch = -22f - 82f * p
                out.frontKneePitch = 28f - 22f * p
                out.frontAnklePitch = 28f * p
                out.auraGlow = 0.95f * p
            }
            ActionType.HEAVY -> {
                val p = attackCurve(f, ActionType.HEAVY)
                val windup = if (f < ActionType.HEAVY.startupFrames) -1f else 1f
                out.torsoTwist = if (windup < 0) -38f else 54f * p
                out.torsoLean = if (windup < 0) -14f else 28f * p
                out.frontShoulderPitch = if (windup < 0) -25f else -108f * p
                out.frontElbowPitch = if (windup < 0) -95f else -10f
                out.frontWristPitch = if (windup < 0) -12f else 18f * p
                out.auraGlow = 1.1f * p
            }
            ActionType.LOW_SWEEP -> {
                val p = attackCurve(f, ActionType.LOW_SWEEP)
                out.hipY = 0.48f
                out.torsoLean = -24f * p
                out.bodyYawExtra = 55f * p
                out.frontHipPitch = -88f * p
                out.frontKneePitch = 8f
                out.backHipPitch = -55f
                out.backKneePitch = 105f
                out.auraGlow = 0.85f * p
            }
            ActionType.ANTI_AIR_LAUNCHER -> {
                val p = attackCurve(f, ActionType.ANTI_AIR_LAUNCHER)
                out.hipY = 1.08f + 0.18f * p
                out.torsoLean = -16f * p
                out.torsoTwist = -35f * p
                out.frontShoulderPitch = -152f * p
                out.frontElbowPitch = -14f
                out.frontHipPitch = -68f * p
                out.auraGlow = 1.35f * p
            }
            ActionType.AIR_LIGHT -> {
                val p = attackCurve(f, ActionType.AIR_LIGHT)
                out.hipY = 0.92f
                out.torsoLean = 18f * p
                out.frontHipPitch = -74f * p
                out.frontKneePitch = 16f
                out.backHipPitch = -42f
                out.backKneePitch = 96f
                out.frontShoulderPitch = -68f
                out.auraGlow = 0.75f * p
            }
            ActionType.AIR_HEAVY -> {
                val p = attackCurve(f, ActionType.AIR_HEAVY)
                out.hipY = 0.96f
                out.torsoLean = 30f * p
                out.torsoTwist = 34f * p
                out.frontHipPitch = -82f * p
                out.frontKneePitch = 10f
                out.frontShoulderPitch = -112f * p
                out.frontElbowPitch = -16f
                out.auraGlow = 1.15f * p
            }
            ActionType.AIR_SPECIAL -> {
                val p = attackCurve(f, ActionType.AIR_SPECIAL)
                out.auraGlow = 1.7f * p
                when (state.fighter.specialStyle) {
                    SpecialStyle.THUNDER_PALM_PROJECTILE, SpecialStyle.PLASMA_FIST_BEAM -> {
                        out.torsoLean = 32f * p
                        out.frontShoulderPitch = -58f * p
                        out.backShoulderPitch = -58f * p
                        out.frontElbowPitch = -12f
                        out.backElbowPitch = -12f
                        out.frontHipPitch = -54f
                        out.frontKneePitch = 88f
                    }
                    SpecialStyle.ENERGY_BLADE_LUNGE -> {
                        out.torsoLean = 42f * p
                        out.torsoTwist = -42f * p
                        out.frontShoulderPitch = -112f * p
                        out.frontShoulderRoll = 18f
                        out.frontElbowPitch = -4f
                        out.backShoulderPitch = 28f * p
                        out.backShoulderRoll = -34f
                        out.frontHipPitch = -46f
                        out.frontKneePitch = 68f
                        out.backHipPitch = 34f
                        out.backKneePitch = 52f
                    }
                    SpecialStyle.HYDRAULIC_OVERDRIVE -> {
                        out.torsoLean = 46f * p
                        out.torsoTwist = 58f * p
                        out.frontShoulderPitch = -74f * p
                        out.frontElbowPitch = -14f
                        out.backShoulderPitch = 38f * p
                        out.frontHipPitch = -64f
                        out.frontKneePitch = 82f
                    }
                    else -> {
                        out.torsoLean = 38f
                        out.bodyYawExtra = (f.toFloat() / ActionType.AIR_SPECIAL.totalFrames) * 540f
                        out.frontHipPitch = -92f
                        out.frontKneePitch = 10f
                        out.backHipPitch = -35f
                        out.backKneePitch = 90f
                    }
                }
            }
            ActionType.SPECIAL, ActionType.EX_SPECIAL -> {
                val p = attackCurve(f, action)
                val isEx = action == ActionType.EX_SPECIAL
                out.auraGlow = (if (isEx) 2.25f else 1.6f) * p
                when (state.fighter.specialStyle) {
                    SpecialStyle.THUNDER_PALM_PROJECTILE, SpecialStyle.PLASMA_FIST_BEAM -> {
                        out.torsoTwist = if (isEx) 14f else 6f
                        out.torsoLean = (if (isEx) 28f else 22f) * p
                        out.frontShoulderPitch = -94f * p
                        out.frontElbowPitch = -8f
                        out.backShoulderPitch = -90f * p
                        out.backElbowPitch = -10f
                    }
                    SpecialStyle.KNEE_STRIKE_RUSH, SpecialStyle.SPINNING_KICK_BARRAGE -> {
                        out.hipY = 1.05f + 0.12f * sin(f * 0.6f)
                        out.bodyYawExtra = (f.toFloat() / action.totalFrames.coerceAtLeast(1)) * (if (isEx) 720f else 540f)
                        out.frontHipPitch = -95f
                        out.frontKneePitch = 12f
                    }
                    SpecialStyle.GROUND_SLAM_AOE -> {
                        out.hipY = 0.94f + sin(p * PI.toFloat()) * (if (isEx) 0.68f else 0.55f)
                        out.torsoLean = 35f * p
                        out.frontShoulderPitch = -135f + 95f * p
                        out.backShoulderPitch = -135f + 95f * p
                    }
                    SpecialStyle.SHADOW_STEP_TELEPORT -> {
                        out.torsoLean = 28f
                        out.bodyYawExtra = f * 24f
                    }
                    SpecialStyle.HAYMAKER_ARMOR_BREAK -> {
                        out.torsoTwist = 68f * p
                        out.frontShoulderPitch = -98f * p
                        out.frontElbowPitch = -22f
                    }
                    SpecialStyle.GUILLOTINE_CHOKE_GRAB -> {
                        out.torsoLean = 24f * p
                        out.frontShoulderPitch = -86f * p
                        out.backShoulderPitch = -86f * p
                        out.frontElbowPitch = -64f
                        out.backElbowPitch = -64f
                    }
                    SpecialStyle.ENERGY_BLADE_LUNGE -> {
                        val slashSwing = if (f < 15) -1f else 1f
                        out.hipY = 0.88f + 0.14f * p
                        out.torsoLean = 34f * p
                        out.torsoTwist = slashSwing * 48f * p
                        out.frontShoulderPitch = -102f * p
                        out.frontShoulderRoll = slashSwing * 24f * p
                        out.frontElbowPitch = -6f
                        out.frontWristPitch = 16f * p
                        out.backShoulderPitch = 26f * p
                        out.backShoulderRoll = -30f
                        out.frontHipPitch = -38f * p
                        out.backHipPitch = 40f * p
                    }
                    SpecialStyle.HYDRAULIC_OVERDRIVE -> {
                        val windup = f < action.startupFrames
                        out.hipY = if (windup) 0.82f else 0.86f
                        out.torsoTwist = if (windup) -56f else 78f * p
                        out.torsoLean = if (windup) -18f else 36f * p
                        out.frontShoulderPitch = if (windup) -12f else -106f * p
                        out.frontShoulderRoll = if (windup) 48f else 10f
                        out.frontElbowPitch = if (windup) -108f else -8f
                        out.frontWristPitch = if (windup) -16f else 22f * p
                        out.backShoulderPitch = if (windup) -68f else 34f * p
                        out.backElbowPitch = -92f
                    }
                }
            }
            ActionType.GRAB -> {
                val p = attackCurve(f, ActionType.GRAB)
                out.torsoLean = 18f * p
                out.frontShoulderPitch = -88f * p
                out.backShoulderPitch = -88f * p
                out.frontElbowPitch = -35f
                out.backElbowPitch = -35f
                out.auraGlow = 0.7f * p
            }
            ActionType.ULTIMATE -> {
                val p = attackCurve(f, ActionType.ULTIMATE)
                out.hipY = 1.06f + 0.16f * p
                out.torsoTwist = sin(f * 0.45f) * 45f
                out.torsoLean = 20f * p
                out.frontShoulderPitch = -112f * p
                out.backShoulderPitch = -96f * p
                out.frontElbowPitch = -12f
                out.backElbowPitch = -16f
                out.frontHipPitch = -55f * p
                out.auraGlow = 2.2f
            }
            ActionType.HITSTUN -> {
                out.hipY = 0.88f
                out.torsoLean = -24f
                out.headPitch = -22f
                out.frontShoulderPitch = -25f
                out.backShoulderPitch = -20f
            }
            ActionType.BLOCKSTUN -> {
                out.hipY = 0.84f
                out.torsoLean = -12f
                out.frontShoulderPitch = -82f
                out.backShoulderPitch = -82f
                out.frontElbowPitch = -102f
                out.backElbowPitch = -102f
                out.auraGlow = 0.9f
            }
            ActionType.GUARD_BREAK -> {
                val sway = sin(f * 0.25f) * 14f
                out.hipY = 0.82f
                out.torsoLean = -30f
                out.torsoTwist = sway
                out.headPitch = -26f
                out.frontShoulderPitch = -32f
                out.frontShoulderRoll = 56f
                out.frontElbowPitch = -18f
                out.backShoulderPitch = -32f
                out.backShoulderRoll = -56f
                out.backElbowPitch = -18f
                out.auraGlow = 0.4f
            }
            ActionType.KNOCKDOWN -> {
                out.hipY = 0.24f
                out.hipPitch = -82f
                out.torsoLean = -12f
                out.frontShoulderPitch = -18f
                out.backShoulderPitch = -18f
                out.frontElbowPitch = -15f
                out.backElbowPitch = -15f
            }
            ActionType.WAKEUP_ROLL -> {
                val t = (f.toFloat() / ActionType.WAKEUP_ROLL.totalFrames.coerceAtLeast(1)).coerceIn(0f, 1f)
                out.hipY = 0.54f + sin(t * PI.toFloat()) * 0.22f
                out.torsoLean = 48f
                out.bodyYawExtra = t * 360f
                out.frontHipPitch = -68f
                out.frontKneePitch = 104f
                out.backHipPitch = -58f
                out.backKneePitch = 98f
                out.frontShoulderPitch = -80f
                out.backShoulderPitch = -80f
                out.frontElbowPitch = -105f
                out.backElbowPitch = -105f
                out.auraGlow = 0.95f
            }
            ActionType.AETHER_BURST -> {
                val p = attackCurve(f, ActionType.AETHER_BURST)
                out.hipY = 1.04f + 0.12f * p
                out.torsoLean = -16f * p
                out.torsoTwist = 0f
                out.headPitch = -22f * p
                out.headYaw = 0f
                out.frontShoulderPitch = -86f * p
                out.frontShoulderRoll = 78f * p
                out.frontElbowPitch = -12f
                out.backShoulderPitch = -86f * p
                out.backShoulderRoll = -78f * p
                out.backElbowPitch = -12f
                out.frontHipPitch = -26f
                out.backHipPitch = 26f
                out.auraGlow = 2.4f
            }
            ActionType.VICTORY -> {
                val pulse = sin(timeSec * 3.2f)
                out.headYaw = 0f
                out.torsoTwist = 0f
                out.auraGlow = 0.95f + 0.35f * sin(timeSec * 5f)
                when (state.fighter.silhouette) {
                    FighterSilhouette.BARE_BOXER -> {
                        // Champion double-fist raise with slight back lean
                        out.hipY = 1.00f + pulse * 0.015f
                        out.torsoLean = -8f
                        out.frontShoulderPitch = -158f
                        out.frontShoulderRoll = 22f
                        out.frontElbowPitch = -32f
                        out.backShoulderPitch = -154f
                        out.backShoulderRoll = -22f
                        out.backElbowPitch = -36f
                    }
                    FighterSilhouette.CYBER_NINJA -> {
                        // Crossed-arm stoic crouch-rise silhouette
                        out.hipY = 0.95f + pulse * 0.01f
                        out.torsoTwist = 26f
                        out.torsoLean = 6f
                        out.headPitch = -8f
                        out.headYaw = -22f
                        out.frontShoulderPitch = -78f
                        out.frontShoulderRoll = -34f
                        out.frontElbowPitch = -112f
                        out.backShoulderPitch = -72f
                        out.backShoulderRoll = 30f
                        out.backElbowPitch = -108f
                    }
                    FighterSilhouette.BLADE_ANDROID -> {
                        // Elevated blade salute poised skyward
                        out.hipY = 1.02f + pulse * 0.018f
                        out.torsoTwist = -18f
                        out.torsoLean = -6f
                        out.frontShoulderPitch = -132f
                        out.frontShoulderRoll = 28f
                        out.frontElbowPitch = -22f
                        out.backShoulderPitch = -34f
                        out.backShoulderRoll = -32f
                        out.backElbowPitch = -48f
                        out.auraGlow = 1.35f + 0.35f * pulse
                    }
                    FighterSilhouette.ARMORED_WRESTLER, FighterSilhouette.MECH_BRAWLER -> {
                        // Chest-beating power flex
                        out.hipY = 0.96f
                        out.torsoLean = -10f
                        out.frontHipPitch = -16f
                        out.backHipPitch = 16f
                        out.frontShoulderPitch = -102f
                        out.frontShoulderRoll = 48f
                        out.frontElbowPitch = -92f
                        out.backShoulderPitch = -102f
                        out.backShoulderRoll = -48f
                        out.backElbowPitch = -92f
                    }
                    FighterSilhouette.TAEKWONDO_DOBOK -> {
                        // High crane salute stance
                        out.hipY = 1.00f
                        out.torsoTwist = 16f
                        out.frontHipPitch = -58f
                        out.frontKneePitch = 78f
                        out.frontShoulderPitch = -126f
                        out.frontElbowPitch = -46f
                        out.backShoulderPitch = -48f
                        out.backElbowPitch = -96f
                    }
                    FighterSilhouette.MUAY_THAI -> {
                        // Traditional elevated knee-salute guard bow
                        out.hipY = 0.97f
                        out.torsoLean = 8f
                        out.frontShoulderPitch = -92f
                        out.frontShoulderRoll = -18f
                        out.frontElbowPitch = -114f
                        out.backShoulderPitch = -92f
                        out.backShoulderRoll = 18f
                        out.backElbowPitch = -114f
                    }
                    FighterSilhouette.TRIBAL_MMA -> {
                        // Wide intimidating roar pose
                        out.hipY = 0.94f
                        out.torsoLean = -14f
                        out.headPitch = -18f
                        out.frontShoulderPitch = -64f
                        out.frontShoulderRoll = 62f
                        out.frontElbowPitch = -52f
                        out.backShoulderPitch = -64f
                        out.backShoulderRoll = -62f
                        out.backElbowPitch = -52f
                    }
                    FighterSilhouette.WAR_MACHINE -> {
                        // Heavy cannon triumph salute
                        out.hipY = 0.99f
                        out.torsoTwist = 22f
                        out.torsoLean = -4f
                        out.frontShoulderPitch = -106f
                        out.frontElbowPitch = -14f
                        out.backShoulderPitch = -24f
                        out.backShoulderRoll = -26f
                        out.backElbowPitch = -82f
                        out.auraGlow = 1.4f + 0.3f * pulse
                    }
                    FighterSilhouette.KARATE_GI -> {
                        // Disciplined martial kata salute
                        out.hipY = 0.97f
                        out.torsoTwist = 10f
                        out.torsoLean = -3f
                        out.frontShoulderPitch = -144f
                        out.frontElbowPitch = -20f
                        out.backShoulderPitch = -42f
                        out.backShoulderRoll = -20f
                        out.backElbowPitch = -94f
                    }
                }
            }
        }

        // Layer directional impact recoil onto torso & head
        if (abs(state.recoilPitch) > 0.01f) {
            out.torsoLean += state.recoilPitch * 55f
            out.headPitch += state.recoilPitch * 70f
        }
    }

    // Asymmetric fighting-game snap: crisp windup -> peak hold through active frames -> smooth recovery
    fun attackCurve(frame: Int, action: ActionType): Float {
        val startup = action.startupFrames.coerceAtLeast(1)
        val active = action.activeFrames.coerceAtLeast(1)
        val recovery = action.recoveryFrames.coerceAtLeast(1)
        return when {
            frame < startup -> {
                val t = (frame.toFloat() / startup).coerceIn(0f, 1f)
                t.pow(0.55f)
            }
            frame < startup + active -> 1.0f
            else -> {
                val t = ((frame - startup - active).toFloat() / recovery).coerceIn(0f, 1f)
                1f - (t * t)
            }
        }
    }
}
