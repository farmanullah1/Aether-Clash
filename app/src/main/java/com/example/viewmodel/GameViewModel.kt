package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BundledArtCatalog
import com.example.audio.CombatAudioEngine
import com.example.audio.SfxType
import com.example.data.MatchReplayRepository
import com.example.data.PlayerPrefsRepository
import com.example.engine.CombatEngine
import com.example.engine.MatchReplayMetadata
import com.example.engine.MatchReplayRecorder
import com.example.engine.MatchReplayTape
import com.example.engine.SurvivalDifficultyScaler
import com.example.model.ActionType
import com.example.model.ArcadeProgress
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.CloudProfileSnapshot
import com.example.model.CombatSnapshot
import com.example.model.CombatVfxEvent
import com.example.model.CustomMatchRuleset
import com.example.model.CustomTouchLayout
import com.example.model.DailyChallengeCatalog
import com.example.model.DailyChallengeProgress
import com.example.model.DailyChallengeSpec
import com.example.model.DailyModifier
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HeadToHeadRecord
import com.example.model.HitSparkEvent
import com.example.model.MatchPhase
import com.example.model.MatchTelemetry
import com.example.model.MilestoneCatalog
import com.example.model.MilestoneSpec
import com.example.model.PlayerCustomization
import com.example.model.ScreenRoute
import com.example.model.ShadowGhostDna
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.model.SurvivalProgress
import com.example.model.TouchLayoutPreset
import com.example.model.TournamentBracketState
import com.example.model.TrainingDummyPreset
import com.example.model.TrainingRecorderMode
import com.example.model.VisualStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    val audioEngine = CombatAudioEngine(application)
    private val prefsRepo = PlayerPrefsRepository(application)
    private val replayRepo = MatchReplayRepository(application)
    private val replayRecorder = MatchReplayRecorder()
    private var lastFinishedReplayTape: MatchReplayTape? = null
    private var matchStartHpFraction: Float = 1f
    private var matchStartMeter: Float = 0f
    private var activeDailyModifier: DailyModifier? = null
    private var isDailySurvivalRun: Boolean = false
    private var activeReplayTape: MatchReplayTape? = null
    private var replayCursorFrame: Int = 0

    private val _sparkEvents = MutableSharedFlow<HitSparkEvent>(extraBufferCapacity = 32)
    val sparkEvents: SharedFlow<HitSparkEvent> = _sparkEvents.asSharedFlow()

    private val _vfxEvents = MutableSharedFlow<CombatVfxEvent>(extraBufferCapacity = 48)
    val vfxEvents: SharedFlow<CombatVfxEvent> = _vfxEvents.asSharedFlow()

    private val engine = CombatEngine(
        onSfx = { sfx ->
            val comboHint = when (sfx) {
                SfxType.HIT_LIGHT, SfxType.HIT_HEAVY, SfxType.COUNTER_HIT -> {
                    val s = _combatSnapshot.value
                    maxOf(s?.p1?.comboCount ?: 0, s?.p2?.comboCount ?: 0)
                }
                else -> 0
            }
            when (sfx) {
                SfxType.HIT_LIGHT, SfxType.HIT_HEAVY -> {
                    val s = _combatSnapshot.value
                    val attacker = if ((s?.p1?.action?.isAttack == true)) s.p1.fighter else s?.p2?.fighter
                    if (attacker != null) {
                        audioEngine.playArchetypeHit(attacker.silhouette, heavy = sfx == SfxType.HIT_HEAVY, comboCount = comboHint)
                    } else {
                        audioEngine.playSfx(sfx, comboHint)
                    }
                }
                else -> audioEngine.playSfx(sfx, comboHint)
            }
        },
        onAnnounce = { msg -> audioEngine.announce(msg) },
        onSpark = { spark -> _sparkEvents.tryEmit(spark) },
        onVfx = { vfx -> _vfxEvents.tryEmit(vfx) }
    )

    private val _route = MutableStateFlow(ScreenRoute.MAIN_MENU)
    val route: StateFlow<ScreenRoute> = _route.asStateFlow()

    private val _settingsReturnRoute = MutableStateFlow(ScreenRoute.MAIN_MENU)
    val settingsReturnRoute: StateFlow<ScreenRoute> = _settingsReturnRoute.asStateFlow()

    private val _gameMode = MutableStateFlow(GameMode.VERSUS)
    val gameMode: StateFlow<GameMode> = _gameMode.asStateFlow()

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _customization = MutableStateFlow(PlayerCustomization())
    val customization: StateFlow<PlayerCustomization> = _customization.asStateFlow()

    private val _uiConfig = MutableStateFlow(com.example.model.UiCustomizationConfig())
    val uiConfig: StateFlow<com.example.model.UiCustomizationConfig> = _uiConfig.asStateFlow()

    private val _savedUiProfiles = MutableStateFlow<List<com.example.model.SavedUiProfile>>(emptyList())
    val savedUiProfiles: StateFlow<List<com.example.model.SavedUiProfile>> = _savedUiProfiles.asStateFlow()

    private var appliedStartupRoute = false

    val fighterRecords: StateFlow<Map<String, FighterRecord>> = prefsRepo.fighterRecordsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val headToHeadRecords: StateFlow<Map<String, HeadToHeadRecord>> = prefsRepo.headToHeadRecordsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val arcadeProgress: StateFlow<ArcadeProgress> = prefsRepo.arcadeProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ArcadeProgress())

    val survivalProgress: StateFlow<SurvivalProgress> = prefsRepo.survivalProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SurvivalProgress())

    val clearedComboTrials: StateFlow<Set<String>> = prefsRepo.clearedComboTrialsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val tournamentCrowns: StateFlow<Int> = prefsRepo.tournamentCrownsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val tournamentBestOfFinal: StateFlow<Boolean> = prefsRepo.tournamentBestOfFinalFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val tutorialCompleted: StateFlow<Boolean> = prefsRepo.tutorialCompletedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val fighterMasteryXp: StateFlow<Map<String, Int>> = prefsRepo.fighterMasteryXpFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _lastMasteryXpAwarded = MutableStateFlow(0)
    val lastMasteryXpAwarded: StateFlow<Int> = _lastMasteryXpAwarded.asStateFlow()

    val unlockedMilestones: StateFlow<Set<String>> = prefsRepo.unlockedMilestonesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val unlockedCodexEndings: StateFlow<Set<String>> = prefsRepo.unlockedCodexEndingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val towerStars: StateFlow<Map<Int, Int>> = prefsRepo.towerStarsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _isSpectatorMode = MutableStateFlow(false)
    val isSpectatorMode: StateFlow<Boolean> = _isSpectatorMode.asStateFlow()

    private val _aiRivalStyle = MutableStateFlow(com.example.model.AiRivalStyle.BALANCED)
    val aiRivalStyle: StateFlow<com.example.model.AiRivalStyle> = _aiRivalStyle.asStateFlow()

    private val _p1AiRivalStyle = MutableStateFlow(com.example.model.AiRivalStyle.BALANCED)
    val p1AiRivalStyle: StateFlow<com.example.model.AiRivalStyle> = _p1AiRivalStyle.asStateFlow()

    private val _selectedGearModId = MutableStateFlow(com.example.model.FighterGearCatalog.DEFAULT_ID)
    val selectedGearModId: StateFlow<String> = _selectedGearModId.asStateFlow()

    private val _spectatorSpeed = MutableStateFlow(1)
    val spectatorSpeed: StateFlow<Int> = _spectatorSpeed.asStateFlow()

    private val _dailyTowerBounty = MutableStateFlow(
        com.example.model.DailyTowerBountyCatalog.specForEpochMillis(System.currentTimeMillis())
    )
    val dailyTowerBounty: StateFlow<com.example.model.DailyTowerBountySpec> = _dailyTowerBounty.asStateFlow()

    val dailyTowerBountyClaimedDate: StateFlow<String> = prefsRepo.dailyTowerBountyClaimedDateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val loadoutPresets: StateFlow<List<com.example.model.FighterLoadoutPreset>> = prefsRepo.loadoutPresetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val enforceMasteryLocks: StateFlow<Boolean> = prefsRepo.enforceMasteryLocksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val towerBestTimes: StateFlow<Map<Int, Int>> = prefsRepo.towerBestTimesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val drillBestStreaks: StateFlow<Map<TrainingDummyPreset, Int>> = prefsRepo.drillBestStreaksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val replayBookmarks: StateFlow<Map<String, List<Int>>> = prefsRepo.replayBookmarksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val weeklyQuestRaw: StateFlow<String> = prefsRepo.weeklyQuestRawFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val favoriteStageIds: StateFlow<Set<String>> = prefsRepo.favoriteStagesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _lastMatchPersonalBests = MutableStateFlow(com.example.model.PersonalBestFlags())
    val lastMatchPersonalBests: StateFlow<com.example.model.PersonalBestFlags> = _lastMatchPersonalBests.asStateFlow()

    private val _lastActiveReplayId = MutableStateFlow("")
    val lastActiveReplayId: StateFlow<String> = _lastActiveReplayId.asStateFlow()

    val tournamentChampionStreak: StateFlow<Int> = prefsRepo.tournamentChampionStreakFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val tournamentBestChampionStreak: StateFlow<Int> = prefsRepo.tournamentBestChampionStreakFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _replayHighlightReel = MutableStateFlow(false)
    val replayHighlightReel: StateFlow<Boolean> = _replayHighlightReel.asStateFlow()

    private val _lastMatchH2HDelta = MutableStateFlow<Pair<String, com.example.model.HeadToHeadRecord>?>(null)
    val lastMatchH2HDelta: StateFlow<Pair<String, com.example.model.HeadToHeadRecord>?> = _lastMatchH2HDelta.asStateFlow()

    fun toggleReplayHighlightReel() {
        playUiClick()
        val next = !_replayHighlightReel.value
        _replayHighlightReel.value = next
        if (next) {
            val marks = replayBookmarks.value[activeReplayId()].orEmpty()
            if (marks.isNotEmpty()) {
                val target = com.example.model.nextHighlightReelBookmark(marks, replayCursorFrame)
                if (target != null) seekReplayToFrame((target - 45).coerceAtLeast(0))
            }
            _replayPaused.value = false
        }
    }

    fun jumpNextReplayBookmark() {
        val marks = replayBookmarks.value[activeReplayId()].orEmpty()
        val target = com.example.model.nextHighlightReelBookmark(marks, replayCursorFrame) ?: return
        seekReplayToFrame((target - 30).coerceAtLeast(0))
    }

    fun clearNonFavoriteReplays() {
        playUiClick()
        viewModelScope.launch {
            replayRepo.deleteNonFavoriteReplays()
            refreshSavedReplays()
        }
    }

    fun toggleFavoriteStage(stageId: String) {
        playUiClick()
        val cur = favoriteStageIds.value.toMutableSet()
        if (!cur.add(stageId)) cur.remove(stageId)
        viewModelScope.launch { prefsRepo.saveFavoriteStages(cur) }
    }

    fun resetCurrentDrillScorecard() {
        playUiClick()
        _combatSnapshot.value = engine.resetDrillScorecard()
    }

    fun resetAllDrillBestStreaks() {
        playUiClick()
        viewModelScope.launch { prefsRepo.clearAllDrillBestStreaks() }
    }

    fun openCharacterSelectFromPause() {
        playUiClick()
        stopCombatLoop()
        _route.value = ScreenRoute.CHARACTER_SELECT
    }

    fun openStageSelectFromPause() {
        playUiClick()
        stopCombatLoop()
        _route.value = ScreenRoute.STAGE_SELECT
    }

    fun currentWeeklyWeekKey(): String =
        com.example.model.WeeklyQuestCatalog.utcWeekKeyFromEpochMillis(System.currentTimeMillis())

    fun claimWeeklyQuest(spec: com.example.model.WeeklyQuestSpec, fighterId: String = _selectedP1.value.id) {
        playUiClick()
        viewModelScope.launch {
            val weekKey = currentWeeklyWeekKey()
            val cur = com.example.model.WeeklyQuestState.decode(weeklyQuestRaw.value, weekKey)
            if (cur.isCompleted(spec) && !cur.isClaimed(spec)) {
                val updated = cur.copy(claimedQuestIds = cur.claimedQuestIds + spec.id)
                prefsRepo.saveWeeklyQuestRaw(updated.encode())
                prefsRepo.addFighterMasteryXp(fighterId, spec.bonusMasteryXp)
            }
        }
    }

    fun claimAllWeeklyQuests(fighterId: String = _selectedP1.value.id) {
        playUiClick()
        viewModelScope.launch {
            val weekKey = currentWeeklyWeekKey()
            val cur = com.example.model.WeeklyQuestState.decode(weeklyQuestRaw.value, weekKey)
            val claimable = com.example.model.WeeklyQuestCatalog.questsForWeek(weekKey)
                .filter { cur.isCompleted(it) && !cur.isClaimed(it) }
            if (claimable.isNotEmpty()) {
                val totalXp = claimable.sumOf { it.bonusMasteryXp }
                val updated = cur.copy(claimedQuestIds = cur.claimedQuestIds + claimable.map { it.id })
                prefsRepo.saveWeeklyQuestRaw(updated.encode())
                prefsRepo.addFighterMasteryXp(fighterId, totalXp)
            }
        }
    }

    fun toggleReplayBookmark(replayId: String, frameIndex: Int) {
        if (replayId.isBlank() || frameIndex < 0) return
        playUiClick()
        val cur = replayBookmarks.value.toMutableMap()
        val list = cur[replayId].orEmpty().toMutableList()
        val nearbyIdx = list.indexOfFirst { kotlin.math.abs(it - frameIndex) <= 15 }
        if (nearbyIdx >= 0) {
            list.removeAt(nearbyIdx)
        } else {
            list.add(frameIndex)
        }
        val normalized = list.distinct().sorted().take(com.example.model.ReplayBookmarksCodec.MAX_BOOKMARKS_PER_REPLAY)
        if (normalized.isEmpty()) cur.remove(replayId) else cur[replayId] = normalized
        viewModelScope.launch { prefsRepo.saveReplayBookmarks(cur) }
    }

    fun toggleCurrentReplayBookmark() {
        val id = activeReplayTape?.metadata?.id ?: return
        toggleReplayBookmark(id, _replayFrameIndex.value)
    }

    fun activeReplayId(): String = activeReplayTape?.metadata?.id ?: ""

    fun seekReplayToFrame(targetFrame: Int) {
        val tape = activeReplayTape ?: return
        val clamped = targetFrame.coerceIn(0, tape.metadata.totalFrames.coerceAtLeast(0))
        val p1 = FighterCatalog.byId(tape.metadata.p1FighterId)
        val p2 = FighterCatalog.byId(tape.metadata.p2FighterId)
        val st = StageCatalog.byId(tape.metadata.stageId)
        val startHp = if (tape.metadata.mode == GameMode.SURVIVAL) {
            (tape.metadata.p1StartHealthFraction * p1.maxHealth).coerceIn(1f, p1.maxHealth)
        } else {
            null
        }
        val replayRules = CustomMatchRuleset.decodeCompact(tape.metadata.customRulesetCompact)
        engine.startMatch(
            p1Fighter = p1,
            p2Fighter = p2,
            stageSpec = st,
            gameMode = tape.metadata.mode,
            aiDifficulty = tape.metadata.difficulty,
            hazardsEnabled = tape.metadata.stageHazardsEnabled,
            dummyPreset = TrainingDummyPreset.STAND,
            showHitboxes = _settings.value.trainingShowHitboxes,
            isP2Human = true,
            roundsToWin = if (tape.metadata.mode == GameMode.SURVIVAL) 1 else replayRules.roundsToWin,
            p1StartingHealth = startHp,
            p1StartingMeter = tape.metadata.p1StartMeter,
            isReplayMode = true,
            customRuleset = replayRules
        )
        replayCursorFrame = 0
        for (i in 0 until clamped) {
            val rf = tape.frameAt(i)
            engine.step(rf.toP1Input(), rf.toP2Input())
            replayCursorFrame++
        }
        _replayFrameIndex.value = replayCursorFrame
        _combatSnapshot.value = engine.step(MatchReplayTape.EMPTY_FRAME.toP1Input(), MatchReplayTape.EMPTY_FRAME.toP2Input())
    }

    fun setAiRivalStyle(style: com.example.model.AiRivalStyle) {
        playUiClick()
        _aiRivalStyle.value = style
    }

    fun setP1AiRivalStyle(style: com.example.model.AiRivalStyle) {
        playUiClick()
        _p1AiRivalStyle.value = style
    }

    fun toggleSpectatorSpeed() {
        playUiClick()
        _spectatorSpeed.value = if (_spectatorSpeed.value == 1) 2 else 1
    }

    fun setEnforceMasteryLocks(enabled: Boolean) {
        playUiClick()
        viewModelScope.launch { prefsRepo.setEnforceMasteryLocks(enabled) }
    }

    fun saveCurrentLoadoutPreset(label: String, fighterId: String) {
        playUiClick()
        val cust = _customization.value
        val skin = cust.skinFor(fighterId)
        val preset = com.example.model.FighterLoadoutPreset(
            id = "lp_${System.currentTimeMillis() % 1000000}",
            label = label.trim().take(18).ifBlank { "Preset ${loadoutPresets.value.size + 1}" },
            fighterSkin = skin,
            vfxHue = cust.vfxHue,
            aiRivalStyle = _aiRivalStyle.value
        )
        val updated = (loadoutPresets.value + preset).takeLast(com.example.model.FighterLoadoutPreset.MAX_PRESETS)
        viewModelScope.launch { prefsRepo.saveLoadoutPresets(updated) }
    }

    fun deleteLoadoutPreset(presetId: String) {
        playUiClick()
        val updated = loadoutPresets.value.filterNot { it.id == presetId }
        viewModelScope.launch { prefsRepo.saveLoadoutPresets(updated) }
    }

    fun applyLoadoutPreset(preset: com.example.model.FighterLoadoutPreset, fighterId: String) {
        playUiClick()
        _aiRivalStyle.value = preset.aiRivalStyle
        updateCustomization { cur ->
            val nextSkins = cur.fighterSkins.toMutableMap().apply { put(fighterId, preset.fighterSkin) }
            cur.copy(fighterSkins = nextSkins, vfxHue = preset.vfxHue)
        }
    }

    fun selectGearMod(modId: String) {
        playUiClick()
        _selectedGearModId.value = com.example.model.FighterGearCatalog.byId(modId).id
    }

    fun launchDojoLesson(lesson: com.example.model.DojoLessonSpec) {
        playUiClick()
        _gameMode.value = GameMode.TRAINING
        _isP2Human.value = false
        _isSpectatorMode.value = false
        _trainingDummyPreset.value = lesson.dummyPreset
        engine.setTrainingDummyPreset(lesson.dummyPreset)
        startMatch()
    }

    fun generateMatchupChallengeCode(): String =
        com.example.model.MatchupChallengeCode(
            p1FighterId = _selectedP1.value.id,
            p2FighterId = _selectedP2.value.id,
            stageId = _selectedStage.value.id,
            difficulty = _settings.value.difficulty,
            p1RivalStyle = _p1AiRivalStyle.value,
            p2RivalStyle = _aiRivalStyle.value,
            ruleset = _customization.value.matchRuleset
        ).encode()

    fun applyMatchupChallengeCode(raw: String): Boolean {
        val decoded = com.example.model.MatchupChallengeCode.decode(raw) ?: return false
        playUiClick()
        _gameMode.value = GameMode.VERSUS
        _isP2Human.value = false
        _selectedP1.value = FighterCatalog.byId(decoded.p1FighterId)
        _selectedP2.value = FighterCatalog.byId(decoded.p2FighterId)
        _selectedStage.value = StageCatalog.byId(decoded.stageId)
        _p1AiRivalStyle.value = decoded.p1RivalStyle
        _aiRivalStyle.value = decoded.p2RivalStyle
        updateDifficulty(decoded.difficulty)
        updateCustomization { it.copy(matchRuleset = decoded.ruleset.sanitized) }
        return true
    }

    fun prepareQuickMatch(): Triple<FighterSpec, FighterSpec, StageSpec> {
        playUiClick()
        val fighters = FighterCatalog.fighters
        val f1 = fighters.random()
        val f2 = fighters.filter { it.id != f1.id }.randomOrNull() ?: f1
        val stg = StageCatalog.stages.random()
        _gameMode.value = GameMode.VERSUS
        _isP2Human.value = false
        _isSpectatorMode.value = false
        _selectedP1.value = f1
        _selectedP2.value = f2
        _selectedStage.value = stg
        return Triple(f1, f2, stg)
    }

    private val _activeTowerFloor = MutableStateFlow(com.example.model.ChallengeTowerCatalog.floors.first())
    val activeTowerFloor: StateFlow<com.example.model.TowerFloorSpec> = _activeTowerFloor.asStateFlow()

    private val _lastTowerStarsEarned = MutableStateFlow(0)
    val lastTowerStarsEarned: StateFlow<Int> = _lastTowerStarsEarned.asStateFlow()

    val milestones: StateFlow<List<MilestoneSpec>> = combine(
        tournamentCrowns,
        clearedComboTrials,
        survivalProgress,
        fighterRecords,
        headToHeadRecords
    ) { crowns, trials, survival, records, h2h ->
        MilestoneCatalog.evaluate(
            tournamentCrowns = crowns,
            clearedTrialsCount = trials.size,
            survivalBestStreak = survival.bestStreak,
            fighterRecords = records,
            headToHead = h2h
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _tournamentBracket = MutableStateFlow(TournamentBracketState())
    val tournamentBracket: StateFlow<TournamentBracketState> = _tournamentBracket.asStateFlow()

    val dailyProgress: StateFlow<DailyChallengeProgress> = prefsRepo.dailyProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, DailyChallengeProgress())

    private val _dailyChallenge = MutableStateFlow(DailyChallengeCatalog.specForEpochMillis(System.currentTimeMillis()))
    val dailyChallenge: StateFlow<DailyChallengeSpec> = _dailyChallenge.asStateFlow()

    private val _dailyToastStreak = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val dailyToastStreak: SharedFlow<Int> = _dailyToastStreak.asSharedFlow()

    private val _savedReplays = MutableStateFlow<List<MatchReplayMetadata>>(emptyList())
    val savedReplays: StateFlow<List<MatchReplayMetadata>> = _savedReplays.asStateFlow()

    private val _ghostDnaList = MutableStateFlow<List<ShadowGhostDna>>(emptyList())
    val ghostDnaList: StateFlow<List<ShadowGhostDna>> = _ghostDnaList.asStateFlow()

    private val _activeShadowGhostDna = MutableStateFlow<ShadowGhostDna?>(null)
    val activeShadowGhostDna: StateFlow<ShadowGhostDna?> = _activeShadowGhostDna.asStateFlow()

    private val _previousMatchTelemetry = MutableStateFlow<MatchTelemetry?>(null)
    val previousMatchTelemetry: StateFlow<MatchTelemetry?> = _previousMatchTelemetry.asStateFlow()

    val ghostRivalRecords: StateFlow<Map<String, com.example.model.GhostRivalRecord>> = prefsRepo.ghostRivalRecordsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val importedGhostDna: StateFlow<List<com.example.model.ShadowGhostDna>> = prefsRepo.importedGhostDnaFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val ghostLeagueState: StateFlow<com.example.model.GhostLeagueState> = prefsRepo.ghostLeagueStateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.model.GhostLeagueState())

    val activeRunPerks: StateFlow<List<String>> = prefsRepo.activeRunPerksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val altPalettes: StateFlow<Map<String, String>> = prefsRepo.altPalettesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val dailyBountyState: StateFlow<com.example.model.DailyBountyProgressState> = prefsRepo.dailyBountyStateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.model.DailyBountyProgressState())

    val unlockedEpilogues: StateFlow<Set<String>> = prefsRepo.unlockedEpiloguesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _photoModeState = MutableStateFlow(com.example.model.PhotoModeState())
    val photoModeState: StateFlow<com.example.model.PhotoModeState> = _photoModeState.asStateFlow()

    private val _activeEpilogue = MutableStateFlow<com.example.model.ArcadeEpilogueSpec?>(null)
    val activeEpilogue: StateFlow<com.example.model.ArcadeEpilogueSpec?> = _activeEpilogue.asStateFlow()

    fun selectAltPalette(fighterId: String, paletteId: String) {
        playUiClick()
        viewModelScope.launch { prefsRepo.saveAltPalette(fighterId, paletteId) }
    }

    fun claimDailyBounty(bountyId: String) {
        playUiClick()
        val today = com.example.model.DailyChallengeCatalog.utcDateKeyFromEpochMillis(System.currentTimeMillis())
        val next = dailyBountyState.value.claimBounty(today, bountyId)
        viewModelScope.launch { prefsRepo.saveDailyBountyState(next) }
    }

    fun claimSeasonTier(tier: Int) {
        playUiClick()
        val next = dailyBountyState.value.claimSeasonTier(tier)
        viewModelScope.launch { prefsRepo.saveDailyBountyState(next) }
    }

    fun enterPhotoMode() {
        playUiClick()
        _photoModeState.value = com.example.model.PhotoModeState(enabled = true)
    }

    fun updatePhotoMode(next: com.example.model.PhotoModeState) {
        _photoModeState.value = next
    }

    fun exitPhotoMode() {
        playUiClick()
        _photoModeState.value = com.example.model.PhotoModeState(enabled = false)
    }

    fun openArcadeEpilogue(fighter: com.example.model.FighterSpec) {
        playUiClick()
        _activeEpilogue.value = com.example.model.ArcadeEpilogueCatalog.epilogueFor(fighter)
    }

    fun dismissArcadeEpilogue() {
        playUiClick()
        _activeEpilogue.value = null
    }

    private val _pendingPerkDraft = MutableStateFlow<List<com.example.model.RunPerkSpec>>(emptyList())
    val pendingPerkDraft: StateFlow<List<com.example.model.RunPerkSpec>> = _pendingPerkDraft.asStateFlow()

    fun selectRunPerk(perkId: String) {
        playUiClick()
        val updated = (activeRunPerks.value + perkId).distinct()
        _pendingPerkDraft.value = emptyList()
        viewModelScope.launch {
            prefsRepo.saveActiveRunPerks(updated)
        }
        startMatchWithPerks(updated)
    }

    fun skipPerkDraft() {
        playUiClick()
        _pendingPerkDraft.value = emptyList()
        startMatchWithPerks(activeRunPerks.value)
    }

    fun clearActiveRunPerks() {
        viewModelScope.launch { prefsRepo.saveActiveRunPerks(emptyList()) }
    }

    private fun startMatchWithPerks(overridePerks: List<String>) {
        val mode = _gameMode.value
        val activePerks = if (mode == GameMode.SURVIVAL || mode == GameMode.CHALLENGE_TOWER) overridePerks else emptyList()
        startMatch(overrideActivePerkIds = activePerks)
    }

    private var autoComboStep = 0
    private var autoComboLastTapMs = 0L

    private val _lastMatchReplaySaved = MutableStateFlow(false)
    val lastMatchReplaySaved: StateFlow<Boolean> = _lastMatchReplaySaved.asStateFlow()

    private val _replayPaused = MutableStateFlow(false)
    val replayPaused: StateFlow<Boolean> = _replayPaused.asStateFlow()

    private val _replaySpeed = MutableStateFlow(1f)
    val replaySpeed: StateFlow<Float> = _replaySpeed.asStateFlow()

    private val _replayFrameIndex = MutableStateFlow(0)
    val replayFrameIndex: StateFlow<Int> = _replayFrameIndex.asStateFlow()

    private val _replayTotalFrames = MutableStateFlow(0)
    val replayTotalFrames: StateFlow<Int> = _replayTotalFrames.asStateFlow()

    private val _replayRoundCount = MutableStateFlow(1)
    val replayRoundCount: StateFlow<Int> = _replayRoundCount.asStateFlow()

    private val _showTouchEditor = MutableStateFlow(false)
    val showTouchEditor: StateFlow<Boolean> = _showTouchEditor.asStateFlow()

    private val _selectedP1 = MutableStateFlow(FighterCatalog.byId(BundledArtCatalog.FEATURED_P1_ID))
    val selectedP1: StateFlow<FighterSpec> = _selectedP1.asStateFlow()

    private val _selectedP2 = MutableStateFlow(FighterCatalog.byId(BundledArtCatalog.FEATURED_P2_ID))
    val selectedP2: StateFlow<FighterSpec> = _selectedP2.asStateFlow()

    private val _selectedStage = MutableStateFlow(StageCatalog.byId(BundledArtCatalog.FEATURED_STAGE_ID))
    val selectedStage: StateFlow<StageSpec> = _selectedStage.asStateFlow()

    private val _isP2Human = MutableStateFlow(false)
    val isP2Human: StateFlow<Boolean> = _isP2Human.asStateFlow()

    private val _arcadeStageIndex = MutableStateFlow(0)
    val arcadeStageIndex: StateFlow<Int> = _arcadeStageIndex.asStateFlow()

    private val _lastCompletedArcadeScore = MutableStateFlow(0)
    val lastCompletedArcadeScore: StateFlow<Int> = _lastCompletedArcadeScore.asStateFlow()

    private val _lastCompletedArcadeStreak = MutableStateFlow(0)
    val lastCompletedArcadeStreak: StateFlow<Int> = _lastCompletedArcadeStreak.asStateFlow()

    private val _survivalWave = MutableStateFlow(1)
    val survivalWave: StateFlow<Int> = _survivalWave.asStateFlow()

    private val _survivalLastClearedStreak = MutableStateFlow(0)
    val survivalLastClearedStreak: StateFlow<Int> = _survivalLastClearedStreak.asStateFlow()

    private val _survivalCarryHealthFraction = MutableStateFlow(1f)
    val survivalCarryHealthFraction: StateFlow<Float> = _survivalCarryHealthFraction.asStateFlow()

    private val _activeSurvivalDifficulty = MutableStateFlow(Difficulty.NORMAL)
    val activeSurvivalDifficulty: StateFlow<Difficulty> = _activeSurvivalDifficulty.asStateFlow()

    private val _survivalTierEscalated = MutableStateFlow(false)
    val survivalTierEscalated: StateFlow<Boolean> = _survivalTierEscalated.asStateFlow()

    private val _trainingDummyPreset = MutableStateFlow(TrainingDummyPreset.STAND)
    val trainingDummyPreset: StateFlow<TrainingDummyPreset> = _trainingDummyPreset.asStateFlow()

    private val _combatSnapshot = MutableStateFlow<CombatSnapshot?>(null)
    val combatSnapshot: StateFlow<CombatSnapshot?> = _combatSnapshot.asStateFlow()

    private val _lastTelemetry = MutableStateFlow<MatchTelemetry?>(null)
    val lastTelemetry: StateFlow<MatchTelemetry?> = _lastTelemetry.asStateFlow()

    private val _turntablePreviewAction = MutableStateFlow(ActionType.IDLE)
    val turntablePreviewAction: StateFlow<ActionType> = _turntablePreviewAction.asStateFlow()

    private val _turntablePreviewFrame = MutableStateFlow(0)
    val turntablePreviewFrame: StateFlow<Int> = _turntablePreviewFrame.asStateFlow()

    // Live input latches for P1 (touch/keyboard/gamepad 1) and P2 (split keyboard/gamepad 2)
    private val p1Latch = LiveInputLatch()
    private val p2Latch = LiveInputLatch()

    // Active rolled Arcade ladder (shared between VS banner preview, match start, and persistence)
    private var activeArcadeFighterId: String = ""
    private var activeArcadeOpponents: List<String> = emptyList()
    private var activeArcadeStages: List<String> = emptyList()

    // Endless Survival wave queue & carry-over state
    private val survivalOpponentBag = ArrayDeque<String>()
    private val survivalStageBag = ArrayDeque<String>()
    private val survivalSeenOpponents = mutableListOf<String>()
    private val survivalSeenStages = mutableListOf<String>()
    private var survivalLastOpponentId: String? = null
    private var survivalLastStageId: String? = null
    private var survivalPendingP1Health: Float? = null
    private var survivalPendingP1Meter: Float = 0f
    private var survivalPendingMatchup: Pair<FighterSpec, StageSpec>? = null
    private var survivalPendingForP1Id: String = ""
    private var survivalPendingWasReset: Boolean = false

    private var simJob: Job? = null
    private var previewJob: Job? = null
    private var previewCycleIdx = 0
    private var lastRecordedTelemetry: MatchTelemetry? = null
    private val pendingClearedTrials = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var hasPendingSettingsSave = false
    internal val settingsSaveCount = AtomicInteger(0)
    private val inFlightSettingsWrites = AtomicInteger(0)
    private var settingsSaveJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { loaded ->
                if (inFlightSettingsWrites.get() > 0) return@collect
                val current = _settings.value
                val effective = if (hasPendingSettingsSave) {
                    loaded.copy(
                        sfxVolume = current.sfxVolume,
                        musicVolume = current.musicVolume,
                        hudScale = current.hudScale,
                        hudOpacity = current.hudOpacity,
                        touchEdgeInsetDp = current.touchEdgeInsetDp
                    )
                } else {
                    loaded
                }
                _settings.value = effective
                audioEngine.sfxVolume = effective.sfxVolume
                audioEngine.musicVolume = effective.musicVolume
                audioEngine.announcerEnabled = effective.announcerEnabled
                engine.setDifficulty(effective.difficulty)
                engine.setStageHazardsEnabled(effective.stageHazardsEnabled)
                engine.setTrainingShowHitboxes(effective.trainingShowHitboxes)
            }
        }
        viewModelScope.launch {
            prefsRepo.customizationFlow.collect { loaded ->
                _customization.value = loaded
                audioEngine.updateAudioCustomization(
                    mood = loaded.musicMood,
                    pack = loaded.sfxPack,
                    pitch = loaded.announcerPitch,
                    speed = loaded.announcerSpeed
                )
            }
        }
        viewModelScope.launch {
            prefsRepo.uiConfigFlow.collect { loaded ->
                _uiConfig.value = loaded
                if (!appliedStartupRoute) {
                    appliedStartupRoute = true
                    if (_route.value == ScreenRoute.MAIN_MENU) {
                        when (loaded.startupRoute) {
                            com.example.model.StartupRouteOption.MAIN_MENU -> Unit
                            com.example.model.StartupRouteOption.CHARACTER_SELECT -> {
                                _route.value = ScreenRoute.CHARACTER_SELECT
                            }
                            com.example.model.StartupRouteOption.CHALLENGE_TOWER -> {
                                _route.value = ScreenRoute.CHALLENGE_TOWER
                            }
                            com.example.model.StartupRouteOption.CAREER_HUB -> {
                                _route.value = ScreenRoute.CAREER_HUB
                            }
                            com.example.model.StartupRouteOption.TRAINING_LAB -> {
                                _gameMode.value = GameMode.TRAINING
                                _route.value = ScreenRoute.CHARACTER_SELECT
                            }
                            com.example.model.StartupRouteOption.CLOUD_HUB -> {
                                _route.value = ScreenRoute.CLOUD_HUB
                            }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.savedUiProfilesFlow.collect { loaded ->
                _savedUiProfiles.value = loaded
            }
        }
        viewModelScope.launch {
            val savedRaw = prefsRepo.tournamentActiveBracketFlow.first()
            val restored = TournamentBracketState.deserialize(savedRaw)
            if (restored != null && _tournamentBracket.value.playerFighterId.isBlank()) {
                _tournamentBracket.value = restored
            }
        }
    }

    private fun writeSettingsAsync(snapshot: GameSettings) {
        hasPendingSettingsSave = false
        settingsSaveCount.incrementAndGet()
        inFlightSettingsWrites.incrementAndGet()
        settingsSaveJob?.cancel()
        settingsSaveJob = viewModelScope.launch {
            try {
                prefsRepo.saveSettings(snapshot)
            } finally {
                inFlightSettingsWrites.decrementAndGet()
            }
        }
    }

    private fun updateAndSaveSettings(transform: (GameSettings) -> GameSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        writeSettingsAsync(next)
    }

    fun persistSettings() {
        if (!hasPendingSettingsSave) return
        writeSettingsAsync(_settings.value)
    }

    fun playUiClick() {
        audioEngine.playSfx(SfxType.UI_CLICK)
    }

    private fun clearActiveArcadeLadder() {
        activeArcadeFighterId = ""
        activeArcadeOpponents = emptyList()
        activeArcadeStages = emptyList()
    }

    private fun resetSurvivalRunState() {
        _survivalWave.value = 1
        _survivalCarryHealthFraction.value = 1f
        _survivalTierEscalated.value = false
        survivalOpponentBag.clear()
        survivalStageBag.clear()
        survivalSeenOpponents.clear()
        survivalSeenStages.clear()
        survivalLastOpponentId = null
        survivalLastStageId = null
        survivalPendingP1Health = null
        survivalPendingP1Meter = 0f
        survivalPendingMatchup = null
        survivalPendingForP1Id = ""
        survivalPendingWasReset = false
    }

    fun prepareNewArcadeRun(
        p1Fighter: FighterSpec,
        random: Random = Random.Default
    ): Pair<FighterSpec, StageSpec> {
        val (opponents, stages) = buildArcadeLadder(p1Fighter.id, random)
        activeArcadeFighterId = p1Fighter.id
        activeArcadeOpponents = opponents
        activeArcadeStages = stages
        return FighterCatalog.byId(opponents.first()) to StageCatalog.byId(stages.first())
    }

    fun previewArcadeMatchup(p1Fighter: FighterSpec, stageIdx: Int): Pair<FighterSpec, StageSpec> {
        val clampedIdx = stageIdx.coerceIn(0, ARCADE_LADDER_SIZE - 1)
        val persisted = arcadeProgress.value
        val activeValid = activeArcadeFighterId == p1Fighter.id &&
            isValidArcadeLadder(p1Fighter.id, activeArcadeOpponents, activeArcadeStages)
        val persistedValid = persisted.stageIndex > 0 &&
            persisted.fighterId == p1Fighter.id &&
            isValidArcadeLadder(p1Fighter.id, persisted.opponentIds, persisted.stageIds)
        val opponents = when {
            activeValid -> activeArcadeOpponents
            persistedValid -> persisted.opponentIds
            else -> null
        }
        val stages = when {
            activeValid -> activeArcadeStages
            persistedValid -> persisted.stageIds
            else -> null
        }
        if (opponents != null && stages != null) {
            return FighterCatalog.byId(opponents[clampedIdx]) to StageCatalog.byId(stages[clampedIdx])
        }
        // Deterministic legacy fallback for saved ArcadeProgress created before ladder persistence
        val challenger = if (clampedIdx == ARCADE_STAGE_INDICES.lastIndex) {
            val bossId = if (p1Fighter.id == "drax") "nyx" else "drax"
            FighterCatalog.byId(bossId)
        } else {
            val pool = FighterCatalog.fighters.filter { it.id != p1Fighter.id && it.id != "drax" }
            pool[clampedIdx % pool.size]
        }
        return challenger to StageCatalog.stages[ARCADE_STAGE_INDICES[clampedIdx]]
    }

    fun prepareNextSurvivalMatchup(
        p1Fighter: FighterSpec,
        resetRun: Boolean,
        random: Random = Random.Default
    ): Pair<FighterSpec, StageSpec> {
        if (
            survivalPendingMatchup != null &&
            survivalPendingForP1Id == p1Fighter.id &&
            survivalPendingWasReset == resetRun
        ) {
            return survivalPendingMatchup!!
        }
        if (resetRun) {
            resetSurvivalRunState()
        }
        if (survivalOpponentBag.isEmpty()) {
            survivalSeenOpponents.clear()
            val shuffled = FighterCatalog.fighters
                .map { it.id }
                .filter { it != p1Fighter.id }
                .shuffled(random)
            survivalOpponentBag.addAll(shuffled)
            if (survivalOpponentBag.size > 1 && survivalOpponentBag.first() == survivalLastOpponentId) {
                survivalOpponentBag.addLast(survivalOpponentBag.removeFirst())
            }
        }
        if (survivalStageBag.isEmpty()) {
            survivalSeenStages.clear()
            val shuffledStages = StageCatalog.stages
                .map { it.id }
                .shuffled(random)
            survivalStageBag.addAll(shuffledStages)
            if (survivalStageBag.size > 1 && survivalStageBag.first() == survivalLastStageId) {
                survivalStageBag.addLast(survivalStageBag.removeFirst())
            }
        }
        val nextOpponent = FighterCatalog.byId(survivalOpponentBag.removeFirst())
        val nextStage = StageCatalog.byId(survivalStageBag.removeFirst())
        val pair = nextOpponent to nextStage
        survivalPendingMatchup = pair
        survivalPendingForP1Id = p1Fighter.id
        survivalPendingWasReset = resetRun
        return pair
    }

    private fun consumeSurvivalMatchup(p1Fighter: FighterSpec, resetRun: Boolean) {
        val (opp, stage) = if (
            survivalPendingMatchup != null &&
            survivalPendingForP1Id == p1Fighter.id &&
            survivalPendingWasReset == resetRun
        ) {
            survivalPendingMatchup!!
        } else {
            prepareNextSurvivalMatchup(p1Fighter, resetRun)
        }
        survivalPendingMatchup = null
        survivalPendingForP1Id = ""
        survivalPendingWasReset = false
        survivalLastOpponentId = opp.id
        survivalLastStageId = stage.id
        if (opp.id !in survivalSeenOpponents) survivalSeenOpponents.add(opp.id)
        if (stage.id !in survivalSeenStages) survivalSeenStages.add(stage.id)
        _selectedP2.value = opp
        _selectedStage.value = stage
    }

    private fun assignArcadeMatchup(stageIdx: Int) {
        val (challenger, stage) = previewArcadeMatchup(_selectedP1.value, stageIdx)
        _selectedP2.value = challenger
        _selectedStage.value = stage
    }

    fun setP2Human(enabled: Boolean) {
        playUiClick()
        _isP2Human.value = enabled && _gameMode.value == GameMode.VERSUS
        if (_isP2Human.value) _isSpectatorMode.value = false
    }

    fun setSpectatorMode(enabled: Boolean) {
        playUiClick()
        _isSpectatorMode.value = enabled && _gameMode.value == GameMode.VERSUS
        if (_isSpectatorMode.value) _isP2Human.value = false
    }

    fun openChallengeTower() {
        playUiClick()
        _route.value = ScreenRoute.CHALLENGE_TOWER
    }

    fun openCareerHub() {
        playUiClick()
        refreshSavedReplays()
        _route.value = ScreenRoute.CAREER_HUB
    }

    fun startTowerFloor(floorSpec: com.example.model.TowerFloorSpec) {
        playUiClick()
        _gameMode.value = GameMode.CHALLENGE_TOWER
        _isP2Human.value = false
        _isSpectatorMode.value = false
        _activeTowerFloor.value = floorSpec
        _lastTowerStarsEarned.value = 0
        _selectedP2.value = FighterCatalog.byId(floorSpec.opponentId)
        _selectedStage.value = StageCatalog.byId(floorSpec.stageId)
        startMatch()
    }

    fun prepareFeaturedClash() {
        playUiClick()
        _gameMode.value = GameMode.VERSUS
        _isP2Human.value = false
        _isSpectatorMode.value = false
        _selectedP1.value = FighterCatalog.byId(BundledArtCatalog.FEATURED_P1_ID)
        _selectedP2.value = FighterCatalog.byId(BundledArtCatalog.FEATURED_P2_ID)
        _selectedStage.value = StageCatalog.byId(BundledArtCatalog.FEATURED_STAGE_ID)
        _arcadeStageIndex.value = 0
        _lastCompletedArcadeScore.value = 0
        _lastCompletedArcadeStreak.value = 0
        clearActiveArcadeLadder()
    }

    fun openMode(mode: GameMode) {
        playUiClick()
        _gameMode.value = mode
        _isP2Human.value = false
        _isSpectatorMode.value = false
        _arcadeStageIndex.value = 0
        _lastCompletedArcadeScore.value = 0
        _lastCompletedArcadeStreak.value = 0
        clearActiveArcadeLadder()
        if (mode == GameMode.SURVIVAL) {
            resetSurvivalRunState()
            _survivalLastClearedStreak.value = 0
        }
        _route.value = ScreenRoute.CHARACTER_SELECT
    }

    fun continueArcadeRun() {
        playUiClick()
        val cur = arcadeProgress.value
        val resumeIndex = cur.stageIndex.coerceIn(1, ARCADE_LADDER_SIZE - 1)
        if (cur.fighterId.isNotBlank()) {
            _selectedP1.value = FighterCatalog.byId(cur.fighterId)
        }
        val p1Id = _selectedP1.value.id
        if (isValidArcadeLadder(p1Id, cur.opponentIds, cur.stageIds)) {
            activeArcadeFighterId = p1Id
            activeArcadeOpponents = cur.opponentIds
            activeArcadeStages = cur.stageIds
        } else {
            clearActiveArcadeLadder()
        }
        _gameMode.value = GameMode.ARCADE
        _isP2Human.value = false
        _arcadeStageIndex.value = resumeIndex
        assignArcadeMatchup(resumeIndex)
        startMatch()
    }

    fun continueSurvivalRun() {
        val cur = survivalProgress.value
        if (!cur.hasActiveRun) return
        playUiClick()
        val p1 = FighterCatalog.byId(cur.activeFighterId)
        val preservedPending = survivalPendingMatchup?.takeIf {
            survivalPendingForP1Id == p1.id && !survivalPendingWasReset
        }
        resetSurvivalRunState()
        _selectedP1.value = p1
        _gameMode.value = GameMode.SURVIVAL
        _isP2Human.value = false
        val nextWave = cur.activeWave.coerceAtLeast(2)
        _survivalWave.value = nextWave
        _survivalLastClearedStreak.value = (nextWave - 1).coerceAtLeast(0)
        val validFighterIds = FighterCatalog.fighters.map { it.id }.filter { it != p1.id }
        val seenOpps = cur.seenOpponentIds.filter { it in validFighterIds }
        survivalSeenOpponents.addAll(seenOpps)
        val remainingOpps = validFighterIds
            .filter { it !in seenOpps && it != preservedPending?.first?.id }
            .shuffled()
        survivalOpponentBag.addAll(remainingOpps)
        survivalLastOpponentId = seenOpps.lastOrNull()

        val validStageIds = StageCatalog.stages.map { it.id }
        val seenStages = cur.seenStageIds.filter { it in validStageIds }
        survivalSeenStages.addAll(seenStages)
        val remainingStages = validStageIds
            .filter { it !in seenStages && it != preservedPending?.second?.id }
            .shuffled()
        survivalStageBag.addAll(remainingStages)
        survivalLastStageId = seenStages.lastOrNull()

        if (preservedPending != null) {
            survivalPendingMatchup = preservedPending
            survivalPendingForP1Id = p1.id
            survivalPendingWasReset = false
        }

        val hpFrac = cur.activeHealthFraction.coerceIn(0.05f, 1f)
        survivalPendingP1Health = (hpFrac * p1.maxHealth).coerceIn(1f, p1.maxHealth)
        survivalPendingP1Meter = cur.activeMeter.coerceIn(0f, 100f)
        _survivalCarryHealthFraction.value = hpFrac
        consumeSurvivalMatchup(p1, resetRun = false)
        startMatch()
    }

    fun openSettings() {
        playUiClick()
        _settingsReturnRoute.value = ScreenRoute.MAIN_MENU
        _route.value = ScreenRoute.SETTINGS
    }

    fun openSettingsFromPause() {
        playUiClick()
        _settingsReturnRoute.value = ScreenRoute.COMBAT
        _route.value = ScreenRoute.SETTINGS
    }

    fun closeSettings() {
        if (hasPendingSettingsSave) {
            persistSettings()
        }
        playUiClick()
        val target = _settingsReturnRoute.value
        _route.value = target
        if (target == ScreenRoute.COMBAT && simJob == null && _combatSnapshot.value != null) {
            startCombatLoop()
        }
    }

    fun openReplayTheater() {
        playUiClick()
        cancelTurntablePreview()
        stopCombatLoop()
        refreshSavedReplays()
        _route.value = ScreenRoute.REPLAY_THEATER
    }

    fun refreshSavedReplays() {
        viewModelScope.launch {
            val replays = replayRepo.listReplays()
            _savedReplays.value = replays
            val ghosts = replays.take(12).mapNotNull { meta ->
                replayRepo.loadReplay(meta.id)?.let { tape ->
                    ShadowGhostDna.fromReplay(tape, useP1 = true)
                }
            }
            val imported = importedGhostDna.value
            _ghostDnaList.value = (imported + ghosts).distinctBy { it.replayId }
        }
    }

    fun importGhostCode(rawCode: String): ShadowGhostDna? {
        val decoded = com.example.model.GhostDnaCodec.decode(rawCode) ?: return null
        playUiClick()
        viewModelScope.launch {
            prefsRepo.saveImportedGhostCode(decoded)
            val cur = _ghostDnaList.value.toMutableList()
            cur.removeAll { it.replayId == decoded.replayId }
            cur.add(0, decoded)
            _ghostDnaList.value = cur
        }
        return decoded
    }

    fun launchShadowGhostFromReplay(replayId: String, useP1: Boolean = true) {
        playUiClick()
        viewModelScope.launch {
            val tape = replayRepo.loadReplay(replayId) ?: return@launch
            val dna = ShadowGhostDna.fromReplay(tape, useP1 = useP1)
            launchShadowGhost(dna, stageId = tape.metadata.stageId)
        }
    }

    fun launchShadowGhost(dna: ShadowGhostDna, stageId: String? = null) {
        playUiClick()
        _activeShadowGhostDna.value = dna
        _gameMode.value = GameMode.VERSUS
        _isP2Human.value = false
        _isSpectatorMode.value = false
        _selectedP2.value = FighterCatalog.byId(dna.fighterId)
        if (stageId != null) {
            _selectedStage.value = StageCatalog.byId(stageId)
        }
        startMatch(keepActiveGhost = true)
    }

    fun launchLatestShadowGhost() {
        val latest = _ghostDnaList.value.firstOrNull()
        if (latest != null) {
            launchShadowGhost(latest)
            return
        }
        val firstReplay = _savedReplays.value.firstOrNull()
        if (firstReplay != null) {
            launchShadowGhostFromReplay(firstReplay.id, useP1 = true)
        }
    }

    fun launchTrainingWithPreset(preset: TrainingDummyPreset) {
        playUiClick()
        _trainingDummyPreset.value = preset
        _activeShadowGhostDna.value = null
        _gameMode.value = GameMode.TRAINING
        _isP2Human.value = false
        _isSpectatorMode.value = false
        startMatch()
    }

    fun openCloudHub() {
        playUiClick()
        cancelTurntablePreview()
        stopCombatLoop()
        _route.value = ScreenRoute.CLOUD_HUB
    }

    fun openCustomizeStudio() {
        playUiClick()
        cancelTurntablePreview()
        stopCombatLoop()
        _route.value = ScreenRoute.CUSTOMIZE_STUDIO
    }

    fun updateCustomization(transform: (PlayerCustomization) -> PlayerCustomization) {
        val updated = transform(_customization.value).copy(
            updatedAtMillis = System.currentTimeMillis()
        ).sanitized()
        _customization.value = updated
        audioEngine.updateAudioCustomization(
            mood = updated.musicMood,
            pack = updated.sfxPack,
            pitch = updated.announcerPitch,
            speed = updated.announcerSpeed
        )
        viewModelScope.launch {
            prefsRepo.saveCustomization(updated)
        }
    }

    fun updateUiConfig(transform: (com.example.model.UiCustomizationConfig) -> com.example.model.UiCustomizationConfig) {
        val updated = transform(_uiConfig.value).sanitized()
        _uiConfig.value = updated
        viewModelScope.launch {
            prefsRepo.saveUiConfig(updated)
        }
    }

    fun applyUiPresetPack(pack: com.example.model.UiPresetPack) {
        playUiClick()
        updateCustomization { cur ->
            cur.copy(uiAccentTheme = pack.accentTheme, colorblindPalette = pack.colorblindPalette)
        }
        updateUiConfig { pack.config }
    }

    fun saveNamedUiProfile(rawName: String): Boolean {
        val cleanName = rawName.trim().take(28)
        if (cleanName.isEmpty()) return false
        playUiClick()
        val now = System.currentTimeMillis()
        val profile = com.example.model.SavedUiProfile(
            id = "prof_$now",
            name = cleanName,
            updatedAtMillis = now,
            accentTheme = _customization.value.uiAccentTheme,
            colorblindPalette = _customization.value.colorblindPalette,
            config = _uiConfig.value.sanitized()
        )
        val updated = (listOf(profile) + _savedUiProfiles.value.filterNot {
            it.name.equals(cleanName, ignoreCase = true)
        }).take(12)
        _savedUiProfiles.value = updated
        viewModelScope.launch {
            prefsRepo.saveUiProfiles(updated)
        }
        return true
    }

    fun applyNamedUiProfile(profile: com.example.model.SavedUiProfile) {
        playUiClick()
        updateCustomization { cur ->
            cur.copy(
                uiAccentTheme = profile.accentTheme,
                colorblindPalette = profile.colorblindPalette
            )
        }
        updateUiConfig { profile.config }
    }

    fun deleteNamedUiProfile(profileId: String) {
        playUiClick()
        val updated = _savedUiProfiles.value.filterNot { it.id == profileId }
        _savedUiProfiles.value = updated
        viewModelScope.launch {
            prefsRepo.saveUiProfiles(updated)
        }
    }

    fun exportUiBackupJson(): String = com.example.model.SavedUiProfilesCodec.exportBackupJson(
        accentTheme = _customization.value.uiAccentTheme,
        colorblindPalette = _customization.value.colorblindPalette,
        config = _uiConfig.value
    )

    fun importUiBackupJson(raw: String): Boolean {
        val parsed = com.example.model.SavedUiProfilesCodec.importBackupJson(raw) ?: return false
        playUiClick()
        updateCustomization { cur ->
            cur.copy(uiAccentTheme = parsed.first, colorblindPalette = parsed.second)
        }
        updateUiConfig { parsed.third }
        return true
    }

    fun resetUiConfigDefaults() {
        playUiClick()
        updateCustomization { cur ->
            cur.copy(
                uiAccentTheme = com.example.model.UiAccentThemeId.AETHER_CYAN,
                colorblindPalette = com.example.model.ColorblindPaletteId.STANDARD
            )
        }
        updateUiConfig { com.example.model.UiCustomizationConfig() }
    }

    fun previewAnnouncerVoice() {
        val c = _customization.value
        audioEngine.updateAudioCustomization(c.musicMood, c.sfxPack, c.announcerPitch, c.announcerSpeed)
        audioEngine.previewAnnouncerVoice()
    }

    fun playCustomizationSampleSfx() {
        audioEngine.playSfx(SfxType.HIT_HEAVY)
    }

    fun openTouchEditor() {
        playUiClick()
        _showTouchEditor.value = true
    }

    fun closeTouchEditor() {
        _showTouchEditor.value = false
    }

    fun saveCustomTouchLayout(layout: CustomTouchLayout) {
        playUiClick()
        updateAndSaveSettings { it.copy(customTouchLayout = layout) }
        _showTouchEditor.value = false
    }

    fun buildLocalCloudSnapshot(): CloudProfileSnapshot {
        val daily = dailyProgress.value
        val survival = survivalProgress.value
        val cust = _customization.value.sanitized()
        return CloudProfileSnapshot(
            displayName = cust.playerCallsign,
            arcadeBestScore = arcadeProgress.value.bestScore,
            survivalBestStreak = survival.bestStreak,
            survivalBestFighterId = survival.bestFighterId,
            survivalPerFighterBest = survival.perFighterBest,
            clearedComboTrials = clearedComboTrials.value,
            fighterRecords = fighterRecords.value,
            dailyCurrentStreak = daily.currentStreak,
            dailyBestStreak = daily.bestStreak,
            dailyLastCompletedDateKey = daily.lastCompletedDateKey,
            tournamentCrowns = tournamentCrowns.value,
            unlockedMilestones = unlockedMilestones.value + MilestoneCatalog.unlockedIds(
                tournamentCrowns = tournamentCrowns.value,
                clearedTrialsCount = clearedComboTrials.value.size,
                survivalBestStreak = survival.bestStreak,
                fighterRecords = fighterRecords.value,
                headToHead = headToHeadRecords.value
            ),
            fighterMasteryXp = fighterMasteryXp.value,
            unlockedCodexEndings = unlockedCodexEndings.value,
            towerStars = towerStars.value,
            customization = cust,
            towerBestTimes = towerBestTimes.value,
            drillBestStreaks = drillBestStreaks.value,
            favoriteStageIds = favoriteStageIds.value,
            weeklyQuestStateRaw = weeklyQuestRaw.value,
            tournamentChampionStreak = tournamentChampionStreak.value,
            tournamentBestChampionStreak = tournamentBestChampionStreak.value
        )
    }

    suspend fun applyMergedCloudSnapshot(merged: CloudProfileSnapshot) {
        prefsRepo.applyMergedCloudSnapshot(merged)
    }

    fun startDailyComboTrial() {
        val spec = DailyChallengeCatalog.specForEpochMillis(System.currentTimeMillis())
        _dailyChallenge.value = spec
        activeDailyModifier = null
        isDailySurvivalRun = false
        _gameMode.value = GameMode.TRAINING
        _selectedP1.value = FighterCatalog.byId(spec.fighterId)
        _selectedP2.value = FighterCatalog.fighters.first { it.id != spec.fighterId }
        _selectedStage.value = StageCatalog.byId(spec.stageId)
        _isP2Human.value = false
        startMatch()
    }

    fun startDailySurvivalWave() {
        val spec = DailyChallengeCatalog.specForEpochMillis(System.currentTimeMillis())
        _dailyChallenge.value = spec
        activeDailyModifier = spec.modifier
        isDailySurvivalRun = true
        _gameMode.value = GameMode.SURVIVAL
        val fighter = FighterCatalog.byId(spec.fighterId)
        _selectedP1.value = fighter
        _selectedStage.value = StageCatalog.byId(spec.stageId)
        _isP2Human.value = false
        consumeSurvivalMatchup(fighter, resetRun = true)
        startMatch()
    }

    fun saveLastMatchReplay(grade: String) {
        val tape = lastFinishedReplayTape ?: return
        if (_lastMatchReplaySaved.value) return
        val tagged = tape.copy(metadata = tape.metadata.copy(grade = grade))
        viewModelScope.launch {
            replayRepo.saveReplay(tagged).onSuccess {
                _lastMatchReplaySaved.value = true
                refreshSavedReplays()
            }
        }
    }

    fun deleteReplay(replayId: String) {
        playUiClick()
        viewModelScope.launch {
            replayRepo.deleteReplay(replayId)
            refreshSavedReplays()
        }
    }

    fun startReplayPlayback(replayId: String) {
        playUiClick()
        viewModelScope.launch {
            val tape = replayRepo.loadReplay(replayId) ?: return@launch
            activeReplayTape = tape
            replayCursorFrame = 0
            _replayPaused.value = false
            _replaySpeed.value = 1f
            _replayFrameIndex.value = 0
            _replayTotalFrames.value = tape.metadata.totalFrames
            _replayRoundCount.value = tape.metadata.roundStartFrames.size.coerceAtLeast(1)

            val p1 = FighterCatalog.byId(tape.metadata.p1FighterId)
            val p2 = FighterCatalog.byId(tape.metadata.p2FighterId)
            val st = StageCatalog.byId(tape.metadata.stageId)
            _selectedP1.value = p1
            _selectedP2.value = p2
            _selectedStage.value = st
            _gameMode.value = tape.metadata.mode
            val startHp = if (tape.metadata.mode == GameMode.SURVIVAL) {
                (tape.metadata.p1StartHealthFraction * p1.maxHealth).coerceIn(1f, p1.maxHealth)
            } else {
                null
            }
            val replayRules = CustomMatchRuleset.decodeCompact(tape.metadata.customRulesetCompact)
            _combatSnapshot.value = engine.startMatch(
                p1Fighter = p1,
                p2Fighter = p2,
                stageSpec = st,
                gameMode = tape.metadata.mode,
                aiDifficulty = tape.metadata.difficulty,
                hazardsEnabled = tape.metadata.stageHazardsEnabled,
                dummyPreset = TrainingDummyPreset.STAND,
                showHitboxes = _settings.value.trainingShowHitboxes,
                isP2Human = true,
                roundsToWin = if (tape.metadata.mode == GameMode.SURVIVAL) 1 else replayRules.roundsToWin,
                p1StartingHealth = startHp,
                p1StartingMeter = tape.metadata.p1StartMeter,
                isReplayMode = true,
                customRuleset = replayRules
            )
            _route.value = ScreenRoute.COMBAT
            startReplayLoop()
        }
    }

    fun toggleReplayPause() {
        _replayPaused.value = !_replayPaused.value
    }

    fun setReplaySpeed(speed: Float) {
        _replaySpeed.value = speed.coerceIn(0.5f, 2f)
    }

    fun stepReplayFrame() {
        if (!_replayPaused.value || activeReplayTape == null) return
        advanceReplayOneFrame()
    }

    fun jumpReplayRound(roundIdx: Int) {
        val tape = activeReplayTape ?: return
        val targetFrame = tape.metadata.roundStartFrames.getOrElse(roundIdx) { 0 }.coerceAtLeast(0)
        val p1 = FighterCatalog.byId(tape.metadata.p1FighterId)
        val p2 = FighterCatalog.byId(tape.metadata.p2FighterId)
        val st = StageCatalog.byId(tape.metadata.stageId)
        val startHp = if (tape.metadata.mode == GameMode.SURVIVAL) {
            (tape.metadata.p1StartHealthFraction * p1.maxHealth).coerceIn(1f, p1.maxHealth)
        } else {
            null
        }
        val replayRules = CustomMatchRuleset.decodeCompact(tape.metadata.customRulesetCompact)
        engine.startMatch(
            p1Fighter = p1,
            p2Fighter = p2,
            stageSpec = st,
            gameMode = tape.metadata.mode,
            aiDifficulty = tape.metadata.difficulty,
            hazardsEnabled = tape.metadata.stageHazardsEnabled,
            dummyPreset = TrainingDummyPreset.STAND,
            showHitboxes = _settings.value.trainingShowHitboxes,
            isP2Human = true,
            roundsToWin = if (tape.metadata.mode == GameMode.SURVIVAL) 1 else replayRules.roundsToWin,
            p1StartingHealth = startHp,
            p1StartingMeter = tape.metadata.p1StartMeter,
            isReplayMode = true,
            customRuleset = replayRules
        )
        replayCursorFrame = 0
        for (i in 0 until targetFrame.coerceAtMost(tape.metadata.totalFrames)) {
            val rf = tape.frameAt(i)
            engine.step(rf.toP1Input(), rf.toP2Input())
            replayCursorFrame++
        }
        _replayFrameIndex.value = replayCursorFrame
        _combatSnapshot.value = engine.step(MatchReplayTape.EMPTY_FRAME.toP1Input(), MatchReplayTape.EMPTY_FRAME.toP2Input())
    }

    fun exitReplayPlayback() {
        stopCombatLoop()
        activeReplayTape = null
        _replayPaused.value = false
        _route.value = ScreenRoute.REPLAY_THEATER
        refreshSavedReplays()
    }

    fun toggleReplayFavorite(replayId: String) {
        viewModelScope.launch {
            replayRepo.toggleFavorite(replayId)
            refreshSavedReplays()
        }
    }

    fun markTutorialCompleted() {
        viewModelScope.launch {
            prefsRepo.setTutorialCompleted(true)
        }
    }

    private fun advanceReplayOneFrame(): Boolean {
        val tape = activeReplayTape ?: return false
        if (replayCursorFrame >= tape.metadata.totalFrames) {
            _replayPaused.value = true
            return false
        }
        val rf = tape.frameAt(replayCursorFrame)
        val snap = engine.step(rf.toP1Input(), rf.toP2Input())
        replayCursorFrame++
        _replayFrameIndex.value = replayCursorFrame
        _combatSnapshot.value = snap
        if (_replayHighlightReel.value) {
            val marks = replayBookmarks.value[tape.metadata.id].orEmpty().sorted()
            if (marks.isNotEmpty()) {
                val activeMark = marks.lastOrNull { replayCursorFrame >= (it - 45).coerceAtLeast(0) }
                if (activeMark != null && replayCursorFrame >= activeMark + 120) {
                    val nextMark = marks.firstOrNull { it > activeMark } ?: marks.first()
                    seekReplayToFrame((nextMark - 45).coerceAtLeast(0))
                }
            }
        }
        return snap.phase != MatchPhase.MATCH_OVER
    }

    private fun startReplayLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch(Dispatchers.Default) {
            var accum = 0f
            while (isActive && activeReplayTape != null) {
                if (!_replayPaused.value) {
                    accum += _replaySpeed.value
                    while (accum >= 1f && !_replayPaused.value) {
                        val running = advanceReplayOneFrame()
                        accum -= 1f
                        if (!running) break
                    }
                }
                delay(16L)
            }
        }
    }

    fun navigateTo(dest: ScreenRoute) {
        playUiClick()
        cancelTurntablePreview()
        if (dest != ScreenRoute.COMBAT) {
            stopCombatLoop()
        }
        _route.value = dest
    }

    fun selectP1Fighter(fighter: FighterSpec) {
        playUiClick()
        cancelTurntablePreview()
        _selectedP1.value = fighter
        if (activeArcadeFighterId != fighter.id) {
            clearActiveArcadeLadder()
        }
        if (survivalPendingForP1Id != fighter.id) {
            survivalPendingMatchup = null
            survivalPendingForP1Id = ""
        }
        val isSingleFighter = _gameMode.value == GameMode.ARCADE ||
            _gameMode.value == GameMode.SURVIVAL ||
            _gameMode.value == GameMode.TOURNAMENT ||
            _gameMode.value == GameMode.CHALLENGE_TOWER
        if (_selectedP2.value.id == fighter.id && isSingleFighter) {
            _selectedP2.value = FighterCatalog.fighters.first { it.id != fighter.id }
        }
    }

    fun selectP2Fighter(fighter: FighterSpec) {
        playUiClick()
        cancelTurntablePreview()
        _selectedP2.value = fighter
    }

    fun cycleMenuShowcase() {
        playUiClick()
        val fIdx = FighterCatalog.fighters.indexOfFirst { it.id == _selectedP1.value.id }.coerceAtLeast(0)
        val nextFighter = FighterCatalog.fighters[(fIdx + 1) % FighterCatalog.fighters.size]
        val sIdx = StageCatalog.stages.indexOfFirst { it.id == _selectedStage.value.id }.coerceAtLeast(0)
        val nextStage = StageCatalog.stages[(sIdx + 1) % StageCatalog.stages.size]
        _selectedP1.value = nextFighter
        _selectedStage.value = nextStage
        if (_selectedP2.value.id == nextFighter.id) {
            _selectedP2.value = FighterCatalog.fighters[(fIdx + 2) % FighterCatalog.fighters.size]
        }
    }

    fun swapFighters() {
        if (_gameMode.value == GameMode.ARCADE || _gameMode.value == GameMode.SURVIVAL || _gameMode.value == GameMode.TOURNAMENT || _gameMode.value == GameMode.CHALLENGE_TOWER) return
        playUiClick()
        cancelTurntablePreview()
        val prevP1 = _selectedP1.value
        _selectedP1.value = _selectedP2.value
        _selectedP2.value = prevP1
    }

    fun triggerTurntablePreview() {
        playUiClick()
        previewJob?.cancel()
        val previewMoves = listOf(ActionType.SPECIAL, ActionType.HEAVY, ActionType.ULTIMATE)
        val action = previewMoves[previewCycleIdx % previewMoves.size]
        previewCycleIdx = (previewCycleIdx + 1) % previewMoves.size
        previewJob = viewModelScope.launch {
            _turntablePreviewAction.value = action
            for (f in 0..action.totalFrames) {
                _turntablePreviewFrame.value = f
                delay(16L)
            }
            _turntablePreviewAction.value = ActionType.IDLE
            _turntablePreviewFrame.value = 0
        }
    }

    private fun cancelTurntablePreview() {
        previewJob?.cancel()
        previewJob = null
        _turntablePreviewAction.value = ActionType.IDLE
        _turntablePreviewFrame.value = 0
    }

    fun selectStage(stage: StageSpec) {
        playUiClick()
        _selectedStage.value = stage
    }

    fun updateDifficulty(diff: Difficulty) {
        playUiClick()
        engine.setDifficulty(diff)
        updateAndSaveSettings { it.copy(difficulty = diff) }
    }

    fun resetSettingsToDefaults() {
        playUiClick()
        val defaults = GameSettings()
        _settings.value = defaults
        audioEngine.sfxVolume = defaults.sfxVolume
        audioEngine.musicVolume = defaults.musicVolume
        audioEngine.announcerEnabled = defaults.announcerEnabled
        engine.setDifficulty(defaults.difficulty)
        engine.setStageHazardsEnabled(defaults.stageHazardsEnabled)
        engine.setTrainingShowHitboxes(defaults.trainingShowHitboxes)
        writeSettingsAsync(defaults)
    }

    fun resetSavedProgress(
        clearRecords: Boolean,
        clearArcadeAndSurvival: Boolean,
        clearTrials: Boolean
    ) {
        if (!clearRecords && !clearArcadeAndSurvival && !clearTrials) return
        playUiClick()
        if (clearRecords) {
            _lastMatchH2HDelta.value = null
            _lastMatchPersonalBests.value = com.example.model.PersonalBestFlags()
        }
        if (clearTrials) {
            pendingClearedTrials.clear()
        }
        if (clearArcadeAndSurvival) {
            _arcadeStageIndex.value = 0
            _lastCompletedArcadeScore.value = 0
            _lastCompletedArcadeStreak.value = 0
            clearActiveArcadeLadder()
            resetSurvivalRunState()
            _survivalLastClearedStreak.value = 0
        }
        viewModelScope.launch {
            prefsRepo.clearProgress(
                clearRecords = clearRecords,
                clearArcadeAndSurvival = clearArcadeAndSurvival,
                clearTrials = clearTrials
            )
        }
    }

    fun updateGraphicsQuality(quality: GraphicsQuality) {
        playUiClick()
        updateAndSaveSettings { it.copy(graphicsQuality = quality) }
    }

    fun updateVisualStyle(style: VisualStyle) {
        playUiClick()
        updateAndSaveSettings { it.copy(visualStyle = style) }
    }

    fun toggleMenuCinematicBackdrop(enabled: Boolean) {
        playUiClick()
        updateAndSaveSettings { it.copy(menuCinematicBackdrop = enabled) }
    }

    fun updateSfxVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        audioEngine.sfxVolume = clamped
        val current = _settings.value
        if (current.sfxVolume != clamped) {
            hasPendingSettingsSave = true
            _settings.value = current.copy(sfxVolume = clamped)
        }
    }

    fun updateMusicVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        audioEngine.musicVolume = clamped
        val current = _settings.value
        if (current.musicVolume != clamped) {
            hasPendingSettingsSave = true
            _settings.value = current.copy(musicVolume = clamped)
        }
    }

    fun toggleAnnouncer(enabled: Boolean) {
        playUiClick()
        audioEngine.announcerEnabled = enabled
        updateAndSaveSettings { it.copy(announcerEnabled = enabled) }
    }

    fun toggleHaptics(enabled: Boolean) {
        playUiClick()
        updateAndSaveSettings { it.copy(hapticsEnabled = enabled) }
    }

    fun toggleDedicatedDodge(enabled: Boolean) {
        playUiClick()
        updateAndSaveSettings { it.copy(dedicatedDodgeButton = enabled) }
    }

    fun toggleAutoCombo(enabled: Boolean) {
        playUiClick()
        autoComboStep = 0
        updateAndSaveSettings { it.copy(autoComboEnabled = enabled) }
    }

    fun setPreferredStriker(fighterId: String) {
        playUiClick()
        updateAndSaveSettings { it.copy(preferredStrikerId = fighterId) }
    }

    fun cyclePreferredStriker() {
        val p1Id = _selectedP1.value.id
        val candidates = FighterCatalog.fighters.filter { it.id != p1Id }
        val currentIdx = candidates.indexOfFirst { it.id == _settings.value.preferredStrikerId }
        val next = candidates[(currentIdx + 1) % candidates.size]
        setPreferredStriker(next.id)
    }

    fun updateHudScale(scale: Float) {
        val clamped = scale.coerceIn(0.8f, 1.2f)
        val current = _settings.value
        if (current.hudScale != clamped) {
            hasPendingSettingsSave = true
            _settings.value = current.copy(hudScale = clamped)
        }
    }

    fun updateHudOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.5f, 1.0f)
        val current = _settings.value
        if (current.hudOpacity != clamped) {
            hasPendingSettingsSave = true
            _settings.value = current.copy(hudOpacity = clamped)
        }
    }

    fun toggleStageHazards(enabled: Boolean) {
        playUiClick()
        engine.setStageHazardsEnabled(enabled)
        updateAndSaveSettings { it.copy(stageHazardsEnabled = enabled) }
    }

    fun toggleTrainingHitboxes(enabled: Boolean) {
        playUiClick()
        engine.setTrainingShowHitboxes(enabled)
        updateAndSaveSettings { it.copy(trainingShowHitboxes = enabled) }
    }

    fun toggleSurvivalDifficultyRamp(enabled: Boolean) {
        playUiClick()
        updateAndSaveSettings { it.copy(survivalDifficultyRamp = enabled) }
    }

    fun updateTouchLayoutPreset(preset: TouchLayoutPreset) {
        playUiClick()
        updateAndSaveSettings { it.copy(touchLayoutPreset = preset) }
    }

    fun updateTouchEdgeInset(dp: Float) {
        val clamped = dp.coerceIn(0f, 56f)
        val current = _settings.value
        if (current.touchEdgeInsetDp != clamped) {
            hasPendingSettingsSave = true
            _settings.value = current.copy(touchEdgeInsetDp = clamped)
        }
    }

    fun updateControlBinding(
        profile: BindingProfile,
        action: BindableAction,
        newCode: Int
    ): BindableAction? {
        playUiClick()
        val (updated, swapped) = _settings.value.controlBindings.rebindWithSwap(profile, action, newCode)
        updateAndSaveSettings { it.copy(controlBindings = updated) }
        return swapped
    }

    fun resetControlBindings(profile: BindingProfile) {
        playUiClick()
        updateAndSaveSettings { it.copy(controlBindings = it.controlBindings.resetProfile(profile)) }
    }

    fun setTrainingDummyPreset(preset: TrainingDummyPreset) {
        playUiClick()
        _trainingDummyPreset.value = preset
        engine.setTrainingDummyPreset(preset)
        _combatSnapshot.value = _combatSnapshot.value?.copy(
            trainingDummyPreset = preset,
            trainingRecorderMode = TrainingRecorderMode.IDLE
        )
    }

    fun toggleTrainingRecord() {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        resetLiveInputs()
        _combatSnapshot.value = engine.toggleTrainingRecord()
    }

    fun toggleTrainingPlayback() {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        p2Latch.reset()
        _combatSnapshot.value = engine.toggleTrainingPlayback()
    }

    fun selectTrainingSlot(slot: Int) {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        resetLiveInputs()
        _combatSnapshot.value = engine.selectTrainingSlot(slot)
    }

    fun toggleTrainingRandomPlayback() {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        p2Latch.reset()
        _combatSnapshot.value = engine.toggleTrainingRandomPlayback()
    }

    fun clearTrainingSlot() {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        p2Latch.reset()
        _combatSnapshot.value = engine.clearTrainingSlot()
    }

    fun toggleTrainingDummyRegen(enabled: Boolean) {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        _combatSnapshot.value = engine.setTrainingDummyRegen(enabled)
    }

    fun refillTrainingMeters() {
        if (_gameMode.value != GameMode.TRAINING) return
        playUiClick()
        _combatSnapshot.value = engine.refillTrainingMeters()
    }

    fun startTournament(playerFighterId: String = _selectedP1.value.id) {
        playUiClick()
        _gameMode.value = GameMode.TOURNAMENT
        _isP2Human.value = false
        val p1 = FighterCatalog.byId(playerFighterId)
        _selectedP1.value = p1
        val bracket = TournamentBracketState.create(
            playerFighterId = p1.id,
            allFighterIds = FighterCatalog.fighters.map { it.id },
            allStageIds = StageCatalog.stages.map { it.id },
            bestOfFinal = tournamentBestOfFinal.value
        )
        _tournamentBracket.value = bracket
        viewModelScope.launch {
            prefsRepo.saveActiveTournamentBracket(bracket.serialize())
        }
        bracket.currentPlayerMatch()?.let { m ->
            _selectedP2.value = FighterCatalog.byId(m.opponentOf(p1.id))
            _selectedStage.value = StageCatalog.byId(m.stageId)
        }
        _route.value = ScreenRoute.TOURNAMENT_BRACKET
    }

    fun setTournamentBestOfFinal(enabled: Boolean) {
        playUiClick()
        val updated = _tournamentBracket.value.copy(bestOfFinal = enabled)
        _tournamentBracket.value = updated
        viewModelScope.launch {
            prefsRepo.setTournamentBestOfFinal(enabled)
            if (updated.isActive) {
                prefsRepo.saveActiveTournamentBracket(updated.serialize())
            }
        }
    }

    fun openTournamentBracket() {
        playUiClick()
        cancelTurntablePreview()
        stopCombatLoop()
        if (_tournamentBracket.value.playerFighterId.isBlank()) {
            startTournament(_selectedP1.value.id)
        } else {
            _gameMode.value = GameMode.TOURNAMENT
            _route.value = ScreenRoute.TOURNAMENT_BRACKET
        }
    }

    fun prepareCurrentTournamentMatch(): Triple<FighterSpec, FighterSpec, StageSpec>? {
        val bracket = _tournamentBracket.value
        val active = bracket.currentPlayerMatch() ?: return null
        val p1 = FighterCatalog.byId(bracket.playerFighterId)
        val p2 = FighterCatalog.byId(active.opponentOf(p1.id))
        val stage = StageCatalog.byId(active.stageId)
        _gameMode.value = GameMode.TOURNAMENT
        _isP2Human.value = false
        _selectedP1.value = p1
        _selectedP2.value = p2
        _selectedStage.value = stage
        return Triple(p1, p2, stage)
    }

    fun cycleComboTrial() {
        playUiClick()
        _combatSnapshot.value = engine.cycleComboTrial()
    }

    fun selectComboTrial(index: Int) {
        playUiClick()
        _combatSnapshot.value = engine.selectComboTrial(index)
    }

    fun resetTrainingLab() {
        playUiClick()
        resetLiveInputs()
        _combatSnapshot.value = engine.resetTrainingPositions()
    }

    fun proceedFromCharacterSelect() {
        playUiClick()
        when (_gameMode.value) {
            GameMode.ARCADE -> {
                _isP2Human.value = false
                _arcadeStageIndex.value = 0
                val p1 = _selectedP1.value
                if (activeArcadeFighterId != p1.id || !isValidArcadeLadder(p1.id, activeArcadeOpponents, activeArcadeStages)) {
                    prepareNewArcadeRun(p1)
                }
                val opponents = activeArcadeOpponents
                val stages = activeArcadeStages
                viewModelScope.launch {
                    val cur = prefsRepo.arcadeProgressFlow.first()
                    prefsRepo.saveArcadeProgress(
                        cur.copy(
                            stageIndex = 0,
                            winStreak = 0,
                            score = 0,
                            fighterId = "",
                            opponentIds = opponents,
                            stageIds = stages
                        )
                    )
                }
                assignArcadeMatchup(0)
                startMatch()
            }
            GameMode.SURVIVAL -> {
                _isP2Human.value = false
                _survivalLastClearedStreak.value = 0
                viewModelScope.launch { prefsRepo.clearSurvivalActiveRun() }
                consumeSurvivalMatchup(_selectedP1.value, resetRun = true)
                startMatch()
            }
            GameMode.TOURNAMENT -> {
                startTournament(_selectedP1.value.id)
            }
            GameMode.CHALLENGE_TOWER -> {
                _route.value = ScreenRoute.CHALLENGE_TOWER
            }
            GameMode.VERSUS, GameMode.TRAINING -> {
                _route.value = ScreenRoute.STAGE_SELECT
            }
        }
    }

    fun practiceMatchup() {
        _gameMode.value = GameMode.TRAINING
        _isP2Human.value = false
        startMatch()
    }

    fun startMatch(
        keepActiveGhost: Boolean = false,
        overrideActivePerkIds: List<String>? = null
    ) {
        playUiClick()
        resetLiveInputs()
        _lastTelemetry.value?.let { prev ->
            if (!prev.isSpectatorMode) {
                _previousMatchTelemetry.value = prev
            }
        }
        if (!keepActiveGhost) {
            _activeShadowGhostDna.value = null
        }
        lastRecordedTelemetry = null
        _lastCompletedArcadeScore.value = 0
        _lastCompletedArcadeStreak.value = 0
        val mode = _gameMode.value
        val isSurvival = mode == GameMode.SURVIVAL
        val isTower = mode == GameMode.CHALLENGE_TOWER
        val towerFloor = _activeTowerFloor.value
        val spectator = _isSpectatorMode.value && mode == GameMode.VERSUS
        val p2Human = _isP2Human.value && mode == GameMode.VERSUS && !spectator
        if (!p2Human && _isP2Human.value) {
            _isP2Human.value = false
        }
        val effectiveDifficulty = when {
            isTower -> towerFloor.difficulty
            isSurvival -> {
                val prevDiff = if (_survivalWave.value > 1) {
                    SurvivalDifficultyScaler.resolve(
                        _settings.value.difficulty,
                        _survivalWave.value - 1,
                        _settings.value.survivalDifficultyRamp
                    )
                } else {
                    _settings.value.difficulty
                }
                val currDiff = SurvivalDifficultyScaler.resolve(
                    _settings.value.difficulty,
                    _survivalWave.value,
                    _settings.value.survivalDifficultyRamp
                )
                _survivalTierEscalated.value = _survivalWave.value > 1 && currDiff != prevDiff
                currDiff
            }
            else -> {
                _survivalTierEscalated.value = false
                _settings.value.difficulty
            }
        }
        if (!isSurvival) _survivalTierEscalated.value = false
        _activeSurvivalDifficulty.value = effectiveDifficulty
        activeReplayTape = null
        _lastMatchReplaySaved.value = false
        lastFinishedReplayTape = null
        replayRecorder.reset()
        matchStartHpFraction = if (isSurvival && survivalPendingP1Health != null) {
            (survivalPendingP1Health!! / _selectedP1.value.maxHealth).coerceIn(0.05f, 1f)
        } else {
            1f
        }
        matchStartMeter = if (isSurvival) survivalPendingP1Meter else 0f
        if (!isSurvival) {
            activeDailyModifier = null
            isDailySurvivalRun = false
        }
        val activeRuleset = when {
            isTower -> towerFloor.toRuleset()
            mode == GameMode.VERSUS || mode == GameMode.TRAINING -> _customization.value.matchRuleset
            else -> CustomMatchRuleset.STANDARD
        }
        val gearMod = com.example.model.FighterGearCatalog.byId(_selectedGearModId.value)
        val tunedP1 = if (!spectator && mode != GameMode.CHALLENGE_TOWER) {
            val baseP1 = _selectedP1.value
            baseP1.copy(
                maxHealth = (baseP1.maxHealth * gearMod.defenseMult).coerceIn(80f, 180f),
                moveSpeed = (baseP1.moveSpeed * gearMod.speedMult).coerceIn(2.5f, 8.5f),
                lightDamage = baseP1.lightDamage * gearMod.damageMult,
                heavyDamage = baseP1.heavyDamage * gearMod.damageMult,
                specialDamage = baseP1.specialDamage * gearMod.damageMult,
                ultimateDamage = baseP1.ultimateDamage * gearMod.damageMult
            )
        } else {
            _selectedP1.value
        }
        val initialSnap = engine.startMatch(
            p1Fighter = tunedP1,
            p2Fighter = _selectedP2.value,
            stageSpec = _selectedStage.value,
            gameMode = mode,
            aiDifficulty = effectiveDifficulty,
            hazardsEnabled = _settings.value.stageHazardsEnabled,
            dummyPreset = _trainingDummyPreset.value,
            showHitboxes = _settings.value.trainingShowHitboxes,
            isP2Human = p2Human,
            roundsToWin = when {
                isSurvival -> 1
                isTower -> towerFloor.roundsToWin
                mode == GameMode.TOURNAMENT -> _tournamentBracket.value.roundsToWinForCurrentRound(activeRuleset.roundsToWin)
                else -> activeRuleset.roundsToWin
            },
            p1StartingHealth = if (isSurvival) survivalPendingP1Health else null,
            p1StartingMeter = if (isSurvival) survivalPendingP1Meter else 0f,
            dailyModifier = activeDailyModifier,
            customRuleset = activeRuleset,
            isSpectatorMode = spectator,
            p2RivalStyle = if (mode == GameMode.VERSUS && !p2Human) _aiRivalStyle.value else com.example.model.AiRivalStyle.BALANCED,
            p1RivalStyle = if (spectator) _p1AiRivalStyle.value else com.example.model.AiRivalStyle.BALANCED,
            towerFloorNumber = if (isTower) towerFloor.floor else 0,
            shadowGhostDna = if (mode == GameMode.VERSUS && !p2Human && !spectator) _activeShadowGhostDna.value else null,
            shadowGhostTier = _activeShadowGhostDna.value?.let { ghostRivalRecords.value[it.replayId]?.tier } ?: com.example.model.GhostRivalTier.ECHO,
            p1StrikerId = _settings.value.preferredStrikerId,
            p1ActivePerkIds = if (mode == GameMode.SURVIVAL || mode == GameMode.CHALLENGE_TOWER) {
                overrideActivePerkIds ?: activeRunPerks.value
            } else {
                emptyList()
            }
        )
        _combatSnapshot.value = initialSnap
        _lastTelemetry.value = null
        _route.value = ScreenRoute.COMBAT
        audioEngine.musicIntensity = if (mode == GameMode.TRAINING) 0.28f else 0.38f
        audioEngine.startCombatMusic()
        startCombatLoop()
    }

    fun advanceArcadeOrRematch() {
        playUiClick()
        val tel = _lastTelemetry.value
        when (_gameMode.value) {
            GameMode.ARCADE -> {
                if (tel?.p1Won == true) {
                    if (_arcadeStageIndex.value < ARCADE_LADDER_SIZE - 1) {
                        _arcadeStageIndex.value += 1
                    } else {
                        _arcadeStageIndex.value = 0
                        val p1 = _selectedP1.value
                        if (activeArcadeFighterId != p1.id || !isValidArcadeLadder(p1.id, activeArcadeOpponents, activeArcadeStages)) {
                            prepareNewArcadeRun(p1)
                        }
                        val opponents = activeArcadeOpponents
                        val stages = activeArcadeStages
                        viewModelScope.launch {
                            val cur = prefsRepo.arcadeProgressFlow.first()
                            prefsRepo.saveArcadeProgress(
                                cur.copy(
                                    stageIndex = 0,
                                    winStreak = 0,
                                    score = 0,
                                    fighterId = "",
                                    opponentIds = opponents,
                                    stageIds = stages
                                )
                            )
                        }
                    }
                } else {
                    _arcadeStageIndex.value = 0
                    val p1 = _selectedP1.value
                    if (activeArcadeFighterId != p1.id || !isValidArcadeLadder(p1.id, activeArcadeOpponents, activeArcadeStages)) {
                        prepareNewArcadeRun(p1)
                    }
                }
                assignArcadeMatchup(_arcadeStageIndex.value)
            }
            GameMode.SURVIVAL -> {
                val won = tel?.p1Won == true
                if (won) {
                    _survivalWave.value += 1
                    consumeSurvivalMatchup(_selectedP1.value, resetRun = false)
                    _pendingPerkDraft.value = com.example.model.RunPerkCatalog.draftChoices(
                        ownedIds = activeRunPerks.value,
                        seed = _survivalWave.value * 7 + (tel.p1MaxCombo)
                    )
                    return
                } else {
                    _survivalLastClearedStreak.value = 0
                    clearActiveRunPerks()
                    consumeSurvivalMatchup(_selectedP1.value, resetRun = true)
                }
            }
            GameMode.TOURNAMENT -> {
                prepareCurrentTournamentMatch() ?: return
            }
            GameMode.CHALLENGE_TOWER -> {
                val won = tel?.p1Won == true
                val curFloor = _activeTowerFloor.value.floor
                val hasNextFloor = won && curFloor < com.example.model.ChallengeTowerCatalog.floors.size
                val nextFloorNum = if (hasNextFloor) curFloor + 1 else curFloor
                val floorSpec = com.example.model.ChallengeTowerCatalog.floorByNumber(nextFloorNum)
                _activeTowerFloor.value = floorSpec
                _selectedP2.value = FighterCatalog.byId(floorSpec.opponentId)
                _selectedStage.value = StageCatalog.byId(floorSpec.stageId)
                if (hasNextFloor) {
                    _pendingPerkDraft.value = com.example.model.RunPerkCatalog.draftChoices(
                        ownedIds = activeRunPerks.value,
                        seed = nextFloorNum * 11 + (tel.p1PerfectBlocks)
                    )
                    return
                } else if (!won) {
                    clearActiveRunPerks()
                }
            }
            GameMode.VERSUS, GameMode.TRAINING -> Unit
        }
        startMatch()
    }

    fun togglePause() {
        val current = _combatSnapshot.value ?: return
        if (current.phase == MatchPhase.MATCH_OVER) return
        val nextPaused = !current.isPaused
        resetLiveInputs()
        engine.setPaused(nextPaused)
        _combatSnapshot.value = current.copy(isPaused = nextPaused)
        if (nextPaused) audioEngine.stopCombatMusic() else audioEngine.startCombatMusic()
    }

    fun clearLiveInputs() {
        resetLiveInputs()
    }

    fun setJoystickAxis(moveX: Float, crouch: Boolean, up: Boolean = p1Latch.currentUpHeld()) =
        p1Latch.setAxis(moveX, crouch, up)

    fun setUpHeld(held: Boolean) = p1Latch.setUpHeld(held)
    fun triggerJump() = p1Latch.triggerJump()
    fun triggerDodge() = p1Latch.triggerDodge()
    fun triggerSidestep(dir: Float) = p1Latch.triggerSidestep(dir)
    fun setBlockHeld(held: Boolean) = p1Latch.setBlockHeld(held)
    fun triggerLight() {
        if (_settings.value.autoComboEnabled) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - autoComboLastTapMs > 950L) autoComboStep = 0
            autoComboLastTapMs = now
            val snap = _combatSnapshot.value
            val meter = snap?.p1?.ultimateMeter ?: 0f
            when (autoComboStep) {
                0, 1 -> p1Latch.triggerLight()
                2 -> p1Latch.triggerHeavy()
                3 -> if (meter >= 100f) p1Latch.triggerUltimate() else if (meter >= 50f) p1Latch.triggerExSpecial() else p1Latch.triggerSpecial()
                else -> p1Latch.triggerLight()
            }
            autoComboStep = (autoComboStep + 1) % 4
            return
        }
        p1Latch.triggerLight()
    }
    fun triggerHeavy() = p1Latch.triggerHeavy()
    fun triggerSpecial() = p1Latch.triggerSpecial()
    fun triggerExSpecial() = p1Latch.triggerExSpecial()
    fun triggerGrab() = p1Latch.triggerGrab()
    fun triggerBurst() = p1Latch.triggerBurst()
    fun triggerUltimate() = p1Latch.triggerUltimate()
    fun triggerDriveCancel() = p1Latch.triggerDriveCancel()
    fun triggerAssist() = p1Latch.triggerAssist()

    fun setP2JoystickAxis(moveX: Float, crouch: Boolean, up: Boolean = p2Latch.currentUpHeld()) =
        p2Latch.setAxis(moveX, crouch, up)

    fun setP2UpHeld(held: Boolean) = p2Latch.setUpHeld(held)
    fun triggerP2Jump() = p2Latch.triggerJump()
    fun triggerP2Dodge() = p2Latch.triggerDodge()
    fun triggerP2Sidestep(dir: Float) = p2Latch.triggerSidestep(dir)
    fun setP2BlockHeld(held: Boolean) = p2Latch.setBlockHeld(held)
    fun triggerP2Light() = p2Latch.triggerLight()
    fun triggerP2Heavy() = p2Latch.triggerHeavy()
    fun triggerP2Special() = p2Latch.triggerSpecial()
    fun triggerP2ExSpecial() = p2Latch.triggerExSpecial()
    fun triggerP2Grab() = p2Latch.triggerGrab()
    fun triggerP2Burst() = p2Latch.triggerBurst()
    fun triggerP2Ultimate() = p2Latch.triggerUltimate()

    private fun resetLiveInputs() {
        p1Latch.reset()
        p2Latch.reset()
    }

    private fun persistMatchOutcome(tel: MatchTelemetry) {
        if (lastRecordedTelemetry === tel) return
        lastRecordedTelemetry = tel
        val stageIdx = _arcadeStageIndex.value
        viewModelScope.launch {
            commitMatchOutcome(tel, stageIdx)
        }
    }

    internal suspend fun commitMatchOutcome(tel: MatchTelemetry, currentStageIndex: Int = _arcadeStageIndex.value) {
        if (tel.gameMode == GameMode.TRAINING || tel.isSpectatorMode) {
            _lastMasteryXpAwarded.value = 0
            return
        }
        val xpAward = com.example.model.FighterMasteryCatalog.xpAwardForMatch(
            won = tel.p1Won,
            maxCombo = tel.p1MaxCombo,
            perfectBlocks = tel.p1PerfectBlocks,
            gameMode = tel.gameMode
        )
        val towerBonusXp = if (tel.gameMode == GameMode.CHALLENGE_TOWER && tel.p1Won) {
            _activeTowerFloor.value.masteryXpBonus
        } else 0
        val totalAward = xpAward + towerBonusXp
        _lastMasteryXpAwarded.value = totalAward
        prefsRepo.addFighterMasteryXp(tel.p1FighterId, totalAward)
        val prevXp = fighterMasteryXp.value[tel.p1FighterId] ?: 0
        val newLevel = com.example.model.FighterMasteryCatalog.computeMastery(prevXp + totalAward).level
        if (newLevel >= com.example.model.MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL) {
            prefsRepo.unlockCodexEnding(tel.p1FighterId)
        }
        if (!tel.isP2Human) {
            val h2hKey = PlayerPrefsRepository.headToHeadKey(tel.p1FighterId, tel.p2FighterId)
            val prevH2h = headToHeadRecords.value[h2hKey] ?: com.example.model.HeadToHeadRecord()
            _lastMatchH2HDelta.value = tel.p2FighterId to com.example.model.HeadToHeadRecord(
                wins = prevH2h.wins + if (tel.p1Won) 1 else 0,
                losses = prevH2h.losses + if (!tel.p1Won) 1 else 0
            )
            prefsRepo.recordMatchResult(
                fighterId = tel.p1FighterId,
                won = tel.p1Won,
                maxCombo = tel.p1MaxCombo,
                opponentId = tel.p2FighterId
            )
        } else {
            _lastMatchH2HDelta.value = null
        }
        when (tel.gameMode) {
            GameMode.ARCADE -> {
                val cur = prefsRepo.arcadeProgressFlow.first()
                val nextProgress = if (tel.p1Won) {
                    val newStreak = cur.winStreak + 1
                    val stagePoints = 1000 + (newStreak * 250) + tel.timeBonus
                    val newScore = cur.score + stagePoints
                    val finishedLadder = currentStageIndex >= ARCADE_LADDER_SIZE - 1
                    val cleared = cur.championCleared || finishedLadder
                    val hasActiveLadder = activeArcadeFighterId == tel.p1FighterId &&
                        isValidArcadeLadder(tel.p1FighterId, activeArcadeOpponents, activeArcadeStages)
                    val savedOpponents = if (finishedLadder) emptyList() else if (hasActiveLadder) activeArcadeOpponents else cur.opponentIds
                    val savedStages = if (finishedLadder) emptyList() else if (hasActiveLadder) activeArcadeStages else cur.stageIds
                    if (finishedLadder) {
                        _lastCompletedArcadeScore.value = newScore
                        _lastCompletedArcadeStreak.value = newStreak
                        prefsRepo.unlockCodexEnding(tel.p1FighterId)
                        clearActiveArcadeLadder()
                    }
                    ArcadeProgress(
                        stageIndex = if (finishedLadder) 0 else (currentStageIndex + 1),
                        winStreak = if (finishedLadder) 0 else newStreak,
                        score = if (finishedLadder) 0 else newScore,
                        bestScore = maxOf(cur.bestScore, newScore),
                        championCleared = cleared,
                        fighterId = if (finishedLadder) "" else tel.p1FighterId,
                        opponentIds = savedOpponents,
                        stageIds = savedStages
                    )
                } else {
                    _lastCompletedArcadeScore.value = 0
                    _lastCompletedArcadeStreak.value = 0
                    clearActiveArcadeLadder()
                    cur.copy(
                        stageIndex = 0,
                        winStreak = 0,
                        score = 0,
                        fighterId = "",
                        opponentIds = emptyList(),
                        stageIds = emptyList()
                    )
                }
                prefsRepo.saveArcadeProgress(nextProgress)
            }
            GameMode.SURVIVAL -> {
                if (tel.p1Won) {
                    val clearedStreak = _survivalWave.value.coerceAtLeast(1)
                    _survivalLastClearedStreak.value = clearedStreak
                    val maxHp = FighterCatalog.byId(tel.p1FighterId).maxHealth
                    val healBonus = if (activeDailyModifier == DailyModifier.NO_HEALING) 0f else maxHp * SURVIVAL_HEAL_FRACTION
                    val carryHp = (tel.p1RemainingHealth + healBonus).coerceIn(1f, maxHp)
                    val carryMeter = (tel.p1RemainingMeter * SURVIVAL_METER_CARRY_FRACTION).coerceIn(0f, 100f)
                    val carryFraction = (carryHp / maxHp).coerceIn(0f, 1f)
                    survivalPendingP1Health = carryHp
                    survivalPendingP1Meter = carryMeter
                    _survivalCarryHealthFraction.value = carryFraction
                    prefsRepo.saveSurvivalBest(clearedStreak, tel.p1FighterId)
                    prefsRepo.saveSurvivalActiveRun(
                        fighterId = tel.p1FighterId,
                        nextWave = clearedStreak + 1,
                        healthFraction = carryFraction,
                        meter = carryMeter,
                        seenOpponentIds = survivalSeenOpponents.toList(),
                        seenStageIds = survivalSeenStages.toList()
                    )
                    val daily = _dailyChallenge.value
                    if (isDailySurvivalRun && clearedStreak >= daily.targetSurvivalWave) {
                        val now = System.currentTimeMillis()
                        val today = DailyChallengeCatalog.utcDateKeyFromEpochMillis(now)
                        val yesterday = DailyChallengeCatalog.previousUtcDateKey(now)
                        val curDaily = prefsRepo.dailyProgressFlow.first()
                        if (!curDaily.isSurvivalClearedFor(today)) {
                            val nextDaily = curDaily.recordCompletion(today, yesterday, isComboTask = false)
                            prefsRepo.saveDailyProgress(nextDaily)
                            _dailyToastStreak.tryEmit(nextDaily.currentStreak)
                        }
                    }
                } else {
                    _survivalLastClearedStreak.value = (_survivalWave.value - 1).coerceAtLeast(0)
                    resetSurvivalRunState()
                    prefsRepo.clearSurvivalActiveRun()
                }
            }
            GameMode.TOURNAMENT -> {
                val earned = if (tel.p1Won) {
                    1500 + tel.timeBonus + (tel.p1MaxCombo * 120)
                } else {
                    tel.p1MaxCombo * 50
                }
                val updated = _tournamentBracket.value.resolvePlayerMatch(tel.p1Won, earned)
                _tournamentBracket.value = updated
                if (updated.championWon) {
                    prefsRepo.recordTournamentCrown()
                    prefsRepo.saveActiveTournamentBracket(null)
                } else if (updated.eliminated) {
                    prefsRepo.resetTournamentChampionStreak()
                    prefsRepo.saveActiveTournamentBracket(null)
                } else {
                    prefsRepo.saveActiveTournamentBracket(updated.serialize())
                }
            }
            GameMode.CHALLENGE_TOWER -> {
                if (tel.p1Won) {
                    val maxHp = FighterCatalog.byId(tel.p1FighterId).maxHealth
                    val stars = com.example.model.ChallengeTowerCatalog.starsForVictory(
                        healthFraction = (tel.p1RemainingHealth / maxHp).coerceIn(0f, 1f),
                        maxCombo = tel.p1MaxCombo
                    )
                    _lastTowerStarsEarned.value = stars
                    val floorNum = _activeTowerFloor.value.floor
                    val prevStars = towerStars.value[floorNum] ?: 0
                    val prevBestTime = towerBestTimes.value[floorNum]
                    val matchSecs = tel.totalMatchSeconds.coerceAtLeast(1)
                    prefsRepo.recordTowerFloorStars(floorNum, stars)
                    prefsRepo.recordTowerFloorBestTime(floorNum, matchSecs)
                    val prevBestCombo = fighterRecords.value[tel.p1FighterId]?.highestCombo ?: 0
                    _lastMatchPersonalBests.value = com.example.model.PersonalBestFlags(
                        newBestCombo = tel.p1MaxCombo > prevBestCombo && tel.p1MaxCombo >= 3,
                        newBestTowerTime = prevBestTime == null || matchSecs < prevBestTime,
                        newBestTowerStars = stars > prevStars
                    )
                    val bounty = _dailyTowerBounty.value
                    val today = DailyChallengeCatalog.utcDateKeyFromEpochMillis(System.currentTimeMillis())
                    if (floorNum == bounty.floorSpec.floor && dailyTowerBountyClaimedDate.value != today) {
                        prefsRepo.markDailyTowerBountyClaimed(today)
                        prefsRepo.addFighterMasteryXp(tel.p1FighterId, bounty.bonusMasteryXp)
                    }
                } else {
                    _lastTowerStarsEarned.value = 0
                    _lastMatchPersonalBests.value = com.example.model.PersonalBestFlags()
                }
            }
            GameMode.VERSUS, GameMode.TRAINING -> {
                val prevBestCombo = fighterRecords.value[tel.p1FighterId]?.highestCombo ?: 0
                _lastMatchPersonalBests.value = com.example.model.PersonalBestFlags(
                    newBestCombo = tel.p1MaxCombo > prevBestCombo && tel.p1MaxCombo >= 3
                )
            }
        }
        if (tel.gameMode != GameMode.TRAINING && !tel.isSpectatorMode) {
            val weekKey = currentWeeklyWeekKey()
            val curWeekly = com.example.model.WeeklyQuestState.decode(prefsRepo.weeklyQuestRawFlow.first(), weekKey)
            val nextMap = curWeekly.progressByType.toMutableMap()
            if (tel.p1Won) {
                nextMap[com.example.model.WeeklyQuestType.WIN_MATCHES] =
                    (nextMap[com.example.model.WeeklyQuestType.WIN_MATCHES] ?: 0) + 1
            }
            if (tel.p1MaxCombo >= 4) {
                nextMap[com.example.model.WeeklyQuestType.LAND_COMBOS] =
                    (nextMap[com.example.model.WeeklyQuestType.LAND_COMBOS] ?: 0) + 1
            }
            if (tel.gameMode == GameMode.CHALLENGE_TOWER && tel.p1Won) {
                nextMap[com.example.model.WeeklyQuestType.CLEAR_TOWER_FLOORS] =
                    (nextMap[com.example.model.WeeklyQuestType.CLEAR_TOWER_FLOORS] ?: 0) + 1
            }
            val blocksEarned = (tel.p1BlocksSucceeded + tel.p1PerfectBlocks).coerceAtLeast(0)
            if (blocksEarned > 0) {
                nextMap[com.example.model.WeeklyQuestType.DEFEND_OR_PARRY] =
                    (nextMap[com.example.model.WeeklyQuestType.DEFEND_OR_PARRY] ?: 0) + blocksEarned
            }
            prefsRepo.saveWeeklyQuestRaw(curWeekly.copy(progressByType = nextMap).encode())
        }
        val crownsNow = prefsRepo.tournamentCrownsFlow.first()
        val trialsNow = prefsRepo.clearedComboTrialsFlow.first()
        val survivalNow = prefsRepo.survivalProgressFlow.first()
        val recordsNow = prefsRepo.fighterRecordsFlow.first()
        val h2hNow = prefsRepo.headToHeadRecordsFlow.first()
        val newlyUnlocked = MilestoneCatalog.unlockedIds(
            tournamentCrowns = crownsNow,
            clearedTrialsCount = trialsNow.size,
            survivalBestStreak = survivalNow.bestStreak,
            fighterRecords = recordsNow,
            headToHead = h2hNow
        )
        prefsRepo.saveUnlockedMilestones(newlyUnlocked)
    }

    private fun startCombatLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch(Dispatchers.Default) {
            var matchOverDelayFrames = 0
            var accumulatorNs = 0L
            var prevTimeNs = System.nanoTime()

            while (isActive) {
                val nowNs = System.nanoTime()
                val elapsedNs = (nowNs - prevTimeNs).coerceIn(0L, MAX_FRAME_DELTA_NS)
                prevTimeNs = nowNs
                accumulatorNs += elapsedNs

                var stepsThisCycle = 0
                while (accumulatorNs >= FIXED_STEP_NS && stepsThisCycle < MAX_CATCHUP_STEPS) {
                    val p2Human = _isP2Human.value && _gameMode.value == GameMode.VERSUS
                    val consumedP1 = p1Latch.consume()
                    val consumedP2 = if (p2Human) p2Latch.consume() else null
                    val speedMult = if (_isSpectatorMode.value && _spectatorSpeed.value == 2) 2 else 1
                    var snap = engine.step(
                        p1Input = consumedP1,
                        p2Input = consumedP2
                    )
                    if (speedMult == 2 && !snap.isPaused && snap.phase != MatchPhase.MATCH_OVER) {
                        snap = engine.step(com.example.model.PlayerInputState(), null)
                    }
                    if (speedMult > 1) {
                        snap = snap.copy(spectatorSpeed = speedMult)
                    }
                    if (_gameMode.value != GameMode.TRAINING) {
                        replayRecorder.recordFrame(snap.roundNumber, consumedP1, engine.lastEffectiveP2Input)
                    }
                    _combatSnapshot.value = snap

                    snap.drillScorecard?.let { sc ->
                        val prevPb = drillBestStreaks.value[sc.preset] ?: 0
                        if (sc.bestStreak > prevPb) {
                            viewModelScope.launch {
                                prefsRepo.recordDrillBestStreak(sc.preset, sc.bestStreak)
                            }
                        }
                    }

                    snap.comboTrial?.let { trial ->
                        val trialId = trial.trial.id
                        if (
                            trial.justClearedFrames > 0 &&
                            trialId !in clearedComboTrials.value &&
                            pendingClearedTrials.add(trialId)
                        ) {
                            viewModelScope.launch {
                                prefsRepo.markComboTrialCleared(trialId)
                                val fighterId = _selectedP1.value.id
                                val bonus = com.example.model.MasteryRewardCatalog.COMBO_TRIAL_MASTERY_XP_BONUS
                                prefsRepo.addFighterMasteryXp(fighterId, bonus)
                                val now = System.currentTimeMillis()
                                val today = DailyChallengeCatalog.utcDateKeyFromEpochMillis(now)
                                val yesterday = DailyChallengeCatalog.previousUtcDateKey(now)
                                val daily = _dailyChallenge.value
                                if (trialId == daily.comboTrialId) {
                                    val curDaily = prefsRepo.dailyProgressFlow.first()
                                    if (!curDaily.isComboClearedFor(today)) {
                                        val nextDaily = curDaily.recordCompletion(today, yesterday, isComboTask = true)
                                        prefsRepo.saveDailyProgress(nextDaily)
                                        _dailyToastStreak.tryEmit(nextDaily.currentStreak)
                                    }
                                }
                            }
                        }
                    }

                    val lowHp = snap.p1.healthFraction < 0.35f || snap.p2.healthFraction < 0.35f
                    val criticalHp = snap.p1.healthFraction < 0.25f || snap.p2.healthFraction < 0.25f
                    val highCombo = snap.p1.comboCount >= 3 || snap.p2.comboCount >= 3
                    val finalRound = snap.isFinalRound || snap.roundNumber >= 3 || (snap.p1.roundsWon == 1 && snap.p2.roundsWon == 1)
                    var tension = if (_gameMode.value == GameMode.TRAINING) 0.28f else 0.38f
                    if (finalRound) tension += 0.20f
                    if (snap.clutchZoneActive) tension += 0.16f
                    if (lowHp) tension += 0.22f
                    if (criticalHp) tension += 0.14f
                    if (highCombo || snap.ultimateCutInFrames > 0 || snap.p1.isUltimateReady) tension += 0.16f
                    audioEngine.musicIntensity = tension.coerceIn(0.28f, 1.0f)
                    audioEngine.weatherIntensity = snap.weatherIntensity.coerceIn(0f, 1f)

                    if (snap.phase == MatchPhase.MATCH_OVER) {
                        val firstOutcomeRecorded = lastRecordedTelemetry == null && snap.lastTelemetry != null
                        snap.lastTelemetry?.let {
                            if (firstOutcomeRecorded && replayRecorder.recordedFrameCount > 0) {
                                lastFinishedReplayTape = replayRecorder.buildTape(
                                    id = "replay_${System.currentTimeMillis()}_${it.p1FighterId}_vs_${it.p2FighterId}",
                                    timestampMillis = System.currentTimeMillis(),
                                    p1FighterId = it.p1FighterId,
                                    p2FighterId = it.p2FighterId,
                                    stageId = it.stageId,
                                    mode = it.gameMode,
                                    difficulty = it.difficulty,
                                    isP2Human = it.isP2Human,
                                    stageHazardsEnabled = _settings.value.stageHazardsEnabled,
                                    p1StartHealthFraction = matchStartHpFraction,
                                    p1StartMeter = matchStartMeter,
                                    p1Won = it.p1Won,
                                    p1RoundsWon = it.p1RoundsWon,
                                    p2RoundsWon = it.p2RoundsWon,
                                    grade = "B",
                                    customRulesetCompact = if (it.gameMode == GameMode.VERSUS || it.gameMode == GameMode.TRAINING) {
                                        _customization.value.matchRuleset.encodeCompact()
                                    } else ""
                                )
                            }
                            persistMatchOutcome(it)
                            if (firstOutcomeRecorded) {
                                _activeShadowGhostDna.value?.let { ghostDna ->
                                    if (!it.isSpectatorMode && it.gameMode == GameMode.VERSUS) {
                                        val priorTier = ghostRivalRecords.value[ghostDna.replayId]?.tier ?: com.example.model.GhostRivalTier.ECHO
                                        val nextLeague = ghostLeagueState.value.applyDuelResult(
                                            playerWon = it.p1Won,
                                            rivalTier = priorTier,
                                            rivalId = ghostDna.replayId
                                        )
                                        viewModelScope.launch {
                                            prefsRepo.saveGhostRivalOutcome(ghostDna.replayId, ghostWon = !it.p1Won)
                                            prefsRepo.saveGhostLeagueState(nextLeague)
                                        }
                                    }
                                }
                                audioEngine.playSfx(if (it.p1Won) SfxType.VICTORY_STING else SfxType.DEFEAT_STING)
                                if (!it.isSpectatorMode) {
                                    val today = com.example.model.DailyChallengeCatalog.utcDateKeyFromEpochMillis(System.currentTimeMillis())
                                    var bounty = dailyBountyState.value.increment(today, com.example.model.DailyBountyKind.CLEAR_TRIAL_OR_MATCH, 1)
                                    if (it.p1PerfectBlocks > 0) {
                                        bounty = bounty.increment(today, com.example.model.DailyBountyKind.LAND_PARRIES, it.p1PerfectBlocks)
                                    }
                                    if (snap.p1WallSplats > 0) {
                                        bounty = bounty.increment(today, com.example.model.DailyBountyKind.TRIGGER_WALL_SPLATS, snap.p1WallSplats)
                                    }
                                    if (snap.p1PillarsBroken > 0) {
                                        bounty = bounty.increment(today, com.example.model.DailyBountyKind.BREAK_PILLARS, snap.p1PillarsBroken)
                                    }
                                    if (snap.p1RageArtsUsed > 0) {
                                        bounty = bounty.increment(today, com.example.model.DailyBountyKind.LAND_RAGE_ARTS, snap.p1RageArtsUsed)
                                    }
                                    viewModelScope.launch {
                                        prefsRepo.saveDailyBountyState(bounty)
                                        if (it.gameMode == GameMode.ARCADE && it.p1Won && _arcadeStageIndex.value >= ARCADE_LADDER_SIZE - 1) {
                                            prefsRepo.unlockEpilogue(it.p1FighterId)
                                            _activeEpilogue.value = com.example.model.ArcadeEpilogueCatalog.epilogueFor(_selectedP1.value)
                                        }
                                    }
                                }
                            }
                        }
                        audioEngine.playCrowdCheer(snap.crowdExcitement)
                        matchOverDelayFrames++
                        if (matchOverDelayFrames >= 85) {
                            _lastTelemetry.value = snap.lastTelemetry
                            stopCombatLoop()
                            _route.value = ScreenRoute.POST_MATCH
                            return@launch
                        }
                    }
                    accumulatorNs -= FIXED_STEP_NS
                    stepsThisCycle++
                }

                val remainingNs = FIXED_STEP_NS - accumulatorNs
                val sleepMs = (remainingNs / 1_000_000L).coerceIn(1L, 16L)
                delay(sleepMs)
            }
        }
    }

    private fun stopCombatLoop() {
        simJob?.cancel()
        simJob = null
        audioEngine.stopCombatMusic()
    }

    override fun onCleared() {
        super.onCleared()
        cancelTurntablePreview()
        stopCombatLoop()
        audioEngine.release()
    }

    companion object {
        private const val FIXED_STEP_NS = 16_666_667L
        private const val MAX_FRAME_DELTA_NS = 50_000_000L
        private const val MAX_CATCHUP_STEPS = 3
        const val ARCADE_LADDER_SIZE = 4
        const val SURVIVAL_HEAL_FRACTION = 0.30f
        const val SURVIVAL_METER_CARRY_FRACTION = 0.25f
        val ARCADE_STAGE_INDICES = listOf(0, 3, 6, 11)
        internal val ARCADE_BOSS_POOL = listOf("titan", "drax", "nyx")

        internal fun isValidArcadeLadder(
            p1Id: String,
            opponentIds: List<String>,
            stageIds: List<String>
        ): Boolean {
            if (opponentIds.size != ARCADE_LADDER_SIZE || stageIds.size != ARCADE_LADDER_SIZE) return false
            if (opponentIds.toSet().size != ARCADE_LADDER_SIZE || stageIds.toSet().size != ARCADE_LADDER_SIZE) return false
            if (p1Id in opponentIds) return false
            val validFighters = FighterCatalog.fighters.map { it.id }.toSet()
            val validStages = StageCatalog.stages.map { it.id }.toSet()
            return opponentIds.all { it in validFighters } && stageIds.all { it in validStages }
        }

        internal fun buildArcadeLadder(
            p1Id: String,
            random: Random = Random.Default
        ): Pair<List<String>, List<String>> {
            val bossCandidates = ARCADE_BOSS_POOL.filter { it != p1Id }
            val bossId = bossCandidates.random(random)
            val challengers = FighterCatalog.fighters
                .map { it.id }
                .filter { it != p1Id && it != bossId }
                .shuffled(random)
                .take(ARCADE_LADDER_SIZE - 1)
            val opponents = challengers + bossId

            val featuredStageId = BundledArtCatalog.FEATURED_STAGE_ID
            val otherStages = StageCatalog.stages
                .map { it.id }
                .filter { it != featuredStageId }
                .shuffled(random)
                .take(ARCADE_LADDER_SIZE - 1)
            val stages = otherStages.toMutableList()
            val featuredSlot = if (random.nextBoolean()) ARCADE_LADDER_SIZE - 1 else ARCADE_LADDER_SIZE - 2
            stages.add(featuredSlot, featuredStageId)
            return opponents to stages
        }
    }
}
