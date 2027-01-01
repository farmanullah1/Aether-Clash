package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ColorblindPaletteId
import com.example.model.FighterCatalog
import com.example.model.FighterSkinId
import com.example.model.FighterSpec
import com.example.model.PlayerCustomization
import com.example.model.StageMoodId
import com.example.model.UiAccentThemeId
import com.example.model.VfxHueId
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.combatColorsFor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeFightersTab(
    customization: PlayerCustomization,
    previewFighter: FighterSpec,
    onSelectPreviewFighter: (FighterSpec) -> Unit,
    onUpdate: ((PlayerCustomization) -> PlayerCustomization) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space16)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
            items(FighterCatalog.fighters, key = { it.id }) { f ->
                val selected = f.id == previewFighter.id
                val skin = customization.skinFor(f.id)
                Surface(
                    onClick = { onSelectPreviewFighter(f) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("customize_fighter_${f.id}"),
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.surface,
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else tokens.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(if (skin == FighterSkinId.ORIGINAL) f.accentColorArgb else skin.swatchHex))
                        )
                        Text(
                            text = f.name.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) tokens.textPrimary else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        SectionHeader(stringResource(R.string.customize_section_skin))
        val activeSkin = customization.skinFor(previewFighter.id)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            FighterSkinId.entries.forEach { skin ->
                ColorSwatchChip(
                    label = skin.displayLabel,
                    swatch = Color(skin.swatchHex),
                    selected = skin == activeSkin,
                    tag = "customize_skin_${skin.name.lowercase()}",
                    onClick = {
                        onUpdate { it.withFighterSkin(previewFighter.id, skin, System.currentTimeMillis()) }
                    }
                )
            }
        }
        Text(
            text = stringResource(R.string.customize_mirror_note),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary.copy(alpha = 0.78f)
        )

        SectionHeader(stringResource(R.string.customize_section_vfx))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            VfxHueId.entries.forEach { hue ->
                ColorSwatchChip(
                    label = hue.displayLabel,
                    swatch = Color(hue.swatchHex),
                    selected = hue == customization.vfxHue,
                    tag = "customize_vfx_${hue.name.lowercase()}",
                    onClick = { onUpdate { it.copy(vfxHue = hue) } }
                )
            }
        }

        SectionHeader(stringResource(R.string.customize_section_mood))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            StageMoodId.entries.forEach { mood ->
                ColorSwatchChip(
                    label = mood.displayLabel,
                    swatch = Color(mood.swatchHex),
                    selected = mood == customization.stageMood,
                    tag = "customize_mood_${mood.name.lowercase()}",
                    onClick = { onUpdate { it.copy(stageMood = mood) } }
                )
            }
        }

        val isDefaultLook = com.example.model.isDefaultFighterLook(customization, previewFighter.id)
        OutlinedButton(
            onClick = {
                onUpdate {
                    com.example.model.resetFighterLook(it, previewFighter.id, System.currentTimeMillis())
                }
            },
            enabled = !isDefaultLook,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("customize_reset_look_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Reset ${previewFighter.name} Look")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeThemeTab(
    customization: PlayerCustomization,
    onUpdate: ((PlayerCustomization) -> PlayerCustomization) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val previewColors = combatColorsFor(customization.colorblindPalette)

    Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space16)) {
        SectionHeader(stringResource(R.string.customize_section_accent))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            UiAccentThemeId.entries.forEach { theme ->
                ColorSwatchChip(
                    label = theme.displayLabel,
                    swatch = Color(theme.primaryHex),
                    selected = theme == customization.uiAccentTheme,
                    tag = "customize_accent_${theme.name.lowercase()}",
                    onClick = { onUpdate { it.copy(uiAccentTheme = theme) } }
                )
            }
        }

        SectionHeader(stringResource(R.string.customize_section_colorblind))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            ColorblindPaletteId.entries.forEach { pal ->
                ColorSwatchChip(
                    label = pal.displayLabel,
                    swatch = Color(pal.p1BarHex),
                    secondarySwatch = Color(pal.p2BarHex),
                    selected = pal == customization.colorblindPalette,
                    tag = "customize_cb_${pal.name.lowercase()}",
                    onClick = { onUpdate { it.copy(colorblindPalette = pal) } }
                )
            }
        }

        SectionHeader(stringResource(R.string.customize_preview_bars))
        Surface(
            color = tokens.surface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, tokens.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(AetherDimens.Space16),
                verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("P1 HP", style = MaterialTheme.typography.labelSmall, color = previewColors.p1Bar)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(tokens.background)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(0.76f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(previewColors.p1Bar)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("P2 HP", style = MaterialTheme.typography.labelSmall, color = previewColors.p2Bar)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(tokens.background)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(0.58f)
                                    .height(10.dp)
                                    .align(Alignment.CenterEnd)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(previewColors.p2Bar)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniReadoutPill("HITBOX", previewColors.hitbox)
                    MiniReadoutPill("HURT", previewColors.hurtbox)
                    MiniReadoutPill("+4F", previewColors.advantagePlus)
                    MiniReadoutPill("-3F", previewColors.advantageMinus)
                }
            }
        }
    }
}

@Composable
internal fun SectionHeader(title: String) {
    val tokens = LocalThemeTokens.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = tokens.textSecondary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
internal fun ColorSwatchChip(
    label: String,
    swatch: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    secondarySwatch: Color? = null
) {
    val tokens = LocalThemeTokens.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) swatch else tokens.outline,
        animationSpec = spring(),
        label = "swatchBorder"
    )
    Surface(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
        shape = MaterialTheme.shapes.small,
        color = if (selected) swatch.copy(alpha = 0.16f) else tokens.elevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatch),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            if (secondarySwatch != null) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(secondarySwatch)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokens.textPrimary else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniReadoutPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
