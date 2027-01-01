package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ArcadeProgress
import com.example.model.ComboTrialsCatalog
import com.example.model.DailyChallengeCatalog
import com.example.model.DailyChallengeProgress
import com.example.model.DailyChallengeSpec
import com.example.model.DojoLessonSpec
import com.example.model.FighterCatalog
import com.example.model.FighterLoadoutPreset
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.HomeCardId
import com.example.model.NavBarStyle
import com.example.model.NextBestGoalRecommender
import com.example.model.NextGoalKind
import com.example.model.PlayerCustomization
import com.example.model.StageSpec
import com.example.model.SurvivalProgress
import com.example.ui.components.ControlsGuideModal
import com.example.ui.components.DojoBootcampDialog
import com.example.ui.components.NextBestGoalCard
import com.example.ui.components.OnboardingTutorialModal
import com.example.ui.components.PlayerIdentityCard
import com.example.ui.components.isPortraitContainer
import com.example.ui.components.menuFocusableCard
import com.example.ui.components.rememberDailyChallengeCountdown
import com.example.ui.components.shouldUseNavRail
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization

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
    loadoutPresets: List<FighterLoadoutPreset> = emptyList(),
    onApplyLoadoutPreset: (FighterLoadoutPreset) -> Unit = {},
    unclaimedWeeklyQuestsCount: Int = 0,
    hasSavedGhost: Boolean = false,
    onChallengeLatestGhost: () -> Unit = {},
    continueLabel: String? = null,
    onContinueActive: () -> Unit = {},
    onLaunchDojoLesson: (DojoLessonSpec) -> Unit = {}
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
    val uiConfig = LocalUiCustomization.current
    val themeTokens = LocalThemeTokens.current
    val visibleMenuTabs = uiConfig.visibleMenuTabs
    val effectiveMenuTab = if (visibleMenuTabs.any { it.name == activeMenuTab }) activeMenuTab else visibleMenuTabs.first().name
    val dailyCountdown = remember { rememberDailyChallengeCountdown() }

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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                themeTokens.background.copy(alpha = 0.92f),
                                themeTokens.background.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = (16f * themeTokens.paddingScale).dp, vertical = 12.dp)
        ) {
            val isPortrait = isPortraitContainer(maxWidth.value, maxHeight.value)
            val useNavRail = when (uiConfig.navBarStyle) {
                NavBarStyle.RAIL -> true
                NavBarStyle.TOP_TABS,
                NavBarStyle.COMPACT_STRIP -> false
                NavBarStyle.AUTO -> shouldUseNavRail(maxWidth.value, maxHeight.value) && maxWidth.value >= 840f
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (useNavRail) {
                    MainMenuNavigationRail(
                        onOpenChallengeTower = onOpenChallengeTower,
                        onOpenCareerHub = onOpenCareerHub,
                        onOpenReplays = onOpenReplays,
                        onOpenCloud = onOpenCloud,
                        onOpenCustomize = onOpenCustomize,
                        onOpenArtStudio = onOpenArtStudio,
                        onOpenSettings = onOpenSettings
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = isPortrait)
                        .then(if (isPortrait) Modifier.fillMaxWidth() else Modifier.widthIn(max = 396.dp))
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = if (isPortrait) Arrangement.Top else Arrangement.Center
                ) {
                    MainMenuHeroHeader(
                        totalCareerWins = totalCareerWins,
                        tournamentCrowns = tournamentCrowns,
                        totalTrialsCleared = totalTrialsCleared,
                        totalTrialsCount = totalTrialsCount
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

                    MainMenuQuickPlayBar(
                        continueLabel = continueLabel,
                        hasSavedGhost = hasSavedGhost,
                        showContinueChip = uiConfig.isCardVisible(HomeCardId.CONTINUE_CHIPS),
                        onQuickMatch = onQuickMatch,
                        onContinueActive = onContinueActive,
                        onChallengeLatestGhost = onChallengeLatestGhost
                    )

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
                        NextBestGoalRecommender.recommend(
                            continueLabel = continueLabel,
                            dailyBountyFloorNumber = dailyBountyFloorNumber,
                            dailyBountyClaimed = dailyBountyClaimed,
                            unclaimedWeeklyQuestsCount = unclaimedWeeklyQuestsCount,
                            hasSavedGhost = hasSavedGhost,
                            tutorialCompleted = tutorialCompleted,
                            towerStarsCount = towerStarsCount
                        )
                    }
                    if (uiConfig.isCardVisible(HomeCardId.NEXT_GOAL)) {
                        NextBestGoalCard(
                            goal = nextBestGoal,
                            onAction = {
                                when (nextBestGoal.kind) {
                                    NextGoalKind.CONTINUE_RUN -> onContinueActive()
                                    NextGoalKind.CLAIM_QUESTS -> onOpenCareerHub()
                                    NextGoalKind.DAILY_BOUNTY -> onOpenDailyBounty()
                                    NextGoalKind.DOJO_LESSON -> showDojoModal = true
                                    NextGoalKind.CHALLENGE_GHOST -> onChallengeLatestGhost()
                                    NextGoalKind.TOWER_PUSH -> onOpenChallengeTower()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    if (uiConfig.isCardVisible(HomeCardId.QUICK_MATCH)) {
                        MainMenuQuickMatchCard(
                            pinned = uiConfig.isCardPinned(HomeCardId.QUICK_MATCH),
                            onQuickMatch = onQuickMatch
                        )
                    }

                    MainMenuBountyAndLoadoutsRow(
                        dailyBountyFloorNumber = dailyBountyFloorNumber,
                        dailyBountyClaimed = dailyBountyClaimed,
                        loadoutPresets = loadoutPresets,
                        onOpenDailyBounty = onOpenDailyBounty,
                        onApplyLoadoutPreset = onApplyLoadoutPreset
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MainMenuCategoryTabs(
                        visibleMenuTabs = visibleMenuTabs,
                        effectiveMenuTab = effectiveMenuTab,
                        onSelectTab = { activeMenuTab = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    MainMenuContinueTiles(
                        arcadeProgress = arcadeProgress,
                        activeTournamentRoundLabel = activeTournamentRoundLabel,
                        survivalProgress = survivalProgress,
                        onContinueArcade = onContinueArcade,
                        onContinueTournament = onContinueTournament,
                        onContinueSurvival = onContinueSurvival
                    )

                    MainMenuModeTiles(
                        effectiveMenuTab = effectiveMenuTab,
                        useNavRail = useNavRail,
                        arcadeProgress = arcadeProgress,
                        survivalProgress = survivalProgress,
                        tournamentCrowns = tournamentCrowns,
                        tutorialCompleted = tutorialCompleted,
                        towerStarsCount = towerStarsCount,
                        unclaimedWeeklyQuestsCount = unclaimedWeeklyQuestsCount,
                        dailyChallenge = dailyChallenge,
                        dailyProgress = dailyProgress,
                        dailyCountdown = dailyCountdown,
                        onSelectMode = onSelectMode,
                        onOpenSettings = onOpenSettings,
                        onOpenArtStudio = onOpenArtStudio,
                        onShowControlsGuide = { showControlsGuide = true },
                        onOpenChallengeTower = onOpenChallengeTower,
                        onOpenCareerHub = onOpenCareerHub,
                        onShowTutorialModal = { showTutorialModal = true },
                        onShowDojoModal = { showDojoModal = true },
                        onRunDailyCombo = onRunDailyCombo,
                        onRunDailySurvival = onRunDailySurvival,
                        onOpenReplays = onOpenReplays,
                        onOpenCloud = onOpenCloud,
                        onOpenCustomize = onOpenCustomize
                    )
                }

                if (!isPortrait) {
                    Spacer(modifier = Modifier.width(12.dp))
                    MainMenuShowcasePanel(
                        menuCinematicBackdrop = menuCinematicBackdrop,
                        showcaseFighter = showcaseFighter,
                        showcaseStage = showcaseStage,
                        customPortraits = customPortraits,
                        onToggleBackdrop = onToggleBackdrop,
                        onEditKeyArt = onEditKeyArt,
                        onPlayFeaturedClash = onPlayFeaturedClash,
                        onCycleShowcase = onCycleShowcase,
                        modifier = Modifier.align(Alignment.Bottom)
                    )
                }
            }
        }

        if (showControlsGuide) {
            ControlsGuideModal(onClose = { showControlsGuide = false })
        }

        if (showTutorialModal) {
            OnboardingTutorialModal(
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
            DojoBootcampDialog(
                onSelectLesson = { lesson ->
                    showDojoModal = false
                    onLaunchDojoLesson(lesson)
                },
                onDismiss = { showDojoModal = false }
            )
        }
    }
}
