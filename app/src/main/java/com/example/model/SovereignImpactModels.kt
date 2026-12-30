package com.example.model

import kotlin.math.abs

/**
 * Fracture tier for destructible 3D stage pillars.
 */
enum class PillarIntegrity {
    INTACT,
    CRACKED,
    SHATTERED
}

/**
 * Deterministic pure-JVM state for a breakable 3D arena pillar.
 */
data class StagePillarState(
    val id: Int,
    val worldX: Float,
    val worldZ: Float = -2.45f,
    val hp: Int = MAX_HP,
    val flashFrames: Int = 0
) {
    val integrity: PillarIntegrity
        get() = when {
            hp <= 0 -> PillarIntegrity.SHATTERED
            hp == 1 -> PillarIntegrity.CRACKED
            else -> PillarIntegrity.INTACT
        }

    fun applyDamage(amount: Int = 1): StagePillarState {
        if (hp <= 0) return this
        return copy(
            hp = (hp - amount.coerceAtLeast(1)).coerceAtLeast(0),
            flashFrames = 14
        )
    }

    fun tickFlash(): StagePillarState =
        if (flashFrames > 0) copy(flashFrames = flashFrames - 1) else this

    companion object {
        const val MAX_HP = 2

        fun defaultForStage(stageHalfWidth: Float = 5.4f): List<StagePillarState> {
            val edgeX = (stageHalfWidth - 0.65f).coerceAtLeast(3.4f)
            return listOf(
                StagePillarState(id = 0, worldX = -edgeX, worldZ = -2.35f),
                StagePillarState(id = 1, worldX = -edgeX * 0.45f, worldZ = -3.4f),
                StagePillarState(id = 2, worldX = edgeX * 0.45f, worldZ = -3.4f),
                StagePillarState(id = 3, worldX = edgeX, worldZ = -2.35f)
            )
        }
    }
}

/**
 * Ballistic debris chunk emitted when a 3D pillar cracks or shatters.
 */
data class DebrisParticle(
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val spin: Float,
    val scale: Float,
    val framesLeft: Int,
    val rgb: FloatArray
)

/**
 * Cinematic freeze-frame cut-in state when an Ultimate Rage Art triggers.
 */
data class RageArtCutInState(
    val active: Boolean = false,
    val casterIsP1: Boolean = true,
    val fighterName: String = "",
    val moveTitle: String = "RAGE ART",
    val remainingFrames: Int = 0,
    val totalFrames: Int = RAGE_ART_FREEZE_FRAMES
) {
    val progress: Float
        get() = if (!active || totalFrames <= 0) 0f else (1f - (remainingFrames.toFloat() / totalFrames.toFloat())).coerceIn(0f, 1f)

    companion object {
        const val RAGE_ART_FREEZE_FRAMES = 32
    }
}

/**
 * Live beat-window timing grade for Combo Trial step execution.
 */
enum class TrialTimingGrade(val label: String, val colorHex: Long) {
    PERFECT("PERFECT", 0xFFFACC15L),
    EARLY("EARLY", 0xFF38BDF8L),
    LATE("LATE", 0xFFFB7185L)
}

data class TrialTimingFeedback(
    val grade: TrialTimingGrade,
    val deltaFrames: Int,
    val stepIndex: Int,
    val remainingFrames: Int = 36
)

/**
 * Mastery-unlocked alternate shader tint palettes applied live in FighterRenderer3D.
 */
data class AltPaletteSpec(
    val id: String,
    val label: String,
    val requiredMasteryLevel: Int,
    val primaryTintRgb: FloatArray,
    val accentTintRgb: FloatArray,
    val rimBoost: Float = 1.0f,
    val previewPrimaryHex: Long,
    val previewAccentHex: Long
)

object AltPaletteCatalog {
    const val DEFAULT_ID = "default"

