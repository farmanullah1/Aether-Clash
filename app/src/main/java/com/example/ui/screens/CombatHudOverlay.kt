package com.example.ui.screens

import android.graphics.Bitmap
import android.view.InputDevice
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CombatSnapshot
import com.example.model.CustomMatchRuleset
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.TrainingDummyPreset
import com.example.model.VisualStyle
import com.example.ui.components.CombatActionCluster
import com.example.ui.components.CombatImpactCallout
import com.example.ui.components.ComboBadge
import com.example.ui.components.ControlsGuideModal
import com.example.ui.components.CustomPlacedTouchControls
import com.example.ui.components.FighterStatusBar
import com.example.ui.components.FrameDataSideSheet
import com.example.ui.components.IntroControlLegend
import com.example.ui.components.PauseModalOverlay
import com.example.ui.components.ProjectedFloatingTextLayer
import com.example.ui.components.ReplayPlaybackBar
import com.example.ui.components.RivalryBanterBanner
import com.example.ui.components.TimedFloatingText
import com.example.ui.components.TrainingComboTrialCard
import com.example.ui.components.TrainingHudBar
import com.example.ui.components.TrainingInputHistoryTape
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalCombatColors
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.model.HapticFeedbackPolicy
import com.example.model.HapticImpactKind
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.accentColor

