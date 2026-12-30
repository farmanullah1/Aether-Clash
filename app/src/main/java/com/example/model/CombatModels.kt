package com.example.model

enum class GameMode(val label: String, val subtitle: String) {
    ARCADE("ARCADE", "4-Match Championship Gauntlet"),
    TOURNAMENT("TOURNAMENT", "8-Fighter Elimination Bracket"),
    CHALLENGE_TOWER("TOWER", "10 Escalating Modifier Floors"),
    SURVIVAL("SURVIVAL", "Endless Waves & HP Carry-Over"),
    VERSUS("VERSUS", "1v1 Tactical Duel"),
    TRAINING("TRAINING", "Infinite Timer & Auto-Regen")
}

enum class Difficulty(val label: String, val reactionRate: Float, val blockChance: Float, val punishChance: Float) {
    EASY("Easy", 0.35f, 0.22f, 0.25f),
    NORMAL("Normal", 0.65f, 0.48f, 0.55f),
    HARD("Hard", 0.92f, 0.78f, 0.86f)
}

enum class GraphicsQuality(
    val label: String,
    val renderScale: Float,
    val particleScale: Float,
    val shadowMapSize: Int
) {
    HIGH("High (Native)", 1.0f, 1.0f, 1024),
    BALANCED("Balanced (0.85x)", 0.85f, 0.75f, 768),
    PERFORMANCE("Performance (0.7x)", 0.70f, 0.50f, 512)
}

enum class VisualStyle(val label: String, val shaderIndex: Int) {
    PBR_REALISTIC("Realistic PBR", 0),
    CEL_ANIME("Cel-Shaded Anime", 1),
    NEON_ARCADE("Neon Arcade", 2)
}

enum class TrainingDummyPreset(val label: String) {
    STAND("Stand"),
    AUTO_BLOCK("Stand Guard"),
    CROUCH_BLOCK("Crouch Guard"),
    RANDOM_BLOCK("Random Guard"),
    JUMP("Jump"),
    WAKEUP_SWEEP("Wakeup Sweep"),
    COUNTER_ATTACK("Counter"),
    DRILL_DEFENSE("Drill: Block"),
    DRILL_ANTI_AIR("Drill: Anti-Air"),
    DRILL_WHIFF_PUNISH("Drill: Whiff"),
    DRILL_PARRY("Drill: Parry")
}

enum class TrainingRecorderMode {
    IDLE,
    RECORDING,
    PLAYING
}

enum class EnvironmentHazardType(val label: String) {
    NONE("Standard"),
    EDGE_HEAT("Edge Heat"),
    LOW_GRAVITY("Low Gravity")
}

data class StageMechanic(
    val hazardType: EnvironmentHazardType = EnvironmentHazardType.NONE,
    val gravity: Float = -0.026f,
    val edgeDamagePerSecond: Float = 0f,
    val description: String = "Standard Tournament Physics"
)

enum class ActionType(
    val startupFrames: Int,
    val activeFrames: Int,
    val recoveryFrames: Int,
    val isAttack: Boolean = false,
    val staminaCost: Float = 0f
) {
    IDLE(0, 0, 0),
    WALK_FORWARD(0, 0, 0),
    WALK_BACKWARD(0, 0, 0),
    RUN(0, 0, 0, staminaCost = 0.2f),
    JUMP(3, 28, 4),
    CROUCH(0, 0, 0),
    BLOCK(0, 0, 0),
    DODGE(2, 12, 5, staminaCost = 14f),
    SIDESTEP(2, 12, 4, staminaCost = 12f),
    LIGHT_1(4, 5, 8, isAttack = true, staminaCost = 5f),
    LIGHT_2(5, 6, 9, isAttack = true, staminaCost = 6f),
    LIGHT_3(6, 7, 13, isAttack = true, staminaCost = 8f),
    HEAVY(11, 8, 18, isAttack = true, staminaCost = 16f),
    LOW_SWEEP(6, 7, 14, isAttack = true, staminaCost = 10f),
    ANTI_AIR_LAUNCHER(5, 9, 15, isAttack = true, staminaCost = 22f),
    AIR_LIGHT(4, 6, 8, isAttack = true, staminaCost = 6f),
    AIR_HEAVY(9, 8, 12, isAttack = true, staminaCost = 14f),
    AIR_SPECIAL(8, 14, 14, isAttack = true, staminaCost = 28f),
    SPECIAL(9, 14, 16, isAttack = true, staminaCost = 32f),
    EX_SPECIAL(6, 15, 13, isAttack = true, staminaCost = 18f),
    GRAB(7, 7, 17, isAttack = true, staminaCost = 12f),
    ULTIMATE(16, 26, 22, isAttack = true, staminaCost = 0f),
    HITSTUN(0, 14, 0),
    BLOCKSTUN(0, 10, 0),
    GUARD_BREAK(0, 72, 0),
    KNOCKDOWN(0, 38, 12),
    WAKEUP_ROLL(2, 12, 4, staminaCost = 0f),
    AETHER_BURST(4, 10, 12, isAttack = true, staminaCost = 0f),
    VICTORY(0, 0, 0);

    val totalFrames: Int get() = startupFrames + activeFrames + recoveryFrames
}

