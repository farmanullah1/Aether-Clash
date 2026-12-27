package com.example.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.ControlBindings
import com.example.model.TouchLayoutPreset
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ControlRemapSection(
    bindings: ControlBindings,
    touchLayoutPreset: TouchLayoutPreset,
    touchEdgeInsetDp: Float,
    onSelectTouchPreset: (TouchLayoutPreset) -> Unit,
    onTouchEdgeInsetChange: (Float) -> Unit,
    onPersistSettings: () -> Unit,
    onRebindAction: (BindingProfile, BindableAction, Int) -> BindableAction?,
    onResetProfile: (BindingProfile) -> Unit,
    isCustomTouchLayout: Boolean = false,
    onOpenTouchEditor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeProfile by remember { mutableStateOf(BindingProfile.P1_KEYBOARD) }
    var capturingAction by remember { mutableStateOf<BindableAction?>(null) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_controls_title),
            style = MaterialTheme.typography.titleMedium,
            color = SolarGold
        )

        // Touch layout preset selector
        Surface(
            color = ObsidianElevated.copy(alpha = 0.88f),
            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_touch_preset_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TouchLayoutPreset.entries.forEach { preset ->
                        val selected = preset == touchLayoutPreset
                        val label = when (preset) {
                            TouchLayoutPreset.DEFAULT -> stringResource(R.string.settings_touch_preset_default)
                            TouchLayoutPreset.COMPACT_INNER -> stringResource(R.string.settings_touch_preset_compact)
                            TouchLayoutPreset.WIDE_TABLET -> stringResource(R.string.settings_touch_preset_wide)
                        }
                        Surface(
                            color = if (selected) AetherCyan.copy(alpha = 0.20f) else ObsidianSurface.copy(alpha = 0.84f),
                            border = BorderStroke(
                                if (selected) 0.75.dp else 0.5.dp,
                                if (selected) AetherCyan.copy(alpha = 0.78f) else ObsidianOutline.copy(alpha = 0.55f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .minimumInteractiveComponentSize()
                                .menuFocusableCard(accent = AetherCyan, shape = RoundedCornerShape(8.dp))
                                .testTag("settings_touch_preset_${preset.name.lowercase()}")
                                .clickable { onSelectTouchPreset(preset) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) AetherCyan else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_touch_inset_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.settings_touch_inset_value, touchEdgeInsetDp.roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherCyan
                    )
                }
                Slider(
                    value = touchEdgeInsetDp,
                    onValueChange = onTouchEdgeInsetChange,
                    onValueChangeFinished = onPersistSettings,
                    valueRange = 0f..56f,
                    colors = SliderDefaults.colors(
                        thumbColor = AetherCyan,
                        activeTrackColor = AetherCyan,
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_touch_inset_slider")
                )
                Surface(
                    color = AetherCyan.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .menuFocusableCard(accent = AetherCyan, shape = RoundedCornerShape(8.dp))
                        .testTag("settings_open_touch_editor_button")
                        .clickable(onClick = onOpenTouchEditor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = AetherCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.touch_editor_open),
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherCyan,
                            maxLines = 1
                        )
                        if (isCustomTouchLayout) {
                            Spacer(modifier = Modifier.size(8.dp))
                            Surface(
                                color = SolarGold.copy(alpha = 0.16f),
                                border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.touch_editor_custom_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Binding profile tabs + action table
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BindingProfile.entries.forEach { profile ->
                val selected = profile == activeProfile
                val tabLabel = when (profile) {
                    BindingProfile.P1_KEYBOARD -> stringResource(R.string.settings_controls_tab_p1)
                    BindingProfile.P2_KEYBOARD -> stringResource(R.string.settings_controls_tab_p2)
                    BindingProfile.GAMEPAD -> stringResource(R.string.settings_controls_tab_pad)
                }
                Surface(
                    color = if (selected) SolarGold.copy(alpha = 0.20f) else ObsidianElevated.copy(alpha = 0.84f),
                    border = BorderStroke(
                        if (selected) 0.75.dp else 0.5.dp,
                        if (selected) SolarGold.copy(alpha = 0.78f) else ObsidianOutline.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(8.dp))
                        .testTag("settings_bind_tab_${profile.name.lowercase()}")
                        .clickable {
                            activeProfile = profile
                            statusFeedback = null
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (profile == BindingProfile.GAMEPAD) Icons.Filled.Gamepad else Icons.Filled.Keyboard,
                            contentDescription = null,
                            tint = if (selected) SolarGold else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (selected) SolarGold else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        statusFeedback?.let { feedback ->
            Surface(
                color = EmeraldGuard.copy(alpha = 0.12f),
                border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_bind_feedback")
            ) {
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = EmeraldGuard,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        val effectiveMap = bindings.effectiveMap(activeProfile)
        val defaults = ControlBindings.defaultCodes(activeProfile)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BindableAction.entries.forEach { action ->
                val code = effectiveMap[action] ?: defaults.getValue(action)
                val isOverridden = code != defaults[action]
                val actionLabel = bindableActionLabel(action)
                val keyLabel = formatKeyCodeLabel(code)
                val rowCd = stringResource(R.string.settings_controls_row_cd, actionLabel, keyLabel)
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.86f),
                    border = BorderStroke(0.5.dp, if (isOverridden) AetherCyan.copy(alpha = 0.52f) else ObsidianOutline.copy(alpha = 0.52f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .menuFocusableCard(accent = AetherCyan, shape = RoundedCornerShape(8.dp))
                        .semantics { contentDescription = rowCd }
                        .testTag("settings_bind_row_${activeProfile.name.lowercase()}_${action.name.lowercase()}")
                        .clickable { capturingAction = action }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = if (isOverridden) AetherCyan.copy(alpha = 0.16f) else ObsidianSurface.copy(alpha = 0.86f),
                            border = BorderStroke(0.5.dp, if (isOverridden) AetherCyan.copy(alpha = 0.72f) else ObsidianOutline.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = keyLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isOverridden) AetherCyan else SolarGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        val customBindingCount = remember(bindings, activeProfile) {
            com.example.model.countOverriddenBindings(bindings, activeProfile)
        }
        val resetDoneMsg = stringResource(R.string.settings_controls_reset_done, activeProfile.label)
        val hasOverrides = customBindingCount > 0
        Surface(
            color = ObsidianSurface.copy(alpha = 0.86f),
            border = BorderStroke(0.5.dp, if (hasOverrides) SolarGold.copy(alpha = 0.52f) else ObsidianOutline.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(8.dp))
                .testTag("settings_bind_reset_button")
                .clickable(enabled = hasOverrides) {
                    onResetProfile(activeProfile)
                    statusFeedback = resetDoneMsg
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = if (hasOverrides) SolarGold else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (hasOverrides) {
                        "${stringResource(R.string.settings_controls_reset_profile, activeProfile.label)} ($customBindingCount)"
                    } else {
                        "${activeProfile.label} — Default Layout"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasOverrides) SolarGold else TextSecondary
                )
            }
        }
    }

    capturingAction?.let { targetAction ->
        val focusRequester = remember(targetAction) { FocusRequester() }
        val actionLabel = bindableActionLabel(targetAction)
        val assignedTemplate = stringResource(R.string.settings_controls_assigned)
        val swappedTemplate = stringResource(R.string.settings_controls_swapped)
        val currentMap = remember(bindings, activeProfile) { bindings.effectiveMap(activeProfile) }

        LaunchedEffect(targetAction) {
            runCatching { focusRequester.requestFocus() }
        }

        AlertDialog(
            onDismissRequest = { capturingAction = null },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = stringResource(R.string.settings_controls_capture_title, actionLabel.uppercase()),
                    style = MaterialTheme.typography.titleMedium,
                    color = SolarGold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .focusable()
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown || keyEvent.nativeKeyEvent.repeatCount > 0) {
                                return@onPreviewKeyEvent false
                            }
                            val keyCode = keyEvent.nativeKeyEvent.keyCode
                            if (keyCode == AndroidKeyEvent.KEYCODE_BACK || keyCode == AndroidKeyEvent.KEYCODE_ESCAPE) {
                                capturingAction = null
                                return@onPreviewKeyEvent true
                            }
                            if (keyCode == AndroidKeyEvent.KEYCODE_UNKNOWN) {
                                return@onPreviewKeyEvent true
                            }
                            val displaced = onRebindAction(activeProfile, targetAction, keyCode)
                            val keyName = formatKeyCodeLabel(keyCode)
                            statusFeedback = if (displaced != null) {
                                String.format(swappedTemplate, actionLabel, keyName, displaced.label)
                            } else {
                                String.format(assignedTemplate, actionLabel, keyName)
                            }
                            capturingAction = null
                            true
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.settings_controls_capture_body,
                            actionLabel,
                            activeProfile.label
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = ObsidianElevated.copy(alpha = 0.88f),
                        border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.52f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${stringResource(R.string.settings_controls_capture_waiting)}  (${formatKeyCodeLabel(currentMap[targetAction] ?: 0)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { capturingAction = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_bind_capture_cancel")
                ) {
                    Text(stringResource(R.string.settings_controls_capture_cancel))
                }
            }
        )
    }
}

@Composable
private fun bindableActionLabel(action: BindableAction): String = when (action) {
    BindableAction.LIGHT -> stringResource(R.string.bind_action_light)
    BindableAction.HEAVY -> stringResource(R.string.bind_action_heavy)
    BindableAction.SPECIAL -> stringResource(R.string.bind_action_special)
    BindableAction.EX_SPECIAL -> stringResource(R.string.bind_action_ex)
    BindableAction.BLOCK -> stringResource(R.string.bind_action_block)
    BindableAction.GRAB -> stringResource(R.string.bind_action_grab)
    BindableAction.DODGE -> stringResource(R.string.bind_action_dodge)
    BindableAction.BURST -> stringResource(R.string.bind_action_burst)
    BindableAction.ULTIMATE -> stringResource(R.string.bind_action_ultimate)
    BindableAction.SIDESTEP_IN -> stringResource(R.string.bind_action_step_in)
    BindableAction.SIDESTEP_OUT -> stringResource(R.string.bind_action_step_out)
}

fun formatKeyCodeLabel(keyCode: Int): String {
    if (keyCode <= 0) return "—"
    return AndroidKeyEvent.keyCodeToString(keyCode)
        .removePrefix("KEYCODE_")
        .removePrefix("BUTTON_")
        .replace("NUMPAD_", "NUM ")
        .replace("SHIFT_LEFT", "L-SHIFT")
        .replace("SHIFT_RIGHT", "R-SHIFT")
        .replace("THUMBR", "R3")
        .replace("THUMBL", "L3")
        .replace("LSTICK", "L3")
        .replace('_', ' ')
}
