package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ArcadeProgress
import com.example.model.CardBorderId
import com.example.model.CloudProfileSnapshot
import com.example.model.ColorblindPaletteId
import com.example.model.ControlBindings
import com.example.model.CustomMatchRuleset
import com.example.model.CustomTouchLayout
import com.example.model.DailyChallengeProgress
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HeadToHeadRecord
import com.example.model.MusicMoodId
import com.example.model.PlayerBadgeId
import com.example.model.PlayerCustomization
import com.example.model.PlayerTitleId
import com.example.model.SfxPackId
import com.example.model.StageMoodId
import com.example.model.SurvivalProgress
import com.example.model.TouchLayoutPreset
import com.example.model.UiAccentThemeId
import com.example.model.VfxHueId
import com.example.model.VisualStyle
import com.example.model.sanitizeDisplayName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.aetherDataStore by preferencesDataStore(name = "aether_clash_prefs")

class PlayerPrefsRepository(private val context: Context) {

    private object Keys {
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val VISUAL_STYLE = stringPreferencesKey("visual_style")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val ANNOUNCER_ENABLED = booleanPreferencesKey("announcer_enabled")
        val DEDICATED_DODGE = booleanPreferencesKey("dedicated_dodge_button")
        val HUD_SCALE = floatPreferencesKey("hud_scale")
        val HUD_OPACITY = floatPreferencesKey("hud_opacity")
        val STAGE_HAZARDS = booleanPreferencesKey("stage_hazards_enabled")
        val TRAINING_HITBOXES = booleanPreferencesKey("training_show_hitboxes")
        val MENU_CINEMATIC_BACKDROP = booleanPreferencesKey("menu_cinematic_backdrop")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SURVIVAL_DIFFICULTY_RAMP = booleanPreferencesKey("survival_difficulty_ramp")
        val TOUCH_LAYOUT_PRESET = stringPreferencesKey("touch_layout_preset")
        val TOUCH_EDGE_INSET_DP = floatPreferencesKey("touch_edge_inset_dp")
        val P1_KEY_BINDINGS = stringPreferencesKey("p1_key_bindings")
        val P2_KEY_BINDINGS = stringPreferencesKey("p2_key_bindings")
        val GAMEPAD_BINDINGS = stringPreferencesKey("gamepad_bindings")

        val ARCADE_STAGE = intPreferencesKey("arcade_stage_index")
        val ARCADE_STREAK = intPreferencesKey("arcade_win_streak")
        val ARCADE_SCORE = intPreferencesKey("arcade_score")
        val ARCADE_BEST_SCORE = intPreferencesKey("arcade_best_score")
        val ARCADE_CHAMPION_CLEARED = booleanPreferencesKey("arcade_champion_cleared")
        val ARCADE_FIGHTER_ID = stringPreferencesKey("arcade_fighter_id")
        val ARCADE_OPPONENT_IDS = stringPreferencesKey("arcade_opponent_ids")
        val ARCADE_STAGE_IDS = stringPreferencesKey("arcade_stage_ids")

        val SURVIVAL_BEST_STREAK = intPreferencesKey("survival_best_streak")
        val SURVIVAL_BEST_FIGHTER_ID = stringPreferencesKey("survival_best_fighter_id")
        val SURVIVAL_ACTIVE_FIGHTER_ID = stringPreferencesKey("survival_active_fighter_id")
        val SURVIVAL_ACTIVE_WAVE = intPreferencesKey("survival_active_wave")
        val SURVIVAL_ACTIVE_HEALTH_FRACTION = floatPreferencesKey("survival_active_health_fraction")
        val SURVIVAL_ACTIVE_METER = floatPreferencesKey("survival_active_meter")
        val SURVIVAL_SEEN_OPPONENTS = stringPreferencesKey("survival_seen_opponents")
        val SURVIVAL_SEEN_STAGES = stringPreferencesKey("survival_seen_stages")

        val CLEARED_COMBO_TRIALS = stringSetPreferencesKey("cleared_combo_trials")

        val CUSTOM_TOUCH_LAYOUT = stringPreferencesKey("custom_touch_layout")
        val TOUCH_SNAP_GRID = booleanPreferencesKey("touch_snap_grid")