enum class MatchPhase {
    INTRO,
    FIGHTING,
    ROUND_END,
    MATCH_OVER
}

enum class ScreenRoute {
    MAIN_MENU,
    CHARACTER_SELECT,
    STAGE_SELECT,
    COMBAT,
    POST_MATCH,
    SETTINGS,
    REPLAY_THEATER,
    CLOUD_HUB,
    CUSTOMIZE_STUDIO,
    TOURNAMENT_BRACKET,
    CHALLENGE_TOWER,
    CAREER_HUB
}

enum class CameraCueType {
    NEUTRAL,
    GRAB_THROW,
    GUARD_BREAK,
    ULTIMATE_CUTIN,
    KO_FINISH
}

enum class CombatBoxKind {
    HURTBOX,
    HITBOX,
    STARTUP,
    INVULNERABLE,
    THROW
}

data class CombatBox(
    val ownerIsP1: Boolean,
    val kind: CombatBoxKind,
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
    val z: Float = 0f,
    val halfDepth: Float = 0.28f
)

enum class CombatVfxType {
    SHOCKWAVE_RING,
    DUST_PUFF,
    FLOOR_CRACK,
    FLOATING_TEXT
}

data class CombatVfxEvent(
    val id: Int,
    val type: CombatVfxType,
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val colorRgb: FloatArray = floatArrayOf(1f, 1f, 1f),
    val scale: Float = 1f,
    val label: String = ""
) {
    override fun equals(other: Any?): Boolean = other is CombatVfxEvent && id == other.id
    override fun hashCode(): Int = id
}

data class FighterTrailSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val facing: Float,
    val action: ActionType,
    val actionFrame: Int,
    val alpha: Float
)

data class InputHistoryEntry(
    val id: Long,
    val label: String,
    val tag: String,
    val frameDelta: Int
)

data class ComboTrialSpec(
    val id: String,
    val title: String,
    val steps: List<ActionType>,
    val stepLabels: List<String>
)

data class ComboTrialState(
    val trial: ComboTrialSpec,
    val trialIndex: Int,
    val totalTrials: Int,
    val completedSteps: Int,
    val clearedCount: Int,
    val justClearedFrames: Int
)

data class FrameDataEntry(
    val title: String,
    val action: ActionType,
    val damageText: String,
    val notes: String,
    val onHitText: String = "—",
    val onBlockText: String = "—",
    val onHitAdvantage: Int? = null,
    val onBlockAdvantage: Int? = null,
    val cancelTags: List<String> = emptyList()
)

object CombatFrameDataCatalog {
    const val EX_SPECIAL_METER_COST = 35f
    const val AETHER_BURST_METER_COST = 50f
    const val EX_SPECIAL_DAMAGE_MULT = 1.28f
    const val LOW_SWEEP_MULT = 1.65f
    const val ANTI_AIR_HEAVY_MULT = 0.92f
    const val AIR_LIGHT_MULT = 1.0f
    const val AIR_HEAVY_MULT = 0.90f
    const val AIR_SPECIAL_MELEE_MULT = 0.85f
    const val AIR_SPECIAL_PROJ_MULT = 0.82f
    const val GRAB_FLAT_DAMAGE = 95f
    const val DODGE_INVULN_FRAMES = 12
    const val SIDESTEP_INVULN_FRAMES = 10

