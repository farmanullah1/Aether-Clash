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
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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

    var draftLayout by remember(initialLayout, preset) {
        mutableStateOf(
            if (initialLayout.hasCustomPlacements) initialLayout else initialLayout.materializeFromPreset(preset)
        )
    }
    var selectedControl by remember { mutableStateOf(TouchControlId.LIGHT) }
    val selectedPlacement = draftLayout.placementFor(selectedControl, preset)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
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

            // Alignment snap grid overlay
            if (draftLayout.snapToGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 0.05f
                    var x = step
                    while (x < 1f) {
                        val px = size.width * x
                        drawLine(
                            color = AetherCyan.copy(alpha = 0.12f),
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
                            color = AetherCyan.copy(alpha = 0.12f),
                            start = Offset(0f, py),
                            end = Offset(size.width, py),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }
            }

            // Top compact toolbar
            Surface(
                color = ObsidianSurface.copy(alpha = 0.90f),
                border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.6f)),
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
                                color = AetherCyan
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridOn,
                                contentDescription = null,
                                tint = if (draftLayout.snapToGrid) AetherCyan else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_snap_grid),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                            Switch(
                                checked = draftLayout.snapToGrid,
                                onCheckedChange = { draftLayout = draftLayout.copy(snapToGrid = it) },
                                modifier = Modifier.testTag("touch_editor_snap_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space12),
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
                                inactiveTrackColor = ObsidianOutline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("touch_editor_scale_slider")
                        )
                        OutlinedButton(
                            onClick = {
                                draftLayout = CustomTouchLayout(
                                    placements = emptyMap(),
                                    snapToGrid = draftLayout.snapToGrid
                                ).materializeFromPreset(preset)
                            },
                            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("touch_editor_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.touch_editor_reset_preset),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                        Button(
                            onClick = { onSave(draftLayout) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AetherCyan,
                                contentColor = ObsidianVoid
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
                                modifier = Modifier.padding(start = 6.dp)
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
                    color = (if (isSelected) accent else ObsidianElevated).copy(alpha = (hudOpacity * 0.65f).coerceIn(0.35f, 0.92f)),
                    border = BorderStroke(
                        if (isSelected) AetherDimens.StrokeFocus else 0.5.dp,
                        if (isSelected) Color.White else accent.copy(alpha = 0.72f)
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
                        .clickable { selectedControl = control }
                        .pointerInput(control, draftLayout.snapToGrid, widthPx, heightPx) {
                            detectDragGestures(
                                onDragStart = { selectedControl = control }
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
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) ObsidianVoid else TextPrimary
                        )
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
