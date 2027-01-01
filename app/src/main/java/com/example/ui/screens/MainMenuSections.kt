package com.example.ui.screens

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FighterLoadoutPreset
import com.example.model.HomeCardId
import com.example.ui.components.menuFocusableCard
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
internal fun MainMenuNavigationRail(
    onOpenChallengeTower: () -> Unit,
    onOpenCareerHub: () -> Unit,
    onOpenReplays: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenArtStudio: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
        selectedTextColor = tokens.accentPrimary,
        indicatorColor = tokens.accentPrimary,
        unselectedIconColor = tokens.textSecondary,
        unselectedTextColor = tokens.textSecondary
    )
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.80f),
        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxHeight()
    ) {
        NavigationRail(
            containerColor = Color.Transparent,
            contentColor = tokens.textPrimary,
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
                    colors = itemColors
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenChallengeTower,
                    icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = "Challenge Tower") },
                    label = { Text("Tower", maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_tower")
                )
                HorizontalDivider(
                    modifier = Modifier.width(36.dp).padding(vertical = 4.dp),
                    thickness = 0.5.dp,
                    color = tokens.outline.copy(alpha = 0.45f)
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenCareerHub,
                    icon = { Icon(Icons.Filled.ViewInAr, contentDescription = "Career & Codex") },
                    label = { Text("Career", maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_career")
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenReplays,
                    icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = stringResource(R.string.nav_replays)) },
                    label = { Text(stringResource(R.string.nav_replays), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_replays")
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenCloud,
                    icon = { Icon(Icons.Filled.Cloud, contentDescription = stringResource(R.string.nav_cloud)) },
                    label = { Text(stringResource(R.string.nav_cloud), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_cloud")
                )
                HorizontalDivider(
                    modifier = Modifier.width(36.dp).padding(vertical = 4.dp),
                    thickness = 0.5.dp,
                    color = tokens.outline.copy(alpha = 0.45f)
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenCustomize,
                    icon = { Icon(Icons.Filled.Style, contentDescription = stringResource(R.string.nav_customize)) },
                    label = { Text(stringResource(R.string.nav_customize), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_customize")
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenArtStudio,
                    icon = { Icon(Icons.Filled.Palette, contentDescription = stringResource(R.string.nav_art)) },
                    label = { Text(stringResource(R.string.nav_art), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_art")
                )
                NavigationRailItem(
                    selected = false,
                    onClick = onOpenSettings,
                    icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings)) },
                    label = { Text(stringResource(R.string.nav_settings), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("menu_rail_settings")
                )
            }
        }
    }
}

@Composable
internal fun MainMenuHeroHeader(
    totalCareerWins: Int,
    tournamentCrowns: Int,
    totalTrialsCleared: Int,
    totalTrialsCount: Int
) {
    val tokens = LocalThemeTokens.current
    Text(
        text = if (tournamentCrowns > 0) {
            "${totalCareerWins}W  •  $tournamentCrowns CROWNS  •  $totalTrialsCleared/$totalTrialsCount TRIALS"
        } else {
            "3D COMBAT  •  ${totalCareerWins}W  •  $totalTrialsCleared/$totalTrialsCount TRIALS"
        },
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
        color = tokens.accentPrimary.copy(alpha = 0.90f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "AETHER CLASH",
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
        color = tokens.textPrimary
    )
    Text(
        text = "1v1 3D Arena Fighter",
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.textSecondary.copy(alpha = 0.88f)
    )
}

@Composable
internal fun MainMenuQuickPlayBar(
    continueLabel: String?,
    hasSavedGhost: Boolean,
    showContinueChip: Boolean,
    onQuickMatch: () -> Unit,
    onContinueActive: () -> Unit,
    onChallengeLatestGhost: () -> Unit
) {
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
        if (showContinueChip && continueLabel != null) {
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
}

@Composable
internal fun MainMenuQuickMatchCard(
    pinned: Boolean,
    onQuickMatch: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.96f else 0.92f),
        border = BorderStroke(
            if (pinned && tokens.borderGlowEnabled) 1.25.dp else 0.75.dp,
            if (pinned) tokens.accentPrimary.copy(alpha = 0.80f) else CrimsonStrike.copy(alpha = 0.68f)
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
                        text = if (pinned) "QUICK MATCH • PINNED" else "QUICK MATCH",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "One-tap fight • Random fighters & arena",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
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

@Composable
internal fun MainMenuBountyAndLoadoutsRow(
    dailyBountyFloorNumber: Int,
    dailyBountyClaimed: Boolean,
    loadoutPresets: List<FighterLoadoutPreset>,
    onOpenDailyBounty: () -> Unit,
    onApplyLoadoutPreset: (FighterLoadoutPreset) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val uiConfig = LocalUiCustomization.current
    val showBountyChip = uiConfig.isCardVisible(HomeCardId.DAILY_BOUNTY) && dailyBountyFloorNumber > 0
    val showLoadoutChips = uiConfig.isCardVisible(HomeCardId.LOADOUTS) && loadoutPresets.isNotEmpty()
    if (!showBountyChip && !showLoadoutChips) return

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
                color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.68f),
                border = BorderStroke(0.5.dp, accent.copy(alpha = 0.62f)),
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
                color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.68f),
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.58f)),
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
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