    fun isKnockdownAction(action: ActionType): Boolean = when (action) {
        ActionType.ULTIMATE,
        ActionType.AETHER_BURST,
        ActionType.LIGHT_3,
        ActionType.LOW_SWEEP -> true
        else -> false
    }

    /**
     * Computes exact first-active-frame advantage matching CombatEngine's live formula
     * (`targetStun - (totalFrames - startupFrames)`). Returns null for non-attacks or unblockables.
     */
    fun computeFirstActiveFrameAdvantage(action: ActionType, onBlock: Boolean): Int? {
        if (!action.isAttack || action.activeFrames <= 0) return null
        if (onBlock && action == ActionType.GRAB) return null
        val remainingAtkFrames = action.activeFrames + action.recoveryFrames
        val targetStun = when {
            onBlock -> ActionType.BLOCKSTUN.activeFrames
            isKnockdownAction(action) -> ActionType.KNOCKDOWN.activeFrames
            else -> ActionType.HITSTUN.activeFrames
        }
        return targetStun - remainingAtkFrames
    }

    fun formatFrameAdvantage(action: ActionType, onBlock: Boolean): String {
        if (onBlock && action == ActionType.GRAB) return "UNBLK"
        val advantage = computeFirstActiveFrameAdvantage(action, onBlock) ?: return "—"
        val signed = if (advantage >= 0) "+${advantage}f" else "${advantage}f"
        return if (!onBlock && isKnockdownAction(action)) "$signed KD" else signed
    }

    fun cancelTagsFor(action: ActionType): List<String> = when (action) {
        ActionType.LIGHT_1 -> listOf("CHAIN", "SP/EX")
        ActionType.LIGHT_2 -> listOf("CHAIN", "SP/EX", "JC")
        ActionType.LIGHT_3 -> listOf("KD")
        ActionType.LOW_SWEEP -> listOf("LOW", "KD", "SP/EX")
        ActionType.HEAVY -> listOf("SP/EX", "WALL")
        ActionType.SPECIAL -> listOf("SPECIAL")
        ActionType.EX_SPECIAL -> listOf("35% METER", "PIERCE")
        ActionType.ANTI_AIR_LAUNCHER -> listOf("AA", "JC")
        ActionType.AIR_LIGHT -> listOf("AIR", "CHAIN")
        ActionType.AIR_HEAVY -> listOf("AIR", "JUGGLE")
        ActionType.AIR_SPECIAL -> listOf("AIR", "1/JUMP")
        ActionType.GRAB -> listOf("UNBLOCK", "SWAP")
        ActionType.DODGE -> listOf("INVULN ${DODGE_INVULN_FRAMES}f")
        ActionType.SIDESTEP -> listOf("3D", "INVULN ${SIDESTEP_INVULN_FRAMES}f")
        ActionType.AETHER_BURST -> listOf("50% METER", "KD")
        ActionType.GUARD_BREAK -> listOf("0% GUARD")
        ActionType.ULTIMATE -> listOf("100% METER", "KD")
        else -> emptyList()
    }

    private fun buildEntry(
        title: String,
        action: ActionType,
        damageText: String,
        notes: String
    ): FrameDataEntry = FrameDataEntry(
        title = title,
        action = action,
        damageText = damageText,
        notes = notes,
        onHitText = formatFrameAdvantage(action, onBlock = false),
        onBlockText = formatFrameAdvantage(action, onBlock = true),
        onHitAdvantage = computeFirstActiveFrameAdvantage(action, onBlock = false),
        onBlockAdvantage = computeFirstActiveFrameAdvantage(action, onBlock = true),
        cancelTags = cancelTagsFor(action)
    )