    val palettes: List<AltPaletteSpec> = listOf(
        AltPaletteSpec(
            id = "default",
            label = "Origin",
            requiredMasteryLevel = 1,
            primaryTintRgb = floatArrayOf(1f, 1f, 1f),
            accentTintRgb = floatArrayOf(1f, 1f, 1f),
            rimBoost = 1.0f,
            previewPrimaryHex = 0xFF38BDF8L,
            previewAccentHex = 0xFF0EA5E9L
        ),
        AltPaletteSpec(
            id = "obsidian_chrome",
            label = "Obsidian Chrome",
            requiredMasteryLevel = 2,
            primaryTintRgb = floatArrayOf(0.72f, 0.78f, 0.90f),
            accentTintRgb = floatArrayOf(0.32f, 0.92f, 1.0f),
            rimBoost = 1.25f,
            previewPrimaryHex = 0xFF64748BL,
            previewAccentHex = 0xFF22D3EEL
        ),
        AltPaletteSpec(
            id = "solar_gilded",
            label = "Solar Gilded",
            requiredMasteryLevel = 4,
            primaryTintRgb = floatArrayOf(1.18f, 0.96f, 0.56f),
            accentTintRgb = floatArrayOf(1.0f, 0.68f, 0.18f),
            rimBoost = 1.32f,
            previewPrimaryHex = 0xFFFACC15L,
            previewAccentHex = 0xFFF97316L
        ),
        AltPaletteSpec(
            id = "crimson_eclipse",
            label = "Crimson Eclipse",
            requiredMasteryLevel = 6,
            primaryTintRgb = floatArrayOf(1.15f, 0.55f, 0.58f),
            accentTintRgb = floatArrayOf(1.0f, 0.22f, 0.38f),
            rimBoost = 1.38f,
            previewPrimaryHex = 0xFFEF4444L,
            previewAccentHex = 0xFF881337L
        ),
        AltPaletteSpec(
            id = "astral_prism",
            label = "Astral Prism",
            requiredMasteryLevel = 8,
            primaryTintRgb = floatArrayOf(0.84f, 0.74f, 1.18f),
            accentTintRgb = floatArrayOf(0.38f, 1.0f, 0.86f),
            rimBoost = 1.45f,
            previewPrimaryHex = 0xFFA855F7L,
            previewAccentHex = 0xFF2DD4BFL
        )
    )

    fun byId(id: String?): AltPaletteSpec =
        palettes.firstOrNull { it.id == id } ?: palettes.first()

    fun isUnlocked(palette: AltPaletteSpec, masteryLevel: Int, enforceLocks: Boolean): Boolean =
        !enforceLocks || masteryLevel >= palette.requiredMasteryLevel

    fun encodeMap(map: Map<String, String>): String =
        map.entries.joinToString(",") { "${it.key}:${it.value}" }

    fun decodeMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parts[0] to parts[1]
            } else {
                null
            }
        }.toMap()
    }
}

/**
 * Daily Bounties & Seasonal Reward Track.
 */
enum class DailyBountyKind {
    LAND_PARRIES,
    TRIGGER_WALL_SPLATS,
    CLEAR_TRIAL_OR_MATCH,
    BREAK_PILLARS,
    LAND_RAGE_ARTS
}

data class DailyBountySpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: DailyBountyKind,
    val target: Int,
    val xpReward: Int
)

data class SeasonTrackTier(
    val tier: Int,
    val xpRequired: Int,
    val rewardLabel: String,
    val rewardKind: String
)

data class DailyBountyProgressState(
    val dateKey: String = "",
    val progressById: Map<String, Int> = emptyMap(),
    val claimedIds: Set<String> = emptySet(),
    val seasonXp: Int = 0,
    val claimedSeasonTiers: Set<Int> = emptySet()
) {
    val currentSeasonTier: Int
        get() = DailyBountyCatalog.seasonTiers.lastOrNull { seasonXp >= it.xpRequired }?.tier ?: 0

    fun progressFor(bountyId: String): Int = progressById[bountyId] ?: 0

    fun isClaimed(bountyId: String): Boolean = bountyId in claimedIds

    fun canClaim(spec: DailyBountySpec): Boolean =
        !isClaimed(spec.id) && progressFor(spec.id) >= spec.target

    fun resetIfNewDay(todayKey: String): DailyBountyProgressState {
        if (dateKey == todayKey) return this
        return copy(
            dateKey = todayKey,
            progressById = emptyMap(),
            claimedIds = emptySet()
        )
    }

    fun increment(
        todayKey: String,
        kind: DailyBountyKind,
        amount: Int = 1
    ): DailyBountyProgressState {
        if (amount <= 0) return resetIfNewDay(todayKey)
        val synced = resetIfNewDay(todayKey)
        val bounties = DailyBountyCatalog.bountiesForDate(todayKey)
        val updated = synced.progressById.toMutableMap()
        bounties.filter { it.kind == kind }.forEach { spec ->
            val next = ((updated[spec.id] ?: 0) + amount).coerceAtMost(spec.target)
            updated[spec.id] = next
        }
        return synced.copy(progressById = updated)
    }

    fun claimBounty(todayKey: String, bountyId: String): DailyBountyProgressState {
        val synced = resetIfNewDay(todayKey)
        val spec = DailyBountyCatalog.bountiesForDate(todayKey).firstOrNull { it.id == bountyId }
            ?: return synced
        if (!synced.canClaim(spec)) return synced
        return synced.copy(
            claimedIds = synced.claimedIds + bountyId,
            seasonXp = (synced.seasonXp + spec.xpReward).coerceAtMost(DailyBountyCatalog.MAX_SEASON_XP)
        )
    }

    fun claimSeasonTier(tier: Int): DailyBountyProgressState {
        val spec = DailyBountyCatalog.seasonTiers.firstOrNull { it.tier == tier } ?: return this
        if (seasonXp < spec.xpRequired || tier in claimedSeasonTiers) return this
        return copy(claimedSeasonTiers = claimedSeasonTiers + tier)
    }

    fun encode(): String {
        val prog = progressById.entries.joinToString(";") { "${it.key}=${it.value}" }
        val claimed = claimedIds.joinToString(";")
        val tiers = claimedSeasonTiers.sorted().joinToString(";")
        return listOf(dateKey, seasonXp.toString(), prog, claimed, tiers).joinToString("|")
    }

    companion object {
        fun decode(raw: String?): DailyBountyProgressState {
            if (raw.isNullOrBlank()) return DailyBountyProgressState()
            val parts = raw.split("|")
            if (parts.size < 5) return DailyBountyProgressState()
            val prog = parts[2].split(";").mapNotNull { entry ->
                val kv = entry.split("=")
                if (kv.size == 2) kv[0] to (kv[1].toIntOrNull() ?: 0) else null
            }.toMap()
            val claimed = parts[3].split(";").filter { it.isNotBlank() }.toSet()
            val tiers = parts[4].split(";").mapNotNull { it.toIntOrNull() }.toSet()
            return DailyBountyProgressState(
                dateKey = parts[0],
                seasonXp = (parts[1].toIntOrNull() ?: 0).coerceIn(0, DailyBountyCatalog.MAX_SEASON_XP),
                progressById = prog,
                claimedIds = claimed,
                claimedSeasonTiers = tiers
            )
        }
    }
}

