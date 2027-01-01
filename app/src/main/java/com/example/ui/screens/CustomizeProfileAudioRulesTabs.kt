package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CardBorderId
import com.example.model.CustomMatchRuleset
import com.example.model.MatchModifier
import com.example.model.MusicMoodId
import com.example.model.PlayerBadgeId
import com.example.model.PlayerCustomization
import com.example.model.PlayerTitleId
import com.example.model.SfxPackId
import com.example.model.sanitizeDisplayName
import com.example.ui.components.PlayerIdentityCard
import com.example.ui.components.badgeIconFor
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonText
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeProfileTab(
    customization: PlayerCustomization,
    onUpdate: ((PlayerCustomization) -> PlayerCustomization) -> Unit,
    onOpenCloudHub: () -> Unit,
    peakMasteryLevel: Int = 1,
    enforceMasteryLocks: Boolean = false,
    onToggleEnforceMasteryLocks: (Boolean) -> Unit = {},
    loadoutPresets: List<com.example.model.FighterLoadoutPreset> = emptyList(),
    onSaveLoadoutPreset: (String) -> Unit = {},
    onApplyLoadoutPreset: (com.example.model.FighterLoadoutPreset) -> Unit = {},
    onDeleteLoadoutPreset: (String) -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    var draftName by remember(customization.playerCallsign) { mutableStateOf(customization.playerCallsign) }
    val hasError = draftName.contains('@') || draftName.trim().isEmpty() || draftName.trim().length > 24

    Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space16)) {
        SectionHeader(stringResource(R.string.customize_section_card_preview))
        PlayerIdentityCard(
            callsign = sanitizeDisplayName(draftName.ifBlank { customization.playerCallsign }),
            title = customization.titleId,
            badge = customization.badgeId,
            border = customization.cardBorderId,
            trailingTag = if (customization.matchRuleset.isStandard) null else stringResource(R.string.customize_rules_custom_badge)
        )

        OutlinedTextField(
            value = draftName,
            onValueChange = { draftName = it.take(28) },
            label = { Text(stringResource(R.string.customize_callsign_label)) },
            singleLine = true,
            isError = hasError,
            supportingText = if (hasError) {
                { Text(stringResource(R.string.customize_callsign_error), color = CrimsonText) }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customize_callsign_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10)) {
            Button(
                onClick = {
                    val safe = sanitizeDisplayName(draftName)
                    draftName = safe
                    onUpdate { it.copy(playerCallsign = safe) }
                },
                enabled = !hasError,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("customize_callsign_save_button")
            ) {
                Text(stringResource(R.string.customize_callsign_save))
            }
            OutlinedButton(
                onClick = onOpenCloudHub,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("customize_open_cloud_button")
            ) {
                Icon(Icons.Filled.Cloud, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.customize_open_cloud))
            }
        }

        SectionHeader("${stringResource(R.string.customize_section_title)} • PEAK LV $peakMasteryLevel")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Enforce Mastery Unlock Locks",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            androidx.compose.material3.Switch(
                checked = enforceMasteryLocks,
                onCheckedChange = onToggleEnforceMasteryLocks,
                modifier = Modifier.testTag("customize_enforce_locks_switch")
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            PlayerTitleId.entries.forEachIndexed { idx, title ->
                val reqLv = when (idx) {
                    2 -> 4
                    4 -> 8
                    else -> 1
                }
                val unlocked = peakMasteryLevel >= reqLv
                val blocked = enforceMasteryLocks && !unlocked
                val chipLabel = when {
                    reqLv <= 1 -> title.displayLabel
                    unlocked -> "${title.displayLabel} • ★"
                    blocked -> "${title.displayLabel} 🔒 LV $reqLv"
                    else -> "${title.displayLabel} (LV $reqLv)"
                }
                OptionPillChip(
                    label = chipLabel,
                    selected = title == customization.titleId,
                    tag = "customize_title_${title.name.lowercase()}",
                    onClick = { if (!blocked) onUpdate { it.copy(titleId = title) } }
                )
            }
        }

        SectionHeader(stringResource(R.string.customize_section_badge))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            PlayerBadgeId.entries.forEachIndexed { idx, badge ->
                val reqLv = when (idx) {
                    1 -> 2
                    3 -> 15
                    else -> 1
                }
                val unlocked = peakMasteryLevel >= reqLv
                val blocked = enforceMasteryLocks && !unlocked
                val selected = badge == customization.badgeId
                Surface(
                    onClick = { if (!blocked) onUpdate { it.copy(badgeId = badge) } },
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("customize_badge_${badge.name.lowercase()}"),
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.elevated,
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else tokens.outline
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Icon(
                            imageVector = badgeIconFor(badge),
                            contentDescription = badge.displayLabel,
                            tint = when {
                                selected -> MaterialTheme.colorScheme.primary
                                blocked -> tokens.textSecondary.copy(alpha = 0.4f)
                                else -> tokens.textSecondary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        if (reqLv > 1) {
                            Text(
                                text = if (unlocked) "★" else "LV$reqLv",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (unlocked) MaterialTheme.colorScheme.primary else tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }

        SectionHeader(stringResource(R.string.customize_section_border))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            CardBorderId.entries.forEachIndexed { idx, border ->
                val reqLv = when (idx) {
                    2 -> 6
                    3 -> 10
                    else -> 1
                }
                val unlocked = peakMasteryLevel >= reqLv
                val blocked = enforceMasteryLocks && !unlocked
                val borderLabel = when {
                    reqLv <= 1 -> border.displayLabel
                    unlocked -> "${border.displayLabel} • ★"
                    blocked -> "${border.displayLabel} 🔒 LV $reqLv"
                    else -> "${border.displayLabel} (LV $reqLv)"
                }
                ColorSwatchChip(
                    label = borderLabel,
                    swatch = Color(border.colorHex),
                    selected = border == customization.cardBorderId,
                    tag = "customize_border_${border.name.lowercase()}",
                    onClick = { if (!blocked) onUpdate { it.copy(cardBorderId = border) } }
                )
            }
        }

        SectionHeader("FIGHTER LOADOUT PRESETS (${loadoutPresets.size}/${com.example.model.FighterLoadoutPreset.MAX_PRESETS})")
        var presetDraftName by remember { mutableStateOf("") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = presetDraftName,
                onValueChange = { presetDraftName = it.take(18) },
                label = { Text("Preset name") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("customize_loadout_name_input")
            )
            Button(
                onClick = {
                    onSaveLoadoutPreset(presetDraftName)
                    presetDraftName = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("customize_save_loadout_button")
            ) {
                Text("SAVE")
            }
        }
        if (loadoutPresets.isEmpty()) {
            Text(
                text = "Save your current skin, VFX hue, and AI rival style for one-tap switching.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                modifier = Modifier.testTag("customize_loadouts_empty_hint")
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
                verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                loadoutPresets.forEach { preset ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OptionPillChip(
                            label = "${preset.label} • ${preset.aiRivalStyle.shortLabel}",
                            selected = false,
                            tag = "customize_apply_loadout_${preset.id}",
                            onClick = { onApplyLoadoutPreset(preset) }
                        )
                        OutlinedButton(
                            onClick = { onDeleteLoadoutPreset(preset.id) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .testTag("customize_delete_loadout_${preset.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Delete preset ${preset.label}",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeAudioTab(
    customization: PlayerCustomization,
    onUpdate: ((PlayerCustomization) -> PlayerCustomization) -> Unit,
    onPreviewSfx: () -> Unit,
    onPreviewVoice: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space16)) {
        SectionHeader(stringResource(R.string.customize_section_music))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            MusicMoodId.entries.forEach { mood ->
                OptionPillChip(
                    label = mood.displayLabel,
                    selected = mood == customization.musicMood,
                    tag = "customize_music_${mood.name.lowercase()}",
                    onClick = { onUpdate { it.copy(musicMood = mood) } }
                )
            }
        }

        SectionHeader(stringResource(R.string.customize_section_sfx))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            SfxPackId.entries.forEach { pack ->
                OptionPillChip(
                    label = pack.displayLabel,
                    selected = pack == customization.sfxPack,
                    tag = "customize_sfx_${pack.name.lowercase()}",
                    onClick = {
                        onUpdate { it.copy(sfxPack = pack) }
                        onPreviewSfx()
                    }
                )
            }
        }
        OutlinedButton(
            onClick = onPreviewSfx,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("customize_test_sfx_button")
        ) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.customize_sfx_test))
        }

        SectionHeader(stringResource(R.string.customize_section_announcer))
        Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
            Text(
                text = String.format(Locale.US, stringResource(R.string.customize_pitch_label), customization.announcerPitch),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary
            )
            Slider(
                value = customization.announcerPitch,
                onValueChange = { v -> onUpdate { it.copy(announcerPitch = v) } },
                valueRange = 0.60f..1.40f,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("customize_pitch_slider")
            )
            Text(
                text = String.format(Locale.US, stringResource(R.string.customize_speed_label), customization.announcerSpeed),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary
            )
            Slider(
                value = customization.announcerSpeed,
                onValueChange = { v -> onUpdate { it.copy(announcerSpeed = v) } },
                valueRange = 0.75f..1.35f,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("customize_speed_slider")
            )
            Button(
                onClick = onPreviewVoice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("customize_preview_voice_button")
            ) {
                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.customize_preview_voice))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeRulesTab(
    customization: PlayerCustomization,
    onUpdate: ((PlayerCustomization) -> PlayerCustomization) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val rules = customization.matchRuleset
    Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space16)) {
        SectionHeader(stringResource(R.string.customize_section_rules))

        Text(stringResource(R.string.customize_rules_rounds), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
            listOf(1, 2, 3).forEach { r ->
                OptionPillChip(
                    label = "FT$r (${r * 2 - 1})",
                    selected = rules.roundsToWin == r,
                    tag = "customize_rules_rounds_$r",
                    onClick = { onUpdate { it.copy(matchRuleset = it.matchRuleset.copy(roundsToWin = r)) } }
                )
            }
        }

        Text(stringResource(R.string.customize_rules_timer), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
            listOf(60 to "60S", 99 to "99S", 0 to stringResource(R.string.customize_rules_timer_inf)).forEach { (sec, label) ->
                OptionPillChip(
                    label = label,
                    selected = rules.roundTimerSec == sec,
                    tag = "customize_rules_timer_$sec",
                    onClick = { onUpdate { it.copy(matchRuleset = it.matchRuleset.copy(roundTimerSec = sec)) } }
                )
            }
        }

        Text(stringResource(R.string.customize_rules_meter), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
            listOf(0f, 50f, 100f).forEach { meter ->
                OptionPillChip(
                    label = "${meter.toInt()}%",
                    selected = rules.startingMeter == meter,
                    tag = "customize_rules_meter_${meter.toInt()}",
                    onClick = { onUpdate { it.copy(matchRuleset = it.matchRuleset.copy(startingMeter = meter)) } }
                )
            }
        }

        Text(stringResource(R.string.customize_rules_damage), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
            listOf(0.75f to "75%", 1.0f to "100%", 1.5f to "150%").forEach { (scale, label) ->
                OptionPillChip(
                    label = label,
                    selected = rules.damageScale == scale,
                    tag = "customize_rules_dmg_${(scale * 100).toInt()}",
                    onClick = { onUpdate { it.copy(matchRuleset = it.matchRuleset.copy(damageScale = scale)) } }
                )
            }
        }

        SectionHeader(stringResource(R.string.customize_rules_mods))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            MatchModifier.entries.forEach { mod ->
                val enabled = mod in rules.modifiers
                OptionPillChip(
                    label = mod.label,
                    selected = enabled,
                    tag = "customize_mod_${mod.name.lowercase()}",
                    onClick = {
                        onUpdate {
                            val next = it.matchRuleset.modifiers.toMutableSet().apply {
                                if (enabled) remove(mod) else add(mod)
                            }
                            it.copy(matchRuleset = it.matchRuleset.copy(modifiers = next))
                        }
                    }
                )
            }
        }

        OutlinedButton(
            onClick = { onUpdate { it.copy(matchRuleset = CustomMatchRuleset.STANDARD) } },
            enabled = !rules.isStandard,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("customize_rules_reset_button")
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.customize_rules_reset))
        }
    }
}

@Composable
internal fun OptionPillChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
        shape = MaterialTheme.shapes.small,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.elevated,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else tokens.outline
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tokens.textPrimary else tokens.textSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}