    fun entriesFor(fighter: FighterSpec): List<FrameDataEntry> {
        val isProj = fighter.specialStyle == SpecialStyle.THUNDER_PALM_PROJECTILE ||
            fighter.specialStyle == SpecialStyle.PLASMA_FIST_BEAM
        val airSpDmg = (fighter.specialDamage * if (isProj) AIR_SPECIAL_PROJ_MULT else AIR_SPECIAL_MELEE_MULT).toInt()
        return listOf(
            buildEntry("Light 1 (J)", ActionType.LIGHT_1, "${fighter.lightDamage.toInt()} DMG", "Chains into Light 2; cancels to Special/EX on hit or block"),
            buildEntry("Light 2 (J→J)", ActionType.LIGHT_2, "${(fighter.lightDamage * 1.15f).toInt()} DMG", "Chains into Light 3; jump- or Special/EX-cancelable"),
            buildEntry("Light 3 (J→J→J)", ActionType.LIGHT_3, "${(fighter.lightDamage * 1.45f).toInt()} DMG", "Knockdown finisher"),
            buildEntry("Low Sweep (Down+J/K)", ActionType.LOW_SWEEP, "${(fighter.lightDamage * LOW_SWEEP_MULT).toInt()} DMG", "Beats high blocks, knocks down; cancels to Special/EX"),
            buildEntry("Heavy Strike (K)", ActionType.HEAVY, "${fighter.heavyDamage.toInt()} DMG", "High guard drain & wall bounce; cancels to Special/EX"),
            buildEntry("${fighter.signatureSpecialName} (L)", ActionType.SPECIAL, "${fighter.specialDamage.toInt()} DMG", "Signature Special • Standard beams clash evenly"),
            buildEntry("EX ${fighter.signatureSpecialName} (R / K+L)", ActionType.EX_SPECIAL, "${(fighter.specialDamage * EX_SPECIAL_DAMAGE_MULT).toInt()} DMG", "Uses 35% Meter • Fast 6f startup, pierces standard projectiles"),
            buildEntry("Anti-Air Launcher (Up+L)", ActionType.ANTI_AIR_LAUNCHER, "${(fighter.heavyDamage * ANTI_AIR_HEAVY_MULT).toInt()} DMG", "Launches foes; jump-cancelable on hit"),
            buildEntry("Air Light (Jump+J)", ActionType.AIR_LIGHT, "${(fighter.lightDamage * AIR_LIGHT_MULT).toInt()} DMG", "Chains into Air Heavy / Air Special"),
            buildEntry("Air Heavy (Jump+K)", ActionType.AIR_HEAVY, "${(fighter.heavyDamage * AIR_HEAVY_MULT).toInt()} DMG", "Aerial juggle extender"),
            buildEntry("Air Special (Jump+L)", ActionType.AIR_SPECIAL, "$airSpDmg DMG", "Once per jump; dive or angled blast"),
            buildEntry("Throw / Grab (O)", ActionType.GRAB, "${GRAB_FLAT_DAMAGE.toInt()} DMG", "Breaks Block & swaps sides • Simultaneous grab techs"),
            buildEntry("Dodge Roll / Wakeup (Shift)", ActionType.DODGE, "0 DMG", "Invulnerable frames 0-${DODGE_INVULN_FRAMES - 1} • Hold Left/Right late knockdown to Wake-up Roll"),
            buildEntry("3D Sidestep (Q/E or Step)", ActionType.SIDESTEP, "0 DMG", "Invulnerable frames 0-${SIDESTEP_INVULN_FRAMES - 1} • Lateral Z-lane evade"),
            buildEntry("Aether Burst (B / Block+Special)", ActionType.AETHER_BURST, "BREAKER", "Uses 50% Meter during Hitstun/Blockstun to escape & blow back foe"),
            buildEntry("Guard Break (0% Guard)", ActionType.GUARD_BREAK, "1.25x DMG TAKEN", "Perfect Parry (<=7f) reflects melee & projectiles (+18 Guard)"),
            buildEntry("${fighter.ultimateName} (U)", ActionType.ULTIMATE, "${fighter.ultimateDamage.toInt()} DMG", "Requires 100% Meter • Full cut-in burst")
        )
    }
}

