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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CombatSnapshot
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.TrainingDummyPreset
import com.example.model.VisualStyle
import com.example.ui.components.CombatActionCluster
import com.example.ui.components.CombatImpactCallout
import com.example.ui.components.ComboBadge
import com.example.ui.components.ControlsGuideModal
import com.example.ui.components.FighterStatusBar
import com.example.ui.components.FrameDataSideSheet
import com.example.ui.components.IntroControlLegend
import com.example.ui.components.ProjectedFloatingTextLayer
import com.example.ui.components.TimedFloatingText
import com.example.ui.components.TrainingComboTrialCard
import com.example.ui.components.TrainingHudBar
import com.example.ui.components.TrainingInputHistoryTape
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPlasma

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
    onResetTraining: () -> Unit = {},
    clearedTrials: Set<String> = emptySet(),
    onVisualStyleChange: (VisualStyle) -> Unit = {},
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    var showFrameDataSheet by remember { mutableStateOf(false) }
    var showControlsGuide by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val currentHapticsEnabled by rememberUpdatedState(settings.hapticsEnabled)
    val calloutKey = snapshot.calloutText?.takeIf { snapshot.calloutFrames > 0 }
    LaunchedEffect(calloutKey) {
        if (currentHapticsEnabled && calloutKey != null && (
                "COUNTER" in calloutKey || "PARRY" in calloutKey ||
                    "GUARD BREAK" in calloutKey || "TECH" in calloutKey ||
                    "BURST" in calloutKey || "PERFECT" in calloutKey ||
                    "WALL" in calloutKey || "CLASH" in calloutKey
                )
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BackHandler {
        when {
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
                .alpha(hudAlpha)
        ) {
            // Top Bar: Health / Stamina / EX / Guard / Timer / Pause + Training Controls
            Column(modifier = Modifier.align(Alignment.TopCenter)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FighterStatusBar(
                        state = snapshot.p1,
                        isLeft = true,
                        ultScale = ultPulseScale,
                        frameTick = snapshot.frameTick,
                        customPortraits = customPortraits,
                        modifier = Modifier.weight(1f)
                    )

                    // Timer + 48dp accessible Pause button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.9f),
                            border = BorderStroke(
                                1.5.dp,
                                if (gameMode == GameMode.ARCADE && arcadeStageIndex >= 3) SolarGold.copy(alpha = 0.75f) else ObsidianOutline
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.widthIn(min = 66.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (gameMode == GameMode.TRAINING) "∞" else snapshot.timerSeconds.toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (snapshot.timerSeconds <= 15 && gameMode != GameMode.TRAINING) CrimsonStrike else Color.White
                                )
                                val roundLabel = when (gameMode) {
                                    GameMode.TRAINING -> "LAB"
                                    GameMode.ARCADE -> if (arcadeStageIndex >= 3) {
                                        "R${snapshot.roundNumber} • BOSS"
                                    } else {
                                        "R${snapshot.roundNumber} • ${arcadeStageIndex + 1}/4"
                                    }
                                    GameMode.VERSUS -> "R${snapshot.roundNumber}"
                                }
                                Text(
                                    text = roundLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gameMode == GameMode.ARCADE && arcadeStageIndex >= 3) SolarGold else TextSecondary,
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
                        modifier = Modifier.weight(1f)
                    )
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
                            accent = AetherCyan,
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
                            accent = CrimsonStrike,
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
                                onCycleTrial = onCycleComboTrial
                            )
                        }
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

            // Bottom-Left Virtual Joystick
            VirtualJoystick(
                onMove = onJoystickMove,
                onJump = onJump,
                onDodge = onDodge,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 6.dp, start = 4.dp)
                    .graphicsLayer {
                        scaleX = hudScale
                        scaleY = hudScale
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
                    .padding(bottom = 4.dp, end = 4.dp)
                    .graphicsLayer {
                        scaleX = hudScale
                        scaleY = hudScale
                        transformOrigin = TransformOrigin(1f, 1f)
                    }
            )
        }

        // Pause Modal Overlay
        if (snapshot.isPaused) {
            PauseModalOverlay(
                snapshot = snapshot,
                settings = settings,
                onTogglePause = onTogglePause,
                onOpenFrameData = { showFrameDataSheet = true },
                onOpenControls = { showControlsGuide = true },
                onOpenSettings = onOpenSettings,
                onVisualStyleChange = onVisualStyleChange,
                onRestart = onRestart,
                onExitToMenu = onExitToMenu
            )
        }

        if (showControlsGuide) {
            ControlsGuideModal(onClose = { showControlsGuide = false })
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
    onVisualStyleChange: (VisualStyle) -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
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