@Composable
fun CombatHudOverlay(
    snapshot: CombatSnapshot,
    gameMode: GameMode,
    arcadeStageIndex: Int = 0,
    settings: GameSettings = GameSettings(),
    customPortraits: Map<String, Bitmap> = emptyMap(),
    trainingDummyPreset: TrainingDummyPreset = TrainingDummyPreset.STAND,
    projectedTexts: List<TimedFloatingText> = emptyList(),
    floatingClockMs: Long = 0L,
    onJoystickMove: (moveX: Float, crouch: Boolean, up: Boolean) -> Unit,
    onJump: () -> Unit,
    onDodge: () -> Unit,
    onSidestep: (Float) -> Unit = {},
    onBlockChanged: (Boolean) -> Unit,
    onLight: () -> Unit,
    onHeavy: () -> Unit,
    onSpecial: () -> Unit,
    onExSpecial: () -> Unit = {},
    onGrab: () -> Unit,
    onBurst: () -> Unit = {},
    onUltimate: () -> Unit,
    onTrainingPresetChange: (TrainingDummyPreset) -> Unit = {},
    onToggleHitboxes: (Boolean) -> Unit = {},
    onCycleComboTrial: () -> Unit = {},
    onSelectComboTrial: (Int) -> Unit = {},
    onResetTraining: () -> Unit = {},
    onToggleTrainingRecord: () -> Unit = {},
    onToggleTrainingPlayback: () -> Unit = {},
    onSelectTrainingSlot: (Int) -> Unit = {},
    onToggleTrainingRandomPlayback: () -> Unit = {},
    onClearTrainingSlot: () -> Unit = {},
    survivalWave: Int = 1,
    survivalDifficulty: Difficulty = Difficulty.NORMAL,
    tournamentRoundLabel: String? = null,
    clearedTrials: Set<String> = emptySet(),
    onVisualStyleChange: (VisualStyle) -> Unit = {},
    onTogglePause: () -> Unit,
    onToggleSpectatorSpeed: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenTouchEditor: () -> Unit = {},
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    replayPaused: Boolean = false,
    replaySpeed: Float = 1f,
    replayCurrentFrame: Int = 0,
    replayTotalFrames: Int = 0,
    replayRoundCount: Int = 1,
    onToggleReplayPause: () -> Unit = {},
    onReplayStepFrame: () -> Unit = {},
    onReplaySelectSpeed: (Float) -> Unit = {},
    onReplayJumpRound: (Int) -> Unit = {},
    onExitReplay: () -> Unit = {},
    customRuleset: CustomMatchRuleset = CustomMatchRuleset.STANDARD,
    drillBestStreaks: Map<TrainingDummyPreset, Int> = emptyMap(),
    replayBookmarks: List<Int> = emptyList(),
    onToggleReplayBookmark: () -> Unit = {},
    onReplaySeekFrame: (Int) -> Unit = {},
    onResetDrillScorecard: () -> Unit = {},
    onResetAllDrillBestStreaks: () -> Unit = {},
    onSwapFighter: () -> Unit = {},
    onSwapStage: () -> Unit = {},
    onToggleDummyRegen: (Boolean) -> Unit = {},
    onRefillMeters: () -> Unit = {},
    replayHighlightReelActive: Boolean = false,
    onToggleReplayHighlightReel: () -> Unit = {},
    onJumpNextReplayBookmark: () -> Unit = {},
    onDriveCancel: () -> Unit = {},
    onAssist: () -> Unit = {},
    onToggleAutoCombo: (Boolean) -> Unit = {},
    onOpenPhotoMode: () -> Unit = {}
) {
    var showFrameDataSheet by remember { mutableStateOf(false) }
    var showControlsGuide by remember { mutableStateOf(false) }
    var showTrialBrowser by remember { mutableStateOf(false) }
    val hudConfig = com.example.ui.theme.LocalUiCustomization.current.hud
    var focusModeEnabled by remember(hudConfig.defaultFocusMode) { mutableStateOf(hudConfig.defaultFocusMode) }
    val combatColors = LocalCombatColors.current
    val tokens = LocalThemeTokens.current

    val haptic = LocalHapticFeedback.current
    val hapticPolicy = remember { HapticFeedbackPolicy() }
    val currentHapticsEnabled by rememberUpdatedState(settings.hapticsEnabled)
    val calloutText = snapshot.calloutText
    val calloutKey = calloutHapticKey(calloutText, snapshot.calloutFrames, snapshot.frameTick)
    LaunchedEffect(calloutKey) {
        if (calloutKey != null && calloutText != null) {
            val kind = when {
                "K.O." in calloutText || "KO" in calloutText -> HapticImpactKind.KO_IMPACT
                "GUARD BREAK" in calloutText -> HapticImpactKind.GUARD_BREAK
                "PARRY" in calloutText || "PERFECT" in calloutText -> HapticImpactKind.PARRY_RING
                "COUNTER" in calloutText || "BURST" in calloutText || "WALL" in calloutText || "CLASH" in calloutText -> HapticImpactKind.HEAVY_THUD
                "TECH" in calloutText -> HapticImpactKind.LIGHT_TAP
                else -> null
            }
            if (kind != null && hapticPolicy.shouldTrigger(kind, System.currentTimeMillis(), currentHapticsEnabled)) {
                val feedbackType = when (kind) {
                    HapticImpactKind.LIGHT_TAP, HapticImpactKind.UI_CONFIRM -> HapticFeedbackType.TextHandleMove
                    else -> HapticFeedbackType.LongPress
                }
                haptic.performHapticFeedback(feedbackType)
            }
        }
    }

    BackHandler {
        when {
            snapshot.isReplayMode -> onExitReplay()
            showControlsGuide -> showControlsGuide = false
            showFrameDataSheet -> showFrameDataSheet = false
            else -> onTogglePause()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ult_pulse")
    val ultPulseScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "ult_scale"
    )

    val hudAlpha = settings.hudOpacity.coerceIn(0.5f, 1.0f)
    val barAlpha = hudAlpha.coerceAtLeast(0.82f)
    val hudScale = settings.hudScale.coerceIn(0.8f, 1.2f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle crimson edge pulse during Clutch Zone (low HP / final tension)
        if (snapshot.clutchZoneActive && snapshot.screenFlashFrames == 0) {
            val clutchAlpha = (0.14f + 0.10f * ((ultPulseScale - 0.96f) / 0.11f)).coerceIn(0.08f, 0.28f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                CrimsonStrike.copy(alpha = clutchAlpha)
                            )
                        )
                    )
                    .testTag("hud_clutch_vignette")
            )
        }

        // Radial Screen Flash Overlay on Heavy / Special / Perfect Block / KO impacts
        if (snapshot.screenFlashFrames > 0) {
            val rgb = snapshot.screenFlashColorRgb
            val flashColor = Color(
                red = rgb.getOrElse(0) { 1f }.coerceIn(0f, 1f),
                green = rgb.getOrElse(1) { 1f }.coerceIn(0f, 1f),
                blue = rgb.getOrElse(2) { 1f }.coerceIn(0f, 1f)
            )
            val flashAlpha = (snapshot.screenFlashFrames / 5f).coerceIn(0.12f, 0.52f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                flashColor.copy(alpha = flashAlpha * 0.45f),
                                flashColor.copy(alpha = flashAlpha)
                            )
                        )
                    )
            )
        }

        // Ultimate cut-in dramatic vignette
        if (snapshot.ultimateCutInFrames > 0) {
            val caster = if (snapshot.ultimateCasterIsP1) snapshot.p1.fighter else snapshot.p2.fighter
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF070A12).copy(alpha = 0.86f),
                                caster.accentColor.copy(alpha = 0.35f),
                                Color(0xFF070A12).copy(alpha = 0.86f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "ULTIMATE ART",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarGold
                    )
                    Text(
                        text = caster.ultimateName.uppercase(),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3D-to-2D Projected Damage & Callout Popups
        ProjectedFloatingTextLayer(
            texts = projectedTexts,
            nowMs = floatingClockMs
        )

        // Safe-area HUD + Virtual Controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Bar: Health / Stamina / EX / Guard / Timer / Pause + Training Controls
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .alpha(barAlpha)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val displayRoundsToWin = when (gameMode) {
                        GameMode.SURVIVAL -> 1
                        GameMode.VERSUS -> customRuleset.sanitized.roundsToWin
                        else -> 2
                    }
                    val timerInfinite = gameMode == GameMode.TRAINING ||
                        (gameMode == GameMode.VERSUS && customRuleset.sanitized.roundTimerSec == 0)
                    FighterStatusBar(
                        state = snapshot.p1,
                        isLeft = true,
                        ultScale = ultPulseScale,
                        frameTick = snapshot.frameTick,
                        customPortraits = customPortraits,
                        roundsToWin = displayRoundsToWin,
                        modifier = Modifier.weight(1f)
                    )

                    // Timer + 48dp accessible Pause button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.82f),
                            border = BorderStroke(
                                if (snapshot.clutchZoneActive || snapshot.isFinalRound || snapshot.activeGhostLabel != null) 1.dp else 0.5.dp,
                                when {
                                    snapshot.clutchZoneActive -> CrimsonStrike.copy(alpha = 0.85f)
                                    snapshot.isFinalRound -> SolarGold.copy(alpha = 0.82f)
                                    snapshot.activeGhostLabel != null -> VioletPlasma.copy(alpha = 0.78f)
                                    gameMode == GameMode.ARCADE && arcadeStageIndex >= 3 -> SolarGold.copy(alpha = 0.65f)
                                    gameMode == GameMode.TOURNAMENT -> SolarGold.copy(alpha = 0.68f)
                                    gameMode == GameMode.SURVIVAL -> EmeraldGuard.copy(alpha = 0.65f)
                                    else -> tokens.outline.copy(alpha = 0.50f)
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.widthIn(min = 66.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (timerInfinite) "∞" else snapshot.timerSeconds.toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (snapshot.timerSeconds <= 15 && !timerInfinite) CrimsonStrike else tokens.textPrimary
                                )
                                val roundLabel = when {
                                    snapshot.activeGhostLabel != null -> "GHOST•R${snapshot.roundNumber}"
                                    snapshot.isFinalRound && gameMode == GameMode.VERSUS -> "FINAL"
                                    gameMode == GameMode.TRAINING -> "LAB"
                                    gameMode == GameMode.ARCADE -> if (arcadeStageIndex >= 3) {
                                        "R${snapshot.roundNumber} • BOSS"
                                    } else {
                                        "R${snapshot.roundNumber} • ${arcadeStageIndex + 1}/4"
                                    }
                                    gameMode == GameMode.SURVIVAL -> stringResource(
                                        R.string.hud_survival_tier,
                                        stringResource(R.string.hud_survival_wave, survivalWave),
                                        survivalDifficulty.label.uppercase().take(4)
                                    )
                                    gameMode == GameMode.TOURNAMENT -> "R${snapshot.roundNumber} • ${(tournamentRoundLabel ?: "TRN").take(3)}"
                                    gameMode == GameMode.CHALLENGE_TOWER -> "R${snapshot.roundNumber} • TWR"
                                    else -> if (snapshot.isSpectatorMode) "CPU•R${snapshot.roundNumber}" else "R${snapshot.roundNumber}"
                                }
                                Text(
                                    text = roundLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        snapshot.clutchZoneActive -> CrimsonStrike
                                        snapshot.activeGhostLabel != null -> VioletPlasma
                                        snapshot.isFinalRound -> SolarGold
                                        gameMode == GameMode.ARCADE && arcadeStageIndex >= 3 -> SolarGold
                                        gameMode == GameMode.TOURNAMENT || gameMode == GameMode.CHALLENGE_TOWER -> SolarGold
                                        gameMode == GameMode.SURVIVAL -> EmeraldGuard
                                        snapshot.isSpectatorMode -> VioletPlasma
                                        else -> tokens.textSecondary
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                        if (hudConfig.showCornerStrip && !focusModeEnabled && (snapshot.leftCornerHp < 3 || snapshot.rightCornerHp < 3 || snapshot.activeGhostLabel != null || snapshot.stageDestructionLevel > 0)) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.testTag("hud_corner_ghost_strip")
                            ) {
                                if (snapshot.leftCornerHp < 3) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(3) { idx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .background(
                                                        color = if (idx < snapshot.leftCornerHp) SolarGold else CrimsonStrike.copy(alpha = 0.35f),
                                                        shape = androidx.compose.foundation.shape.CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                                snapshot.activeGhostLabel?.let { ghostLabel ->
                                    val tierPrefix = snapshot.activeGhostRivalTier?.let { "$it•" } ?: ""
                                    Surface(
                                        color = VioletPlasma.copy(alpha = 0.18f),
                                        border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "$tierPrefix${ghostLabel.take(10)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                            color = VioletPlasma,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (snapshot.stageDestructionLevel > 0) {
                                    Surface(
                                        color = CrimsonStrike.copy(alpha = 0.22f),
                                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.72f)),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("hud_stage_destruction_pill")
                                    ) {
                                        Text(
                                            text = "DMG L${snapshot.stageDestructionLevel}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                                            color = SolarGold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (snapshot.rightCornerHp < 3) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(3) { idx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .background(
                                                        color = if (idx < snapshot.rightCornerHp) SolarGold else CrimsonStrike.copy(alpha = 0.35f),
                                                        shape = androidx.compose.foundation.shape.CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        val showHazard = hudConfig.showHazardWarnings && snapshot.hazardNode.isVisible
                        val showOverdrive = hudConfig.showOverdriveBadge && (snapshot.p1.overdriveActive || snapshot.p2.overdriveActive)
                        val showPerks = hudConfig.showPerkBadges && snapshot.activePerkIds.isNotEmpty()
                        if ((!focusModeEnabled || (hudConfig.showHazardWarnings && snapshot.hazardNode.isActive)) && (showHazard || showOverdrive || showPerks)) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (showHazard) {
                                    val hzColor = if (snapshot.hazardNode.isActive) CrimsonStrike else SolarGold
                                    Surface(
                                        color = hzColor.copy(alpha = 0.24f),
                                        border = BorderStroke(0.5.dp, hzColor),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("hud_hazard_warning_pill")
                                    ) {
                                        Text(
                                            text = if (snapshot.hazardNode.isActive) "⚠ ${snapshot.hazardNode.element.label}!" else "⚠ ${snapshot.hazardNode.element.label}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                            color = hzColor,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (showOverdrive) {
                                    Surface(
                                        color = SolarGold.copy(alpha = 0.24f),
                                        border = BorderStroke(0.5.dp, SolarGold),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("hud_overdrive_badge")
                                    ) {
                                        Text(
                                            text = "OVERDRIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                            color = SolarGold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (showPerks) snapshot.activePerkIds.take(3).forEach { perkId ->
                                    val badge = com.example.model.RunPerkCatalog.byId(perkId)?.shortBadge ?: return@forEach
                                    Surface(
                                        color = EmeraldGuard.copy(alpha = 0.18f),
                                        border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.72f)),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                                            color = EmeraldGuard,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                        val hasGamepad = remember(snapshot.frameTick / 180) {
                            InputDevice.getDeviceIds().any { id ->
                                val dev = InputDevice.getDevice(id) ?: return@any false
                                !dev.isVirtual && (
                                    (dev.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                                        (dev.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                                    )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hudConfig.showGamepadBadge && hasGamepad) {
                                Surface(
                                    color = EmeraldGuard.copy(alpha = 0.22f),
                                    border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.78f)),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("hud_gamepad_connected_badge")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SportsEsports,
                                            contentDescription = "Controller connected",
                                            tint = EmeraldGuard,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "PAD",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                            color = EmeraldGuard,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onTogglePause,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("hud_pause_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = "Pause game",
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (!snapshot.isReplayMode) {
                                IconButton(
                                    onClick = { focusModeEnabled = !focusModeEnabled },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("hud_focus_mode_button")
                                ) {
                                    Icon(
                                        imageVector = if (focusModeEnabled) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (focusModeEnabled) "Show HUD badges" else "Focus mode: hide secondary HUD badges",
                                        tint = if (focusModeEnabled) tokens.accentPrimary else tokens.textSecondary.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    FighterStatusBar(
                        state = snapshot.p2,
                        isLeft = false,
                        ultScale = ultPulseScale,
                        frameTick = snapshot.frameTick,
                        customPortraits = customPortraits,
                        roundsToWin = displayRoundsToWin,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!focusModeEnabled && snapshot.isSpectatorMode) {
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.78f),
                        border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_spectator_badge")
                    ) {
                        Text(
                            text = "SPECTATOR • CPU VS CPU • ${snapshot.spectatorSpeed}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (!focusModeEnabled && snapshot.activeTowerFloorNumber > 0) {
                    Row(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_tower_modifiers_row"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.78f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "TOWER F${snapshot.activeTowerFloorNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                color = SolarGold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        snapshot.activeTowerModifiers.forEach { mod ->
                            Surface(
                                color = tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.78f),
                                border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.62f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = mod.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                if (snapshot.parryTimingTicks > 0) {
                    val parryFraction = (snapshot.parryTimingTicks / 28f).coerceIn(0f, 1f)
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.78f),
                        border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_parry_timing_gauge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "PARRY WINDOW",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = EmeraldGuard
                            )
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(5.dp)
                                    .background(tokens.outline.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(parryFraction)
                                        .height(5.dp)
                                        .background(EmeraldGuard, RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                } else if (!focusModeEnabled && snapshot.p1.action == com.example.model.ActionType.HITSTUN && snapshot.p1.isBurstReady && !snapshot.isSpectatorMode) {
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.78f),
                        border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_burst_breaker_prompt")
                    ) {
                        Text(
                            text = "BURST READY • BREAK COMBO",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = tokens.accentPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (hudConfig.showTacticalTip && !focusModeEnabled && !snapshot.isReplayMode && !snapshot.isSpectatorMode) {
                    val liveTip = when {
                        snapshot.p1.ultimateMeter >= 100f && snapshot.p1.overdriveActive -> "RAGE ART READY — FINISH!" to SolarGold
                        snapshot.p1.overdriveActive -> "OVERDRIVE ACTIVE — +DMG" to SolarGold
                        snapshot.p1.ultimateMeter >= 100f -> "FULL METER — TAP ULT" to tokens.accentPrimary
                        snapshot.p1.action == com.example.model.ActionType.GUARD_BREAK -> "GUARD BROKEN — BACK DASH" to CrimsonStrike
                        gameMode == GameMode.TRAINING && snapshot.drillScorecard == null -> when (snapshot.trainingDummyPreset) {
                            TrainingDummyPreset.DRILL_PARRY, TrainingDummyPreset.COUNTER_ATTACK -> "TIP: TAP BLOCK ON IMPACT TO PARRY" to EmeraldGuard
                            TrainingDummyPreset.DRILL_ANTI_AIR, TrainingDummyPreset.JUMP -> "TIP: UP+H ANTI-AIR TO LAUNCH" to tokens.accentPrimary
                            TrainingDummyPreset.AUTO_BLOCK, TrainingDummyPreset.CROUCH_BLOCK, TrainingDummyPreset.RANDOM_BLOCK -> "TIP: GRAB OR DRIVE CANCEL MIXUP" to SolarGold
                            else -> "TIP: L→L→L→H • FLICK UP TO JUMP" to tokens.textSecondary
                        }
                        else -> null
                    }
                    if (liveTip != null && snapshot.drillScorecard == null) {
                        Surface(
                            color = tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.74f),
                            border = BorderStroke(0.5.dp, liveTip.second.copy(alpha = 0.68f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .testTag("hud_tactical_tip_pill")
                        ) {
                            Text(
                                text = liveTip.first,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                color = liveTip.second,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (!focusModeEnabled) {
                snapshot.drillScorecard?.let { sc ->
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.80f),
                        border = BorderStroke(0.5.dp, if (sc.lastSuccessFrames > 0) EmeraldGuard.copy(alpha = 0.78f) else AetherCyan.copy(alpha = 0.56f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_drill_scorecard")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = sc.goalHint.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (sc.lastSuccessFrames > 0) EmeraldGuard else tokens.accentPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "HIT ${sc.landed}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "STREAK ${sc.streak}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = SolarGold
                            )
                            Text(
                                text = "BEST ${sc.bestStreak}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = tokens.textSecondary
                            )
                            val savedPb = maxOf(drillBestStreaks[sc.preset] ?: 0, sc.bestStreak)
                            if (savedPb > 0) {
                                Text(
                                    text = "PB $savedPb",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                    color = EmeraldGuard
                                )
                            }
                            Text(
                                text = "RST",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = AetherCyan,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("hud_drill_reset_button")
                                    .clickable(onClick = onResetDrillScorecard)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            if (savedPb > 0) {
                                Text(
                                    text = "CLR PB",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = CrimsonStrike,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("hud_drill_clear_pb_button")
                                        .clickable(onClick = onResetAllDrillBestStreaks)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                }
                if (hudConfig.showComboScaling && !focusModeEnabled && snapshot.p1.comboCount >= 2 && snapshot.comboDamageScalingPct < 100) {
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.72f),
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_combo_scaling_badge")
                    ) {
                        Text(
                            text = "${snapshot.p1.comboCount} HIT • ${snapshot.comboDamageScalingPct}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (!focusModeEnabled) snapshot.dailyModifier?.let { mod ->
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.72f),
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.50f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_daily_modifier_badge")
                    ) {
                        Text(
                            text = stringResource(R.string.hud_daily_modifier_badge, mod.label.uppercase()),
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarGold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Combo badges, Impact callout banner & Training Mode preset bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (snapshot.p1.comboCount >= 2) {
                        ComboBadge(
                            count = snapshot.p1.comboCount,
                            accent = combatColors.p1Bar,
                            damage = snapshot.p1.comboDamage.toInt()
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (gameMode == GameMode.TRAINING) {
                        TrainingHudBar(
                            activePreset = trainingDummyPreset,
                            showHitboxes = settings.trainingShowHitboxes,
                            lastFrameAdvantage = snapshot.lastFrameAdvantage,
                            lastHitDamage = snapshot.lastHitDamage,
                            comboDamage = snapshot.p1.comboDamage,
                            onPresetChange = onTrainingPresetChange,
                            onToggleHitboxes = onToggleHitboxes,
                            onResetTraining = onResetTraining,
                            onOpenFrameData = { showFrameDataSheet = true },
                            recorderMode = snapshot.trainingRecorderMode,
                            recordedFrames = snapshot.trainingRecordedFrames,
                            recordElapsedFrames = snapshot.trainingRecordElapsedFrames,
                            onToggleRecord = onToggleTrainingRecord,
                            onTogglePlayback = onToggleTrainingPlayback,
                            activeSlot = snapshot.trainingActiveSlot,
                            slotFrameCounts = snapshot.trainingSlotCounts,
                            isRandomPlayback = snapshot.trainingRandomPlayback,
                            onSelectSlot = onSelectTrainingSlot,
                            onToggleRandomPlayback = onToggleTrainingRandomPlayback,
                            onClearSlot = onClearTrainingSlot,
                            dummyRegenEnabled = snapshot.trainingDummyRegenEnabled,
                            onToggleDummyRegen = onToggleDummyRegen,
                            onRefillMeters = onRefillMeters,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 6.dp)
                        )
                    } else {
                        CombatImpactCallout(snapshot = snapshot)
                    }

                    if (snapshot.p2.comboCount >= 2) {
                        ComboBadge(
                            count = snapshot.p2.comboCount,
                            accent = combatColors.p2Bar,
                            damage = snapshot.p2.comboDamage.toInt()
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                }

                if (gameMode == GameMode.TRAINING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        TrainingInputHistoryTape(entries = snapshot.inputHistory)
                        CombatImpactCallout(snapshot = snapshot)
                        snapshot.comboTrial?.let { trialState ->
                            TrainingComboTrialCard(
                                trialState = trialState,
                                clearedTrialIds = clearedTrials,
                                onCycleTrial = onCycleComboTrial,
                                onOpenBrowser = { showTrialBrowser = true }
                            )
                        }
                    }
                    snapshot.frameMeter?.let { meter ->
                        Spacer(modifier = Modifier.height(4.dp))
                        com.example.ui.components.TrainingFrameMeterBar(
                            frameMeter = meter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        )
                    }
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.76f),
                        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.42f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_training_dps_meter")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "COMBO ${snapshot.trainingComboDamage.toInt()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = AetherCyan
                            )
                            Text(
                                text = "PEAK ${snapshot.trainingPeakComboDamage.toInt()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = SolarGold
                            )
                            Text(
                                text = com.example.model.formatTrainingDps(snapshot.trainingComboDps),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = EmeraldGuard
                            )
                            if (snapshot.trainingPeakComboDps > 0f) {
                                Text(
                                    text = "PK ${snapshot.trainingPeakComboDps.toInt()}/s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = VioletPlasma,
                                    modifier = Modifier.testTag("hud_training_peak_dps")
                                )
                            }
                        }
                    }
                } else if (snapshot.isReplayMode && snapshot.inputHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        TrainingInputHistoryTape(entries = snapshot.inputHistory)
                    }
                }
            }

            // Round 1 Fighter Intro Quote Cut-In (non-blocking during MatchPhase.INTRO)
            if (snapshot.phase == com.example.model.MatchPhase.INTRO && snapshot.roundNumber == 1 && !snapshot.isReplayMode) {
                val activeMods = if (snapshot.activeTowerModifiers.isNotEmpty()) snapshot.activeTowerModifiers else customRuleset.modifiers
                val hasAlert = snapshot.stageHazardsActive || activeMods.isNotEmpty() || snapshot.dailyModifier != null
                if (hasAlert) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 86.dp, start = 16.dp, end = 16.dp)
                            .horizontalScroll(rememberScrollState())
                            .testTag("hud_prematch_alert_banner"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (snapshot.stageHazardsActive) {
                            Surface(
                                color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.80f),
                                border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "HAZARD: ${snapshot.stage.mechanic.hazardType.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = CrimsonStrike,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        snapshot.dailyModifier?.let { dm ->
                            Surface(
                                color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.80f),
                                border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "DAILY: ${dm.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = SolarGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        activeMods.forEach { m ->
                            Surface(
                                color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.80f),
                                border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "MOD: ${m.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                val p1Quote = remember(snapshot.p1.fighter.id) {
                    com.example.model.FighterDialogueCatalog.forFighter(snapshot.p1.fighter.id).introLine
                }
                val p2Quote = remember(snapshot.p2.fighter.id) {
                    com.example.model.FighterDialogueCatalog.forFighter(snapshot.p2.fighter.id).introLine
                }
                val showP2 = snapshot.introProgress >= 0.50f
                val speaker = if (showP2) snapshot.p2.fighter else snapshot.p1.fighter
                val quoteText = if (showP2) p2Quote else p1Quote
                val accent = if (showP2) CrimsonStrike else AetherCyan
                Surface(
                    color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.80f),
                    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 52.dp, start = 16.dp, end = 16.dp)
                        .widthIn(max = 520.dp)
                        .testTag("round_intro_quote_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = speaker.name.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            maxLines = 1
                        )
                        Text(
                            text = "\"$quoteText\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Intro Control Legend (auto-dismissed once FIGHTING begins)
            IntroControlLegend(
                phase = snapshot.phase,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )

            // Center Round / Fight / KO Announcement
            snapshot.announcementText?.let { msg ->
                val annColor = when {
                    msg.equals("FIGHT!", ignoreCase = true) -> tokens.accentPrimary
                    "PERFECT" in msg || "FINAL ROUND" in msg -> SolarGold
                    "K.O." in msg || "GUARD BREAK" in msg || "TIME" in msg -> CrimsonStrike
                    "TRAINING" in msg -> EmeraldGuard
                    else -> SolarGold
                }
                Surface(
                    color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.82f),
                    border = BorderStroke(1.dp, annColor.copy(alpha = 0.78f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {
                            scaleX = 0.98f + (ultPulseScale - 0.96f) * 0.45f
                            scaleY = 0.98f + (ultPulseScale - 0.96f) * 0.45f
                        }
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
                        color = annColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 26.dp, vertical = 10.dp)
                    )
                }
            }

            if (snapshot.isReplayMode) {
                Surface(
                    color = tokens.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 74.dp)
                        .testTag("replay_hud_badge")
                ) {
                    Text(
                        text = stringResource(R.string.replay_hud_badge, if (replayPaused) stringResource(R.string.replay_pause) else "${replaySpeed}x"),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                ReplayPlaybackBar(
                    isPaused = replayPaused,
                    speed = replaySpeed,
                    currentFrame = replayCurrentFrame,
                    totalFrames = replayTotalFrames,
                    roundCount = replayRoundCount,
                    showHitboxes = settings.trainingShowHitboxes,
                    onTogglePause = onToggleReplayPause,
                    onStepFrame = onReplayStepFrame,
                    onSelectSpeed = onReplaySelectSpeed,
                    onJumpRound = onReplayJumpRound,
                    onToggleHitboxes = { onToggleHitboxes(!settings.trainingShowHitboxes) },
                    onExit = onExitReplay,
                    bookmarkFrames = replayBookmarks,
                    onToggleBookmark = onToggleReplayBookmark,
                    onJumpBookmark = onReplaySeekFrame,
                    highlightReelActive = replayHighlightReelActive,
                    onToggleHighlightReel = onToggleReplayHighlightReel,
                    onJumpNextBookmark = onJumpNextReplayBookmark,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            } else if (snapshot.isSpectatorMode) {
                val p1HpPct = (snapshot.p1.healthFraction * 100f).toInt().coerceIn(0, 100)
                val p2HpPct = (snapshot.p2.healthFraction * 100f).toInt().coerceIn(0, 100)
                val p1MtrPct = snapshot.p1.ultimateMeter.toInt().coerceIn(0, 100)
                val p2MtrPct = snapshot.p2.ultimateMeter.toInt().coerceIn(0, 100)
                val distMeters = kotlin.math.abs(snapshot.p1.x - snapshot.p2.x)
                Surface(
                    color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.80f),
                    border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp, start = 12.dp, end = 12.dp)
                        .testTag("spectator_control_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "P1 ${snapshot.p1.fighter.name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = AetherCyan,
                                maxLines = 1
                            )
                            Text(
                                text = "HP $p1HpPct% • MTR $p1MtrPct%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = tokens.textPrimary,
                                maxLines = 1
                            )
                        }
                        Surface(
                            color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.72f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1fm", distMeters),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = SolarGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                maxLines = 1
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "P2 ${snapshot.p2.fighter.name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = CrimsonStrike,
                                maxLines = 1
                            )
                            Text(
                                text = "HP $p2HpPct% • MTR $p2MtrPct%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = tokens.textPrimary,
                                maxLines = 1
                            )
                        }
                        Surface(
                            color = if (snapshot.spectatorSpeed == 2) SolarGold.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.72f),
                            border = BorderStroke(0.5.dp, if (snapshot.spectatorSpeed == 2) SolarGold.copy(alpha = 0.7f) else tokens.outline.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("spectator_speed_button")
                                .clickable(onClick = onToggleSpectatorSpeed)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "${snapshot.spectatorSpeed}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (snapshot.spectatorSpeed == 2) SolarGold else tokens.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("spectator_pause_button")
                                .clickable(onClick = onTogglePause)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "PAUSE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VioletPlasma,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = CrimsonStrike.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.62f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("spectator_exit_button")
                                .clickable(onClick = onExitToMenu)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "EXIT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CrimsonStrike,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else if (settings.customTouchLayout.hasCustomPlacements) {
                CustomPlacedTouchControls(
                    p1 = snapshot.p1,
                    settings = settings,
                    customTouchLayout = settings.customTouchLayout,
                    ultPulseScale = ultPulseScale,
                    hudAlpha = hudAlpha,
                    onJoystickMove = onJoystickMove,
                    onJump = onJump,
                    onDodge = onDodge,
                    onSidestep = onSidestep,
                    onBlockChanged = onBlockChanged,
                    onLight = onLight,
                    onHeavy = onHeavy,
                    onSpecial = onSpecial,
                    onExSpecial = onExSpecial,
                    onGrab = onGrab,
                    onBurst = onBurst,
                    onUltimate = onUltimate
                )
            } else {
                val touchScale = (hudScale * settings.touchLayoutPreset.scaleFactor).coerceIn(0.75f, 1.3f)
                val touchSideInset = (4f + settings.touchLayoutPreset.extraHorizontalDp + settings.touchEdgeInsetDp).coerceIn(0f, 96f).dp

                // Bottom-Left Virtual Joystick
                VirtualJoystick(
                    onMove = onJoystickMove,
                    onJump = onJump,
                    onDodge = onDodge,
                    hapticsEnabled = settings.hapticsEnabled,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 6.dp, start = touchSideInset)
                        .alpha(hudAlpha)
                        .graphicsLayer {
                            scaleX = touchScale
                            scaleY = touchScale
                            transformOrigin = TransformOrigin(0f, 1f)
                        }
                )

                // Bottom-Right Action Cluster (Sidestep, EX, Dodge, Throw, Block, Special, Light, Heavy, Ult)
                CombatActionCluster(
                    p1 = snapshot.p1,
                    settings = settings,
                    ultPulseScale = ultPulseScale,
                    onDodge = onDodge,
                    onSidestep = onSidestep,
                    onBlockChanged = onBlockChanged,
                    onLight = onLight,
                    onHeavy = onHeavy,
                    onSpecial = onSpecial,
                    onExSpecial = onExSpecial,
                    onGrab = onGrab,
                    onBurst = onBurst,
                    onUltimate = onUltimate,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 4.dp, end = touchSideInset)
                        .alpha(hudAlpha)
                        .graphicsLayer {
                            scaleX = touchScale
                            scaleY = touchScale
                            transformOrigin = TransformOrigin(1f, 1f)
                        }
                )
            }

            // Compact Bottom-Center Tactical Strip: Drive-Cancel (DC), Tag-Assist (AST), and AUTO badge
            if (!snapshot.isReplayMode && !snapshot.isSpectatorMode && !focusModeEnabled) {
                val dcReady = snapshot.p1.ultimateMeter >= 25f
                val assistReady = snapshot.assistCooldownFraction <= 0f
                val assistAllowed = snapshot.drillScorecard == null
                val strikerName = remember(snapshot.assistFighterId) {
                    if (snapshot.assistFighterId.isNotEmpty()) {
                        com.example.model.FighterCatalog.byId(snapshot.assistFighterId).name.take(3).uppercase()
                    } else "AST"
                }
                val cdPct = ((1f - snapshot.assistCooldownFraction) * 100f).toInt().coerceIn(0, 100)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .alpha(hudAlpha.coerceAtLeast(0.75f)),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (dcReady) tokens.accentPrimary.copy(alpha = 0.24f) else tokens.surface.copy(alpha = if (tokens.isLight) 0.88f else 0.70f),
                        border = BorderStroke(
                            if (dcReady) 1.dp else 0.5.dp,
                            if (dcReady) tokens.accentPrimary else tokens.outline.copy(alpha = 0.48f)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(enabled = dcReady, onClick = onDriveCancel)
                            .testTag("hud_drive_cancel_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = "DC",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                color = if (dcReady) tokens.accentPrimary else tokens.textSecondary.copy(alpha = 0.65f),
                                maxLines = 1
                            )
                        }
                    }
                    if (assistAllowed) {
                        Surface(
                            color = if (assistReady) EmeraldGuard.copy(alpha = 0.24f) else tokens.surface.copy(alpha = if (tokens.isLight) 0.88f else 0.70f),
                            border = BorderStroke(
                                if (assistReady) 1.dp else 0.5.dp,
                                if (assistReady) EmeraldGuard else tokens.outline.copy(alpha = 0.48f)
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(enabled = assistReady, onClick = onAssist)
                                .testTag("hud_assist_button")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = if (assistReady) "AST $strikerName" else "AST $cdPct%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                    color = if (assistReady) EmeraldGuard else tokens.textSecondary.copy(alpha = 0.75f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (settings.autoComboEnabled) {
                        Surface(
                            color = SolarGold.copy(alpha = 0.20f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.80f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("hud_auto_combo_badge")
                        ) {
                            Text(
                                text = "AUTO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                                color = SolarGold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Pre-Fight Rivalry Banter Card during Round 1 camera fly-in
        if (snapshot.introFlyInActive && !snapshot.isReplayMode && !snapshot.isPaused) {
            RivalryBanterBanner(
                p1 = snapshot.p1.fighter,
                p2 = snapshot.p2.fighter,
                customPortraits = customPortraits,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
            )
        }

        // Live Combo Trial beat-window timing grade in Training Lab
        if (gameMode == GameMode.TRAINING && snapshot.trialTimingFeedback != null && !snapshot.isPaused) {
            com.example.ui.components.TrialTimingBarBadge(
                feedback = snapshot.trialTimingFeedback,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
            )
        }

        // Cinematic Ultimate Rage Art letterbox cut-in splash
        if (snapshot.rageArtCutIn.active) {
            com.example.ui.components.RageArtCutInOverlay(state = snapshot.rageArtCutIn)
        }

        // Pause Modal Overlay
        if (snapshot.isPaused && !snapshot.isReplayMode) {
            PauseModalOverlay(
                snapshot = snapshot,
                settings = settings,
                onTogglePause = onTogglePause,
                onOpenFrameData = { showFrameDataSheet = true },
                onOpenControls = { showControlsGuide = true },
                onOpenSettings = onOpenSettings,
                onOpenTouchEditor = onOpenTouchEditor,
                onVisualStyleChange = onVisualStyleChange,
                onSwapFighter = onSwapFighter,
                onSwapStage = onSwapStage,
                onToggleAutoCombo = onToggleAutoCombo,
                onOpenPhotoMode = onOpenPhotoMode,
                onRestart = onRestart,
                onExitToMenu = onExitToMenu
            )
        }

        if (showControlsGuide) {
            ControlsGuideModal(onClose = { showControlsGuide = false })
        }

        if (showTrialBrowser) {
            com.example.ui.components.ComboTrialBrowserModal(
                fighter = snapshot.p1.fighter,
                activeTrialIndex = snapshot.comboTrial?.trialIndex ?: 0,
                clearedTrialIds = clearedTrials,
                onSelectTrial = onSelectComboTrial,
                onClose = { showTrialBrowser = false }
            )
        }

        // Slide-over Frame Data & Move-List Sheet (backed by CombatFrameDataCatalog)
        AnimatedVisibility(
            visible = showFrameDataSheet,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            FrameDataSideSheet(
                fighter = snapshot.p1.fighter,
                opponentFighter = snapshot.p2.fighter,
                onClose = { showFrameDataSheet = false }
            )
        }
    }
}

// Because CombatEngine increments frameTick and decrements calloutFrames together each unpaused step,
// their sum stays constant across a single callout and jumps on every new (including identical) callout.
internal fun calloutHapticKey(
    calloutText: String?,
    calloutFrames: Int,
    frameTick: Long
): String? {
    if (calloutText.isNullOrEmpty() || calloutFrames <= 0) return null
    return "$calloutText:${frameTick + calloutFrames}"
}