object ComboTrialsCatalog {
    fun trialsFor(fighter: FighterSpec): List<ComboTrialSpec> = when (fighter.id) {
        "kaelen" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_chain",
                title = "Thunder Chain",
                steps = listOf(ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Light 2", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_juggle",
                title = "Tempest Juggle",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Special")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_ex_surge",
                title = "Overcharge Surge",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", "EX ${fighter.signatureSpecialName}")
            )
        )
        "mira" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_clinch",
                title = "Clinch Pressure",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_sweep_knee",
                title = "Sweep-to-Knee",
                steps = listOf(ActionType.LOW_SWEEP, ActionType.SPECIAL),
                stepLabels = listOf("Low Sweep", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_tiger_sky",
                title = "Sky Tiger Route",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Heavy", "Air Special")
            )
        )
        "drax" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_seismic",
                title = "Seismic Sweep",
                steps = listOf(ActionType.LOW_SWEEP, ActionType.SPECIAL),
                stepLabels = listOf("Low Sweep", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_crusher",
                title = "Colossus EX",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", "EX ${fighter.signatureSpecialName}")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_meteor",
                title = "Meteor Juggle",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Special")
            )
        )
        "sable" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_ambush",
                title = "Shadow Ambush",
                steps = listOf(ActionType.LOW_SWEEP, ActionType.SPECIAL),
                stepLabels = listOf("Low Sweep", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_phantom_air",
                title = "Phantom Air Chain",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Heavy", "Air Special")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_eclipse_ex",
                title = "Eclipse EX",
                steps = listOf(ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Light 2", "EX ${fighter.signatureSpecialName}")
            )
        )
        "rook" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_triple",
                title = "3-Piece Combination",
                steps = listOf(ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.LIGHT_3),
                stepLabels = listOf("Light 1", "Light 2", "Light 3")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_breaker",
                title = "Guard Shatter",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_champ_ex",
                title = "Champion EX",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", "EX ${fighter.signatureSpecialName}")
            )
        )
        "lyn" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_tornado",
                title = "Sweep Tornado",
                steps = listOf(ActionType.LOW_SWEEP, ActionType.SPECIAL),
                stepLabels = listOf("Low Sweep", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_gale_air",
                title = "Gale Aerial",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Heavy", "Air Special")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_crescent_ex",
                title = "Crescent EX",
                steps = listOf(ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Light 2", "EX ${fighter.signatureSpecialName}")
            )
        )
        "gor" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_cage",
                title = "Cage Pressure",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_sweep_choke",
                title = "Sweep-to-Choke EX",
                steps = listOf(ActionType.LOW_SWEEP, ActionType.EX_SPECIAL),
                stepLabels = listOf("Low Sweep", "EX ${fighter.signatureSpecialName}")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_apex_juggle",
                title = "Apex Juggle",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Special")
            )
        )
        "seraph" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_edge",
                title = "Photon Edge Link",
                steps = listOf(ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Light 2", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_sky_clash",
                title = "Mid-Air Blade Clash",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Heavy", "Air Special")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_nova_ex",
                title = "Seraphic EX Rush",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", "EX ${fighter.signatureSpecialName}")
            )
        )
        "titan" -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_piston",
                title = "Hydraulic Hammer",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_shatter",
                title = "Guard Shatter Sweep",
                steps = listOf(ActionType.LOW_SWEEP, ActionType.SPECIAL),
                stepLabels = listOf("Low Sweep", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_siege_ex",
                title = "Siege Breaker EX",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", "EX ${fighter.signatureSpecialName}")
            )
        )
        else -> listOf(
            ComboTrialSpec(
                id = "${fighter.id}_beam",
                title = "Plasma Link",
                steps = listOf(ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.SPECIAL),
                stepLabels = listOf("Light 1", "Light 2", fighter.signatureSpecialName)
            ),
            ComboTrialSpec(
                id = "${fighter.id}_orbital",
                title = "Orbital Air Chain",
                steps = listOf(ActionType.ANTI_AIR_LAUNCHER, ActionType.AIR_LIGHT, ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL),
                stepLabels = listOf("Launcher", "Air Light", "Air Heavy", "Air Special")
            ),
            ComboTrialSpec(
                id = "${fighter.id}_singularity_ex",
                title = "Singularity EX",
                steps = listOf(ActionType.LIGHT_1, ActionType.HEAVY, ActionType.EX_SPECIAL),
                stepLabels = listOf("Light 1", "Heavy", "EX ${fighter.signatureSpecialName}")
            )
        )
    }
}

