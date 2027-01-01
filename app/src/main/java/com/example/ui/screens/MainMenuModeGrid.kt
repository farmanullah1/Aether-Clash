package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArcadeProgress
import com.example.model.DailyChallengeProgress
import com.example.model.DailyChallengeSpec
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.HomeCardId
import com.example.model.MenuTabId
import com.example.model.NavBarStyle
import com.example.model.SurvivalProgress
import com.example.ui.components.DailyChallengeCard
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
internal fun MainMenuCategoryTabs(
    visibleMenuTabs: List<MenuTabId>,
    effectiveMenuTab: String,
    onSelectTab: (String) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val isCompactTabs = LocalUiCustomization.current.navBarStyle == NavBarStyle.COMPACT_STRIP
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompactTabs) 4.dp else 6.dp)
    ) {
        visibleMenuTabs.forEach { tab ->
            val tabKey = tab.name
            val active = effectiveMenuTab == tabKey
            Surface(
                color = if (active) tokens.accentPrimary.copy(alpha = 0.18f) else tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.78f),
                border = BorderStroke(
                    if (active && tokens.borderGlowEnabled) 1.dp else 0.5.dp,
                    if (active) tokens.accentPrimary.copy(alpha = 0.76f) else tokens.outline.copy(alpha = 0.50f)
                ),
                shape = if (isCompactTabs) RoundedCornerShape(999.dp) else MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("menu_category_${tabKey.lowercase()}")
                    .clickable { onSelectTab(tabKey) }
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
                        color = if (active) tokens.accentPrimary else tokens.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun MainMenuContinueTiles(
    arcadeProgress: ArcadeProgress,
    activeTournamentRoundLabel: String?,
    survivalProgress: SurvivalProgress,
    onContinueArcade: () -> Unit,
    onContinueTournament: () -> Unit,
    onContinueSurvival: () -> Unit
) {
    val tokens = LocalThemeTokens.current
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
            accent = tokens.accentPrimary,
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
}

@Composable
internal fun MainMenuModeTiles(
    effectiveMenuTab: String,
    useNavRail: Boolean,
    arcadeProgress: ArcadeProgress,
    survivalProgress: SurvivalProgress,
    tournamentCrowns: Int,
    tutorialCompleted: Boolean,
    towerStarsCount: Int,
    unclaimedWeeklyQuestsCount: Int,
    dailyChallenge: DailyChallengeSpec,
    dailyProgress: DailyChallengeProgress,
    dailyCountdown: String,
    onSelectMode: (GameMode) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenArtStudio: () -> Unit,
    onShowControlsGuide: () -> Unit,
    onOpenChallengeTower: () -> Unit,
    onOpenCareerHub: () -> Unit,
    onShowTutorialModal: () -> Unit,
    onShowDojoModal: () -> Unit,
    onRunDailyCombo: () -> Unit,
    onRunDailySurvival: () -> Unit,
    onOpenReplays: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenCustomize: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val uiConfig = LocalUiCustomization.current
    val showModes = effectiveMenuTab == "ALL" || effectiveMenuTab == "MODES"
    val showHub = effectiveMenuTab == "ALL" || effectiveMenuTab == "HUB"
    val showLab = effectiveMenuTab == "ALL" || effectiveMenuTab == "LAB"

    val arcadeSub = buildString {
        append(GameMode.ARCADE.subtitle)
        if (arcadeProgress.bestScore > 0) append(" • Best ${arcadeProgress.bestScore}")
        if (arcadeProgress.championCleared) append(" ★")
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
                    accent = tokens.accentPrimary,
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
                    accent = tokens.accentPrimary,
                    tag = "menu_training_button",
                    onClick = { onSelectMode(GameMode.TRAINING) }
                )
            }
            Box(modifier = Modifier.weight(0.78f)) {
                MenuActionTile(
                    title = "SETTINGS",
                    subtitle = "Audio & GFX",
                    icon = Icons.Filled.Settings,
                    accent = tokens.textSecondary,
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
                    accent = tokens.accentPrimary,
                    tag = "menu_controls_button",
                    onClick = onShowControlsGuide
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
                    onClick = onShowTutorialModal
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                MenuActionTile(
                    title = "DOJO DRILLS",
                    subtitle = "5 guided lessons",
                    icon = Icons.Filled.SportsMma,
                    accent = tokens.accentPrimary,
                    tag = "menu_dojo_bootcamp_button",
                    onClick = onShowDojoModal
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
    if ((showModes || showHub) && uiConfig.isCardVisible(HomeCardId.DAILY_CHALLENGE)) {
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
                    accent = tokens.accentPrimary,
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
