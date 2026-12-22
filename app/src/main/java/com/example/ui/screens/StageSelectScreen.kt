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
import androidx.compose.material.icons.filled.Whatshot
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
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
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showScoutPanel by remember { mutableStateOf(false) }
    BackHandler(enabled = showScoutPanel) {
        showScoutPanel = false
        onDismissScouting()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.88f),
                            ObsidianVoid.copy(alpha = 0.72f),
                            ObsidianVoid.copy(alpha = 0.92f)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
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
                            tint = Color.White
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
                                color = Color.White,
                                maxLines = 1
                            )
                            Surface(
                                color = ObsidianSurface.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${p1.name.uppercase()} VS ${p2.name.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AetherCyan,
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
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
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
                        border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.78f)),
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
                        border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stage_select_scout_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Scout", tint = AetherCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "AI SCOUT", style = MaterialTheme.typography.labelLarge, color = AetherCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

            Spacer(modifier = Modifier.height(10.dp))

            // 13 Stages Grid: Featured full-width Ruined Sector banner above adaptive classic grid (4 cols on wide landscape)
            val featuredStage = remember {
                StageCatalog.stages.firstOrNull { it.id == BundledArtCatalog.FEATURED_STAGE_ID }
            }
            val classicStages = remember {
                StageCatalog.stages.filter { it.id != BundledArtCatalog.FEATURED_STAGE_ID }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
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
                            onClick = { onSelectStage(stage) }
                        )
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
    onClick: () -> Unit
) {
    val bundledBackdrop = remember(stage.id) { BundledArtCatalog.stageBackdropRes(stage.id) }
    val skyTop = Color(stage.skyTopRgb[0], stage.skyTopRgb[1], stage.skyTopRgb[2])
    val skyBottom = Color(stage.skyBottomRgb[0], stage.skyBottomRgb[1], stage.skyBottomRgb[2])
    val floorCol = Color(stage.floorColorRgb[0], stage.floorColorRgb[1], stage.floorColorRgb[2])
    val borderColor = when {
        isSelected -> stage.badgeColor
        isFeatured -> SolarGold.copy(alpha = 0.62f)
        else -> ObsidianOutline
    }

    Surface(
        color = ObsidianSurface.copy(alpha = 0.90f),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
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
                    Image(
                        painter = painterResource(id = bundledBackdrop),
                        contentDescription = "${stage.name} arena artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    StageCardScrim(isFeatured = isFeatured)
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(skyTop, skyBottom, floorCol)
                                )
                            )
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianVoid.copy(alpha = 0.56f),
                                        ObsidianVoid.copy(alpha = 0.25f)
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
                                color = SolarGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, SolarGold),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = "NEW • FEATURED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SolarGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (stage.mechanic.hazardType != EnvironmentHazardType.NONE) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.78f),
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
                Text(
                    text = if (isFeatured) "${stage.subtitle} — ${stage.environmentDetails}" else stage.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFeatured) Color.White.copy(alpha = 0.90f) else TextSecondary,
                    maxLines = if (isFeatured) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
                            ObsidianVoid.copy(alpha = 0.64f),
                            ObsidianVoid.copy(alpha = 0.24f),
                            ObsidianVoid.copy(alpha = 0.84f)
                        )
                    } else {
                        listOf(
                            ObsidianVoid.copy(alpha = 0.72f),
                            ObsidianVoid.copy(alpha = 0.45f),
                            ObsidianVoid.copy(alpha = 0.86f)
                        )
                    }
                )
            )
    )
}