data class GameSettings(
    val difficulty: Difficulty = Difficulty.NORMAL,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val visualStyle: VisualStyle = VisualStyle.PBR_REALISTIC,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.55f,
    val announcerEnabled: Boolean = true,
    val dedicatedDodgeButton: Boolean = false,
    val hudScale: Float = 1.0f,
    val hudOpacity: Float = 0.90f,
    val stageHazardsEnabled: Boolean = true,
    val trainingShowHitboxes: Boolean = true,
    val menuCinematicBackdrop: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val survivalDifficultyRamp: Boolean = true,
    val touchLayoutPreset: TouchLayoutPreset = TouchLayoutPreset.DEFAULT,
    val touchEdgeInsetDp: Float = 0f,
    val controlBindings: ControlBindings = ControlBindings(),
    val customTouchLayout: CustomTouchLayout = CustomTouchLayout(),
    val autoComboEnabled: Boolean = false,
    val preferredStrikerId: String = ""
)

data class FighterRecord(
    val wins: Int = 0,
    val losses: Int = 0,
    val highestCombo: Int = 0
)

data class ArcadeProgress(
    val stageIndex: Int = 0,
    val winStreak: Int = 0,
    val score: Int = 0,
    val bestScore: Int = 0,
    val championCleared: Boolean = false,
    val fighterId: String = "",
    val opponentIds: List<String> = emptyList(),
    val stageIds: List<String> = emptyList()
)

data class SurvivalProgress(
    val bestStreak: Int = 0,
    val bestFighterId: String = "",
    val perFighterBest: Map<String, Int> = emptyMap(),
    val activeFighterId: String = "",
    val activeWave: Int = 0,
    val activeHealthFraction: Float = 1f,
    val activeMeter: Float = 0f,
    val seenOpponentIds: List<String> = emptyList(),
    val seenStageIds: List<String> = emptyList()
) {
    val hasActiveRun: Boolean get() = activeFighterId.isNotBlank() && activeWave >= 1
}

data class HeadToHeadRecord(
    val wins: Int = 0,
    val losses: Int = 0
) {
    val totalMatches: Int get() = wins + losses
}

data class PlayerInputState(
    val moveX: Float = 0f,
    val jumpPressed: Boolean = false,
    val upHeld: Boolean = false,
    val crouchHeld: Boolean = false,
    val dodgeTrigger: Boolean = false,
    val sidestepDir: Float = 0f,
    val blockHeld: Boolean = false,
    val lightPressed: Boolean = false,
    val heavyPressed: Boolean = false,
    val specialPressed: Boolean = false,
    val exSpecialPressed: Boolean = false,
    val grabPressed: Boolean = false,
    val ultimatePressed: Boolean = false,
    val burstPressed: Boolean = false,
    val driveCancelPressed: Boolean = false,
    val assistPressed: Boolean = false
)

