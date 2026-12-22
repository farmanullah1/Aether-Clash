package com.example.engine

import com.example.model.ActionType
import com.example.model.CombatBox
import com.example.model.CombatBoxKind
import com.example.model.FighterState
import com.example.model.SpecialStyle

/**
 * Pure-JVM hitbox, hurtbox, reach, depth-tolerance, and guard-drain calculations
 * shared by [CombatEngine] and frame/collision unit tests.
 */
internal object CombatHitGeometry {

    fun hitIntervalsFor(atk: FighterState): Array<IntRange> {
        if (atk.fighter.specialStyle == SpecialStyle.KNEE_STRIKE_RUSH ||
            atk.fighter.specialStyle == SpecialStyle.SPINNING_KICK_BARRAGE
        ) {
            if (atk.action == ActionType.SPECIAL) return arrayOf(9..12, 15..18, 21..24)
            if (atk.action == ActionType.EX_SPECIAL) return arrayOf(6..9, 12..15, 17..20)
        }
        if (atk.fighter.specialStyle == SpecialStyle.ENERGY_BLADE_LUNGE) {
            if (atk.action == ActionType.SPECIAL) return arrayOf(9..14, 17..22)
            if (atk.action == ActionType.EX_SPECIAL) return arrayOf(6..11, 13..18)
        }
        return arrayOf(atk.action.startupFrames until (atk.action.startupFrames + atk.action.activeFrames))
    }

    fun reachBonusFor(action: ActionType, style: SpecialStyle): Float = when (action) {
        ActionType.SPECIAL, ActionType.EX_SPECIAL -> {
            val base = when (style) {
                SpecialStyle.GROUND_SLAM_AOE -> 0.85f
                SpecialStyle.ENERGY_BLADE_LUNGE -> 0.58f
                SpecialStyle.SPINNING_KICK_BARRAGE, SpecialStyle.KNEE_STRIKE_RUSH -> 0.52f
                SpecialStyle.HYDRAULIC_OVERDRIVE -> 0.40f
                else -> 0.30f
            }
            if (action == ActionType.EX_SPECIAL) base + 0.18f else base
        }
        ActionType.AIR_SPECIAL -> if (style == SpecialStyle.ENERGY_BLADE_LUNGE) 0.56f else 0.42f
        ActionType.AIR_HEAVY -> 0.18f
        ActionType.ULTIMATE -> 0.75f
        ActionType.AETHER_BURST -> 0.85f
        ActionType.HEAVY, ActionType.LOW_SWEEP -> 0.24f
        ActionType.ANTI_AIR_LAUNCHER -> 0.32f
        ActionType.GRAB -> -0.15f
        else -> 0f
    }

    fun depthToleranceFor(action: ActionType, style: SpecialStyle): Float = when {
        action == ActionType.ULTIMATE || action == ActionType.AETHER_BURST -> 1.45f
        (action == ActionType.SPECIAL || action == ActionType.EX_SPECIAL) &&
            (style == SpecialStyle.GROUND_SLAM_AOE || style == SpecialStyle.SPINNING_KICK_BARRAGE) -> 1.38f
        (action == ActionType.SPECIAL || action == ActionType.EX_SPECIAL) &&
            style == SpecialStyle.ENERGY_BLADE_LUNGE -> 1.12f
        action == ActionType.EX_SPECIAL -> 1.05f
        action == ActionType.LOW_SWEEP -> 1.05f
        else -> 0.78f
    }

    fun computeHurtbox(f: FighterState, isP1: Boolean): CombatBox {
        val halfW = 0.34f * f.fighter.bodyScale[0]
        val height = when (f.action) {
            ActionType.CROUCH, ActionType.LOW_SWEEP -> 1.12f
            ActionType.KNOCKDOWN -> 0.58f
            else -> 1.82f * f.fighter.bodyScale[1]
        }
        val kind = if (f.invulnerableFrames > 0) CombatBoxKind.INVULNERABLE else CombatBoxKind.HURTBOX
        return CombatBox(
            ownerIsP1 = isP1,
            kind = kind,
            minX = f.x - halfW,
            minY = f.y,
            maxX = f.x + halfW,
            maxY = f.y + height,
            z = f.z,
            halfDepth = 0.30f * f.fighter.bodyScale[2]
        )
    }

    fun computeAttackBox(atk: FighterState, isP1: Boolean): CombatBox? {
        if (!atk.action.isAttack) return null
        val isProj = (atk.action == ActionType.SPECIAL || atk.action == ActionType.EX_SPECIAL || atk.action == ActionType.AIR_SPECIAL) &&
            (atk.fighter.specialStyle == SpecialStyle.THUNDER_PALM_PROJECTILE ||
                atk.fighter.specialStyle == SpecialStyle.PLASMA_FIST_BEAM)
        if (isProj) return null

        val isStartup = atk.actionFrame < atk.action.startupFrames
        val isActive = atk.actionFrame < (atk.action.startupFrames + atk.action.activeFrames)
        if (!isActive) return null

        val reach = atk.fighter.attackReach + reachBonusFor(atk.action, atk.fighter.specialStyle)
        val xStart = atk.x
        val xEnd = atk.x + atk.facing * reach
        val minY = when (atk.action) {
            ActionType.LOW_SWEEP -> atk.y + 0.05f
            ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL -> atk.y + 0.02f
            ActionType.ANTI_AIR_LAUNCHER -> atk.y + 0.55f
            else -> atk.y + 0.50f
        }
        val maxY = when (atk.action) {
            ActionType.LOW_SWEEP -> atk.y + 0.72f
            ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL -> atk.y + 1.50f
            ActionType.ANTI_AIR_LAUNCHER -> atk.y + 2.05f
            else -> atk.y + 1.62f
        }
        val kind = when {
            isStartup -> CombatBoxKind.STARTUP
            atk.action == ActionType.GRAB ||
                ((atk.action == ActionType.SPECIAL || atk.action == ActionType.EX_SPECIAL) &&
                    atk.fighter.specialStyle == SpecialStyle.GUILLOTINE_CHOKE_GRAB) -> CombatBoxKind.THROW
            else -> CombatBoxKind.HITBOX
        }
        return CombatBox(
            ownerIsP1 = isP1,
            kind = kind,
            minX = minOf(xStart, xEnd),
            minY = minY,
            maxX = maxOf(xStart, xEnd),
            maxY = maxY,
            z = atk.z,
            halfDepth = depthToleranceFor(atk.action, atk.fighter.specialStyle) * 0.5f
        )
    }

    fun guardDrainFor(action: ActionType, style: SpecialStyle): Float = when (action) {
        ActionType.ULTIMATE -> 55f
        ActionType.AETHER_BURST -> 24f
        ActionType.EX_SPECIAL -> if (style == SpecialStyle.HYDRAULIC_OVERDRIVE) 62f else 46f
        ActionType.SPECIAL -> when (style) {
            SpecialStyle.HYDRAULIC_OVERDRIVE -> 54f
            SpecialStyle.HAYMAKER_ARMOR_BREAK -> 48f
            else -> 28f
        }
        ActionType.AIR_SPECIAL -> 26f
        ActionType.HEAVY, ActionType.AIR_HEAVY -> 34f
        ActionType.ANTI_AIR_LAUNCHER -> 22f
        ActionType.LOW_SWEEP -> 18f
        else -> 14f
    }
}