        val DAILY_LAST_COMPLETED = stringPreferencesKey("daily_last_completed")
        val DAILY_LAST_COMBO = stringPreferencesKey("daily_last_combo")
        val DAILY_LAST_SURVIVAL = stringPreferencesKey("daily_last_survival")
        val DAILY_CURRENT_STREAK = intPreferencesKey("daily_current_streak")
        val DAILY_BEST_STREAK = intPreferencesKey("daily_best_streak")

        val CUST_FIGHTER_SKINS = stringPreferencesKey("cust_fighter_skins")
        val CUST_VFX_HUE = stringPreferencesKey("cust_vfx_hue")
        val CUST_STAGE_MOOD = stringPreferencesKey("cust_stage_mood")
        val CUST_UI_ACCENT = stringPreferencesKey("cust_ui_accent")
        val CUST_COLORBLIND = stringPreferencesKey("cust_colorblind")
        val CUST_MATCH_RULESET = stringPreferencesKey("cust_match_ruleset")
        val CUST_CALLSIGN = stringPreferencesKey("cust_callsign")
        val CUST_TITLE = stringPreferencesKey("cust_title")
        val CUST_BADGE = stringPreferencesKey("cust_badge")
        val CUST_BORDER = stringPreferencesKey("cust_border")
        val CUST_MUSIC_MOOD = stringPreferencesKey("cust_music_mood")
        val CUST_SFX_PACK = stringPreferencesKey("cust_sfx_pack")
        val CUST_ANNOUNCER_PITCH = floatPreferencesKey("cust_announcer_pitch")
        val CUST_ANNOUNCER_SPEED = floatPreferencesKey("cust_announcer_speed")
        val CUST_UPDATED_AT = longPreferencesKey("cust_updated_at")

        fun winsKey(fighterId: String) = intPreferencesKey("fighter_wins_$fighterId")
        fun lossesKey(fighterId: String) = intPreferencesKey("fighter_losses_$fighterId")
        fun comboKey(fighterId: String) = intPreferencesKey("fighter_combo_$fighterId")
        fun survivalBestKey(fighterId: String) = intPreferencesKey("survival_best_$fighterId")
        fun h2hWinsKey(pairKey: String) = intPreferencesKey("h2h_wins_$pairKey")
        fun h2hLossesKey(pairKey: String) = intPreferencesKey("h2h_losses_$pairKey")
    }

