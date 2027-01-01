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
import com.example.model.ChallengeTowerCatalog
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
        val TOURNAMENT_CROWNS = intPreferencesKey("tournament_crowns")
        val TOURNAMENT_CHAMPION_STREAK = intPreferencesKey("tournament_champion_streak")
        val TOURNAMENT_BEST_CHAMPION_STREAK = intPreferencesKey("tournament_best_champion_streak")
        val TOURNAMENT_ACTIVE_BRACKET = stringPreferencesKey("tournament_active_bracket")
        val TOURNAMENT_BO5_FINAL = booleanPreferencesKey("tournament_bo5_final")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        val UNLOCKED_MILESTONES = stringSetPreferencesKey("unlocked_milestones")
        val UNLOCKED_CODEX_ENDINGS = stringSetPreferencesKey("unlocked_codex_endings")
        val TOWER_STARS = stringPreferencesKey("tower_stars")
        val DAILY_TOWER_BOUNTY_CLAIMED = stringPreferencesKey("daily_tower_bounty_claimed")
        val LOADOUT_PRESETS = stringPreferencesKey("fighter_loadout_presets")
        val ENFORCE_MASTERY_LOCKS = booleanPreferencesKey("enforce_mastery_locks")
        val TOWER_BEST_TIMES = stringPreferencesKey("tower_best_times")
        val DRILL_BEST_STREAKS = stringPreferencesKey("drill_best_streaks")
        val REPLAY_BOOKMARKS = stringPreferencesKey("replay_bookmarks")
        val WEEKLY_QUEST_STATE = stringPreferencesKey("weekly_quest_state")
        val FAVORITE_STAGES = stringPreferencesKey("favorite_stages")
        val AUTO_COMBO_ENABLED = booleanPreferencesKey("auto_combo_enabled")
        val PREFERRED_STRIKER_ID = stringPreferencesKey("preferred_striker_id")
        val GHOST_RIVAL_RECORDS = stringPreferencesKey("ghost_rival_records")
        val IMPORTED_GHOST_CODES = stringPreferencesKey("imported_ghost_codes")
        val GHOST_LEAGUE_STATE = stringPreferencesKey("ghost_league_state")
        val ACTIVE_RUN_PERKS = stringPreferencesKey("active_run_perks")
        val ALT_PALETTES = stringPreferencesKey("alt_palettes")
        val DAILY_BOUNTY_STATE = stringPreferencesKey("daily_bounty_state")
        val UNLOCKED_EPILOGUES = stringSetPreferencesKey("unlocked_epilogues")
        val RECORDER_LOOP_GAP_FRAMES = intPreferencesKey("recorder_loop_gap_frames")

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

        val UI_CONFIG_JSON = stringPreferencesKey("ui_customization_config_json")
        val SAVED_UI_PROFILES = stringPreferencesKey("saved_ui_profiles_json")

        fun winsKey(fighterId: String) = intPreferencesKey("fighter_wins_$fighterId")
        fun lossesKey(fighterId: String) = intPreferencesKey("fighter_losses_$fighterId")
        fun comboKey(fighterId: String) = intPreferencesKey("fighter_combo_$fighterId")
        fun survivalBestKey(fighterId: String) = intPreferencesKey("survival_best_$fighterId")
        fun h2hWinsKey(pairKey: String) = intPreferencesKey("h2h_wins_$pairKey")
        fun h2hLossesKey(pairKey: String) = intPreferencesKey("h2h_losses_$pairKey")
        fun masteryXpKey(fighterId: String) = intPreferencesKey("fighter_mastery_xp_$fighterId")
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
            ),
            autoComboEnabled = prefs[Keys.AUTO_COMBO_ENABLED] ?: false,
            preferredStrikerId = prefs[Keys.PREFERRED_STRIKER_ID] ?: ""
        )
    }.distinctUntilChanged()

    val ghostRivalRecordsFlow: Flow<Map<String, com.example.model.GhostRivalRecord>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.GhostRivalRecord.decodeMap(prefs[Keys.GHOST_RIVAL_RECORDS])
    }.distinctUntilChanged()

    val importedGhostDnaFlow: Flow<List<com.example.model.ShadowGhostDna>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.GhostDnaCodec.decodeList(prefs[Keys.IMPORTED_GHOST_CODES])
    }.distinctUntilChanged()

    suspend fun saveGhostRivalOutcome(replayId: String, ghostWon: Boolean) {
        context.aetherDataStore.edit { prefs ->
            val current = com.example.model.GhostRivalRecord.decodeMap(prefs[Keys.GHOST_RIVAL_RECORDS]).toMutableMap()
            val prev = current[replayId] ?: com.example.model.GhostRivalRecord(replayId)
            current[replayId] = if (ghostWon) {
                prev.copy(ghostWins = prev.ghostWins + 1)
            } else {
                prev.copy(ghostLosses = prev.ghostLosses + 1)
            }
            prefs[Keys.GHOST_RIVAL_RECORDS] = com.example.model.GhostRivalRecord.encodeMap(current)
        }
    }

    suspend fun saveImportedGhostCode(dna: com.example.model.ShadowGhostDna) {
        context.aetherDataStore.edit { prefs ->
            val existing = com.example.model.GhostDnaCodec.decodeList(prefs[Keys.IMPORTED_GHOST_CODES]).toMutableList()
            existing.removeAll { it.replayId == dna.replayId }
            existing.add(0, dna)
            val capped = existing.take(16)
            prefs[Keys.IMPORTED_GHOST_CODES] = com.example.model.GhostDnaCodec.encodeList(
                capped.map { com.example.model.GhostDnaCodec.encode(it) }
            )
        }
    }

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

    val tournamentCrownsFlow: Flow<Int> = context.aetherDataStore.data.map { prefs ->
        (prefs[Keys.TOURNAMENT_CROWNS] ?: 0).coerceAtLeast(0)
    }.distinctUntilChanged()

    val tournamentChampionStreakFlow: Flow<Int> = context.aetherDataStore.data.map { prefs ->
        (prefs[Keys.TOURNAMENT_CHAMPION_STREAK] ?: 0).coerceAtLeast(0)
    }.distinctUntilChanged()

    val tournamentBestChampionStreakFlow: Flow<Int> = context.aetherDataStore.data.map { prefs ->
        (prefs[Keys.TOURNAMENT_BEST_CHAMPION_STREAK] ?: 0).coerceAtLeast(0)
    }.distinctUntilChanged()

    val tournamentActiveBracketFlow: Flow<String?> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.TOURNAMENT_ACTIVE_BRACKET]
    }.distinctUntilChanged()

    val tournamentBestOfFinalFlow: Flow<Boolean> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.TOURNAMENT_BO5_FINAL] ?: false
    }.distinctUntilChanged()

    val tutorialCompletedFlow: Flow<Boolean> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.TUTORIAL_COMPLETED] ?: false
    }.distinctUntilChanged()

    val fighterMasteryXpFlow: Flow<Map<String, Int>> = context.aetherDataStore.data.map { prefs ->
        buildMap {
            for (f in FighterCatalog.fighters) {
                val xp = (prefs[Keys.masteryXpKey(f.id)] ?: 0).coerceAtLeast(0)
                if (xp > 0) put(f.id, xp)
            }
        }
    }.distinctUntilChanged()

    val unlockedMilestonesFlow: Flow<Set<String>> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.UNLOCKED_MILESTONES] ?: emptySet()
    }.distinctUntilChanged()

    val unlockedCodexEndingsFlow: Flow<Set<String>> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.UNLOCKED_CODEX_ENDINGS] ?: emptySet()
    }.distinctUntilChanged()

    val towerStarsFlow: Flow<Map<Int, Int>> = context.aetherDataStore.data.map { prefs ->
        ChallengeTowerCatalog.decodeTowerStars(prefs[Keys.TOWER_STARS])
    }.distinctUntilChanged()

    val dailyTowerBountyClaimedDateFlow: Flow<String> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.DAILY_TOWER_BOUNTY_CLAIMED] ?: ""
    }.distinctUntilChanged()

    val loadoutPresetsFlow: Flow<List<com.example.model.FighterLoadoutPreset>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.FighterLoadoutPreset.decodeList(prefs[Keys.LOADOUT_PRESETS])
    }.distinctUntilChanged()

    val enforceMasteryLocksFlow: Flow<Boolean> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.ENFORCE_MASTERY_LOCKS] ?: false
    }.distinctUntilChanged()

    val towerBestTimesFlow: Flow<Map<Int, Int>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.TowerBestTimesCodec.decode(prefs[Keys.TOWER_BEST_TIMES])
    }.distinctUntilChanged()

    val drillBestStreaksFlow: Flow<Map<com.example.model.TrainingDummyPreset, Int>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.DrillBestStreaksCodec.decode(prefs[Keys.DRILL_BEST_STREAKS])
    }.distinctUntilChanged()

    val replayBookmarksFlow: Flow<Map<String, List<Int>>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.ReplayBookmarksCodec.decode(prefs[Keys.REPLAY_BOOKMARKS])
    }.distinctUntilChanged()

    val weeklyQuestRawFlow: Flow<String> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.WEEKLY_QUEST_STATE] ?: ""
    }.distinctUntilChanged()

    val favoriteStagesFlow: Flow<Set<String>> = context.aetherDataStore.data.map { prefs ->
        com.example.model.FavoriteStagesCodec.decode(prefs[Keys.FAVORITE_STAGES])
    }.distinctUntilChanged()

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
            prefs[Keys.AUTO_COMBO_ENABLED] = settings.autoComboEnabled
            prefs[Keys.PREFERRED_STRIKER_ID] = settings.preferredStrikerId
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

    suspend fun recordTournamentCrown() {
        context.aetherDataStore.edit { prefs ->
            val current = (prefs[Keys.TOURNAMENT_CROWNS] ?: 0).coerceAtLeast(0)
            prefs[Keys.TOURNAMENT_CROWNS] = (current + 1).coerceAtMost(10_000)
            val nextStreak = ((prefs[Keys.TOURNAMENT_CHAMPION_STREAK] ?: 0).coerceAtLeast(0) + 1).coerceAtMost(10_000)
            prefs[Keys.TOURNAMENT_CHAMPION_STREAK] = nextStreak
            val prevBest = (prefs[Keys.TOURNAMENT_BEST_CHAMPION_STREAK] ?: 0).coerceAtLeast(0)
            if (nextStreak > prevBest) {
                prefs[Keys.TOURNAMENT_BEST_CHAMPION_STREAK] = nextStreak
            }
        }
    }

    suspend fun resetTournamentChampionStreak() {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.TOURNAMENT_CHAMPION_STREAK] = 0
        }
    }

    suspend fun saveUnlockedMilestones(ids: Set<String>) {
        if (ids.isEmpty()) return
        context.aetherDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_MILESTONES] ?: emptySet()
            val merged = (current + ids)
            if (merged != current) {
                prefs[Keys.UNLOCKED_MILESTONES] = merged
            }
        }
    }

    suspend fun saveActiveTournamentBracket(serialized: String?) {
        context.aetherDataStore.edit { prefs ->
            if (serialized.isNullOrBlank()) {
                prefs.remove(Keys.TOURNAMENT_ACTIVE_BRACKET)
            } else {
                prefs[Keys.TOURNAMENT_ACTIVE_BRACKET] = serialized
            }
        }
    }

    suspend fun setTournamentBestOfFinal(enabled: Boolean) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.TOURNAMENT_BO5_FINAL] = enabled
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.TUTORIAL_COMPLETED] = completed
        }
    }

    suspend fun addFighterMasteryXp(fighterId: String, amount: Int) {
        if (fighterId.isBlank() || amount <= 0) return
        context.aetherDataStore.edit { prefs ->
            val key = Keys.masteryXpKey(fighterId)
            val current = (prefs[key] ?: 0).coerceAtLeast(0)
            prefs[key] = (current + amount).coerceAtMost(com.example.model.FighterMasteryCatalog.MAX_XP_PER_FIGHTER)
        }
    }

    suspend fun unlockCodexEnding(fighterId: String) {
        if (fighterId.isBlank()) return
        context.aetherDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_CODEX_ENDINGS] ?: emptySet()
            if (fighterId !in current) {
                prefs[Keys.UNLOCKED_CODEX_ENDINGS] = current + fighterId
            }
        }
    }

    suspend fun markDailyTowerBountyClaimed(dateKey: String) {
        if (dateKey.isBlank()) return
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.DAILY_TOWER_BOUNTY_CLAIMED] = dateKey
        }
    }

    suspend fun saveLoadoutPresets(presets: List<com.example.model.FighterLoadoutPreset>) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.LOADOUT_PRESETS] = com.example.model.FighterLoadoutPreset.encodeList(presets)
        }
    }

    suspend fun setEnforceMasteryLocks(enabled: Boolean) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.ENFORCE_MASTERY_LOCKS] = enabled
        }
    }

    suspend fun recordTowerFloorBestTime(floor: Int, elapsedSeconds: Int) {
        if (floor !in 1..ChallengeTowerCatalog.floors.size || elapsedSeconds <= 0) return
        context.aetherDataStore.edit { prefs ->
            val current = com.example.model.TowerBestTimesCodec.decode(prefs[Keys.TOWER_BEST_TIMES]).toMutableMap()
            val prev = current[floor]
            if (prev == null || elapsedSeconds < prev) {
                current[floor] = elapsedSeconds
                prefs[Keys.TOWER_BEST_TIMES] = com.example.model.TowerBestTimesCodec.encode(current)
            }
        }
    }

    suspend fun recordDrillBestStreak(preset: com.example.model.TrainingDummyPreset, streak: Int) {
        if (streak <= 0) return
        context.aetherDataStore.edit { prefs ->
            val current = com.example.model.DrillBestStreaksCodec.decode(prefs[Keys.DRILL_BEST_STREAKS]).toMutableMap()
            val prev = current[preset] ?: 0
            if (streak > prev) {
                current[preset] = streak
                prefs[Keys.DRILL_BEST_STREAKS] = com.example.model.DrillBestStreaksCodec.encode(current)
            }
        }
    }

    suspend fun saveReplayBookmarks(bookmarks: Map<String, List<Int>>) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.REPLAY_BOOKMARKS] = com.example.model.ReplayBookmarksCodec.encode(bookmarks)
        }
    }

    suspend fun saveWeeklyQuestRaw(encoded: String) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.WEEKLY_QUEST_STATE] = encoded
        }
    }

    suspend fun saveFavoriteStages(stageIds: Set<String>) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.FAVORITE_STAGES] = com.example.model.FavoriteStagesCodec.encode(stageIds)
        }
    }

    suspend fun clearAllDrillBestStreaks() {
        context.aetherDataStore.edit { prefs ->
            prefs.remove(Keys.DRILL_BEST_STREAKS)
        }
    }

    suspend fun recordTowerFloorStars(floor: Int, stars: Int) {
        if (floor !in 1..ChallengeTowerCatalog.floors.size || stars <= 0) return
        val clamped = stars.coerceIn(1, ChallengeTowerCatalog.MAX_STARS_PER_FLOOR)
        context.aetherDataStore.edit { prefs ->
            val current = ChallengeTowerCatalog.decodeTowerStars(prefs[Keys.TOWER_STARS]).toMutableMap()
            val prev = current[floor] ?: 0
            if (clamped > prev) {
                current[floor] = clamped
                prefs[Keys.TOWER_STARS] = ChallengeTowerCatalog.encodeTowerStars(current)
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
            if (merged.tournamentCrowns > (prefs[Keys.TOURNAMENT_CROWNS] ?: 0)) {
                prefs[Keys.TOURNAMENT_CROWNS] = merged.tournamentCrowns.coerceIn(0, 10_000)
            }
            if (merged.unlockedMilestones.isNotEmpty()) {
                val currentMilestones = prefs[Keys.UNLOCKED_MILESTONES] ?: emptySet()
                prefs[Keys.UNLOCKED_MILESTONES] = currentMilestones + merged.unlockedMilestones
            }
            merged.fighterMasteryXp.forEach { (fighterId, xp) ->
                val key = Keys.masteryXpKey(fighterId)
                val bounded = xp.coerceIn(0, com.example.model.FighterMasteryCatalog.MAX_XP_PER_FIGHTER)
                if (bounded > (prefs[key] ?: 0)) prefs[key] = bounded
            }
            if (merged.unlockedCodexEndings.isNotEmpty()) {
                val currentEndings = prefs[Keys.UNLOCKED_CODEX_ENDINGS] ?: emptySet()
                prefs[Keys.UNLOCKED_CODEX_ENDINGS] = currentEndings + merged.unlockedCodexEndings
            }
            if (merged.towerStars.isNotEmpty()) {
                val currentStars = ChallengeTowerCatalog.decodeTowerStars(prefs[Keys.TOWER_STARS]).toMutableMap()
                merged.towerStars.forEach { (floor, stars) ->
                    val clamped = stars.coerceIn(0, ChallengeTowerCatalog.MAX_STARS_PER_FLOOR)
                    if (clamped > (currentStars[floor] ?: 0)) {
                        currentStars[floor] = clamped
                    }
                }
                prefs[Keys.TOWER_STARS] = ChallengeTowerCatalog.encodeTowerStars(currentStars)
            }
            if (merged.towerBestTimes.isNotEmpty()) {
                val currentTimes = com.example.model.TowerBestTimesCodec.decode(prefs[Keys.TOWER_BEST_TIMES]).toMutableMap()
                merged.towerBestTimes.forEach { (floor, sec) ->
                    if (floor in 1..ChallengeTowerCatalog.floors.size && sec > 0) {
                        val prev = currentTimes[floor]
                        if (prev == null || sec < prev) {
                            currentTimes[floor] = sec
                        }
                    }
                }
                prefs[Keys.TOWER_BEST_TIMES] = com.example.model.TowerBestTimesCodec.encode(currentTimes)
            }
            if (merged.drillBestStreaks.isNotEmpty()) {
                val currentDrills = com.example.model.DrillBestStreaksCodec.decode(prefs[Keys.DRILL_BEST_STREAKS]).toMutableMap()
                merged.drillBestStreaks.forEach { (preset, streak) ->
                    if (streak > (currentDrills[preset] ?: 0)) {
                        currentDrills[preset] = streak
                    }
                }
                prefs[Keys.DRILL_BEST_STREAKS] = com.example.model.DrillBestStreaksCodec.encode(currentDrills)
            }
            if (merged.favoriteStageIds.isNotEmpty()) {
                val currentFavs = com.example.model.FavoriteStagesCodec.decode(prefs[Keys.FAVORITE_STAGES])
                prefs[Keys.FAVORITE_STAGES] = com.example.model.FavoriteStagesCodec.encode(currentFavs + merged.favoriteStageIds)
            }
            if (merged.weeklyQuestStateRaw.isNotBlank()) {
                val localWeekly = prefs[Keys.WEEKLY_QUEST_STATE].orEmpty()
                prefs[Keys.WEEKLY_QUEST_STATE] = com.example.model.mergeWeeklyQuestRaw(localWeekly, merged.weeklyQuestStateRaw)
            }
            if (merged.tournamentChampionStreak > (prefs[Keys.TOURNAMENT_CHAMPION_STREAK] ?: 0)) {
                prefs[Keys.TOURNAMENT_CHAMPION_STREAK] = merged.tournamentChampionStreak.coerceIn(0, 10_000)
            }
            if (merged.tournamentBestChampionStreak > (prefs[Keys.TOURNAMENT_BEST_CHAMPION_STREAK] ?: 0)) {
                prefs[Keys.TOURNAMENT_BEST_CHAMPION_STREAK] = merged.tournamentBestChampionStreak.coerceIn(0, 10_000)
            }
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

    val ghostLeagueStateFlow: Flow<com.example.model.GhostLeagueState> = context.aetherDataStore.data
        .map { prefs -> com.example.model.GhostLeagueState.decode(prefs[Keys.GHOST_LEAGUE_STATE]) }
        .distinctUntilChanged()

    suspend fun saveGhostLeagueState(state: com.example.model.GhostLeagueState) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.GHOST_LEAGUE_STATE] = state.encode()
        }
    }

    val activeRunPerksFlow: Flow<List<String>> = context.aetherDataStore.data
        .map { prefs ->
            prefs[Keys.ACTIVE_RUN_PERKS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
        }
        .distinctUntilChanged()

    suspend fun saveActiveRunPerks(perkIds: List<String>) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_RUN_PERKS] = perkIds.distinct().joinToString(",")
        }
    }

    val altPalettesFlow: Flow<Map<String, String>> = context.aetherDataStore.data
        .map { prefs -> com.example.model.AltPaletteCatalog.decodeMap(prefs[Keys.ALT_PALETTES]) }
        .distinctUntilChanged()

    suspend fun saveAltPalette(fighterId: String, paletteId: String) {
        context.aetherDataStore.edit { prefs ->
            val current = com.example.model.AltPaletteCatalog.decodeMap(prefs[Keys.ALT_PALETTES]).toMutableMap()
            current[fighterId] = paletteId
            prefs[Keys.ALT_PALETTES] = com.example.model.AltPaletteCatalog.encodeMap(current)
        }
    }

    val dailyBountyStateFlow: Flow<com.example.model.DailyBountyProgressState> = context.aetherDataStore.data
        .map { prefs -> com.example.model.DailyBountyProgressState.decode(prefs[Keys.DAILY_BOUNTY_STATE]) }
        .distinctUntilChanged()

    suspend fun saveDailyBountyState(state: com.example.model.DailyBountyProgressState) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.DAILY_BOUNTY_STATE] = state.encode()
        }
    }

    val unlockedEpiloguesFlow: Flow<Set<String>> = context.aetherDataStore.data
        .map { prefs -> prefs[Keys.UNLOCKED_EPILOGUES].orEmpty() }
        .distinctUntilChanged()

    suspend fun unlockEpilogue(fighterId: String) {
        context.aetherDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_EPILOGUES].orEmpty()
            prefs[Keys.UNLOCKED_EPILOGUES] = current + fighterId
        }
    }

    val recorderLoopGapFramesFlow: Flow<Int> = context.aetherDataStore.data
        .map { prefs -> (prefs[Keys.RECORDER_LOOP_GAP_FRAMES] ?: 0).coerceIn(0, 90) }
        .distinctUntilChanged()

    suspend fun saveRecorderLoopGapFrames(frames: Int) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.RECORDER_LOOP_GAP_FRAMES] = frames.coerceIn(0, 90)
        }
    }

    val uiConfigFlow: Flow<com.example.model.UiCustomizationConfig> = context.aetherDataStore.data
        .map { prefs ->
            com.example.model.UiCustomizationConfig.fromJson(prefs[Keys.UI_CONFIG_JSON])
                ?: com.example.model.UiCustomizationConfig()
        }
        .distinctUntilChanged()

    suspend fun saveUiConfig(config: com.example.model.UiCustomizationConfig) {
        val safe = config.sanitized()
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.UI_CONFIG_JSON] = safe.toJson()
        }
    }

    val savedUiProfilesFlow: Flow<List<com.example.model.SavedUiProfile>> = context.aetherDataStore.data
        .map { prefs -> com.example.model.SavedUiProfilesCodec.decode(prefs[Keys.SAVED_UI_PROFILES]) }
        .distinctUntilChanged()

    suspend fun saveUiProfiles(profiles: List<com.example.model.SavedUiProfile>) {
        context.aetherDataStore.edit { prefs ->
            prefs[Keys.SAVED_UI_PROFILES] = com.example.model.SavedUiProfilesCodec.encode(profiles)
        }
    }

    companion object {
        fun headToHeadKey(p1Id: String, p2Id: String): String = "${p1Id}_vs_${p2Id}"
    }
}

