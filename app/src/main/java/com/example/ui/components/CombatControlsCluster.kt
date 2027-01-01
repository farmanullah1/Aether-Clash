package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActionType
import com.example.model.CustomTouchLayout
import com.example.model.FighterState
import com.example.model.GameSettings
import com.example.model.TouchControlId
import kotlin.math.roundToInt
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SkyGuard
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun VirtualJoystick(
    onMove: (moveX: Float, crouch: Boolean, up: Boolean) -> Unit,
    onJump: () -> Unit,
    onDodge: () -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalThemeTokens.current
    var anchorX by remember { mutableFloatStateOf(0f) }
    var anchorY by remember { mutableFloatStateOf(0f) }
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var jumpTriggeredInSwipe by remember { mutableStateOf(false) }
    var crouchTriggeredInSwipe by remember { mutableStateOf(false) }
    var lastCenterTapMs by remember { mutableLongStateOf(0L) }
    var inDeadZone by remember { mutableStateOf(false) }
    var wasInDeadZone by remember { mutableStateOf(true) }
    var isPressed by remember { mutableStateOf(false) }
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnJump by rememberUpdatedState(onJump)
    val currentOnDodge by rememberUpdatedState(onDodge)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    Box(
        modifier = modifier
            .size(136.dp)
            .semantics {
                contentDescription = "Movement joystick"
                stateDescription = "Drag to move, flick up to jump, hold down to crouch, double tap center to dodge"
            }
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val baseCenter = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxRadius = size.width * 0.38f
                    val maxAnchorShift = size.width * 0.16f

                    // Clamped floating anchor snaps gently toward initial thumb placement
                    val shiftX = (down.position.x - baseCenter.x).coerceIn(-maxAnchorShift, maxAnchorShift)
                    val shiftY = (down.position.y - baseCenter.y).coerceIn(-maxAnchorShift, maxAnchorShift)
                    anchorX = shiftX
                    anchorY = shiftY
                    val center = Offset(baseCenter.x + shiftX, baseCenter.y + shiftY)
                    isPressed = true

                    val downDistFrac = hypot(down.position.x - baseCenter.x, down.position.y - baseCenter.y) / maxRadius
                    val now = System.currentTimeMillis()
                    if (downDistFrac < 0.28f) {
                        inDeadZone = true
                        wasInDeadZone = true
                        if (now - lastCenterTapMs < 260L) {
                            if (currentHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            currentOnDodge()
                            lastCenterTapMs = 0L
                        } else {
                            lastCenterTapMs = now
                        }
                    } else {
                        inDeadZone = false
                        wasInDeadZone = false
                        lastCenterTapMs = 0L
                    }
                    jumpTriggeredInSwipe = false
                    crouchTriggeredInSwipe = false

                    fun handlePos(pos: Offset) {
                        val dx = (pos.x - center.x).coerceIn(-maxRadius, maxRadius)
                        val dy = (pos.y - center.y).coerceIn(-maxRadius, maxRadius)
                        knobX = dx
                        knobY = dy
                        val normX = (dx / maxRadius).let { if (abs(it) < 0.18f) 0f else it }
                        val normY = dy / maxRadius
                        val nowInDeadZone = hypot(dx, dy) / maxRadius < 0.25f
                        if (wasInDeadZone && !nowInDeadZone && currentHaptics) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        wasInDeadZone = nowInDeadZone
                        inDeadZone = nowInDeadZone
                        val upHeld = normY < -0.50f
                        if (normY < -0.58f && !jumpTriggeredInSwipe) {
                            jumpTriggeredInSwipe = true
                            if (currentHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            currentOnJump()
                        }
                        val crouchHeld = normY > 0.55f
                        if (crouchHeld && !crouchTriggeredInSwipe) {
                            crouchTriggeredInSwipe = true
                            if (currentHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        } else if (!crouchHeld) {
                            crouchTriggeredInSwipe = false
                        }
                        currentOnMove(normX, crouchHeld, upHeld)
                    }

                    try {
                        handlePos(down.position)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            handlePos(change.position)
                            change.consume()
                        }
                    } finally {
                        anchorX = 0f
                        anchorY = 0f
                        knobX = 0f
                        knobY = 0f
                        inDeadZone = false
                        wasInDeadZone = true
                        isPressed = false
                        jumpTriggeredInSwipe = false
                        crouchTriggeredInSwipe = false
                        currentOnMove(0f, false, false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f + anchorX, size.height * 0.5f + anchorY)
            val r = size.width * 0.42f
            val deadZoneR = size.width * 0.38f * 0.25f
            val padFill = if (tokens.isLight) tokens.surface.copy(alpha = if (isPressed) 0.80f else 0.62f)
            else tokens.surface.copy(alpha = if (isPressed) 0.66f else 0.48f)
            val padAccent = tokens.accentPrimary
            drawCircle(color = padFill, radius = r, center = c)
            drawCircle(
                color = if (isPressed) padAccent.copy(alpha = 0.72f) else padAccent.copy(alpha = 0.42f),
                radius = r,
                center = c,
                style = Stroke(width = if (isPressed) 2.2f else 1.6f)
            )
            // Subtle cardinal directional ticks for crisp spatial orientation
            val tickIn = r * 0.78f
            val tickOut = r * 0.94f
            val tickColor = padAccent.copy(alpha = if (isPressed) 0.72f else 0.48f)
            drawLine(tickColor, Offset(c.x, c.y - tickOut), Offset(c.x, c.y - tickIn), strokeWidth = 2f)
            drawLine(tickColor, Offset(c.x, c.y + tickIn), Offset(c.x, c.y + tickOut), strokeWidth = 2f)
            drawLine(tickColor, Offset(c.x - tickOut, c.y), Offset(c.x - tickIn, c.y), strokeWidth = 2f)
            drawLine(tickColor, Offset(c.x + tickIn, c.y), Offset(c.x + tickOut, c.y), strokeWidth = 2f)
            // Subtle upward flick-to-jump chevron indicator
            val chevY = c.y - r * 0.64f
            val chevColor = if (jumpTriggeredInSwipe) SolarGold.copy(alpha = 0.95f) else padAccent.copy(alpha = 0.50f)
            drawLine(chevColor, Offset(c.x - 7f, chevY + 4f), Offset(c.x, chevY - 3f), strokeWidth = 2f)
            drawLine(chevColor, Offset(c.x + 7f, chevY + 4f), Offset(c.x, chevY - 3f), strokeWidth = 2f)
            // Center double-tap dodge zone ring feedback
            drawCircle(
                color = if (inDeadZone) SolarGold.copy(alpha = 0.85f) else tokens.textSecondary.copy(alpha = 0.30f),
                radius = deadZoneR,
                center = c,
                style = Stroke(width = 1.5f)
            )
            // Subtle directional tether line when dragging beyond dead-zone
            if (isPressed && !inDeadZone) {
                drawLine(
                    color = padAccent.copy(alpha = 0.36f),
                    start = c,
                    end = Offset(c.x + knobX, c.y + knobY),
                    strokeWidth = 2.5f
                )
            }
            val thumbColor = when {
                jumpTriggeredInSwipe -> SolarGold
                crouchTriggeredInSwipe -> padAccent.copy(alpha = 0.95f)
                else -> padAccent
            }
            drawCircle(
                color = thumbColor.copy(alpha = if (isPressed) 0.32f else 0.22f),
                radius = size.width * 0.19f,
                center = Offset(c.x + knobX, c.y + knobY)
            )
            drawCircle(
                color = thumbColor.copy(alpha = if (isPressed) 0.96f else 0.82f),
                radius = size.width * 0.132f,
                center = Offset(c.x + knobX, c.y + knobY)
            )
        }
    }
}

@Composable
fun CombatActionCluster(
    p1: FighterState,
    settings: GameSettings,
    ultPulseScale: Float,
    onDodge: () -> Unit,
    onSidestep: (Float) -> Unit,
    onBlockChanged: (Boolean) -> Unit,
    onLight: () -> Unit,
    onHeavy: () -> Unit,
    onSpecial: () -> Unit,
    onExSpecial: () -> Unit,
    onGrab: () -> Unit,
    onUltimate: () -> Unit,
    modifier: Modifier = Modifier,
    onBurst: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalThemeTokens.current
    val darkOnBright = Color(0xFF0A0E17)
    val hapticsEnabled = settings.hapticsEnabled
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Ultimate + Burst + EX + Sidestep utility row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val canBurst = (p1.action == ActionType.HITSTUN || p1.action == ActionType.BLOCKSTUN) && p1.isBurstReady
            if (canBurst) {
                Surface(
                    color = AetherCyan,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
                    modifier = Modifier
                        .scale(ultPulseScale)
                        .height(48.dp)
                        .testTag("btn_burst")
                        .clickable {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onBurst()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = "Aether Burst", tint = darkOnBright)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "BURST",
                            style = MaterialTheme.typography.labelLarge,
                            color = darkOnBright
                        )
                    }
                }
            }
            if (p1.isUltimateReady) {
                Surface(
                    color = SolarGold,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
                    modifier = Modifier
                        .scale(ultPulseScale)
                        .height(48.dp)
                        .testTag("btn_ultimate")
                        .clickable {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onUltimate()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = "Ultimate", tint = darkOnBright)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ULTIMATE",
                            style = MaterialTheme.typography.labelLarge,
                            color = darkOnBright
                        )
                    }
                }
            }

            // 3D Z-Axis Sidestep pair (>= 48dp targets)
            val canSidestep = p1.stamina >= ActionType.SIDESTEP.staminaCost
            SidestepChip(
                label = "STEP IN",
                subLabel = "Q",
                tag = "btn_sidestep_in",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.alpha(if (canSidestep) 1f else 0.58f),
                onTap = { onSidestep(-1f) }
            )
            SidestepChip(
                label = "STEP OUT",
                subLabel = "E",
                tag = "btn_sidestep_out",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.alpha(if (canSidestep) 1f else 0.58f),
                onTap = { onSidestep(1f) }
            )

            // EX Special button (35% meter burst)
            val exReady = p1.isExReady && p1.stamina >= ActionType.EX_SPECIAL.staminaCost
            ArcadeActionButton(
                label = "EX",
                subLabel = "R",
                accent = if (exReady) SolarGold else tokens.outline,
                sizeDp = 50,
                tag = "btn_ex_special",
                heavyHaptic = true,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .alpha(if (exReady) 1f else 0.55f)
                    .then(if (exReady) Modifier.scale(0.95f + (ultPulseScale - 0.96f) * 0.5f) else Modifier),
                onTap = onExSpecial
            )
        }

        // Mid Attack Row: Optional Dodge + Throw/Grab (O) + Block (I) + Special (L)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (settings.dedicatedDodgeButton) {
                val canDodge = p1.stamina >= ActionType.DODGE.staminaCost
                ArcadeActionButton(
                    label = "DODGE",
                    subLabel = "SHF",
                    accent = SkyGuard,
                    sizeDp = 52,
                    tag = "btn_dodge",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.alpha(if (canDodge) 1f else 0.58f),
                    onTap = onDodge
                )
            }
            val canGrab = p1.stamina >= ActionType.GRAB.staminaCost
            ArcadeActionButton(
                label = "THROW",
                subLabel = "O",
                accent = VioletPlasma,
                sizeDp = 52,
                tag = "btn_grab",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.alpha(if (canGrab) 1f else 0.58f),
                onTap = onGrab
            )
            HoldActionButton(
                label = "BLOCK",
                subLabel = "I",
                accent = EmeraldGuard,
                sizeDp = 56,
                tag = "btn_block",
                hapticsEnabled = hapticsEnabled,
                onHoldChanged = onBlockChanged
            )
            val canSpecial = p1.stamina >= ActionType.SPECIAL.staminaCost
            ArcadeActionButton(
                label = "SPECIAL",
                subLabel = "L",
                accent = SolarGold,
                sizeDp = 60,
                tag = "btn_special",
                heavyHaptic = true,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.alpha(if (canSpecial) 1f else 0.58f),
                onTap = onSpecial
            )
        }

        // Bottom Attack Row: Light (J) + Heavy (K)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ArcadeActionButton(
                label = "LIGHT",
                subLabel = "J",
                accent = AetherCyan,
                sizeDp = 62,
                tag = "btn_light",
                hapticsEnabled = hapticsEnabled,
                onTap = onLight
            )
            val canHeavy = p1.stamina >= ActionType.HEAVY.staminaCost
            ArcadeActionButton(
                label = "HEAVY",
                subLabel = "K",
                accent = CrimsonStrike,
                sizeDp = 66,
                tag = "btn_heavy",
                heavyHaptic = true,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.alpha(if (canHeavy) 1f else 0.58f),
                onTap = onHeavy
            )
        }
    }
}

