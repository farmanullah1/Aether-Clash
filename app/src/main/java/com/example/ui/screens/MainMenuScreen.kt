package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.blur
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArcadeProgress
import com.example.model.ComboTrialsCatalog
import com.example.model.DailyChallengeCatalog
import com.example.model.DailyChallengeProgress
import com.example.model.DailyChallengeSpec
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.PlayerCustomization
import com.example.model.StageSpec
import com.example.model.SurvivalProgress
import com.example.ui.components.ControlsGuideModal
import com.example.ui.components.DailyChallengeCard
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.components.KeyArtBackdropImage
import com.example.ui.components.PlayerIdentityCard
import com.example.ui.components.isPortraitContainer
import com.example.ui.components.menuFocusableCard
import com.example.ui.components.rememberDailyChallengeCountdown
import com.example.ui.components.shouldUseNavRail
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.accentColor

@Composable
fun MainMenuScreen(
    showcaseFighter: FighterSpec,
    showcaseStage: StageSpec,
    arcadeProgress: ArcadeProgress = ArcadeProgress(),
    survivalProgress: SurvivalProgress = SurvivalProgress(),
    fighterRecords: Map<String, FighterRecord> = emptyMap(),
    clearedTrials: Set<String> = emptySet(),
    customPortraits: Map<String, Bitmap> = emptyMap(),
    menuCinematicBackdrop: Boolean = true,
    customKeyArt: Bitmap? = null,
    onSelectMode: (GameMode) -> Unit,
    onContinueArcade: () -> Unit = {},
    onContinueSurvival: () -> Unit = {},
    onCycleShowcase: () -> Unit = {},
    onToggleBackdrop: () -> Unit = {},
    onPlayFeaturedClash: () -> Unit = {},
    onEditKeyArt: () -> Unit = {},
    onOpenArtStudio: () -> Unit = {},
    onOpenSettings: () -> Unit,
    dailyChallenge: DailyChallengeSpec = remember { DailyChallengeCatalog.specForEpochMillis(System.currentTimeMillis()) },
    dailyProgress: DailyChallengeProgress = DailyChallengeProgress(),
    onRunDailyCombo: () -> Unit = {},
    onRunDailySurvival: () -> Unit = {},
    onOpenReplays: () -> Unit = {},
    onOpenCloud: () -> Unit = {},
    customization: PlayerCustomization = PlayerCustomization(),
    onOpenCustomize: () -> Unit = {},
    tournamentCrowns: Int = 0,
    activeTournamentRoundLabel: String? = null,
    onContinueTournament: () -> Unit = {},
    tutorialCompleted: Boolean = false,
    onCompleteTutorial: () -> Unit = {},
    towerStarsCount: Int = 0,
    onOpenChallengeTower: () -> Unit = {},
    onOpenCareerHub: () -> Unit = {},
    onQuickMatch: () -> Unit = {},
    dailyBountyFloorNumber: Int = 0,
    dailyBountyClaimed: Boolean = false,
    onOpenDailyBounty: () -> Unit = {},
    loadoutPresets: List<com.example.model.FighterLoadoutPreset> = emptyList(),
    onApplyLoadoutPreset: (com.example.model.FighterLoadoutPreset) -> Unit = {},
    unclaimedWeeklyQuestsCount: Int = 0,
    hasSavedGhost: Boolean = false,
    onChallengeLatestGhost: () -> Unit = {},
    continueLabel: String? = null,
    onContinueActive: () -> Unit = {},
    onLaunchDojoLesson: (com.example.model.DojoLessonSpec) -> Unit = {}
) {
    var showControlsGuide by remember { mutableStateOf(false) }
    var showTutorialModal by remember { mutableStateOf(false) }
    var showDojoModal by remember { mutableStateOf(false) }
    var activeMenuTab by remember { mutableStateOf("ALL") }
    BackHandler(enabled = showControlsGuide || showTutorialModal || showDojoModal) {
        when {
            showDojoModal -> showDojoModal = false
            showTutorialModal -> showTutorialModal = false
            else -> showControlsGuide = false
        }
    }

    val totalCareerWins = remember(fighterRecords) { fighterRecords.values.sumOf { it.wins } }
    val totalTrialsCount = remember { FighterCatalog.fighters.sumOf { ComboTrialsCatalog.trialsFor(it).size } }
    val totalTrialsCleared = remember(clearedTrials) { clearedTrials.size.coerceAtMost(totalTrialsCount) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = menuCinematicBackdrop,
            enter = fadeIn(animationSpec = tween(420)),
            exit = fadeOut(animationSpec = tween(360)),
            modifier = Modifier.fillMaxSize()
        ) {
            BreathingKeyArtBackdrop(customKeyArt = customKeyArt)
        }

        if (!menuCinematicBackdrop) {
            val tokens = com.example.ui.theme.LocalThemeTokens.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                tokens.background.copy(alpha = 0.92f),
                                tokens.background.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        val uiConfig = com.example.ui.theme.LocalUiCustomization.current
        val themeTokens = com.example.ui.theme.LocalThemeTokens.current
        val visibleMenuTabs = uiConfig.visibleMenuTabs
        val effectiveMenuTab = if (visibleMenuTabs.any { it.name == activeMenuTab }) activeMenuTab else visibleMenuTabs.first().name
        val dailyCountdown = remember { rememberDailyChallengeCountdown() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = (16f * themeTokens.paddingScale).dp, vertical = 12.dp)
        ) {
            val isPortrait = isPortraitContainer(maxWidth.value, maxHeight.value)
            val useNavRail = when (uiConfig.navBarStyle) {
                com.example.model.NavBarStyle.RAIL -> true
                com.example.model.NavBarStyle.TOP_TABS,
                com.example.model.NavBarStyle.COMPACT_STRIP -> false
                com.example.model.NavBarStyle.AUTO -> shouldUseNavRail(maxWidth.value, maxHeight.value) && maxWidth.value >= 840f
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (useNavRail) {
                    Surface(
                        color = themeTokens.surface.copy(alpha = 0.80f),
                        border = BorderStroke(0.5.dp, themeTokens.outline.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("menu_navigation_rail")
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                        NavigationRailItem(
                            selected = true,
                            onClick = {},
                            icon = { Icon(Icons.Filled.SportsMma, contentDescription = stringResource(R.string.nav_play)) },
                            label = { Text(stringResource(R.string.nav_play), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = AetherCyan,
                                indicatorColor = AetherCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenChallengeTower,
                            icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = "Challenge Tower") },
                            label = { Text("Tower", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_tower")
                        )
                        androidx.compose.material3.HorizontalDivider(
                            modifier = Modifier.width(36.dp).padding(vertical = 4.dp),
                            thickness = 0.5.dp,
                            color = ObsidianOutline.copy(alpha = 0.45f)
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenCareerHub,
                            icon = { Icon(Icons.Filled.ViewInAr, contentDescription = "Career & Codex") },
                            label = { Text("Career", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_career")
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenReplays,
                            icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = stringResource(R.string.nav_replays)) },
                            label = { Text(stringResource(R.string.nav_replays), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_replays")
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenCloud,
                            icon = { Icon(Icons.Filled.Cloud, contentDescription = stringResource(R.string.nav_cloud)) },
                            label = { Text(stringResource(R.string.nav_cloud), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_cloud")
                        )
                        androidx.compose.material3.HorizontalDivider(
                            modifier = Modifier.width(36.dp).padding(vertical = 4.dp),
                            thickness = 0.5.dp,
                            color = ObsidianOutline.copy(alpha = 0.45f)
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenCustomize,
                            icon = { Icon(Icons.Filled.Style, contentDescription = stringResource(R.string.nav_customize)) },
                            label = { Text(stringResource(R.string.nav_customize), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_customize")
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenArtStudio,
                            icon = { Icon(Icons.Filled.Palette, contentDescription = stringResource(R.string.nav_art)) },
                            label = { Text(stringResource(R.string.nav_art), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_art")
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenSettings,
                            icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings)) },
                            label = { Text(stringResource(R.string.nav_settings), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("menu_rail_settings")
                        )
                        }
                    }
                    }
                }

                // Left / primary control column
                Column(
                    modifier = Modifier
                        .weight(1f, fill = isPortrait)
                        .then(if (isPortrait) Modifier.fillMaxWidth() else Modifier.widthIn(max = 396.dp))
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = if (isPortrait) Arrangement.Top else Arrangement.Center
                ) {
                Text(
                    text = if (tournamentCrowns > 0) {
                        "${totalCareerWins}W  •  $tournamentCrowns CROWNS  •  $totalTrialsCleared/$totalTrialsCount TRIALS"
                    } else {
                        "3D COMBAT  •  ${totalCareerWins}W  •  $totalTrialsCleared/$totalTrialsCount TRIALS"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = AetherCyan.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "AETHER CLASH",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                    color = Color.White
                )
                Text(
                    text = "1v1 3D Arena Fighter",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary.copy(alpha = 0.88f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                PlayerIdentityCard(
                    callsign = customization.playerCallsign,
                    title = customization.titleId,
                    badge = customization.badgeId,
                    border = customization.cardBorderId,
                    trailingTag = stringResource(R.string.nav_customize),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .menuFocusableCard(
                            accent = Color(customization.cardBorderId.colorHex),
                            shape = MaterialTheme.shapes.medium
                        )
                        .testTag("menu_profile_card_button")
                        .clickable(onClick = onOpenCustomize)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_quick_play_bar"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CrimsonStrike.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_quick_chip")
                            .clickable(onClick = onQuickMatch)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = "⚡ QUICK",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = CrimsonStrike,
                                maxLines = 1
                            )
                        }
                    }
                    if (uiConfig.isCardVisible(com.example.model.HomeCardId.CONTINUE_CHIPS) && continueLabel != null) {
                        Surface(
                            color = SolarGold.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("menu_continue_chip")
                                .clickable(onClick = onContinueActive)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = continueLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SolarGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (hasSavedGhost) {
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.70f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("menu_ghost_chip")
                                .clickable(onClick = onChallengeLatestGhost)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "◈ GHOST",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = VioletPlasma,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val nextBestGoal = remember(
                    continueLabel,
                    dailyBountyFloorNumber,
                    dailyBountyClaimed,
                    unclaimedWeeklyQuestsCount,
                    hasSavedGhost,
                    tutorialCompleted,
                    towerStarsCount
                ) {
                    com.example.model.NextBestGoalRecommender.recommend(
                        continueLabel = continueLabel,
                        dailyBountyFloorNumber = dailyBountyFloorNumber,
                        dailyBountyClaimed = dailyBountyClaimed,
                        unclaimedWeeklyQuestsCount = unclaimedWeeklyQuestsCount,
                        hasSavedGhost = hasSavedGhost,
                        tutorialCompleted = tutorialCompleted,
                        towerStarsCount = towerStarsCount
                    )
                }
                if (uiConfig.isCardVisible(com.example.model.HomeCardId.NEXT_GOAL)) {
                com.example.ui.components.NextBestGoalCard(
                    goal = nextBestGoal,
                    onAction = {
                        when (nextBestGoal.kind) {
                            com.example.model.NextGoalKind.CONTINUE_RUN -> onContinueActive()
                            com.example.model.NextGoalKind.CLAIM_QUESTS -> onOpenCareerHub()
                            com.example.model.NextGoalKind.DAILY_BOUNTY -> onOpenDailyBounty()
                            com.example.model.NextGoalKind.DOJO_LESSON -> showDojoModal = true
                            com.example.model.NextGoalKind.CHALLENGE_GHOST -> onChallengeLatestGhost()
                            com.example.model.NextGoalKind.TOWER_PUSH -> onOpenChallengeTower()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                }

                if (uiConfig.isCardVisible(com.example.model.HomeCardId.QUICK_MATCH)) {
                val quickPinned = uiConfig.isCardPinned(com.example.model.HomeCardId.QUICK_MATCH)
                Surface(
                    color = themeTokens.surface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        if (quickPinned && themeTokens.borderGlowEnabled) 1.25.dp else 0.75.dp,
                        if (quickPinned) themeTokens.accentPrimary.copy(alpha = 0.80f) else CrimsonStrike.copy(alpha = 0.68f)
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .menuFocusableCard(accent = CrimsonStrike, shape = MaterialTheme.shapes.medium)
                        .testTag("menu_quick_match_button")
                        .clickable(onClick = onQuickMatch)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = CrimsonStrike.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Launch quick match",
                                        tint = CrimsonStrike,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (quickPinned) "QUICK MATCH • PINNED" else "QUICK MATCH",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                                    color = themeTokens.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "One-tap fight • Random fighters & arena",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeTokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = SolarGold.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "FIGHT →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = SolarGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                }

                val showBountyChip = uiConfig.isCardVisible(com.example.model.HomeCardId.DAILY_BOUNTY) && dailyBountyFloorNumber > 0
                val showLoadoutChips = uiConfig.isCardVisible(com.example.model.HomeCardId.LOADOUTS) && loadoutPresets.isNotEmpty()
                if (showBountyChip || showLoadoutChips) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showBountyChip) {
                            val accent = if (dailyBountyClaimed) EmeraldGuard else SolarGold
                            Surface(
                                color = ObsidianVoid.copy(alpha = 0.62f),
                                border = BorderStroke(0.5.dp, accent.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("menu_daily_bounty_pill")
                                    .clickable(onClick = onOpenDailyBounty)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "Daily tower bounty",
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (dailyBountyClaimed) "BOUNTY F$dailyBountyFloorNumber ✓" else "BOUNTY F$dailyBountyFloorNumber • +200 XP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        loadoutPresets.forEach { preset ->
                            Surface(
                                color = ObsidianVoid.copy(alpha = 0.62f),
                                border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("menu_loadout_chip_${preset.id}")
                                    .clickable { onApplyLoadoutPreset(preset) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(
                                        text = "⚡ ${preset.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isCompactTabs = uiConfig.navBarStyle == com.example.model.NavBarStyle.COMPACT_STRIP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactTabs) 4.dp else 6.dp)
                ) {
                    visibleMenuTabs.forEach { tab ->
                        val tabKey = tab.name
                        val active = effectiveMenuTab == tabKey
                        Surface(
                            color = if (active) themeTokens.accentPrimary.copy(alpha = 0.18f) else themeTokens.surface.copy(alpha = 0.78f),
                            border = BorderStroke(
                                if (active && themeTokens.borderGlowEnabled) 1.dp else 0.5.dp,
                                if (active) themeTokens.accentPrimary.copy(alpha = 0.76f) else themeTokens.outline.copy(alpha = 0.50f)
                            ),
                            shape = if (isCompactTabs) RoundedCornerShape(999.dp) else MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("menu_category_${tabKey.lowercase()}")
                                .clickable { activeMenuTab = tabKey }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = if (isCompactTabs) 4.dp else 8.dp)
                            ) {
                                Text(
                                    text = tab.displayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isCompactTabs) 10.sp else 11.sp
                                    ),
                                    color = if (active) themeTokens.accentPrimary else themeTokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val showModes = effectiveMenuTab == "ALL" || effectiveMenuTab == "MODES"
                val showHub = effectiveMenuTab == "ALL" || effectiveMenuTab == "HUB"
                val showLab = effectiveMenuTab == "ALL" || effectiveMenuTab == "LAB"

                val arcadeSub = buildString {
                    append(GameMode.ARCADE.subtitle)
                    if (arcadeProgress.bestScore > 0) {
                        append(" • Best ${arcadeProgress.bestScore}")
                    }
                    if (arcadeProgress.championCleared) {
                        append(" ★")
                    }
                }
                if (arcadeProgress.stageIndex in 1..3 && arcadeProgress.score > 0) {
                    val resumeFighterName = remember(arcadeProgress.fighterId) {
                        arcadeProgress.fighterId.takeIf { it.isNotBlank() }?.let { FighterCatalog.byId(it).name }
                    }
                    val continueSub = buildString {
                        if (resumeFighterName != null) append("$resumeFighterName • ")
                        append("Stage ${arcadeProgress.stageIndex + 1}/4 • Score ${arcadeProgress.score} • Streak ${arcadeProgress.winStreak}")
                    }
                    MenuActionTile(
                        title = stringResource(R.string.menu_continue_arcade),
                        subtitle = continueSub,
                        icon = Icons.Filled.PlayArrow,
                        accent = AetherCyan,
                        tag = "menu_continue_arcade_button",
                        onClick = onContinueArcade
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (activeTournamentRoundLabel != null) {
                    MenuActionTile(
                        title = "CONTINUE TOURNAMENT",
                        subtitle = "Saved bracket • $activeTournamentRoundLabel",
                        icon = Icons.Filled.EmojiEvents,
                        accent = SolarGold,
                        tag = "menu_continue_tournament_button",
                        onClick = onContinueTournament
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (survivalProgress.hasActiveRun) {
                    val resumeFighterName = remember(survivalProgress.activeFighterId) {
                        FighterCatalog.byId(survivalProgress.activeFighterId).name.uppercase()
                    }
                    val hpPercent = (survivalProgress.activeHealthFraction * 100f).toInt().coerceIn(1, 100)
                    MenuActionTile(
                        title = stringResource(R.string.menu_continue_survival),
                        subtitle = stringResource(
                            R.string.menu_continue_survival_meta,
                            survivalProgress.activeWave,
                            resumeFighterName,
                            hpPercent
                        ),
                        icon = Icons.Filled.LocalFireDepartment,
                        accent = EmeraldGuard,
                        tag = "menu_continue_survival_button",
                        onClick = onContinueSurvival
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (showModes) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = GameMode.ARCADE.label,
                                subtitle = arcadeSub,
                                icon = Icons.Filled.EmojiEvents,
                                accent = SolarGold,
                                tag = "menu_arcade_button",
                                onClick = { onSelectMode(GameMode.ARCADE) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = GameMode.TOURNAMENT.label,
                                subtitle = if (tournamentCrowns > 0) "$tournamentCrowns Crowns • 8-Seed" else "8-Fighter Bracket",
                                icon = Icons.Filled.EmojiEvents,
                                accent = AetherCyan,
                                tag = "menu_tournament_button",
                                onClick = { onSelectMode(GameMode.TOURNAMENT) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                val survivalSub = if (survivalProgress.bestStreak > 0) {
                    val bestName = remember(survivalProgress.bestFighterId) {
                        survivalProgress.bestFighterId
                            .takeIf { it.isNotBlank() }
                            ?.let { FighterCatalog.byId(it).name.uppercase() }
                    }
                    if (bestName != null) {
                        stringResource(R.string.mode_survival_badge_fighter, survivalProgress.bestStreak, bestName)
                    } else {
                        stringResource(R.string.mode_survival_badge, survivalProgress.bestStreak)
                    }
                } else {
                    stringResource(R.string.mode_survival_no_best)
                }
                if (showModes) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = GameMode.SURVIVAL.label,
                                subtitle = survivalSub,
                                icon = Icons.Filled.LocalFireDepartment,
                                accent = EmeraldGuard,
                                tag = "menu_survival_button",
                                onClick = { onSelectMode(GameMode.SURVIVAL) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = GameMode.VERSUS.label,
                                subtitle = GameMode.VERSUS.subtitle,
                                icon = Icons.Filled.SportsMma,
                                accent = CrimsonStrike,
                                tag = "menu_versus_button",
                                onClick = { onSelectMode(GameMode.VERSUS) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (showLab) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = GameMode.TRAINING.label,
                                subtitle = "Practice & combos",
                                icon = Icons.Filled.FitnessCenter,
                                accent = AetherCyan,
                                tag = "menu_training_button",
                                onClick = { onSelectMode(GameMode.TRAINING) }
                            )
                        }
                        Box(modifier = Modifier.weight(0.78f)) {
                            MenuActionTile(
                                title = "SETTINGS",
                                subtitle = "Audio & GFX",
                                icon = Icons.Filled.Settings,
                                accent = TextSecondary,
                                tag = "menu_settings_button",
                                onClick = onOpenSettings
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = "ART STUDIO",
                                subtitle = "Nano Banana 3",
                                icon = Icons.Filled.Palette,
                                accent = VioletPlasma,
                                tag = "menu_art_studio_button",
                                onClick = onOpenArtStudio
                            )
                        }
                        Box(modifier = Modifier.weight(0.86f)) {
                            MenuActionTile(
                                title = "CONTROLS",
                                subtitle = "Moves & burst",
                                icon = Icons.Filled.SportsEsports,
                                accent = AetherCyan,
                                tag = "menu_controls_button",
                                onClick = { showControlsGuide = true }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (showModes || showHub) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = "TOWER",
                                subtitle = if (towerStarsCount > 0) "$towerStarsCount/60 ★ • 20 Floors" else "20 Modifier Floors",
                                icon = Icons.Filled.EmojiEvents,
                                accent = CrimsonStrike,
                                tag = "menu_tower_button",
                                onClick = onOpenChallengeTower
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = "CAREER & CODEX",
                                subtitle = if (unclaimedWeeklyQuestsCount > 0) {
                                    "★ $unclaimedWeeklyQuestsCount Quest${if (unclaimedWeeklyQuestsCount == 1) "" else "s"} Ready!"
                                } else {
                                    "Stats • H2H • Endings"
                                },
                                icon = Icons.Filled.ViewInAr,
                                accent = if (unclaimedWeeklyQuestsCount > 0) SolarGold else VioletPlasma,
                                tag = "menu_career_hub_button",
                                onClick = onOpenCareerHub
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (showLab) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = if (tutorialCompleted) "BOOTCAMP" else "TUTORIAL",
                                subtitle = if (tutorialCompleted) "5 steps ✓" else "Beginner guide",
                                icon = Icons.Filled.FitnessCenter,
                                accent = EmeraldGuard,
                                tag = "menu_tutorial_button",
                                onClick = { showTutorialModal = true }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = "DOJO DRILLS",
                                subtitle = "5 guided lessons",
                                icon = Icons.Filled.SportsMma,
                                accent = AetherCyan,
                                tag = "menu_dojo_bootcamp_button",
                                onClick = { showDojoModal = true }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if ((showModes || showHub) && uiConfig.isCardVisible(com.example.model.HomeCardId.DAILY_CHALLENGE)) {
                    DailyChallengeCard(
                        spec = dailyChallenge,
                        progress = dailyProgress,
                        countdownText = dailyCountdown,
                        onRunComboTrial = onRunDailyCombo,
                        onRunSurvivalWave = onRunDailySurvival
                    )
                }
                if (!useNavRail && showHub) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = stringResource(R.string.nav_replays),
                                subtitle = "Theater",
                                icon = Icons.Filled.VideoLibrary,
                                accent = AetherCyan,
                                tag = "menu_replays_button",
                                onClick = onOpenReplays
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            MenuActionTile(
                                title = stringResource(R.string.nav_cloud),
                                subtitle = "Sync & Rank",
                                icon = Icons.Filled.Cloud,
                                accent = SolarGold,
                                tag = "menu_cloud_button",
                                onClick = onOpenCloud
                            )
                        }
                        Box(modifier = Modifier.weight(0.92f)) {
                            MenuActionTile(
                                title = stringResource(R.string.nav_customize),
                                subtitle = "Skins & Rules",
                                icon = Icons.Filled.Style,
                                accent = MaterialTheme.colorScheme.primary,
                                tag = "menu_customize_button",
                                onClick = onOpenCustomize
                            )
                        }
                    }
                }
            }

            if (!isPortrait) {
            Spacer(modifier = Modifier.width(12.dp))

            // Right backdrop toggle + featured clash or live 3D showcase badge
            Column(
                modifier = Modifier
                    .align(Alignment.Bottom)
                    .widthIn(max = 304.dp)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.62f),
                    border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.50f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .menuFocusableCard(accent = if (menuCinematicBackdrop) AetherCyan else SolarGold, shape = RoundedCornerShape(10.dp))
                        .testTag("menu_backdrop_toggle_button")
                        .clickable(onClick = onToggleBackdrop)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (menuCinematicBackdrop) Icons.Filled.ViewInAr else Icons.Filled.Image,
                            contentDescription = if (menuCinematicBackdrop) "Switch to live 3D showcase" else "Switch to cinematic key art",
                            tint = if (menuCinematicBackdrop) AetherCyan else SolarGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (menuCinematicBackdrop) "LIVE 3D" else "KEY ART",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                if (menuCinematicBackdrop) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.64f),
                        border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "FEATURED CLASH",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = SolarGold
                                )
                                Text(
                                    text = "SERAPH VS TITAN • RUINED SECTOR",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = VioletPlasma.copy(alpha = 0.14f),
                                    border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("menu_edit_key_art_button")
                                        .clickable(onClick = onEditKeyArt)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit key art in AI Art Studio",
                                            tint = VioletPlasma,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "EDIT ART",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = VioletPlasma,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    color = CrimsonStrike,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(8.dp))
                                        .testTag("menu_play_clash_button")
                                        .clickable(onClick = onPlayFeaturedClash)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFireDepartment,
                                            contentDescription = "Play featured Seraph vs Titan clash",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "PLAY CLASH",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        border = BorderStroke(0.5.dp, showcaseFighter.accentColor.copy(alpha = 0.48f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_cycle_showcase_button")
                            .clickable(onClick = onCycleShowcase)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f, fill = false),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "Cycle showcase fighter and stage",
                                            tint = showcaseFighter.accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = showcaseFighter.name.uppercase(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = showcaseFighter.accentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${showcaseFighter.style} • ${showcaseStage.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "SPECIAL: ${showcaseFighter.signatureSpecialName.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = SolarGold.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FighterPortraitVisual(
                                    fighter = showcaseFighter,
                                    customPortraits = customPortraits,
                                    size = 46.dp
                                )
                            }
                            // Minimal hairline fighter stat strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShowcaseMicroStat("PWR", showcaseFighter.statPower, CrimsonStrike, Modifier.weight(1f))
                                ShowcaseMicroStat("SPD", showcaseFighter.statSpeed, AetherCyan, Modifier.weight(1f))
                                ShowcaseMicroStat("RCH", showcaseFighter.statReach, SolarGold, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            }
            }
        }

        if (showControlsGuide) {
            ControlsGuideModal(onClose = { showControlsGuide = false })
        }

        if (showTutorialModal) {
            com.example.ui.components.OnboardingTutorialModal(
                alreadyCompleted = tutorialCompleted,
                onLaunchTraining = {
                    showTutorialModal = false
                    onSelectMode(GameMode.TRAINING)
                },
                onComplete = onCompleteTutorial,
                onDismiss = { showTutorialModal = false }
            )
        }

        if (showDojoModal) {
            com.example.ui.components.DojoBootcampDialog(
                onSelectLesson = { lesson ->
                    showDojoModal = false
                    onLaunchDojoLesson(lesson)
                },
                onDismiss = { showDojoModal = false }
            )
        }
    }
}

@Composable
private fun BreathingKeyArtBackdrop(customKeyArt: Bitmap?) {
    val tokens = com.example.ui.theme.LocalThemeTokens.current
    val uiConfig = com.example.ui.theme.LocalUiCustomization.current
    val backdropCfg = uiConfig.backdropFor(com.example.model.BackdropScreenId.MAIN_MENU)
    val motionScale = uiConfig.motionSpeed.durationScale
    val bgTransition = rememberInfiniteTransition(label = "menu_key_art_breathe")
    val rawZoom by bgTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (motionScale <= 0f) 1000 else (9000f * motionScale).toInt().coerceAtLeast(3000), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "menu_key_art_zoom"
    )
    val keyArtZoom = if (motionScale <= 0f) 1.0f else rawZoom
    val imgModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = keyArtZoom
            scaleY = keyArtZoom
        }
        .let { m ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && backdropCfg.blurDp > 0.5f) {
                m.blur(backdropCfg.blurDp.dp)
            } else {
                m
            }
        }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        KeyArtBackdropImage(
            customKeyArt = customKeyArt,
            contentDescription = "Android clash cinematic menu backdrop",
            modifier = imgModifier
        )
        val dim = backdropCfg.dimAlpha.coerceIn(0.20f, 0.98f)
        val veilBrush = when (backdropCfg.gradientStyle) {
            com.example.model.BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.16f else 0.14f),
                    tokens.background.copy(alpha = dim),
                    tokens.background.copy(alpha = (dim * 0.65f).coerceIn(0.15f, 0.95f))
                )
            )
            com.example.model.BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (dim * 0.72f).coerceIn(0.18f, 0.96f)),
                    tokens.background.copy(alpha = (dim + 0.10f).coerceIn(0.35f, 0.99f))
                )
            )
            com.example.model.BackdropGradientStyle.SOLID_MINIMAL -> Brush.verticalGradient(
                listOf(tokens.background.copy(alpha = dim), tokens.background.copy(alpha = dim))
            )
            com.example.model.BackdropGradientStyle.VERTICAL_FADE -> Brush.horizontalGradient(
                0.0f to tokens.background.copy(alpha = dim),
                0.44f to tokens.background.copy(alpha = (dim * 0.50f).coerceIn(0.12f, 0.95f)),
                1.0f to tokens.background.copy(alpha = (dim * 0.14f).coerceIn(0.06f, 0.85f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
        )
    }
}

@Composable
private fun MenuActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = com.example.ui.theme.LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.74f),
        border = BorderStroke(
            if (tokens.borderGlowEnabled) 0.75.dp else 0.5.dp,
            if (tokens.borderGlowEnabled) accent.copy(alpha = 0.35f) else tokens.outline.copy(alpha = 0.55f)
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .menuFocusableCard(accent = accent, shape = MaterialTheme.shapes.medium)
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(26.dp)
                    .background(accent.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShowcaseMicroStat(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (value / 100f).coerceIn(0.08f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = TextSecondary
            )
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(accent.copy(alpha = 0.88f), RoundedCornerShape(2.dp))
            )
        }
    }
}
