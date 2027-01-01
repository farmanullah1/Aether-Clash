package com.example.model

/**
 * Equippable passive combat gear module allowing players to tune a fighter's playstyle
 * before entering Arcade, Tower, Survival, Versus, or Training.
 */
data class FighterGearMod(
    val id: String,
    val name: String,
    val shortBadge: String,
    val roleLabel: String,
    val description: String,
    val damageMult: Float = 1.0f,
    val defenseMult: Float = 1.0f,
    val meterGainMult: Float = 1.0f,
    val speedMult: Float = 1.0f,
    val extraParryFrames: Int = 0
)

object FighterGearCatalog {
    const val DEFAULT_ID = "gear_balanced"

    val mods: List<FighterGearMod> = listOf(
        FighterGearMod(
            id = "gear_balanced",
            name = "Aether Core",
            shortBadge = "BAL",
            roleLabel = "Balanced",
            description = "+4% meter gain & steady guard recovery"
            , meterGainMult = 1.04f
        ),
        FighterGearMod(
            id = "gear_striker",
            name = "Tempest Grip",
            shortBadge = "ATK",
            roleLabel = "Rushdown",
            description = "+10% strike damage, -5% defense",
            damageMult = 1.10f,
            defenseMult = 0.95f
        ),
        FighterGearMod(
            id = "gear_bulwark",
            name = "Obsidian Guard",
            shortBadge = "DEF",
            roleLabel = "Fortress",
            description = "+12% damage mitigation, +2 parry frames",
            defenseMult = 1.12f,
            extraParryFrames = 2
        ),
        FighterGearMod(
            id = "gear_overclock",
            name = "Overclock Coil",
            shortBadge = "MTR",
            roleLabel = "Meter Surge",
            description = "+22% EX & Rage meter charge on exchange",
            meterGainMult = 1.22f
        ),
        FighterGearMod(
            id = "gear_vanguard",
            name = "Vanguard Greaves",
            shortBadge = "SPD",
            roleLabel = "Skirmisher",
            description = "+10% walk & dash speed, +4% meter gain",
            speedMult = 1.10f,
            meterGainMult = 1.04f
        ),
        FighterGearMod(
            id = "gear_sovereign",
            name = "Sovereign Crest",
            shortBadge = "PRY",
            roleLabel = "Counter Master",
            description = "+3 parry window frames & +6% counter damage",
            damageMult = 1.06f,
            extraParryFrames = 3
        )
    )

    fun byId(id: String?): FighterGearMod =
        mods.firstOrNull { it.id == id } ?: mods.first()
}

/**
 * Interactive guided Dojo Bootcamp lesson launching players straight into focused combat drills.
 */
data class DojoLessonSpec(
    val id: String,
    val title: String,
    val difficultyLabel: String,
    val objective: String,
    val inputHint: String,
    val rewardXp: Int,
    val dummyPreset: TrainingDummyPreset
)

