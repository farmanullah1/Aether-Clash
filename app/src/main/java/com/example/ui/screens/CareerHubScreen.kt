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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.data.PlayerPrefsRepository
import com.example.model.ChallengeTowerCatalog
import com.example.model.FighterCatalog
import com.example.model.FighterDialogueCatalog
import com.example.model.FighterMasteryCatalog
import com.example.model.FighterRecord
import com.example.model.HeadToHeadRecord
import com.example.model.MasteryRewardCatalog
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.components.TowerAndDrillPbsCardRow
import com.example.ui.components.TowerSpeedrunTotalsCard
import com.example.ui.components.WeeklyQuestsTabContent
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
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import com.example.model.BackdropGradientStyle
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.VioletPlasma

private enum class CareerTab(val label: String) {
    ANALYTICS("ANALYTICS"),
    MATCHUPS("MATCHUPS"),
    GHOSTS("GHOST LAB"),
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
    tournamentChampionStreak: Int = 0,
    tournamentBestChampionStreak: Int = 0,
    onOpenCustomize: () -> Unit = {},
    onOpenCloud: () -> Unit = {},
    ghostDnaList: List<com.example.model.ShadowGhostDna> = emptyList(),
    ghostRivalRecords: Map<String, com.example.model.GhostRivalRecord> = emptyMap(),
    ghostLeagueState: com.example.model.GhostLeagueState = com.example.model.GhostLeagueState(),
    dailyBountyState: com.example.model.DailyBountyProgressState = com.example.model.DailyBountyProgressState(),
    onClaimDailyBounty: (String) -> Unit = {},
    onClaimSeasonTier: (Int) -> Unit = {},
    onImportGhostCode: (String) -> com.example.model.ShadowGhostDna? = { null },
    onChallengeGhost: (com.example.model.ShadowGhostDna) -> Unit = {},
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
    val snapWins = remember(fighterRecords) { fighterRecords.values.sumOf { it.wins } }
    val snapLosses = remember(fighterRecords) { fighterRecords.values.sumOf { it.losses } }
    val snapWinPct = if (snapWins + snapLosses > 0) (snapWins * 100f / (snapWins + snapLosses)).toInt() else 0
    val snapMastery = remember(fighterMasteryXp) { MasteryRewardCatalog.totalMasterySummary(fighterMasteryXp) }
    val snapStars = remember(towerStars) { ChallengeTowerCatalog.totalStars(towerStars) }
    val bannerRes = remember(activeTab) {
        if (activeTab == CareerTab.GHOSTS) {
            BundledArtCatalog.ghostLabBannerRes()
        } else {
            BundledArtCatalog.towerSpireBannerRes()
        }
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(id = bannerRes) else null
    val tokens = LocalThemeTokens.current
    val globalBackdrop = LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.CAREER_HUB)
    val bgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && globalBackdrop.blurDp > 0.5f) {
        Modifier.fillMaxSize().blur(globalBackdrop.blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }
    val veilAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && globalBackdrop.blurDp > 0.5f) {
        (globalBackdrop.dimAlpha + (globalBackdrop.blurDp / 20f) * 0.14f).coerceIn(0.20f, 0.98f)
    } else {
        globalBackdrop.dimAlpha
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .testTag("career_hub_screen")
    ) {
        AsyncImage(
            model = bannerRes,
            contentDescription = "Career sanctuary atmosphere",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = bgModifier
        )
        val veilBrush = when (globalBackdrop.gradientStyle) {
            BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
                0.0f to tokens.background.copy(alpha = (veilAlpha * 0.80f).coerceIn(0.18f, 0.98f)),
                0.28f to tokens.background.copy(alpha = veilAlpha.coerceIn(0.24f, 0.98f)),
                1.0f to tokens.background.copy(alpha = (veilAlpha + 0.14f).coerceIn(0.36f, 0.99f))
            )
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.18f else 0.15f),
                    tokens.background.copy(alpha = veilAlpha),
                    tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.36f, 0.99f))
                ),
                start = Offset(0f, 0f),
                end = Offset(1400f, 1200f)
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (veilAlpha * 0.86f).coerceIn(0.22f, 0.98f)),
                    tokens.background.copy(alpha = (veilAlpha + 0.14f).coerceIn(0.45f, 0.99f))
                ),
                radius = 1100f
            )
            BackdropGradientStyle.SOLID_MINIMAL -> Brush.verticalGradient(
                listOf(
                    tokens.background.copy(alpha = veilAlpha.coerceIn(0.35f, 0.99f)),
                    tokens.background.copy(alpha = veilAlpha.coerceIn(0.35f, 0.99f))
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 980.dp)
                .align(Alignment.Center)
                .padding(horizontal = AetherDimens.ScreenHorizontalPadding, vertical = AetherDimens.ScreenVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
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
                        tint = tokens.accentPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CAREER & CODEX",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Stats, matchups, mastery & endings",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (weeklyClaimableCount > 0) SolarGold.copy(alpha = 0.16f) else tokens.elevated,
                    border = BorderStroke(
                        0.5.dp,
                        if (weeklyClaimableCount > 0) SolarGold.copy(alpha = 0.72f) else tokens.accentPrimary.copy(alpha = 0.42f)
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
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.72f),
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("career_open_cloud_pill")
                        .clickable(onClick = onOpenCloud)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "CLOUD →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolarGold,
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

            // Minimal Career Snapshot Strip (instant orientation across every tab)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("career_snapshot_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CareerSnapshotPill("WIN RATE", "$snapWinPct%", EmeraldGuard, Modifier.weight(1f))
                CareerSnapshotPill("PEAK LV", "LV ${snapMastery.highestLevel}", VioletPlasma, Modifier.weight(1f))
                CareerSnapshotPill("TOWER ★", "$snapStars/${ChallengeTowerCatalog.TOTAL_MAX_STARS}", SolarGold, Modifier.weight(1f))
                CareerSnapshotPill("CROWNS", "$tournamentCrowns", AetherCyan, Modifier.weight(1f))
            }

            // Tab selector (horizontally scrollable for compact portrait phones)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                CareerTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        color = if (selected) tokens.accentPrimary.copy(alpha = 0.18f) else tokens.elevated,
                        border = BorderStroke(
                            0.5.dp,
                            if (selected) tokens.accentPrimary.copy(alpha = 0.72f) else tokens.outline.copy(alpha = 0.52f)
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .minimumInteractiveComponentSize()
                            .testTag("career_tab_${tab.name.lowercase()}")
                            .clickable { activeTab = tab }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) tokens.accentPrimary else tokens.textSecondary,
                                maxLines = 1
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
                        championStreak = tournamentChampionStreak,
                        bestChampionStreak = tournamentBestChampionStreak,
                        onOpenCustomize = onOpenCustomize
                    )
                    CareerTab.MATCHUPS -> MatchupMatrixTabContent(
                        headToHeadRecords = headToHeadRecords,
                        customPortraits = customPortraits
                    )
                    CareerTab.GHOSTS -> GhostLabTabContent(
                        ghosts = ghostDnaList,
                        rivalRecords = ghostRivalRecords,
                        leagueState = ghostLeagueState,
                        dailyBountyState = dailyBountyState,
                        onClaimDailyBounty = onClaimDailyBounty,
                        onClaimSeasonTier = onClaimSeasonTier,
                        customPortraits = customPortraits,
                        onImportGhostCode = onImportGhostCode,
                        onChallengeGhost = onChallengeGhost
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
    championStreak: Int = 0,
    bestChampionStreak: Int = 0,
    onOpenCustomize: () -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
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
                color = tokens.surface,
                border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.46f)),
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
                            color = tokens.accentPrimary
                        )
                    }
                    Text(
                        text = "Peak Fighter Rank: ${masterySummary.highestRank.label} (Lv ${masterySummary.highestLevel}) • ${unlockedPerks.size}/${MasteryRewardCatalog.rewards.size} perks unlocked",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MasteryRewardCatalog.rewards.forEach { perk ->
                            val unlocked = masterySummary.highestLevel >= perk.requiredLevel
                            val color = if (unlocked) EmeraldGuard else tokens.textSecondary.copy(alpha = 0.72f)
                            Surface(
                                color = if (unlocked) EmeraldGuard.copy(alpha = 0.14f) else tokens.elevated,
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
            TowerSpeedrunTotalsCard(
                towerBestTimes = towerBestTimes,
                championStreak = championStreak,
                bestChampionStreak = bestChampionStreak
            )
        }

        item {
            TowerAndDrillPbsCardRow(
                towerBestTimes = towerBestTimes,
                drillBestStreaks = drillBestStreaks
            )
        }

        items(FighterCatalog.fighters, key = { it.id }) { fighter ->
            val rec = fighterRecords[fighter.id] ?: FighterRecord()
            val xp = fighterMasteryXp[fighter.id] ?: 0
            val info = FighterMasteryCatalog.computeMastery(xp)
            val rankColor = Color(info.rank.colorHex)
            val matches = rec.wins + rec.losses
            val fWinRate = if (matches > 0) (rec.wins * 100f / matches).toInt() else 0

            Surface(
                color = tokens.surface,
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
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
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${rec.wins}W–${rec.losses}L ($fWinRate%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (fWinRate >= 50 && matches > 0) EmeraldGuard else tokens.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(tokens.background, RoundedCornerShape(2.dp))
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
                            color = tokens.textSecondary.copy(alpha = 0.72f)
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
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface,
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.42f)),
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
                color = tokens.textSecondary.copy(alpha = 0.72f),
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
                color = tokens.textSecondary,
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
    val tokens = LocalThemeTokens.current
    val fighters = FighterCatalog.fighters
    var selectedPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
    ) {
        Text(
            text = "Rows = Your fighter • Columns = Opponent. Tap any cell to inspect your head-to-head rivalry.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )

        selectedPair?.let { (p1Id, p2Id) ->
            val f1 = FighterCatalog.byId(p1Id)
            val f2 = FighterCatalog.byId(p2Id)
            val rec = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(p1Id, p2Id)] ?: HeadToHeadRecord()
            Surface(
                color = tokens.surface,
                border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.50f)),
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
                        color = tokens.textPrimary,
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("career_matchup_legend"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "WIN" to EmeraldGuard,
                "LOSS" to CrimsonStrike,
                "EVEN" to SolarGold,
                "NONE" to tokens.textSecondary.copy(alpha = 0.72f)
            ).forEach { (label, color) ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(color.copy(alpha = if (label == "NONE") 0.35f else 0.75f), RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = color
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
                        Text("P1 \\ P2", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = tokens.textSecondary.copy(alpha = 0.72f))
                    }
                    fighters.forEach { opp ->
                        Box(modifier = Modifier.width(48.dp).height(34.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = opp.name.take(3).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = tokens.accentPrimary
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
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    fighters.forEach { colFighter ->
                        val rec = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(rowFighter.id, colFighter.id)]
                            ?: HeadToHeadRecord()
                        val total = rec.wins + rec.losses
                        val cellColor = when {
                            total == 0 -> tokens.elevated
                            rec.wins > rec.losses -> EmeraldGuard.copy(alpha = 0.25f)
                            rec.losses > rec.wins -> CrimsonStrike.copy(alpha = 0.25f)
                            else -> SolarGold.copy(alpha = 0.20f)
                        }
                        val textColor = when {
                            total == 0 -> tokens.textSecondary.copy(alpha = 0.72f)
                            rec.wins > rec.losses -> EmeraldGuard
                            rec.losses > rec.wins -> CrimsonStrike
                            else -> SolarGold
                        }
                        Surface(
                            color = cellColor,
                            border = BorderStroke(
                                0.5.dp,
                                if (selectedPair == rowFighter.id to colFighter.id) tokens.accentPrimary else tokens.outline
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
    val tokens = LocalThemeTokens.current
    val fighters = FighterCatalog.fighters
    var unlockFilter by remember { mutableStateOf(com.example.model.CareerUnlockFilter.ALL) }
    val unlockedCount = remember(unlockedCodexEndings, fighterMasteryXp) {
        fighters.count { f ->
            val lvl = FighterMasteryCatalog.computeMastery(fighterMasteryXp[f.id] ?: 0).level
            f.id in unlockedCodexEndings || lvl >= MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL
        }
    }
    val codexProgress = if (fighters.isEmpty()) 0f else (unlockedCount.toFloat() / fighters.size.toFloat()).coerceIn(0f, 1f)
    val visibleFighters = remember(fighters, unlockedCodexEndings, fighterMasteryXp, unlockFilter) {
        com.example.model.filterCodexItemsByUnlock(fighters, unlockFilter) { f ->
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
            Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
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
                        color = tokens.accentPrimary
                    )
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
                            .fillMaxWidth(codexProgress)
                            .background(if (unlockedCount == fighters.size) EmeraldGuard else SolarGold, RoundedCornerShape(3.dp))
                    )
                }
                UnlockFilterChipRow(
                    selected = unlockFilter,
                    tagPrefix = "codex_filter",
                    onSelect = { unlockFilter = it }
                )
            }
        }

        if (visibleFighters.isEmpty()) {
            item {
                CareerEmptyFilterCard(
                    message = if (unlockFilter == com.example.model.CareerUnlockFilter.UNLOCKED) {
                        "No endings unlocked yet. Clear Arcade Mode or reach Mastery Lv ${MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL}."
                    } else {
                        "Every fighter ending is already unlocked!"
                    },
                    tag = "codex_empty_filter_state",
                    clearTag = "codex_clear_filter_button",
                    onClear = { unlockFilter = com.example.model.CareerUnlockFilter.ALL }
                )
            }
        }

        items(visibleFighters, key = { it.id }) { fighter ->
            val masteryLvl = FighterMasteryCatalog.computeMastery(fighterMasteryXp[fighter.id] ?: 0).level
            val isUnlocked = fighter.id in unlockedCodexEndings || masteryLvl >= MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL
            val dialogue = remember(fighter.id) { FighterDialogueCatalog.forFighter(fighter.id) }

            Surface(
                color = tokens.surface,
                border = BorderStroke(
                    0.5.dp,
                    if (isUnlocked) SolarGold.copy(alpha = 0.48f) else tokens.outline.copy(alpha = 0.48f)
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
                            borderColor = if (isUnlocked) SolarGold else tokens.outline
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${fighter.name.uppercase()} • ${fighter.style.uppercase()}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isUnlocked) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "Signature: ${fighter.signatureSpecialName} • Ult: ${fighter.ultimateName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentPrimary
                            )
                        }
                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Ending locked",
                                tint = tokens.textSecondary.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "Intro: \"${dialogue.introLine}\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = tokens.textSecondary
                    )
                    if (isUnlocked) {
                        Text(
                            text = "Victory: \"${dialogue.victoryQuote}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = EmeraldGuard
                        )
                        Surface(
                            color = tokens.elevated,
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dialogue.arcadeEnding,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Unlock by clearing Arcade Mode with ${fighter.name} or reaching Mastery Lv ${MasteryRewardCatalog.CODEX_UNLOCK_MASTERY_LEVEL}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary.copy(alpha = 0.72f)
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
    val tokens = LocalThemeTokens.current
    val specs = remember(tournamentCrowns, clearedTrialsCount, survivalBestStreak, fighterRecords, headToHeadRecords) {
        com.example.model.MilestoneCatalog.evaluate(
            tournamentCrowns = tournamentCrowns,
            clearedTrialsCount = clearedTrialsCount,
            survivalBestStreak = survivalBestStreak,
            fighterRecords = fighterRecords,
            headToHead = headToHeadRecords
        )
    }
    var unlockFilter by remember { mutableStateOf(com.example.model.CareerUnlockFilter.ALL) }
    val unlockedCount = remember(specs) { specs.count { it.unlocked } }
    val milestoneProgress = if (specs.isEmpty()) 0f else (unlockedCount.toFloat() / specs.size.toFloat()).coerceIn(0f, 1f)
    val visibleSpecs = remember(specs, unlockFilter) {
        com.example.model.filterMilestonesByUnlock(specs, unlockFilter)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("career_milestones_list"),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
        contentPadding = PaddingValues(bottom = AetherDimens.Space16)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
                Surface(
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.48f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AetherDimens.CardPaddingStandard),
                        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TROPHIES & MILESTONES",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SolarGold
                                )
                                Text(
                                    text = "Complete feats across Tournament, Trials, Survival & Rivalries",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(tokens.elevated, RoundedCornerShape(3.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(milestoneProgress)
                                    .background(if (unlockedCount == specs.size) EmeraldGuard else SolarGold, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
                UnlockFilterChipRow(
                    selected = unlockFilter,
                    tagPrefix = "milestone_filter",
                    onSelect = { unlockFilter = it }
                )
            }
        }
        if (visibleSpecs.isEmpty()) {
            item {
                CareerEmptyFilterCard(
                    message = if (unlockFilter == com.example.model.CareerUnlockFilter.UNLOCKED) {
                        "No trophies unlocked yet. Keep battling to earn your first milestone!"
                    } else {
                        "All trophies are unlocked!"
                    },
                    tag = "milestone_empty_filter_state",
                    clearTag = "milestone_clear_filter_button",
                    onClear = { unlockFilter = com.example.model.CareerUnlockFilter.ALL }
                )
            }
        }
        items(visibleSpecs, key = { it.id }) { spec ->
            val accent = if (spec.unlocked) EmeraldGuard else tokens.accentPrimary
            Surface(
                color = tokens.surface,
                border = BorderStroke(0.5.dp, if (spec.unlocked) EmeraldGuard.copy(alpha = 0.58f) else tokens.outline.copy(alpha = 0.48f)),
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
                                color = if (spec.unlocked) EmeraldGuard else tokens.textPrimary
                            )
                            Text(
                                text = "${spec.description} • Reward: ${spec.rewardTitleLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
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
                            .background(tokens.elevated, RoundedCornerShape(3.dp))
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
private fun UnlockFilterChipRow(
    selected: com.example.model.CareerUnlockFilter,
    tagPrefix: String,
    onSelect: (com.example.model.CareerUnlockFilter) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        com.example.model.CareerUnlockFilter.entries.forEach { filter ->
            val active = filter == selected
            Surface(
                color = if (active) tokens.accentPrimary.copy(alpha = 0.18f) else tokens.surface,
                border = BorderStroke(0.5.dp, if (active) tokens.accentPrimary.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("${tagPrefix}_${filter.name.lowercase()}")
                    .clickable { onSelect(filter) }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) tokens.accentPrimary else tokens.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CareerEmptyFilterCard(
    message: String,
    tag: String,
    clearTag: String,
    onClear: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface,
        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.48f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Surface(
                color = tokens.accentPrimary.copy(alpha = 0.16f),
                border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.72f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(clearTag)
                    .clickable(onClick = onClear)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "SHOW ALL",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CareerSnapshotPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = 0.84f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = tokens.textSecondary.copy(alpha = 0.72f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GhostLabTabContent(
    ghosts: List<com.example.model.ShadowGhostDna>,
    rivalRecords: Map<String, com.example.model.GhostRivalRecord>,
    leagueState: com.example.model.GhostLeagueState,
    dailyBountyState: com.example.model.DailyBountyProgressState,
    onClaimDailyBounty: (String) -> Unit,
    onClaimSeasonTier: (Int) -> Unit,
    customPortraits: Map<String, Bitmap>,
    onImportGhostCode: (String) -> com.example.model.ShadowGhostDna?,
    onChallengeGhost: (com.example.model.ShadowGhostDna) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importCodeInput by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    if (showImportDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = tokens.surface,
            title = {
                Text(
                    text = "IMPORT GHOST DNA",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = VioletPlasma
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste an offline AETHER-GHOST:... DNA code to duel a shared rival.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = importCodeInput,
                        onValueChange = {
                            importCodeInput = it
                            importError = null
                        },
                        singleLine = false,
                        maxLines = 3,
                        placeholder = { Text("AETHER-GHOST:...", style = MaterialTheme.typography.bodySmall) },
                        isError = importError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("career_ghost_import_input")
                    )
                    importError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonStrike
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val decoded = onImportGhostCode(importCodeInput)
                        if (decoded != null) {
                            importCodeInput = ""
                            importError = null
                            showImportDialog = false
                        } else {
                            importError = "Invalid or corrupted AETHER-GHOST DNA code."
                        }
                    },
                    modifier = Modifier.testTag("career_ghost_import_confirm")
                ) {
                    Text("IMPORT", color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        importError = null
                        showImportDialog = false
                    }
                ) {
                    Text("CANCEL", color = tokens.textSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val todayUtcKey = remember {
            com.example.model.DailyChallengeCatalog.utcDateKeyFromEpochMillis(System.currentTimeMillis())
        }
        com.example.ui.components.DailyBountiesSeasonCard(
            todayDateKey = todayUtcKey,
            state = dailyBountyState,
            onClaimBounty = onClaimDailyBounty,
            onClaimSeasonTier = onClaimSeasonTier
        )
        com.example.ui.components.GhostLeagueHeaderCard(league = leagueState)
        Surface(
            color = VioletPlasma.copy(alpha = 0.14f),
            border = BorderStroke(0.75.dp, VioletPlasma.copy(alpha = 0.65f)),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                .clickable {
                    importError = null
                    showImportDialog = true
                }
                .testTag("career_ghost_import_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IMPORT GHOST DNA CODE",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = VioletPlasma
                    )
                    Text(
                        text = "Paste a friend's AETHER-GHOST code to add their evolving rival",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "+ IMPORT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = tokens.accentPrimary
                )
            }
        }

        if (ghosts.isEmpty()) {
            Surface(
                color = tokens.surface.copy(alpha = 0.86f),
                border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("career_ghost_empty_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "NO SHADOW GHOSTS YET",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = VioletPlasma
                    )
                    Text(
                        text = "Save a replay after any match or import a DNA code to duel an evolving Shadow Ghost rival.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("career_ghost_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(ghosts, key = { it.replayId }) { dna ->
                val fighter = remember(dna.fighterId) { FighterCatalog.byId(dna.fighterId) }
                val record = rivalRecords[dna.replayId] ?: com.example.model.GhostRivalRecord(replayId = dna.replayId)
                val tier = record.tier
                val tierColor = when (tier) {
                    com.example.model.GhostRivalTier.ECHO -> tokens.accentPrimary
                    com.example.model.GhostRivalTier.VETERAN -> EmeraldGuard
                    com.example.model.GhostRivalTier.APEX -> SolarGold
                    com.example.model.GhostRivalTier.NEMESIS -> CrimsonStrike
                }
                Surface(
                    color = tokens.surface.copy(alpha = 0.88f),
                    border = BorderStroke(0.75.dp, tierColor.copy(alpha = 0.58f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("career_ghost_card_${dna.replayId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FighterPortraitVisual(
                            fighter = fighter,
                            customPortraits = customPortraits,
                            size = 54.dp,
                            borderColor = tierColor
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Surface(
                                    color = tierColor.copy(alpha = 0.18f),
                                    border = BorderStroke(0.5.dp, tierColor.copy(alpha = 0.72f)),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${tier.label} ${record.ghostWins}-${record.ghostLosses}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                        color = tierColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = dna.styleTag,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = VioletPlasma,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = SolarGold.copy(alpha = 0.16f),
                                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = dna.grade,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = SolarGold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = dna.sourceLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dna.summaryLine,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = tokens.textSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = {
                                val code = com.example.model.GhostDnaCodec.encode(dna)
                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Aether Clash Shadow Ghost: ${dna.sourceLabel}")
                                    putExtra(android.content.Intent.EXTRA_TEXT, code)
                                }
                                context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Ghost DNA Code"))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("career_share_ghost_${dna.replayId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Shadow Ghost DNA code",
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.22f),
                            border = BorderStroke(0.75.dp, VioletPlasma.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .minimumInteractiveComponentSize()
                                .testTag("career_fight_ghost_${dna.replayId}")
                                .clickable { onChallengeGhost(dna) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = "FIGHT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}



