package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActionType
import com.example.model.AltPaletteCatalog
import com.example.model.FighterCatalog
import com.example.model.FighterMasteryCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.classifyFighterArchetype
import com.example.ui.components.AltPalettePickerRow
import com.example.ui.components.FighterGearPickerRow
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.accentColor

@Composable
internal fun FighterTurntableNameplateCard(
    activeFighter: FighterSpec,
    p1: FighterSpec,
    p2: FighterSpec,
    isSingleFighterMode: Boolean,
    isSelectingP2: Boolean,
    activeRecord: FighterRecord,
    clearedForFighter: Int,
    totalTrialsForFighter: Int,
    customPortraits: Map<String, Bitmap>,
    previewAction: ActionType,
    strikerId: String,
    fighterMasteryXp: Map<String, Int>,
    altPalettes: Map<String, String>,
    enforceMasteryLocks: Boolean,
    selectedGearModId: String,
    onPreviewMove: () -> Unit,
    onOpenFrameData: () -> Unit,
    onRequestScout: () -> Unit,
    onCycleStriker: () -> Unit,
    onSelectAltPalette: (String, String) -> Unit,
    onSelectGearMod: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.95f else 0.78f),
        border = BorderStroke(
            if (tokens.borderGlowEnabled) 0.75.dp else 0.5.dp,
            activeFighter.accentColor.copy(alpha = 0.52f)
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth(0.41f)
            .widthIn(min = 260.dp, max = 316.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FighterPortraitVisual(
                        fighter = activeFighter,
                        customPortraits = customPortraits,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = activeFighter.name.uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeFighter.style.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = activeFighter.accentColor
                            )
                            val activeArchetype = remember(activeFighter.id) {
                                classifyFighterArchetype(activeFighter)
                            }
                            Surface(
                                color = activeFighter.accentColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.5.dp, activeFighter.accentColor.copy(alpha = 0.48f)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = activeArchetype.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = activeFighter.accentColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.96f else 0.72f),
                        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${activeRecord.wins}W-${activeRecord.losses}L • ${activeRecord.highestCombo}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeRecord.wins > 0) EmeraldGuard else tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = if (clearedForFighter >= totalTrialsForFighter) {
                            EmeraldGuard.copy(alpha = 0.20f)
                        } else {
                            tokens.elevated.copy(alpha = if (tokens.isLight) 0.96f else 0.72f)
                        },
                        border = BorderStroke(
                            0.5.dp,
                            if (clearedForFighter >= totalTrialsForFighter) EmeraldGuard.copy(alpha = 0.7f) else tokens.outline.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (clearedForFighter >= totalTrialsForFighter) {
                                "TRIALS 3/3 MASTERED"
                            } else {
                                "TRIALS $clearedForFighter/$totalTrialsForFighter"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (clearedForFighter >= totalTrialsForFighter) EmeraldGuard else SolarGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = activeFighter.visualMotif,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = SolarGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${activeFighter.signatureSpecialName}: ",
                    style = MaterialTheme.typography.labelLarge,
                    color = SolarGold
                )
            }
            Text(
                text = activeFighter.signatureSpecialDesc,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VioletPlasma.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "ULTIMATE • ${activeFighter.ultimateName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = VioletPlasma,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (!isSingleFighterMode && p1.id != p2.id) {
                    val foe = if (isSelectingP2) p1 else p2
                    val edgeLabel = remember(activeFighter.id, foe.id) {
                        val hpDelta = activeFighter.maxHealth.toInt() - foe.maxHealth.toInt()
                        val pwrDelta = activeFighter.statPower - foe.statPower
                        val spdDelta = activeFighter.statSpeed - foe.statSpeed
                        when {
                            hpDelta >= 120 -> "HP +$hpDelta"
                            pwrDelta > 0 -> "PWR +$pwrDelta"
                            spdDelta > 0 -> "SPD +$spdDelta"
                            hpDelta < 0 -> "HP $hpDelta"
                            else -> "EVEN"
                        }
                    }
                    val edgeColor = if (edgeLabel.contains("+")) EmeraldGuard else SolarGold
                    Surface(
                        color = edgeColor.copy(alpha = 0.12f),
                        border = BorderStroke(0.5.dp, edgeColor.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier.testTag("char_select_matchup_edge_chip")
                    ) {
                        Text(
                            text = edgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = edgeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val previewLabel = when (previewAction) {
                    ActionType.SPECIAL -> "SPECIAL"
                    ActionType.HEAVY -> "HEAVY"
                    ActionType.ULTIMATE -> "ULT"
                    else -> "PREVIEW"
                }
                OutlinedButton(
                    onClick = onPreviewMove,
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.58f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("char_select_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Preview move",
                        tint = SolarGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = previewLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = SolarGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenFrameData,
                    border = BorderStroke(0.5.dp, activeFighter.accentColor.copy(alpha = 0.58f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("char_select_frames_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Fighter frame data",
                        tint = activeFighter.accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "FRAMES",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = activeFighter.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onRequestScout,
                    border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("char_select_scout_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "AI Scout",
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "SCOUT",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val resolvedStriker = remember(strikerId, p1.id) {
                if (strikerId.isNotEmpty() && strikerId != p1.id) {
                    FighterCatalog.byId(strikerId)
                } else {
                    FighterCatalog.fighters.firstOrNull { it.id != p1.id } ?: p1
                }
            }
            Surface(
                color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.96f else 0.78f),
                border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.62f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(top = 4.dp)
                    .clickable(onClick = onCycleStriker)
                    .testTag("char_select_striker_pill")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ASSIST STRIKER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = EmeraldGuard,
                        maxLines = 1
                    )
                    Text(
                        text = "${resolvedStriker.name.uppercase()} ↻",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val p1MasteryLv = remember(p1.id, fighterMasteryXp) {
                FighterMasteryCatalog.computeMastery(fighterMasteryXp[p1.id] ?: 0).level
            }
            AltPalettePickerRow(
                fighterMasteryLevel = p1MasteryLv,
                selectedPaletteId = altPalettes[p1.id] ?: AltPaletteCatalog.DEFAULT_ID,
                enforceLocks = enforceMasteryLocks,
                onSelectPalette = { pal -> onSelectAltPalette(p1.id, pal.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
            FighterGearPickerRow(
                selectedModId = selectedGearModId,
                onSelectMod = { mod -> onSelectGearMod(mod.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }
    }
}