object DailyBountyCatalog {
    const val MAX_SEASON_XP = 3000

    private val pool: List<DailyBountySpec> = listOf(
        DailyBountySpec("b_parry", "Iron Timing", "Land 2 Perfect Guard parries", DailyBountyKind.LAND_PARRIES, 2, 120),
        DailyBountySpec("b_splat", "Wall Breaker", "Pin a rival with 1 Wall Splat", DailyBountyKind.TRIGGER_WALL_SPLATS, 1, 140),
        DailyBountySpec("b_pillar", "Arena Ruiner", "Crack or shatter 2 stage pillars", DailyBountyKind.BREAK_PILLARS, 2, 150),
        DailyBountySpec("b_rage", "Cinematic Finisher", "Trigger 1 Ultimate Rage Art", DailyBountyKind.LAND_RAGE_ARTS, 1, 130),
        DailyBountySpec("b_duel", "Daily Contender", "Finish 2 duels or combo trials", DailyBountyKind.CLEAR_TRIAL_OR_MATCH, 2, 160)
    )

    val seasonTiers: List<SeasonTrackTier> = listOf(
        SeasonTrackTier(1, 150, "Vanguard Spark Badge", "BADGE"),
        SeasonTrackTier(2, 400, "Sovereign Trim Banner", "TRIM"),
        SeasonTrackTier(3, 750, "Title: Arena Breaker", "TITLE"),
        SeasonTrackTier(4, 1200, "Solar Palette Bonus Token", "PALETTE"),
        SeasonTrackTier(5, 1800, "Title: Paradox Tactician", "TITLE"),
        SeasonTrackTier(6, 2500, "Apex Sovereign Crown", "CROWN")
    )

    fun bountiesForDate(dateKey: String): List<DailyBountySpec> {
        val hash = abs(dateKey.fold(17) { acc, c -> acc * 31 + c.code })
        val indices = mutableListOf<Int>()
        var cursor = hash % pool.size
        while (indices.size < 3) {
            if (cursor !in indices) indices.add(cursor)
            cursor = (cursor + 2) % pool.size
        }
        return indices.map { pool[it] }
    }
}

/**
 * Multi-panel illustrated Arcade Ending Epilogues.
 */
data class ArcadeEpilogueChapter(
    val chapterTitle: String,
    val caption: String,
    val accentHex: Long
)

data class ArcadeEpilogueSpec(
    val fighterId: String,
    val endingTitle: String,
    val codexCode: String,
    val chapters: List<ArcadeEpilogueChapter>
)

object ArcadeEpilogueCatalog {
    fun epilogueFor(fighter: FighterSpec): ArcadeEpilogueSpec {
        val id = fighter.id
        return curated[id] ?: ArcadeEpilogueSpec(
            fighterId = id,
            endingTitle = "${fighter.name}: Crown of the Rift",
            codexCode = "CODEX-${id.uppercase().take(4)}-01",
            chapters = listOf(
                ArcadeEpilogueChapter(
                    "CHAPTER I · LAST STAND",
                    "Beneath shattered pillars and roaring spotlights, ${fighter.name} stands undefeated as the final shockwave settles across the arena.",
                    0xFF38BDF8L
                ),
                ArcadeEpilogueChapter(
                    "CHAPTER II · ECHOES",
                    "Every rival's signature rhythm stays etched in the Aether telemetry archive, inspiring a new wave of challengers to step forward.",
                    0xFFFACC15L
                ),
                ArcadeEpilogueChapter(
                    "CHAPTER III · ASCENSION",
                    "With the champion's seal unlocked, ${fighter.name} claims the Sovereign Crest and leaves the arena ready for the next storm.",
                    0xFFFB7185L
                )
            )
        )
    }

