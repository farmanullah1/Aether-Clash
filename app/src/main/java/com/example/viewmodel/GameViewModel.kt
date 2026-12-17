package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BundledArtCatalog
import com.example.audio.CombatAudioEngine
import com.example.audio.SfxType
import com.example.data.PlayerPrefsRepository
import com.example.engine.CombatEngine
import com.example.model.ActionType
import com.example.model.ArcadeProgress
import com.example.model.CombatSnapshot
import com.example.model.CombatVfxEvent
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HitSparkEvent
import com.example.model.MatchPhase
import com.example.model.MatchTelemetry
import com.example.model.PlayerInputState
import com.example.model.ScreenRoute
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.model.TrainingDummyPreset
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class GameViewModel(application: Application) : AndroidViewModel(application) {

    val audioEngine = CombatAudioEngine(application)
    private val prefsRepo = PlayerPrefsRepository(application)

    private val _sparkEvents = MutableSharedFlow<HitSparkEvent>(extraBufferCapacity = 32)
    val sparkEvents: SharedFlow<HitSparkEvent> = _sparkEvents.asSharedFlow()

    private val _vfxEvents = MutableSharedFlow<CombatVfxEvent>(extraBufferCapacity = 48)
    val vfxEvents: SharedFlow<CombatVfxEvent> = _vfxEvents.asSharedFlow()

    private val engine = CombatEngine(
        onSfx = { sfx -> audioEngine.playSfx(sfx) },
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

    val fighterRecords: StateFlow<Map<String, FighterRecord>> = prefsRepo.fighterRecordsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val arcadeProgress: StateFlow<ArcadeProgress> = prefsRepo.arcadeProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ArcadeProgress())

    val clearedComboTrials: StateFlow<Set<String>> = prefsRepo.clearedComboTrialsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _selectedP1 = MutableStateFlow(FighterCatalog.byId(BundledArtCatalog.FEATURED_P1_ID))
    val selectedP1: StateFlow<FighterSpec> = _selectedP1.asStateFlow()

    private val _selectedP2 = MutableStateFlow(FighterCatalog.byId(BundledArtCatalog.FEATURED_P2_ID))
    val selectedP2: StateFlow<FighterSpec> = _selectedP2.asStateFlow()

    private val _selectedStage = MutableStateFlow(StageCatalog.byId(BundledArtCatalog.FEATURED_STAGE_ID))
    val selectedStage: StateFlow<StageSpec> = _selectedStage.asStateFlow()

    private val _arcadeStageIndex = MutableStateFlow(0)
    val arcadeStageIndex: StateFlow<Int> = _arcadeStageIndex.asStateFlow()

    private val _lastCompletedArcadeScore = MutableStateFlow(0)
    val lastCompletedArcadeScore: StateFlow<Int> = _lastCompletedArcadeScore.asStateFlow()

    private val _lastCompletedArcadeStreak = MutableStateFlow(0)
    val lastCompletedArcadeStreak: StateFlow<Int> = _lastCompletedArcadeStreak.asStateFlow()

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

    // Live input state modified by touch controls & hardware keyboard
    @Volatile private var liveMoveX: Float = 0f
    @Volatile private var liveUpHeld: Boolean = false
    @Volatile private var liveCrouchHeld: Boolean = false
    @Volatile private var liveBlockHeld: Boolean = false
    @Volatile private var pendingJump = false
    @Volatile private var pendingDodge = false
    @Volatile private var pendingSidestepDir = 0f
    @Volatile private var pendingLight = false
    @Volatile private var pendingHeavy = false
    @Volatile private var pendingSpecial = false
    @Volatile private var pendingExSpecial = false
    @Volatile private var pendingGrab = false
    @Volatile private var pendingBurst = false
    @Volatile private var pendingUltimate = false

    private var simJob: Job? = null
    private var previewJob: Job? = null
    private var previewCycleIdx = 0
    private var lastRecordedTelemetry: MatchTelemetry? = null
    private val pendingClearedTrials = ConcurrentHashMap.newKeySet<String>()

    init {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { loaded ->
                _settings.value = loaded
                audioEngine.sfxVolume = loaded.sfxVolume
                audioEngine.musicVolume = loaded.musicVolume
                audioEngine.announcerEnabled = loaded.announcerEnabled
                engine.setDifficulty(loaded.difficulty)
                engine.setStageHazardsEnabled(loaded.stageHazardsEnabled)
                engine.setTrainingShowHitboxes(loaded.trainingShowHitboxes)
            }
        }
    }

    private fun updateAndSaveSettings(transform: (GameSettings) -> GameSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        viewModelScope.launch {
            prefsRepo.saveSettings(next)
        }
    }

    fun playUiClick() {
        audioEngine.playSfx(SfxType.UI_CLICK)
    }

    fun previewArcadeMatchup(p1Fighter: FighterSpec, stageIdx: Int): Pair<FighterSpec, StageSpec> {
        val clampedIdx = stageIdx.coerceIn(0, ARCADE_STAGE_INDICES.lastIndex)
        val challenger = if (clampedIdx == ARCADE_STAGE_INDICES.lastIndex) {
            val bossId = if (p1Fighter.id == "drax") "nyx" else "drax"
            FighterCatalog.byId(bossId)
        } else {
            val opponents = FighterCatalog.fighters.filter { it.id != p1Fighter.id && it.id != "drax" }
            opponents[clampedIdx % opponents.size]
        }
        return challenger to StageCatalog.stages[ARCADE_STAGE_INDICES[clampedIdx]]
    }

    private fun assignArcadeMatchup(stageIdx: Int) {
        val (challenger, stage) = previewArcadeMatchup(_selectedP1.value, stageIdx)
        _selectedP2.value = challenger
        _selectedStage.value = stage
    }

    fun prepareFeaturedClash() {
        playUiClick()
        _gameMode.value = GameMode.VERSUS
        _selectedP1.value = FighterCatalog.byId(BundledArtCatalog.FEATURED_P1_ID)
        _selectedP2.value = FighterCatalog.byId(BundledArtCatalog.FEATURED_P2_ID)
        _selectedStage.value = StageCatalog.byId(BundledArtCatalog.FEATURED_STAGE_ID)
        _arcadeStageIndex.value = 0
        _lastCompletedArcadeScore.value = 0
        _lastCompletedArcadeStreak.value = 0
    }

    fun openMode(mode: GameMode) {
        playUiClick()
        _gameMode.value = mode
        _arcadeStageIndex.value = 0
        _lastCompletedArcadeScore.value = 0
        _lastCompletedArcadeStreak.value = 0
        _route.value = ScreenRoute.CHARACTER_SELECT
    }

    fun continueArcadeRun() {
        playUiClick()
        val cur = arcadeProgress.value
        val resumeIndex = cur.stageIndex.coerceIn(1, ARCADE_STAGE_INDICES.lastIndex)
        if (cur.fighterId.isNotBlank()) {
            _selectedP1.value = FighterCatalog.byId(cur.fighterId)
        }
        _gameMode.value = GameMode.ARCADE
        _arcadeStageIndex.value = resumeIndex
        assignArcadeMatchup(resumeIndex)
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
        playUiClick()
        val target = _settingsReturnRoute.value
        _route.value = target
        if (target == ScreenRoute.COMBAT && simJob == null && _combatSnapshot.value != null) {
            startCombatLoop()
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
        if (_selectedP2.value.id == fighter.id && _gameMode.value == GameMode.ARCADE) {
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
        if (_gameMode.value == GameMode.ARCADE) return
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
        viewModelScope.launch {
            prefsRepo.saveSettings(defaults)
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
        audioEngine.sfxVolume = vol
        updateAndSaveSettings { it.copy(sfxVolume = vol) }
    }

    fun updateMusicVolume(vol: Float) {
        audioEngine.musicVolume = vol
        updateAndSaveSettings { it.copy(musicVolume = vol) }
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

    fun updateHudScale(scale: Float) {
        updateAndSaveSettings { it.copy(hudScale = scale.coerceIn(0.8f, 1.2f)) }
    }

    fun updateHudOpacity(opacity: Float) {
        updateAndSaveSettings { it.copy(hudOpacity = opacity.coerceIn(0.5f, 1.0f)) }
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

    fun setTrainingDummyPreset(preset: TrainingDummyPreset) {
        playUiClick()
        _trainingDummyPreset.value = preset
        engine.setTrainingDummyPreset(preset)
        _combatSnapshot.value = _combatSnapshot.value?.copy(trainingDummyPreset = preset)
    }

    fun cycleComboTrial() {
        playUiClick()
        _combatSnapshot.value = engine.cycleComboTrial()
    }

    fun resetTrainingLab() {
        playUiClick()
        resetLiveInputs()
        _combatSnapshot.value = engine.resetTrainingPositions()
    }

    fun proceedFromCharacterSelect() {
        playUiClick()
        if (_gameMode.value == GameMode.ARCADE) {
            _arcadeStageIndex.value = 0
            viewModelScope.launch {
                val cur = prefsRepo.arcadeProgressFlow.first()
                prefsRepo.saveArcadeProgress(
                    cur.copy(stageIndex = 0, winStreak = 0, score = 0, fighterId = "")
                )
            }
            assignArcadeMatchup(0)
            startMatch()
        } else {
            _route.value = ScreenRoute.STAGE_SELECT
        }
    }

    fun practiceMatchup() {
        _gameMode.value = GameMode.TRAINING
        startMatch()
    }

    fun startMatch() {
        playUiClick()
        resetLiveInputs()
        lastRecordedTelemetry = null
        _lastCompletedArcadeScore.value = 0
        _lastCompletedArcadeStreak.value = 0
        val initialSnap = engine.startMatch(
            p1Fighter = _selectedP1.value,
            p2Fighter = _selectedP2.value,
            stageSpec = _selectedStage.value,
            gameMode = _gameMode.value,
            aiDifficulty = _settings.value.difficulty,
            hazardsEnabled = _settings.value.stageHazardsEnabled,
            dummyPreset = _trainingDummyPreset.value,
            showHitboxes = _settings.value.trainingShowHitboxes
        )
        _combatSnapshot.value = initialSnap
        _lastTelemetry.value = null
        _route.value = ScreenRoute.COMBAT
        audioEngine.musicIntensity = if (_gameMode.value == GameMode.TRAINING) 0.28f else 0.38f
        audioEngine.startCombatMusic()
        startCombatLoop()
    }

    fun advanceArcadeOrRematch() {
        playUiClick()
        val tel = _lastTelemetry.value
        if (_gameMode.value == GameMode.ARCADE) {
            if (tel?.p1Won == true) {
                if (_arcadeStageIndex.value < 3) {
                    _arcadeStageIndex.value += 1
                } else {
                    _arcadeStageIndex.value = 0
                    viewModelScope.launch {
                        val cur = prefsRepo.arcadeProgressFlow.first()
                        prefsRepo.saveArcadeProgress(
                            cur.copy(stageIndex = 0, winStreak = 0, score = 0, fighterId = "")
                        )
                    }
                }
            } else {
                _arcadeStageIndex.value = 0
            }
            assignArcadeMatchup(_arcadeStageIndex.value)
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

    fun setJoystickAxis(moveX: Float, crouch: Boolean, up: Boolean = liveUpHeld) {
        liveMoveX = moveX.coerceIn(-1f, 1f)
        liveCrouchHeld = crouch
        liveUpHeld = up
    }

    fun setUpHeld(held: Boolean) {
        liveUpHeld = held
    }

    fun triggerJump() { pendingJump = true }
    fun triggerDodge() { pendingDodge = true }
    fun triggerSidestep(dir: Float) { pendingSidestepDir = if (dir >= 0f) 1f else -1f }
    fun setBlockHeld(held: Boolean) { liveBlockHeld = held }
    fun triggerLight() { pendingLight = true }
    fun triggerHeavy() { pendingHeavy = true }
    fun triggerSpecial() { pendingSpecial = true }
    fun triggerExSpecial() { pendingExSpecial = true }
    fun triggerGrab() { pendingGrab = true }
    fun triggerBurst() { pendingBurst = true }
    fun triggerUltimate() { pendingUltimate = true }

    private fun resetLiveInputs() {
        liveMoveX = 0f
        liveUpHeld = false
        liveCrouchHeld = false
        liveBlockHeld = false
        pendingJump = false
        pendingDodge = false
        pendingSidestepDir = 0f
        pendingLight = false
        pendingHeavy = false
        pendingSpecial = false
        pendingExSpecial = false
        pendingGrab = false
        pendingBurst = false
        pendingUltimate = false
    }

    private fun consumeInput(): PlayerInputState {
        val inp = PlayerInputState(
            moveX = liveMoveX,
            jumpPressed = pendingJump,
            upHeld = liveUpHeld,
            crouchHeld = liveCrouchHeld,
            dodgeTrigger = pendingDodge,
            sidestepDir = pendingSidestepDir,
            blockHeld = liveBlockHeld,
            lightPressed = pendingLight,
            heavyPressed = pendingHeavy,
            specialPressed = pendingSpecial,
            exSpecialPressed = pendingExSpecial,
            grabPressed = pendingGrab,
            burstPressed = pendingBurst,
            ultimatePressed = pendingUltimate
        )
        pendingJump = false
        pendingDodge = false
        pendingSidestepDir = 0f
        pendingLight = false
        pendingHeavy = false
        pendingSpecial = false
        pendingExSpecial = false
        pendingGrab = false
        pendingBurst = false
        pendingUltimate = false
        return inp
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
        prefsRepo.recordMatchResult(
            fighterId = tel.p1FighterId,
            won = tel.p1Won,
            maxCombo = tel.p1MaxCombo
        )
        if (tel.gameMode == GameMode.ARCADE) {
            val cur = prefsRepo.arcadeProgressFlow.first()
            val nextProgress = if (tel.p1Won) {
                val newStreak = cur.winStreak + 1
                val stagePoints = 1000 + (newStreak * 250) + tel.timeBonus
                val newScore = cur.score + stagePoints
                val cleared = cur.championCleared || currentStageIndex >= 3
                val finishedLadder = currentStageIndex >= 3
                if (finishedLadder) {
                    _lastCompletedArcadeScore.value = newScore
                    _lastCompletedArcadeStreak.value = newStreak
                }
                ArcadeProgress(
                    stageIndex = if (finishedLadder) 0 else (currentStageIndex + 1),
                    winStreak = if (finishedLadder) 0 else newStreak,
                    score = if (finishedLadder) 0 else newScore,
                    bestScore = maxOf(cur.bestScore, newScore),
                    championCleared = cleared,
                    fighterId = if (finishedLadder) "" else tel.p1FighterId
                )
            } else {
                _lastCompletedArcadeScore.value = 0
                _lastCompletedArcadeStreak.value = 0
                cur.copy(
                    stageIndex = 0,
                    winStreak = 0,
                    score = 0,
                    fighterId = ""
                )
            }
            prefsRepo.saveArcadeProgress(nextProgress)
        }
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
                    val snap = engine.step(consumeInput())
                    _combatSnapshot.value = snap

                    snap.comboTrial?.let { trial ->
                        val trialId = trial.trial.id
                        if (
                            trial.justClearedFrames > 0 &&
                            trialId !in clearedComboTrials.value &&
                            pendingClearedTrials.add(trialId)
                        ) {
                            viewModelScope.launch {
                                prefsRepo.markComboTrialCleared(trialId)
                            }
                        }
                    }

                    val lowHp = snap.p1.healthFraction < 0.35f || snap.p2.healthFraction < 0.35f
                    val highCombo = snap.p1.comboCount >= 3 || snap.p2.comboCount >= 3
                    val finalRound = snap.roundNumber >= 3 || (snap.p1.roundsWon == 1 && snap.p2.roundsWon == 1)
                    var tension = if (_gameMode.value == GameMode.TRAINING) 0.28f else 0.38f
                    if (finalRound) tension += 0.20f
                    if (lowHp) tension += 0.22f
                    if (highCombo || snap.ultimateCutInFrames > 0 || snap.p1.isUltimateReady) tension += 0.16f
                    audioEngine.musicIntensity = tension.coerceIn(0.28f, 1.0f)

                    if (snap.phase == MatchPhase.MATCH_OVER) {
                        val firstOutcomeRecorded = lastRecordedTelemetry == null && snap.lastTelemetry != null
                        snap.lastTelemetry?.let {
                            persistMatchOutcome(it)
                            if (firstOutcomeRecorded) {
                                audioEngine.playSfx(if (it.p1Won) SfxType.VICTORY_STING else SfxType.DEFEAT_STING)
                            }
                        }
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
        val ARCADE_STAGE_INDICES = listOf(0, 3, 6, 11)
    }
}
