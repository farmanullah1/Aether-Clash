package com.example.engine

import com.example.audio.SfxType
import com.example.model.ActionType
import com.example.model.AiRivalStyle
import com.example.model.CameraCueType
import com.example.model.CombatBox
import com.example.model.CombatBoxKind
import com.example.model.CombatFrameDataCatalog
import com.example.model.CombatSnapshot
import com.example.model.CombatVfxEvent
import com.example.model.CombatVfxType
import com.example.model.CustomMatchRuleset
import com.example.model.DailyModifier
import com.example.model.Difficulty
import com.example.model.EnvironmentHazardType
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.FighterState
import com.example.model.FighterTrailSample
import com.example.model.FrameMeterBuffer
import com.example.model.GameMode
import com.example.model.HitSparkEvent
import com.example.model.MatchModifier
import com.example.model.MatchPhase
import com.example.model.MatchTelemetry
import com.example.model.PlayerInputState
import com.example.model.ProjectileState
import com.example.model.SpecialStyle
import com.example.model.StageSpec
import com.example.model.TrainingDrillScorecard
import com.example.model.TrainingDummyPreset
import com.example.model.TrainingRecorderMode
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

class CombatEngine(
    private val onSfx: (SfxType) -> Unit,
    private val onAnnounce: (String) -> Unit,
    private val onSpark: (HitSparkEvent) -> Unit,
    private val onVfx: (CombatVfxEvent) -> Unit = {},
    aiRandom: Random = Random.Default
) {
    private val arenaHalfWidth = 6.6f
    private val arenaHalfDepth = 1.85f
    private val defaultGravity = -0.026f

    private var p1Spec: FighterSpec = FighterCatalog.fighters[0]
    private var p2Spec: FighterSpec = FighterCatalog.fighters[1]
    private lateinit var stage: StageSpec
    private var mode: GameMode = GameMode.VERSUS
    private var difficulty: Difficulty = Difficulty.NORMAL
    private var stageHazardsEnabled: Boolean = true
    private var trainingDummyPreset: TrainingDummyPreset = TrainingDummyPreset.STAND
    private var trainingShowHitboxes: Boolean = true
    private var p2IsHuman: Boolean = false
    private var p1RivalStyle: AiRivalStyle = AiRivalStyle.BALANCED
    private var p2RivalStyle: AiRivalStyle = AiRivalStyle.BALANCED
    private var activeTowerFloorNumber: Int = 0
    private var parryTimingTicks: Int = 0
    private var drillScorecard: TrainingDrillScorecard = TrainingDrillScorecard(TrainingDummyPreset.STAND)
    private var roundsToWin: Int = 2
    private var initialP1Health: Float? = null
    private var initialP1Meter: Float = 0f
    private var dailyModifier: DailyModifier? = null
    private var activeRuleset: CustomMatchRuleset = CustomMatchRuleset.STANDARD
    private var replayMode: Boolean = false
    private var spectatorMode: Boolean = false
    var lastEffectiveP2Input: PlayerInputState = PlayerInputState()
        private set

    private lateinit var p1: FighterState
    private lateinit var p2: FighterState
    private var p1CrouchBlocking = false
    private var p2CrouchBlocking = false
    private val projectiles = ArrayList<ProjectileState>()

    private val p1Buffer = CombatInputBuffer()
    private val p2Buffer = CombatInputBuffer()
    private val aiBrain = CombatAiBrain(aiRandom)
    private val p1AiBrain = CombatAiBrain(Random(aiRandom.nextLong() xor 0x5A3C9E17L))
    private val frameMeter = FrameMeterBuffer(48)
    private val trialTracker = ComboTrialTracker()
    private val trainingRecorder = TrainingRecorder()

    private var phase = MatchPhase.INTRO
    private var roundNumber = 1
    private var phaseFrames = 0
    private var timerFrames = 99 * 60
    private var totalMatchFrames = 0
    private var frameTick = 0L
    private var cameraShake = 0f
    private var cameraCue = CameraCueType.NEUTRAL
    private var cameraCueFrames = 0
    private var cameraFocusX = 0f
    private var hitStopFrames = 0
    private var screenFlashFrames = 0
    private var screenFlashColorRgb = floatArrayOf(1f, 1f, 1f)
    private var postFxPulse = 0f
    private var ultimateCutInFrames = 0
    private var ultimateCasterIsP1 = true
    private var koSlowMoFrames = 0
    private var announcementText: String? = "ROUND 1"
    private var pillars: List<com.example.model.StagePillarState> = com.example.model.StagePillarState.defaultForStage()
    private val debrisParticles = ArrayList<com.example.model.DebrisParticle>()
    private var wallSplatFrames = 0
    private var wallSplatIsP1 = false
    private var groundBounceFlashFrames = 0
    private var p1GroundBouncedThisCombo = false
    private var p2GroundBouncedThisCombo = false
    private var parryCounterActiveFrames = 0
    private var parryCounterIsP1 = true
    private var rageArtCutIn = com.example.model.RageArtCutInState()
    private var trialTimingFeedback: com.example.model.TrialTimingFeedback? = null
    private var crowdExcitement = 0.25f
    private var p1PillarsBroken = 0
    private var p1WallSplats = 0
    private var p1RageArtsUsed = 0
    private var transientBannerFrames = 0
    private var calloutText: String? = null
    private var calloutIsP1: Boolean = true
    private var calloutFrames: Int = 0
    private var isPaused = false

    private var lastFrameAdvantage = 0
    private var lastHitDamage = 0f
    private var lastComboScalingPct = 100
    private var trainingPeakComboDamage = 0f
    private var trainingPeakComboDps = 0f
    private var trainingComboDurationFrames = 0
    private var trainingDummyRegenEnabled = true
    private var trainingDummyIdleFrames = 0

    private var nextProjectileId = 1
    private var nextSparkId = 1
    private var nextVfxId = 1

    private var leftCornerHp = 3
    private var rightCornerHp = 3
    private var cornerBreakFlashFrames = 0
    private var p1WallBouncedThisCombo = false
    private var p2WallBouncedThisCombo = false
    private var activeGhostProfile: AiFighterProfile? = null
    private var activeGhostLabel: String? = null
    private var activeGhostRivalTier: String? = null
    private var stageDestructionLevel = 0
    private var driveCancelFlashFrames = 0
    private var assistFighterId = ""
    private var assistCooldownFrames = 0
    private var assistActiveFrames = 0
    private var assistHitApplied = false
    private val assistMaxCooldownFrames = 720 // 12s at 60 Hz
    private var activePerkIds: List<String> = emptyList()
    private var activePerkMods: com.example.model.RunPerkModifiers = com.example.model.RunPerkModifiers()
    private var hazardNode: com.example.model.ArenaHazardNode = com.example.model.ArenaHazardNode()
    private var hazardCooldownFrames = 360
    private var weatherIntensity = 0.25f
    private var lightningFlashFrames = 0
    private var armorClashFlashFrames = 0
    private var stageTransitionPhase = 0
    private var lastHitSlowMoActive = false

    // Telemetry accumulators for Gemini AI Coach
    private var p1DamageDealt = 0f
    private var p2DamageDealt = 0f
    private var p1MaxCombo = 0
    private var p1LightHits = 0
    private var p1HeavyHits = 0
    private var p1SpecialsUsed = 0
    private var p1SpecialsHit = 0
    private var p1GrabsLanded = 0
    private var p1UltimatesUsed = 0
    private var p1BlocksSucceeded = 0
    private var p1PerfectBlocks = 0
    private var p1WhiffedAttacks = 0
    private var p1CounterHits = 0
    private var p1ExSpecialsUsed = 0
    private var p2LightHits = 0
    private var p2HeavyHits = 0
    private var p2SpecialsUsed = 0
    private var p2SpecialsHit = 0
    private var p2BlocksSucceeded = 0
    private var p2WhiffedAttacks = 0
    private var finalTelemetry: MatchTelemetry? = null

    private fun activeGravity(): Float = when {
        dailyModifier == DailyModifier.LOW_GRAVITY || MatchModifier.LOW_GRAVITY in activeRuleset.modifiers -> -0.017f
        stageHazardsEnabled -> stage.mechanic.gravity
        else -> defaultGravity
    }

    private fun activeDamageMultiplier(): Float {
        val base = activeRuleset.damageScale
        val glass = if (MatchModifier.GLASS_CANNON in activeRuleset.modifiers) 1.45f else 1.0f
        return base * glass * activePerkMods.damageMult
    }

    private fun activeMoveSpeedMultiplier(): Float =
        if (MatchModifier.TURBO_SPEED in activeRuleset.modifiers) 1.26f else 1.0f

    fun startMatch(
        p1Fighter: FighterSpec,
        p2Fighter: FighterSpec,
        stageSpec: StageSpec,
        gameMode: GameMode,
        aiDifficulty: Difficulty,
        hazardsEnabled: Boolean = true,
        dummyPreset: TrainingDummyPreset = TrainingDummyPreset.STAND,
        showHitboxes: Boolean = true,
        isP2Human: Boolean = false,
        roundsToWin: Int = 2,
        p1StartingHealth: Float? = null,
        p1StartingMeter: Float = 0f,
        clearTrainingRecording: Boolean = true,
        dailyModifier: DailyModifier? = null,
        isReplayMode: Boolean = false,
        customRuleset: CustomMatchRuleset = CustomMatchRuleset.STANDARD,
        isSpectatorMode: Boolean = false,
        p2RivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
        p1RivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
        towerFloorNumber: Int = 0,
        shadowGhostDna: com.example.model.ShadowGhostDna? = null,
        shadowGhostTier: com.example.model.GhostRivalTier = com.example.model.GhostRivalTier.ECHO,
        p1StrikerId: String = "",
        p1ActivePerkIds: List<String> = emptyList()
    ): CombatSnapshot {
        val safeRules = customRuleset.sanitized
        p1Spec = p1Fighter
        p2Spec = p2Fighter
        stage = stageSpec
        mode = gameMode
        difficulty = aiDifficulty
        stageHazardsEnabled = hazardsEnabled
        trainingDummyPreset = dummyPreset
        trainingShowHitboxes = showHitboxes
        this.spectatorMode = isSpectatorMode && gameMode == GameMode.VERSUS
        this.p2IsHuman = isP2Human && gameMode == GameMode.VERSUS && !this.spectatorMode
        this.p1RivalStyle = p1RivalStyle
        this.p2RivalStyle = p2RivalStyle
        this.activeTowerFloorNumber = if (gameMode == GameMode.CHALLENGE_TOWER) towerFloorNumber else 0
        this.activeGhostProfile = shadowGhostDna?.let { AiFighterProfile.fromGhostDna(it, shadowGhostTier) }
        this.activeGhostLabel = shadowGhostDna?.styleTag
        this.activeGhostRivalTier = if (shadowGhostDna != null) shadowGhostTier.label else null
        this.stageDestructionLevel = 0
        this.driveCancelFlashFrames = 0
        this.assistCooldownFrames = 0
        this.assistActiveFrames = 0
        this.assistHitApplied = false
        this.assistFighterId = p1StrikerId.takeIf { it.isNotBlank() && it != p1Fighter.id }
            ?: FighterCatalog.fighters.firstOrNull { it.id != p1Fighter.id && it.id != p2Fighter.id }?.id
            ?: FighterCatalog.fighters.first().id
        this.activePerkIds = p1ActivePerkIds.toList()
        this.activePerkMods = com.example.model.RunPerkCatalog.combineModifiers(this.activePerkIds)
        this.hazardNode = com.example.model.ArenaHazardNode(element = com.example.model.ArenaHazardElement.forStage(stageSpec.id))
        this.hazardCooldownFrames = 360
        this.weatherIntensity = 0.25f
        this.lightningFlashFrames = 0
        this.armorClashFlashFrames = 0
        this.stageTransitionPhase = 0
        this.lastHitSlowMoActive = false
        this.pillars = com.example.model.StagePillarState.defaultForStage(arenaHalfWidth)
        this.debrisParticles.clear()
        this.wallSplatFrames = 0
        this.wallSplatIsP1 = false
        this.groundBounceFlashFrames = 0
        this.p1GroundBouncedThisCombo = false
        this.p2GroundBouncedThisCombo = false
        this.parryCounterActiveFrames = 0
        this.parryCounterIsP1 = true
        this.rageArtCutIn = com.example.model.RageArtCutInState()
        this.trialTimingFeedback = null
        this.crowdExcitement = 0.25f
        this.p1PillarsBroken = 0
        this.p1WallSplats = 0
        this.p1RageArtsUsed = 0
        this.parryTimingTicks = 0
        this.drillScorecard = TrainingDrillScorecard(dummyPreset)
        this.activeRuleset = if (gameMode == GameMode.VERSUS || gameMode == GameMode.TRAINING || gameMode == GameMode.CHALLENGE_TOWER) safeRules else CustomMatchRuleset.STANDARD
        this.roundsToWin = if ((gameMode == GameMode.VERSUS && safeRules.roundsToWin != 2) || gameMode == GameMode.CHALLENGE_TOWER) {
            safeRules.roundsToWin
        } else {
            roundsToWin.coerceAtLeast(1)
        }
        this.initialP1Health = p1StartingHealth
        this.initialP1Meter = p1StartingMeter.coerceIn(0f, 100f)
        this.dailyModifier = dailyModifier
        this.replayMode = isReplayMode
        this.lastEffectiveP2Input = PlayerInputState()

        roundNumber = 1
        totalMatchFrames = 0
        frameTick = 0L
        isPaused = false
        lastFrameAdvantage = 0
        lastHitDamage = 0f
        lastComboScalingPct = 100
        trainingPeakComboDamage = 0f
        trainingPeakComboDps = 0f
        trainingComboDurationFrames = 0
        p1Buffer.clear()
        p2Buffer.clear()
        aiBrain.reset()
        p1AiBrain.reset()
        frameMeter.reset()
        if (clearTrainingRecording || gameMode != GameMode.TRAINING) {
            trainingRecorder.clear()
        } else {
            trainingRecorder.stop()
        }
        trialTracker.resetForFighter(p1Fighter)
        resetTelemetry()
        initRound(p1Rounds = 0, p2Rounds = 0)
        onAnnounce(
            when (gameMode) {
                GameMode.TRAINING -> "Training"
                GameMode.SURVIVAL -> "Survival"
                else -> "Round 1"
            }
        )
        return buildSnapshot()
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun setDifficulty(aiDifficulty: Difficulty) {
        difficulty = aiDifficulty
    }

    fun setTrainingDummyPreset(preset: TrainingDummyPreset) {
        trainingDummyPreset = preset
        drillScorecard = TrainingDrillScorecard(preset)
        trainingPeakComboDamage = 0f
        trainingPeakComboDps = 0f
        trainingComboDurationFrames = 0
        if (trainingRecorder.mode != TrainingRecorderMode.IDLE) {
            trainingRecorder.stop()
            p1Buffer.consume()
            p2Buffer.consume()
        }
    }

    fun resetDrillScorecard(): CombatSnapshot {
        drillScorecard = TrainingDrillScorecard(trainingDummyPreset)
        trainingPeakComboDamage = 0f
        trainingPeakComboDps = 0f
        trainingComboDurationFrames = 0
        triggerCallout("DRILL RESET", true, frames = 24)
        return buildSnapshot()
    }

    fun setTrainingDummyRegen(enabled: Boolean): CombatSnapshot {
        trainingDummyRegenEnabled = enabled
        trainingDummyIdleFrames = 0
        triggerCallout(if (enabled) "REGEN ON" else "REGEN OFF", true, frames = 24)
        return buildSnapshot()
    }

    fun refillTrainingMeters(): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p1 = p1.copy(
            health = p1.fighter.maxHealth,
            trailingHealth = p1.fighter.maxHealth,
            stamina = 100f,
            guardMeter = 100f,
            ultimateMeter = 100f
        )
        p2 = p2.copy(
            health = p2.fighter.maxHealth,
            trailingHealth = p2.fighter.maxHealth,
            stamina = 100f,
            guardMeter = 100f,
            ultimateMeter = 100f
        )
        triggerCallout("MAX METER", true, frames = 24)
        return buildSnapshot()
    }

    fun selectTrainingSlot(slot: Int): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p2Buffer.consume()
        val chosen = trainingRecorder.selectSlot(slot)
        triggerCallout("SLOT ${chosen + 1}", true, frames = 24)
        return buildSnapshot()
    }

    fun toggleTrainingRecord(): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p1Buffer.consume()
        p2Buffer.consume()
        val slotNum = trainingRecorder.activeSlot + 1
        val nextMode = trainingRecorder.toggleRecording()
        if (nextMode == TrainingRecorderMode.RECORDING) {
            triggerCallout("REC S$slotNum", false, frames = 34)
        } else if (trainingRecorder.recordedFrames > 0) {
            triggerCallout("S$slotNum SAVED", true, frames = 32)
        }
        return buildSnapshot()
    }

    fun toggleTrainingPlayback(): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p2Buffer.consume()
        val slotNum = trainingRecorder.activeSlot + 1
        val playing = trainingRecorder.togglePlayback()
        if (playing) {
            triggerCallout("PLAY S$slotNum", false, frames = 30)
        } else if (trainingRecorder.recordedFrames > 0) {
            triggerCallout("PLAY STOP", true, frames = 26)
        }
        return buildSnapshot()
    }

    fun toggleTrainingRandomPlayback(): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p2Buffer.consume()
        val playing = trainingRecorder.toggleRandomPlayback()
        if (playing) {
            triggerCallout("RANDOM PLAY", false, frames = 32)
        } else if (trainingRecorder.hasAnyRecordedSlot) {
            triggerCallout("PLAY STOP", true, frames = 26)
        }
        return buildSnapshot()
    }

    fun clearTrainingSlot(): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p2Buffer.consume()
        val slotNum = trainingRecorder.activeSlot + 1
        trainingRecorder.clearActiveSlot()
        triggerCallout("S$slotNum CLEARED", true, frames = 26)
        return buildSnapshot()
    }

    fun setStageHazardsEnabled(enabled: Boolean) {
        stageHazardsEnabled = enabled
    }

    fun setTrainingShowHitboxes(enabled: Boolean) {
        trainingShowHitboxes = enabled
    }

    fun cycleComboTrial(): CombatSnapshot {
        trialTracker.cycleTrial()
        return buildSnapshot()
    }

    fun selectComboTrial(index: Int): CombatSnapshot {
        trialTracker.selectTrial(index)
        return buildSnapshot()
    }

    fun resetTrainingPositions(): CombatSnapshot {
        if (mode != GameMode.TRAINING) return buildSnapshot()
        p1 = FighterState(fighter = p1Spec, x = -2.2f, z = 0f, facing = 1f, roundsWon = p1.roundsWon)
        p2 = FighterState(fighter = p2Spec, x = 2.2f, z = 0f, facing = -1f, roundsWon = p2.roundsWon)
        p1CrouchBlocking = false
        p2CrouchBlocking = false
        projectiles.clear()
        p1Buffer.consume()
        p2Buffer.consume()
        aiBrain.reset()
        p1AiBrain.reset()
        frameMeter.reset()
        trainingRecorder.stop()
        trialTracker.onTick(0)
        phase = MatchPhase.FIGHTING
        phaseFrames = 0
        cameraShake = 0f
        cameraCue = CameraCueType.NEUTRAL
        cameraCueFrames = 0
        cameraFocusX = 0f
        hitStopFrames = 0
        screenFlashFrames = 0
        postFxPulse = 0f
        ultimateCutInFrames = 0
        koSlowMoFrames = 0
        announcementText = null
        transientBannerFrames = 0
        lastFrameAdvantage = 0
        lastHitDamage = 0f
        lastComboScalingPct = 100
        trainingPeakComboDamage = 0f
        trainingPeakComboDps = 0f
        trainingComboDurationFrames = 0
        triggerCallout("LAB RESET", true, frames = 28)
        return buildSnapshot()
    }

    private fun resetTelemetry() {
        p1DamageDealt = 0f
        p2DamageDealt = 0f
        p1MaxCombo = 0
        p1LightHits = 0
        p1HeavyHits = 0
        p1SpecialsUsed = 0
        p1SpecialsHit = 0
        p1GrabsLanded = 0
        p1UltimatesUsed = 0
        p1BlocksSucceeded = 0
        p1PerfectBlocks = 0
        p1WhiffedAttacks = 0
        p1CounterHits = 0
        p1ExSpecialsUsed = 0
        p2LightHits = 0
        p2HeavyHits = 0
        p2SpecialsUsed = 0
        p2SpecialsHit = 0
        p2BlocksSucceeded = 0
        p2WhiffedAttacks = 0
        finalTelemetry = null
    }

    private fun initRound(p1Rounds: Int, p2Rounds: Int) {
        val isOpeningRound = p1Rounds == 0 && p2Rounds == 0
        val startHealth = if (isOpeningRound) {
            initialP1Health?.coerceIn(1f, p1Spec.maxHealth) ?: p1Spec.maxHealth
        } else {
            p1Spec.maxHealth
        }
        val p1StartMeter = when {
            isOpeningRound && initialP1Meter > 0f -> initialP1Meter
            mode == GameMode.VERSUS || mode == GameMode.TRAINING || mode == GameMode.CHALLENGE_TOWER -> activeRuleset.startingMeter
            else -> 0f
        }
        val p2StartMeter = if (mode == GameMode.VERSUS || mode == GameMode.TRAINING || mode == GameMode.CHALLENGE_TOWER) {
            activeRuleset.startingMeter
        } else 0f
        p1 = FighterState(
            fighter = p1Spec,
            x = -2.2f,
            z = 0f,
            facing = 1f,
            health = startHealth,
            trailingHealth = startHealth,
            ultimateMeter = p1StartMeter,
            roundsWon = p1Rounds
        )
        p2 = FighterState(
            fighter = p2Spec,
            x = 2.2f,
            z = 0f,
            facing = -1f,
            ultimateMeter = p2StartMeter,
            roundsWon = p2Rounds
        )
        p1CrouchBlocking = false
        p2CrouchBlocking = false
        leftCornerHp = 3
        rightCornerHp = 3
        cornerBreakFlashFrames = 0
        driveCancelFlashFrames = 0
        assistCooldownFrames = 0
        assistActiveFrames = 0
        assistHitApplied = false
        p1WallBouncedThisCombo = false
        p2WallBouncedThisCombo = false
        hazardCooldownFrames = 320
        hazardNode = com.example.model.ArenaHazardNode(element = com.example.model.ArenaHazardElement.forStage(stage.id))
        lightningFlashFrames = 0
        armorClashFlashFrames = 0
        lastHitSlowMoActive = false
        projectiles.clear()
        p1Buffer.consume()
        p2Buffer.consume()
        aiBrain.reset()
        p1AiBrain.reset()
        phase = MatchPhase.INTRO
        phaseFrames = INTRO_TOTAL_FRAMES
        timerFrames = if (activeRuleset.roundTimerSec == 0) 99 * 60 else activeRuleset.roundTimerSec * 60
        cameraShake = 0f
        cameraCue = CameraCueType.NEUTRAL
        cameraCueFrames = 0
        cameraFocusX = 0f
        hitStopFrames = 0
        screenFlashFrames = 0
        postFxPulse = 0f
        ultimateCutInFrames = 0
        rageArtCutIn = com.example.model.RageArtCutInState()
        koSlowMoFrames = 0
        wallSplatFrames = 0
        groundBounceFlashFrames = 0
        p1GroundBouncedThisCombo = false
        p2GroundBouncedThisCombo = false
        parryCounterActiveFrames = 0
        debrisParticles.clear()
        pillars = com.example.model.StagePillarState.defaultForStage(arenaHalfWidth)
        transientBannerFrames = 0
        calloutText = null
        calloutFrames = 0
        announcementText = when {
            mode == GameMode.TRAINING -> "TRAINING"
            mode == GameMode.SURVIVAL -> "SURVIVAL"
            activeGhostLabel != null && roundNumber == 1 -> "GHOST DUEL"
            roundsToWin > 1 && p1Rounds == roundsToWin - 1 && p2Rounds == roundsToWin - 1 -> "FINAL ROUND"
            else -> "ROUND $roundNumber"
        }
        if (activeGhostLabel != null && roundNumber == 1) {
            onSfx(SfxType.GHOST_CHIME)
        }
    }

    private fun triggerCameraCue(cue: CameraCueType, frames: Int, focusX: Float) {
        cameraCue = cue
        cameraCueFrames = frames
        cameraFocusX = focusX
    }

    private fun triggerCallout(text: String, isP1: Boolean, frames: Int = 40) {
        calloutText = text
        calloutIsP1 = isP1
        calloutFrames = frames
    }

    private fun emitVfx(
        type: CombatVfxType,
        x: Float,
        y: Float,
        z: Float,
        rgb: FloatArray,
        scale: Float = 1f,
        label: String = ""
    ) {
        onVfx(
            CombatVfxEvent(
                id = nextVfxId++,
                type = type,
                x = x,
                y = y,
                z = z,
                colorRgb = rgb,
                scale = scale,
                label = label
            )
        )
    }

    private fun transitionAction(
        s: FighterState,
        nextAction: ActionType,
        resetFrame: Boolean = true,
        forceReset: Boolean = false
    ): FighterState {
        if (s.action == nextAction && !forceReset) return s
        return s.copy(
            prevAction = s.action,
            prevActionFrame = s.actionFrame,
            blendFrames = 5,
            action = nextAction,
            actionFrame = if (resetFrame || forceReset) 0 else s.actionFrame
        )
    }

    fun step(p1Input: PlayerInputState, p2Input: PlayerInputState? = null): CombatSnapshot {
        if (isPaused) return buildSnapshot()
        frameTick++

        val isRecordingDummy = mode == GameMode.TRAINING && trainingRecorder.mode == TrainingRecorderMode.RECORDING
        if (phase == MatchPhase.FIGHTING && !spectatorMode) {
            if (isRecordingDummy) {
                p2Buffer.recordPlayerInput(p1Input, frameTick, GameMode.VERSUS)
            } else {
                p1Buffer.recordPlayerInput(p1Input, frameTick, mode)
                if (p2IsHuman && p2Input != null) {
                    p2Buffer.recordPlayerInput(p2Input, frameTick, GameMode.VERSUS)
                }
            }
        }

        if (screenFlashFrames > 0) screenFlashFrames--
        if (cornerBreakFlashFrames > 0) cornerBreakFlashFrames--
        if (driveCancelFlashFrames > 0) driveCancelFlashFrames--
        if (assistCooldownFrames > 0) assistCooldownFrames--
        if (assistActiveFrames > 0) assistActiveFrames--
        if (parryTimingTicks > 0) parryTimingTicks--
        if (parryCounterActiveFrames > 0) parryCounterActiveFrames--
        if (wallSplatFrames > 0) wallSplatFrames--
        if (groundBounceFlashFrames > 0) groundBounceFlashFrames--
        trialTimingFeedback = trialTimingFeedback?.let {
            if (it.remainingFrames <= 1) null else it.copy(remainingFrames = it.remainingFrames - 1)
        }
        crowdExcitement = (crowdExcitement - 0.0018f).coerceAtLeast(if (roundNumber >= 3) 0.42f else 0.22f)
        tickPillarsAndDebris()
        if (p1.action != ActionType.HITSTUN && p1.action != ActionType.KNOCKDOWN) {
            p1WallBouncedThisCombo = false
            p1GroundBouncedThisCombo = false
        }
        if (p2.action != ActionType.HITSTUN && p2.action != ActionType.KNOCKDOWN) {
            p2WallBouncedThisCombo = false
            p2GroundBouncedThisCombo = false
        }
        if (mode == GameMode.TRAINING) {
            if (p1.comboCount > 0) {
                trainingComboDurationFrames++
                trainingDummyIdleFrames = 0
                if (p1.comboDamage > trainingPeakComboDamage) {
                    trainingPeakComboDamage = p1.comboDamage
                }
                val liveDps = p1.comboDamage / (trainingComboDurationFrames / 60f).coerceAtLeast(0.25f)
                if (liveDps > trainingPeakComboDps) {
                    trainingPeakComboDps = liveDps
                }
            } else {
                trainingComboDurationFrames = 0
                if (trainingDummyRegenEnabled && p2.health < p2.fighter.maxHealth && !p2.action.isAttack && p2.action != ActionType.HITSTUN && p2.action != ActionType.KNOCKDOWN) {
                    trainingDummyIdleFrames++
                    if (trainingDummyIdleFrames >= 60) {
                        val healed = (p2.health + p2.fighter.maxHealth * 0.045f).coerceAtMost(p2.fighter.maxHealth)
                        val justStartedRegen = trainingDummyIdleFrames == 60
                        val justFull = healed >= p2.fighter.maxHealth
                        p2 = p2.copy(health = healed, trailingHealth = healed)
                        if (justStartedRegen || justFull) {
                            onSpark(HitSparkEvent(nextSparkId++, p2.x, 1.15f, p2.z, floatArrayOf(0.2f, 0.95f, 0.65f), 0.75f))
                        }
                    }
                } else {
                    trainingDummyIdleFrames = 0
                }
            }
        }
        if (drillScorecard.lastSuccessFrames > 0) {
            drillScorecard = drillScorecard.copy(lastSuccessFrames = drillScorecard.lastSuccessFrames - 1)
        }
        postFxPulse = (postFxPulse * 0.88f).let { if (it < 0.01f) 0f else it }
        if (calloutFrames > 0) {
            calloutFrames--
            if (calloutFrames == 0) calloutText = null
        }
        if (cameraCueFrames > 0) {
            cameraCueFrames--
            if (cameraCueFrames == 0) cameraCue = CameraCueType.NEUTRAL
        }
        if (transientBannerFrames > 0) {
            transientBannerFrames--
            if (transientBannerFrames == 0 && phase == MatchPhase.FIGHTING) {
                announcementText = null
            }
        }

        // Freeze-frame hit-stop preserves buffered inputs via p1Buffer above
        if (hitStopFrames > 0) {
            hitStopFrames--
            cameraShake *= 0.90f
            return buildSnapshot()
        }

        if (koSlowMoFrames > 0) {
            koSlowMoFrames--
            if (frameTick % 2L == 1L) {
                cameraShake *= 0.90f
                return buildSnapshot()
            }
        }

        p1 = p1.copy(trailingHealth = p1.trailingHealth + (p1.health - p1.trailingHealth) * 0.08f)
        p2 = p2.copy(trailingHealth = p2.trailingHealth + (p2.health - p2.trailingHealth) * 0.08f)
        cameraShake *= 0.85f
        if (lightningFlashFrames > 0) lightningFlashFrames--
        if (armorClashFlashFrames > 0) armorClashFlashFrames--
        // Dynamic weather escalation across rounds and stage destruction
        val targetWeather = (0.20f + (roundNumber - 1) * 0.24f + stageDestructionLevel * 0.18f).coerceIn(0.20f, 1.0f)
        weatherIntensity += (targetWeather - weatherIntensity) * 0.02f
        val targetStagePhase = maxOf(stageDestructionLevel, (roundNumber - 1).coerceAtMost(2))
        if (targetStagePhase > stageTransitionPhase) {
            stageTransitionPhase = targetStagePhase
        }
        if (weatherIntensity > 0.52f && phase == MatchPhase.FIGHTING && frameTick % 240L == 0L) {
            lightningFlashFrames = 7
        }

        if (ultimateCutInFrames > 0) {
            ultimateCutInFrames--
            if (rageArtCutIn.active) {
                rageArtCutIn = if (ultimateCutInFrames <= 0) {
                    com.example.model.RageArtCutInState()
                } else {
                    rageArtCutIn.copy(remainingFrames = ultimateCutInFrames)
                }
            }
            return buildSnapshot()
        }

        when (phase) {
            MatchPhase.INTRO -> {
                phaseFrames--
                if (phaseFrames == 25) {
                    announcementText = "FIGHT!"
                    onAnnounce("Fight!")
                }
                if (phaseFrames <= 0) {
                    phase = MatchPhase.FIGHTING
                    announcementText = null
                }
            }
            MatchPhase.FIGHTING -> {
                totalMatchFrames++
                if (mode != GameMode.TRAINING && activeRuleset.roundTimerSec != 0) {
                    timerFrames = (timerFrames - 1).coerceAtLeast(0)
                } else if (mode == GameMode.TRAINING) {
                    if (p2.action == ActionType.IDLE && p2.health < p2.fighter.maxHealth) {
                        p2 = p2.copy(health = (p2.health + 4f).coerceAtMost(p2.fighter.maxHealth))
                    }
                    if (p1.stamina < 100f && p1.action == ActionType.IDLE) {
                        p1 = p1.copy(stamina = (p1.stamina + 1.2f).coerceAtMost(100f))
                    }
                    if (trainingRecorder.mode != TrainingRecorderMode.IDLE && p2.stamina < 100f && p2.action == ActionType.IDLE) {
                        p2 = p2.copy(stamina = (p2.stamina + 1.2f).coerceAtMost(100f))
                    }
                    if (p1.ultimateMeter < 100f) {
                        p1 = p1.copy(ultimateMeter = (p1.ultimateMeter + 0.20f).coerceAtMost(100f))
                    }
                    trialTracker.onTick(p1.comboCount)
                }

                val effectiveP1Input: PlayerInputState
                val effectiveP2Input: PlayerInputState
                if (isRecordingDummy) {
                    val stillRecording = trainingRecorder.recordFrame(p1Input, p2.facing)
                    if (!stillRecording) {
                        triggerCallout("REC SAVED", true, frames = 34)
                    }
                    effectiveP1Input = PlayerInputState()
                    effectiveP2Input = p1Input
                } else {
                    effectiveP1Input = if (spectatorMode) {
                        p1AiBrain.computeInput(
                            mode = GameMode.VERSUS,
                            preset = TrainingDummyPreset.STAND,
                            difficulty = difficulty,
                            frameTick = frameTick,
                            p1 = p2,
                            p2 = p1,
                            projectiles = projectiles,
                            rivalStyle = p1RivalStyle
                        )
                    } else {
                        p1Input
                    }
                    effectiveP2Input = when {
                        mode == GameMode.TRAINING && trainingRecorder.mode == TrainingRecorderMode.PLAYING -> {
                            trainingRecorder.nextPlaybackFrame(p2.facing)
                        }
                        p2IsHuman && p2Input != null -> p2Input
                        else -> aiBrain.computeInput(
                            mode = mode,
                            preset = trainingDummyPreset,
                            difficulty = difficulty,
                            frameTick = frameTick,
                            p1 = p1,
                            p2 = p2,
                            projectiles = projectiles,
                            rivalStyle = p2RivalStyle,
                            overrideProfile = activeGhostProfile
                        )
                    }
                }
                lastEffectiveP2Input = effectiveP2Input

                // Drive-Cancel: spend 25 meter mid-attack to snap into an advancing dash for combo extensions
                if (effectiveP1Input.driveCancelPressed &&
                    p1.ultimateMeter >= 25f &&
                    p1.action in setOf(
                        ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.LIGHT_3,
                        ActionType.HEAVY, ActionType.LOW_SWEEP, ActionType.SPECIAL, ActionType.EX_SPECIAL
                    ) &&
                    p1.actionFrame >= 4 &&
                    p1.isGrounded
                ) {
                    p1 = p1.copy(
                        ultimateMeter = (p1.ultimateMeter - 25f).coerceAtLeast(0f),
                        action = ActionType.RUN,
                        actionFrame = 0,
                        vx = p1.facing * 0.42f,
                        hitConnectedThisAction = false,
                        auraPulse = 1.4f
                    )
                    driveCancelFlashFrames = 18
                    hitStopFrames = 3
                    postFxPulse = 0.56f
                    screenFlashFrames = 3
                    screenFlashColorRgb = floatArrayOf(0.15f, 0.92f, 1.0f)
                    onSfx(SfxType.DRIVE_CANCEL)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, p1.x, 1.05f, p1.z, floatArrayOf(0.2f, 0.95f, 1f), 1.35f)
                    triggerCallout("DRIVE CANCEL!", true, frames = 30)
                }

                // Tag-Assist Striker call-in (12s cooldown, disabled in training drills)
                if (effectiveP1Input.assistPressed &&
                    assistCooldownFrames <= 0 &&
                    assistFighterId.isNotBlank() &&
                    !drillScorecard.isDrill &&
                    !spectatorMode
                ) {
                    val striker = FighterCatalog.byId(assistFighterId)
                    assistCooldownFrames = assistMaxCooldownFrames
                    assistActiveFrames = 42
                    assistHitApplied = false
                    onSfx(SfxType.ASSIST_STRIKE)
                    triggerCallout("ASSIST: ${striker.name.uppercase()}!", true, frames = 36)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, p1.x - p1.facing * 0.6f, 1.15f, p1.z - 0.35f, striker.energyRgb, 1.25f)
                }
                if (assistActiveFrames in 16..26 && !assistHitApplied) {
                    val striker = FighterCatalog.byId(assistFighterId)
                    val strikeX = p1.x + p1.facing * 1.45f
                    if (kotlin.math.abs(strikeX - p2.x) <= 2.65f && p2.action != ActionType.DODGE) {
                        assistHitApplied = true
                        val blocked = p2.action == ActionType.BLOCK
                        val assistDmg = if (blocked) 8f else (34f + striker.statPower * 2.5f)
                        p2 = p2.copy(
                            health = (p2.health - assistDmg).coerceAtLeast(if (mode == GameMode.TRAINING) 1f else 0f),
                            action = if (blocked) ActionType.BLOCK else ActionType.HITSTUN,
                            actionFrame = 0,
                            vx = p1.facing * (if (blocked) 0.08f else 0.16f)
                        )
                        if (!blocked) {
                            p1 = p1.copy(comboCount = p1.comboCount + 1, comboDamage = p1.comboDamage + assistDmg)
                            p1DamageDealt += assistDmg
                            if (p1.comboCount > p1MaxCombo) p1MaxCombo = p1.comboCount
                        }
                        onSpark(HitSparkEvent(nextSparkId++, p2.x, 1.15f, p2.z, striker.energyRgb, 1.35f))
                        emitVfx(CombatVfxType.FLOATING_TEXT, p2.x, 1.85f, p2.z, striker.energyRgb, 1.0f, if (blocked) "ASSIST BLK" else "ASSIST -${assistDmg.toInt()}")
                        cameraShake = maxOf(cameraShake, 0.12f)
                    }
                }

                p1 = updateFighter(p1, p2, effectiveP1Input, isP1 = true)
                p2 = updateFighter(p2, p1, effectiveP2Input, isP1 = false)
                // Super-armor active window during Overdrive Heavy/Special/EX/Ultimate
                p1 = p1.copy(
                    superArmorActive = p1.overdriveActive && p1.action in setOf(ActionType.HEAVY, ActionType.SPECIAL, ActionType.EX_SPECIAL, ActionType.ULTIMATE) &&
                        p1.actionFrame in 2..12
                )
                p2 = p2.copy(
                    superArmorActive = p2.overdriveActive && p2.action in setOf(ActionType.HEAVY, ActionType.SPECIAL, ActionType.EX_SPECIAL, ActionType.ULTIMATE) &&
                        p2.actionFrame in 2..12
                )
                // Overdrive comeback auto-activation below 30% HP (once per round)
                if (mode != GameMode.TRAINING) {
                    if (!p1.overdriveUsedThisRound && p1.health > 0f && p1.healthFraction <= 0.30f) {
                        p1 = p1.copy(
                            overdriveActive = true,
                            overdriveUsedThisRound = true,
                            ultimateMeter = (p1.ultimateMeter + 15f * activePerkMods.meterGainMult).coerceAtMost(100f),
                            auraPulse = 1.6f
                        )
                        onSfx(SfxType.OVERDRIVE_SURGE)
                        triggerScreenFlash(4, floatArrayOf(1.0f, 0.72f, 0.18f))
                        emitVfx(CombatVfxType.SHOCKWAVE_RING, p1.x, 1.0f, p1.z, floatArrayOf(1.0f, 0.72f, 0.18f), 1.65f)
                        triggerCallout("OVERDRIVE!", true, frames = 45)
                    }
                    if (!p2.overdriveUsedThisRound && p2.health > 0f && p2.healthFraction <= 0.30f) {
                        p2 = p2.copy(
                            overdriveActive = true,
                            overdriveUsedThisRound = true,
                            ultimateMeter = (p2.ultimateMeter + 15f).coerceAtMost(100f),
                            auraPulse = 1.6f
                        )
                        onSfx(SfxType.OVERDRIVE_SURGE)
                        triggerScreenFlash(4, floatArrayOf(1.0f, 0.45f, 0.18f))
                        emitVfx(CombatVfxType.SHOCKWAVE_RING, p2.x, 1.0f, p2.z, floatArrayOf(1.0f, 0.45f, 0.18f), 1.65f)
                        triggerCallout("OVERDRIVE!", false, frames = 45)
                    }
                }

                if (dailyModifier == DailyModifier.TURBO_METER || MatchModifier.HYPER_METER in activeRuleset.modifiers) {
                    val meterBoost = if (MatchModifier.HYPER_METER in activeRuleset.modifiers) 0.14f else 0.08f
                    p1 = p1.copy(ultimateMeter = (p1.ultimateMeter + meterBoost * activePerkMods.meterGainMult).coerceAtMost(100f))
                    p2 = p2.copy(ultimateMeter = (p2.ultimateMeter + meterBoost).coerceAtMost(100f))
                } else if (activePerkMods.meterGainMult > 1f) {
                    p1 = p1.copy(ultimateMeter = (p1.ultimateMeter + 0.04f * (activePerkMods.meterGainMult - 1f)).coerceAtMost(100f))
                }
                if (activePerkMods.guardRegenMult > 1f && p1.action != ActionType.BLOCK) {
                    p1 = p1.copy(guardMeter = (p1.guardMeter + 0.08f * (activePerkMods.guardRegenMult - 1f)).coerceAtMost(100f))
                }

                applyStageHazards()
                resolveBodyPushback()
                resolveCombatHits()
                updateProjectiles()

                if (mode == GameMode.TRAINING) {
                    frameMeter.record(p1, p2, lastFrameAdvantage)
                    if (p1.health < 1f) p1 = p1.copy(health = 1f)
                    if (p2.health < 1f) p2 = p2.copy(health = 1f)
                } else if (p1.health <= 0f || p2.health <= 0f || timerFrames <= 0) {
                    handleRoundEnd()
                }
            }
            MatchPhase.ROUND_END -> {
                phaseFrames--
                p1 = stepPassiveState(p1)
                p2 = stepPassiveState(p2)
                if (phaseFrames <= 0) {
                    if (p1.roundsWon >= roundsToWin || p2.roundsWon >= roundsToWin) {
                        phase = MatchPhase.MATCH_OVER
                        val p1Won = p1.roundsWon > p2.roundsWon
                        announcementText = if (p1Won) "${p1.fighter.name.uppercase()} WINS!" else "${p2.fighter.name.uppercase()} WINS!"
                        onAnnounce(
                            when {
                                spectatorMode -> if (p1Won) "${p1.fighter.name} Wins!" else "${p2.fighter.name} Wins!"
                                p2IsHuman && p1Won -> "Player 1 Wins!"
                                p2IsHuman -> "Player 2 Wins!"
                                p1Won -> "You Win!"
                                else -> "Defeat!"
                            }
                        )
                        finalTelemetry = MatchTelemetry(
                            p1FighterId = p1Spec.id,
                            p2FighterId = p2Spec.id,
                            stageId = stage.id,
                            difficulty = difficulty,
                            gameMode = mode,
                            p1Won = p1Won,
                            p1RoundsWon = p1.roundsWon,
                            p2RoundsWon = p2.roundsWon,
                            p1DamageDealt = p1DamageDealt,
                            p2DamageDealt = p2DamageDealt,
                            p1MaxCombo = p1MaxCombo,
                            p1LightHits = p1LightHits,
                            p1HeavyHits = p1HeavyHits,
                            p1SpecialsUsed = p1SpecialsUsed,
                            p1SpecialsHit = p1SpecialsHit,
                            p1GrabsLanded = p1GrabsLanded,
                            p1UltimatesUsed = p1UltimatesUsed,
                            p1BlocksSucceeded = p1BlocksSucceeded,
                            p1PerfectBlocks = p1PerfectBlocks,
                            p1WhiffedAttacks = p1WhiffedAttacks,
                            totalMatchSeconds = (totalMatchFrames / 60).coerceAtLeast(1),
                            timeBonus = if (p1Won) (timerFrames / 60) * 50 else 0,
                            p1CounterHits = p1CounterHits,
                            p1ExSpecialsUsed = p1ExSpecialsUsed,
                            p2LightHits = p2LightHits,
                            p2HeavyHits = p2HeavyHits,
                            p2SpecialsUsed = p2SpecialsUsed,
                            p2SpecialsHit = p2SpecialsHit,
                            p2BlocksSucceeded = p2BlocksSucceeded,
                            p2WhiffedAttacks = p2WhiffedAttacks,
                            isP2Human = p2IsHuman,
                            isSpectatorMode = spectatorMode,
                            p1RemainingHealth = p1.health,
                            p1RemainingMeter = p1.ultimateMeter
                        )
                    } else {
                        roundNumber++
                        initRound(p1.roundsWon, p2.roundsWon)
                        onAnnounce(if (roundNumber == 3) "Final Round" else "Round $roundNumber")
                    }
                }
            }
            MatchPhase.MATCH_OVER -> {
                p1 = stepPassiveState(p1)
                p2 = stepPassiveState(p2)
            }
        }

        return buildSnapshot()
    }

    private fun applyStageHazards() {
        val forceEdgeHeat = dailyModifier == DailyModifier.EDGE_HEAT
        if (!stageHazardsEnabled && !forceEdgeHeat) return
        val mechanic = stage.mechanic
        val hasEdgeHeat = forceEdgeHeat ||
            (stageHazardsEnabled && mechanic.hazardType == EnvironmentHazardType.EDGE_HEAT && mechanic.edgeDamagePerSecond > 0f)
        if (hasEdgeHeat) {
            val dps = if (forceEdgeHeat) maxOf(mechanic.edgeDamagePerSecond, 45f) else mechanic.edgeDamagePerSecond
            val dmgPerFrame = dps / 60f
            if (abs(p1.x) > 5.35f && p1.health > 1f) {
                p1 = p1.copy(health = (p1.health - dmgPerFrame).coerceAtLeast(1f))
                if (frameTick % 12L == 0L) {
                    onSpark(HitSparkEvent(nextSparkId++, p1.x, 0.2f, p1.z, floatArrayOf(1f, 0.35f, 0.05f), 0.7f))
                }
            }
            if (abs(p2.x) > 5.35f && p2.health > 1f) {
                p2 = p2.copy(health = (p2.health - dmgPerFrame).coerceAtLeast(1f))
                if (frameTick % 12L == 0L) {
                    onSpark(HitSparkEvent(nextSparkId++, p2.x, 0.2f, p2.z, floatArrayOf(1f, 0.35f, 0.05f), 0.7f))
                }
            }
        }
        // Interactive periodic floor hazard nodes (telegraph 90f -> erupt 24f)
        if (stageHazardsEnabled && mode != GameMode.TRAINING && !spectatorMode) {
            if (hazardNode.telegraphFrames > 0) {
                val nextTele = hazardNode.telegraphFrames - 1
                hazardNode = if (nextTele == 0) {
                    onSfx(SfxType.HAZARD_BLAST)
                    cameraShake = maxOf(cameraShake, 0.16f)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, hazardNode.x, 0.12f, 0f, floatArrayOf(1f, 0.55f, 0.15f), 1.55f)
                    hazardNode.copy(telegraphFrames = 0, activeFrames = 24)
                } else {
                    hazardNode.copy(telegraphFrames = nextTele)
                }
            } else if (hazardNode.activeFrames > 0) {
                val nextAct = hazardNode.activeFrames - 1
                if (nextAct == 18) {
                    val rad = hazardNode.radius
                    val dmg = 34f + stageTransitionPhase * 10f
                    if (abs(p1.x - hazardNode.x) <= rad && p1.isGrounded && p1.invulnerableFrames <= 0) {
                        val push = if (p1.x >= hazardNode.x) 0.18f else -0.18f
                        p1 = p1.copy(health = (p1.health - dmg).coerceAtLeast(1f), vx = push, vy = 0.12f, isGrounded = false)
                        onSpark(HitSparkEvent(nextSparkId++, p1.x, 0.85f, p1.z, floatArrayOf(1f, 0.45f, 0.1f), 1.25f))
                        triggerCallout("HAZARD HIT!", true, frames = 28)
                    }
                    if (abs(p2.x - hazardNode.x) <= rad && p2.isGrounded && p2.invulnerableFrames <= 0) {
                        val push = if (p2.x >= hazardNode.x) 0.18f else -0.18f
                        p2 = p2.copy(health = (p2.health - dmg).coerceAtLeast(1f), vx = push, vy = 0.12f, isGrounded = false)
                        onSpark(HitSparkEvent(nextSparkId++, p2.x, 0.85f, p2.z, floatArrayOf(1f, 0.45f, 0.1f), 1.25f))
                        triggerCallout("HAZARD HIT!", false, frames = 28)
                    }
                }
                hazardNode = if (nextAct == 0) {
                    hazardCooldownFrames = 420
                    hazardNode.copy(activeFrames = 0)
                } else {
                    hazardNode.copy(activeFrames = nextAct)
                }
            } else {
                hazardCooldownFrames--
                if (hazardCooldownFrames <= 0) {
                    val midX = ((p1.x + p2.x) * 0.5f).coerceIn(-3.6f, 3.6f)
                    hazardNode = com.example.model.ArenaHazardNode(
                        x = midX,
                        radius = 1.15f,
                        element = com.example.model.ArenaHazardElement.forStage(stage.id),
                        telegraphFrames = 90,
                        activeFrames = 0
                    )
                    triggerCallout("${hazardNode.element.label}!", true, frames = 36)
                }
            }
        }
    }

    private fun handleRoundEnd() {
        val p1Win = when {
            p2.health <= 0f && p1.health > 0f -> true
            p1.health <= 0f && p2.health > 0f -> false
            else -> p1.healthFraction >= p2.healthFraction
        }
        val wasKo = p1.health <= 0f || p2.health <= 0f
        if (wasKo) {
            lastHitSlowMoActive = true
            koSlowMoFrames = 56
            cameraShake = 0.30f
            postFxPulse = 1.0f
            triggerScreenFlash(6, floatArrayOf(1f, 0.9f, 0.7f))
            val loser = if (p1Win) p2 else p1
            triggerCameraCue(CameraCueType.KO_FINISH, 96, loser.x)
            emitVfx(CombatVfxType.FLOOR_CRACK, loser.x, 0.02f, loser.z, loser.fighter.energyRgb, 1.55f)
            emitVfx(CombatVfxType.SHOCKWAVE_RING, loser.x, 0.9f, loser.z, floatArrayOf(1f, 0.85f, 0.35f), 1.9f)
            onSfx(SfxType.KO_BOOM)
            val winner = if (p1Win) p1 else p2
            val isPerfect = winner.health >= winner.fighter.maxHealth - 0.01f
            onAnnounce(if (isPerfect) "Perfect!" else "K.O.!")
            announcementText = if (isPerfect) "PERFECT K.O.!" else "K.O.!"
            if (isPerfect) {
                triggerCallout("PERFECT!", p1Win, frames = 75)
            }
        } else {
            onAnnounce("Time Over!")
            announcementText = "TIME OVER!"
        }

        if (p1Win) {
            p1 = transitionAction(p1.copy(roundsWon = p1.roundsWon + 1), ActionType.VICTORY)
            if (p2.health <= 0f) p2 = transitionAction(p2, ActionType.KNOCKDOWN)
        } else {
            p2 = transitionAction(p2.copy(roundsWon = p2.roundsWon + 1), ActionType.VICTORY)
            if (p1.health <= 0f) p1 = transitionAction(p1, ActionType.KNOCKDOWN)
        }
        phase = MatchPhase.ROUND_END
        phaseFrames = 115
    }

    private fun updateTrails(s: FighterState): List<FighterTrailSample> {
        val decayed = s.trailSamples.mapNotNull { sample ->
            val nextAlpha = sample.alpha - 0.14f
            if (nextAlpha > 0.06f) sample.copy(alpha = nextAlpha) else null
        }
        val shouldEmitTrail = s.action == ActionType.DODGE ||
            s.action == ActionType.SIDESTEP ||
            s.action == ActionType.EX_SPECIAL ||
            s.action == ActionType.ULTIMATE ||
            (s.action == ActionType.SPECIAL && (s.fighter.specialStyle == SpecialStyle.SHADOW_STEP_TELEPORT ||
                s.fighter.specialStyle == SpecialStyle.ENERGY_BLADE_LUNGE))
        if (!shouldEmitTrail || frameTick % 2L != 0L) {
            return decayed
        }
        val fresh = FighterTrailSample(
            x = s.x,
            y = s.y,
            z = s.z,
            facing = s.facing,
            action = s.action,
            actionFrame = s.actionFrame,
            alpha = 0.72f
        )
        return (listOf(fresh) + decayed).take(5)
    }

    private fun updateFighter(
        self: FighterState,
        opp: FighterState,
        rawInput: PlayerInputState,
        isP1: Boolean
    ): FighterState {
        var s = self
        val facing = if (opp.x >= s.x) 1f else -1f
        val newComboTimer = (s.comboResetTimer - 1).coerceAtLeast(0)
        val newGuardCooldown = (s.guardCooldownFrames - 1).coerceAtLeast(0)
        val regenGuard = if (s.action != ActionType.BLOCK &&
            s.action != ActionType.BLOCKSTUN &&
            s.action != ActionType.GUARD_BREAK &&
            newGuardCooldown == 0
        ) {
            (s.guardMeter + 0.55f).coerceAtMost(100f)
        } else {
            s.guardMeter
        }

        s = s.copy(
            comboResetTimer = newComboTimer,
            comboCount = if (newComboTimer == 0) 0 else s.comboCount,
            comboDamage = if (newComboTimer == 0) 0f else s.comboDamage,
            invulnerableFrames = (s.invulnerableFrames - 1).coerceAtLeast(0),
            perfectBlockFlashFrames = (s.perfectBlockFlashFrames - 1).coerceAtLeast(0),
            counterHitFrames = (s.counterHitFrames - 1).coerceAtLeast(0),
            blendFrames = (s.blendFrames - 1).coerceAtLeast(0),
            guardCooldownFrames = newGuardCooldown,
            guardMeter = regenGuard,
            auraPulse = s.auraPulse * 0.9f,
            recoilPitch = s.recoilPitch * 0.85f,
            trailSamples = updateTrails(s)
        )

        val passiveStaminaRegen = if (!s.action.isAttack && s.action != ActionType.BLOCK && s.action != ActionType.RUN) 0.36f else 0f

        if (isP1) {
            p1CrouchBlocking = rawInput.blockHeld && rawInput.crouchHeld
        } else {
            p2CrouchBlocking = rawInput.blockHeld && rawInput.crouchHeld
        }

        val locked = s.action.isAttack ||
            s.action == ActionType.HITSTUN ||
            s.action == ActionType.BLOCKSTUN ||
            s.action == ActionType.GUARD_BREAK ||
            s.action == ActionType.KNOCKDOWN ||
            s.action == ActionType.WAKEUP_ROLL ||
            s.action == ActionType.DODGE ||
            s.action == ActionType.SIDESTEP

        val activeBuffer = when {
            isP1 -> p1Buffer
            p2IsHuman || (mode == GameMode.TRAINING && trainingRecorder.mode == TrainingRecorderMode.RECORDING) -> p2Buffer
            else -> null
        }
        val chainInput = activeBuffer?.mergeForFreeAction(rawInput, frameTick) ?: rawInput
        val wantsEx = chainInput.exSpecialPressed || (chainInput.heavyPressed && chainInput.specialPressed)

        // Defensive Aether Burst (50% Meter): break out of hitstun/blockstun
        if ((s.action == ActionType.HITSTUN || s.action == ActionType.BLOCKSTUN) &&
            s.isBurstReady &&
            (chainInput.burstPressed || (rawInput.blockHeld && (rawInput.specialPressed || rawInput.exSpecialPressed)))
        ) {
            activeBuffer?.consume()
            return startAetherBurst(s, isP1)
        }

        // Directional Wake-up Roll from late knockdown
        if (s.action == ActionType.KNOCKDOWN &&
            s.actionFrame >= ActionType.KNOCKDOWN.activeFrames - 4 &&
            s.actionFrame < ActionType.KNOCKDOWN.totalFrames &&
            (rawInput.dodgeTrigger || chainInput.dodgeTrigger || abs(rawInput.moveX) > 0.35f)
        ) {
            activeBuffer?.consume()
            val dir = if (abs(rawInput.moveX) > 0.2f) sign(rawInput.moveX) else -facing
            onSfx(SfxType.SIDESTEP)
            emitVfx(CombatVfxType.DUST_PUFF, s.x, 0.06f, s.z, floatArrayOf(0.85f, 0.92f, 1.0f), 0.95f)
            emitVfx(CombatVfxType.FLOATING_TEXT, s.x, 1.45f, s.z, floatArrayOf(0.35f, 0.92f, 1.0f), 1.0f, "WAKEUP ROLL")
            return transitionAction(s, ActionType.WAKEUP_ROLL).copy(
                invulnerableFrames = 12,
                vx = dir * 0.24f,
                vz = 0f,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0
            )
        }

        // Combo chains & special cancels on hit
        if (s.action == ActionType.LIGHT_1 && s.hitConnectedThisAction && s.actionFrame >= ActionType.LIGHT_1.startupFrames) {
            if (wantsEx && s.isExReady && s.stamina >= ActionType.EX_SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startExSpecial(s, facing, isP1)
            }
            if (chainInput.specialPressed && s.stamina >= ActionType.SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startSpecial(s, isP1)
            }
            if (chainInput.heavyPressed && s.stamina >= ActionType.HEAVY.staminaCost) {
                activeBuffer?.consume()
                onSfx(SfxType.WHOOSH_HEAVY)
                return transitionAction(s, ActionType.HEAVY).copy(
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0,
                    stamina = (s.stamina - ActionType.HEAVY.staminaCost).coerceAtLeast(0f),
                    vx = facing * 0.08f
                )
            }
            if (chainInput.lightPressed) {
                activeBuffer?.consume()
                onSfx(SfxType.WHOOSH_LIGHT)
                return transitionAction(s, ActionType.LIGHT_2).copy(
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0,
                    stamina = (s.stamina - ActionType.LIGHT_2.staminaCost).coerceAtLeast(0f)
                )
            }
        }
        if (s.action == ActionType.LIGHT_2 && s.hitConnectedThisAction && s.actionFrame >= ActionType.LIGHT_2.startupFrames) {
            if (wantsEx && s.isExReady && s.stamina >= ActionType.EX_SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startExSpecial(s, facing, isP1)
            }
            if (chainInput.specialPressed && s.stamina >= ActionType.SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startSpecial(s, isP1)
            }
            if (chainInput.jumpPressed && s.isGrounded) {
                activeBuffer?.consume()
                emitVfx(CombatVfxType.DUST_PUFF, s.x, 0.03f, s.z, floatArrayOf(0.8f, 0.85f, 0.95f), 0.65f)
                return transitionAction(s, ActionType.JUMP).copy(
                    vy = 0.29f,
                    vx = facing * s.fighter.moveSpeed * 1.15f,
                    isGrounded = false,
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0
                )
            }
            if (chainInput.lightPressed) {
                activeBuffer?.consume()
                onSfx(SfxType.WHOOSH_HEAVY)
                return transitionAction(s, ActionType.LIGHT_3).copy(
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0,
                    stamina = (s.stamina - ActionType.LIGHT_3.staminaCost).coerceAtLeast(0f)
                )
            }
        }
        if ((s.action == ActionType.HEAVY || s.action == ActionType.LOW_SWEEP) &&
            s.hitConnectedThisAction &&
            s.actionFrame >= s.action.startupFrames
        ) {
            if (wantsEx && s.isExReady && s.stamina >= ActionType.EX_SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startExSpecial(s, facing, isP1)
            }
            if (chainInput.specialPressed && s.stamina >= ActionType.SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startSpecial(s, isP1)
            }
        }

        // Anti-Air Launcher chains: Jump-cancel OR direct air-attack follow-up on hit
        if (s.action == ActionType.ANTI_AIR_LAUNCHER && s.hitConnectedThisAction) {
            if (chainInput.jumpPressed) {
                activeBuffer?.consume()
                return transitionAction(s, ActionType.JUMP).copy(
                    vy = 0.28f,
                    vx = facing * s.fighter.moveSpeed * 1.15f,
                    isGrounded = false,
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0
                )
            }
            if (chainInput.lightPressed && !s.isGrounded) {
                activeBuffer?.consume()
                onSfx(SfxType.WHOOSH_LIGHT)
                return transitionAction(s, ActionType.AIR_LIGHT).copy(
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0,
                    stamina = (s.stamina - ActionType.AIR_LIGHT.staminaCost).coerceAtLeast(0f)
                )
            }
        }

        // Air attack chain: AIR_LIGHT -> AIR_HEAVY -> AIR_SPECIAL while airborne
        if (s.action == ActionType.AIR_LIGHT && s.hitConnectedThisAction && chainInput.heavyPressed && s.stamina >= ActionType.AIR_HEAVY.staminaCost) {
            activeBuffer?.consume()
            onSfx(SfxType.WHOOSH_HEAVY)
            return transitionAction(s, ActionType.AIR_HEAVY).copy(
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                stamina = (s.stamina - ActionType.AIR_HEAVY.staminaCost).coerceAtLeast(0f)
            )
        }
        if ((s.action == ActionType.AIR_LIGHT || s.action == ActionType.AIR_HEAVY) &&
            s.hitConnectedThisAction &&
            !s.airSpecialUsed &&
            chainInput.specialPressed &&
            s.stamina >= ActionType.AIR_SPECIAL.staminaCost
        ) {
            activeBuffer?.consume()
            return startAirSpecial(s, facing, isP1)
        }

        if (locked) {
            val nextFrame = s.actionFrame + 1
            s = handleActionSideEffects(s, opp, isP1)

            val rawX = s.x + s.vx
            var nx = rawX.coerceIn(-arenaHalfWidth, arenaHalfWidth)
            var nvx = if (!s.isGrounded && (s.action == ActionType.AIR_LIGHT || s.action == ActionType.AIR_HEAVY || s.action == ActionType.AIR_SPECIAL)) {
                s.vx * 0.96f
            } else {
                s.vx * 0.84f
            }
            val nz = (s.z + s.vz).coerceIn(-arenaHalfDepth, arenaHalfDepth)
            val nvz = if (s.action == ActionType.SIDESTEP) s.vz * 0.88f else {
                // Gently pull back toward opp's plane during forward offense
                if (s.action.isAttack) (opp.z - nz).coerceIn(-0.025f, 0.025f) else s.vz * 0.82f
            }
            var ny = s.y + s.vy
            var nvy = s.vy + activeGravity()
            var grounded = s.isGrounded
            var nextAction = s.action
            var nextActionFrame = nextFrame
            var wallBounced = false

            val alreadyBounced = if (isP1) p1WallBouncedThisCombo else p2WallBouncedThisCombo
            if ((s.action == ActionType.HITSTUN || s.action == ActionType.KNOCKDOWN) &&
                !alreadyBounced &&
                abs(rawX) >= arenaHalfWidth &&
                abs(s.vx) >= 0.14f
            ) {
                val isLeftWall = rawX < 0f
                val bounceDir = -sign(rawX)
                if (isP1) p1WallBouncedThisCombo = true else p2WallBouncedThisCombo = true
                val remainingCornerHp = if (isLeftWall) {
                    leftCornerHp = (leftCornerHp - 1).coerceAtLeast(0)
                    leftCornerHp
                } else {
                    rightCornerHp = (rightCornerHp - 1).coerceAtLeast(0)
                    rightCornerHp
                }
                val isCornerBreak = remainingCornerHp == 0
                if (isCornerBreak) {
                    // Reset corner durability and award attacker bonus meter while blasting fighters inward
                    if (isLeftWall) leftCornerHp = 3 else rightCornerHp = 3
                    nx = sign(rawX) * (arenaHalfWidth - 1.35f)
                    nvx = bounceDir * 0.28f
                    nvy = 0.18f
                    cornerBreakFlashFrames = 26
                    hitStopFrames = 7
                    cameraShake = 0.28f
                    postFxPulse = 0.72f
                    screenFlashFrames = 6
                    screenFlashColorRgb = floatArrayOf(1f, 0.78f, 0.25f)
                    s = s.copy(health = (s.health - 36f).coerceAtLeast(0f))
                    if (isP1) {
                        p2 = p2.copy(ultimateMeter = (p2.ultimateMeter + 18f).coerceAtMost(100f))
                    } else {
                        p1 = p1.copy(ultimateMeter = (p1.ultimateMeter + 18f).coerceAtMost(100f))
                    }
                    triggerCallout("CORNER BREAK!", !isP1, frames = 48)
                    onSfx(SfxType.CORNER_BREAK)
                    if (stageDestructionLevel < 2) {
                        stageDestructionLevel += 1
                        onSfx(SfxType.STAGE_DESTRUCT)
                        emitVfx(CombatVfxType.DUST_PUFF, 0f, 0.6f, 0f, floatArrayOf(1f, 0.52f, 0.16f), 2.1f)
                    }
                    emitVfx(CombatVfxType.FLOOR_CRACK, sign(rawX) * (arenaHalfWidth - 0.35f), 0.02f, nz, floatArrayOf(1f, 0.56f, 0.14f), 1.65f)
                    emitVfx(CombatVfxType.FLOATING_TEXT, nx, ny + 1.95f, nz, floatArrayOf(1f, 0.85f, 0.25f), 1.30f, "BREAK -36 • +18 MTR")
                } else {
                    nx = sign(rawX) * (arenaHalfWidth - 0.12f)
                    nvx = bounceDir * 0.18f
                    nvy = 0.13f
                    cameraShake = 0.16f
                    postFxPulse = 0.42f
                    wallSplatFrames = 26
                    wallSplatIsP1 = isP1
                    crowdExcitement = (crowdExcitement + 0.24f).coerceAtMost(1.0f)
                    s = s.copy(health = (s.health - 18f).coerceAtLeast(0f))
                    if (!isP1) p1WallSplats++
                    damageNearestPillar(nx, attackerIsP1 = !isP1)
                    triggerCallout("WALL BOUNCE!", !isP1, frames = 38)
                    onSfx(SfxType.WALL_SPLAT)
                    onAnnounce("Wall Splat!")
                    emitVfx(CombatVfxType.FLOATING_TEXT, nx, ny + 1.75f, nz, floatArrayOf(1f, 0.78f, 0.25f), 1.15f, "WALL SPLAT -18")
                }
                grounded = false
                nextAction = ActionType.HITSTUN
                nextActionFrame = 0
                wallBounced = true
                onSpark(HitSparkEvent(nextSparkId++, nx, ny + 1.0f, nz, floatArrayOf(1f, 0.65f, 0.2f), if (isCornerBreak) 1.9f else 1.45f))
                emitVfx(CombatVfxType.SHOCKWAVE_RING, nx, ny + 0.9f, nz, floatArrayOf(1f, 0.72f, 0.25f), if (isCornerBreak) 1.6f else 1.2f)
                emitVfx(CombatVfxType.DUST_PUFF, nx, 0.4f, nz, floatArrayOf(0.95f, 0.72f, 0.4f), if (isCornerBreak) 1.45f else 1.1f)
            }

            var landedFromAirAttack = false
            var groundBounced = false
            if (ny <= 0f) {
                val alreadyGroundBounced = if (isP1) p1GroundBouncedThisCombo else p2GroundBouncedThisCombo
                if (!s.isGrounded &&
                    !alreadyGroundBounced &&
                    s.action == ActionType.HITSTUN &&
                    s.vy < -0.14f
                ) {
                    // Aerial juggle Ground Bounce: pop defender back up once per combo for crisp extension
                    if (isP1) p1GroundBouncedThisCombo = true else p2GroundBouncedThisCombo = true
                    ny = 0.06f
                    nvy = 0.24f
                    nvx = s.vx * 0.45f
                    grounded = false
                    groundBounced = true
                    groundBounceFlashFrames = 18
                    cameraShake = maxOf(cameraShake, 0.14f)
                    crowdExcitement = (crowdExcitement + 0.18f).coerceAtMost(1.0f)
                    onSfx(SfxType.GROUND_BOUNCE)
                    triggerCallout("GROUND BOUNCE!", !isP1, frames = 30)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, nx, 0.08f, nz, floatArrayOf(0.25f, 0.92f, 1f), 1.15f)
                    emitVfx(CombatVfxType.DUST_PUFF, nx, 0.06f, nz, stage.particleRgb, 1.15f)
                    nextAction = ActionType.HITSTUN
                    nextActionFrame = 0
                } else {
                    if (!s.isGrounded && s.vy < -0.06f) {
                        emitVfx(CombatVfxType.DUST_PUFF, nx, 0.04f, nz, stage.particleRgb, 0.85f)
                    }
                    ny = 0f; nvy = 0f; grounded = true
                    if (!s.isGrounded && (s.action == ActionType.AIR_LIGHT || s.action == ActionType.AIR_HEAVY || s.action == ActionType.AIR_SPECIAL)) {
                        landedFromAirAttack = true
                    }
                }
            }

            if (groundBounced) {
                wallBounced = true
            }

            val done = if (wallBounced) {
                false
            } else if (landedFromAirAttack) {
                true
            } else {
                when (s.action) {
                    ActionType.HITSTUN -> nextFrame >= ActionType.HITSTUN.activeFrames
                    ActionType.BLOCKSTUN -> nextFrame >= ActionType.BLOCKSTUN.activeFrames
                    ActionType.GUARD_BREAK -> nextFrame >= ActionType.GUARD_BREAK.activeFrames
                    ActionType.KNOCKDOWN -> nextFrame >= ActionType.KNOCKDOWN.totalFrames
                    else -> nextFrame >= s.action.totalFrames
                }
            }

            if (done && s.action.isAttack && !s.hitConnectedThisAction) {
                if (isP1) p1WhiffedAttacks++ else p2WhiffedAttacks++
            }

            val resetGuardAfterBreak = done && s.action == ActionType.GUARD_BREAK
            val finalState = s.copy(
                x = nx,
                y = ny,
                z = nz,
                vx = nvx,
                vy = nvy,
                vz = nvz,
                isGrounded = grounded,
                airSpecialUsed = if (grounded) false else s.airSpecialUsed,
                juggleHits = if (grounded) 0 else s.juggleHits,
                guardMeter = if (resetGuardAfterBreak) 100f else s.guardMeter
            )
            return if (done) {
                transitionAction(finalState, ActionType.IDLE).copy(
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0,
                    facing = facing
                )
            } else {
                finalState.copy(
                    action = nextAction,
                    actionFrame = nextActionFrame
                )
            }
        }

        // Free state: merge 6-frame buffered input for active human buffer
        val input = activeBuffer?.mergeForFreeAction(rawInput, frameTick) ?: rawInput
        val freeEx = input.exSpecialPressed || (input.heavyPressed && input.specialPressed)
        s = s.copy(facing = facing)

        if (!s.isGrounded) {
            if (input.specialPressed && !s.airSpecialUsed && s.stamina >= ActionType.AIR_SPECIAL.staminaCost) {
                activeBuffer?.consume()
                return startAirSpecial(s, facing, isP1)
            }
            if (input.heavyPressed && s.stamina >= ActionType.AIR_HEAVY.staminaCost) {
                activeBuffer?.consume()
                onSfx(SfxType.WHOOSH_HEAVY)
                return transitionAction(s, ActionType.AIR_HEAVY).copy(
                    stamina = s.stamina - ActionType.AIR_HEAVY.staminaCost,
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0
                )
            }
            if (input.lightPressed) {
                activeBuffer?.consume()
                onSfx(SfxType.WHOOSH_LIGHT)
                return transitionAction(s, ActionType.AIR_LIGHT).copy(
                    stamina = (s.stamina - ActionType.AIR_LIGHT.staminaCost).coerceAtLeast(0f),
                    hitConnectedThisAction = false,
                    hitsLandedThisAction = 0
                )
            }
        }

        if (input.ultimatePressed && s.isUltimateReady && s.isGrounded) {
            activeBuffer?.consume()
            onSfx(SfxType.ULTIMATE)
            onAnnounce("Rage Art! ${s.fighter.ultimateName}")
            val freezeFrames = com.example.model.RageArtCutInState.RAGE_ART_FREEZE_FRAMES
            ultimateCutInFrames = freezeFrames
            ultimateCasterIsP1 = isP1
            rageArtCutIn = com.example.model.RageArtCutInState(
                active = true,
                casterIsP1 = isP1,
                fighterName = s.fighter.name,
                moveTitle = s.fighter.ultimateName,
                remainingFrames = freezeFrames,
                totalFrames = freezeFrames
            )
            crowdExcitement = 1.0f
            postFxPulse = 0.96f
            triggerScreenFlash(6, s.fighter.energyRgb)
            triggerCameraCue(CameraCueType.ULTIMATE_CUTIN, 56, s.x)
            emitVfx(CombatVfxType.SHOCKWAVE_RING, s.x, 1.0f, s.z, s.fighter.energyRgb, 1.65f)
            damageNearestPillar(s.x, attackerIsP1 = isP1)
            if (isP1) {
                p1UltimatesUsed++
                p1RageArtsUsed++
            }
            return transitionAction(s, ActionType.ULTIMATE).copy(
                ultimateMeter = 0f,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                invulnerableFrames = 22,
                vx = facing * 0.16f
            )
        }

        if (freeEx && s.isExReady && s.stamina >= ActionType.EX_SPECIAL.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            return startExSpecial(s, facing, isP1)
        }

        // Directional variant: Up + Special -> Anti-Air Launcher
        if (input.specialPressed && input.upHeld && s.stamina >= ActionType.ANTI_AIR_LAUNCHER.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            onSfx(SfxType.SPECIAL)
            if (isP1) p1SpecialsUsed++ else p2SpecialsUsed++
            return transitionAction(s, ActionType.ANTI_AIR_LAUNCHER).copy(
                stamina = s.stamina - ActionType.ANTI_AIR_LAUNCHER.staminaCost,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                vy = 0.21f,
                vx = facing * 0.08f,
                isGrounded = false
            )
        }

        if (input.specialPressed && s.stamina >= ActionType.SPECIAL.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            return startSpecial(s, isP1)
        }

        if (input.grabPressed && s.stamina >= ActionType.GRAB.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            onSfx(SfxType.WHOOSH_LIGHT)
            return transitionAction(s, ActionType.GRAB).copy(
                stamina = s.stamina - ActionType.GRAB.staminaCost,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                vx = facing * 0.10f
            )
        }

        // Directional variant: Crouch + Light/Heavy -> Low Sweep
        if (input.crouchHeld && (input.lightPressed || input.heavyPressed) && s.stamina >= ActionType.LOW_SWEEP.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            onSfx(SfxType.WHOOSH_HEAVY)
            return transitionAction(s, ActionType.LOW_SWEEP).copy(
                stamina = s.stamina - ActionType.LOW_SWEEP.staminaCost,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                vx = facing * 0.11f
            )
        }

        if (input.heavyPressed && s.stamina >= ActionType.HEAVY.staminaCost) {
            activeBuffer?.consume()
            onSfx(SfxType.WHOOSH_HEAVY)
            return transitionAction(s, ActionType.HEAVY).copy(
                stamina = s.stamina - ActionType.HEAVY.staminaCost,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                vx = facing * 0.08f
            )
        }

        if (input.lightPressed) {
            activeBuffer?.consume()
            onSfx(SfxType.WHOOSH_LIGHT)
            return transitionAction(s, ActionType.LIGHT_1).copy(
                stamina = (s.stamina - ActionType.LIGHT_1.staminaCost).coerceAtLeast(0f),
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                vx = facing * 0.05f
            )
        }

        if (abs(input.sidestepDir) > 0.2f && s.stamina >= ActionType.SIDESTEP.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            val zDir = if (input.sidestepDir >= 0f) 1f else -1f
            // Bias inward if near Z boundary so player doesn't press against edge awkwardly
            val resolvedZDir = if ((zDir > 0f && s.z > arenaHalfDepth - 0.35f) || (zDir < 0f && s.z < -arenaHalfDepth + 0.35f)) -zDir else zDir
            onSfx(SfxType.SIDESTEP)
            emitVfx(CombatVfxType.DUST_PUFF, s.x, 0.04f, s.z, floatArrayOf(0.85f, 0.90f, 1.0f), 0.75f)
            return transitionAction(s, ActionType.SIDESTEP).copy(
                stamina = s.stamina - ActionType.SIDESTEP.staminaCost,
                invulnerableFrames = CombatFrameDataCatalog.SIDESTEP_INVULN_FRAMES,
                vx = 0f,
                vz = resolvedZDir * 0.17f
            )
        }

        if (input.dodgeTrigger && s.stamina >= ActionType.DODGE.staminaCost && s.isGrounded) {
            activeBuffer?.consume()
            val dir = if (abs(input.moveX) > 0.2f) sign(input.moveX) else -facing
            onSfx(SfxType.WHOOSH_LIGHT)
            emitVfx(CombatVfxType.DUST_PUFF, s.x, 0.04f, s.z, floatArrayOf(0.85f, 0.90f, 1.0f), 0.75f)
            return transitionAction(s, ActionType.DODGE).copy(
                stamina = s.stamina - ActionType.DODGE.staminaCost,
                invulnerableFrames = CombatFrameDataCatalog.DODGE_INVULN_FRAMES,
                vx = dir * 0.22f
            )
        }

        if (input.blockHeld && s.isGrounded) {
            val startF = if (s.action == ActionType.BLOCK) s.blockStartFrame else frameTick.toInt()
            return transitionAction(s, ActionType.BLOCK, resetFrame = s.action != ActionType.BLOCK).copy(
                blockStartFrame = startF,
                vx = 0f,
                vz = 0f
            )
        }

        if (input.jumpPressed && s.isGrounded) {
            activeBuffer?.consume()
            emitVfx(CombatVfxType.DUST_PUFF, s.x, 0.03f, s.z, floatArrayOf(0.8f, 0.85f, 0.95f), 0.65f)
            return transitionAction(s, ActionType.JUMP).copy(
                vy = 0.29f,
                vx = input.moveX * s.fighter.moveSpeed * 1.1f,
                isGrounded = false
            )
        }

        if (input.crouchHeld && s.isGrounded) {
            return transitionAction(s, ActionType.CROUCH, resetFrame = s.action != ActionType.CROUCH).copy(vx = 0f, vz = 0f)
        }

        val speedMult = (if (abs(input.moveX) > 0.82f && s.stamina > 5f) 1.45f else 1.0f) * activeMoveSpeedMultiplier()
        val moveVx = input.moveX * s.fighter.moveSpeed * speedMult
        val nx = (s.x + moveVx).coerceIn(-arenaHalfWidth, arenaHalfWidth)
        // Soft Z-lane realignment when moving
        val moveVz = if (abs(input.moveX) > 0.15f) (opp.z - s.z).coerceIn(-0.025f, 0.025f) else 0f
        val nz = (s.z + moveVz).coerceIn(-arenaHalfDepth, arenaHalfDepth)
        var ny = s.y + s.vy
        var nvy = s.vy + activeGravity()
        var grounded = s.isGrounded
        if (ny <= 0f) {
            if (!s.isGrounded && s.vy < -0.06f) {
                emitVfx(CombatVfxType.DUST_PUFF, nx, 0.04f, nz, stage.particleRgb, 0.8f)
            }
            ny = 0f; nvy = 0f; grounded = true
        }

        val nextAction = when {
            !grounded -> ActionType.JUMP
            abs(input.moveX) > 0.82f && sign(input.moveX) == facing -> ActionType.RUN
            abs(input.moveX) > 0.15f && sign(input.moveX) == facing -> ActionType.WALK_FORWARD
            abs(input.moveX) > 0.15f -> ActionType.WALK_BACKWARD
            else -> ActionType.IDLE
        }

        return transitionAction(s, nextAction, resetFrame = s.action != nextAction).copy(
            x = nx,
            y = ny,
            z = nz,
            vx = moveVx,
            vy = nvy,
            vz = moveVz,
            stamina = (s.stamina + passiveStaminaRegen).coerceAtMost(100f),
            isGrounded = grounded,
            airSpecialUsed = if (grounded) false else s.airSpecialUsed,
            juggleHits = if (grounded) 0 else s.juggleHits
        )
    }

    private fun startSpecial(s: FighterState, isP1: Boolean): FighterState {
        onSfx(SfxType.SPECIAL)
        if (isP1) p1SpecialsUsed++ else p2SpecialsUsed++
        return transitionAction(s, ActionType.SPECIAL).copy(
            stamina = s.stamina - ActionType.SPECIAL.staminaCost,
            hitConnectedThisAction = false,
            hitsLandedThisAction = 0,
            vx = 0f
        )
    }

    private fun startExSpecial(s: FighterState, facing: Float, isP1: Boolean): FighterState {
        onSfx(SfxType.EX_BURST)
        if (isP1) {
            p1SpecialsUsed++
            p1ExSpecialsUsed++
        } else {
            p2SpecialsUsed++
        }
        postFxPulse = 0.72f
        triggerScreenFlash(4, floatArrayOf(1.0f, 0.84f, 0.25f))
        triggerCallout("EX BURST!", isP1, frames = 38)
        emitVfx(CombatVfxType.SHOCKWAVE_RING, s.x, 1.0f, s.z, floatArrayOf(1.0f, 0.82f, 0.22f), 1.35f)
        return transitionAction(s, ActionType.EX_SPECIAL).copy(
            ultimateMeter = (s.ultimateMeter - CombatFrameDataCatalog.EX_SPECIAL_METER_COST).coerceAtLeast(0f),
            stamina = (s.stamina - ActionType.EX_SPECIAL.staminaCost).coerceAtLeast(0f),
            hitConnectedThisAction = false,
            hitsLandedThisAction = 0,
            invulnerableFrames = 8,
            auraPulse = 1.0f,
            vx = facing * 0.10f
        )
    }

    private fun startAirSpecial(s: FighterState, facing: Float, isP1: Boolean): FighterState {
        onSfx(SfxType.SPECIAL)
        if (isP1) p1SpecialsUsed++ else p2SpecialsUsed++
        val isProjectileUser = s.fighter.specialStyle == SpecialStyle.THUNDER_PALM_PROJECTILE ||
            s.fighter.specialStyle == SpecialStyle.PLASMA_FIST_BEAM
        val airVx = when {
            isProjectileUser -> -facing * 0.06f
            s.fighter.specialStyle == SpecialStyle.ENERGY_BLADE_LUNGE -> facing * 0.36f
            s.fighter.specialStyle == SpecialStyle.HYDRAULIC_OVERDRIVE -> facing * 0.24f
            else -> facing * 0.28f
        }
        val airVy = when {
            isProjectileUser -> 0.04f
            s.fighter.specialStyle == SpecialStyle.ENERGY_BLADE_LUNGE -> -0.04f
            s.fighter.specialStyle == SpecialStyle.HYDRAULIC_OVERDRIVE -> -0.19f
            else -> -0.11f
        }
        return transitionAction(s, ActionType.AIR_SPECIAL).copy(
            airSpecialUsed = true,
            hitConnectedThisAction = false,
            hitsLandedThisAction = 0,
            stamina = (s.stamina - ActionType.AIR_SPECIAL.staminaCost).coerceAtLeast(0f),
            vx = airVx,
            vy = airVy
        )
    }

    private fun startAetherBurst(s: FighterState, isP1: Boolean): FighterState {
        onSfx(SfxType.EX_BURST)
        postFxPulse = 0.85f
        cameraShake = 0.22f
        triggerScreenFlash(5, floatArrayOf(0.25f, 0.92f, 1.0f))
        triggerCallout("AETHER BURST!", isP1, frames = 40)
        emitVfx(CombatVfxType.SHOCKWAVE_RING, s.x, s.y + 1.05f, s.z, floatArrayOf(0.25f, 0.92f, 1.0f), 1.65f)
        return transitionAction(s, ActionType.AETHER_BURST).copy(
            ultimateMeter = (s.ultimateMeter - CombatFrameDataCatalog.AETHER_BURST_METER_COST).coerceAtLeast(0f),
            hitConnectedThisAction = false,
            hitsLandedThisAction = 0,
            invulnerableFrames = 14,
            auraPulse = 1.0f,
            vx = 0f,
            vy = 0.08f,
            vz = 0f,
            isGrounded = false
        )
    }

    private fun handleActionSideEffects(s: FighterState, opp: FighterState, isP1: Boolean): FighterState {
        if (s.action == ActionType.AIR_SPECIAL && s.actionFrame == ActionType.AIR_SPECIAL.startupFrames) {
            val isProjectileUser = s.fighter.specialStyle == SpecialStyle.THUNDER_PALM_PROJECTILE ||
                s.fighter.specialStyle == SpecialStyle.PLASMA_FIST_BEAM
            if (isProjectileUser) {
                projectiles.add(
                    ProjectileState(
                        id = nextProjectileId++,
                        ownerIsP1 = isP1,
                        x = s.x + s.facing * 0.65f,
                        y = s.y + 0.95f,
                        z = s.z,
                        vx = s.facing * 0.24f,
                        vy = -0.09f,
                        radius = 0.26f,
                        damage = s.fighter.specialDamage * CombatFrameDataCatalog.AIR_SPECIAL_PROJ_MULT,
                        colorRgb = s.fighter.energyRgb,
                        isBeam = s.fighter.specialStyle == SpecialStyle.PLASMA_FIST_BEAM,
                        maxLifeFrames = 42
                    )
                )
            }
            return s
        }

        val isSpecialTrigger = s.action == ActionType.SPECIAL && s.actionFrame == ActionType.SPECIAL.startupFrames
        val isExTrigger = s.action == ActionType.EX_SPECIAL && s.actionFrame == ActionType.EX_SPECIAL.startupFrames
        if (isSpecialTrigger || isExTrigger) {
            val isEx = isExTrigger
            val speedBoost = if (isEx) 1.38f else 1.0f
            val dmgMult = if (isEx) CombatFrameDataCatalog.EX_SPECIAL_DAMAGE_MULT else 1.0f
            val radiusBoost = if (isEx) 1.40f else 1.0f
            when (s.fighter.specialStyle) {
                SpecialStyle.THUNDER_PALM_PROJECTILE -> {
                    projectiles.add(
                        ProjectileState(
                            id = nextProjectileId++,
                            ownerIsP1 = isP1,
                            x = s.x + s.facing * 0.7f,
                            y = s.y + 1.15f,
                            z = s.z,
                            vx = s.facing * 0.24f * speedBoost,
                            vy = 0f,
                            radius = 0.28f * radiusBoost,
                            damage = s.fighter.specialDamage * dmgMult,
                            colorRgb = if (isEx) floatArrayOf(1f, 0.86f, 0.28f) else s.fighter.energyRgb,
                            isBeam = false,
                            isEx = isEx
                        )
                    )
                    return s.copy(vx = s.facing * 0.12f)
                }
                SpecialStyle.PLASMA_FIST_BEAM -> {
                    projectiles.add(
                        ProjectileState(
                            id = nextProjectileId++,
                            ownerIsP1 = isP1,
                            x = s.x + s.facing * 0.9f,
                            y = s.y + 1.18f,
                            z = s.z,
                            vx = s.facing * 0.30f * speedBoost,
                            vy = 0f,
                            radius = 0.32f * radiusBoost,
                            damage = s.fighter.specialDamage * dmgMult,
                            colorRgb = if (isEx) floatArrayOf(1f, 0.86f, 0.28f) else s.fighter.energyRgb,
                            isBeam = true,
                            isEx = isEx,
                            maxLifeFrames = if (isEx) 46 else 38
                        )
                    )
                }
                SpecialStyle.SHADOW_STEP_TELEPORT -> {
                    val targetX = (opp.x + opp.facing * -1.15f).coerceIn(-arenaHalfWidth, arenaHalfWidth)
                    onSpark(HitSparkEvent(nextSparkId++, s.x, 1.1f, s.z, s.fighter.energyRgb, 1.0f))
                    onSpark(HitSparkEvent(nextSparkId++, targetX, 1.1f, opp.z, s.fighter.energyRgb, 1.3f))
                    val newFacing = if (opp.x >= targetX) 1f else -1f
                    return s.copy(x = targetX, z = opp.z, facing = newFacing, vx = newFacing * 0.12f)
                }
                SpecialStyle.KNEE_STRIKE_RUSH, SpecialStyle.SPINNING_KICK_BARRAGE -> {
                    return s.copy(vx = s.facing * (if (isEx) 0.32f else 0.26f), vz = (opp.z - s.z).coerceIn(-0.08f, 0.08f))
                }
                SpecialStyle.GROUND_SLAM_AOE -> {
                    cameraShake = if (isEx) 0.28f else 0.20f
                    onSpark(HitSparkEvent(nextSparkId++, s.x, 0.15f, s.z, s.fighter.energyRgb, 1.6f))
                    emitVfx(CombatVfxType.FLOOR_CRACK, s.x + s.facing * 0.5f, 0.02f, s.z, s.fighter.energyRgb, if (isEx) 1.5f else 1.15f)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, s.x + s.facing * 0.4f, 0.15f, s.z, s.fighter.energyRgb, if (isEx) 1.6f else 1.2f)
                    return s.copy(vx = s.facing * 0.14f)
                }
                SpecialStyle.HAYMAKER_ARMOR_BREAK, SpecialStyle.GUILLOTINE_CHOKE_GRAB -> {
                    return s.copy(vx = s.facing * (if (isEx) 0.26f else 0.20f))
                }
                SpecialStyle.ENERGY_BLADE_LUNGE -> {
                    val bladeRgb = if (isEx) floatArrayOf(1f, 0.86f, 0.28f) else s.fighter.energyRgb
                    onSpark(HitSparkEvent(nextSparkId++, s.x + s.facing * 0.45f, s.y + 1.15f, s.z, bladeRgb, if (isEx) 1.55f else 1.2f))
                    return s.copy(
                        vx = s.facing * (if (isEx) 0.38f else 0.31f),
                        vz = (opp.z - s.z).coerceIn(-0.08f, 0.08f)
                    )
                }
                SpecialStyle.HYDRAULIC_OVERDRIVE -> {
                    val surgeRgb = if (isEx) floatArrayOf(1f, 0.82f, 0.24f) else s.fighter.energyRgb
                    cameraShake = if (isEx) 0.26f else 0.18f
                    onSpark(HitSparkEvent(nextSparkId++, s.x + s.facing * 0.35f, s.y + 1.05f, s.z, surgeRgb, if (isEx) 1.7f else 1.35f))
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, s.x + s.facing * 0.3f, s.y + 1.05f, s.z, surgeRgb, if (isEx) 1.5f else 1.15f)
                    if (s.isGrounded) {
                        emitVfx(CombatVfxType.FLOOR_CRACK, s.x + s.facing * 0.45f, 0.02f, s.z, surgeRgb, if (isEx) 1.35f else 1.0f)
                    }
                    return s.copy(vx = s.facing * (if (isEx) 0.29f else 0.23f))
                }
            }
        }
        return s
    }

    private fun resolveBodyPushback() {
        val minDist = 0.72f
        val dx = p2.x - p1.x
        val dz = abs(p2.z - p1.z)
        if (abs(dx) < minDist && abs(p1.y - p2.y) < 1.1f && dz < 0.68f) {
            val push = (minDist - abs(dx)) * 0.5f
            val dir = if (dx >= 0f) 1f else -1f
            p1 = p1.copy(x = (p1.x - dir * push).coerceIn(-arenaHalfWidth, arenaHalfWidth))
            p2 = p2.copy(x = (p2.x + dir * push).coerceIn(-arenaHalfWidth, arenaHalfWidth))
        }
    }

    private fun resolveCombatHits() {
        if (tryResolveThrowTech()) return
        // Super-Armor Clash when two armored fighters collide within strike reach
        if (p1.superArmorActive && p2.superArmorActive && abs(p1.x - p2.x) <= 2.25f) {
            val dir = if (p2.x >= p1.x) 1f else -1f
            val midX = (p1.x + p2.x) * 0.5f
            p1 = p1.copy(vx = -dir * 0.28f, superArmorActive = false, ultimateMeter = (p1.ultimateMeter + 12f).coerceAtMost(100f))
            p2 = p2.copy(vx = dir * 0.28f, superArmorActive = false, ultimateMeter = (p2.ultimateMeter + 12f).coerceAtMost(100f))
            armorClashFlashFrames = 20
            hitStopFrames = 6
            cameraShake = maxOf(cameraShake, 0.22f)
            postFxPulse = 0.72f
            triggerScreenFlash(4, floatArrayOf(1f, 0.86f, 0.35f))
            onSfx(SfxType.ARMOR_CLASH)
            emitVfx(CombatVfxType.SHOCKWAVE_RING, midX, 1.15f, 0f, floatArrayOf(1f, 0.86f, 0.35f), 1.8f)
            triggerCallout("ARMOR CLASH!", true, frames = 38)
            return
        }
        checkMeleeHit(attackerIsP1 = true)
        checkMeleeHit(attackerIsP1 = false)
    }

    private fun tryResolveThrowTech(): Boolean {
        if (p1.action != ActionType.GRAB || p2.action != ActionType.GRAB) return false
        if (p1.hitsLandedThisAction > 0 || p2.hitsLandedThisAction > 0) return false
        if (p1.invulnerableFrames > 0 || p2.invulnerableFrames > 0) return false

        val grabEnd = ActionType.GRAB.startupFrames + ActionType.GRAB.activeFrames
        val p1Active = p1.actionFrame in ActionType.GRAB.startupFrames until grabEnd
        val p2Active = p2.actionFrame in ActionType.GRAB.startupFrames until grabEnd
        val p1InWindow = p1.actionFrame in 0 until grabEnd
        val p2InWindow = p2.actionFrame in 0 until grabEnd
        if (!(p1Active && p2InWindow) && !(p2Active && p1InWindow)) return false

        val dist = abs(p2.x - p1.x)
        val zDist = abs(p2.z - p1.z)
        val depthTol = depthToleranceFor(ActionType.GRAB, p1.fighter.specialStyle)
        val facingEachOther = (sign(p2.x - p1.x) == p1.facing || dist < 0.45f) &&
            (sign(p1.x - p2.x) == p2.facing || dist < 0.45f)
        if (!facingEachOther || dist > 1.55f || zDist > depthTol || abs(p2.y - p1.y) >= 1.0f) return false

        val dir = if (p2.x >= p1.x) 1f else -1f
        p1 = transitionAction(p1, ActionType.BLOCKSTUN, forceReset = true).copy(
            vx = -dir * 0.22f,
            vz = 0f,
            invulnerableFrames = 8,
            hitConnectedThisAction = false,
            hitsLandedThisAction = 0
        )
        p2 = transitionAction(p2, ActionType.BLOCKSTUN, forceReset = true).copy(
            vx = dir * 0.22f,
            vz = 0f,
            invulnerableFrames = 8,
            hitConnectedThisAction = false,
            hitsLandedThisAction = 0
        )
        hitStopFrames = 4
        cameraShake = 0.14f
        postFxPulse = 0.35f
        triggerScreenFlash(3, floatArrayOf(0.75f, 0.95f, 1.0f))
        triggerCallout("TECH!", true, frames = 36)
        onSfx(SfxType.CLASH)
        val midX = (p1.x + p2.x) * 0.5f
        val midY = (p1.y + p2.y) * 0.5f + 1.15f
        val midZ = (p1.z + p2.z) * 0.5f
        onSpark(HitSparkEvent(nextSparkId++, midX, midY, midZ, floatArrayOf(0.55f, 0.95f, 1.0f), 1.5f, isBlock = true))
        emitVfx(CombatVfxType.SHOCKWAVE_RING, midX, midY, midZ, floatArrayOf(0.55f, 0.95f, 1.0f), 1.15f)
        emitVfx(CombatVfxType.FLOATING_TEXT, midX, midY + 0.65f, midZ, floatArrayOf(0.55f, 0.95f, 1.0f), 1.15f, "TECH!")
        return true
    }

    private fun hitIntervalsFor(atk: FighterState): Array<IntRange> =
        CombatHitGeometry.hitIntervalsFor(atk)

    private fun reachBonusFor(action: ActionType, style: SpecialStyle): Float =
        CombatHitGeometry.reachBonusFor(action, style)

    private fun depthToleranceFor(action: ActionType, style: SpecialStyle): Float =
        CombatHitGeometry.depthToleranceFor(action, style)

    private fun computeHurtbox(f: FighterState, isP1: Boolean): CombatBox =
        CombatHitGeometry.computeHurtbox(f, isP1)

    private fun computeAttackBox(atk: FighterState, isP1: Boolean): CombatBox? =
        CombatHitGeometry.computeAttackBox(atk, isP1)

    private fun guardDrainFor(action: ActionType, style: SpecialStyle): Float =
        CombatHitGeometry.guardDrainFor(action, style)

    private fun checkMeleeHit(attackerIsP1: Boolean) {
        val atk = if (attackerIsP1) p1 else p2
        val def = if (attackerIsP1) p2 else p1

        if (!atk.action.isAttack) return

        if ((atk.action == ActionType.SPECIAL || atk.action == ActionType.EX_SPECIAL || atk.action == ActionType.AIR_SPECIAL) &&
            (atk.fighter.specialStyle == SpecialStyle.THUNDER_PALM_PROJECTILE ||
                atk.fighter.specialStyle == SpecialStyle.PLASMA_FIST_BEAM)
        ) return

        val intervals = hitIntervalsFor(atk)
        if (atk.hitsLandedThisAction >= intervals.size) return
        val currentInterval = intervals[atk.hitsLandedThisAction]
        if (atk.actionFrame !in currentInterval) return

        val reach = atk.fighter.attackReach + reachBonusFor(atk.action, atk.fighter.specialStyle)
        val dist = abs(def.x - atk.x)
        val zDist = abs(def.z - atk.z)
        val facingToward = sign(def.x - atk.x) == atk.facing || dist < 0.45f || atk.action == ActionType.AETHER_BURST
        val isAirAtk = atk.action == ActionType.AIR_LIGHT || atk.action == ActionType.AIR_HEAVY || atk.action == ActionType.AIR_SPECIAL
        val atkMinY = if (isAirAtk) atk.y + 0.02f else atk.y
        val atkMaxY = atk.y + 1.85f
        val defMaxY = def.y + 1.82f * def.fighter.bodyScale[1]
        val verticalOverlap = atkMinY <= defMaxY && atkMaxY >= def.y
        val depthOverlap = zDist <= depthToleranceFor(atk.action, atk.fighter.specialStyle)

        if (!facingToward || dist > reach || !verticalOverlap || !depthOverlap || def.invulnerableFrames > 0) return

        val isGrab = atk.action == ActionType.GRAB ||
            ((atk.action == ActionType.SPECIAL || atk.action == ActionType.EX_SPECIAL) &&
                atk.fighter.specialStyle == SpecialStyle.GUILLOTINE_CHOKE_GRAB)
        val isArmorBreak = atk.action == ActionType.ULTIMATE ||
            atk.action == ActionType.EX_SPECIAL ||
            (atk.action == ActionType.SPECIAL && (atk.fighter.specialStyle == SpecialStyle.HAYMAKER_ARMOR_BREAK ||
                atk.fighter.specialStyle == SpecialStyle.HYDRAULIC_OVERDRIVE))

        val multiHitDivisor = intervals.size.toFloat()
        val baseDmg = when (atk.action) {
            ActionType.LIGHT_1, ActionType.AIR_LIGHT -> atk.fighter.lightDamage
            ActionType.LIGHT_2 -> atk.fighter.lightDamage * 1.15f
            ActionType.LIGHT_3 -> atk.fighter.lightDamage * 1.45f
            ActionType.HEAVY -> atk.fighter.heavyDamage
            ActionType.AIR_HEAVY -> atk.fighter.heavyDamage * CombatFrameDataCatalog.AIR_HEAVY_MULT
            ActionType.LOW_SWEEP -> atk.fighter.lightDamage * CombatFrameDataCatalog.LOW_SWEEP_MULT
            ActionType.ANTI_AIR_LAUNCHER -> atk.fighter.heavyDamage * CombatFrameDataCatalog.ANTI_AIR_HEAVY_MULT
            ActionType.AIR_SPECIAL -> atk.fighter.specialDamage * CombatFrameDataCatalog.AIR_SPECIAL_MELEE_MULT
            ActionType.SPECIAL -> atk.fighter.specialDamage / multiHitDivisor
            ActionType.EX_SPECIAL -> (atk.fighter.specialDamage * CombatFrameDataCatalog.EX_SPECIAL_DAMAGE_MULT) / multiHitDivisor
            ActionType.GRAB -> CombatFrameDataCatalog.GRAB_FLAT_DAMAGE
            ActionType.AETHER_BURST -> 30f
            ActionType.ULTIMATE -> atk.fighter.ultimateDamage
            else -> 35f
        }

        val defCrouchBlocking = if (attackerIsP1) p2CrouchBlocking else p1CrouchBlocking
        val lowBypassedHighBlock = atk.action == ActionType.LOW_SWEEP && !defCrouchBlocking
        val defBlocking = def.action == ActionType.BLOCK &&
            !isGrab &&
            !lowBypassedHighBlock &&
            !(isArmorBreak && def.guardMeter < 35f)

        var newAtk = atk.copy(
            hitConnectedThisAction = true,
            hitsLandedThisAction = atk.hitsLandedThisAction + 1
        )
        var newDef = def
        val hitX = (atk.x + def.x) * 0.5f
        val hitZ = (atk.z + def.z) * 0.5f

        if (defBlocking) {
            val isPerfect = (frameTick.toInt() - def.blockStartFrame) <= 7
            val chipDmg = if (isPerfect) 0f else baseDmg * 0.16f
            val staminaDrain = if (isPerfect) 0f else 14f
            val gDrain = if (isPerfect) 0f else guardDrainFor(atk.action, atk.fighter.specialStyle)
            val nextGuard = if (isPerfect) (newDef.guardMeter + 18f).coerceAtMost(100f) else (newDef.guardMeter - gDrain).coerceAtLeast(0f)
            val isGuardBroken = !isPerfect && nextGuard <= 0f

            val defNextAction = if (isGuardBroken) ActionType.GUARD_BREAK else ActionType.BLOCKSTUN

            newDef = transitionAction(newDef, defNextAction, forceReset = true).copy(
                health = (newDef.health - chipDmg).coerceAtLeast(1f),
                stamina = (newDef.stamina - staminaDrain).coerceAtLeast(0f),
                guardMeter = nextGuard,
                guardCooldownFrames = if (isGuardBroken) 72 else 48,
                vx = atk.facing * if (isGuardBroken) 0.14f else 0.08f,
                perfectBlockFlashFrames = if (isPerfect) 12 else 0,
                ultimateMeter = (newDef.ultimateMeter + if (isPerfect) 16f else 6f).coerceAtMost(100f)
            )
            if (isGuardBroken) {
                hitStopFrames = 5
                cameraShake = 0.24f
                postFxPulse = 0.78f
                triggerScreenFlash(5, floatArrayOf(1f, 0.78f, 0.10f))
                triggerCameraCue(CameraCueType.GUARD_BREAK, 44, newDef.x)
                announcementText = "GUARD BREAK!"
                transientBannerFrames = 45
                triggerCallout("GUARD BREAK!", attackerIsP1, 45)
                onSfx(SfxType.HIT_HEAVY)
                onAnnounce("Guard Break!")
                onSpark(HitSparkEvent(nextSparkId++, hitX, 1.2f, hitZ, floatArrayOf(1f, 0.78f, 0.10f), 1.8f))
                emitVfx(CombatVfxType.SHOCKWAVE_RING, hitX, 1.1f, hitZ, floatArrayOf(1f, 0.78f, 0.10f), 1.45f)
            } else if (isPerfect) {
                val reflected = baseDmg * 0.18f
                newAtk = newAtk.copy(health = (newAtk.health - reflected).coerceAtLeast(1f))
                newDef = newDef.copy(ultimateMeter = (newDef.ultimateMeter + 12f).coerceAtMost(100f))
                hitStopFrames = 5
                parryCounterActiveFrames = 36
                parryCounterIsP1 = !attackerIsP1
                lastFrameAdvantage = 12
                crowdExcitement = (crowdExcitement + 0.28f).coerceAtMost(1.0f)
                triggerScreenFlash(5, floatArrayOf(1f, 0.88f, 0.25f))
                triggerCallout("PARRY COUNTER!", !attackerIsP1, 38)
                onSfx(SfxType.PERFECT_BLOCK)
                onAnnounce("Parry!")
                onSpark(HitSparkEvent(nextSparkId++, hitX, 1.18f, hitZ, floatArrayOf(1f, 0.88f, 0.25f), 1.65f, isBlock = true, isPerfectBlock = true))
                emitVfx(CombatVfxType.SHOCKWAVE_RING, hitX, 1.15f, hitZ, floatArrayOf(1f, 0.88f, 0.25f), 1.25f)
                emitVfx(CombatVfxType.FLOATING_TEXT, hitX, def.y + 1.95f, hitZ, floatArrayOf(1f, 0.90f, 0.28f), 1.2f, "PARRY +12 MTR")
                if (!attackerIsP1) {
                    p1PerfectBlocks++
                    parryTimingTicks = 28
                    if (mode == GameMode.TRAINING && (trainingDummyPreset == TrainingDummyPreset.DRILL_PARRY || trainingDummyPreset == TrainingDummyPreset.DRILL_DEFENSE)) {
                        val nextLanded = drillScorecard.landed + 1
                        val nextStreak = drillScorecard.streak + 1
                        drillScorecard = drillScorecard.copy(
                            landed = nextLanded,
                            streak = nextStreak,
                            bestStreak = maxOf(drillScorecard.bestStreak, nextStreak),
                            lastSuccessFrames = 32
                        )
                    }
                }
            } else {
                onSfx(SfxType.BLOCK)
                onSpark(HitSparkEvent(nextSparkId++, hitX, 1.15f, hitZ, floatArrayOf(0.8f, 0.9f, 1f), 0.7f, isBlock = true))
                if (!attackerIsP1 && mode == GameMode.TRAINING && trainingDummyPreset == TrainingDummyPreset.DRILL_DEFENSE) {
                    val nextLanded = drillScorecard.landed + 1
                    val nextStreak = drillScorecard.streak + 1
                    drillScorecard = drillScorecard.copy(
                        landed = nextLanded,
                        streak = nextStreak,
                        bestStreak = maxOf(drillScorecard.bestStreak, nextStreak),
                        lastSuccessFrames = 26
                    )
                }
            }
            if (!attackerIsP1) p1BlocksSucceeded++ else p2BlocksSucceeded++

            if (attackerIsP1) {
                val remainingAtkFrames = (atk.action.totalFrames - atk.actionFrame).coerceAtLeast(0)
                val targetStun = if (isGuardBroken) ActionType.GUARD_BREAK.activeFrames else ActionType.BLOCKSTUN.activeFrames
                lastFrameAdvantage = targetStun - remainingAtkFrames
                lastHitDamage = chipDmg
            }
        } else {
            val isCounterHit = def.action.isAttack &&
                def.actionFrame < (def.action.startupFrames + def.action.activeFrames)
            val newCombo = newAtk.comboCount + 1
            val comboScale = (1f - (newCombo - 1) * 0.08f).coerceAtLeast(0.55f)
            val bonusBreak = if (def.action == ActionType.GUARD_BREAK) 1.25f else 1f
            val counterMult = if (isCounterHit) 1.20f else 1.0f
            val finalDmg = baseDmg * comboScale * bonusBreak * counterMult * activeDamageMultiplier()

            var swapDefX = newDef.x
            var swapDefZ = newDef.z
            if (isGrab) {
                swapDefX = (atk.x - atk.facing * 1.1f).coerceIn(-arenaHalfWidth, arenaHalfWidth)
                swapDefZ = atk.z
                triggerCameraCue(CameraCueType.GRAB_THROW, 38, (atk.x + swapDefX) * 0.5f)
            }

            val isLastHitOfMulti = newAtk.hitsLandedThisAction >= intervals.size
            val knockback = when (atk.action) {
                ActionType.AETHER_BURST -> (if (def.x >= atk.x) 1f else -1f) * 0.36f
                ActionType.ULTIMATE, ActionType.HEAVY, ActionType.EX_SPECIAL -> atk.facing * 0.30f
                ActionType.AIR_HEAVY, ActionType.AIR_SPECIAL -> atk.facing * 0.24f
                ActionType.SPECIAL -> when {
                    atk.fighter.specialStyle == SpecialStyle.HYDRAULIC_OVERDRIVE -> atk.facing * 0.34f
                    isLastHitOfMulti -> atk.facing * 0.28f
                    else -> atk.facing * 0.08f
                }
                ActionType.ANTI_AIR_LAUNCHER -> atk.facing * 0.10f
                else -> atk.facing * 0.09f
            }

            val isAirborneTarget = !newDef.isGrounded || newDef.y > 0.08f
            val nextJuggle = if (isAirborneTarget) newDef.juggleHits + 1 else 0
            val juggleLift = (0.17f - nextJuggle * 0.022f).coerceAtLeast(0.05f)

            val launchVy = when {
                atk.action == ActionType.ULTIMATE || atk.action == ActionType.AETHER_BURST -> 0.16f
                atk.action == ActionType.ANTI_AIR_LAUNCHER -> 0.25f
                isCounterHit && atk.action == ActionType.HEAVY -> 0.14f
                isAirborneTarget && (atk.action == ActionType.AIR_LIGHT || atk.action == ActionType.AIR_HEAVY || atk.action == ActionType.AIR_SPECIAL) -> juggleLift
                else -> newDef.vy
            }

            val hitResultAction = when {
                atk.action == ActionType.ULTIMATE ||
                    atk.action == ActionType.AETHER_BURST ||
                    atk.action == ActionType.LIGHT_3 ||
                    atk.action == ActionType.LOW_SWEEP ||
                    (atk.action == ActionType.AIR_SPECIAL && nextJuggle >= 3) -> ActionType.KNOCKDOWN
                else -> ActionType.HITSTUN
            }

            val recoilDir = if (atk.action == ActionType.LOW_SWEEP) 0.32f else -0.34f
            newDef = transitionAction(newDef, hitResultAction, forceReset = true).copy(
                x = swapDefX,
                z = swapDefZ,
                health = (newDef.health - finalDmg).coerceAtLeast(0f),
                vx = knockback,
                vy = launchVy,
                isGrounded = launchVy <= 0f && newDef.isGrounded,
                juggleHits = nextJuggle,
                counterHitFrames = if (isCounterHit) 14 else newDef.counterHitFrames,
                recoilPitch = recoilDir,
                ultimateMeter = (newDef.ultimateMeter + 9f).coerceAtMost(100f)
            )
            newAtk = newAtk.copy(
                comboCount = newCombo,
                comboDamage = if (newCombo == 1) finalDmg else newAtk.comboDamage + finalDmg,
                comboResetTimer = 55,
                ultimateMeter = (newAtk.ultimateMeter + if (atk.action == ActionType.ULTIMATE || atk.action == ActionType.EX_SPECIAL || atk.action == ActionType.AETHER_BURST) 0f else 14f).coerceAtMost(100f),
                auraPulse = 0.85f
            )

            val counterStopBonus = if (isCounterHit) 3 else 0
            when (atk.action) {
                ActionType.ULTIMATE -> {
                    hitStopFrames = 4 + counterStopBonus
                    cameraShake = 0.26f
                    postFxPulse = 0.85f
                    triggerScreenFlash(5, atk.fighter.energyRgb)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, hitX, def.y + 1.1f, hitZ, atk.fighter.energyRgb, 1.7f)
                    emitVfx(CombatVfxType.FLOOR_CRACK, def.x, 0.02f, def.z, atk.fighter.energyRgb, 1.4f)
                }
                ActionType.AETHER_BURST -> {
                    hitStopFrames = 4
                    cameraShake = 0.22f
                    postFxPulse = 0.72f
                    triggerScreenFlash(4, floatArrayOf(0.25f, 0.92f, 1.0f))
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, hitX, def.y + 1.1f, hitZ, floatArrayOf(0.25f, 0.92f, 1.0f), 1.5f)
                }
                ActionType.EX_SPECIAL, ActionType.SPECIAL, ActionType.AIR_SPECIAL -> {
                    hitStopFrames = (if (isLastHitOfMulti) 4 else 2) + counterStopBonus
                    cameraShake = if (atk.action == ActionType.EX_SPECIAL) 0.20f else 0.16f
                    if (atk.action == ActionType.EX_SPECIAL) postFxPulse = 0.60f
                    triggerScreenFlash(4, atk.fighter.energyRgb)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, hitX, def.y + 1.1f, hitZ, atk.fighter.energyRgb, 1.15f)
                    if (atk.fighter.specialStyle == SpecialStyle.HYDRAULIC_OVERDRIVE && isLastHitOfMulti) {
                        emitVfx(CombatVfxType.FLOOR_CRACK, def.x, 0.02f, def.z, atk.fighter.energyRgb, 1.25f)
                    }
                }
                ActionType.HEAVY, ActionType.AIR_HEAVY, ActionType.ANTI_AIR_LAUNCHER -> {
                    hitStopFrames = 3 + counterStopBonus
                    cameraShake = 0.14f
                    triggerScreenFlash(3, atk.fighter.energyRgb)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, hitX, def.y + 1.05f, hitZ, atk.fighter.energyRgb, 0.95f)
                }
                else -> {
                    hitStopFrames = counterStopBonus
                    cameraShake = 0.05f
                }
            }

            if (hitResultAction == ActionType.KNOCKDOWN) {
                emitVfx(CombatVfxType.FLOOR_CRACK, def.x, 0.02f, def.z, atk.fighter.energyRgb, 1.05f)
            }

            if (isCounterHit) {
                triggerCallout("COUNTER!", attackerIsP1, 38)
                onSfx(SfxType.COUNTER_HIT)
                emitVfx(
                    CombatVfxType.FLOATING_TEXT,
                    hitX,
                    def.y + 2.0f,
                    hitZ,
                    floatArrayOf(1f, 0.84f, 0.18f),
                    1.25f,
                    "COUNTER -${finalDmg.toInt()}"
                )
                if (attackerIsP1) p1CounterHits++
            } else {
                onSfx(
                    when (atk.action) {
                        ActionType.HEAVY, ActionType.AIR_HEAVY, ActionType.SPECIAL, ActionType.EX_SPECIAL,
                        ActionType.AIR_SPECIAL, ActionType.ULTIMATE, ActionType.LIGHT_3, ActionType.LOW_SWEEP,
                        ActionType.ANTI_AIR_LAUNCHER -> SfxType.HIT_HEAVY
                        else -> SfxType.HIT_LIGHT
                    }
                )
                emitVfx(
                    CombatVfxType.FLOATING_TEXT,
                    hitX,
                    def.y + 1.85f,
                    hitZ,
                    if (atk.action == ActionType.EX_SPECIAL) floatArrayOf(1f, 0.84f, 0.25f) else atk.fighter.energyRgb,
                    1.0f,
                    "-${finalDmg.toInt()}"
                )
            }

            onSpark(
                HitSparkEvent(
                    id = nextSparkId++,
                    x = hitX,
                    y = def.y + 1.15f,
                    z = hitZ,
                    colorRgb = atk.fighter.energyRgb,
                    intensity = if (atk.action == ActionType.ULTIMATE || isCounterHit) 2.0f else 1.1f
                )
            )

            if (attackerIsP1) {
                p1DamageDealt += finalDmg
                if (newCombo > p1MaxCombo) p1MaxCombo = newCombo
                if (mode == GameMode.TRAINING) {
                    val prevStep = trialTracker.buildState(mode)?.completedSteps ?: 0
                    trialTracker.onAttackConnected(atk.action)
                    val deltaF = atk.actionFrame - (atk.action.startupFrames + (atk.action.activeFrames / 2))
                    val grade = when {
                        abs(deltaF) <= 2 -> com.example.model.TrialTimingGrade.PERFECT
                        deltaF < 0 -> com.example.model.TrialTimingGrade.EARLY
                        else -> com.example.model.TrialTimingGrade.LATE
                    }
                    trialTimingFeedback = com.example.model.TrialTimingFeedback(
                        grade = grade,
                        deltaFrames = deltaF,
                        stepIndex = prevStep,
                        remainingFrames = 36
                    )
                    val scoredAntiAir = trainingDummyPreset == TrainingDummyPreset.DRILL_ANTI_AIR && isAirborneTarget
                    val scoredWhiff = trainingDummyPreset == TrainingDummyPreset.DRILL_WHIFF_PUNISH && def.action.isAttack &&
                        def.actionFrame >= (def.action.startupFrames + def.action.activeFrames)
                    if (scoredAntiAir || scoredWhiff) {
                        val nextLanded = drillScorecard.landed + 1
                        val nextStreak = drillScorecard.streak + 1
                        drillScorecard = drillScorecard.copy(
                            landed = nextLanded,
                            streak = nextStreak,
                            bestStreak = maxOf(drillScorecard.bestStreak, nextStreak),
                            lastSuccessFrames = 30
                        )
                    }
                }
                val remainingAtkFrames = (atk.action.totalFrames - atk.actionFrame).coerceAtLeast(0)
                val targetStun = if (hitResultAction == ActionType.KNOCKDOWN) ActionType.KNOCKDOWN.activeFrames else ActionType.HITSTUN.activeFrames
                lastFrameAdvantage = targetStun - remainingAtkFrames
                lastHitDamage = finalDmg
                lastComboScalingPct = (comboScale * 100f).toInt().coerceIn(10, 100)
                when (atk.action) {
                    ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.LIGHT_3, ActionType.LOW_SWEEP, ActionType.AIR_LIGHT -> p1LightHits++
                    ActionType.HEAVY, ActionType.AIR_HEAVY, ActionType.ANTI_AIR_LAUNCHER -> p1HeavyHits++
                    ActionType.SPECIAL, ActionType.EX_SPECIAL, ActionType.AIR_SPECIAL -> if (newAtk.hitsLandedThisAction == 1) p1SpecialsHit++
                    ActionType.GRAB -> p1GrabsLanded++
                    else -> {}
                }
            } else {
                if (mode == GameMode.TRAINING &&
                    (trainingDummyPreset == TrainingDummyPreset.DRILL_DEFENSE || trainingDummyPreset == TrainingDummyPreset.DRILL_PARRY) &&
                    drillScorecard.streak > 0
                ) {
                    drillScorecard = drillScorecard.copy(streak = 0)
                }
                p2DamageDealt += finalDmg
                when (atk.action) {
                    ActionType.LIGHT_1, ActionType.LIGHT_2, ActionType.LIGHT_3, ActionType.LOW_SWEEP, ActionType.AIR_LIGHT -> p2LightHits++
                    ActionType.HEAVY, ActionType.AIR_HEAVY, ActionType.ANTI_AIR_LAUNCHER -> p2HeavyHits++
                    ActionType.SPECIAL, ActionType.EX_SPECIAL, ActionType.AIR_SPECIAL -> if (newAtk.hitsLandedThisAction == 1) p2SpecialsHit++
                    else -> {}
                }
            }
        }

        if (attackerIsP1) {
            p1 = newAtk; p2 = newDef
        } else {
            p2 = newAtk; p1 = newDef
        }
    }

    private fun triggerScreenFlash(frames: Int, rgb: FloatArray) {
        screenFlashFrames = frames
        screenFlashColorRgb = rgb
    }

    private fun updateProjectiles() {
        // Projectile-vs-Projectile Clashes (EX/beam beats standard; equal tier mutual burst)
        if (projectiles.size >= 2) {
            val toRemove = HashSet<Int>()
            for (i in 0 until projectiles.size) {
                val a = projectiles[i]
                if (a.id in toRemove) continue
                for (j in i + 1 until projectiles.size) {
                    val b = projectiles[j]
                    if (b.id in toRemove || a.ownerIsP1 == b.ownerIsP1) continue
                    if (abs(a.x - b.x) < (a.radius + b.radius + 0.24f) &&
                        abs(a.y - b.y) < 0.72f &&
                        abs(a.z - b.z) < 0.75f
                    ) {
                        val rankA = (if (a.isEx) 2 else 0) + (if (a.isBeam) 1 else 0)
                        val rankB = (if (b.isEx) 2 else 0) + (if (b.isBeam) 1 else 0)
                        val cx = (a.x + b.x) * 0.5f
                        val cy = (a.y + b.y) * 0.5f
                        val cz = (a.z + b.z) * 0.5f
                        if (rankA == rankB) {
                            toRemove.add(a.id)
                            toRemove.add(b.id)
                            hitStopFrames = 4
                            cameraShake = 0.20f
                            postFxPulse = 0.65f
                            triggerScreenFlash(4, floatArrayOf(1f, 0.92f, 0.45f))
                            triggerCallout("CLASH!", true, 40)
                            onSfx(SfxType.CLASH)
                            onSpark(HitSparkEvent(nextSparkId++, cx, cy, cz, floatArrayOf(1f, 0.92f, 0.45f), 1.85f))
                            emitVfx(CombatVfxType.SHOCKWAVE_RING, cx, cy, cz, floatArrayOf(1f, 0.92f, 0.45f), 1.45f)
                            emitVfx(CombatVfxType.FLOATING_TEXT, cx, cy + 0.65f, cz, floatArrayOf(1f, 0.92f, 0.45f), 1.25f, "CLASH!")
                        } else {
                            val winnerIsA = rankA > rankB
                            toRemove.add(if (winnerIsA) b.id else a.id)
                            hitStopFrames = 2
                            cameraShake = 0.10f
                            triggerCallout("EX PIERCE!", if (winnerIsA) a.ownerIsP1 else b.ownerIsP1, 30)
                            onSfx(SfxType.CLASH)
                            onSpark(HitSparkEvent(nextSparkId++, cx, cy, cz, floatArrayOf(1f, 0.85f, 0.25f), 1.35f))
                            emitVfx(CombatVfxType.SHOCKWAVE_RING, cx, cy, cz, floatArrayOf(1f, 0.85f, 0.25f), 0.95f)
                        }
                    }
                }
            }
            if (toRemove.isNotEmpty()) {
                projectiles.removeAll { it.id in toRemove }
            }
        }

        val it = projectiles.listIterator()
        while (it.hasNext()) {
            val proj = it.next()
            val nx = proj.x + proj.vx
            val ny = proj.y + proj.vy
            val nz = proj.z + proj.vz
            val life = proj.lifeFrames + 1
            if (abs(nx) > arenaHalfWidth + 1.5f || ny < -0.1f || life > proj.maxLifeFrames) {
                it.remove()
                continue
            }

            val target = if (proj.ownerIsP1) p2 else p1
            val hitX = abs(nx - target.x) < (proj.radius + 0.42f)
            val hitY = abs(ny - (target.y + 1.1f)) < 0.72f
            val hitZ = abs(nz - target.z) < (proj.radius + if (proj.isBeam || proj.isEx) 0.62f else 0.36f)
            if (hitX && hitY && hitZ && target.invulnerableFrames <= 0) {
                val blocked = target.action == ActionType.BLOCK
                val isPerfect = blocked && (frameTick.toInt() - target.blockStartFrame) <= 7

                if (isPerfect) {
                    val parriedTarget = transitionAction(target, ActionType.BLOCKSTUN, forceReset = true).copy(
                        guardMeter = (target.guardMeter + 18f).coerceAtMost(100f),
                        perfectBlockFlashFrames = 12,
                        ultimateMeter = (target.ultimateMeter + 16f).coerceAtMost(100f)
                    )
                    if (proj.ownerIsP1) {
                        p2 = parriedTarget
                        p2BlocksSucceeded++
                    } else {
                        p1 = parriedTarget
                        p1BlocksSucceeded++
                        p1PerfectBlocks++
                    }
                    hitStopFrames = 3
                    triggerScreenFlash(4, floatArrayOf(0f, 0.92f, 1f))
                    triggerCallout("PARRY!", !proj.ownerIsP1, 34)
                    onSfx(SfxType.PERFECT_BLOCK)
                    onSpark(HitSparkEvent(nextSparkId++, nx, ny, nz, floatArrayOf(0f, 0.95f, 1f), 1.4f, isBlock = true, isPerfectBlock = true))
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, nx, ny, nz, floatArrayOf(0f, 0.95f, 1f), 1.0f)
                    emitVfx(CombatVfxType.FLOATING_TEXT, nx, ny + 0.7f, nz, floatArrayOf(0f, 0.95f, 1f), 1.1f, "PARRY!")
                    if (!proj.isBeam && !proj.reflectedOnce) {
                        it.set(
                            proj.copy(
                                ownerIsP1 = !proj.ownerIsP1,
                                x = nx + sign(-proj.vx) * 0.45f,
                                vx = -proj.vx * 1.15f,
                                vy = 0f,
                                damage = proj.damage * 1.10f,
                                reflectedOnce = true,
                                lifeFrames = 0
                            )
                        )
                    } else {
                        it.remove()
                    }
                    continue
                }

                val guardBreakBonus = if (!blocked && target.action == ActionType.GUARD_BREAK) 1.25f else 1.0f
                val dmg = (if (blocked) proj.damage * 0.18f else proj.damage) * guardBreakBonus
                val guardDrain = if (proj.isEx) 34f else 22f
                val nextGuard = if (blocked) (target.guardMeter - guardDrain).coerceAtLeast(0f) else target.guardMeter
                val broken = blocked && nextGuard <= 0f
                val updatedAction = when {
                    broken -> ActionType.GUARD_BREAK
                    blocked -> ActionType.BLOCKSTUN
                    else -> ActionType.HITSTUN
                }
                val updatedTarget = transitionAction(target, updatedAction, forceReset = true).copy(
                    health = (target.health - dmg).coerceAtLeast(if (blocked) 1f else 0f),
                    guardMeter = nextGuard,
                    guardCooldownFrames = if (broken) 72 else if (blocked) 48 else target.guardCooldownFrames,
                    vx = sign(proj.vx) * 0.16f,
                    recoilPitch = if (blocked) -0.1f else -0.32f,
                    ultimateMeter = (target.ultimateMeter + 8f).coerceAtMost(100f)
                )
                if (proj.ownerIsP1) {
                    p2 = updatedTarget
                    lastHitDamage = dmg
                    if (!blocked) {
                        p1DamageDealt += dmg
                        p1SpecialsHit++
                        val newCombo = p1.comboCount + 1
                        p1 = p1.copy(
                            comboCount = newCombo,
                            comboDamage = if (newCombo == 1) dmg else p1.comboDamage + dmg,
                            comboResetTimer = 55,
                            ultimateMeter = (p1.ultimateMeter + if (proj.isEx) 0f else 12f).coerceAtMost(100f)
                        )
                        if (newCombo > p1MaxCombo) p1MaxCombo = newCombo
                        if (mode == GameMode.TRAINING) {
                            trialTracker.onAttackConnected(if (proj.isEx) ActionType.EX_SPECIAL else ActionType.SPECIAL)
                        }
                    } else {
                        p2BlocksSucceeded++
                    }
                } else {
                    p1 = updatedTarget
                    if (!blocked) {
                        p2DamageDealt += dmg
                        p2SpecialsHit++
                        val newCombo = p2.comboCount + 1
                        p2 = p2.copy(
                            comboCount = newCombo,
                            comboDamage = if (newCombo == 1) dmg else p2.comboDamage + dmg,
                            comboResetTimer = 55,
                            ultimateMeter = (p2.ultimateMeter + if (proj.isEx) 0f else 12f).coerceAtMost(100f)
                        )
                    } else {
                        p1BlocksSucceeded++
                    }
                }
                if (broken) {
                    hitStopFrames = 5
                    postFxPulse = 0.75f
                    triggerScreenFlash(5, floatArrayOf(1f, 0.78f, 0.10f))
                    triggerCameraCue(CameraCueType.GUARD_BREAK, 44, updatedTarget.x)
                    announcementText = "GUARD BREAK!"
                    transientBannerFrames = 45
                    triggerCallout("GUARD BREAK!", proj.ownerIsP1, 45)
                    onAnnounce("Guard Break!")
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, nx, ny, nz, floatArrayOf(1f, 0.78f, 0.10f), 1.4f)
                } else if (!blocked) {
                    hitStopFrames = if (proj.isEx) 4 else 3
                    triggerScreenFlash(3, proj.colorRgb)
                    emitVfx(CombatVfxType.SHOCKWAVE_RING, nx, ny, nz, proj.colorRgb, 0.95f)
                    emitVfx(CombatVfxType.FLOATING_TEXT, nx, ny + 0.6f, nz, proj.colorRgb, 1.0f, "-${dmg.toInt()}")
                }
                onSfx(if (blocked && !broken) SfxType.BLOCK else SfxType.HIT_HEAVY)
                onSpark(HitSparkEvent(nextSparkId++, nx, ny, nz, proj.colorRgb, if (proj.isEx) 1.7f else 1.3f, isBlock = blocked && !broken))
                cameraShake = if (broken) 0.22f else 0.11f
                it.remove()
            } else {
                it.set(proj.copy(x = nx, y = ny, z = nz, lifeFrames = life))
            }
        }
    }

    private fun stepPassiveState(s: FighterState): FighterState {
        var ny = s.y + s.vy
        var nvy = s.vy + activeGravity()
        if (ny <= 0f) {
            ny = 0f; nvy = 0f
        }
        return s.copy(
            x = (s.x + s.vx).coerceIn(-arenaHalfWidth, arenaHalfWidth),
            y = ny,
            vx = s.vx * 0.82f,
            vy = nvy,
            recoilPitch = s.recoilPitch * 0.85f,
            trailSamples = updateTrails(s),
            actionFrame = s.actionFrame + 1
        )
    }

    private fun buildDebugBoxes(): List<CombatBox> {
        if (mode != GameMode.TRAINING || !trainingShowHitboxes) return emptyList()
        val list = ArrayList<CombatBox>(6)
        list.add(computeHurtbox(p1, isP1 = true))
        list.add(computeHurtbox(p2, isP1 = false))
        computeAttackBox(p1, isP1 = true)?.let { list.add(it) }
        computeAttackBox(p2, isP1 = false)?.let { list.add(it) }
        for (proj in projectiles) {
            list.add(
                CombatBox(
                    ownerIsP1 = proj.ownerIsP1,
                    kind = CombatBoxKind.HITBOX,
                    minX = proj.x - proj.radius,
                    minY = proj.y - proj.radius,
                    maxX = proj.x + proj.radius,
                    maxY = proj.y + proj.radius,
                    z = proj.z,
                    halfDepth = proj.radius
                )
            )
        }
        return list
    }

    private fun buildSnapshot(): CombatSnapshot = CombatSnapshot(
        p1 = p1,
        p2 = p2,
        stage = stage,
        phase = phase,
        roundNumber = roundNumber,
        timerSeconds = (timerFrames / 60).coerceIn(0, 99),
        frameTick = frameTick,
        projectiles = projectiles.toList(),
        cameraShake = cameraShake,
        cameraCue = cameraCue,
        cameraCueFrames = cameraCueFrames,
        cameraFocusX = cameraFocusX,
        introProgress = if (phase == MatchPhase.INTRO) (1f - phaseFrames / INTRO_TOTAL_FRAMES.toFloat()).coerceIn(0f, 1f) else 1f,
        screenFlashFrames = screenFlashFrames,
        screenFlashColorRgb = screenFlashColorRgb,
        postFxPulse = postFxPulse,
        ultimateCutInFrames = ultimateCutInFrames,
        ultimateCasterIsP1 = ultimateCasterIsP1,
        koSlowMoFrames = koSlowMoFrames,
        announcementText = announcementText,
        calloutText = calloutText,
        calloutIsP1 = calloutIsP1,
        calloutFrames = calloutFrames,
        isPaused = isPaused,
        trainingDummyPreset = trainingDummyPreset,
        lastFrameAdvantage = lastFrameAdvantage,
        lastHitDamage = lastHitDamage,
        debugBoxes = buildDebugBoxes(),
        inputHistory = if (mode == GameMode.TRAINING || replayMode) p1Buffer.snapshotHistory() else emptyList(),
        comboTrial = trialTracker.buildState(mode),
        lastTelemetry = finalTelemetry,
        isP2Human = p2IsHuman,
        trainingRecorderMode = trainingRecorder.mode,
        trainingRecordedFrames = trainingRecorder.recordedFrames,
        trainingRecordElapsedFrames = trainingRecorder.elapsedFrames,
        trainingActiveSlot = trainingRecorder.activeSlot,
        trainingSlotCounts = trainingRecorder.slotFrameCounts,
        trainingRandomPlayback = trainingRecorder.isRandomPlayback,
        dailyModifier = dailyModifier,
        isReplayMode = replayMode,
        isSpectatorMode = spectatorMode,
        frameMeter = if (mode == GameMode.TRAINING) frameMeter.snapshot() else null,
        activeTowerFloorNumber = activeTowerFloorNumber,
        activeTowerModifiers = if (mode == GameMode.CHALLENGE_TOWER) activeRuleset.modifiers else emptySet(),
        drillScorecard = if (mode == GameMode.TRAINING && drillScorecard.isDrill) drillScorecard else null,
        parryTimingTicks = parryTimingTicks,
        comboDamageScalingPct = if (p1.comboCount > 0) lastComboScalingPct else 100,
        stageHazardsActive = stageHazardsEnabled && stage.mechanic.hazardType != EnvironmentHazardType.NONE,
        trainingComboDamage = if (mode == GameMode.TRAINING) p1.comboDamage else 0f,
        trainingPeakComboDamage = if (mode == GameMode.TRAINING) trainingPeakComboDamage else 0f,
        trainingComboDps = if (mode == GameMode.TRAINING && trainingComboDurationFrames > 0) {
            p1.comboDamage / (trainingComboDurationFrames / 60f).coerceAtLeast(0.25f)
        } else {
            0f
        },
        trainingPeakComboDps = if (mode == GameMode.TRAINING) trainingPeakComboDps else 0f,
        trainingDummyRegenEnabled = trainingDummyRegenEnabled,
        leftCornerHp = leftCornerHp,
        rightCornerHp = rightCornerHp,
        isFinalRound = roundsToWin > 1 && p1.roundsWon == roundsToWin - 1 && p2.roundsWon == roundsToWin - 1,
        clutchZoneActive = phase == MatchPhase.FIGHTING && (
            (p1.health > 0f && p1.health / p1.fighter.maxHealth <= 0.25f) ||
                (p2.health > 0f && p2.health / p2.fighter.maxHealth <= 0.25f)
            ),
        cornerBreakFlashFrames = cornerBreakFlashFrames,
        activeGhostLabel = activeGhostLabel,
        stageDestructionLevel = stageDestructionLevel,
        assistCooldownFraction = (assistCooldownFrames.toFloat() / assistMaxCooldownFrames.toFloat()).coerceIn(0f, 1f),
        assistActiveFrames = assistActiveFrames,
        assistFighterId = assistFighterId,
        driveCancelFlashFrames = driveCancelFlashFrames,
        introFlyInActive = phase == MatchPhase.INTRO && roundNumber == 1,
        activeGhostRivalTier = activeGhostRivalTier,
        hazardNode = hazardNode,
        weatherIntensity = weatherIntensity,
        lightningFlashFrames = lightningFlashFrames,
        armorClashFlashFrames = armorClashFlashFrames,
        stageTransitionPhase = stageTransitionPhase,
        activePerkIds = activePerkIds,
        lastHitSlowMoActive = lastHitSlowMoActive,
        pillars = pillars,
        debrisParticles = debrisParticles.toList(),
        wallSplatFrames = wallSplatFrames,
        wallSplatIsP1 = wallSplatIsP1,
        groundBounceFlashFrames = groundBounceFlashFrames,
        parryCounterActiveFrames = parryCounterActiveFrames,
        parryCounterIsP1 = parryCounterIsP1,
        rageArtCutIn = rageArtCutIn,
        trialTimingFeedback = trialTimingFeedback,
        crowdExcitement = crowdExcitement,
        p1PillarsBroken = p1PillarsBroken,
        p1WallSplats = p1WallSplats,
        p1RageArtsUsed = p1RageArtsUsed
    )

    private fun damageNearestPillar(worldX: Float, attackerIsP1: Boolean) {
        val idx = pillars.indices
            .filter { pillars[it].integrity != com.example.model.PillarIntegrity.SHATTERED }
            .minByOrNull { abs(pillars[it].worldX - worldX) } ?: return
        val target = pillars[idx]
        if (abs(target.worldX - worldX) > 3.2f) return
        val damaged = target.applyDamage(1)
        val updated = pillars.toMutableList()
        updated[idx] = damaged
        pillars = updated
        val brokeNow = target.integrity != com.example.model.PillarIntegrity.SHATTERED &&
            damaged.integrity == com.example.model.PillarIntegrity.SHATTERED
        spawnPillarDebris(damaged.worldX, damaged.worldZ, if (brokeNow) 14 else 6)
        if (brokeNow) {
            if (attackerIsP1) p1PillarsBroken++
            crowdExcitement = (crowdExcitement + 0.25f).coerceAtMost(1.0f)
            cameraShake = maxOf(cameraShake, 0.22f)
            onSfx(SfxType.PILLAR_BREAK)
            triggerCallout("PILLAR BREAK!", attackerIsP1, frames = 36)
            emitVfx(CombatVfxType.DUST_PUFF, damaged.worldX, 0.65f, damaged.worldZ, stage.particleRgb, 1.55f)
        }
    }

    private fun spawnPillarDebris(originX: Float, originZ: Float, count: Int) {
        val rgb = stage.particleRgb
        repeat(count) { i ->
            val angle = (i * 0.95f) + (frameTick % 7L) * 0.3f
            val speed = 0.08f + (i % 4) * 0.035f
            debrisParticles.add(
                com.example.model.DebrisParticle(
                    x = originX + kotlin.math.cos(angle) * 0.22f,
                    y = 0.85f + (i % 5) * 0.35f,
                    z = originZ + kotlin.math.sin(angle) * 0.22f,
                    vx = kotlin.math.cos(angle) * speed,
                    vy = 0.14f + (i % 3) * 0.06f,
                    vz = kotlin.math.sin(angle) * speed * 0.7f,
                    spin = (i * 37f) % 360f,
                    scale = 0.12f + (i % 3) * 0.06f,
                    framesLeft = 72 + (i % 4) * 14,
                    rgb = rgb
                )
            )
        }
        while (debrisParticles.size > 48) {
            debrisParticles.removeAt(0)
        }
    }

    private fun tickPillarsAndDebris() {
        pillars = pillars.map { it.tickFlash() }
        if (debrisParticles.isEmpty()) return
        val iter = debrisParticles.listIterator()
        while (iter.hasNext()) {
            val d = iter.next()
            val left = d.framesLeft - 1
            if (left <= 0) {
                iter.remove()
                continue
            }
            var ny = d.y + d.vy
            var nvy = d.vy - 0.012f
            var nvx = d.vx * 0.97f
            var nvz = d.vz * 0.97f
            if (ny < 0.06f) {
                ny = 0.06f
                nvy = kotlin.math.abs(nvy) * 0.38f
                nvx *= 0.78f
                nvz *= 0.78f
            }
            iter.set(
                d.copy(
                    x = d.x + nvx,
                    y = ny,
                    z = d.z + nvz,
                    vx = nvx,
                    vy = nvy,
                    vz = nvz,
                    spin = d.spin + 9.5f,
                    framesLeft = left
                )
            )
        }
    }

    companion object {
        const val INTRO_TOTAL_FRAMES = 75
    }
}
