package com.example.engine

import com.example.model.Difficulty
import com.example.model.SpecialStyle

/**
 * Pure-JVM fighting-style tendencies that give each CPU opponent distinct spacing,
 * guard patience, throw pressure, and special/EX usage based on [SpecialStyle].
 */
data class AiFighterProfile(
    val archetypeLabel: String,
    val preferredCloseRange: Float,
    val preferredZoneRange: Float,
    val blockPatienceDelta: Float,
    val grabBias: Float,
    val specialPokeBias: Float,
    val rushLightBias: Float,
    val antiAirBias: Float,
    val exBias: Float
) {
    companion object {
        fun forStyle(style: SpecialStyle): AiFighterProfile = when (style) {
            SpecialStyle.THUNDER_PALM_PROJECTILE -> AiFighterProfile(
                archetypeLabel = "Zoner",
                preferredCloseRange = 1.6f,
                preferredZoneRange = 3.0f,
                blockPatienceDelta = 0.04f,
                grabBias = 0.38f,
                specialPokeBias = 0.36f,
                rushLightBias = 0.44f,
                antiAirBias = 0.08f,
                exBias = 0.24f
            )
            SpecialStyle.KNEE_STRIKE_RUSH -> AiFighterProfile(
                archetypeLabel = "Rushdown",
                preferredCloseRange = 1.45f,
                preferredZoneRange = 2.6f,
                blockPatienceDelta = -0.05f,
                grabBias = 0.44f,
                specialPokeBias = 0.28f,
                rushLightBias = 0.60f,
                antiAirBias = 0.04f,
                exBias = 0.26f
            )
            SpecialStyle.GROUND_SLAM_AOE -> AiFighterProfile(
                archetypeLabel = "Grappler",
                preferredCloseRange = 1.55f,
                preferredZoneRange = 2.9f,
                blockPatienceDelta = 0.08f,
                grabBias = 0.72f,
                specialPokeBias = 0.25f,
                rushLightBias = 0.36f,
                antiAirBias = 0.02f,
                exBias = 0.20f
            )
            SpecialStyle.SHADOW_STEP_TELEPORT -> AiFighterProfile(
                archetypeLabel = "Mix-Up",
                preferredCloseRange = 1.4f,
                preferredZoneRange = 2.8f,
                blockPatienceDelta = -0.06f,
                grabBias = 0.56f,
                specialPokeBias = 0.34f,
                rushLightBias = 0.58f,
                antiAirBias = 0.05f,
                exBias = 0.28f
            )
            SpecialStyle.HAYMAKER_ARMOR_BREAK -> AiFighterProfile(
                archetypeLabel = "Brawler",
                preferredCloseRange = 1.38f,
                preferredZoneRange = 2.7f,
                blockPatienceDelta = 0.06f,
                grabBias = 0.42f,
                specialPokeBias = 0.22f,
                rushLightBias = 0.42f,
                antiAirBias = 0.02f,
                exBias = 0.25f
            )
            SpecialStyle.SPINNING_KICK_BARRAGE -> AiFighterProfile(
                archetypeLabel = "Footsies",
                preferredCloseRange = 1.65f,
                preferredZoneRange = 3.1f,
                blockPatienceDelta = 0.0f,
                grabBias = 0.35f,
                specialPokeBias = 0.30f,
                rushLightBias = 0.56f,
                antiAirBias = 0.14f,
                exBias = 0.22f
            )
            SpecialStyle.GUILLOTINE_CHOKE_GRAB -> AiFighterProfile(
                archetypeLabel = "Grappler",
                preferredCloseRange = 1.45f,
                preferredZoneRange = 2.7f,
                blockPatienceDelta = 0.06f,
                grabBias = 0.78f,
                specialPokeBias = 0.24f,
                rushLightBias = 0.40f,
                antiAirBias = 0.04f,
                exBias = 0.22f
            )
            SpecialStyle.PLASMA_FIST_BEAM -> AiFighterProfile(
                archetypeLabel = "Artillery",
                preferredCloseRange = 1.6f,
                preferredZoneRange = 2.9f,
                blockPatienceDelta = 0.05f,
                grabBias = 0.34f,
                specialPokeBias = 0.40f,
                rushLightBias = 0.42f,
                antiAirBias = 0.10f,
                exBias = 0.30f
            )
            SpecialStyle.ENERGY_BLADE_LUNGE -> AiFighterProfile(
                archetypeLabel = "Striker",
                preferredCloseRange = 1.68f,
                preferredZoneRange = 3.0f,
                blockPatienceDelta = 0.02f,
                grabBias = 0.45f,
                specialPokeBias = 0.35f,
                rushLightBias = 0.56f,
                antiAirBias = 0.12f,
                exBias = 0.28f
            )
            SpecialStyle.HYDRAULIC_OVERDRIVE -> AiFighterProfile(
                archetypeLabel = "Juggernaut",
                preferredCloseRange = 1.55f,
                preferredZoneRange = 2.8f,
                blockPatienceDelta = 0.10f,
                grabBias = 0.52f,
                specialPokeBias = 0.28f,
                rushLightBias = 0.32f,
                antiAirBias = 0.02f,
                exBias = 0.26f
            )
        }

        fun fromGhostDna(
            dna: com.example.model.ShadowGhostDna,
            tier: com.example.model.GhostRivalTier = com.example.model.GhostRivalTier.ECHO
        ): AiFighterProfile = AiFighterProfile(
            archetypeLabel = dna.styleTag,
            preferredCloseRange = if (dna.prefersCloseRange) 1.42f else 1.72f,
            preferredZoneRange = if (dna.prefersCloseRange) 2.55f else 3.25f,
            blockPatienceDelta = (((dna.guardRate - 0.28f) * 0.35f) + tier.guardBonus).coerceIn(-0.10f, 0.32f),
            grabBias = dna.grabRate.coerceIn(0.18f, 0.85f),
            specialPokeBias = dna.specialRate.coerceIn(0.12f, 0.68f),
            rushLightBias = (dna.aggression + tier.rushBonus).coerceIn(0.24f, 0.92f),
            antiAirBias = (dna.jumpRate * 0.45f).coerceIn(0.04f, 0.45f),
            exBias = (dna.specialRate * 0.55f + tier.exBonus).coerceIn(0.15f, 0.72f)
        )
    }
}

/**
 * Resolves the active CPU [Difficulty] tier for a Survival wave without changing
 * the user's persisted base difficulty setting.
 */
object SurvivalDifficultyScaler {
    fun resolve(
        baseDifficulty: Difficulty,
        wave: Int,
        autoRampEnabled: Boolean
    ): Difficulty {
        if (!autoRampEnabled) return baseDifficulty
        val clampedWave = wave.coerceAtLeast(1)
        return when (baseDifficulty) {
            Difficulty.EASY -> when {
                clampedWave >= 6 -> Difficulty.HARD
                clampedWave >= 3 -> Difficulty.NORMAL
                else -> Difficulty.EASY
            }
            Difficulty.NORMAL -> when {
                clampedWave >= 4 -> Difficulty.HARD
                else -> Difficulty.NORMAL
            }
            Difficulty.HARD -> Difficulty.HARD
        }
    }
}
