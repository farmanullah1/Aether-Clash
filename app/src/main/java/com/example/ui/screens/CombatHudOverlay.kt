package com.example.ui.screens

import android.graphics.Bitmap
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
import com.example.ui.components.ProjectedFloatingTextLayer
import com.example.ui.components.ReplayPlaybackBar
import com.example.ui.components.TimedFloatingText
import com.example.ui.components.TrainingComboTrialCard
import com.example.ui.components.TrainingHudBar
import com.example.ui.components.TrainingInputHistoryTape
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalCombatColors
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.model.HapticFeedbackPolicy
import com.example.model.HapticImpactKind
import com.example.ui.theme.TextSecondary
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
    onSwapStage: () -> Unit = {}
) {
    var showFrameDataSheet by remember { mutableStateOf(false) }
    var showControlsGuide by remember { mutableStateOf(false) }
    var showTrialBrowser by remember { mutableStateOf(false) }
    val combatColors = LocalCombatColors.current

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
                                ObsidianVoid.copy(alpha = 0.85f),
                                caster.accentColor.copy(alpha = 0.35f),
                                ObsidianVoid.copy(alpha = 0.85f)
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
                            color = ObsidianSurface.copy(alpha = 0.9f),
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    gameMode == GameMode.ARCADE && arcadeStageIndex >= 3 -> SolarGold.copy(alpha = 0.75f)
                                    gameMode == GameMode.TOURNAMENT -> SolarGold.copy(alpha = 0.85f)
                                    gameMode == GameMode.SURVIVAL -> EmeraldGuard.copy(alpha = 0.8f)
                                    else -> ObsidianOutline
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
                                    color = if (snapshot.timerSeconds <= 15 && !timerInfinite) CrimsonStrike else Color.White
                                )
                                val roundLabel = when (gameMode) {
                                    GameMode.TRAINING -> "LAB"
                                    GameMode.ARCADE -> if (arcadeStageIndex >= 3) {
                                        "R${snapshot.roundNumber} • BOSS"
                                    } else {
                                        "R${snapshot.roundNumber} • ${arcadeStageIndex + 1}/4"
                                    }
                                    GameMode.SURVIVAL -> stringResource(
                                        R.string.hud_survival_tier,
                                        stringResource(R.string.hud_survival_wave, survivalWave),
                                        survivalDifficulty.label.uppercase().take(4)
                                    )
                                    GameMode.TOURNAMENT -> "R${snapshot.roundNumber} • ${(tournamentRoundLabel ?: "TRN").take(3)}"
                                    GameMode.CHALLENGE_TOWER -> "R${snapshot.roundNumber} • TWR"
                                    GameMode.VERSUS -> if (snapshot.isSpectatorMode) "CPU•R${snapshot.roundNumber}" else "R${snapshot.roundNumber}"
                                }
                                Text(
                                    text = roundLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        gameMode == GameMode.ARCADE && arcadeStageIndex >= 3 -> SolarGold
                                        gameMode == GameMode.TOURNAMENT || gameMode == GameMode.CHALLENGE_TOWER -> SolarGold
                                        gameMode == GameMode.SURVIVAL -> EmeraldGuard
                                        snapshot.isSpectatorMode -> VioletPlasma
                                        else -> TextSecondary
                                    },
                                    maxLines = 1
                                )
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
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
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

                if (snapshot.isSpectatorMode) {
                    Surface(
                        color = VioletPlasma.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, VioletPlasma),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_spectator_badge")
                    ) {
                        Text(
                            text = "SPECTATOR • CPU VS CPU • ${snapshot.spectatorSpeed}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (snapshot.activeTowerFloorNumber > 0) {
                    Row(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_tower_modifiers_row"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SolarGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, SolarGold),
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
                                color = VioletPlasma.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.85f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = mod.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = Color.White,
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
                        color = ObsidianVoid.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, EmeraldGuard),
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
                                    .background(ObsidianElevated, RoundedCornerShape(3.dp))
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
                } else if (snapshot.p1.action == com.example.model.ActionType.HITSTUN && snapshot.p1.isBurstReady && !snapshot.isSpectatorMode) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, AetherCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_burst_breaker_prompt")
                    ) {
                        Text(
                            text = "BURST READY • BREAK COMBO",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = AetherCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                snapshot.drillScorecard?.let { sc ->
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.88f),
                        border = BorderStroke(1.2.dp, if (sc.lastSuccessFrames > 0) EmeraldGuard else AetherCyan.copy(alpha = 0.78f)),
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
                                color = if (sc.lastSuccessFrames > 0) EmeraldGuard else AetherCyan,
                                maxLines = 1
                            )
                            Text(
                                text = "HIT ${sc.landed}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "STREAK ${sc.streak}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = SolarGold
                            )
                            Text(
                                text = "BEST ${sc.bestStreak}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondary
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
                if (snapshot.p1.comboCount >= 2 && snapshot.comboDamageScalingPct < 100) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.78f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("hud_combo_scaling_badge")
                    ) {
                        Text(
                            text = "${snapshot.p1.comboCount} HIT • SCALE ${snapshot.comboDamageScalingPct}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                snapshot.dailyModifier?.let { mod ->
                    Surface(
                        color = ObsidianSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.72f)),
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
                        color = ObsidianVoid.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.5f)),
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
                                color = CrimsonStrike.copy(alpha = 0.28f),
                                border = BorderStroke(1.2.dp, CrimsonStrike),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "HAZARD: ${snapshot.stage.mechanic.hazardType.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        snapshot.dailyModifier?.let { dm ->
                            Surface(
                                color = SolarGold.copy(alpha = 0.24f),
                                border = BorderStroke(1.2.dp, SolarGold),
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
                                color = VioletPlasma.copy(alpha = 0.28f),
                                border = BorderStroke(1.2.dp, VioletPlasma),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "MOD: ${m.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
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
                    color = ObsidianVoid.copy(alpha = 0.86f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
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
                            color = Color.White,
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
                    msg.equals("FIGHT!", ignoreCase = true) -> AetherCyan
                    "PERFECT" in msg || "FINAL ROUND" in msg -> SolarGold
                    "K.O." in msg || "GUARD BREAK" in msg || "TIME" in msg -> CrimsonStrike
                    "TRAINING" in msg -> EmeraldGuard
                    else -> SolarGold
                }
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.86f),
                    border = BorderStroke(2.dp, annColor.copy(alpha = 0.88f)),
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
                    color = ObsidianSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 74.dp)
                        .testTag("replay_hud_badge")
                ) {
                    Text(
                        text = stringResource(R.string.replay_hud_badge, if (replayPaused) stringResource(R.string.replay_pause) else "${replaySpeed}x"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherCyan,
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
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            } else if (snapshot.isSpectatorMode) {
                val p1HpPct = (snapshot.p1.healthFraction * 100f).toInt().coerceIn(0, 100)
                val p2HpPct = (snapshot.p2.healthFraction * 100f).toInt().coerceIn(0, 100)
                val p1MtrPct = snapshot.p1.ultimateMeter.toInt().coerceIn(0, 100)
                val p2MtrPct = snapshot.p2.ultimateMeter.toInt().coerceIn(0, 100)
                val distMeters = kotlin.math.abs(snapshot.p1.x - snapshot.p2.x)
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, VioletPlasma.copy(alpha = 0.85f)),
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
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, ObsidianOutline)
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
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        Surface(
                            color = if (snapshot.spectatorSpeed == 2) SolarGold.copy(alpha = 0.24f) else ObsidianElevated,
                            border = BorderStroke(1.dp, if (snapshot.spectatorSpeed == 2) SolarGold else ObsidianOutline),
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
                                    color = if (snapshot.spectatorSpeed == 2) SolarGold else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, VioletPlasma),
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
                            color = CrimsonStrike.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.8f)),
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

