package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AiRivalStyle
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterLoadoutPreset
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.ui.components.FighterSlotChip
import com.example.ui.components.menuFocusableCard
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
internal fun CharacterSelectControlsSection(
    gameMode: GameMode,
    p1: FighterSpec,
    p2: FighterSpec,
    activeFighter: FighterSpec,
    difficulty: Difficulty,
    isSingleFighterMode: Boolean,
    isSelectingP2: Boolean,
    effectiveP2Human: Boolean,
    isSpectatorMode: Boolean,
    p2RoleLabel: String,
    aiRivalStyle: AiRivalStyle,
    p1AiRivalStyle: AiRivalStyle,
    loadoutPresets: List<FighterLoadoutPreset>,
    onSelectSlotP1: () -> Unit,
    onSelectSlotP2: () -> Unit,
    onSwapFighters: () -> Unit,
    onSelectFighter: (FighterSpec) -> Unit,
    onOpenArtStudio: (FighterSpec) -> Unit,
    onToggleP2Human: (Boolean) -> Unit,
    onToggleSpectatorMode: (Boolean) -> Unit,
    onSelectAiRivalStyle: (AiRivalStyle) -> Unit,
    onSelectP1AiRivalStyle: (AiRivalStyle) -> Unit,
    onOpenChallengeCode: () -> Unit,
    onApplyLoadoutPreset: (FighterLoadoutPreset) -> Unit,
    onChangeDifficulty: (Difficulty) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FighterSlotChip(
                label = "P1: ${p1.name}",
                selected = !isSelectingP2,
                accent = tokens.accentPrimary,
                tag = "slot_p1_chip",
                onClick = onSelectSlotP1
            )
            if (!isSingleFighterMode) {
                IconButton(
                    onClick = onSwapFighters,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("char_select_swap_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = "Swap P1 and $p2RoleLabel fighters",
                        tint = tokens.accentPrimary
                    )
                }
                FighterSlotChip(
                    label = "$p2RoleLabel: ${p2.name}",
                    selected = isSelectingP2,
                    accent = CrimsonStrike,
                    tag = "slot_p2_chip",
                    onClick = onSelectSlotP2
                )
            }
            Surface(
                color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.96f else 0.85f),
                border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("char_select_random_button")
                    .clickable {
                        val candidates = FighterCatalog.fighters.filter { it.id != activeFighter.id }
                        val pick = candidates.randomOrNull() ?: FighterCatalog.fighters.first()
                        onSelectFighter(pick)
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Casino,
                        contentDescription = "Random fighter",
                        tint = SolarGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "RAND",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SolarGold,
                        maxLines = 1
                    )
                }
            }
            Surface(
                color = VioletPlasma.copy(alpha = 0.14f),
                border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("char_select_art_button")
                    .clickable { onOpenArtStudio(activeFighter) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Generate custom AI fighter portrait",
                        tint = VioletPlasma,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ART",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = VioletPlasma,
                        maxLines = 1
                    )
                }
            }
        }

        if (gameMode == GameMode.VERSUS) {
            val cpuCd = stringResource(R.string.cs_opponent_toggle_cpu_cd)
            val p2Cd = stringResource(R.string.cs_opponent_toggle_p2_cd)
            val cpuActive = !effectiveP2Human && !isSpectatorMode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (cpuActive) tokens.accentPrimary.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = 0.85f),
                    border = BorderStroke(0.5.dp, if (cpuActive) tokens.accentPrimary.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .menuFocusableCard(accent = tokens.accentPrimary, shape = MaterialTheme.shapes.small)
                        .semantics { contentDescription = cpuCd }
                        .testTag("versus_mode_cpu_button")
                        .clickable {
                            onToggleSpectatorMode(false)
                            onToggleP2Human(false)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = stringResource(R.string.cs_opponent_cpu),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (cpuActive) tokens.accentPrimary else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    color = if (effectiveP2Human) CrimsonStrike.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = 0.85f),
                    border = BorderStroke(0.5.dp, if (effectiveP2Human) CrimsonStrike.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .menuFocusableCard(accent = CrimsonStrike, shape = MaterialTheme.shapes.small)
                        .semantics { contentDescription = p2Cd }
                        .testTag("versus_mode_p2_button")
                        .clickable {
                            onToggleSpectatorMode(false)
                            onToggleP2Human(true)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = stringResource(R.string.cs_opponent_p2),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (effectiveP2Human) CrimsonStrike else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    color = if (isSpectatorMode) VioletPlasma.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = 0.85f),
                    border = BorderStroke(0.5.dp, if (isSpectatorMode) VioletPlasma.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1.1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .menuFocusableCard(accent = VioletPlasma, shape = MaterialTheme.shapes.small)
                        .semantics { contentDescription = "Watch CPU vs CPU exhibition match" }
                        .testTag("versus_mode_cpu_vs_cpu_button")
                        .clickable { onToggleSpectatorMode(!isSpectatorMode) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = stringResource(R.string.cs_opponent_cpu_vs_cpu),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSpectatorMode) VioletPlasma else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            if (!effectiveP2Human) {
                if (isSpectatorMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "P1 AI:",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        AiRivalStyle.entries.forEach { style ->
                            val selectedStyle = style == p1AiRivalStyle
                            Surface(
                                color = if (selectedStyle) tokens.accentPrimary.copy(alpha = 0.22f) else tokens.elevated,
                                border = BorderStroke(1.dp, if (selectedStyle) tokens.accentPrimary else tokens.outline),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .menuFocusableCard(accent = tokens.accentPrimary, shape = MaterialTheme.shapes.small)
                                    .testTag("p1_ai_rival_style_${style.name.lowercase()}")
                                    .clickable { onSelectP1AiRivalStyle(style) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = style.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedStyle) tokens.accentPrimary else tokens.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSpectatorMode) "P2 AI:" else "AI:",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    AiRivalStyle.entries.forEach { style ->
                        val selectedStyle = style == aiRivalStyle
                        Surface(
                            color = if (selectedStyle) SolarGold.copy(alpha = 0.22f) else tokens.elevated,
                            border = BorderStroke(1.dp, if (selectedStyle) SolarGold else tokens.outline),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .menuFocusableCard(accent = SolarGold, shape = MaterialTheme.shapes.small)
                                .testTag("ai_rival_style_${style.name.lowercase()}")
                                .clickable { onSelectAiRivalStyle(style) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = style.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedStyle) SolarGold else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VioletPlasma.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.7f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cs_challenge_code_button")
                        .clickable(onClick = onOpenChallengeCode)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = "CODE SHARE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = VioletPlasma,
                            maxLines = 1
                        )
                    }
                }
                loadoutPresets.forEach { preset ->
                    Surface(
                        color = tokens.elevated,
                        border = BorderStroke(1.dp, EmeraldGuard.copy(alpha = 0.65f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cs_loadout_${preset.id}")
                            .clickable { onApplyLoadoutPreset(preset) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = preset.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldGuard,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (effectiveP2Human) {
                Surface(
                    color = CrimsonStrike.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.55f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("versus_p2_hint_chip")
                ) {
                    Text(
                        text = stringResource(R.string.cs_p2_hint),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (gameMode != GameMode.TRAINING && !effectiveP2Human) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textSecondary
                )
                Difficulty.entries.forEach { diff ->
                    val selected = difficulty == diff
                    Surface(
                        color = if (selected) SolarGold.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = 0.85f),
                        border = BorderStroke(0.5.dp, if (selected) SolarGold.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .minimumInteractiveComponentSize()
                            .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(6.dp))
                            .testTag("diff_${diff.name.lowercase()}")
                            .clickable { onChangeDifficulty(diff) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = diff.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) SolarGold else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