data class FighterState(
    val fighter: FighterSpec,
    val x: Float,
    val y: Float = 0f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val facing: Float = 1f,
    val health: Float = fighter.maxHealth,
    val trailingHealth: Float = fighter.maxHealth,
    val stamina: Float = 100f,
    val guardMeter: Float = 100f,
    val guardCooldownFrames: Int = 0,
    val ultimateMeter: Float = 0f,
    val action: ActionType = ActionType.IDLE,
    val prevAction: ActionType = ActionType.IDLE,
    val prevActionFrame: Int = 0,
    val blendFrames: Int = 0,
    val actionFrame: Int = 0,
    val hitConnectedThisAction: Boolean = false,
    val hitsLandedThisAction: Int = 0,
    val airSpecialUsed: Boolean = false,
    val juggleHits: Int = 0,
    val comboCount: Int = 0,
    val comboDamage: Float = 0f,
    val comboResetTimer: Int = 0,
    val blockStartFrame: Int = -100,
    val perfectBlockFlashFrames: Int = 0,
    val counterHitFrames: Int = 0,
    val recoilPitch: Float = 0f,
    val trailSamples: List<FighterTrailSample> = emptyList(),
    val roundsWon: Int = 0,
    val isGrounded: Boolean = true,
    val invulnerableFrames: Int = 0,
    val auraPulse: Float = 0f,
    val overdriveActive: Boolean = false,
    val overdriveUsedThisRound: Boolean = false,
    val superArmorActive: Boolean = false
) {
    val healthFraction: Float get() = (health / fighter.maxHealth).coerceIn(0f, 1f)
    val trailingHealthFraction: Float get() = (trailingHealth / fighter.maxHealth).coerceIn(0f, 1f)
    val staminaFraction: Float get() = (stamina / 100f).coerceIn(0f, 1f)
    val guardFraction: Float get() = (guardMeter / 100f).coerceIn(0f, 1f)
    val ultimateFraction: Float get() = (ultimateMeter / 100f).coerceIn(0f, 1f)
    val isExReady: Boolean get() = ultimateMeter >= CombatFrameDataCatalog.EX_SPECIAL_METER_COST
    val isBurstReady: Boolean get() = ultimateMeter >= CombatFrameDataCatalog.AETHER_BURST_METER_COST
    val isUltimateReady: Boolean get() = ultimateMeter >= 100f
}

data class ProjectileState(
    val id: Int,
    val ownerIsP1: Boolean,
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val vx: Float,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val radius: Float,
    val damage: Float,
    val colorRgb: FloatArray,
    val isBeam: Boolean = false,
    val isEx: Boolean = false,
    val reflectedOnce: Boolean = false,
    val lifeFrames: Int = 0,
    val maxLifeFrames: Int = 55
) {
    override fun equals(other: Any?): Boolean = other is ProjectileState && id == other.id
    override fun hashCode(): Int = id
}

data class HitSparkEvent(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val colorRgb: FloatArray,
    val intensity: Float,
    val isBlock: Boolean = false,
    val isPerfectBlock: Boolean = false
) {
    override fun equals(other: Any?): Boolean = other is HitSparkEvent && id == other.id
    override fun hashCode(): Int = id
}

data class MatchTelemetry(
    val p1FighterId: String,
    val p2FighterId: String,
    val stageId: String,
    val difficulty: Difficulty,
    val gameMode: GameMode,
    val p1Won: Boolean,
    val p1RoundsWon: Int,
    val p2RoundsWon: Int,
    val p1DamageDealt: Float,
    val p2DamageDealt: Float,
    val p1MaxCombo: Int,
    val p1LightHits: Int,
    val p1HeavyHits: Int,
    val p1SpecialsUsed: Int,
    val p1SpecialsHit: Int,
    val p1GrabsLanded: Int,
    val p1UltimatesUsed: Int,
    val p1BlocksSucceeded: Int,
    val p1PerfectBlocks: Int,
    val p1WhiffedAttacks: Int,
    val totalMatchSeconds: Int,
    val timeBonus: Int = 0,
    val p1CounterHits: Int = 0,
    val p1ExSpecialsUsed: Int = 0,
    val p2LightHits: Int = 0,
    val p2HeavyHits: Int = 0,
    val p2SpecialsUsed: Int = 0,
    val p2SpecialsHit: Int = 0,
    val p2BlocksSucceeded: Int = 0,
    val p2WhiffedAttacks: Int = 0,
    val isP2Human: Boolean = false,
    val isSpectatorMode: Boolean = false,
    val p1RemainingHealth: Float = 0f,
    val p1RemainingMeter: Float = 0f
)