@Composable
private fun PauseModalOverlay(
    snapshot: CombatSnapshot,
    settings: GameSettings,
    onTogglePause: () -> Unit,
    onOpenFrameData: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTouchEditor: () -> Unit,
    onVisualStyleChange: (VisualStyle) -> Unit,
    onSwapFighter: () -> Unit = {},
    onSwapStage: () -> Unit = {},
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val matchupTip = remember(snapshot.p1.fighter.id, snapshot.p2.fighter.id) {
        com.example.model.FighterMatchupTipsCatalog.tipFor(snapshot.p1.fighter, snapshot.p2.fighter)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(min = 300.dp, max = 350.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PAUSED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "${snapshot.p1.fighter.name} vs ${snapshot.p2.fighter.name} • ${snapshot.stage.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pause_matchup_tip_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            text = "${matchupTip.headline} • ${matchupTip.dangerRange.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AetherCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = matchupTip.advice,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onTogglePause,
                    colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RESUME", style = MaterialTheme.typography.labelLarge)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFrameData,
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_frame_data_button")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = SolarGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("FRAMES", style = MaterialTheme.typography.labelSmall, color = SolarGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenControls,
                        border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_controls_button")
                    ) {
                        Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = VioletPlasma, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("GUIDE", style = MaterialTheme.typography.labelSmall, color = VioletPlasma, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SETUP", style = MaterialTheme.typography.labelSmall, color = AetherCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val styles = VisualStyle.entries
                        val nextStyle = styles[(styles.indexOf(settings.visualStyle) + 1) % styles.size]
                        onVisualStyleChange(nextStyle)
                    },
                    border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_style_button")
                ) {
                    Text(
                        text = "STYLE: ${settings.visualStyle.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletPlasma
                    )
                }
                OutlinedButton(
                    onClick = onOpenTouchEditor,
                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_edit_touch_button")
                ) {
                    Text(
                        text = stringResource(R.string.pause_edit_touch),
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherCyan
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onSwapFighter,
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.72f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_swap_fighter_button")
                    ) {
                        Text("FIGHTER", style = MaterialTheme.typography.labelSmall, color = SolarGold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSwapStage,
                        border = BorderStroke(1.dp, EmeraldGuard.copy(alpha = 0.72f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_swap_stage_button")
                    ) {
                        Text("ARENA", style = MaterialTheme.typography.labelSmall, color = EmeraldGuard, maxLines = 1)
                    }
                }
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RESTART MATCH", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onExitToMenu,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike.copy(alpha = 0.85f), contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_exit_button")
                ) {
                    Text("EXIT TO MENU", style = MaterialTheme.typography.labelLarge)
                }
            }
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
