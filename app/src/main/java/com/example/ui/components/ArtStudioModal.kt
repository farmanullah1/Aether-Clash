package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.ArtGenUiState
import com.example.ai.ArtMode
import com.example.ai.ArtStatusBanner
import com.example.ai.ArtStylePreset
import com.example.ai.BundledArtCatalog
import com.example.ai.FEATURED_ANDROID_CLASH_PROMPT
import com.example.ai.PosterFilter
import com.example.ai.PosterGalleryItem
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
fun ArtStudioModal(
    initialMode: ArtMode,
    initialFighter: FighterSpec,
    initialStage: StageSpec,
    telemetry: MatchTelemetry?,
    matchGrade: String?,
    isArcadeChampion: Boolean,
    uiState: ArtGenUiState,
    statusBanner: ArtStatusBanner?,
    savedPortraits: Map<String, Bitmap>,
    savedStageArt: Map<String, Bitmap>,
    onInspectTarget: (ArtMode, String, String, Int?) -> Unit,
    onGeneratePortrait: (FighterSpec, ArtStylePreset, String) -> Unit,
    onGenerateArena: (StageSpec, ArtStylePreset, String) -> Unit,
    onGeneratePoster: (MatchTelemetry, String, Boolean, ArtStylePreset, String) -> Unit,
    onEditArt: (String) -> Unit,
    onUndoEdit: () -> Unit,
    onSaveArt: () -> Unit,
    onClearSavedArt: (ArtMode, String) -> Unit,
    onCancelGeneration: () -> Unit,
    onClose: () -> Unit,
    initialPrompt: String = "",
    initialStyle: ArtStylePreset = ArtStylePreset.ARCADE_KEY_ART,
    hasSavedKeyArt: Boolean = false,
    onGenerateKeyArt: (ArtStylePreset, String) -> Unit = { _, _ -> },
    onShareArt: () -> Unit = {},
    savedPosters: List<PosterGalleryItem> = emptyList(),
    posterFilter: PosterFilter = PosterFilter.ALL,
    totalPosterCount: Int = savedPosters.size,
    onSelectPosterFilter: (PosterFilter) -> Unit = {},
    onInspectPoster: (PosterGalleryItem) -> Unit = {},
    onDeletePoster: (String) -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    val canOpenPosters = telemetry != null || totalPosterCount > 0 || savedPosters.isNotEmpty()
    val availableModes = remember(canOpenPosters) {
        if (canOpenPosters) {
            ArtMode.entries
        } else {
            listOf(ArtMode.KEY_ART, ArtMode.FIGHTER_PORTRAIT, ArtMode.ARENA_CONCEPT)
        }
    }
    var selectedMode by remember(initialMode, canOpenPosters) {
        mutableStateOf(
            if (initialMode == ArtMode.VICTORY_POSTER && !canOpenPosters) ArtMode.KEY_ART else initialMode
        )
    }
    var fighterIndex by remember(initialFighter.id) {
        mutableIntStateOf(FighterCatalog.fighters.indexOfFirst { it.id == initialFighter.id }.coerceAtLeast(0))
    }
    var stageIndex by remember(initialStage.id) {
        mutableIntStateOf(StageCatalog.stages.indexOfFirst { it.id == initialStage.id }.coerceAtLeast(0))
    }
    var selectedStyle by remember(initialStyle) { mutableStateOf(initialStyle) }
    var promptInput by remember(initialPrompt) { mutableStateOf(initialPrompt) }

    val activeFighter = FighterCatalog.fighters[fighterIndex]
    val activeStage = StageCatalog.stages[stageIndex]
    val isLoading = uiState is ArtGenUiState.Loading
    val successState = uiState as? ArtGenUiState.Success
    val targetId = when (selectedMode) {
        ArtMode.KEY_ART -> "main"
        ArtMode.FIGHTER_PORTRAIT -> activeFighter.id
        ArtMode.ARENA_CONCEPT -> activeStage.id
        ArtMode.VICTORY_POSTER -> "last"
    }
    val activeSuccess = successState?.takeIf {
        it.mode == selectedMode && (selectedMode == ArtMode.VICTORY_POSTER || it.targetId == targetId)
    }
    val hasSavedForTarget = when (selectedMode) {
        ArtMode.KEY_ART -> hasSavedKeyArt
        ArtMode.FIGHTER_PORTRAIT -> activeFighter.id in savedPortraits
        ArtMode.ARENA_CONCEPT -> activeStage.id in savedStageArt
        ArtMode.VICTORY_POSTER -> activeSuccess?.isSaved == true
    }
    val targetCaption = when (selectedMode) {
        ArtMode.KEY_ART -> "ANDROID CLASH • MENU & VS KEY ART"
        ArtMode.FIGHTER_PORTRAIT -> "${activeFighter.name.uppercase()} • ${activeFighter.style}"
        ArtMode.ARENA_CONCEPT -> "${activeStage.name.uppercase()} • ${activeStage.subtitle}"
        ArtMode.VICTORY_POSTER -> {
            val tel = telemetry
            if (tel != null) {
                val p1 = FighterCatalog.byId(tel.p1FighterId)
                val p2 = FighterCatalog.byId(tel.p2FighterId)
                "${p1.name.uppercase()} VS ${p2.name.uppercase()} • GRADE ${matchGrade ?: "A"}"
            } else {
                "MATCH POSTER"
            }
        }
    }

    LaunchedEffect(selectedMode, targetId) {
        onInspectTarget(
            selectedMode,
            targetId,
            targetCaption,
            BundledArtCatalog.bundledArtRes(selectedMode, targetId)
        )
    }

    BackHandler {
        if (isLoading) onCancelGeneration()
        onClose()
    }

    val triggerGenerate: () -> Unit = {
        when (selectedMode) {
            ArtMode.KEY_ART -> onGenerateKeyArt(selectedStyle, promptInput)
            ArtMode.FIGHTER_PORTRAIT -> onGeneratePortrait(activeFighter, selectedStyle, promptInput)
            ArtMode.ARENA_CONCEPT -> onGenerateArena(activeStage, selectedStyle, promptInput)
            ArtMode.VICTORY_POSTER -> {
                val tel = telemetry
                if (tel != null) {
                    onGeneratePoster(tel, matchGrade ?: "A", isArcadeChampion, selectedStyle, promptInput)
                }
            }
        }
    }

    val triggerEdit = {
        val text = promptInput.trim()
        if (text.isNotEmpty() && activeSuccess != null && !isLoading) {
            onEditArt(text)
            promptInput = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = if (tokens.isLight) 0.62f else 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.surface.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, VioletPlasma.copy(alpha = 0.48f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("art_studio_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "AI Art Studio",
                                    tint = VioletPlasma,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI ART STUDIO",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Powered by Gemini Nano Banana 3 • Generate & conversationally edit custom art",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (isLoading) onCancelGeneration()
                            onClose()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("art_studio_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close AI Art Studio",
                            tint = tokens.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Responsive body: two columns on landscape, stacked on narrow split-screen panes
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val stackPanes = shouldStackPanes(maxWidth.value)
                    val previewPane: @Composable (Modifier, Boolean) -> Unit = { paneModifier, isStacked ->
                        Column(
                            modifier = paneModifier,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = if (isStacked) {
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 180.dp, max = 250.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(tokens.background)
                                        .padding(8.dp)
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(tokens.background)
                                        .padding(8.dp)
                                },
                                contentAlignment = Alignment.Center
                            ) {
                            val displayMode = when (uiState) {
                                is ArtGenUiState.Success -> uiState.mode
                                is ArtGenUiState.Loading -> uiState.mode
                                else -> selectedMode
                            }
                            val ratio = if (displayMode.isWide) 16f / 9f else 1f
                            when (uiState) {
                                is ArtGenUiState.Idle -> {
                                    ArtStudioIdlePlaceholder(
                                        mode = selectedMode,
                                        modifier = Modifier
                                            .aspectRatio(ratio)
                                            .fillMaxSize()
                                    )
                                }
                                is ArtGenUiState.Loading -> {
                                    ArtStudioLoadingShimmer(
                                        statusLabel = uiState.statusLabel,
                                        onCancel = onCancelGeneration,
                                        modifier = Modifier
                                            .aspectRatio(ratio)
                                            .fillMaxSize()
                                    )
                                }
                                is ArtGenUiState.Success -> {
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(ratio)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        Image(
                                            bitmap = uiState.bitmap.asImageBitmap(),
                                            contentDescription = uiState.caption,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("art_studio_preview_image")
                                        )
                                        val badgeTint = when {
                                            uiState.isBundledPreset -> SolarGold
                                            uiState.modelLabel.contains("3") -> VioletPlasma
                                            else -> AetherCyan
                                        }
                                        Surface(
                                            color = ObsidianVoid.copy(alpha = 0.74f),
                                            border = BorderStroke(0.5.dp, badgeTint.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = uiState.modelLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = badgeTint,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (uiState.isSaved) {
                                            Surface(
                                                color = ObsidianVoid.copy(alpha = 0.78f),
                                                border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.72f)),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Saved",
                                                        tint = EmeraldGuard,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = if (uiState.mode == ArtMode.VICTORY_POSTER) "SAVED" else "EQUIPPED",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                        color = EmeraldGuard
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                is ArtGenUiState.Error -> {
                                    ArtStudioErrorCard(
                                        message = uiState.message,
                                        onRetry = triggerGenerate,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        // Save / Share / Undo / Revert bar under preview
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isUneditedBundled = activeSuccess?.isBundledPreset == true && !activeSuccess.canUndo
                            val isAlreadySavedPoster = selectedMode == ArtMode.VICTORY_POSTER && activeSuccess?.isSaved == true
                            val canSave = activeSuccess != null && !isLoading && !isUneditedBundled && !isAlreadySavedPoster
                            Button(
                                onClick = onSaveArt,
                                enabled = canSave,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldGuard,
                                    contentColor = ObsidianVoid,
                                    disabledContainerColor = tokens.elevated,
                                    disabledContentColor = tokens.textSecondary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("art_studio_save_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = "Save or equip artwork", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = when {
                                        isUneditedBundled -> "DEFAULT ACTIVE"
                                        activeSuccess?.isSaved == true -> "SAVED"
                                        selectedMode == ArtMode.VICTORY_POSTER -> "SAVE POSTER"
                                        else -> "EQUIP TO GAME"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (activeSuccess != null) {
                                IconButton(
                                    onClick = onShareArt,
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(tokens.elevated, RoundedCornerShape(8.dp))
                                        .testTag("art_studio_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share artwork",
                                        tint = tokens.accentPrimary
                                    )
                                }
                            }
                            if (activeSuccess?.canUndo == true) {
                                IconButton(
                                    onClick = onUndoEdit,
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(tokens.elevated, RoundedCornerShape(8.dp))
                                        .testTag("art_studio_undo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Undo last art edit",
                                        tint = SolarGold
                                    )
                                }
                            }
                            if (hasSavedForTarget && selectedMode != ArtMode.VICTORY_POSTER) {
                                IconButton(
                                    onClick = { onClearSavedArt(selectedMode, targetId) },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(tokens.elevated, RoundedCornerShape(8.dp))
                                        .testTag("art_studio_revert_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Revert to default artwork",
                                        tint = CrimsonStrike
                                    )
                                }
                            }
                        }
                            if (selectedMode == ArtMode.VICTORY_POSTER) {
                                PosterGalleryStrip(
                                    posters = savedPosters,
                                    selectedPosterId = activeSuccess?.targetId,
                                    enabled = !isLoading,
                                    onSelectPoster = onInspectPoster,
                                    onDeletePoster = onDeletePoster,
                                    activeFilter = posterFilter,
                                    onSelectFilter = onSelectPosterFilter,
                                    totalPosterCount = totalPosterCount
                                )
                            }
                        }
                    }

                    val controlsPane: @Composable (Modifier) -> Unit = { paneModifier ->
                        Column(
                            modifier = paneModifier,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        // Mode tabs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableModes.forEach { mode ->
                                val selected = mode == selectedMode
                                Surface(
                                    color = if (selected) VioletPlasma.copy(alpha = 0.22f) else tokens.elevated.copy(alpha = 0.86f),
                                    border = BorderStroke(
                                        if (selected) 0.75.dp else 0.5.dp,
                                        if (selected) VioletPlasma.copy(alpha = 0.82f) else tokens.outline.copy(alpha = 0.55f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("art_mode_${mode.name.lowercase()}")
                                        .clickable(enabled = !isLoading) { selectedMode = mode }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                                            color = if (selected) tokens.textPrimary else tokens.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Target selector strip
                        val showTargetArrows = selectedMode == ArtMode.FIGHTER_PORTRAIT || selectedMode == ArtMode.ARENA_CONCEPT
                        Surface(
                            color = tokens.elevated.copy(alpha = 0.88f),
                            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.58f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (showTargetArrows) {
                                    IconButton(
                                        onClick = {
                                            if (selectedMode == ArtMode.FIGHTER_PORTRAIT) {
                                                fighterIndex = (fighterIndex - 1 + FighterCatalog.fighters.size) % FighterCatalog.fighters.size
                                            } else {
                                                stageIndex = (stageIndex - 1 + StageCatalog.stages.size) % StageCatalog.stages.size
                                            }
                                        },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("art_target_prev_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous target", tint = tokens.accentPrimary)
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = if (!showTargetArrows) 10.dp else 4.dp, vertical = 6.dp),
                                    horizontalAlignment = if (!showTargetArrows) Alignment.Start else Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = targetCaption,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when (selectedMode) {
                                            ArtMode.KEY_ART -> "Main menu backdrop, launch splash & pre-match VS banner"
                                            ArtMode.FIGHTER_PORTRAIT -> activeFighter.visualMotif
                                            ArtMode.ARENA_CONCEPT -> activeStage.environmentDetails
                                            ArtMode.VICTORY_POSTER -> telemetry?.let {
                                                val s = StageCatalog.byId(it.stageId)
                                                "${s.name} • ${it.p1RoundsWon}-${it.p2RoundsWon} • ${it.p1MaxCombo}x Max Combo"
                                            } ?: stringResource(R.string.poster_gallery_browse_hint)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (showTargetArrows) {
                                    IconButton(
                                        onClick = {
                                            if (selectedMode == ArtMode.FIGHTER_PORTRAIT) {
                                                fighterIndex = (fighterIndex + 1) % FighterCatalog.fighters.size
                                            } else {
                                                stageIndex = (stageIndex + 1) % StageCatalog.stages.size
                                            }
                                        },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("art_target_next_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next target", tint = tokens.accentPrimary)
                                    }
                                }
                            }
                        }

                        // Featured Android Clash preset + style label
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ART STYLE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textSecondary
                            )
                            Surface(
                                color = SolarGold.copy(alpha = 0.14f),
                                border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.58f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("art_preset_android_clash_button")
                                    .clickable(enabled = !isLoading) {
                                        selectedMode = ArtMode.KEY_ART
                                        selectedStyle = ArtStylePreset.UE5_CINEMATIC
                                        promptInput = FEATURED_ANDROID_CLASH_PROMPT
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Load Android Clash featured preset",
                                        tint = SolarGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "ANDROID CLASH PRESET",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = SolarGold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ArtStylePreset.entries.forEach { preset ->
                                val selected = preset == selectedStyle
                                Surface(
                                    color = if (selected) SolarGold.copy(alpha = 0.20f) else tokens.elevated.copy(alpha = 0.86f),
                                    border = BorderStroke(
                                        if (selected) 0.75.dp else 0.5.dp,
                                        if (selected) SolarGold.copy(alpha = 0.78f) else tokens.outline.copy(alpha = 0.55f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("art_style_${preset.name.lowercase()}")
                                        .clickable(enabled = !isLoading) { selectedStyle = preset }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) SolarGold else tokens.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Prompt / conversational edit box
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            enabled = !isLoading,
                            singleLine = false,
                            minLines = 1,
                            maxLines = 3,
                            label = {
                                Text(
                                    text = when {
                                        selectedMode == ArtMode.KEY_ART -> "Key art scene prompt or edit instruction"
                                        activeSuccess != null -> "Creative twist or edit instruction"
                                        else -> "Optional creative twist"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            placeholder = {
                                Text(
                                    text = when {
                                        selectedMode == ArtMode.KEY_ART -> "Tap ANDROID CLASH PRESET or describe your 16:9 clash..."
                                        activeSuccess != null -> "e.g. Add storm rain & glowing gold sparks"
                                        else -> "e.g. Dramatic sunset rim light"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            },
                            keyboardOptions = KeyboardOptions.Default,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VioletPlasma,
                                unfocusedBorderColor = tokens.outline,
                                focusedLabelColor = VioletPlasma,
                                unfocusedLabelColor = tokens.textSecondary,
                                focusedTextColor = tokens.textPrimary,
                                unfocusedTextColor = tokens.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("art_studio_prompt_input")
                        )

                        // Primary Generate + Edit CTAs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canGenerate = !isLoading && (selectedMode != ArtMode.VICTORY_POSTER || telemetry != null)
                            Button(
                                onClick = triggerGenerate,
                                enabled = canGenerate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VioletPlasma,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("art_studio_generate_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (activeSuccess != null) "NEW GEN" else "GENERATE",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (activeSuccess != null) {
                                OutlinedButton(
                                    onClick = triggerEdit,
                                    enabled = !isLoading && promptInput.isNotBlank(),
                                    border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = if (promptInput.isNotBlank()) 0.75f else 0.30f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("art_studio_edit_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit current artwork", tint = tokens.accentPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "EDIT IMAGE",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.accentPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Quick conversational edit chips when an image is loaded
                        if (activeSuccess != null) {
                            Text(
                                text = "QUICK EDITS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textSecondary
                            )
                            val chips = remember(selectedMode) {
                                when (selectedMode) {
                                    ArtMode.KEY_ART -> listOf(
                                        "More shattering glass",
                                        "Heavy rain & lightning",
                                        "Golden sunrise haze",
                                        "Tighter mid-air close-up"
                                    )
                                    ArtMode.FIGHTER_PORTRAIT -> listOf(
                                        "Golden rim light",
                                        "Battle sparks & smoke",
                                        "Rain & neon reflections",
                                        "Darker moody backdrop"
                                    )
                                    ArtMode.ARENA_CONCEPT -> listOf(
                                        "Stormy midnight",
                                        "Golden sunset glow",
                                        "Glowing drifting embers",
                                        "Dense cyberpunk fog"
                                    )
                                    ArtMode.VICTORY_POSTER -> listOf(
                                        "Stronger metallic title",
                                        "More lightning impact",
                                        "High-contrast noir",
                                        "Championship gold flare"
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chips.forEachIndexed { idx, chip ->
                                    Surface(
                                        color = tokens.elevated.copy(alpha = 0.88f),
                                        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.42f)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("art_quick_edit_$idx")
                                            .clickable(enabled = !isLoading) { onEditArt(chip) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text(
                                                text = chip,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.accentPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (statusBanner != null && statusBanner.message.isNotBlank()) {
                            val bannerColor = if (statusBanner.isWarning) CrimsonStrike else EmeraldGuard
                            Surface(
                                color = bannerColor.copy(alpha = 0.12f),
                                border = BorderStroke(0.5.dp, bannerColor.copy(alpha = 0.48f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusBanner.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bannerColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        }
                    }

                    if (stackPanes) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            previewPane(Modifier.fillMaxWidth(), true)
                            controlsPane(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            previewPane(
                                Modifier
                                    .weight(0.50f)
                                    .fillMaxHeight(),
                                false
                            )
                            controlsPane(
                                Modifier
                                    .weight(0.50f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
        }
    }
}