    val settingsFlow: Flow<GameSettings> = context.aetherDataStore.data.map { prefs ->
        GameSettings(
            difficulty = prefs[Keys.DIFFICULTY]?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() }
                ?: Difficulty.NORMAL,
            graphicsQuality = prefs[Keys.GRAPHICS_QUALITY]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
                ?: GraphicsQuality.HIGH,
            visualStyle = prefs[Keys.VISUAL_STYLE]?.let { runCatching { VisualStyle.valueOf(it) }.getOrNull() }
                ?: VisualStyle.PBR_REALISTIC,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.55f,
            announcerEnabled = prefs[Keys.ANNOUNCER_ENABLED] ?: true,
            dedicatedDodgeButton = prefs[Keys.DEDICATED_DODGE] ?: false,
            hudScale = prefs[Keys.HUD_SCALE] ?: 1.0f,
            hudOpacity = prefs[Keys.HUD_OPACITY] ?: 0.90f,
            stageHazardsEnabled = prefs[Keys.STAGE_HAZARDS] ?: true,
            trainingShowHitboxes = prefs[Keys.TRAINING_HITBOXES] ?: true,
            menuCinematicBackdrop = prefs[Keys.MENU_CINEMATIC_BACKDROP] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            survivalDifficultyRamp = prefs[Keys.SURVIVAL_DIFFICULTY_RAMP] ?: true,
            touchLayoutPreset = prefs[Keys.TOUCH_LAYOUT_PRESET]
                ?.let { runCatching { TouchLayoutPreset.valueOf(it) }.getOrNull() }
                ?: TouchLayoutPreset.DEFAULT,
            touchEdgeInsetDp = (prefs[Keys.TOUCH_EDGE_INSET_DP] ?: 0f).coerceIn(0f, 56f),
            controlBindings = ControlBindings(
                p1KeyOverrides = ControlBindings.parseOverrides(prefs[Keys.P1_KEY_BINDINGS]),
                p2KeyOverrides = ControlBindings.parseOverrides(prefs[Keys.P2_KEY_BINDINGS]),
                gamepadOverrides = ControlBindings.parseOverrides(prefs[Keys.GAMEPAD_BINDINGS])
            ),
            customTouchLayout = CustomTouchLayout.parse(
                raw = prefs[Keys.CUSTOM_TOUCH_LAYOUT],
                snapToGrid = prefs[Keys.TOUCH_SNAP_GRID] ?: true
            )
        )
    }.distinctUntilChanged()

    val fighterRecordsFlow: Flow<Map<String, FighterRecord>> = context.aetherDataStore.data.map { prefs ->
        FighterCatalog.fighters.associate { f ->
            f.id to FighterRecord(
                wins = prefs[Keys.winsKey(f.id)] ?: 0,
                losses = prefs[Keys.lossesKey(f.id)] ?: 0,
                highestCombo = prefs[Keys.comboKey(f.id)] ?: 0
            )
        }
    }

    val headToHeadRecordsFlow: Flow<Map<String, HeadToHeadRecord>> = context.aetherDataStore.data.map { prefs ->
        buildMap {
            for (p1 in FighterCatalog.fighters) {
                for (p2 in FighterCatalog.fighters) {
                    val key = headToHeadKey(p1.id, p2.id)
                    val wins = prefs[Keys.h2hWinsKey(key)] ?: 0
                    val losses = prefs[Keys.h2hLossesKey(key)] ?: 0
                    if (wins > 0 || losses > 0) {
                        put(key, HeadToHeadRecord(wins = wins, losses = losses))
                    }
                }
            }
        }
    }.distinctUntilChanged()

    val arcadeProgressFlow: Flow<ArcadeProgress> = context.aetherDataStore.data.map { prefs ->
        ArcadeProgress(
            stageIndex = prefs[Keys.ARCADE_STAGE] ?: 0,
            winStreak = prefs[Keys.ARCADE_STREAK] ?: 0,
            score = prefs[Keys.ARCADE_SCORE] ?: 0,
            bestScore = prefs[Keys.ARCADE_BEST_SCORE] ?: 0,
            championCleared = prefs[Keys.ARCADE_CHAMPION_CLEARED] ?: false,
            fighterId = prefs[Keys.ARCADE_FIGHTER_ID] ?: "",
            opponentIds = prefs[Keys.ARCADE_OPPONENT_IDS]
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            stageIds = prefs[Keys.ARCADE_STAGE_IDS]
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        )
    }

    val survivalProgressFlow: Flow<SurvivalProgress> = context.aetherDataStore.data.map { prefs ->
        val perFighter = buildMap {
            for (f in FighterCatalog.fighters) {
                val best = prefs[Keys.survivalBestKey(f.id)] ?: 0
                if (best > 0) put(f.id, best)
            }
        }
        SurvivalProgress(
            bestStreak = prefs[Keys.SURVIVAL_BEST_STREAK] ?: 0,
            bestFighterId = prefs[Keys.SURVIVAL_BEST_FIGHTER_ID] ?: "",
            perFighterBest = perFighter,
            activeFighterId = prefs[Keys.SURVIVAL_ACTIVE_FIGHTER_ID] ?: "",
            activeWave = prefs[Keys.SURVIVAL_ACTIVE_WAVE] ?: 0,
            activeHealthFraction = (prefs[Keys.SURVIVAL_ACTIVE_HEALTH_FRACTION] ?: 1f).coerceIn(0.01f, 1f),
            activeMeter = (prefs[Keys.SURVIVAL_ACTIVE_METER] ?: 0f).coerceIn(0f, 100f),
            seenOpponentIds = prefs[Keys.SURVIVAL_SEEN_OPPONENTS]
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            seenStageIds = prefs[Keys.SURVIVAL_SEEN_STAGES]
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        )
    }.distinctUntilChanged()

    val clearedComboTrialsFlow: Flow<Set<String>> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.CLEARED_COMBO_TRIALS] ?: emptySet()
    }

    val dailyProgressFlow: Flow<DailyChallengeProgress> = context.aetherDataStore.data.map { prefs ->
        DailyChallengeProgress(
            lastCompletedDateKey = prefs[Keys.DAILY_LAST_COMPLETED] ?: "",
            lastComboCompletedDateKey = prefs[Keys.DAILY_LAST_COMBO] ?: "",
            lastSurvivalCompletedDateKey = prefs[Keys.DAILY_LAST_SURVIVAL] ?: "",
            currentStreak = prefs[Keys.DAILY_CURRENT_STREAK] ?: 0,
            bestStreak = prefs[Keys.DAILY_BEST_STREAK] ?: 0
        )
    }.distinctUntilChanged()

    val customizationFlow: Flow<PlayerCustomization> = context.aetherDataStore.data.map { prefs ->
        PlayerCustomization(
            fighterSkins = PlayerCustomization.parseFighterSkins(prefs[Keys.CUST_FIGHTER_SKINS]),
            vfxHue = VfxHueId.fromNameOrDefault(prefs[Keys.CUST_VFX_HUE]),
            stageMood = StageMoodId.fromNameOrDefault(prefs[Keys.CUST_STAGE_MOOD]),
            uiAccentTheme = UiAccentThemeId.fromNameOrDefault(prefs[Keys.CUST_UI_ACCENT]),
            colorblindPalette = ColorblindPaletteId.fromNameOrDefault(prefs[Keys.CUST_COLORBLIND]),
            matchRuleset = CustomMatchRuleset.decodeCompact(prefs[Keys.CUST_MATCH_RULESET]),
            playerCallsign = sanitizeDisplayName(prefs[Keys.CUST_CALLSIGN]),
            titleId = PlayerTitleId.fromNameOrDefault(prefs[Keys.CUST_TITLE]),
            badgeId = PlayerBadgeId.fromNameOrDefault(prefs[Keys.CUST_BADGE]),
            cardBorderId = CardBorderId.fromNameOrDefault(prefs[Keys.CUST_BORDER]),
            musicMood = MusicMoodId.fromNameOrDefault(prefs[Keys.CUST_MUSIC_MOOD]),
            sfxPack = SfxPackId.fromNameOrDefault(prefs[Keys.CUST_SFX_PACK]),
            announcerPitch = (prefs[Keys.CUST_ANNOUNCER_PITCH] ?: 0.86f).coerceIn(0.60f, 1.40f),
            announcerSpeed = (prefs[Keys.CUST_ANNOUNCER_SPEED] ?: 1.06f).coerceIn(0.75f, 1.35f),
            updatedAtMillis = (prefs[Keys.CUST_UPDATED_AT] ?: 0L).coerceAtLeast(0L)
        )
    }.distinctUntilChanged()

    suspend fun saveSettings(settings: GameSettings) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.DIFFICULTY] = settings.difficulty.name
            prefs[Keys.GRAPHICS_QUALITY] = settings.graphicsQuality.name
            prefs[Keys.VISUAL_STYLE] = settings.visualStyle.name
            prefs[Keys.SFX_VOLUME] = settings.sfxVolume
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume
            prefs[Keys.ANNOUNCER_ENABLED] = settings.announcerEnabled
            prefs[Keys.DEDICATED_DODGE] = settings.dedicatedDodgeButton
            prefs[Keys.HUD_SCALE] = settings.hudScale
            prefs[Keys.HUD_OPACITY] = settings.hudOpacity
            prefs[Keys.STAGE_HAZARDS] = settings.stageHazardsEnabled
            prefs[Keys.TRAINING_HITBOXES] = settings.trainingShowHitboxes
            prefs[Keys.MENU_CINEMATIC_BACKDROP] = settings.menuCinematicBackdrop
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.SURVIVAL_DIFFICULTY_RAMP] = settings.survivalDifficultyRamp
            prefs[Keys.TOUCH_LAYOUT_PRESET] = settings.touchLayoutPreset.name
            prefs[Keys.TOUCH_EDGE_INSET_DP] = settings.touchEdgeInsetDp.coerceIn(0f, 56f)
            prefs[Keys.P1_KEY_BINDINGS] = ControlBindings.serializeOverrides(settings.controlBindings.p1KeyOverrides)
            prefs[Keys.P2_KEY_BINDINGS] = ControlBindings.serializeOverrides(settings.controlBindings.p2KeyOverrides)
            prefs[Keys.GAMEPAD_BINDINGS] = ControlBindings.serializeOverrides(settings.controlBindings.gamepadOverrides)
            prefs[Keys.CUSTOM_TOUCH_LAYOUT] = CustomTouchLayout.serialize(settings.customTouchLayout)
            prefs[Keys.TOUCH_SNAP_GRID] = settings.customTouchLayout.snapToGrid
        }
    }

    suspend fun recordMatchResult(
        fighterId: String,
        won: Boolean,
        maxCombo: Int,
        opponentId: String? = null
    ) {
        context.aetherDataStore.edit { prefs ->
            if (won) {
                prefs[Keys.winsKey(fighterId)] = (prefs[Keys.winsKey(fighterId)] ?: 0) + 1
            } else {
                prefs[Keys.lossesKey(fighterId)] = (prefs[Keys.lossesKey(fighterId)] ?: 0) + 1
            }
            val prevBest = prefs[Keys.comboKey(fighterId)] ?: 0
            if (maxCombo > prevBest) {
                prefs[Keys.comboKey(fighterId)] = maxCombo
            }
            if (!opponentId.isNullOrBlank()) {
                val pairKey = headToHeadKey(fighterId, opponentId)
                if (won) {
                    prefs[Keys.h2hWinsKey(pairKey)] = (prefs[Keys.h2hWinsKey(pairKey)] ?: 0) + 1
                } else {
                    prefs[Keys.h2hLossesKey(pairKey)] = (prefs[Keys.h2hLossesKey(pairKey)] ?: 0) + 1
                }
            }
        }
    }

    suspend fun saveArcadeProgress(progress: ArcadeProgress) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.ARCADE_STAGE] = progress.stageIndex
            prefs[Keys.ARCADE_STREAK] = progress.winStreak
            prefs[Keys.ARCADE_SCORE] = progress.score
            prefs[Keys.ARCADE_BEST_SCORE] = progress.bestScore
            prefs[Keys.ARCADE_CHAMPION_CLEARED] = progress.championCleared
            prefs[Keys.ARCADE_FIGHTER_ID] = progress.fighterId
            prefs[Keys.ARCADE_OPPONENT_IDS] = progress.opponentIds.joinToString(",")
            prefs[Keys.ARCADE_STAGE_IDS] = progress.stageIds.joinToString(",")
        }
    }

    suspend fun saveSurvivalBest(streak: Int, fighterId: String) {
        if (streak <= 0) return
        context.aetherDataStore.edit { prefs ->
            val currentBest = prefs[Keys.SURVIVAL_BEST_STREAK] ?: 0
            if (streak > currentBest) {
                prefs[Keys.SURVIVAL_BEST_STREAK] = streak
                prefs[Keys.SURVIVAL_BEST_FIGHTER_ID] = fighterId
            }
            if (fighterId.isNotBlank()) {
                val fighterKey = Keys.survivalBestKey(fighterId)
                val currentFighterBest = prefs[fighterKey] ?: 0
                if (streak > currentFighterBest) {
                    prefs[fighterKey] = streak
                }
            }
        }
    }

    suspend fun saveSurvivalActiveRun(
        fighterId: String,
        nextWave: Int,
        healthFraction: Float,
        meter: Float,
        seenOpponentIds: List<String>,
        seenStageIds: List<String>
    ) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.SURVIVAL_ACTIVE_FIGHTER_ID] = fighterId
            prefs[Keys.SURVIVAL_ACTIVE_WAVE] = nextWave.coerceAtLeast(1)
            prefs[Keys.SURVIVAL_ACTIVE_HEALTH_FRACTION] = healthFraction.coerceIn(0.01f, 1f)
            prefs[Keys.SURVIVAL_ACTIVE_METER] = meter.coerceIn(0f, 100f)
            prefs[Keys.SURVIVAL_SEEN_OPPONENTS] = seenOpponentIds.joinToString(",")
            prefs[Keys.SURVIVAL_SEEN_STAGES] = seenStageIds.joinToString(",")
        }
    }

    suspend fun clearSurvivalActiveRun() {
        context.aetherDataStore.edit { prefs ->
            prefs.remove(Keys.SURVIVAL_ACTIVE_FIGHTER_ID)
            prefs.remove(Keys.SURVIVAL_ACTIVE_WAVE)
            prefs.remove(Keys.SURVIVAL_ACTIVE_HEALTH_FRACTION)
            prefs.remove(Keys.SURVIVAL_ACTIVE_METER)
            prefs.remove(Keys.SURVIVAL_SEEN_OPPONENTS)
            prefs.remove(Keys.SURVIVAL_SEEN_STAGES)
        }
    }

    suspend fun markComboTrialCleared(trialId: String) {
        context.aetherDataStore.edit { prefs ->
            val current = prefs[Keys.CLEARED_COMBO_TRIALS] ?: emptySet()
            if (trialId !in current) {
                prefs[Keys.CLEARED_COMBO_TRIALS] = current + trialId
            }
        }
    }

    suspend fun saveDailyProgress(progress: DailyChallengeProgress) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.DAILY_LAST_COMPLETED] = progress.lastCompletedDateKey
            prefs[Keys.DAILY_LAST_COMBO] = progress.lastComboCompletedDateKey
            prefs[Keys.DAILY_LAST_SURVIVAL] = progress.lastSurvivalCompletedDateKey
            prefs[Keys.DAILY_CURRENT_STREAK] = progress.currentStreak
            prefs[Keys.DAILY_BEST_STREAK] = progress.bestStreak
        }
    }

    suspend fun saveCustomization(customization: PlayerCustomization) {
        val c = customization.sanitized()
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.CUST_FIGHTER_SKINS] = PlayerCustomization.serializeFighterSkins(c.fighterSkins)
            prefs[Keys.CUST_VFX_HUE] = c.vfxHue.name
            prefs[Keys.CUST_STAGE_MOOD] = c.stageMood.name
            prefs[Keys.CUST_UI_ACCENT] = c.uiAccentTheme.name
            prefs[Keys.CUST_COLORBLIND] = c.colorblindPalette.name
            prefs[Keys.CUST_MATCH_RULESET] = c.matchRuleset.encodeCompact()
            prefs[Keys.CUST_CALLSIGN] = c.playerCallsign
            prefs[Keys.CUST_TITLE] = c.titleId.name
            prefs[Keys.CUST_BADGE] = c.badgeId.name
            prefs[Keys.CUST_BORDER] = c.cardBorderId.name
            prefs[Keys.CUST_MUSIC_MOOD] = c.musicMood.name
            prefs[Keys.CUST_SFX_PACK] = c.sfxPack.name
            prefs[Keys.CUST_ANNOUNCER_PITCH] = c.announcerPitch
            prefs[Keys.CUST_ANNOUNCER_SPEED] = c.announcerSpeed
            prefs[Keys.CUST_UPDATED_AT] = c.updatedAtMillis
        }
    }

    suspend fun applyMergedCloudSnapshot(merged: CloudProfileSnapshot) {
        context.aetherDataStore.edit { prefs ->
            if (merged.arcadeBestScore > (prefs[Keys.ARCADE_BEST_SCORE] ?: 0)) {
                prefs[Keys.ARCADE_BEST_SCORE] = merged.arcadeBestScore
            }
            if (merged.survivalBestStreak > (prefs[Keys.SURVIVAL_BEST_STREAK] ?: 0)) {
                prefs[Keys.SURVIVAL_BEST_STREAK] = merged.survivalBestStreak
                prefs[Keys.SURVIVAL_BEST_FIGHTER_ID] = merged.survivalBestFighterId
            }
            merged.survivalPerFighterBest.forEach { (fighterId, streak) ->
                val key = Keys.survivalBestKey(fighterId)
                if (streak > (prefs[key] ?: 0)) prefs[key] = streak
            }
            val currentTrials = prefs[Keys.CLEARED_COMBO_TRIALS] ?: emptySet()
            prefs[Keys.CLEARED_COMBO_TRIALS] = currentTrials + merged.clearedComboTrials
            merged.fighterRecords.forEach { (fighterId, rec) ->
                val wKey = Keys.winsKey(fighterId)
                val lKey = Keys.lossesKey(fighterId)
                val cKey = Keys.comboKey(fighterId)
                if (rec.wins > (prefs[wKey] ?: 0)) prefs[wKey] = rec.wins
                if (rec.losses > (prefs[lKey] ?: 0)) prefs[lKey] = rec.losses
                if (rec.highestCombo > (prefs[cKey] ?: 0)) prefs[cKey] = rec.highestCombo
            }
            if (merged.dailyBestStreak > (prefs[Keys.DAILY_BEST_STREAK] ?: 0)) {
                prefs[Keys.DAILY_BEST_STREAK] = merged.dailyBestStreak
            }
            val localDate = prefs[Keys.DAILY_LAST_COMPLETED] ?: ""
            if (merged.dailyLastCompletedDateKey >= localDate) {
                prefs[Keys.DAILY_LAST_COMPLETED] = merged.dailyLastCompletedDateKey
                prefs[Keys.DAILY_CURRENT_STREAK] = merged.dailyCurrentStreak
            }
            val localCustTs = prefs[Keys.CUST_UPDATED_AT] ?: 0L
            val c = merged.customization.sanitized()
            if (c.updatedAtMillis >= localCustTs && c.updatedAtMillis > 0L) {
                prefs[Keys.CUST_FIGHTER_SKINS] = PlayerCustomization.serializeFighterSkins(c.fighterSkins)
                prefs[Keys.CUST_VFX_HUE] = c.vfxHue.name
                prefs[Keys.CUST_STAGE_MOOD] = c.stageMood.name
                prefs[Keys.CUST_UI_ACCENT] = c.uiAccentTheme.name
                prefs[Keys.CUST_COLORBLIND] = c.colorblindPalette.name
                prefs[Keys.CUST_MATCH_RULESET] = c.matchRuleset.encodeCompact()
                prefs[Keys.CUST_CALLSIGN] = c.playerCallsign
                prefs[Keys.CUST_TITLE] = c.titleId.name
                prefs[Keys.CUST_BADGE] = c.badgeId.name
                prefs[Keys.CUST_BORDER] = c.cardBorderId.name
                prefs[Keys.CUST_MUSIC_MOOD] = c.musicMood.name
                prefs[Keys.CUST_SFX_PACK] = c.sfxPack.name
                prefs[Keys.CUST_ANNOUNCER_PITCH] = c.announcerPitch
                prefs[Keys.CUST_ANNOUNCER_SPEED] = c.announcerSpeed
                prefs[Keys.CUST_UPDATED_AT] = c.updatedAtMillis
            }
        }
    }

    suspend fun clearProgress(
        clearRecords: Boolean,
        clearArcadeAndSurvival: Boolean,
        clearTrials: Boolean
    ) {
        if (!clearRecords && !clearArcadeAndSurvival && !clearTrials) return
        context.aetherDataStore.edit { prefs ->
            if (clearRecords) {
                for (key in prefs.asMap().keys.toList()) {
                    val name = key.name
                    if (
                        name.startsWith("fighter_wins_") ||
                        name.startsWith("fighter_losses_") ||
                        name.startsWith("fighter_combo_") ||
                        name.startsWith("h2h_wins_") ||
                        name.startsWith("h2h_losses_")
                    ) {
                        prefs.remove(key)
                    }
                }
            }
            if (clearArcadeAndSurvival) {
                prefs.remove(Keys.ARCADE_STAGE)
                prefs.remove(Keys.ARCADE_STREAK)
                prefs.remove(Keys.ARCADE_SCORE)
                prefs.remove(Keys.ARCADE_BEST_SCORE)
                prefs.remove(Keys.ARCADE_CHAMPION_CLEARED)
                prefs.remove(Keys.ARCADE_FIGHTER_ID)
                prefs.remove(Keys.ARCADE_OPPONENT_IDS)
                prefs.remove(Keys.ARCADE_STAGE_IDS)
                prefs.remove(Keys.SURVIVAL_BEST_STREAK)
                prefs.remove(Keys.SURVIVAL_BEST_FIGHTER_ID)
                prefs.remove(Keys.SURVIVAL_ACTIVE_FIGHTER_ID)
                prefs.remove(Keys.SURVIVAL_ACTIVE_WAVE)
                prefs.remove(Keys.SURVIVAL_ACTIVE_HEALTH_FRACTION)
                prefs.remove(Keys.SURVIVAL_ACTIVE_METER)
                prefs.remove(Keys.SURVIVAL_SEEN_OPPONENTS)
                prefs.remove(Keys.SURVIVAL_SEEN_STAGES)
                for (key in prefs.asMap().keys.toList()) {
                    if (key.name.startsWith("survival_best_")) {
                        prefs.remove(key)
                    }
                }
            }
            if (clearTrials) {
                prefs.remove(Keys.CLEARED_COMBO_TRIALS)
            }
        }
    }

    companion object {
        fun headToHeadKey(p1Id: String, p2Id: String): String = "${p1Id}_vs_${p2Id}"
    }
}
