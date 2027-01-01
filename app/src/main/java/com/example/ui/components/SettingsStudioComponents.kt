package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BackdropGradientStyle
import com.example.model.BackdropScreenId
import com.example.model.HomeCardId
import com.example.model.MenuTabId
import com.example.model.ScreenBackdropOverride
import com.example.model.UiCustomizationConfig
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization

@Composable
fun StudioLivePreviewCard(
    accentLabel: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val uiConfig = LocalUiCustomization.current
    val pad = (12f * tokens.paddingScale).dp
    val borderStroke = BorderStroke(
        width = if (tokens.borderGlowEnabled) 1.dp else 0.5.dp,
        color = if (tokens.borderGlowEnabled) tokens.accentPrimary.copy(alpha = 0.68f) else tokens.outline
    )

    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.96f else 0.88f),
        border = borderStroke,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_live_preview_card")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.12f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy((6f * tokens.spacingScale).dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tokens.accentPrimary)
                    )
                    Text(
                        text = "LIVE PREVIEW",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accentPrimary,
                        maxLines = 1
                    )
                }
                Surface(
                    color = tokens.accentTertiary.copy(alpha = 0.20f),
                    border = BorderStroke(0.5.dp, tokens.accentTertiary.copy(alpha = 0.72f)),
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = "${uiConfig.surfaceTheme.displayLabel} • ${uiConfig.fontStyle.displayLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentTertiary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Aether Clash Arena • $accentLabel",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = tokens.accentPrimary,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "FIGHT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    color = tokens.elevated,
                    border = BorderStroke(0.5.dp, tokens.outline),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "${uiConfig.cardShapeStyle.displayLabel} • ${uiConfig.densityMode.displayLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StudioAccordionCard(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    accent: Color = LocalThemeTokens.current.accentPrimary,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val uiConfig = LocalUiCustomization.current
    val animMs = uiConfig.motionSpeed.scaleMs(220)
    val border = BorderStroke(
        width = if (expanded && tokens.borderGlowEnabled) 0.9.dp else 0.5.dp,
        color = if (expanded) accent.copy(alpha = 0.60f) else tokens.outline.copy(alpha = 0.55f)
    )

    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.97f else 0.90f),
        border = border,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                exit = shrinkVertically(tween(animMs)) + fadeOut(tween(animMs))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.background,
                checkedTrackColor = tokens.accentPrimary
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color = LocalThemeTokens.current.accentPrimary,
    testTag: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun <T> StudioChipSelector(
    label: String,
    options: List<T>,
    selected: T,
    accent: Color = LocalThemeTokens.current.accentPrimary,
    itemLabel: (T) -> String,
    itemTag: (T) -> String,
    onSelect: (T) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    color = if (isSelected) accent.copy(alpha = 0.22f) else tokens.elevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.dp else 0.5.dp,
                        color = if (isSelected) accent else tokens.outline.copy(alpha = 0.60f)
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                        .testTag(itemTag(option))
                        .clickable { onSelect(option) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = itemLabel(option),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) accent else tokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomHexAccentEditor(
    currentHex: String,
    onApplyHex: (String) -> Unit,
    onClearHex: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    var draft by remember(currentHex) { mutableStateOf(currentHex) }
    val normalized = UiCustomizationConfig.normalizeHexInput(draft)
    val isValid = normalized.isEmpty() || UiCustomizationConfig.isValidHexColor(normalized)
    val previewColor = UiCustomizationConfig.parseHexColorArgb(normalized)?.let { Color(it) } ?: tokens.accentPrimary
    val quickHexes = remember {
        listOf("#00E5FF", "#FF2A55", "#FFB800", "#00E676", "#C084FC", "#FF6B00", "#38BDF8", "#F43F5E")
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "CUSTOM ACCENT HEX",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(previewColor)
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(7) },
                placeholder = { Text("#00E5FF") },
                singleLine = true,
                isError = !isValid,
                supportingText = if (!isValid) {
                    { Text("Enter 6 hex digits (e.g. #00E5FF)") }
                } else null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_custom_hex_input")
            )
            Button(
                onClick = {
                    if (normalized.isEmpty()) onClearHex()
                    else if (isValid) onApplyHex(normalized)
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_custom_hex_apply")
            ) {
                Text("SET", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickHexes.forEach { hex ->
                val color = Color(UiCustomizationConfig.parseHexColorArgb(hex) ?: 0xFF00E5FFL)
                val selected = currentHex.equals(hex, ignoreCase = true)
                Surface(
                    color = color,
                    shape = CircleShape,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) tokens.textPrimary else tokens.outline
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .padding(6.dp)
                        .testTag("settings_hex_swatch_${hex.removePrefix("#")}")
                        .clickable {
                            draft = hex
                            onApplyHex(hex)
                        }
                ) {
                    if (selected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected swatch $hex",
                                tint = Color(UiCustomizationConfig.readableOnAccentArgb(UiCustomizationConfig.parseHexColorArgb(hex) ?: 0xFF00E5FFL)),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            if (currentHex.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        draft = ""
                        onClearHex()
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_custom_hex_clear")
                ) {
                    Text("PRESET", color = tokens.textSecondary)
                }
            }
        }
    }
}

@Composable
fun MenuTabCustomizerSection(
    config: UiCustomizationConfig,
    onMoveTab: (MenuTabId, Int) -> Unit,
    onToggleTab: (MenuTabId) -> Boolean
) {
    val tokens = LocalThemeTokens.current
    var guardMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        config.menuTabOrder.forEachIndexed { idx, tab ->
            val visible = tab !in config.hiddenMenuTabs
            Surface(
                color = tokens.elevated,
                border = BorderStroke(0.5.dp, if (visible) tokens.accentPrimary.copy(alpha = 0.45f) else tokens.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${idx + 1}. ${tab.displayLabel}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (visible) tokens.textPrimary else tokens.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onMoveTab(tab, -1) },
                        enabled = idx > 0,
                        modifier = Modifier.testTag("settings_tab_up_${tab.name.lowercase()}")
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move ${tab.displayLabel} up", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onMoveTab(tab, 1) },
                        enabled = idx < config.menuTabOrder.lastIndex,
                        modifier = Modifier.testTag("settings_tab_down_${tab.name.lowercase()}")
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move ${tab.displayLabel} down", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            val ok = onToggleTab(tab)
                            guardMsg = if (!ok) "At least one Main Menu tab must remain visible." else null
                        },
                        modifier = Modifier.testTag("settings_tab_vis_${tab.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Toggle ${tab.displayLabel} visibility",
                            tint = if (visible) tokens.accentPrimary else tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        guardMsg?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun HomeCardsCustomizerSection(
    config: UiCustomizationConfig,
    onToggleVisible: (HomeCardId) -> Unit,
    onTogglePinned: (HomeCardId) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HomeCardId.entries.forEach { card ->
            val visible = config.isCardVisible(card)
            val pinned = config.isCardPinned(card)
            Surface(
                color = tokens.elevated,
                border = BorderStroke(0.5.dp, if (pinned) tokens.accentTertiary.copy(alpha = 0.55f) else tokens.outline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = card.displayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (visible) tokens.textPrimary else tokens.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onTogglePinned(card) },
                        modifier = Modifier.testTag("settings_card_pin_${card.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (pinned) "Unpin ${card.displayLabel}" else "Pin ${card.displayLabel}",
                            tint = if (pinned) tokens.accentTertiary else tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onToggleVisible(card) },
                        modifier = Modifier.testTag("settings_card_vis_${card.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Toggle ${card.displayLabel}",
                            tint = if (visible) tokens.accentPrimary else tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PerScreenBackdropEditor(
    config: UiCustomizationConfig,
    onUpdateGlobal: (ScreenBackdropOverride) -> Unit,
    onUpdateScreen: (BackdropScreenId, ScreenBackdropOverride?) -> Unit
) {
    val tokens = LocalThemeTokens.current
    var selectedTarget by remember { mutableStateOf<BackdropScreenId?>(null) }
    val active = selectedTarget?.let { config.screenBackdropOverrides[it] ?: config.globalBackdrop } ?: config.globalBackdrop

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val targets: List<Pair<BackdropScreenId?, String>> = listOf(null to "GLOBAL") +
                BackdropScreenId.entries.map { it to it.displayLabel.uppercase() }
            targets.forEach { (id, label) ->
                val isSelected = selectedTarget == id
                val hasOverride = id != null && id in config.screenBackdropOverrides
                Surface(
                    color = if (isSelected) tokens.accentPrimary.copy(alpha = 0.22f) else tokens.elevated,
                    border = BorderStroke(
                        if (isSelected) 1.dp else 0.5.dp,
                        if (isSelected) tokens.accentPrimary else if (hasOverride) tokens.accentTertiary else tokens.outline
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_backdrop_target_${id?.name?.lowercase() ?: "global"}")
                        .clickable { selectedTarget = id }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = if (hasOverride) "$label •" else label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) tokens.accentPrimary else tokens.textPrimary
                        )
                    }
                }
            }
        }

        val write: (ScreenBackdropOverride) -> Unit = { updated ->
            val target = selectedTarget
            if (target == null) onUpdateGlobal(updated) else onUpdateScreen(target, updated)
        }

        StudioSliderRow(
            label = "Backdrop Dim Opacity",
            valueText = "${(active.dimAlpha * 100).toInt()}%",
            value = active.dimAlpha,
            valueRange = 0.20f..0.98f,
            testTag = "settings_backdrop_dim_slider",
            onValueChange = { write(active.copy(dimAlpha = it)) }
        )

        StudioSliderRow(
            label = "Backdrop Blur Radius",
            valueText = "${active.blurDp.toInt()} dp",
            value = active.blurDp,
            valueRange = 0f..20f,
            accent = tokens.accentTertiary,
            testTag = "settings_backdrop_blur_slider",
            onValueChange = { write(active.copy(blurDp = it)) }
        )

        StudioChipSelector(
            label = "GRADIENT STYLE",
            options = BackdropGradientStyle.entries,
            selected = active.gradientStyle,
            itemLabel = { it.displayLabel },
            itemTag = { "settings_backdrop_grad_${it.name.lowercase()}" },
            onSelect = { write(active.copy(gradientStyle = it)) }
        )

        val target = selectedTarget
        if (target != null && target in config.screenBackdropOverrides) {
            OutlinedButton(
                onClick = { onUpdateScreen(target, null) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_backdrop_clear_override")
            ) {
                Text("Use Global Backdrop for ${target.displayLabel}", color = tokens.textSecondary)
            }
        }
    }
}

@Composable
fun JsonBackupDialog(
    initialExportJson: String,
    onImportJson: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf(initialExportJson) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("settings_json_backup_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "JSON EXPORT / IMPORT",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.accentPrimary
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("settings_json_dialog_close")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close JSON backup", tint = tokens.textSecondary)
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_json_textarea")
                    )
                    statusMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isError) MaterialTheme.colorScheme.error else tokens.accentPrimary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(initialExportJson))
                                text = initialExportJson
                                isError = false
                                statusMsg = "Copied backup JSON to clipboard."
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_json_copy_btn")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("COPY EXPORT", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val ok = onImportJson(text)
                                isError = !ok
                                statusMsg = if (ok) {
                                    "Backup imported and applied!"
                                } else {
                                    "Invalid JSON format. Check brackets and try again."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_json_import_btn")
                        ) {
                            Text("IMPORT", color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
