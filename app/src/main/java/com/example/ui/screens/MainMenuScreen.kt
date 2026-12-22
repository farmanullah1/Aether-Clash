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
    onOpenCustomize: () -> Unit = {}
) {
    var showControlsGuide by remember { mutableStateOf(false) }
    BackHandler(enabled = showControlsGuide) { showControlsGuide = false }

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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.92f),
                                ObsidianVoid.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        val dailyCountdown = remember { rememberDailyChallengeCountdown() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val isPortrait = isPortraitContainer(maxWidth.value, maxHeight.value)
            val useNavRail = shouldUseNavRail(maxWidth.value, maxHeight.value) && maxWidth.value >= 840f

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface.copy(alpha = 0.88f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("menu_navigation_rail")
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

                // Left / primary control column
                Column(
                    modifier = Modifier
                        .weight(1f, fill = isPortrait)
                        .then(if (isPortrait) Modifier.fillMaxWidth() else Modifier.widthIn(max = 396.dp))
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = if (isPortrait) Arrangement.Top else Arrangement.Center
                ) {
                Surface(
                    color = AetherCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "3D COMBAT • ${totalCareerWins}W CAREER • $totalTrialsCleared/$totalTrialsCount TRIALS",
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "AETHER CLASH",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                    color = Color.White
                )
                Text(
                    text = "High-speed 1v1 3D combat with real-time AI coaching",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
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

                Spacer(modifier = Modifier.height(12.dp))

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
                MenuActionTile(
                    title = GameMode.ARCADE.label,
                    subtitle = arcadeSub,
                    icon = Icons.Filled.EmojiEvents,
                    accent = SolarGold,
                    tag = "menu_arcade_button",
                    onClick = { onSelectMode(GameMode.ARCADE) }
                )
                Spacer(modifier = Modifier.height(10.dp))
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
                DailyChallengeCard(
                    spec = dailyChallenge,
                    progress = dailyProgress,
                    countdownText = dailyCountdown,
                    onRunComboTrial = onRunDailyCombo,
                    onRunSurvivalWave = onRunDailySurvival
                )
                if (!useNavRail) {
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
                    color = ObsidianSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, if (menuCinematicBackdrop) AetherCyan.copy(alpha = 0.72f) else SolarGold.copy(alpha = 0.72f)),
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
                        color = ObsidianSurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.62f)),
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
                                    color = VioletPlasma.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.78f)),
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
                        color = ObsidianSurface.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, showcaseFighter.accentColor.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("menu_cycle_showcase_button")
                            .clickable(onClick = onCycleShowcase)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                    text = "TAP TO CYCLE SHOWCASE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = AetherCyan
                                )
                            }
                            FighterPortraitVisual(
                                fighter = showcaseFighter,
                                customPortraits = customPortraits,
                                size = 44.dp
                            )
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
    }
}

@Composable
private fun BreathingKeyArtBackdrop(customKeyArt: Bitmap?) {
    val bgTransition = rememberInfiniteTransition(label = "menu_key_art_breathe")
    val keyArtZoom by bgTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "menu_key_art_zoom"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        KeyArtBackdropImage(
            customKeyArt = customKeyArt,
            contentDescription = "Android clash cinematic menu backdrop",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = keyArtZoom
                    scaleY = keyArtZoom
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.90f),
                        0.44f to ObsidianVoid.copy(alpha = 0.42f),
                        1.0f to ObsidianVoid.copy(alpha = 0.08f)
                    )
                )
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
    Surface(
        color = ObsidianElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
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
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