data class CombatSnapshot(
    val p1: FighterState,
    val p2: FighterState,
    val stage: StageSpec,
    val phase: MatchPhase,
    val roundNumber: Int,
    val timerSeconds: Int,
    val frameTick: Long,
    val projectiles: List<ProjectileState>,
    val cameraShake: Float,
    val cameraCue: CameraCueType = CameraCueType.NEUTRAL,
    val cameraCueFrames: Int = 0,
    val cameraFocusX: Float = 0f,
    val introProgress: Float = 1f,
    val screenFlashFrames: Int = 0,
    val screenFlashColorRgb: FloatArray = floatArrayOf(1f, 1f, 1f),
    val postFxPulse: Float = 0f,
    val ultimateCutInFrames: Int,
    val ultimateCasterIsP1: Boolean,
    val koSlowMoFrames: Int,
    val announcementText: String?,
    val calloutText: String? = null,
    val calloutIsP1: Boolean = true,
    val calloutFrames: Int = 0,
    val isPaused: Boolean,
    val trainingDummyPreset: TrainingDummyPreset = TrainingDummyPreset.STAND,
    val lastFrameAdvantage: Int = 0,
    val lastHitDamage: Float = 0f,
    val debugBoxes: List<CombatBox> = emptyList(),
    val inputHistory: List<InputHistoryEntry> = emptyList(),
    val comboTrial: ComboTrialState? = null,
    val lastTelemetry: MatchTelemetry? = null,
    val isP2Human: Boolean = false,
    val trainingRecorderMode: TrainingRecorderMode = TrainingRecorderMode.IDLE,
    val trainingRecordedFrames: Int = 0,
    val trainingRecordElapsedFrames: Int = 0,
    val trainingActiveSlot: Int = 0,
    val trainingSlotCounts: List<Int> = listOf(0, 0, 0),
    val trainingRandomPlayback: Boolean = false,
    val dailyModifier: DailyModifier? = null,
    val isReplayMode: Boolean = false,
    val isSpectatorMode: Boolean = false,
    val frameMeter: FrameMeterState? = null,
    val activeTowerFloorNumber: Int = 0,
    val activeTowerModifiers: Set<MatchModifier> = emptySet(),
    val drillScorecard: TrainingDrillScorecard? = null,
    val parryTimingTicks: Int = 0,
    val spectatorSpeed: Int = 1,
    val comboDamageScalingPct: Int = 100,
    val stageHazardsActive: Boolean = false,
    val trainingComboDamage: Float = 0f,
    val trainingPeakComboDamage: Float = 0f,
    val trainingComboDps: Float = 0f,
    val trainingPeakComboDps: Float = 0f,
    val trainingDummyRegenEnabled: Boolean = true,
    val leftCornerHp: Int = 3,
    val rightCornerHp: Int = 3,
    val isFinalRound: Boolean = false,
    val clutchZoneActive: Boolean = false,
    val cornerBreakFlashFrames: Int = 0,
    val activeGhostLabel: String? = null,
    val stageDestructionLevel: Int = 0,
    val assistCooldownFraction: Float = 0f,
    val assistActiveFrames: Int = 0,
    val assistFighterId: String = "",
    val driveCancelFlashFrames: Int = 0,
    val introFlyInActive: Boolean = false,
    val activeGhostRivalTier: String? = null,
    val hazardNode: ArenaHazardNode = ArenaHazardNode(),
    val weatherIntensity: Float = 0.25f,
    val lightningFlashFrames: Int = 0,
    val armorClashFlashFrames: Int = 0,
    val stageTransitionPhase: Int = 0,
    val activePerkIds: List<String> = emptyList(),
    val lastHitSlowMoActive: Boolean = false,
    val pillars: List<StagePillarState> = emptyList(),
    val debrisParticles: List<DebrisParticle> = emptyList(),
    val wallSplatFrames: Int = 0,
    val wallSplatIsP1: Boolean = false,
    val groundBounceFlashFrames: Int = 0,
    val parryCounterActiveFrames: Int = 0,
    val parryCounterIsP1: Boolean = true,
    val rageArtCutIn: RageArtCutInState = RageArtCutInState(),
    val trialTimingFeedback: TrialTimingFeedback? = null,
    val crowdExcitement: Float = 0.25f,
    val p1PillarsBroken: Int = 0,
    val p1WallSplats: Int = 0,
    val p1RageArtsUsed: Int = 0
) {
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}
