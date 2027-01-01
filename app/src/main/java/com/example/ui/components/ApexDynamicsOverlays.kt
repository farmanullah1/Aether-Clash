package com.example.ui.components

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FighterDialogueCatalog
import com.example.model.FighterSpec
import com.example.model.GhostLeagueRank
import com.example.model.GhostLeagueState
import com.example.model.HighlightRecapUiState
import com.example.model.RunPerkSpec
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

/**
 * Sleek pre-fight rivalry banter card shown during the Round 1 camera fly-in.
 */
@Composable
fun RivalryBanterBanner(
    p1: FighterSpec,
    p2: FighterSpec,
    customPortraits: Map<String, Bitmap>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val exchange = remember(p1.id, p2.id) { FighterDialogueCatalog.rivalryFor(p1.id, p2.id) }
    Surface(
        color = tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(0.75.dp, SolarGold.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .widthIn(max = 540.dp)
            .fillMaxWidth(0.90f)
            .testTag("hud_rivalry_banter_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "★ ${exchange.rivalryTitle} ★",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                color = SolarGold,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FighterPortraitVisual(
                    fighter = p1,
                    customPortraits = customPortraits,
                    size = 38.dp,
                    borderColor = tokens.accentPrimary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = p1.name.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = tokens.accentPrimary
                    )
                    Text(
                        text = "\"${exchange.p1Line}\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, fontStyle = FontStyle.Italic),
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = p2.name.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = CrimsonStrike
                    )
                    Text(
                        text = "\"${exchange.p2Line}\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, fontStyle = FontStyle.Italic),
                        color = tokens.textPrimary,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FighterPortraitVisual(
                    fighter = p2,
                    customPortraits = customPortraits,
                    size = 38.dp,
                    borderColor = CrimsonStrike
                )
            }
        }
    }
}

/**
 * 3-card passive perk draft overlay displayed between Survival waves and Challenge Tower floors.
 */
@Composable
fun RunPerkDraftModal(
    choices: List<RunPerkSpec>,
    onSelectPerk: (String) -> Unit,
    onSkip: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = if (tokens.isLight) 0.68f else 0.86f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, EmeraldGuard.copy(alpha = 0.72f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .testTag("perk_draft_modal")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DRAFT A RUN PERK",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = EmeraldGuard
                )
                Text(
                    text = "Choose one passive upgrade to carry into the next clash.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    choices.forEach { perk ->
                        val accent = when (perk.accentRole) {
                            "GOLD" -> SolarGold
                            "CRIMSON" -> CrimsonStrike
                            "VIOLET" -> VioletPlasma
                            "EMERALD" -> EmeraldGuard
                            else -> tokens.accentPrimary
                        }
                        Surface(
                            color = tokens.elevated.copy(alpha = 0.94f),
                            border = BorderStroke(0.75.dp, accent.copy(alpha = 0.72f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 120.dp)
                                .clickable { onSelectPerk(perk.id) }
                                .testTag("perk_draft_card_${perk.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = accent.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = perk.shortBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = perk.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = perk.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = tokens.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onSkip,
                    border = BorderStroke(0.5.dp, tokens.outline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("perk_draft_skip_button")
                ) {
                    Text("SKIP & CONTINUE", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                }
            }
        }
    }
}

/**
 * Offline Ghost League seasonal rank header card inside Career Hub Ghost Lab.
 */
@Composable
fun GhostLeagueHeaderCard(
    league: GhostLeagueState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val rankColor = when (league.rank) {
        GhostLeagueRank.BRONZE -> Color(0xFFCD7F32)
        GhostLeagueRank.SILVER -> Color(0xFF90A4AE)
        GhostLeagueRank.GOLD -> SolarGold
        GhostLeagueRank.PLATINUM -> tokens.accentPrimary
        GhostLeagueRank.APEX -> CrimsonStrike
    }
    Surface(
        color = tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(0.75.dp, rankColor.copy(alpha = 0.65f)),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("career_ghost_league_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Ghost League Rank",
                        tint = rankColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "SEASON ${league.seasonId} • ${league.rank.label}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = rankColor
                    )
                }
                Text(
                    text = "${league.leaguePoints} LP • ${league.wins}W-${league.losses}L • STREAK ${league.currentStreak}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                    color = tokens.textPrimary,
                    maxLines = 1
                )
            }
            LinearProgressIndicator(
                progress = { league.rankProgressFraction },
                color = rankColor,
                trackColor = tokens.outline.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            league.nextRankLp?.let { target ->
                Text(
                    text = "${(target - league.leaguePoints).coerceAtLeast(0)} LP to next tier • Peak ${league.peakLp} LP",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = tokens.textSecondary
                )
            } ?: Text(
                text = "APEX TIER ACHIEVED • Peak ${league.peakLp} LP • ${league.promotedRivalIds.size} Elite Rivals Beaten",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SolarGold
            )
        }
    }
}

/**
 * Post-Match AI Play-by-Play Highlight Recap card powered by Firebase AI Logic structured JSON.
 */
@Composable
fun HighlightRecapCard(
    state: HighlightRecapUiState,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    Surface(
        color = tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(0.75.dp, VioletPlasma.copy(alpha = 0.58f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_match_highlight_recap_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = VioletPlasma,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "AI PLAY-BY-PLAY RECAP",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = VioletPlasma
                    )
                }
                if (state is HighlightRecapUiState.Success) {
                    IconButton(
                        onClick = {
                            val summary = state.cards.joinToString("\n\n") { c ->
                                "[${c.timestampLabel}] ${c.phaseLabel}: ${c.headline}\n${c.detail}"
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Aether Clash Match Highlights")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Match Highlights"))
                        },
                        modifier = Modifier
                            .size(AetherDimens.MinTouchTarget)
                            .testTag("post_match_share_recap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share AI highlight recap",
                            tint = tokens.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            when (state) {
                HighlightRecapUiState.Idle -> {
                    Button(
                        onClick = onGenerate,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPlasma, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("post_match_generate_recap_button")
                    ) {
                        Text("GENERATE HIGHLIGHT RECAP", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
                HighlightRecapUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = VioletPlasma, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Breaking down key exchanges…",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
                is HighlightRecapUiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonStrike
                        )
                        OutlinedButton(
                            onClick = onGenerate,
                            border = BorderStroke(0.5.dp, VioletPlasma),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("post_match_retry_recap_button")
                        ) {
                            Text("RETRY RECAP", style = MaterialTheme.typography.labelSmall, color = VioletPlasma)
                        }
                    }
                }
                is HighlightRecapUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.cards.forEach { card ->
                            Surface(
                                color = tokens.elevated.copy(alpha = 0.88f),
                                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = card.phaseLabel.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                            color = SolarGold
                                        )
                                        Text(
                                            text = card.timestampLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMonoFontFamily),
                                            color = tokens.accentPrimary
                                        )
                                    }
                                    Text(
                                        text = card.headline,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = card.detail,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
