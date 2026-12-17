package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ArcadeProgress
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.VisualStyle
import kotlinx.coroutines.flow.Flow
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

        val ARCADE_STAGE = intPreferencesKey("arcade_stage_index")
        val ARCADE_STREAK = intPreferencesKey("arcade_win_streak")
        val ARCADE_SCORE = intPreferencesKey("arcade_score")
        val ARCADE_BEST_SCORE = intPreferencesKey("arcade_best_score")
        val ARCADE_CHAMPION_CLEARED = booleanPreferencesKey("arcade_champion_cleared")
        val ARCADE_FIGHTER_ID = stringPreferencesKey("arcade_fighter_id")
        val CLEARED_COMBO_TRIALS = stringSetPreferencesKey("cleared_combo_trials")

        fun winsKey(fighterId: String) = intPreferencesKey("fighter_wins_$fighterId")
        fun lossesKey(fighterId: String) = intPreferencesKey("fighter_losses_$fighterId")
        fun comboKey(fighterId: String) = intPreferencesKey("fighter_combo_$fighterId")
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
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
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

    val arcadeProgressFlow: Flow<ArcadeProgress> = context.aetherDataStore.data.map { prefs ->
        ArcadeProgress(
            stageIndex = prefs[Keys.ARCADE_STAGE] ?: 0,
            winStreak = prefs[Keys.ARCADE_STREAK] ?: 0,
            score = prefs[Keys.ARCADE_SCORE] ?: 0,
            bestScore = prefs[Keys.ARCADE_BEST_SCORE] ?: 0,
            championCleared = prefs[Keys.ARCADE_CHAMPION_CLEARED] ?: false,
            fighterId = prefs[Keys.ARCADE_FIGHTER_ID] ?: ""
        )
    }

    val clearedComboTrialsFlow: Flow<Set<String>> = context.aetherDataStore.data.map { prefs ->
        prefs[Keys.CLEARED_COMBO_TRIALS] ?: emptySet()
    }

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
        }
    }

    suspend fun recordMatchResult(fighterId: String, won: Boolean, maxCombo: Int) {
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
}
