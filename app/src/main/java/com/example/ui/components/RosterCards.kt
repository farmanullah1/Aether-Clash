package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ComboTrialsCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.accentColor

@Composable
internal fun RosterFighterCard(
    fighter: FighterSpec,
    isP1: Boolean,
    isP2: Boolean,
    isActive: Boolean,
    isFeatured: Boolean,
    record: FighterRecord?,
    clearedTrials: Set<String>,
    customPortraits: Map<String, Bitmap>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    p2BadgeLabel: String = "CPU",
    survivalBestStreak: Int = 0,
    masteryXp: Int = 0
) {
    val tokens = LocalThemeTokens.current
    val borderColor = when {
        isP1 && isP2 -> SolarGold
        isP1 -> tokens.accentPrimary
        isP2 -> CrimsonStrike
        isFeatured -> SolarGold.copy(alpha = 0.58f)
        else -> tokens.outline
    }
    Surface(
        color = if (isActive) fighter.accentColor.copy(alpha = if (tokens.isLight) 0.18f else 0.22f) else tokens.elevated,
        border = BorderStroke(if (isP1 || isP2) 2.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(if (isFeatured) 64.dp else 56.dp)
            .menuFocusableCard(accent = borderColor, shape = RoundedCornerShape(10.dp))
            .testTag("fighter_card_${fighter.id}")
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            fighter.accentColor.copy(alpha = if (isFeatured) 0.24f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isFeatured) 10.dp else 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FighterPortraitVisual(
                    fighter = fighter,
                    customPortraits = customPortraits,
                    size = if (isFeatured) 42.dp else 30.dp,
                    borderWidth = if (isFeatured) 1.5.dp else 1.dp
                )
                Spacer(modifier = Modifier.width(if (isFeatured) 8.dp else 6.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fighter.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isFeatured) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isFeatured) {
                            Surface(
                                color = SolarGold.copy(alpha = 0.20f),
                                border = BorderStroke(0.75.dp, SolarGold),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "NEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SolarGold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        val fTrials = ComboTrialsCatalog.trialsFor(fighter)
                        if (fTrials.all { it.id in clearedTrials }) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "All trials mastered",
                                tint = SolarGold,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isFeatured) "${fighter.style} • ${fighter.signatureSpecialName}" else fighter.style,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = fighter.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val hasRecord = record != null && (record.wins > 0 || record.losses > 0)
                    if (hasRecord || survivalBestStreak > 0 || masteryXp > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (masteryXp > 0) {
                                val mastery = com.example.model.FighterMasteryCatalog.computeMastery(masteryXp)
                                Text(
                                    text = "LV${mastery.level}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color(mastery.rank.colorHex),
                                    maxLines = 1
                                )
                            }
                            if (record != null && (record.wins > 0 || record.losses > 0)) {
                                Text(
                                    text = "${record.wins}W-${record.losses}L",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                            if (survivalBestStreak > 0) {
                                Text(
                                    text = stringResource(R.string.cs_survival_best_badge, survivalBestStreak),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldGuard,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("fighter_survival_best_${fighter.id}")
                                )
                            }
                        }
                    }
                }
            }
            if (isP1 || isP2) {
                val tagText = when {
                    isP1 && isP2 -> "1/2"
                    isP1 -> "P1"
                    else -> p2BadgeLabel
                }
                Surface(
                    color = borderColor,
                    shape = RoundedCornerShape(bottomStart = 6.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = tagText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = if (isP1) Color(0xFF0A0E17) else Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun FighterSlotChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = if (selected) accent.copy(alpha = if (tokens.isLight) 0.16f else 0.22f) else tokens.elevated,
        border = BorderStroke(1.dp, if (selected) accent else tokens.outline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .menuFocusableCard(accent = accent, shape = RoundedCornerShape(8.dp))
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun StatMeter(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            modifier = Modifier.width(54.dp)
        )
        LinearProgressIndicator(
            progress = { (value / 10f).coerceIn(0f, 1f) },
            color = color,
            trackColor = tokens.elevated,
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$value",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textPrimary
        )
    }
}
