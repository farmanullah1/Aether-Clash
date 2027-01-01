package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Whatshot
import com.example.model.StageFilterMode
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.BundledArtCatalog
import com.example.ai.ScoutingUiState
import com.example.model.EnvironmentHazardType
import com.example.model.FighterSpec
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.ui.components.ScoutingModalCard
import com.example.ui.components.computeAdaptiveGridColumns
import com.example.ui.components.menuFocusableCard
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.badgeColor

@Composable
fun StageSelectScreen(
    selectedStage: StageSpec,
    p1: FighterSpec,
    p2: FighterSpec,
    customStageArt: Map<String, Bitmap> = emptyMap(),
    scoutingState: ScoutingUiState = ScoutingUiState.Idle,
    onSelectStage: (StageSpec) -> Unit,
    onRequestScouting: () -> Unit = {},
    onDismissScouting: () -> Unit = {},
    onOpenArtStudio: (StageSpec) -> Unit = {},
    onStartFight: () -> Unit,
    onBack: () -> Unit,
    favoriteStageIds: Set<String> = emptySet(),
    onToggleFavoriteStage: (String) -> Unit = {},
    stageHazardsEnabled: Boolean = true,
    onToggleStageHazards: (Boolean) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var showScoutPanel by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(StageFilterMode.ALL) }
    BackHandler(enabled = showScoutPanel) {
        showScoutPanel = false
        onDismissScouting()
    }

    val themeTokens = com.example.ui.theme.LocalThemeTokens.current
    val stageBackdrop = com.example.ui.theme.LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.STAGE_SELECT)
    val stageBgMod = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && stageBackdrop.blurDp > 0.5f) {
        Modifier.fillMaxSize().blur(stageBackdrop.blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }
    val stageDim = if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S && stageBackdrop.blurDp > 0.5f) {
        (stageBackdrop.dimAlpha + (stageBackdrop.blurDp / 20f) * 0.14f).coerceIn(0.25f, 0.98f)
    } else {
        stageBackdrop.dimAlpha.coerceIn(0.25f, 0.98f)
    }
    val stageVeilBrush = when (stageBackdrop.gradientStyle) {
        com.example.model.BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
            colors = listOf(
                themeTokens.background.copy(alpha = (stageDim * 0.92f).coerceIn(0.25f, 0.96f)),
                themeTokens.background.copy(alpha = (stageDim * 0.78f).coerceIn(0.20f, 0.92f)),
                themeTokens.background.copy(alpha = stageDim)
            )
        )
        com.example.model.BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
            colors = listOf(
                themeTokens.accentPrimary.copy(alpha = if (themeTokens.isLight) 0.16f else 0.18f),
                themeTokens.background.copy(alpha = (stageDim * 0.90f).coerceIn(0.25f, 0.96f)),
                themeTokens.background.copy(alpha = (stageDim + 0.08f).coerceIn(0.35f, 0.98f))
            ),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(1400f, 1200f)
        )
        com.example.model.BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
            colors = listOf(
                themeTokens.accentPrimary.copy(alpha = 0.10f),
                themeTokens.background.copy(alpha = (stageDim * 0.85f).coerceIn(0.25f, 0.96f)),
                themeTokens.background.copy(alpha = (stageDim + 0.10f).coerceIn(0.40f, 0.98f))
            ),
            radius = 1200f
        )
        com.example.model.BackdropGradientStyle.SOLID_MINIMAL -> Brush.verticalGradient(
            colors = listOf(
                themeTokens.background.copy(alpha = stageDim),
                themeTokens.background.copy(alpha = stageDim)
            )
        )
    }
    Box(modifier = Modifier.fillMaxSize().background(themeTokens.background)) {
        val activeStageBitmap = customStageArt[selectedStage.id]
        val activeStageRes = remember(selectedStage.id) { BundledArtCatalog.stageBackdropRes(selectedStage.id) }
        if (activeStageBitmap != null) {
            Image(
                bitmap = activeStageBitmap.asImageBitmap(),
                contentDescription = "${selectedStage.name} backdrop preview",
                contentScale = ContentScale.Crop,
                modifier = stageBgMod
            )
        } else if (activeStageRes != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(id = activeStageRes) else null
            AsyncImage(
                model = activeStageRes,
                contentDescription = "${selectedStage.name} backdrop preview",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = stageBgMod
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(stageVeilBrush)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = (20f * themeTokens.paddingScale).dp, vertical = 12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stage_select_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to character select",
                            tint = themeTokens.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SELECT ARENA",
                                style = MaterialTheme.typography.titleLarge,
                                color = themeTokens.textPrimary,
                                maxLines = 1
                            )
                            Surface(
                                color = themeTokens.surface.copy(alpha = 0.80f),
                                border = BorderStroke(0.5.dp, themeTokens.outline.copy(alpha = 0.56f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${p1.name.uppercase()} VS ${p2.name.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeTokens.accentPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${selectedStage.name} — ${selectedStage.mechanic.description}",
                            style = MaterialTheme.typography.labelSmall,
                            color = selectedStage.badgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val candidates = StageCatalog.stages.filter { it.id != selectedStage.id }
                            onSelectStage(candidates.randomOrNull() ?: StageCatalog.stages.first())
                        },
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.52f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stage_select_random_button")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = "Random arena", tint = SolarGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "RAND", style = MaterialTheme.typography.labelLarge, color = SolarGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { onOpenArtStudio(selectedStage) },
                        border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.56f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stage_select_art_button")
                    ) {
                        Icon(Icons.Filled.Palette, contentDescription = "Generate arena concept art", tint = VioletPlasma, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "ART", style = MaterialTheme.typography.labelLarge, color = VioletPlasma, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            showScoutPanel = true
                            onRequestScouting()
                        },
                        border = BorderStroke(0.5.dp, themeTokens.accentPrimary.copy(alpha = 0.52f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stage_select_scout_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Scout", tint = themeTokens.accentPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "AI SCOUT", style = MaterialTheme.typography.labelLarge, color = themeTokens.accentPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = onStartFight,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonStrike,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stage_select_fight_button")
                    ) {
                        Icon(imageVector = Icons.Filled.LocalFireDepartment, contentDescription = null)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "FIGHT NOW", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips + Quick Hazard Toggle Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StageFilterMode.entries.forEach { mode ->
                    val active = mode == activeFilter
                    val accent = if (mode == StageFilterMode.FAVORITES) SolarGold else themeTokens.accentPrimary
                    Surface(
                        color = if (active) accent.copy(alpha = 0.18f) else themeTokens.surface.copy(alpha = 0.80f),
                        border = BorderStroke(
                            if (active) 0.75.dp else 0.5.dp,
                            if (active) accent.copy(alpha = 0.78f) else themeTokens.outline.copy(alpha = 0.56f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("stage_filter_${mode.name.lowercase()}")
                            .clickable { activeFilter = mode }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) accent else themeTokens.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                val hazardColor = if (stageHazardsEnabled) CrimsonStrike else EmeraldGuard
                Surface(
                    color = hazardColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, hazardColor.copy(alpha = 0.62f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("stage_quick_hazards_toggle")
                        .clickable { onToggleStageHazards(!stageHazardsEnabled) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Whatshot, contentDescription = "Toggle stage hazards", tint = hazardColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (stageHazardsEnabled) "HAZARDS: ON" else "HAZARDS: OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = hazardColor,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val filteredStages = remember(activeFilter, favoriteStageIds) {
                StageCatalog.stages.filter { st ->
                    when (activeFilter) {
                        StageFilterMode.ALL -> true
                        StageFilterMode.STANDARD -> st.mechanic.hazardType == EnvironmentHazardType.NONE && st.mechanic.gravity <= -0.024f
                        StageFilterMode.HAZARDS -> st.mechanic.hazardType != EnvironmentHazardType.NONE
                        StageFilterMode.LOW_GRAVITY -> st.mechanic.gravity > -0.024f
                        StageFilterMode.FAVORITES -> st.id in favoriteStageIds
                    }
                }
            }
            val featuredStage = remember(filteredStages) {
                filteredStages.firstOrNull { it.id == BundledArtCatalog.FEATURED_STAGE_ID }
            }
            val classicStages = remember(filteredStages) {
                filteredStages.filter { it.id != BundledArtCatalog.FEATURED_STAGE_ID }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (filteredStages.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (activeFilter == StageFilterMode.FAVORITES) {
                                    "No favorite arenas yet — tap ★ on any stage card."
                                } else {
                                    "No arenas match this filter."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeTokens.textSecondary
                            )
                            Button(
                                onClick = { activeFilter = StageFilterMode.ALL },
                                colors = ButtonDefaults.buttonColors(containerColor = themeTokens.accentPrimary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("stage_clear_filter_button")
                            ) {
                                Text("SHOW ALL", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                } else {
                    val stageColumns = computeAdaptiveGridColumns(
                        availableWidthDp = maxWidth.value,
                        minCellWidthDp = 175f,
                        spacingDp = 10f
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(stageColumns),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (featuredStage != null) {
                            item(key = featuredStage.id, span = { GridItemSpan(maxLineSpan) }) {
                                StageSelectCard(
                                    stage = featuredStage,
                                    isSelected = featuredStage.id == selectedStage.id,
                                    savedBackdrop = customStageArt[featuredStage.id],
                                    cardHeight = 112.dp,
                                    isFeatured = true,
                                    isFavorite = featuredStage.id in favoriteStageIds,
                                    onToggleFavorite = { onToggleFavoriteStage(featuredStage.id) },
                                    onClick = { onSelectStage(featuredStage) }
                                )
                            }
                        }
                        items(classicStages, key = { it.id }) { stage ->
                            StageSelectCard(
                                stage = stage,
                                isSelected = stage.id == selectedStage.id,
                                savedBackdrop = customStageArt[stage.id],
                                cardHeight = 96.dp,
                                isFeatured = false,
                                isFavorite = stage.id in favoriteStageIds,
                                onToggleFavorite = { onToggleFavoriteStage(stage.id) },
                                onClick = { onSelectStage(stage) }
                            )
                        }
                    }
                }
            }
        }

        if (showScoutPanel) {
            ScoutingModalCard(
                title = "ARENA BRIEFING • ${selectedStage.name}",
                scoutingState = scoutingState,
                onRetry = onRequestScouting,
                onClose = {
                    showScoutPanel = false
                    onDismissScouting()
                }
            )
        }
    }
}

@Composable
private fun StageSelectCard(
    stage: StageSpec,
    isSelected: Boolean,
    savedBackdrop: Bitmap?,
    cardHeight: Dp,
    isFeatured: Boolean,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit
) {
    val bundledBackdrop = remember(stage.id) { BundledArtCatalog.stageBackdropRes(stage.id) }
    val skyTop = Color(stage.skyTopRgb[0], stage.skyTopRgb[1], stage.skyTopRgb[2])
    val skyBottom = Color(stage.skyBottomRgb[0], stage.skyBottomRgb[1], stage.skyBottomRgb[2])
    val floorCol = Color(stage.floorColorRgb[0], stage.floorColorRgb[1], stage.floorColorRgb[2])
    val tokens = com.example.ui.theme.LocalThemeTokens.current
    val borderColor = when {
        isSelected -> stage.badgeColor
        isFeatured -> SolarGold.copy(alpha = 0.62f)
        else -> tokens.outline
    }

    Surface(
        color = Color(0xFF0E1320).copy(alpha = 0.90f),
        border = BorderStroke(if (isSelected) 1.5.dp else 0.5.dp, if (isSelected) borderColor else tokens.outline.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .menuFocusableCard(accent = borderColor, shape = RoundedCornerShape(12.dp))
            .testTag("stage_card_${stage.id}")
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                savedBackdrop != null -> {
                    Image(
                        bitmap = savedBackdrop.asImageBitmap(),
                        contentDescription = "${stage.name} concept art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    StageCardScrim(isFeatured = isFeatured)
                }
                bundledBackdrop != null -> {
                    val previewPainter = if (LocalInspectionMode.current) painterResource(id = bundledBackdrop) else null
                    AsyncImage(
                        model = bundledBackdrop,
                        contentDescription = "${stage.name} arena artwork",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    StageCardScrim(isFeatured = isFeatured)
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(skyTop, skyBottom, floorCol)
                                )
                            )
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF070A12).copy(alpha = 0.56f),
                                        Color(0xFF070A12).copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isFeatured) 14.dp else 10.dp, vertical = if (isFeatured) 10.dp else 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(stage.badgeColor, RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = if (isFeatured) stage.name.uppercase() else stage.name,
                            style = if (isFeatured) {
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFeatured) {
                            Surface(
                                color = Color(0xFF070A12).copy(alpha = 0.62f),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = "FEATURED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = SolarGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (stage.mechanic.hazardType != EnvironmentHazardType.NONE) {
                        Surface(
                            color = Color(0xFF070A12).copy(alpha = 0.78f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = stage.mechanic.hazardType.label,
                                    tint = SolarGold,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = stage.mechanic.hazardType.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = SolarGold
                                )
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isFeatured) stage.environmentDetails else stage.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFeatured) Color.White.copy(alpha = 0.92f) else Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val isLowG = stage.mechanic.gravity > -0.024f
                    val isReflective = stage.floorReflectivity > 0.45f
                    if (isLowG || isReflective) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isLowG) {
                                StageMicroTag(label = "LOW-G", accent = tokens.accentPrimary)
                            }
                            if (isReflective) {
                                StageMicroTag(label = "WET / REFLECT", accent = stage.badgeColor)
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .testTag("stage_fav_${stage.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (isFavorite) "Unfavorite arena" else "Favorite arena",
                    tint = if (isFavorite) SolarGold else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StageMicroTag(label: String, accent: Color) {
    Surface(
        color = Color(0xFF070A12).copy(alpha = 0.68f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.50f)),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = accent.copy(alpha = 0.94f),
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun StageCardScrim(isFeatured: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isFeatured) {
                        listOf(
                            Color(0xFF070A12).copy(alpha = 0.42f),
                            Color(0xFF070A12).copy(alpha = 0.12f),
                            Color(0xFF070A12).copy(alpha = 0.78f)
                        )
                    } else {
                        listOf(
                            Color(0xFF070A12).copy(alpha = 0.50f),
                            Color(0xFF070A12).copy(alpha = 0.22f),
                            Color(0xFF070A12).copy(alpha = 0.80f)
                        )
                    }
                )
            )
    )
}
