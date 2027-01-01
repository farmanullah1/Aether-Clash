package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.model.ChallengeTowerCatalog
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.StageCatalog
import com.example.model.TowerFloorSpec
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
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import com.example.model.BackdropGradientStyle
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.accentColor

private enum class TowerTierFilter(val label: String) {
    ALL("ALL (20)"),
    INCOMPLETE("< 3★"),
    CLASSIC("F1–10"),
    ELITE("F11–15"),
    BOSS_RUSH("BOSS RUSH")
}

@Composable
fun ChallengeTowerScreen(
    selectedFighter: FighterSpec,
    towerStars: Map<Int, Int>,
    customPortraits: Map<String, Bitmap>,
    onStartFloor: (TowerFloorSpec) -> Unit,
    onSelectFighter: (FighterSpec) -> Unit = {},
    dailyBounty: com.example.model.DailyTowerBountySpec? = null,
    dailyBountyClaimed: Boolean = false,
    towerBestTimes: Map<Int, Int> = emptyMap(),
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var activeTier by remember { mutableStateOf(TowerTierFilter.ALL) }
    val earnedStars = remember(towerStars) { ChallengeTowerCatalog.totalStars(towerStars) }
    val maxStars = ChallengeTowerCatalog.TOTAL_MAX_STARS
    val floors = ChallengeTowerCatalog.floors
    val speedrunSummary = remember(towerBestTimes) {
        com.example.model.computeTowerSpeedrunSummary(towerBestTimes)
    }
    val nextUnbeatenFloor = remember(towerStars, floors) {
        com.example.model.findNextUnbeatenTowerFloor(towerStars, floors)
    }
    val visibleFloors = remember(floors, towerStars, activeTier) {
        when (activeTier) {
            TowerTierFilter.ALL -> floors
            TowerTierFilter.INCOMPLETE -> floors.filter { (towerStars[it.floor] ?: 0) < ChallengeTowerCatalog.MAX_STARS_PER_FLOOR }
            TowerTierFilter.CLASSIC -> floors.filter { it.floor in 1..10 }
            TowerTierFilter.ELITE -> floors.filter { it.floor in 11..15 }
            TowerTierFilter.BOSS_RUSH -> floors.filter { it.floor in 16..20 }
        }
    }
    val progressFraction = if (maxStars > 0) (earnedStars.toFloat() / maxStars.toFloat()).coerceIn(0f, 1f) else 0f
    val progressPct = (progressFraction * 100f).toInt()
    val bannerRes = remember { BundledArtCatalog.towerSpireBannerRes() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(id = bannerRes) else null
    val tokens = LocalThemeTokens.current
    val globalBackdrop = LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.CHALLENGE_TOWER)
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
            .testTag("challenge_tower_screen")
    ) {
        AsyncImage(
            model = bannerRes,
            contentDescription = "Challenge Tower spire atmosphere",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = bgModifier
        )
        val veilBrush = when (globalBackdrop.gradientStyle) {
            BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
                0.0f to tokens.background.copy(alpha = (veilAlpha * 0.76f).coerceIn(0.15f, 0.98f)),
                0.32f to tokens.background.copy(alpha = veilAlpha.coerceIn(0.20f, 0.98f)),
                1.0f to tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.30f, 0.99f))
            )
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.18f else 0.15f),
                    tokens.background.copy(alpha = veilAlpha),
                    tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.35f, 0.99f))
                ),
                start = Offset(0f, 0f),
                end = Offset(1400f, 1200f)
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (veilAlpha * 0.84f).coerceIn(0.20f, 0.98f)),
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
                .widthIn(max = 900.dp)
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
                    modifier = Modifier.testTag("tower_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back_cd),
                        tint = tokens.accentPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHALLENGE TOWER",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "20 floors • ${selectedFighter.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = SolarGold.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Total tower stars",
                            tint = SolarGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$earnedStars / $maxStars ($progressPct%)",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SolarGold
                        )
                    }
                }
            }

            // Overall tower progress bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(tokens.elevated, RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(SolarGold, RoundedCornerShape(3.dp))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "★ Clear  •  ★★ 45% / 4-Hit  •  ★★★ 65% / 5-Hit",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary.copy(alpha = 0.72f)
                    )
                    Text(
                        text = if (speedrunSummary.timedFloorsCount > 0) {
                            "${towerStars.count { it.value > 0 }}/${floors.size} • ${com.example.model.TowerBestTimesCodec.formatSeconds(speedrunSummary.totalSeconds)} [${speedrunSummary.rankLabel}]"
                        } else {
                            "${towerStars.count { it.value > 0 }}/${floors.size} CLEARED"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = tokens.accentPrimary
                    )
                }
            }

            // In-screen Fighter Switcher strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FighterCatalog.fighters.forEach { f ->
                    val active = f.id == selectedFighter.id
                    Surface(
                        color = if (active) f.accentColor.copy(alpha = 0.18f) else tokens.surface,
                        border = BorderStroke(if (active) 1.dp else 0.5.dp, if (active) f.accentColor.copy(alpha = 0.85f) else tokens.outline.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("tower_fighter_${f.id}")
                            .clickable { onSelectFighter(f) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            FighterPortraitVisual(
                                fighter = f,
                                customPortraits = customPortraits,
                                size = 26.dp,
                                borderColor = if (active) f.accentColor else tokens.outline
                            )
                            Text(
                                text = f.name.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (active) f.accentColor else tokens.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Tier filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                nextUnbeatenFloor?.let { target ->
                    Button(
                        onClick = { onStartFloor(target) },
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianVoid),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("tower_next_unbeaten_button")
                    ) {
                        Text(
                            text = "PLAY F${target.floor}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            maxLines = 1
                        )
                    }
                }
                TowerTierFilter.entries.forEach { tier ->
                    val selectedTier = tier == activeTier
                    val tierColor = when (tier) {
                        TowerTierFilter.BOSS_RUSH -> CrimsonStrike
                        TowerTierFilter.INCOMPLETE -> SolarGold
                        else -> AetherCyan
                    }
                    Surface(
                        color = if (selectedTier) tierColor.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = 0.82f),
                        border = BorderStroke(0.5.dp, if (selectedTier) tierColor.copy(alpha = 0.80f) else tokens.outline.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("tower_tier_${tier.name.lowercase()}")
                            .clickable { activeTier = tier }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = tier.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selectedTier) tierColor else tokens.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Daily Tower Bounty Hero Card
            dailyBounty?.let { bounty ->
                val bFloor = bounty.floorSpec
                val bOpp = remember(bFloor.opponentId) { FighterCatalog.byId(bFloor.opponentId) }
                val accent = if (dailyBountyClaimed) EmeraldGuard else SolarGold
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tower_daily_bounty_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FighterPortraitVisual(
                            fighter = bOpp,
                            customPortraits = customPortraits,
                            size = 38.dp,
                            borderColor = accent
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (dailyBountyClaimed) {
                                    "DAILY BOUNTY CLAIMED • FLOOR ${bFloor.floor}"
                                } else {
                                    "DAILY BOUNTY • FLOOR ${bFloor.floor} (+${bounty.bonusMasteryXp} XP)"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bFloor.title} vs ${bOpp.name} • ${bFloor.difficulty.label.uppercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onStartFloor(bFloor) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianVoid),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("tower_play_bounty_button")
                        ) {
                            Text(
                                text = if (dailyBountyClaimed) "REPLAY" else "CLAIM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
                            )
                        }
                    }
                }
            }

            if (visibleFloors.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tower_empty_filter_state"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (activeTier == TowerTierFilter.INCOMPLETE) {
                                "Every Tower floor is mastered at 3★!"
                            } else {
                                "No floors match this tier filter."
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = SolarGold
                        )
                        Button(
                            onClick = { activeTier = TowerTierFilter.ALL },
                            colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("tower_clear_filter_button")
                        ) {
                            Text("SHOW ALL FLOORS", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
                    contentPadding = PaddingValues(bottom = AetherDimens.Space16)
                ) {
                    items(visibleFloors, key = { it.floor }) { floorSpec ->
                        val unlocked = ChallengeTowerCatalog.isFloorUnlocked(floorSpec.floor, towerStars)
                        val stars = (towerStars[floorSpec.floor] ?: 0).coerceIn(0, 3)
                        TowerFloorCard(
                            spec = floorSpec,
                            unlocked = unlocked,
                            stars = stars,
                            bestTimeSeconds = towerBestTimes[floorSpec.floor],
                            customPortraits = customPortraits,
                            onFight = { onStartFloor(floorSpec) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TowerFloorCard(
    spec: TowerFloorSpec,
    unlocked: Boolean,
    stars: Int,
    bestTimeSeconds: Int? = null,
    customPortraits: Map<String, Bitmap>,
    onFight: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val opponent = remember(spec.opponentId) { FighterCatalog.byId(spec.opponentId) }
    val stage = remember(spec.stageId) { StageCatalog.byId(spec.stageId) }
    val accent = when {
        stars >= 3 -> SolarGold
        spec.floor >= 16 -> CrimsonStrike
        spec.floor >= 11 -> VioletPlasma
        spec.floor == 10 -> CrimsonStrike
        unlocked -> tokens.accentPrimary
        else -> tokens.outline
    }

    Surface(
        color = if (unlocked) tokens.surface.copy(alpha = 0.90f) else tokens.background.copy(alpha = 0.76f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = if (unlocked) 0.56f else 0.30f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tower_floor_card_${spec.floor}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AetherDimens.Space12, vertical = AetherDimens.Space10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space12)
        ) {
            // Floor number badge
            Surface(
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(AetherDimens.StrokeThin, accent.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "F${spec.floor}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = if (unlocked) accent else tokens.textSecondary.copy(alpha = 0.72f)
                    )
                }
            }

            FighterPortraitVisual(
                fighter = opponent,
                customPortraits = customPortraits,
                size = 44.dp,
                borderColor = if (unlocked) opponent.accentColor else tokens.outline
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = spec.title.uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (unlocked) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    // Stars
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = if (s <= stars) "Star earned" else "Star unearned",
                                tint = if (s <= stars) SolarGold else tokens.textSecondary.copy(alpha = 0.36f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${opponent.name} • ${stage.name} • ${spec.difficulty.label.uppercase()} • FT${spec.roundsToWin}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) tokens.textSecondary else tokens.textSecondary.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    spec.modifiers.forEach { mod ->
                        ModifierChip(label = mod.shortLabel, color = VioletPlasma)
                    }
                    if (spec.damageScale > 1.05f) {
                        ModifierChip(label = "${(spec.damageScale * 100).toInt()}% DMG", color = CrimsonStrike)
                    }
                    if (spec.startingMeter >= 25f) {
                        ModifierChip(label = "${spec.startingMeter.toInt()}% MTR", color = EmeraldGuard)
                    }
                    if (bestTimeSeconds != null && bestTimeSeconds > 0) {
                        ModifierChip(
                            label = "PB ${com.example.model.TowerBestTimesCodec.formatSeconds(bestTimeSeconds)}",
                            color = AetherCyan
                        )
                    }
                    ModifierChip(label = "+${spec.masteryXpBonus} XP", color = SolarGold)
                }
            }

            if (unlocked) {
                Button(
                    onClick = onFight,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (stars > 0) EmeraldGuard else accent,
                        contentColor = ObsidianVoid
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 84.dp, minHeight = AetherDimens.MinTouchTarget)
                        .testTag("tower_fight_floor_${spec.floor}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = if (stars > 0) "REPLAY" else "FIGHT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    )
                }
            } else {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked floor",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModifierChip(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}
