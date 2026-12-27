package com.example.cloud

import android.content.Context
import com.example.R
import com.example.model.CardBorderId
import com.example.model.CloudProfileSnapshot
import com.example.model.ColorblindPaletteId
import com.example.model.CustomMatchRuleset
import com.example.model.FighterRecord
import com.example.model.LeaderboardBoardType
import com.example.model.LeaderboardEntry
import com.example.model.MusicMoodId
import com.example.model.PlayerBadgeId
import com.example.model.PlayerCustomization
import com.example.model.PlayerTitleId
import com.example.model.SfxPackId
import com.example.model.StageMoodId
import com.example.model.UiAccentThemeId
import com.example.model.TrainingDummyPreset
import com.example.model.VfxHueId
import com.example.model.mergeCloudProfiles
import com.example.model.sanitizeDisplayName
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Authenticated Firestore repository bound strictly to the provisioned named database ID.
 * Handles owner-only `/users/{uid}` progress + customization sync and non-PII
 * `/leaderboards/{board}_{uid}` entries with player card flair.
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    /**
     * Fetches remote profile, performs monotonic best-value merge for scores/streaks and
     * last-updated-wins merge for customization, saves back to Firestore, and publishes
     * updated non-PII leaderboard entries with player card flair.
     */
    suspend fun syncAndMergeProfile(local: CloudProfileSnapshot): Result<CloudProfileSnapshot> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val remote = if (snap.exists()) parseProfile(snap) else CloudProfileSnapshot(displayName = local.displayName)
            val baseMerged = mergeCloudProfiles(local, remote)
            val resolvedName = sanitizeDisplayName(
                baseMerged.customization.playerCallsign.ifBlank {
                    local.displayName.ifBlank { auth.currentUser?.displayName }
                }
            )
            val merged = baseMerged.copy(
                displayName = resolvedName,
                customization = baseMerged.customization.copy(playerCallsign = resolvedName)
            )
            val c = merged.customization.sanitized()

            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "displayName" to merged.displayName,
                "arcadeBestScore" to merged.arcadeBestScore.coerceIn(0, 10_000_000),
                "survivalBestStreak" to merged.survivalBestStreak.coerceIn(0, 10_000),
                "survivalBestFighterId" to merged.survivalBestFighterId.take(40),
                "survivalPerFighterBest" to merged.survivalPerFighterBest.entries.take(32)
                    .associate { (k, v) -> k.take(40) to v.coerceIn(0, 10_000) },
                "clearedComboTrials" to merged.clearedComboTrials.take(100),
                "fighterRecords" to merged.fighterRecords.entries.take(32)
                    .associate { (k, rec) ->
                        k.take(40) to mapOf(
                            "wins" to rec.wins.coerceAtLeast(0),
                            "losses" to rec.losses.coerceAtLeast(0),
                            "highestCombo" to rec.highestCombo.coerceAtLeast(0)
                        )
                    },
                "dailyCurrentStreak" to merged.dailyCurrentStreak.coerceIn(0, 5_000),
                "dailyBestStreak" to merged.dailyBestStreak.coerceIn(0, 5_000),
                "dailyLastCompletedDateKey" to merged.dailyLastCompletedDateKey.take(10),
                "tournamentCrowns" to merged.tournamentCrowns.coerceIn(0, 10_000),
                "unlockedMilestones" to merged.unlockedMilestones.take(50),
                "fighterMasteryXp" to merged.fighterMasteryXp.entries.take(32)
                    .associate { (k, v) -> k.take(40) to v.coerceIn(0, 500_000) },
                "unlockedCodexEndings" to merged.unlockedCodexEndings.take(32),
                "towerStars" to merged.towerStars.entries.take(20)
                    .associate { (floor, stars) -> floor.toString() to stars.coerceIn(0, 3) },
                "towerBestTimes" to merged.towerBestTimes.entries.take(20)
                    .associate { (floor, sec) -> floor.toString() to sec.coerceIn(1, 36_000) },
                "drillBestStreaks" to merged.drillBestStreaks.entries.take(16)
                    .associate { (preset, streak) -> preset.name to streak.coerceIn(0, 10_000) },
                "favoriteStageIds" to merged.favoriteStageIds.take(32),
                "weeklyQuestStateRaw" to merged.weeklyQuestStateRaw.take(512),
                "tournamentChampionStreak" to merged.tournamentChampionStreak.coerceIn(0, 10_000),
                "tournamentBestChampionStreak" to merged.tournamentBestChampionStreak.coerceIn(0, 10_000),
                "customization" to serializeCustomizationMap(c),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                payload.remove("userId")
                docRef.update(payload).await()
            }

            // Publish best scores + non-PII flair to global leaderboards
            if (merged.arcadeBestScore > 0) {
                upsertLeaderboardRow(
                    uid = uid,
                    boardType = LeaderboardBoardType.ARCADE_BEST,
                    displayName = merged.displayName,
                    fighterId = merged.survivalBestFighterId.ifBlank { "seraph" },
                    score = merged.arcadeBestScore.toLong(),
                    titleId = c.titleId,
                    badgeId = c.badgeId,
                    borderColorId = c.cardBorderId
                )
            }
            if (merged.survivalBestStreak > 0) {
                upsertLeaderboardRow(
                    uid = uid,
                    boardType = LeaderboardBoardType.SURVIVAL_BEST,
                    displayName = merged.displayName,
                    fighterId = merged.survivalBestFighterId.ifBlank { "seraph" },
                    score = merged.survivalBestStreak.toLong(),
                    titleId = c.titleId,
                    badgeId = c.badgeId,
                    borderColorId = c.cardBorderId
                )
            }
            if (merged.dailyBestStreak > 0) {
                upsertLeaderboardRow(
                    uid = uid,
                    boardType = LeaderboardBoardType.DAILY_STREAK,
                    displayName = merged.displayName,
                    fighterId = merged.survivalBestFighterId.ifBlank { "seraph" },
                    score = merged.dailyBestStreak.toLong(),
                    titleId = c.titleId,
                    badgeId = c.badgeId,
                    borderColorId = c.cardBorderId
                )
            }
            if (merged.tournamentCrowns > 0) {
                upsertLeaderboardRow(
                    uid = uid,
                    boardType = LeaderboardBoardType.TOURNAMENT_CROWNS,
                    displayName = merged.displayName,
                    fighterId = merged.survivalBestFighterId.ifBlank { "seraph" },
                    score = merged.tournamentCrowns.toLong(),
                    titleId = c.titleId,
                    badgeId = c.badgeId,
                    borderColorId = c.cardBorderId
                )
            }
            if (merged.totalMasteryXp > 0) {
                val topFighterId = merged.fighterMasteryXp.maxByOrNull { it.value }?.key
                    ?: merged.survivalBestFighterId.ifBlank { "seraph" }
                upsertLeaderboardRow(
                    uid = uid,
                    boardType = LeaderboardBoardType.TOTAL_MASTERY_XP,
                    displayName = merged.displayName,
                    fighterId = topFighterId,
                    score = merged.totalMasteryXp.toLong(),
                    titleId = c.titleId,
                    badgeId = c.badgeId,
                    borderColorId = c.cardBorderId
                )
            }
            if (merged.totalTowerStars > 0) {
                upsertLeaderboardRow(
                    uid = uid,
                    boardType = LeaderboardBoardType.TOWER_STARS,
                    displayName = merged.displayName,
                    fighterId = merged.survivalBestFighterId.ifBlank { "seraph" },
                    score = merged.totalTowerStars.toLong(),
                    titleId = c.titleId,
                    badgeId = c.badgeId,
                    borderColorId = c.cardBorderId
                )
            }
            Result.success(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun upsertLeaderboardRow(
        uid: String,
        boardType: LeaderboardBoardType,
        displayName: String,
        fighterId: String,
        score: Long,
        titleId: PlayerTitleId,
        badgeId: PlayerBadgeId,
        borderColorId: CardBorderId
    ) {
        val entryId = "${boardType.name}_$uid"
        val docRef = db.collection("leaderboards").document(entryId)
        val snap = docRef.get().await()
        val safeName = sanitizeDisplayName(displayName)
        val boundedScore = when (boardType) {
            LeaderboardBoardType.ARCADE_BEST -> score.coerceIn(0L, 10_000_000L)
            LeaderboardBoardType.SURVIVAL_BEST -> score.coerceIn(0L, 10_000L)
            LeaderboardBoardType.DAILY_STREAK -> score.coerceIn(0L, 5_000L)
            LeaderboardBoardType.TOURNAMENT_CROWNS -> score.coerceIn(0L, 10_000L)
            LeaderboardBoardType.TOTAL_MASTERY_XP -> score.coerceIn(0L, 5_000_000L)
            LeaderboardBoardType.TOWER_STARS -> score.coerceIn(0L, 60L)
        }
        if (!snap.exists()) {
            docRef.set(
                mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "boardType" to boardType.name,
                    "fighterId" to fighterId.take(40),
                    "score" to boundedScore,
                    "titleId" to titleId.name,
                    "badgeId" to badgeId.name,
                    "borderColorId" to borderColorId.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val prevScore = (snap.getLong("score") ?: 0L)
            docRef.update(
                mapOf(
                    "displayName" to safeName,
                    "fighterId" to fighterId.take(40),
                    "score" to maxOf(prevScore, boundedScore),
                    "titleId" to titleId.name,
                    "badgeId" to badgeId.name,
                    "borderColorId" to borderColorId.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun fetchLeaderboard(
        boardType: LeaderboardBoardType,
        limitCount: Long = 50L
    ): Result<List<LeaderboardEntry>> {
        val path = "leaderboards"
        return try {
            requireUserId()
            // Query explicitly filters boardType to align with firestore.rules `allow list`.
            val snap = db.collection(path)
                .whereEqualTo("boardType", boardType.name)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(limitCount)
                .get()
                .await()
            val entries = snap.documents.map { doc ->
                val rawType = doc.getString("boardType")
                val safeType = enumValues<LeaderboardBoardType>()
                    .firstOrNull { it.name == rawType } ?: boardType
                val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: Timestamp(0, 0)
                LeaderboardEntry(
                    id = doc.id,
                    uid = doc.getString("uid").orEmpty(),
                    displayName = sanitizeDisplayName(doc.getString("displayName")),
                    boardType = safeType,
                    fighterId = doc.getString("fighterId").orEmpty(),
                    score = doc.getLong("score") ?: 0L,
                    updatedAtMillis = ts.toDate().time,
                    titleId = PlayerTitleId.fromNameOrDefault(doc.getString("titleId")),
                    badgeId = PlayerBadgeId.fromNameOrDefault(doc.getString("badgeId")),
                    borderColorId = CardBorderId.fromNameOrDefault(doc.getString("borderColorId"))
                )
            }
            Result.success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private fun serializeCustomizationMap(c: PlayerCustomization): Map<String, Any> = mapOf(
        "fighterSkins" to PlayerCustomization.serializeFighterSkins(c.fighterSkins).take(600),
        "vfxHue" to c.vfxHue.name,
        "stageMood" to c.stageMood.name,
        "uiAccentTheme" to c.uiAccentTheme.name,
        "colorblindPalette" to c.colorblindPalette.name,
        "matchRuleset" to c.matchRuleset.encodeCompact().take(128),
        "titleId" to c.titleId.name,
        "badgeId" to c.badgeId.name,
        "cardBorderId" to c.cardBorderId.name,
        "musicMood" to c.musicMood.name,
        "sfxPack" to c.sfxPack.name,
        "announcerPitch" to c.announcerPitch.coerceIn(0.60f, 1.40f).toDouble(),
        "announcerSpeed" to c.announcerSpeed.coerceIn(0.75f, 1.35f).toDouble(),
        "updatedAtMillis" to c.updatedAtMillis.coerceIn(0L, 4_102_444_800_000L)
    )

    @Suppress("UNCHECKED_CAST")
    private fun parseProfile(doc: DocumentSnapshot): CloudProfileSnapshot {
        val rawSurvivalMap = doc.get("survivalPerFighterBest") as? Map<String, Any?> ?: emptyMap()
        val survivalMap = rawSurvivalMap.mapNotNull { (k, v) ->
            val n = (v as? Number)?.toInt() ?: return@mapNotNull null
            k to n
        }.toMap()

        val rawRecordsMap = doc.get("fighterRecords") as? Map<String, Any?> ?: emptyMap()
        val recordsMap = rawRecordsMap.mapNotNull { (k, v) ->
            val m = v as? Map<String, Any?> ?: return@mapNotNull null
            k to FighterRecord(
                wins = (m["wins"] as? Number)?.toInt() ?: 0,
                losses = (m["losses"] as? Number)?.toInt() ?: 0,
                highestCombo = (m["highestCombo"] as? Number)?.toInt() ?: 0
            )
        }.toMap()

        val rawTrials = doc.get("clearedComboTrials") as? List<*> ?: emptyList<Any>()
        val trials = rawTrials.mapNotNull { it as? String }.toSet()
        val rawMilestones = doc.get("unlockedMilestones") as? List<*> ?: emptyList<Any>()
        val milestones = rawMilestones.mapNotNull { it as? String }.toSet()
        val safeDisplayName = sanitizeDisplayName(doc.getString("displayName"))
        val rawCust = doc.get("customization") as? Map<String, Any?> ?: emptyMap()
        val customization = if (rawCust.isEmpty()) {
            PlayerCustomization(playerCallsign = safeDisplayName)
        } else {
            PlayerCustomization(
                fighterSkins = PlayerCustomization.parseFighterSkins(rawCust["fighterSkins"] as? String),
                vfxHue = VfxHueId.fromNameOrDefault(rawCust["vfxHue"] as? String),
                stageMood = StageMoodId.fromNameOrDefault(rawCust["stageMood"] as? String),
                uiAccentTheme = UiAccentThemeId.fromNameOrDefault(rawCust["uiAccentTheme"] as? String),
                colorblindPalette = ColorblindPaletteId.fromNameOrDefault(rawCust["colorblindPalette"] as? String),
                matchRuleset = CustomMatchRuleset.decodeCompact(rawCust["matchRuleset"] as? String),
                playerCallsign = safeDisplayName,
                titleId = PlayerTitleId.fromNameOrDefault(rawCust["titleId"] as? String),
                badgeId = PlayerBadgeId.fromNameOrDefault(rawCust["badgeId"] as? String),
                cardBorderId = CardBorderId.fromNameOrDefault(rawCust["cardBorderId"] as? String),
                musicMood = MusicMoodId.fromNameOrDefault(rawCust["musicMood"] as? String),
                sfxPack = SfxPackId.fromNameOrDefault(rawCust["sfxPack"] as? String),
                announcerPitch = ((rawCust["announcerPitch"] as? Number)?.toFloat() ?: 0.86f).coerceIn(0.60f, 1.40f),
                announcerSpeed = ((rawCust["announcerSpeed"] as? Number)?.toFloat() ?: 1.06f).coerceIn(0.75f, 1.35f),
                updatedAtMillis = ((rawCust["updatedAtMillis"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
            )
        }

        val rawMastery = doc.get("fighterMasteryXp") as? Map<String, Any?> ?: emptyMap()
        val masteryMap = rawMastery.mapNotNull { (k, v) ->
            val n = (v as? Number)?.toInt() ?: return@mapNotNull null
            k to n.coerceIn(0, 500_000)
        }.toMap()

        val rawEndings = doc.get("unlockedCodexEndings") as? List<*> ?: emptyList<Any>()
        val endings = rawEndings.mapNotNull { it as? String }.toSet()

        val rawTowerStars = doc.get("towerStars") as? Map<String, Any?> ?: emptyMap()
        val towerStarsMap = rawTowerStars.mapNotNull { (k, v) ->
            val floor = k.toIntOrNull() ?: return@mapNotNull null
            val stars = (v as? Number)?.toInt() ?: return@mapNotNull null
            if (floor in 1..20 && stars in 1..3) floor to stars else null
        }.toMap()

        val rawTowerBestTimes = doc.get("towerBestTimes") as? Map<String, Any?> ?: emptyMap()
        val towerTimesMap = rawTowerBestTimes.mapNotNull { (k, v) ->
            val floor = k.toIntOrNull() ?: return@mapNotNull null
            val sec = (v as? Number)?.toInt() ?: return@mapNotNull null
            if (floor in 1..20 && sec > 0) floor to sec else null
        }.toMap()

        val rawDrillStreaks = doc.get("drillBestStreaks") as? Map<String, Any?> ?: emptyMap()
        val drillStreaksMap = rawDrillStreaks.mapNotNull { (k, v) ->
            val preset = TrainingDummyPreset.entries.firstOrNull { it.name == k } ?: return@mapNotNull null
            val streak = (v as? Number)?.toInt() ?: return@mapNotNull null
            if (streak > 0) preset to streak else null
        }.toMap()

        val rawFavStages = doc.get("favoriteStageIds") as? List<*> ?: emptyList<Any>()
        val favStages = rawFavStages.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotBlank) }.toSet()

        val weeklyRaw = doc.getString("weeklyQuestStateRaw").orEmpty().take(512)

        return CloudProfileSnapshot(
            displayName = safeDisplayName,
            arcadeBestScore = (doc.getLong("arcadeBestScore") ?: 0L).toInt(),
            survivalBestStreak = (doc.getLong("survivalBestStreak") ?: 0L).toInt(),
            survivalBestFighterId = doc.getString("survivalBestFighterId").orEmpty(),
            survivalPerFighterBest = survivalMap,
            clearedComboTrials = trials,
            fighterRecords = recordsMap,
            dailyCurrentStreak = (doc.getLong("dailyCurrentStreak") ?: 0L).toInt(),
            dailyBestStreak = (doc.getLong("dailyBestStreak") ?: 0L).toInt(),
            dailyLastCompletedDateKey = doc.getString("dailyLastCompletedDateKey").orEmpty(),
            tournamentCrowns = (doc.getLong("tournamentCrowns") ?: 0L).toInt().coerceIn(0, 10_000),
            unlockedMilestones = milestones,
            fighterMasteryXp = masteryMap,
            unlockedCodexEndings = endings,
            towerStars = towerStarsMap,
            customization = customization,
            towerBestTimes = towerTimesMap,
            drillBestStreaks = drillStreaksMap,
            favoriteStageIds = favStages,
            weeklyQuestStateRaw = weeklyRaw,
            tournamentChampionStreak = (doc.getLong("tournamentChampionStreak") ?: 0L).toInt().coerceIn(0, 10_000),
            tournamentBestChampionStreak = (doc.getLong("tournamentBestChampionStreak") ?: 0L).toInt().coerceIn(0, 10_000)
        )
    }
}
