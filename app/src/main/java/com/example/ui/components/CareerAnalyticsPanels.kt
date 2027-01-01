package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import com.example.model.TowerBestTimesCodec
import com.example.model.TrainingDummyPreset
import com.example.model.WeeklyQuestCatalog
import com.example.model.WeeklyQuestSpec
import com.example.model.WeeklyQuestState
import com.example.model.computeTowerSpeedrunSummary
import com.example.model.computeWeeklyXpTotals
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
fun TowerSpeedrunTotalsCard(
    towerBestTimes: Map<Int, Int>,
    championStreak: Int,
    bestChampionStreak: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val summary = remember(towerBestTimes) { computeTowerSpeedrunSummary(towerBestTimes) }
    val rankColor = when (summary.rankLabel) {
        "S" -> SolarGold
        "A" -> tokens.accentPrimary
        "B" -> EmeraldGuard
        "C" -> VioletPlasma
        else -> tokens.textSecondary
    }
    Surface(
        color = tokens.surface,
        border = BorderStroke(0.5.dp, rankColor.copy(alpha = 0.48f)),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("career_speedrun_totals_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AetherDimens.CardPaddingStandard, vertical = AetherDimens.Space10),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "SPEEDRUN & TOURNAMENT STREAK",
                    style = MaterialTheme.typography.labelLarge,
                    color = rankColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val totalTimeText = if (summary.timedFloorsCount > 0) {
                    "Total ${TowerBestTimesCodec.formatSeconds(summary.totalSeconds)} • Avg ${TowerBestTimesCodec.formatSeconds(summary.averageSeconds)} (${summary.timedFloorsCount} floors)"
                } else {
                    "Clear Tower floors to earn a speedrun rank"
                }
                Text(
                    text = totalTimeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Champion Streak: $championStreak (Best $bestChampionStreak)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = SolarGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("career_champion_streak_label")
                )
            }
            Surface(
                color = rankColor.copy(alpha = 0.14f),
                border = BorderStroke(0.5.dp, rankColor.copy(alpha = 0.72f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("career_speedrun_rank_badge")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (summary.timedFloorsCount > 0) summary.rankLabel else "—",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = rankColor
                    )
                    Text(
                        text = "RANK",
                        style = MaterialTheme.typography.labelSmall,
                        color = rankColor
                    )
                }
            }
        }
    }
}

@Composable
fun TowerAndDrillPbsCardRow(
    towerBestTimes: Map<Int, Int>,
    drillBestStreaks: Map<TrainingDummyPreset, Int>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
    ) {
        Surface(
            color = tokens.surface,
            border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.42f)),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .weight(1f)
                .testTag("career_tower_pbs_card")
        ) {
            Column(
                modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
                verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
            ) {
                Text(
                    text = "TOWER SPEEDRUN PBs",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accentPrimary
                )
                val sortedTimes = remember(towerBestTimes) {
                    towerBestTimes.entries.sortedBy { it.value }.take(4)
                }
                if (sortedTimes.isEmpty()) {
                    Text(
                        text = "Clear Tower floors to log best clear times.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                } else {
                    sortedTimes.forEach { (floor, sec) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "FLOOR $floor",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = TowerBestTimesCodec.formatSeconds(sec),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SolarGold
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = tokens.surface,
            border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.42f)),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .weight(1f)
                .testTag("career_drill_pbs_card")
        ) {
            Column(
                modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
                verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
            ) {
                Text(
                    text = "TRAINING DRILL PBs",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldGuard
                )
                val bestDrills = remember(drillBestStreaks) {
                    drillBestStreaks.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(4)
                }
                if (bestDrills.isEmpty()) {
                    Text(
                        text = "Complete drills in Training Lab to record streaks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                } else {
                    bestDrills.forEach { (preset, streak) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = preset.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${streak}×",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldGuard
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyQuestsTabContent(
    weeklyQuestRaw: String,
    onClaimQuest: (WeeklyQuestSpec) -> Unit,
    onClaimAll: () -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    val weekKey = remember {
        WeeklyQuestCatalog.utcWeekKeyFromEpochMillis(System.currentTimeMillis())
    }
    val quests = remember(weekKey) {
        WeeklyQuestCatalog.questsForWeek(weekKey)
    }
    val questState = remember(weeklyQuestRaw, weekKey) {
        WeeklyQuestState.decode(weeklyQuestRaw, weekKey)
    }
    val (earnedXp, claimableCount) = remember(weekKey, questState) {
        computeWeeklyXpTotals(weekKey, questState)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("career_weekly_quests_list"),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WEEKLY COMBAT QUESTS • $weekKey",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SolarGold
                    )
                    Text(
                        text = "Earned this week: +$earnedXp Mastery XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                if (claimableCount > 0) {
                    Button(
                        onClick = onClaimAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarGold,
                            contentColor = ObsidianVoid
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("weekly_quests_claim_all_button")
                    ) {
                        Text(
                            text = "CLAIM ALL ($claimableCount)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
                        )
                    }
                }
            }
        }
        items(quests, key = { it.id }) { spec ->
            val progress = questState.progressFor(spec).coerceAtMost(spec.targetCount)
            val completed = questState.isCompleted(spec)
            val claimed = questState.isClaimed(spec)
            val accent = when {
                claimed -> EmeraldGuard
                completed -> SolarGold
                else -> tokens.accentPrimary
            }
            val fraction = if (spec.targetCount <= 0) 1f else (progress.toFloat() / spec.targetCount.toFloat()).coerceIn(0f, 1f)
            Surface(
                color = tokens.surface,
                border = BorderStroke(0.5.dp, accent.copy(alpha = if (completed) 0.72f else 0.36f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weekly_quest_card_${spec.id}")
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.title.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (claimed) EmeraldGuard else tokens.textPrimary
                            )
                            Text(
                                text = "${spec.description} • +${spec.bonusMasteryXp} XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        if (completed && !claimed) {
                            Button(
                                onClick = { onClaimQuest(spec) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SolarGold,
                                    contentColor = ObsidianVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("weekly_quest_claim_${spec.id}")
                            ) {
                                Text("CLAIM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                            }
                        } else {
                            Text(
                                text = if (claimed) "CLAIMED" else "$progress/${spec.targetCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(tokens.elevated, RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(accent, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}