@Composable
private fun SidestepChip(
    label: String,
    subLabel: String,
    tag: String,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val tokens = LocalThemeTokens.current
    val currentOnTap by rememberUpdatedState(onTap)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    Surface(
        color = if (pressed) SkyGuard.copy(alpha = 0.28f) else tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.74f),
        border = BorderStroke(if (pressed) 1.dp else 0.75.dp, SkyGuard.copy(alpha = if (pressed) 0.95f else 0.65f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .scale(if (pressed) 0.94f else 1f)
            .height(48.dp)
            .testTag(tag)
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick(label = label) {
                    currentOnTap()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    if (currentHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnTap()
                    down.consume()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                maxLines = 1
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SkyGuard,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ArcadeActionButton(
    label: String,
    subLabel: String,
    accent: Color,
    sizeDp: Int,
    tag: String,
    modifier: Modifier = Modifier,
    heavyHaptic: Boolean = false,
    hapticsEnabled: Boolean = true,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val tokens = LocalThemeTokens.current
    val currentOnTap by rememberUpdatedState(onTap)
    val currentHeavy by rememberUpdatedState(heavyHaptic)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    Surface(
        color = if (pressed) accent.copy(alpha = 0.34f) else tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.74f),
        border = BorderStroke(if (pressed) 1.5.dp else 1.dp, accent.copy(alpha = if (pressed) 1f else 0.72f)),
        shape = CircleShape,
        modifier = modifier
            .scale(if (pressed) 0.92f else 1f)
            .size(sizeDp.coerceAtLeast(48).dp)
            .testTag(tag)
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick(label = label) {
                    currentOnTap()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    if (currentHaptics) {
                        haptic.performHapticFeedback(
                            if (currentHeavy) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                    }
                    currentOnTap()
                    down.consume()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    subLabel: String,
    accent: Color,
    sizeDp: Int,
    tag: String,
    hapticsEnabled: Boolean = true,
    onHoldChanged: (Boolean) -> Unit
) {
    var held by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val tokens = LocalThemeTokens.current
    val currentOnHoldChanged by rememberUpdatedState(onHoldChanged)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    Surface(
        color = if (held) accent.copy(alpha = 0.35f) else tokens.surface.copy(alpha = if (tokens.isLight) 0.90f else 0.74f),
        border = BorderStroke(if (held) 1.5.dp else 1.dp, accent.copy(alpha = if (held) 1f else 0.72f)),
        shape = CircleShape,
        modifier = Modifier
            .scale(if (held) 0.92f else 1f)
            .size(sizeDp.coerceAtLeast(48).dp)
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    held = true
                    if (currentHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnHoldChanged(true)
                    down.consume()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                        }
                    } finally {
                        held = false
                        currentOnHoldChanged(false)
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$label ($subLabel)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.textPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * Renders live combat touch controls at normalized coordinates from [CustomTouchLayout]
 * when the player has customized button positions in the Freeform Touch Layout Editor.
 */
@Composable
fun CustomPlacedTouchControls(
    p1: FighterState,
    settings: GameSettings,
    customTouchLayout: CustomTouchLayout,
    ultPulseScale: Float,
    hudAlpha: Float,
    onJoystickMove: (moveX: Float, crouch: Boolean, up: Boolean) -> Unit,
    onJump: () -> Unit,
    onDodge: () -> Unit,
    onSidestep: (Float) -> Unit,
    onBlockChanged: (Boolean) -> Unit,
    onLight: () -> Unit,
    onHeavy: () -> Unit,
    onSpecial: () -> Unit,
    onExSpecial: () -> Unit,
    onGrab: () -> Unit,
    onBurst: () -> Unit,
    onUltimate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalThemeTokens.current
    val darkOnBright = Color(0xFF0A0E17)
    val hapticsEnabled = settings.hapticsEnabled
    val preset = settings.touchLayoutPreset

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .alpha(hudAlpha)
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        @Composable
        fun placeAt(
            id: TouchControlId,
            baseSizeDp: Float,
            content: @Composable (scale: Float) -> Unit
        ) {
            val placement = customTouchLayout.placementFor(id, preset)
            val scaledSizePx = with(density) { (baseSizeDp * placement.scale).coerceAtLeast(48f).dp.toPx() }
            Box(
                modifier = Modifier.offset {
                    IntOffset(
                        x = (placement.xPercent * widthPx - scaledSizePx / 2f).roundToInt(),
                        y = (placement.yPercent * heightPx - scaledSizePx / 2f).roundToInt()
                    )
                }
            ) {
                content(placement.scale)
            }
        }

        placeAt(TouchControlId.JOYSTICK, 136f) { s ->
            VirtualJoystick(
                onMove = onJoystickMove,
                onJump = onJump,
                onDodge = onDodge,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.scale(s)
            )
        }

        val canSidestep = p1.stamina >= ActionType.SIDESTEP.staminaCost
        placeAt(TouchControlId.SIDESTEP_IN, 54f) { s ->
            SidestepChip(
                label = "STEP IN",
                subLabel = "Q",
                tag = "btn_sidestep_in",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .scale(s)
                    .alpha(if (canSidestep) 1f else 0.58f),
                onTap = { onSidestep(-1f) }
            )
        }
        placeAt(TouchControlId.SIDESTEP_OUT, 54f) { s ->
            SidestepChip(
                label = "STEP OUT",
                subLabel = "E",
                tag = "btn_sidestep_out",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .scale(s)
                    .alpha(if (canSidestep) 1f else 0.58f),
                onTap = { onSidestep(1f) }
            )
        }

        val canBurst = (p1.action == ActionType.HITSTUN || p1.action == ActionType.BLOCKSTUN) && p1.isBurstReady
        if (canBurst) {
            placeAt(TouchControlId.BURST, 56f) { s ->
                Surface(
                    color = AetherCyan,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
                    modifier = Modifier
                        .scale(s * ultPulseScale)
                        .height(48.dp)
                        .testTag("btn_burst")
                        .clickable {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onBurst()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = "Aether Burst", tint = darkOnBright)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BURST", style = MaterialTheme.typography.labelLarge, color = darkOnBright)
                    }
                }
            }
        }

        if (p1.isUltimateReady) {
            placeAt(TouchControlId.ULTIMATE, 64f) { s ->
                Surface(
                    color = SolarGold,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
                    modifier = Modifier
                        .scale(s * ultPulseScale)
                        .height(48.dp)
                        .testTag("btn_ultimate")
                        .clickable {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onUltimate()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = "Ultimate", tint = darkOnBright)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ULTIMATE", style = MaterialTheme.typography.labelLarge, color = darkOnBright)
                    }
                }
            }
        }

        val exReady = p1.isExReady && p1.stamina >= ActionType.EX_SPECIAL.staminaCost
        placeAt(TouchControlId.EX_SPECIAL, 50f) { s ->
            ArcadeActionButton(
                label = "EX",
                subLabel = "R",
                accent = if (exReady) SolarGold else tokens.outline,
                sizeDp = 50,
                tag = "btn_ex_special",
                heavyHaptic = true,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .scale(s)
                    .alpha(if (exReady) 1f else 0.55f),
                onTap = onExSpecial
            )
        }

        if (settings.dedicatedDodgeButton) {
            val canDodge = p1.stamina >= ActionType.DODGE.staminaCost
            placeAt(TouchControlId.DODGE, 52f) { s ->
                ArcadeActionButton(
                    label = "DODGE",
                    subLabel = "SHF",
                    accent = SkyGuard,
                    sizeDp = 52,
                    tag = "btn_dodge",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .scale(s)
                        .alpha(if (canDodge) 1f else 0.58f),
                    onTap = onDodge
                )
            }
        }

        val canGrab = p1.stamina >= ActionType.GRAB.staminaCost
        placeAt(TouchControlId.GRAB, 52f) { s ->
            ArcadeActionButton(
                label = "THROW",
                subLabel = "O",
                accent = VioletPlasma,
                sizeDp = 52,
                tag = "btn_grab",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .scale(s)
                    .alpha(if (canGrab) 1f else 0.58f),
                onTap = onGrab
            )
        }

        placeAt(TouchControlId.BLOCK, 56f) { s ->
            Box(modifier = Modifier.scale(s)) {
                HoldActionButton(
                    label = "BLOCK",
                    subLabel = "I",
                    accent = EmeraldGuard,
                    sizeDp = 56,
                    tag = "btn_block",
                    hapticsEnabled = hapticsEnabled,
                    onHoldChanged = onBlockChanged
                )
            }
        }

        val canSpecial = p1.stamina >= ActionType.SPECIAL.staminaCost
        placeAt(TouchControlId.SPECIAL, 60f) { s ->
            ArcadeActionButton(
                label = "SPECIAL",
                subLabel = "L",
                accent = SolarGold,
                sizeDp = 60,
                tag = "btn_special",
                heavyHaptic = true,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .scale(s)
                    .alpha(if (canSpecial) 1f else 0.58f),
                onTap = onSpecial
            )
        }

        placeAt(TouchControlId.LIGHT, 62f) { s ->
            ArcadeActionButton(
                label = "LIGHT",
                subLabel = "J",
                accent = AetherCyan,
                sizeDp = 62,
                tag = "btn_light",
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.scale(s),
                onTap = onLight
            )
        }

        val canHeavy = p1.stamina >= ActionType.HEAVY.staminaCost
        placeAt(TouchControlId.HEAVY, 66f) { s ->
            ArcadeActionButton(
                label = "HEAVY",
                subLabel = "K",
                accent = CrimsonStrike,
                sizeDp = 66,
                tag = "btn_heavy",
                heavyHaptic = true,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier
                    .scale(s)
                    .alpha(if (canHeavy) 1f else 0.58f),
                onTap = onHeavy
            )
        }
    }
}

