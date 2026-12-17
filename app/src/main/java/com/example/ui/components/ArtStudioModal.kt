package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.ArtGenUiState
import com.example.ai.ArtMode
import com.example.ai.ArtStylePreset
import com.example.ai.BundledArtCatalog
import com.example.ai.FEATURED_ANDROID_CLASH_PROMPT
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.StageSpec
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

@Composable
fun ArtStudioModal(
    initialMode: ArtMode,
    initialFighter: FighterSpec,
    initialStage: StageSpec,
    telemetry: MatchTelemetry?,
    matchGrade: String?,
    isArcadeChampion: Boolean,
    uiState: ArtGenUiState,
    statusBanner: String?,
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
    onShareArt: () -> Unit = {}
) {
    val availableModes = remember(telemetry) {
        if (telemetry != null) {
            ArtMode.entries
        } else {
            listOf(ArtMode.KEY_ART, ArtMode.FIGHTER_PORTRAIT, ArtMode.ARENA_CONCEPT)
        }
    }
    var selectedMode by remember(initialMode, telemetry) {
        mutableStateOf(if (initialMode == ArtMode.VICTORY_POSTER && telemetry == null) ArtMode.KEY_ART else initialMode)
    }
    var fighterIndex by remember(initialFighter.id) {
        mutableStateOf(FighterCatalog.fighters.indexOfFirst { it.id == initialFighter.id }.coerceAtLeast(0))
    }
    var stageIndex by remember(initialStage.id) {
        mutableStateOf(StageCatalog.stages.indexOfFirst { it.id == initialStage.id }.coerceAtLeast(0))
    }
    var selectedStyle by remember(initialStyle) { mutableStateOf(initialStyle) }
    var promptInput by remember(initialPrompt) { mutableStateOf(initialPrompt) }

    val activeFighter = FighterCatalog.fighters[fighterIndex]
    val activeStage = StageCatalog.stages[stageIndex]
    val isLoading = uiState is ArtGenUiState.Loading
    val successState = uiState as? ArtGenUiState.Success
    val hasSavedForTarget = when (selectedMode) {
        ArtMode.KEY_ART -> hasSavedKeyArt
        ArtMode.FIGHTER_PORTRAIT -> activeFighter.id in savedPortraits
        ArtMode.ARENA_CONCEPT -> activeStage.id in savedStageArt
        ArtMode.VICTORY_POSTER -> successState?.mode == ArtMode.VICTORY_POSTER && successState.isSaved
    }
    val targetId = when (selectedMode) {
        ArtMode.KEY_ART -> "main"
        ArtMode.FIGHTER_PORTRAIT -> activeFighter.id
        ArtMode.ARENA_CONCEPT -> activeStage.id
        ArtMode.VICTORY_POSTER -> "last"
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
        if (text.isNotEmpty() && successState != null && !isLoading) {
            onEditArt(text)
            promptInput = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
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
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, VioletPlasma.copy(alpha = 0.85f)),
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
                            color = VioletPlasma.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.6f)),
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
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Powered by Gemini Nano Banana 3 • Generate & conversationally edit custom art",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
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
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Two-column landscape body
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Left pane: Live canvas preview
                    Column(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid)
                                .padding(8.dp),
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
                                            color = ObsidianVoid.copy(alpha = 0.80f),
                                            border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.78f)),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = uiState.modelLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = badgeTint,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (uiState.isSaved) {
                                            Surface(
                                                color = ObsidianVoid.copy(alpha = 0.84f),
                                                border = BorderStroke(1.dp, EmeraldGuard),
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
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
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
                            val activeSuccess = successState?.takeIf {
                                it.mode == selectedMode && it.targetId == targetId
                            }
                            val isUneditedBundled = activeSuccess?.isBundledPreset == true && !activeSuccess.canUndo
                            val canSave = activeSuccess != null && !isLoading && !isUneditedBundled
                            Button(
                                onClick = onSaveArt,
                                enabled = canSave,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldGuard,
                                    contentColor = ObsidianVoid,
                                    disabledContainerColor = ObsidianElevated,
                                    disabledContentColor = TextSecondary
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
                                        .background(ObsidianElevated, RoundedCornerShape(8.dp))
                                        .testTag("art_studio_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share artwork",
                                        tint = AetherCyan
                                    )
                                }
                            }
                            if (activeSuccess?.canUndo == true) {
                                IconButton(
                                    onClick = onUndoEdit,
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(ObsidianElevated, RoundedCornerShape(8.dp))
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
                                        .background(ObsidianElevated, RoundedCornerShape(8.dp))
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
                    }

                    // Right pane: Controls, presets, prompt & conversational edit
                    Column(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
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
                                    color = if (selected) VioletPlasma.copy(alpha = 0.24f) else ObsidianElevated,
                                    border = BorderStroke(1.dp, if (selected) VioletPlasma else ObsidianOutline),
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
                                            color = if (selected) Color.White else TextSecondary,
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
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianOutline),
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
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous target", tint = AetherCyan)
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
                                        color = Color.White,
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
                                            }.orEmpty()
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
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
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next target", tint = AetherCyan)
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
                                color = TextSecondary
                            )
                            Surface(
                                color = SolarGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.82f)),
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
                                    color = if (selected) SolarGold.copy(alpha = 0.22f) else ObsidianElevated,
                                    border = BorderStroke(1.dp, if (selected) SolarGold else ObsidianOutline),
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
                                            color = if (selected) SolarGold else TextSecondary,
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
                                        successState != null -> "Creative twist or edit instruction"
                                        else -> "Optional creative twist"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            placeholder = {
                                Text(
                                    text = when {
                                        selectedMode == ArtMode.KEY_ART -> "Tap ANDROID CLASH PRESET or describe your 16:9 clash..."
                                        successState != null -> "e.g. Add storm rain & glowing gold sparks"
                                        else -> "e.g. Dramatic sunset rim light"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            },
                            keyboardOptions = KeyboardOptions.Default,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VioletPlasma,
                                unfocusedBorderColor = ObsidianOutline,
                                focusedLabelColor = VioletPlasma,
                                unfocusedLabelColor = TextSecondary,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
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
                            Button(
                                onClick = triggerGenerate,
                                enabled = !isLoading,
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
                                    text = if (successState != null) "NEW GEN" else "GENERATE",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (successState != null) {
                                OutlinedButton(
                                    onClick = triggerEdit,
                                    enabled = !isLoading && promptInput.isNotBlank(),
                                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = if (promptInput.isNotBlank()) 0.9f else 0.35f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("art_studio_edit_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit current artwork", tint = AetherCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "EDIT IMAGE",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AetherCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Quick conversational edit chips when an image is loaded
                        if (successState != null) {
                            Text(
                                text = "QUICK EDITS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextSecondary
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
                                        color = ObsidianElevated,
                                        border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.5f)),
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
                                                color = AetherCyan,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!statusBanner.isNullOrBlank()) {
                            val isWarning = statusBanner.startsWith("Could not")
                            val bannerColor = if (isWarning) CrimsonStrike else EmeraldGuard
                            Surface(
                                color = bannerColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusBanner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bannerColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
private fun ArtStudioIdlePlaceholder(
    mode: ArtMode,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianElevated.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = VioletPlasma.copy(alpha = 0.85f),
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (mode) {
                    ArtMode.KEY_ART -> "Generate or remix 16:9 Android Clash key art for the splash, main menu, and VS banner."
                    ArtMode.FIGHTER_PORTRAIT -> "Generate a custom 1:1 fighter portrait to equip on the roster."
                    ArtMode.ARENA_CONCEPT -> "Generate 16:9 concept art to customize this arena's card."
                    ArtMode.VICTORY_POSTER -> "Generate a 16:9 championship poster stamped with your exact match stats."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap Generate • Typically takes 30–60s",
                style = MaterialTheme.typography.labelSmall,
                color = AetherCyan,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ArtStudioLoadingShimmer(
    statusLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "art_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "art_shimmer_shift"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ObsidianElevated,
                        VioletPlasma.copy(alpha = 0.24f),
                        AetherCyan.copy(alpha = 0.16f),
                        ObsidianElevated
                    ),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 320f, 320f)
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                color = VioletPlasma,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Synthesizing with Nano Banana 3 (may take 30–60s)...",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("art_studio_cancel_button")
            ) {
                Text("CANCEL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun ArtStudioErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CrimsonStrike.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, CrimsonStrike),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Generation error",
                tint = CrimsonStrike,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "GENERATION FAILED",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CrimsonStrike
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, CrimsonStrike),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("art_studio_retry_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Retry generation", tint = CrimsonStrike, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("RETRY", style = MaterialTheme.typography.labelLarge, color = CrimsonStrike)
            }
        }
    }
}
