package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerPrefsRepository
import com.example.model.ChallengeTowerCatalog
import com.example.model.FighterCatalog
import com.example.model.FighterDialogueCatalog
import com.example.model.FighterMasteryCatalog
import com.example.model.FighterRecord
import com.example.model.HeadToHeadRecord
import com.example.model.MasteryRewardCatalog
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPlasma

private enum class CareerTab(val label: String) {
    ANALYTICS("ANALYTICS"),
    MATCHUPS("MATCHUPS"),
    CODEX("CODEX"),
    MILESTONES("TROPHIES"),
    QUESTS("QUESTS")
}

@Composable
fun CareerHubScreen(
    fighterRecords: Map<String, FighterRecord>,
    headToHeadRecords: Map<String, HeadToHeadRecord>,
    fighterMasteryXp: Map<String, Int>,
    unlockedCodexEndings: Set<String>,
    towerStars: Map<Int, Int>,
    tournamentCrowns: Int,
    clearedTrialsCount: Int,
    survivalBestStreak: Int = 0,
    customPortraits: Map<String, Bitmap>,
    playerCallsign: String = "Challenger",
    weeklyQuestRaw: String = "",
    onClaimWeeklyQuest: (com.example.model.WeeklyQuestSpec) -> Unit = {},
    towerBestTimes: Map<Int, Int> = emptyMap(),
    drillBestStreaks: Map<com.example.model.TrainingDummyPreset, Int> = emptyMap(),
    onClaimAllWeeklyQuests: () -> Unit = {},
    onOpenCustomize: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(CareerTab.ANALYTICS) }
    val activeWeekKey = remember {
        com.example.model.WeeklyQuestCatalog.utcWeekKeyFromEpochMillis(System.currentTimeMillis())
    }
    val weeklyQuestState = remember(weeklyQuestRaw, activeWeekKey) {
        com.example.model.WeeklyQuestState.decode(weeklyQuestRaw, activeWeekKey)
    }
    val (weeklyEarnedXp, weeklyClaimableCount) = remember(activeWeekKey, weeklyQuestState) {
        com.example.model.computeWeeklyXpTotals(activeWeekKey, weeklyQuestState)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("career_hub_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.Center)
                .padding(horizontal = AetherDimens.ScreenHorizontalPadding, vertical = AetherDimens.ScreenVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("career_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back_cd),
                        tint = AetherCyan
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CAREER & CODEX",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Analytics, fighter matchups, mastery perks & unlocked Arcade endings",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (weeklyClaimableCount > 0) SolarGold.copy(alpha = 0.2f) else ObsidianElevated,
                    border = BorderStroke(
                        AetherDimens.StrokeThin,
                        if (weeklyClaimableCount > 0) SolarGold else AetherCyan.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("career_weekly_xp_badge")
                        .clickable { activeTab = CareerTab.QUESTS }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (weeklyClaimableCount > 0) {
                                "+$weeklyEarnedXp WK XP • $weeklyClaimableCount!"
                            } else {
                                "+$weeklyEarnedXp WK XP"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (weeklyClaimableCount > 0) SolarGold else AetherCyan,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (!sharing) {
                            sharing = true
                            val totalWins = fighterRecords.values.sumOf { it.wins }
                            val totalLosses = fighterRecords.values.sumOf { it.losses }
                            val totalMatches = totalWins + totalLosses
                            val winRate = if (totalMatches > 0) (totalWins * 100f / totalMatches).toInt() else 0
                            val bestCombo = fighterRecords.values.maxOfOrNull { it.highestCombo } ?: 0
                            val summary = MasteryRewardCatalog.totalMasterySummary(fighterMasteryXp)
                            val earnedStars = ChallengeTowerCatalog.totalStars(towerStars)
                            scope.launch {
                                try {
                                    com.example.ai.CareerCardShareHelper.shareCareerCard(
                                        context = context,
                                        callsign = playerCallsign,
                                        winRatePercent = winRate,
                                        totalWins = totalWins,
                                        totalLosses = totalLosses,
                                        bestCombo = bestCombo,
                                        towerStars = earnedStars,
                                        tournamentCrowns = tournamentCrowns,
                                        totalMasteryXp = summary.totalXp,
                                        peakMasteryLevel = summary.highestLevel,
                                        codexUnlockedCount = unlockedCodexEndings.size
                                    )
                                } finally {
                                    sharing = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("career_share_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share career stats card",
                        tint = SolarGold
                    )
                }
            }

            // Tab selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                CareerTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        color = if (selected) AetherCyan.copy(alpha = 0.2f) else ObsidianElevated,
                        border = BorderStroke(
                            AetherDimens.StrokeThin,
                            if (selected) AetherCyan else ObsidianOutline
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .minimumInteractiveComponentSize()
                            .testTag("career_tab_${tab.name.lowercase()}")
                            .clickable { activeTab = tab }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) AetherCyan else TextSecondary
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    CareerTab.ANALYTICS -> AnalyticsTabContent(
                        fighterRecords = fighterRecords,
                        fighterMasteryXp = fighterMasteryXp,
                        towerStars = towerStars,
                        tournamentCrowns = tournamentCrowns,
                        clearedTrialsCount = clearedTrialsCount,
                        customPortraits = customPortraits,
                        towerBestTimes = towerBestTimes,
                        drillBestStreaks = drillBestStreaks,
                        onOpenCustomize = onOpenCustomize
                    )
                    CareerTab.MATCHUPS -> MatchupMatrixTabContent(
                        headToHeadRecords = headToHeadRecords,
                        customPortraits = customPortraits
                    )
                    CareerTab.CODEX -> StoryCodexTabContent(
                        unlockedCodexEndings = unlockedCodexEndings,
                        fighterMasteryXp = fighterMasteryXp,
                        customPortraits = customPortraits
                    )
                    CareerTab.MILESTONES -> MilestonesTabContent(
                        tournamentCrowns = tournamentCrowns,
                        clearedTrialsCount = clearedTrialsCount,
                        survivalBestStreak = survivalBestStreak,
                        fighterRecords = fighterRecords,
                        headToHeadRecords = headToHeadRecords
                    )
                    CareerTab.QUESTS -> WeeklyQuestsTabContent(
                        weeklyQuestRaw = weeklyQuestRaw,
                        onClaimQuest = onClaimWeeklyQuest,
                        onClaimAll = onClaimAllWeeklyQuests
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsTabContent(
    fighterRecords: Map<String, FighterRecord>,
    fighterMasteryXp: Map<String, Int>,
    towerStars: Map<Int, Int>,
    tournamentCrowns: Int,
    clearedTrialsCount: Int,
    customPortraits: Map<String, Bitmap>,
    towerBestTimes: Map<Int, Int> = emptyMap(),
    drillBestStreaks: Map<com.example.model.TrainingDummyPreset, Int> = emptyMap(),
    onOpenCustomize: () -> Unit = {}
) {
    val totalWins = remember(fighterRecords) { fighterRecords.values.sumOf { it.wins } }
    val totalLosses = remember(fighterRecords) { fighterRecords.values.sumOf { it.losses } }
    val totalMatches = totalWins + totalLosses
    val winRate = if (totalMatches > 0) (totalWins * 100f / totalMatches).toInt() else 0
    val bestCombo = remember(fighterRecords) { fighterRecords.values.maxOfOrNull { it.highestCombo } ?: 0 }
    val masterySummary = remember(fighterMasteryXp) { MasteryRewardCatalog.totalMasterySummary(fighterMasteryXp) }
    val earnedTowerStars = remember(towerStars) { ChallengeTowerCatalog.totalStars(towerStars) }
    val unlockedPerks = remember(masterySummary.highestLevel) {
        MasteryRewardCatalog.unlockedRewardsForLevel(masterySummary.highestLevel)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
        contentPadding = PaddingValues(bottom = AetherDimens.Space16)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                CareerStatTile("WIN RATE", "$winRate%", "$totalWins W • $totalLosses L", EmeraldGuard, Modifier.weight(1f))
                CareerStatTile("BEST COMBO", "$bestCombo", "MAX HITS", SolarGold, Modifier.weight(1f))
                CareerStatTile("TOWER", "$earnedTowerStars★", "OF ${ChallengeTowerCatalog.TOTAL_MAX_STARS}", AetherCyan, Modifier.weight(1f))
                CareerStatTile("CROWNS", "$tournamentCrowns", "$clearedTrialsCount TRIALS", VioletPlasma, Modifier.weight(1f))
            }
        }

        item {
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, SolarGold.copy(alpha = 0.6f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL MASTERY XP",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolarGold
                        )
                        Text(
                            text = "${masterySummary.totalXp} XP • LV ${masterySummary.combinedLevel} SUM",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = AetherCyan
                        )
                    }
                    Text(
                        text = "Peak Fighter Rank: ${masterySummary.highestRank.label} (Lv ${masterySummary.highestLevel}) • ${unlockedPerks.size}/${MasteryRewardCatalog.rewards.size} perks unlocked",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MasteryRewardCatalog.rewards.forEach { perk ->
                            val unlocked = masterySummary.highestLevel >= perk.requiredLevel
                            val color = if (unlocked) EmeraldGuard else TextMuted
                            Surface(
                                color = if (unlocked) EmeraldGuard.copy(alpha = 0.14f) else ObsidianElevated,
                                border = BorderStroke(0.5.dp, color.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = if (unlocked && perk.kind != "CODEX") {
                                    Modifier
                                        .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                        .clickable(onClick = onOpenCustomize)
                                } else {
                                    Modifier
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (unlocked) "✓ Lv${perk.requiredLevel} ${perk.label}${if (perk.kind != "CODEX") " • EQUIP" else ""}" else "Lv${perk.requiredLevel} ${perk.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                Surface(
                    color = ObsidianSurface,
                    border = BorderStroke(AetherDimens.StrokeThin, AetherCyan.copy(alpha = 0.55f)),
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
                            color = AetherCyan
                        )
                        val sortedTimes = remember(towerBestTimes) {
                            towerBestTimes.entries.sortedBy { it.value }.take(4)
                        }
                        if (sortedTimes.isEmpty()) {
                            Text(
                                text = "Clear Tower floors to log best clear times.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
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
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = com.example.model.TowerBestTimesCodec.formatSeconds(sec),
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
                    color = ObsidianSurface,
                    border = BorderStroke(AetherDimens.StrokeThin, EmeraldGuard.copy(alpha = 0.55f)),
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
                                color = TextSecondary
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
                                        color = TextPrimary,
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

        items(FighterCatalog.fighters, key = { it.id }) { fighter ->
            val rec = fighterRecords[fighter.id] ?: FighterRecord()
            val xp = fighterMasteryXp[fighter.id] ?: 0
            val info = FighterMasteryCatalog.computeMastery(xp)
            val rankColor = Color(info.rank.colorHex)
            val matches = rec.wins + rec.losses
            val fWinRate = if (matches > 0) (rec.wins * 100f / matches).toInt() else 0

            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, ObsidianOutline),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AetherDimens.Space12, vertical = AetherDimens.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
                ) {
                    FighterPortraitVisual(
                        fighter = fighter,
                        customPortraits = customPortraits,
                        size = 40.dp,
                        borderColor = rankColor
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${fighter.name} • LV ${info.level} ${info.rank.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${rec.wins}W–${rec.losses}L ($fWinRate%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (fWinRate >= 50 && matches > 0) EmeraldGuard else TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(ObsidianVoid, RoundedCornerShape(2.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(info.progressFraction)
                                    .background(rankColor, RoundedCornerShape(2.dp))
                            )
                        }
                        Text(
                            text = "${info.xp} XP • Best Combo ${rec.highestCombo} • Next Lv: ${info.xpIntoLevel}/${info.xpForNextLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerStatTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianSurface,
        border = BorderStroke(AetherDimens.StrokeThin, accent.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Black
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MatchupMatrixTabContent(
    headToHeadRecords: Map<String, HeadToHeadRecord>,
    customPortraits: Map<String, Bitmap>
) {
    val fighters = FighterCatalog.fighters
    var selectedPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
    ) {
        Text(
            text = "Rows = Your fighter • Columns = Opponent. Tap any cell to inspect your head-to-head rivalry.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        selectedPair?.let { (p1Id, p2Id) ->
            val f1 = FighterCatalog.byId(p1Id)
            val f2 = FighterCatalog.byId(p2Id)
            val rec = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(p1Id, p2Id)] ?: HeadToHeadRecord()
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, AetherCyan.copy(alpha = 0.7f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FighterPortraitVisual(f1, customPortraits, 32.dp)
                    Text(
                        text = "${f1.name} vs ${f2.name}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    val total = rec.wins + rec.losses
                    val rate = if (total > 0) "${(rec.wins * 100f / total).toInt()}%" else "—"
                    Text(
                        text = "${rec.wins}W–${rec.losses}L ($rate)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (rec.wins > rec.losses) EmeraldGuard else if (rec.losses > rec.wins) CrimsonStrike else SolarGold
                    )
                }
            }
        }

        val hScroll = rememberScrollState()
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(hScroll),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.width(64.dp).height(34.dp), contentAlignment = Alignment.Center) {
                        Text("P1 \\ P2", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                    }
                    fighters.forEach { opp ->
                        Box(modifier = Modifier.width(48.dp).height(34.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = opp.name.take(3).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = AetherCyan
                            )
                        }
                    }
                }
            }
            items(fighters, key = { it.id }) { rowFighter ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.width(64.dp).height(44.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = rowFighter.name.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    fighters.forEach { colFighter ->
                        val rec = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(rowFighter.id, colFighter.id)]
                            ?: HeadToHeadRecord()
                        val total = rec.wins + rec.losses
                        val cellColor = when {
                            total == 0 -> ObsidianElevated
                            rec.wins > rec.losses -> EmeraldGuard.copy(alpha = 0.25f)
                            rec.losses > rec.wins -> CrimsonStrike.copy(alpha = 0.25f)
                            else -> SolarGold.copy(alpha = 0.20f)
                        }
                        val textColor = when {
                            total == 0 -> TextMuted
                            rec.wins > rec.losses -> EmeraldGuard
                            rec.losses > rec.wins -> CrimsonStrike
                            else -> SolarGold
                        }
                        Surface(
                            color = cellColor,
                            border = BorderStroke(
                                0.5.dp,
                                if (selectedPair == rowFighter.id to colFighter.id) AetherCyan else ObsidianOutline
                            ),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .size(width = 48.dp, height = 44.dp)
                                .clickable { selectedPair = rowFighter.id to colFighter.id }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (total == 0) "·" else "${rec.wins}-${rec.losses}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = textColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryCodexTabContent(
    unlockedCodexEndings: Set<String>,
    fighterMasteryXp: Map<String, Int>,
    customPortraits: Map<String, Bitmap>
) {
    val fighters = FighterCatalog.fighters
    val unlockedCount = remember(unlockedCodexEndings, fighterMasteryXp) {
        fighters.count { f ->
            val lvl = FighterMasteryCatalog.computeMastery(fighterMasteryXp[f.id] ?: 0).level
            f.id in unlockedCodexEndings || lvl >= MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
        contentPadding = PaddingValues(bottom = AetherDimens.Space16)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = SolarGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ARCHIVED ARCADE ENDINGS",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarGold
                    )
                }
                Text(
                    text = "$unlockedCount / ${fighters.size} UNLOCKED",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = AetherCyan
                )
            }
        }

        items(fighters, key = { it.id }) { fighter ->
            val masteryLvl = FighterMasteryCatalog.computeMastery(fighterMasteryXp[fighter.id] ?: 0).level
            val isUnlocked = fighter.id in unlockedCodexEndings || masteryLvl >= MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL
            val dialogue = remember(fighter.id) { FighterDialogueCatalog.forFighter(fighter.id) }

            Surface(
                color = ObsidianSurface,
                border = BorderStroke(
                    AetherDimens.StrokeThin,
                    if (isUnlocked) SolarGold.copy(alpha = 0.6f) else ObsidianOutline
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("codex_card_${fighter.id}")
            ) {
                Column(
                    modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
                    ) {
                        FighterPortraitVisual(
                            fighter = fighter,
                            customPortraits = customPortraits,
                            size = 46.dp,
                            borderColor = if (isUnlocked) SolarGold else ObsidianOutline
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${fighter.name.uppercase()} • ${fighter.style.uppercase()}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isUnlocked) TextPrimary else TextMuted
                            )
                            Text(
                                text = "Signature: ${fighter.signatureSpecialName} • Ult: ${fighter.ultimateName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherCyan
                            )
                        }
                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Ending locked",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "Intro: \"${dialogue.introLine}\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = TextSecondary
                    )
                    if (isUnlocked) {
                        Text(
                            text = "Victory: \"${dialogue.victoryQuote}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = EmeraldGuard
                        )
                        Surface(
                            color = ObsidianElevated,
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dialogue.arcadeEnding,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Unlock by clearing Arcade Mode with ${fighter.name} or reaching Mastery Lv ${MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestonesTabContent(
    tournamentCrowns: Int,
    clearedTrialsCount: Int,
    survivalBestStreak: Int,
    fighterRecords: Map<String, FighterRecord>,
    headToHeadRecords: Map<String, HeadToHeadRecord>
) {
    val specs = remember(tournamentCrowns, clearedTrialsCount, survivalBestStreak, fighterRecords, headToHeadRecords) {
        com.example.model.MilestoneCatalog.evaluate(
            tournamentCrowns = tournamentCrowns,
            clearedTrialsCount = clearedTrialsCount,
            survivalBestStreak = survivalBestStreak,
            fighterRecords = fighterRecords,
            headToHead = headToHeadRecords
        )
    }
    val unlockedCount = remember(specs) { specs.count { it.unlocked } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("career_milestones_list"),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
        contentPadding = PaddingValues(bottom = AetherDimens.Space16)
    ) {
        item {
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, SolarGold.copy(alpha = 0.65f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AetherDimens.CardPaddingStandard),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TROPHIES & MILESTONES",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolarGold
                        )
                        Text(
                            text = "Complete feats across Tournament, Trials, Survival & Rivalries",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "$unlockedCount / ${specs.size}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = if (unlockedCount == specs.size) EmeraldGuard else SolarGold
                    )
                }
            }
        }
        items(specs, key = { it.id }) { spec ->
            val accent = if (spec.unlocked) EmeraldGuard else AetherCyan
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, if (spec.unlocked) EmeraldGuard.copy(alpha = 0.75f) else ObsidianOutline),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("milestone_card_${spec.id}")
            ) {
                Column(
                    modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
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
                                color = if (spec.unlocked) EmeraldGuard else TextPrimary
                            )
                            Text(
                                text = "${spec.description} • Reward: ${spec.rewardTitleLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = if (spec.unlocked) "UNLOCKED" else "${spec.current.coerceAtMost(spec.target)}/${spec.target}",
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
                            .height(6.dp)
                            .background(ObsidianElevated, RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(spec.progressFraction)
                                .background(accent, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyQuestsTabContent(
    weeklyQuestRaw: String,
    onClaimQuest: (com.example.model.WeeklyQuestSpec) -> Unit,
    onClaimAll: () -> Unit = {}
) {
    val weekKey = remember {
        com.example.model.WeeklyQuestCatalog.utcWeekKeyFromEpochMillis(System.currentTimeMillis())
    }
    val quests = remember(weekKey) {
        com.example.model.WeeklyQuestCatalog.questsForWeek(weekKey)
    }
    val questState = remember(weeklyQuestRaw, weekKey) {
        com.example.model.WeeklyQuestState.decode(weeklyQuestRaw, weekKey)
    }
    val (earnedXp, claimableCount) = remember(weekKey, questState) {
        com.example.model.computeWeeklyXpTotals(weekKey, questState)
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
                        color = TextSecondary
                    )
                }
                if (claimableCount > 0) {
                    androidx.compose.material3.Button(
                        onClick = onClaimAll,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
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
                else -> AetherCyan
            }
            val fraction = if (spec.targetCount <= 0) 1f else (progress.toFloat() / spec.targetCount.toFloat()).coerceIn(0f, 1f)
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, accent.copy(alpha = if (completed) 0.9f else 0.45f)),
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
                                color = if (claimed) EmeraldGuard else TextPrimary
                            )
                            Text(
                                text = "${spec.description} • +${spec.bonusMasteryXp} XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (completed && !claimed) {
                            androidx.compose.material3.Button(
                                onClick = { onClaimQuest(spec) },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = SolarGold,
                                    contentColor = ObsidianVoid
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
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
                            .background(ObsidianElevated, RoundedCornerShape(3.dp))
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


