package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.ai.ScoutingUiState
import com.example.model.ActionType
import com.example.model.ComboTrialsCatalog
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.AiRivalStyle
import com.example.model.GameMode
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.components.FighterSlotChip
import com.example.ui.components.FrameDataSideSheet
import com.example.ui.components.RosterFighterCard
import com.example.ui.components.ScoutingModalCard
import com.example.ui.components.StatMeter
import com.example.ui.components.computeAdaptiveGridColumns
import com.example.ui.components.menuFocusableCard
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
fun CharacterSelectScreen(
    gameMode: GameMode,
    p1: FighterSpec,
    p2: FighterSpec,
    difficulty: Difficulty,
    isP2Human: Boolean = false,
    isSpectatorMode: Boolean = false,
    records: Map<String, FighterRecord> = emptyMap(),
    survivalPerFighterBest: Map<String, Int> = emptyMap(),
    clearedTrials: Set<String> = emptySet(),
    fighterMasteryXp: Map<String, Int> = emptyMap(),
    customPortraits: Map<String, Bitmap> = emptyMap(),
    previewAction: ActionType = ActionType.IDLE,
    scoutingState: ScoutingUiState = ScoutingUiState.Idle,
    onSelectP1: (FighterSpec) -> Unit,
    onSelectP2: (FighterSpec) -> Unit,
    onSwapFighters: () -> Unit = {},
    onToggleP2Human: (Boolean) -> Unit = {},
    onToggleSpectatorMode: (Boolean) -> Unit = {},
    aiRivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
    onSelectAiRivalStyle: (AiRivalStyle) -> Unit = {},
    p1AiRivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
    onSelectP1AiRivalStyle: (AiRivalStyle) -> Unit = {},
    loadoutPresets: List<com.example.model.FighterLoadoutPreset> = emptyList(),
    onApplyLoadoutPreset: (com.example.model.FighterLoadoutPreset) -> Unit = {},
    onGenerateChallengeCode: () -> String = { "" },
    onImportChallengeCode: (String) -> Boolean = { false },
    onChangeDifficulty: (Difficulty) -> Unit,
    onTurntableFocus: (FighterSpec) -> Unit,
    onRequestScouting: () -> Unit = {},
    onDismissScouting: () -> Unit = {},
    onOpenArtStudio: (FighterSpec) -> Unit = {},
    onPreviewMove: () -> Unit = {},
    strikerId: String = "",
    onCycleStriker: () -> Unit = {},
    altPalettes: Map<String, String> = emptyMap(),
    enforceMasteryLocks: Boolean = true,
    onSelectAltPalette: (String, String) -> Unit = { _, _ -> },
    selectedGearModId: String = com.example.model.FighterGearCatalog.DEFAULT_ID,
    onSelectGearMod: (String) -> Unit = {},
    onProceed: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectingP2 by remember { mutableStateOf(false) }
    var showScoutPanel by remember { mutableStateOf(false) }
    var showFrameDataSheet by remember { mutableStateOf(false) }
    var showChallengeCodeDialog by remember { mutableStateOf(false) }
    var codeInputText by remember { mutableStateOf("") }
    var codeStatusText by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = showScoutPanel || showFrameDataSheet || showChallengeCodeDialog) {
        if (showChallengeCodeDialog) {
            showChallengeCodeDialog = false
        } else if (showFrameDataSheet) {
            showFrameDataSheet = false
        } else if (showScoutPanel) {
            showScoutPanel = false
            onDismissScouting()
        }
    }
    val isSingleFighterMode = gameMode == GameMode.ARCADE ||
        gameMode == GameMode.SURVIVAL ||
        gameMode == GameMode.TOURNAMENT
    val effectiveP2Human = isP2Human && gameMode == GameMode.VERSUS
    val isSelectingP2 = selectingP2 && !isSingleFighterMode
    val p2RoleLabel = if (effectiveP2Human) {
        stringResource(R.string.cs_slot_p2_human)
    } else {
        stringResource(R.string.cs_slot_cpu)
    }
    val activeFighter = if (isSelectingP2) p2 else p1
    val activeRecord = records[activeFighter.id] ?: FighterRecord()
    val fighterTrials = ComboTrialsCatalog.trialsFor(activeFighter)
    val clearedForFighter = fighterTrials.count { it.id in clearedTrials }

    val themeTokens = com.example.ui.theme.LocalThemeTokens.current
    val csBackdrop = com.example.ui.theme.LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.CHARACTER_SELECT)
    val csVeilAlpha = csBackdrop.dimAlpha.coerceIn(0.25f, 0.98f)
    val csBrush = when (csBackdrop.gradientStyle) {
        com.example.model.BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
            listOf(
                themeTokens.accentPrimary.copy(alpha = if (themeTokens.isLight) 0.14f else 0.12f),
                themeTokens.background.copy(alpha = (csVeilAlpha * 0.60f).coerceIn(0.15f, 0.94f)),
                themeTokens.background.copy(alpha = csVeilAlpha)
            )
        )
        com.example.model.BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
            listOf(
                Color.Transparent,
                themeTokens.background.copy(alpha = (csVeilAlpha * 0.72f).coerceIn(0.20f, 0.96f)),
                themeTokens.background.copy(alpha = csVeilAlpha)
            )
        )
        com.example.model.BackdropGradientStyle.SOLID_MINIMAL -> Brush.horizontalGradient(
            listOf(themeTokens.background.copy(alpha = csVeilAlpha * 0.85f), themeTokens.background.copy(alpha = csVeilAlpha))
        )
        com.example.model.BackdropGradientStyle.VERTICAL_FADE -> Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                themeTokens.background.copy(alpha = (csVeilAlpha * 0.62f).coerceIn(0.18f, 0.90f)),
                themeTokens.background.copy(alpha = csVeilAlpha)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(csBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = (20f * themeTokens.paddingScale).dp, vertical = 12.dp)
    ) {
        // Top Left Back + Mode Header
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("char_select_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to main menu",
                    tint = themeTokens.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "${gameMode.label} • SELECT FIGHTER",
                    style = MaterialTheme.typography.titleLarge,
                    color = themeTokens.textPrimary
                )
                Text(
                    text = if (isSelectingP2) "Choosing Opponent ($p2RoleLabel)" else "Choosing Player 1",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelectingP2) CrimsonStrike else themeTokens.accentPrimary
                )
            }
        }

        // Bottom Left 3D Turntable Nameplate + Record + AI Scout button
        Surface(
            color = themeTokens.surface.copy(alpha = if (themeTokens.isLight) 0.94f else 0.78f),
            border = BorderStroke(
                if (themeTokens.borderGlowEnabled) 0.75.dp else 0.5.dp,
                activeFighter.accentColor.copy(alpha = 0.52f)
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.41f)
                .widthIn(min = 260.dp, max = 316.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FighterPortraitVisual(
                            fighter = activeFighter,
                            customPortraits = customPortraits,
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = activeFighter.name.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = activeFighter.style.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeFighter.accentColor
                                )
                                val activeArchetype = remember(activeFighter.id) {
                                    com.example.model.classifyFighterArchetype(activeFighter)
                                }
                                Surface(
                                    color = activeFighter.accentColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.5.dp, activeFighter.accentColor.copy(alpha = 0.48f)),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = activeArchetype.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = activeFighter.accentColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.55f),
                            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${activeRecord.wins}W-${activeRecord.losses}L • ${activeRecord.highestCombo}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeRecord.wins > 0) EmeraldGuard else TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = if (clearedForFighter >= fighterTrials.size) EmeraldGuard.copy(alpha = 0.20f) else ObsidianVoid.copy(alpha = 0.55f),
                            border = BorderStroke(
                                0.5.dp,
                                if (clearedForFighter >= fighterTrials.size) EmeraldGuard.copy(alpha = 0.7f) else ObsidianOutline.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (clearedForFighter >= fighterTrials.size) "TRIALS 3/3 MASTERED" else "TRIALS $clearedForFighter/${fighterTrials.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (clearedForFighter >= fighterTrials.size) EmeraldGuard else SolarGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activeFighter.visualMotif,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = SolarGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${activeFighter.signatureSpecialName}: ",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarGold
                    )
                }
                Text(
                    text = activeFighter.signatureSpecialDesc,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = com.example.ui.theme.VioletPlasma.copy(alpha = 0.12f),
                        border = BorderStroke(0.5.dp, com.example.ui.theme.VioletPlasma.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = "ULTIMATE • ${activeFighter.ultimateName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = com.example.ui.theme.VioletPlasma,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (!isSingleFighterMode && p1.id != p2.id) {
                        val foe = if (isSelectingP2) p1 else p2
                        val edgeLabel = remember(activeFighter.id, foe.id) {
                            val hpDelta = activeFighter.maxHealth.toInt() - foe.maxHealth.toInt()
                            val pwrDelta = activeFighter.statPower - foe.statPower
                            val spdDelta = activeFighter.statSpeed - foe.statSpeed
                            when {
                                hpDelta >= 120 -> "HP +$hpDelta"
                                pwrDelta > 0 -> "PWR +$pwrDelta"
                                spdDelta > 0 -> "SPD +$spdDelta"
                                hpDelta < 0 -> "HP $hpDelta"
                                else -> "EVEN"
                            }
                        }
                        val edgeColor = if (edgeLabel.contains("+")) EmeraldGuard else SolarGold
                        Surface(
                            color = edgeColor.copy(alpha = 0.12f),
                            border = BorderStroke(0.5.dp, edgeColor.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(5.dp),
                            modifier = Modifier.testTag("char_select_matchup_edge_chip")
                        ) {
                            Text(
                                text = edgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = edgeColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val previewLabel = when (previewAction) {
                        ActionType.SPECIAL -> "SPECIAL"
                        ActionType.HEAVY -> "HEAVY"
                        ActionType.ULTIMATE -> "ULT"
                        else -> "PREVIEW"
                    }
                    OutlinedButton(
                        onClick = onPreviewMove,
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.58f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("char_select_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Preview move",
                            tint = SolarGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = previewLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SolarGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showFrameDataSheet = true },
                        border = BorderStroke(0.5.dp, activeFighter.accentColor.copy(alpha = 0.58f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("char_select_frames_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Fighter frame data",
                            tint = activeFighter.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "FRAMES",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = activeFighter.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showScoutPanel = true
                            onRequestScouting()
                        },
                        border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("char_select_scout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Scout",
                            tint = AetherCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "SCOUT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = AetherCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val resolvedStriker = remember(strikerId, p1.id) {
                    if (strikerId.isNotEmpty() && strikerId != p1.id) {
                        FighterCatalog.byId(strikerId)
                    } else {
                        FighterCatalog.fighters.firstOrNull { it.id != p1.id } ?: p1
                    }
                }
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.78f),
                    border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.62f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(top = 4.dp)
                        .clickable(onClick = onCycleStriker)
                        .testTag("char_select_striker_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ASSIST STRIKER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = EmeraldGuard,
                            maxLines = 1
                        )
                        Text(
                            text = "${resolvedStriker.name.uppercase()} ↻",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val p1MasteryLv = remember(p1.id, fighterMasteryXp) {
                    com.example.model.FighterMasteryCatalog.computeMastery(fighterMasteryXp[p1.id] ?: 0).level
                }
                com.example.ui.components.AltPalettePickerRow(
                    fighterMasteryLevel = p1MasteryLv,
                    selectedPaletteId = altPalettes[p1.id] ?: com.example.model.AltPaletteCatalog.DEFAULT_ID,
                    enforceLocks = enforceMasteryLocks,
                    onSelectPalette = { pal -> onSelectAltPalette(p1.id, pal.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
                com.example.ui.components.FighterGearPickerRow(
                    selectedModId = selectedGearModId,
                    onSelectMod = { mod -> onSelectGearMod(mod.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        }

        // Right Roster & Stats Panel
        Surface(
            color = themeTokens.surface.copy(alpha = if (themeTokens.isLight) 0.95f else 0.86f),
            border = BorderStroke(0.5.dp, themeTokens.outline.copy(alpha = 0.55f)),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.56f)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val panelMinHeight = maxHeight
                val panelWidth = maxWidth
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = panelMinHeight),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    // P1 vs P2 Toggle (row 1) + Versus opponent mode / Difficulty (row 2)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FighterSlotChip(
                                label = "P1: ${p1.name}",
                                selected = !isSelectingP2,
                                accent = AetherCyan,
                                tag = "slot_p1_chip",
                                onClick = {
                                    selectingP2 = false
                                    onTurntableFocus(p1)
                                }
                            )
                            if (!isSingleFighterMode) {
                                IconButton(
                                    onClick = {
                                        onSwapFighters()
                                        onTurntableFocus(if (isSelectingP2) p1 else p2)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("char_select_swap_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = "Swap P1 and $p2RoleLabel fighters",
                                        tint = AetherCyan
                                    )
                                }
                                FighterSlotChip(
                                    label = "$p2RoleLabel: ${p2.name}",
                                    selected = isSelectingP2,
                                    accent = CrimsonStrike,
                                    tag = "slot_p2_chip",
                                    onClick = {
                                        selectingP2 = true
                                        onTurntableFocus(p2)
                                    }
                                )
                            }
                        Surface(
                            color = ObsidianElevated.copy(alpha = 0.85f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.50f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("char_select_random_button")
                                .clickable {
                                    val candidates = FighterCatalog.fighters.filter { it.id != activeFighter.id }
                                    val pick = candidates.randomOrNull() ?: FighterCatalog.fighters.first()
                                    if (isSelectingP2) onSelectP2(pick) else onSelectP1(pick)
                                    onTurntableFocus(pick)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = "Random fighter",
                                    tint = SolarGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "RAND",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarGold,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("char_select_art_button")
                                .clickable { onOpenArtStudio(activeFighter) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "Generate custom AI fighter portrait",
                                    tint = VioletPlasma,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "ART",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VioletPlasma,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                        if (gameMode == GameMode.VERSUS) {
                            val cpuCd = stringResource(R.string.cs_opponent_toggle_cpu_cd)
                            val p2Cd = stringResource(R.string.cs_opponent_toggle_p2_cd)
                            val cpuActive = !effectiveP2Human && !isSpectatorMode
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (cpuActive) AetherCyan.copy(alpha = 0.18f) else ObsidianElevated.copy(alpha = 0.78f),
                                    border = BorderStroke(0.5.dp, if (cpuActive) AetherCyan.copy(alpha = 0.75f) else ObsidianOutline.copy(alpha = 0.42f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .menuFocusableCard(accent = AetherCyan, shape = MaterialTheme.shapes.small)
                                        .semantics { contentDescription = cpuCd }
                                        .testTag("versus_mode_cpu_button")
                                        .clickable {
                                            onToggleSpectatorMode(false)
                                            onToggleP2Human(false)
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(
                                            text = stringResource(R.string.cs_opponent_cpu),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (cpuActive) AetherCyan else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    color = if (effectiveP2Human) CrimsonStrike.copy(alpha = 0.18f) else ObsidianElevated.copy(alpha = 0.78f),
                                    border = BorderStroke(0.5.dp, if (effectiveP2Human) CrimsonStrike.copy(alpha = 0.75f) else ObsidianOutline.copy(alpha = 0.42f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .menuFocusableCard(accent = CrimsonStrike, shape = MaterialTheme.shapes.small)
                                        .semantics { contentDescription = p2Cd }
                                        .testTag("versus_mode_p2_button")
                                        .clickable {
                                            onToggleSpectatorMode(false)
                                            onToggleP2Human(true)
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(
                                            text = stringResource(R.string.cs_opponent_p2),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (effectiveP2Human) CrimsonStrike else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isSpectatorMode) VioletPlasma.copy(alpha = 0.18f) else ObsidianElevated.copy(alpha = 0.78f),
                                    border = BorderStroke(0.5.dp, if (isSpectatorMode) VioletPlasma.copy(alpha = 0.75f) else ObsidianOutline.copy(alpha = 0.42f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .menuFocusableCard(accent = VioletPlasma, shape = MaterialTheme.shapes.small)
                                        .semantics { contentDescription = "Watch CPU vs CPU exhibition match" }
                                        .testTag("versus_mode_cpu_vs_cpu_button")
                                        .clickable { onToggleSpectatorMode(!isSpectatorMode) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(
                                            text = stringResource(R.string.cs_opponent_cpu_vs_cpu),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSpectatorMode) VioletPlasma else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (!effectiveP2Human) {
                                if (isSpectatorMode) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "P1 AI:",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = AetherCyan,
                                            modifier = Modifier.padding(end = 2.dp)
                                        )
                                        AiRivalStyle.entries.forEach { style ->
                                            val selectedStyle = style == p1AiRivalStyle
                                            Surface(
                                                color = if (selectedStyle) AetherCyan.copy(alpha = 0.22f) else ObsidianElevated,
                                                border = BorderStroke(1.dp, if (selectedStyle) AetherCyan else ObsidianOutline),
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    .menuFocusableCard(accent = AetherCyan, shape = MaterialTheme.shapes.small)
                                                    .testTag("p1_ai_rival_style_${style.name.lowercase()}")
                                                    .clickable { onSelectP1AiRivalStyle(style) }
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                    Text(
                                                        text = style.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selectedStyle) AetherCyan else TextSecondary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isSpectatorMode) "P2 AI:" else "AI:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = TextSecondary,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                    AiRivalStyle.entries.forEach { style ->
                                        val selectedStyle = style == aiRivalStyle
                                        Surface(
                                            color = if (selectedStyle) SolarGold.copy(alpha = 0.22f) else ObsidianElevated,
                                            border = BorderStroke(1.dp, if (selectedStyle) SolarGold else ObsidianOutline),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .menuFocusableCard(accent = SolarGold, shape = MaterialTheme.shapes.small)
                                                .testTag("ai_rival_style_${style.name.lowercase()}")
                                                .clickable { onSelectAiRivalStyle(style) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = style.shortLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selectedStyle) SolarGold else TextSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = VioletPlasma.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.7f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("cs_challenge_code_button")
                                        .clickable {
                                            codeInputText = onGenerateChallengeCode()
                                            codeStatusText = "Generated share code for this matchup"
                                            showChallengeCodeDialog = true
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text(
                                            text = "CODE SHARE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = VioletPlasma,
                                            maxLines = 1
                                        )
                                    }
                                }
                                loadoutPresets.forEach { preset ->
                                    Surface(
                                        color = ObsidianElevated,
                                        border = BorderStroke(1.dp, EmeraldGuard.copy(alpha = 0.65f)),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("cs_loadout_${preset.id}")
                                            .clickable { onApplyLoadoutPreset(preset) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text(
                                                text = preset.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldGuard,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            if (effectiveP2Human) {
                                Surface(
                                    color = CrimsonStrike.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.55f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("versus_p2_hint_chip")
                                ) {
                                    Text(
                                        text = stringResource(R.string.cs_p2_hint),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (gameMode != GameMode.TRAINING && !effectiveP2Human) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AI",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextSecondary
                                )
                                Difficulty.entries.forEach { diff ->
                                    val selected = difficulty == diff
                                    Surface(
                                        color = if (selected) SolarGold.copy(alpha = 0.18f) else ObsidianElevated.copy(alpha = 0.78f),
                                        border = BorderStroke(0.5.dp, if (selected) SolarGold.copy(alpha = 0.75f) else ObsidianOutline.copy(alpha = 0.42f)),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(6.dp))
                                            .testTag("diff_${diff.name.lowercase()}")
                                            .clickable { onChangeDifficulty(diff) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Text(
                                                text = diff.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) SolarGold else TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                // Archetype filter chips + quick Random pick
                var selectedArchetype by remember { mutableStateOf(com.example.model.FighterArchetype.ALL) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("char_select_archetype_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.model.FighterArchetype.entries.forEach { arch ->
                        val active = arch == selectedArchetype
                        Surface(
                            color = if (active) AetherCyan.copy(alpha = 0.18f) else ObsidianElevated.copy(alpha = 0.78f),
                            border = BorderStroke(0.5.dp, if (active) AetherCyan.copy(alpha = 0.75f) else ObsidianOutline.copy(alpha = 0.42f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("char_filter_${arch.name.lowercase()}")
                                .clickable { selectedArchetype = arch }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = arch.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) AetherCyan else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Surface(
                        color = SolarGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.58f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("char_select_random_button")
                            .clickable {
                                val pool = com.example.model.filterFightersByArchetype(FighterCatalog.fighters, selectedArchetype)
                                val picked = com.example.model.pickRandomDifferentFighter(activeFighter.id, pool) ?: return@clickable
                                if (isSelectingP2) onSelectP2(picked) else onSelectP1(picked)
                                onTurntableFocus(picked)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = "RANDOM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = SolarGold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 10-Fighter Roster: Featured 2-card Android Clash row above adaptive classic grid (4 cols on wide landscape)
                val visibleRoster = remember(selectedArchetype) {
                    com.example.model.filterFightersByArchetype(FighterCatalog.fighters, selectedArchetype)
                }
                val featuredFighters = remember(visibleRoster) {
                    visibleRoster.filter { it.id in BundledArtCatalog.FEATURED_FIGHTER_IDS }
                }
                val classicFighters = remember(visibleRoster) {
                    visibleRoster.filter { it.id !in BundledArtCatalog.FEATURED_FIGHTER_IDS }
                }
                val rosterColumns = computeAdaptiveGridColumns(
                    availableWidthDp = panelWidth.value,
                    minCellWidthDp = 98f,
                    spacingDp = 8f
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (visibleRoster.isEmpty()) {
                        Surface(
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("char_select_empty_filter_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No fighters match ${selectedArchetype.label}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Surface(
                                    color = AetherCyan.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, AetherCyan),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("char_select_clear_filter_button")
                                        .clickable { selectedArchetype = com.example.model.FighterArchetype.ALL }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = "SHOW ALL FIGHTERS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = AetherCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (featuredFighters.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            featuredFighters.forEach { f ->
                                RosterFighterCard(
                                    fighter = f,
                                    isP1 = p1.id == f.id,
                                    isP2 = !isSingleFighterMode && p2.id == f.id,
                                    isActive = activeFighter.id == f.id,
                                    isFeatured = true,
                                    record = records[f.id],
                                    clearedTrials = clearedTrials,
                                    customPortraits = customPortraits,
                                    onClick = {
                                        if (isSelectingP2) onSelectP2(f) else onSelectP1(f)
                                        onTurntableFocus(f)
                                    },
                                    modifier = Modifier.weight(1f),
                                    p2BadgeLabel = p2RoleLabel,
                                    survivalBestStreak = survivalPerFighterBest[f.id] ?: 0,
                                    masteryXp = fighterMasteryXp[f.id] ?: 0
                                )
                            }
                        }
                    }
                    val rows = classicFighters.chunked(rosterColumns)
                    rows.forEach { rowFighters ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFighters.forEach { f ->
                                RosterFighterCard(
                                    fighter = f,
                                    isP1 = p1.id == f.id,
                                    isP2 = !isSingleFighterMode && p2.id == f.id,
                                    isActive = activeFighter.id == f.id,
                                    isFeatured = false,
                                    record = records[f.id],
                                    clearedTrials = clearedTrials,
                                    customPortraits = customPortraits,
                                    onClick = {
                                        if (isSelectingP2) onSelectP2(f) else onSelectP1(f)
                                        onTurntableFocus(f)
                                    },
                                    modifier = Modifier.weight(1f),
                                    p2BadgeLabel = p2RoleLabel,
                                    survivalBestStreak = survivalPerFighterBest[f.id] ?: 0,
                                    masteryXp = fighterMasteryXp[f.id] ?: 0
                                )
                            }
                            repeat(rosterColumns - rowFighters.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Stat Bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatMeter("HEALTH", activeFighter.statHealth, activeFighter.accentColor)
                        StatMeter("POWER", activeFighter.statPower, activeFighter.accentColor)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatMeter("SPEED", activeFighter.statSpeed, activeFighter.accentColor)
                        StatMeter("REACH", activeFighter.statReach, activeFighter.accentColor)
                    }
                }

                // Live Fighter Mastery progress bar
                val activeMastery = remember(activeFighter.id, fighterMasteryXp) {
                    com.example.model.FighterMasteryCatalog.computeMastery(fighterMasteryXp[activeFighter.id] ?: 0)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("select_fighter_mastery_bar"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MASTERY LV ${activeMastery.level} • ${activeMastery.rank.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolarGold,
                            maxLines = 1
                        )
                        Text(
                            text = "${activeMastery.xpIntoLevel}/${activeMastery.xpForNextLevel} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .background(ObsidianElevated, RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(activeMastery.progressFraction)
                                .background(SolarGold, RoundedCornerShape(3.dp))
                        )
                    }
                }

                if (gameMode != GameMode.TRAINING) {
                    val tip = remember(p1.id, p2.id) {
                        com.example.model.FighterMatchupTipsCatalog.tipFor(p1, p2)
                    }
                    Surface(
                        color = ObsidianElevated.copy(alpha = 0.72f),
                        border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.36f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("select_matchup_tip_card")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = "TIP: ${tip.headline} (${tip.dangerRange})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                color = AetherCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tip.advice,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (gameMode == GameMode.ARCADE) {
                    val bossLabel = remember(p1.id) {
                        val bosses = listOf("TITAN", "DRAX", "NYX").filter { it.lowercase() != p1.id }
                        "BOSS: ${bosses.joinToString("/")}"
                    }
                    val slots = listOf("1. RANDOM", "2. RANDOM", "3. RANDOM", bossLabel)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        slots.forEachIndexed { idx, label ->
                            val isBoss = idx == slots.lastIndex
                            Surface(
                                color = if (isBoss) SolarGold.copy(alpha = 0.14f) else ObsidianElevated.copy(alpha = 0.72f),
                                border = BorderStroke(0.5.dp, if (isBoss) SolarGold.copy(alpha = 0.55f) else ObsidianOutline.copy(alpha = 0.40f)),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(if (isBoss) 1.35f else 1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isBoss) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isBoss) SolarGold else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Proceed CTA
                Button(
                    onClick = onProceed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (gameMode) {
                            GameMode.SURVIVAL -> EmeraldGuard
                            GameMode.TOURNAMENT -> SolarGold
                            else -> AetherCyan
                        },
                        contentColor = ObsidianVoid
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("char_select_confirm_button")
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (gameMode) {
                            GameMode.ARCADE -> "START ARCADE GAUNTLET"
                            GameMode.SURVIVAL -> stringResource(R.string.mode_survival_start)
                            GameMode.TOURNAMENT -> "ENTER TOURNAMENT"
                            GameMode.CHALLENGE_TOWER -> "OPEN TOWER"
                            GameMode.VERSUS, GameMode.TRAINING -> "SELECT ARENA"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                }
            }
        }

        // Pre-Match Gemini AI Scouting Overlay
        if (showScoutPanel) {
            ScoutingModalCard(
                title = "AI MATCHUP BRIEFING • ${p1.name} vs ${p2.name}",
                scoutingState = scoutingState,
                onRetry = onRequestScouting,
                onClose = {
                    showScoutPanel = false
                    onDismissScouting()
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Pre-Match Slide-over Frame Data Sheet
        AnimatedVisibility(
            visible = showFrameDataSheet,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            FrameDataSideSheet(
                fighter = activeFighter,
                onClose = { showFrameDataSheet = false }
            )
        }

        if (showChallengeCodeDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showChallengeCodeDialog = false },
                containerColor = ObsidianSurface,
                title = {
                    Text(
                        text = "MATCHUP CHALLENGE CODE",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = VioletPlasma
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Share this code or paste a rival's code to load exact fighters, stage, AI styles, and rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = codeInputText,
                            onValueChange = { codeInputText = it },
                            singleLine = true,
                            label = { Text("Code (AC1|...)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cs_challenge_code_input")
                        )
                        codeStatusText?.let { status ->
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if ("Invalid" in status) CrimsonStrike else EmeraldGuard
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val ok = onImportChallengeCode(codeInputText)
                            codeStatusText = if (ok) "Code applied!" else "Invalid code format (expected AC1|...)"
                            if (ok) showChallengeCodeDialog = false
                        },
                        modifier = Modifier.testTag("cs_challenge_code_apply_button")
                    ) {
                        Text("APPLY CODE")
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { showChallengeCodeDialog = false }
                    ) {
                        Text("CLOSE", color = TextSecondary)
                    }
                }
            )
        }
    }
}

