package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HeadToHeadRecord
import com.example.model.PersonalBestFlags
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold

@Composable
fun PostMatchPbBadgesRow(
    personalBests: PersonalBestFlags,
    modifier: Modifier = Modifier
) {
    if (!personalBests.hasAny) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 8.dp)
            .testTag("post_match_pb_badges_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (personalBests.newBestCombo) {
            PostMatchPbBadge("★ NEW COMBO PB", SolarGold)
        }
        if (personalBests.newBestTowerTime) {
            PostMatchPbBadge("⏱ NEW TOWER PB TIME", LocalThemeTokens.current.accentPrimary)
        }
        if (personalBests.newBestTowerStars) {
            PostMatchPbBadge("★ NEW TOWER STARS", EmeraldGuard)
        }
    }
}

@Composable
private fun PostMatchPbBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PostMatchH2HDeltaCard(
    opponentName: String,
    record: HeadToHeadRecord,
    p1Won: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val accent = if (p1Won) EmeraldGuard else CrimsonStrike
    val deltaText = if (p1Won) "+1 W" else "+1 L"
    val total = record.wins + record.losses
    val winPct = if (total > 0) (record.wins * 100f / total).toInt() else 0
    Surface(
        color = tokens.elevated,
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .testTag("post_match_h2h_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "H2H vs ${opponentName.uppercase()}: ${record.wins}–${record.losses} ($winPct%)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = tokens.textSecondary
            )
            Surface(
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(0.5.dp, accent.copy(alpha = 0.75f)),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Black
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun PostMatchCombatBreakdownCard(
    telemetry: com.example.model.MatchTelemetry,
    p1Name: String,
    p2Name: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val accent = tokens.accentPrimary
    val breakdown = androidx.compose.runtime.remember(telemetry) {
        com.example.model.computeMatchCombatBreakdown(telemetry)
    }
    Surface(
        color = tokens.elevated,
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.34f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .testTag("post_match_breakdown_card")
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "COMBAT BREAKDOWN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = accent
                )
                Text(
                    text = "${breakdown.totalCleanActions} CLEAN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = SolarGold
                )
            }
            BreakdownBarRow(
                label = "DMG SHARE (${p1Name.take(3).uppercase()} vs ${p2Name.take(3).uppercase()})",
                valueLabel = "${(breakdown.p1DamageShare * 100f).toInt()}%",
                fraction = breakdown.p1DamageShare,
                accent = accent
            )
            BreakdownBarRow(
                label = "OFFENSE",
                valueLabel = "${breakdown.offenseScore}",
                fraction = breakdown.offenseScore / 100f,
                accent = SolarGold
            )
            BreakdownBarRow(
                label = "DEFENSE",
                valueLabel = "${breakdown.defenseScore}",
                fraction = breakdown.defenseScore / 100f,
                accent = EmeraldGuard
            )
            if (telemetry.p1SpecialsUsed > 0) {
                BreakdownBarRow(
                    label = "SPECIAL HIT",
                    valueLabel = "${breakdown.specialHitRatePct}%",
                    fraction = breakdown.specialHitRatePct / 100f,
                    accent = com.example.ui.theme.VioletPlasma
                )
            }
        }
    }
}

@Composable
private fun BreakdownBarRow(
    label: String,
    valueLabel: String,
    fraction: Float,
    accent: Color
) {
    val tokens = LocalThemeTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(
                    tokens.background,
                    RoundedCornerShape(3.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(accent, RoundedCornerShape(3.dp))
            )
        }
    }
}