    private val curated: Map<String, ArcadeEpilogueSpec> = mapOf(
        "kael" to ArcadeEpilogueSpec(
            fighterId = "kael",
            endingTitle = "Horizon Unbroken",
            codexCode = "CODEX-KAEL-01",
            chapters = listOf(
                ArcadeEpilogueChapter("I · ASH & STEEL", "Kael catches his breath beside the cracked center pillar as rain cools his scorched blade.", 0xFF38BDF8L),
                ArcadeEpilogueChapter("II · THE PROMISE", "The tournament ledger clears his squad's debt, turning an outlaw duelist into the district's shield.", 0xFFFACC15L),
                ArcadeEpilogueChapter("III · DAWN", "At sunrise over Neon Rooftop, Kael raises his coat toward the skyline—ready for whoever dares climb next.", 0xFFFB7185L)
            )
        ),
        "mira" to ArcadeEpilogueSpec(
            fighterId = "mira",
            endingTitle = "Arc of Silence",
            codexCode = "CODEX-MIRA-01",
            chapters = listOf(
                ArcadeEpilogueChapter("I · ZERO DISTORTION", "Static fades from the floodlights as Mira's twin arcs snap shut in dead silence.", 0xFF22D3EEL),
                ArcadeEpilogueChapter("II · MEMORY SHARD", "Inside the champion vault waits the stolen neural key her mentor hid five seasons ago.", 0xFFA855F7L),
                ArcadeEpilogueChapter("III · SIGNAL CLEAR", "With the corrupt feed dismantled, Mira broadcasts one message to the underground: the arena is free.", 0xFFFACC15L)
            )
        ),
        "vex" to ArcadeEpilogueSpec(
            fighterId = "vex",
            endingTitle = "Sovereign Protocol",
            codexCode = "CODEX-VEX-01",
            chapters = listOf(
                ArcadeEpilogueChapter("I · FRACTURED GLASS", "Broken stone drifts in slow motion as Vex wipes the dust from his crimson gauntlet.", 0xFFEF4444L),
                ArcadeEpilogueChapter("II · NEW ORDER", "The syndicate council kneels before the undefeated telemetry record streaming across every skybridge.", 0xFFF97316L),
                ArcadeEpilogueChapter("III · APEX RULE", "No challenger can hide from precision—Vex rewrites the rules of the Rift on his own terms.", 0xFFFACC15L)
            )
        )
    )
}

/**
 * Photo Mode free-orbit camera presets and live color-grading filters.
 */
enum class PhotoCameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val zoom: Float
) {
    HERO_LOW("Hero Low", -24f, 6f, 0.86f),
    SIDE_DRAMA("Side Drama", 0f, 10f, 1.0f),
    AERIAL("Aerial", 18f, 34f, 1.24f),
    CLOSE_UP("Close-Up", 28f, 11f, 0.68f)
}

enum class PhotoColorFilter(val label: String) {
    RAW("Raw"),
    NOIR("Noir"),
    CYBER_NEON("Cyber"),
    WARM_FILM("Warm"),
    COMIC_INK("Comic")
}

data class PhotoModeState(
    val enabled: Boolean = false,
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 10f,
    val zoom: Float = 1.0f,
    val preset: PhotoCameraPreset = PhotoCameraPreset.SIDE_DRAMA,
    val filter: PhotoColorFilter = PhotoColorFilter.RAW
) {
    fun applyPreset(target: PhotoCameraPreset): PhotoModeState = copy(
        preset = target,
        yawDeg = target.yawDeg,
        pitchDeg = target.pitchDeg,
        zoom = target.zoom
    )

    fun orbitBy(deltaYaw: Float, deltaPitch: Float): PhotoModeState = copy(
        yawDeg = (yawDeg + deltaYaw).coerceIn(-120f, 120f),
        pitchDeg = (pitchDeg + deltaPitch).coerceIn(2f, 48f)
    )

    fun zoomBy(scaleFactor: Float): PhotoModeState = copy(
        zoom = (zoom / scaleFactor.coerceIn(0.5f, 2f)).coerceIn(0.55f, 1.55f)
    )
}

/**
 * Structured Gemini AI Matchup Pre-Fight Scouting Card payload.
 */
data class MatchupScoutingCard(
    val winCondition: String,
    val keyPunish: String,
    val dangerRange: String,
    val recommendedStriker: String,
    val openingTip: String
)