object DojoBootcampCatalog {
    val lessons: List<DojoLessonSpec> = listOf(
        DojoLessonSpec(
            id = "dojo_chain",
            title = "Light-to-Heavy Chain",
            difficultyLabel = "BASICS",
            objective = "Link 3 quick strikes directly into a Heavy finisher.",
            inputHint = "L → L → L → H",
            rewardXp = 100,
            dummyPreset = TrainingDummyPreset.STAND
        ),
        DojoLessonSpec(
            id = "dojo_parry",
            title = "Perfect Guard Parry",
            difficultyLabel = "DEFENSE",
            objective = "Tap Block right as the rival attack connects for +12 meter.",
            inputHint = "TAP BLOCK ON IMPACT",
            rewardXp = 150,
            dummyPreset = TrainingDummyPreset.DRILL_PARRY
        ),
        DojoLessonSpec(
            id = "dojo_antiair",
            title = "Anti-Air & Ground Bounce",
            difficultyLabel = "JUGGLE",
            objective = "Launch airborne rivals and spike them into a wall splat.",
            inputHint = "UP+H → SPECIAL",
            rewardXp = 180,
            dummyPreset = TrainingDummyPreset.DRILL_ANTI_AIR
        ),
        DojoLessonSpec(
            id = "dojo_drive",
            title = "Drive Cancel Rush",
            difficultyLabel = "ADVANCED",
            objective = "Cancel a blocked Heavy hit into a forward dash mixup.",
            inputHint = "H → DRIVE CANCEL → L",
            rewardXp = 220,
            dummyPreset = TrainingDummyPreset.AUTO_BLOCK
        ),
        DojoLessonSpec(
            id = "dojo_overdrive",
            title = "Overdrive Rage Art",
            difficultyLabel = "MASTER",
            objective = "Spend full meter inside critical state for a cinematic finish.",
            inputHint = "ULTIMATE AT FULL METER",
            rewardXp = 250,
            dummyPreset = TrainingDummyPreset.STAND
        )
    )
}

enum class NextGoalKind {
    CONTINUE_RUN,
    DAILY_BOUNTY,
    CLAIM_QUESTS,
    CHALLENGE_GHOST,
    DOJO_LESSON,
    TOWER_PUSH
}

data class NextBestGoal(
    val kind: NextGoalKind,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String
)

/**
 * Pure-JVM prioritizer surfacing the single highest-value next action on the Main Menu.
 */
object NextBestGoalRecommender {
    fun recommend(
        continueLabel: String?,
        dailyBountyFloorNumber: Int,
        dailyBountyClaimed: Boolean,
        unclaimedWeeklyQuestsCount: Int,
        hasSavedGhost: Boolean,
        tutorialCompleted: Boolean,
        towerStarsCount: Int
    ): NextBestGoal = when {
        !continueLabel.isNullOrBlank() -> NextBestGoal(
            kind = NextGoalKind.CONTINUE_RUN,
            badge = "ACTIVE RUN",
            title = continueLabel,
            subtitle = "Jump straight back into your saved match progress",
            ctaLabel = "RESUME"
        )
        unclaimedWeeklyQuestsCount > 0 -> NextBestGoal(
            kind = NextGoalKind.CLAIM_QUESTS,
            badge = "REWARD READY",
            title = "$unclaimedWeeklyQuestsCount Weekly Quest${if (unclaimedWeeklyQuestsCount > 1) "s" else ""} Ready",
            subtitle = "Claim bonus XP and seasonal track points in Career Hub",
            ctaLabel = "CLAIM"
        )
        dailyBountyFloorNumber > 0 && !dailyBountyClaimed -> NextBestGoal(
            kind = NextGoalKind.DAILY_BOUNTY,
            badge = "DAILY BOUNTY",
            title = "Tower Floor $dailyBountyFloorNumber",
            subtitle = "Clear today's featured modifier floor for +200 XP",
            ctaLabel = "FIGHT"
        )
        !tutorialCompleted -> NextBestGoal(
            kind = NextGoalKind.DOJO_LESSON,
            badge = "DOJO BOOTCAMP",
            title = "Master Parries & Cancels",
            subtitle = "5 quick guided drills to sharpen combos and defense",
            ctaLabel = "TRAIN"
        )
        hasSavedGhost -> NextBestGoal(
            kind = NextGoalKind.CHALLENGE_GHOST,
            badge = "RIVAL GHOST",
            title = "Beat Your Latest Shadow",
            subtitle = "Test your spacing against an evolving Ghost DNA rival",
            ctaLabel = "DUEL"
        )
        else -> NextBestGoal(
            kind = NextGoalKind.TOWER_PUSH,
            badge = "CHALLENGE TOWER",
            title = "Push Past $towerStarsCount/60 Stars",
            subtitle = "Conquer 20 modifier floors for exclusive rewards",
            ctaLabel = "CLIMB"
        )
    }
}
