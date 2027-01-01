package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ScoutingUiState
import com.example.model.ActionType
import com.example.model.AiRivalStyle
import com.example.model.BackdropGradientStyle
import com.example.model.BackdropScreenId
import com.example.model.ComboTrialsCatalog
import com.example.model.Difficulty
import com.example.model.FighterArchetype
import com.example.model.FighterGearCatalog
import com.example.model.FighterLoadoutPreset
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.ui.components.FrameDataSideSheet
import com.example.ui.components.ScoutingModalCard
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.SolarGold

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
    loadoutPresets: List<FighterLoadoutPreset> = emptyList(),
    onApplyLoadoutPreset: (FighterLoadoutPreset) -> Unit = {},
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
    selectedGearModId: String = FighterGearCatalog.DEFAULT_ID,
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
    var selectedArchetype by remember { mutableStateOf(FighterArchetype.ALL) }
    BackHandler(enabled = showScoutPanel || showFrameDataSheet || showChallengeCodeDialog) {
        when {
            showChallengeCodeDialog -> showChallengeCodeDialog = false
            showFrameDataSheet -> showFrameDataSheet = false
            showScoutPanel -> {
                showScoutPanel = false
                onDismissScouting()
            }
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

    val themeTokens = LocalThemeTokens.current
    val csBackdrop = LocalUiCustomization.current.backdropFor(BackdropScreenId.CHARACTER_SELECT)
    val csVeilAlpha = csBackdrop.dimAlpha.coerceIn(0.25f, 0.98f)
    val csBrush = when (csBackdrop.gradientStyle) {
        BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
            listOf(
                themeTokens.accentPrimary.copy(alpha = if (themeTokens.isLight) 0.14f else 0.12f),
                themeTokens.background.copy(alpha = (csVeilAlpha * 0.60f).coerceIn(0.15f, 0.94f)),
                themeTokens.background.copy(alpha = csVeilAlpha)
            )
        )
        BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
            listOf(
                Color.Transparent,
                themeTokens.background.copy(alpha = (csVeilAlpha * 0.72f).coerceIn(0.20f, 0.96f)),
                themeTokens.background.copy(alpha = csVeilAlpha)
            )
        )
        BackdropGradientStyle.SOLID_MINIMAL -> Brush.horizontalGradient(
            listOf(themeTokens.background.copy(alpha = csVeilAlpha * 0.85f), themeTokens.background.copy(alpha = csVeilAlpha))
        )
        BackdropGradientStyle.VERTICAL_FADE -> Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                themeTokens.background.copy(alpha = (csVeilAlpha * 0.62f).coerceIn(0.18f, 0.90f)),
                themeTokens.background.copy(alpha = csVeilAlpha)
            )
        )
    }

    val pickFighter: (FighterSpec) -> Unit = { fighter ->
        if (isSelectingP2) onSelectP2(fighter) else onSelectP1(fighter)
        onTurntableFocus(fighter)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(csBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = (20f * themeTokens.paddingScale).dp, vertical = 12.dp)
    ) {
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

        FighterTurntableNameplateCard(
            activeFighter = activeFighter,
            p1 = p1,
            p2 = p2,
            isSingleFighterMode = isSingleFighterMode,
            isSelectingP2 = isSelectingP2,
            activeRecord = activeRecord,
            clearedForFighter = clearedForFighter,
            totalTrialsForFighter = fighterTrials.size,
            customPortraits = customPortraits,
            previewAction = previewAction,
            strikerId = strikerId,
            fighterMasteryXp = fighterMasteryXp,
            altPalettes = altPalettes,
            enforceMasteryLocks = enforceMasteryLocks,
            selectedGearModId = selectedGearModId,
            onPreviewMove = onPreviewMove,
            onOpenFrameData = { showFrameDataSheet = true },
            onRequestScout = {
                showScoutPanel = true
                onRequestScouting()
            },
            onCycleStriker = onCycleStriker,
            onSelectAltPalette = onSelectAltPalette,
            onSelectGearMod = onSelectGearMod,
            modifier = Modifier.align(Alignment.BottomStart)
        )

        Surface(
            color = themeTokens.surface.copy(alpha = if (themeTokens.isLight) 0.96f else 0.86f),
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
                    CharacterSelectControlsSection(
                        gameMode = gameMode,
                        p1 = p1,
                        p2 = p2,
                        activeFighter = activeFighter,
                        difficulty = difficulty,
                        isSingleFighterMode = isSingleFighterMode,
                        isSelectingP2 = isSelectingP2,
                        effectiveP2Human = effectiveP2Human,
                        isSpectatorMode = isSpectatorMode,
                        p2RoleLabel = p2RoleLabel,
                        aiRivalStyle = aiRivalStyle,
                        p1AiRivalStyle = p1AiRivalStyle,
                        loadoutPresets = loadoutPresets,
                        onSelectSlotP1 = {
                            selectingP2 = false
                            onTurntableFocus(p1)
                        },
                        onSelectSlotP2 = {
                            selectingP2 = true
                            onTurntableFocus(p2)
                        },
                        onSwapFighters = {
                            onSwapFighters()
                            onTurntableFocus(if (isSelectingP2) p1 else p2)
                        },
                        onSelectFighter = pickFighter,
                        onOpenArtStudio = onOpenArtStudio,
                        onToggleP2Human = onToggleP2Human,
                        onToggleSpectatorMode = onToggleSpectatorMode,
                        onSelectAiRivalStyle = onSelectAiRivalStyle,
                        onSelectP1AiRivalStyle = onSelectP1AiRivalStyle,
                        onOpenChallengeCode = {
                            codeInputText = onGenerateChallengeCode()
                            codeStatusText = "Generated share code for this matchup"
                            showChallengeCodeDialog = true
                        },
                        onApplyLoadoutPreset = onApplyLoadoutPreset,
                        onChangeDifficulty = onChangeDifficulty
                    )

                    CharacterSelectRosterGridSection(
                        panelWidthDp = panelWidth.value,
                        selectedArchetype = selectedArchetype,
                        onSelectArchetype = { selectedArchetype = it },
                        p1 = p1,
                        p2 = p2,
                        activeFighter = activeFighter,
                        isSingleFighterMode = isSingleFighterMode,
                        p2RoleLabel = p2RoleLabel,
                        records = records,
                        survivalPerFighterBest = survivalPerFighterBest,
                        clearedTrials = clearedTrials,
                        fighterMasteryXp = fighterMasteryXp,
                        customPortraits = customPortraits,
                        gameMode = gameMode,
                        onPickFighter = pickFighter
                    )

                    val ctaContainer = when (gameMode) {
                        GameMode.SURVIVAL -> EmeraldGuard
                        GameMode.TOURNAMENT -> SolarGold
                        else -> themeTokens.accentPrimary
                    }
                    val ctaContent = when (gameMode) {
                        GameMode.SURVIVAL, GameMode.TOURNAMENT -> Color(0xFF0A0E17)
                        else -> MaterialTheme.colorScheme.onPrimary
                    }
                    Button(
                        onClick = onProceed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaContainer,
                            contentColor = ctaContent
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
            CharacterSelectChallengeCodeDialog(
                codeInputText = codeInputText,
                codeStatusText = codeStatusText,
                onCodeChange = { codeInputText = it },
                onApply = {
                    val ok = onImportChallengeCode(codeInputText)
                    codeStatusText = if (ok) "Code applied!" else "Invalid code format (expected AC1|...)"
                    if (ok) showChallengeCodeDialog = false
                },
                onDismiss = { showChallengeCodeDialog = false }
            )
        }
    }
}
