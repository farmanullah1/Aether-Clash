package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CustomTouchLayout
import com.example.model.TouchControlId
import com.example.model.TouchControlPlacement
import com.example.model.TouchLayoutPreset
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma
import kotlin.math.roundToInt

/**
 * Interactive freeform drag editor for virtual touch controls.
 * Coordinates are stored normalized [0..1] inside the safe container so layouts stay valid
 * across portrait/landscape rotation, foldables, and tablets.
 */
@Composable
fun TouchLayoutEditorOverlay(
    initialLayout: CustomTouchLayout,
    preset: TouchLayoutPreset,
    hudOpacity: Float,
    onSave: (CustomTouchLayout) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }
    val tokens = LocalThemeTokens.current
    val haptic = LocalHapticFeedback.current

    var draftLayout by remember(initialLayout, preset) {
        mutableStateOf(
            if (initialLayout.hasCustomPlacements) initialLayout else initialLayout.materializeFromPreset(preset)
        )
    }
    var selectedControl by remember { mutableStateOf(TouchControlId.LIGHT) }
    val selectedPlacement = draftLayout.placementFor(selectedControl, preset)

    fun nudgeSelected(dx: Float, dy: Float) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val cur = draftLayout.placementFor(selectedControl, preset)
        val prevSnap = draftLayout.snapToGrid
        val rawNext = cur.copy(
            xPercent = (cur.xPercent + dx).coerceIn(0.05f, 0.95f),
            yPercent = (cur.yPercent + dy).coerceIn(0.12f, 0.95f)
        )
        draftLayout = if (prevSnap) {
            draftLayout.copy(snapToGrid = false).withPlacement(selectedControl, rawNext).copy(snapToGrid = true)
        } else {
            draftLayout.withPlacement(selectedControl, rawNext)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = if (tokens.isLight) 0.90f else 0.88f))
            .testTag("touch_layout_editor_overlay")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            // Alignment snap grid overlay + center crosshair guides
            if (draftLayout.snapToGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 0.05f
                    val gridColor = tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.16f else 0.12f)
                    var x = step
                    while (x < 1f) {
                        val px = size.width * x
                        drawLine(
                            color = gridColor,
                            start = Offset(px, 0f),
                            end = Offset(px, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = step
                    while (y < 1f) {
                        val py = size.height * y
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, py),
                            end = Offset(size.width, py),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                    val guideColor = SolarGold.copy(alpha = if (tokens.isLight) 0.45f else 0.34f)
                    drawLine(
                        color = guideColor,
                        start = Offset(size.width * 0.5f, 0f),
                        end = Offset(size.width * 0.5f, size.height),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 2f
                    )
                    drawCircle(
                        color = guideColor,
                        radius = 6f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
            }

            // Top compact toolbar
            Surface(
                color = tokens.surface.copy(alpha = 0.94f),
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.6f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = AetherDimens.Space12, vertical = AetherDimens.Space8)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = AetherDimens.Space12, vertical = AetherDimens.Space8),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.touch_editor_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.accentPrimary
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridOn,
                                contentDescription = null,
                                tint = if (draftLayout.snapToGrid) tokens.accentPrimary else tokens.textSecondary.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_snap_grid),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textPrimary
                            )
                            Switch(
                                checked = draftLayout.snapToGrid,
                                onCheckedChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    draftLayout = draftLayout.copy(snapToGrid = it)
                                },
                                modifier = Modifier.testTag("touch_editor_snap_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.touch_editor_scale_label,
                                selectedControl.shortLabel,
                                (selectedPlacement.scale * 100f).roundToInt()
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarGold
                        )
                        Slider(
                            value = selectedPlacement.scale,
                            onValueChange = { nextScale ->
                                draftLayout = draftLayout.withPlacement(
                                    selectedControl,
                                    selectedPlacement.copy(scale = nextScale)
                                )
                            },
                            valueRange = TouchControlPlacement.MIN_SCALE..TouchControlPlacement.MAX_SCALE,
                            colors = SliderDefaults.colors(
                                thumbColor = SolarGold,
                                activeTrackColor = SolarGold,
                                inactiveTrackColor = tokens.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("touch_editor_scale_slider")
                        )
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            },
                            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("touch_editor_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draftLayout = CustomTouchLayout(
                                    placements = emptyMap(),
                                    snapToGrid = draftLayout.snapToGrid
                                ).materializeFromPreset(preset)
                            },
                            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("touch_editor_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_reset_preset),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSave(draftLayout)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("touch_editor_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_save),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }

            // Draggable normalized controls
            TouchControlId.entries.forEach { control ->
                val placement = draftLayout.placementFor(control, preset)
                val isSelected = control == selectedControl
                val baseDp = if (control == TouchControlId.JOYSTICK) 96.dp else 52.dp
                val visualSize = (baseDp * placement.scale).coerceAtLeast(48.dp)
                val visualSizePx = with(density) { visualSize.toPx() }
                val accent = controlAccent(control)
                val dragDesc = stringResource(R.string.touch_editor_control_cd, control.shortLabel)

                Surface(
                    color = (if (isSelected) accent else tokens.elevated).copy(alpha = (hudOpacity * 0.72f).coerceIn(0.42f, 0.94f)),
                    border = BorderStroke(
                        if (isSelected) AetherDimens.StrokeFocus else 0.75.dp,
                        if (isSelected) tokens.textPrimary else accent.copy(alpha = 0.78f)
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (placement.xPercent * widthPx - visualSizePx / 2f).roundToInt(),
                                y = (placement.yPercent * heightPx - visualSizePx / 2f).roundToInt()
                            )
                        }
                        .minimumInteractiveComponentSize()
                        .size(visualSize)
                        .semantics { contentDescription = dragDesc }
                        .testTag("touch_editor_node_${control.name.lowercase()}")
                        .clickable {
                            selectedControl = control
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .pointerInput(control, draftLayout.snapToGrid, widthPx, heightPx) {
                            detectDragGestures(
                                onDragStart = {
                                    selectedControl = control
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val current = draftLayout.placementFor(control, preset)
                                val nextX = current.xPercent + dragAmount.x / widthPx
                                val nextY = current.yPercent + dragAmount.y / heightPx
                                draftLayout = draftLayout.withPlacement(
                                    control,
                                    current.copy(xPercent = nextX, yPercent = nextY)
                                )
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = control.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) Color(0xFF0A0E17) else tokens.textPrimary
                        )
                    }
                }
            }

            // Bottom fine-nudge & coordinate readout bar
            Surface(
                color = tokens.surface.copy(alpha = 0.92f),
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.58f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AetherDimens.Space8)
                    .testTag("touch_editor_nudge_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = AetherDimens.Space12, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${selectedControl.shortLabel}  X ${(selectedPlacement.xPercent * 100f).roundToInt()}%  Y ${(selectedPlacement.yPercent * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    IconButton(
                        onClick = { nudgeSelected(-0.01f, 0f) },
                        modifier = Modifier.size(48.dp).testTag("touch_editor_nudge_left")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Nudge left", tint = tokens.accentPrimary)
                    }
                    IconButton(
                        onClick = { nudgeSelected(0f, -0.01f) },
                        modifier = Modifier.size(48.dp).testTag("touch_editor_nudge_up")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Nudge up", tint = tokens.accentPrimary)
                    }
                    IconButton(
                        onClick = { nudgeSelected(0f, 0.01f) },
                        modifier = Modifier.size(48.dp).testTag("touch_editor_nudge_down")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Nudge down", tint = tokens.accentPrimary)
                    }
                    IconButton(
                        onClick = { nudgeSelected(0.01f, 0f) },
                        modifier = Modifier.size(48.dp).testTag("touch_editor_nudge_right")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nudge right", tint = tokens.accentPrimary)
                    }
                }
            }
        }
    }
}

private fun controlAccent(id: TouchControlId): Color = when (id) {
    TouchControlId.JOYSTICK, TouchControlId.SIDESTEP_IN, TouchControlId.SIDESTEP_OUT -> AetherCyan
    TouchControlId.LIGHT, TouchControlId.HEAVY -> CrimsonStrike
    TouchControlId.SPECIAL, TouchControlId.EX_SPECIAL -> VioletPlasma
    TouchControlId.ULTIMATE, TouchControlId.BURST -> SolarGold
    TouchControlId.BLOCK, TouchControlId.DODGE, TouchControlId.GRAB -> EmeraldGuard
}
