package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.BundledArtCatalog
import com.example.ai.ScoutingUiState
import com.example.model.ActionType
import com.example.model.ComboTrialsCatalog
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSilhouette
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.components.FrameDataSideSheet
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
fun CharacterSelectScreen(
    gameMode: GameMode,
    p1: FighterSpec,
    p2: FighterSpec,
    difficulty: Difficulty,
    records: Map<String, FighterRecord> = emptyMap(),
    clearedTrials: Set<String> = emptySet(),
    customPortraits: Map<String, Bitmap> = emptyMap(),
    previewAction: ActionType = ActionType.IDLE,
    scoutingState: ScoutingUiState = ScoutingUiState.Idle,
    onSelectP1: (FighterSpec) -> Unit,
    onSelectP2: (FighterSpec) -> Unit,
    onSwapFighters: () -> Unit = {},
    onChangeDifficulty: (Difficulty) -> Unit,
    onTurntableFocus: (FighterSpec) -> Unit,
    onRequestScouting: () -> Unit = {},
    onDismissScouting: () -> Unit = {},
    onOpenArtStudio: (FighterSpec) -> Unit = {},
    onPreviewMove: () -> Unit = {},
    onProceed: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectingP2 by remember { mutableStateOf(false) }
    var showScoutPanel by remember { mutableStateOf(false) }
    var showFrameDataSheet by remember { mutableStateOf(false) }
    BackHandler(enabled = showScoutPanel || showFrameDataSheet) {
        if (showFrameDataSheet) {
            showFrameDataSheet = false
        } else if (showScoutPanel) {
            showScoutPanel = false
            onDismissScouting()
        }
    }
    val isSelectingP2 = selectingP2 && gameMode != GameMode.ARCADE
    val activeFighter = if (isSelectingP2) p2 else p1
    val activeRecord = records[activeFighter.id] ?: FighterRecord()
    val fighterTrials = ComboTrialsCatalog.trialsFor(activeFighter)
    val clearedForFighter = fighterTrials.count { it.id in clearedTrials }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        ObsidianVoid.copy(alpha = 0.55f),
                        ObsidianVoid.copy(alpha = 0.94f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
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
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "${gameMode.label} • SELECT FIGHTER",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = if (isSelectingP2) "Choosing Opponent (CPU)" else "Choosing Player 1",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelectingP2) CrimsonStrike else AetherCyan
                )
            }
        }

        // Bottom Left 3D Turntable Nameplate + Record + AI Scout button
        Surface(
            color = ObsidianSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, activeFighter.accentColor.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(12.dp),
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
                            Text(
                                text = activeFighter.style.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = activeFighter.accentColor
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianOutline),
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
                            color = if (clearedForFighter >= fighterTrials.size) EmeraldGuard.copy(alpha = 0.22f) else ObsidianElevated,
                            border = BorderStroke(
                                1.dp,
                                if (clearedForFighter >= fighterTrials.size) EmeraldGuard else ObsidianOutline
                            ),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (clearedForFighter >= fighterTrials.size) "TRIALS 3/3 MASTERED" else "TRIALS $clearedForFighter/${fighterTrials.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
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
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.78f)),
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
                        border = BorderStroke(1.dp, activeFighter.accentColor.copy(alpha = 0.75f)),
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
                        border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.7f)),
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
            }
        }

        // Right Roster & Stats Panel
        Surface(
            color = ObsidianSurface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, ObsidianOutline),
            shape = RoundedCornerShape(14.dp),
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = panelMinHeight),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                // P1 vs P2 Toggle (row 1) + Difficulty (row 2) to avoid phone-landscape overflow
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
                        if (gameMode != GameMode.ARCADE) {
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
                                    contentDescription = "Swap P1 and CPU fighters",
                                    tint = AetherCyan
                                )
                            }
                            FighterSlotChip(
                                label = "CPU: ${p2.name}",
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
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.65f)),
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
                            color = VioletPlasma.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, VioletPlasma.copy(alpha = 0.78f)),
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

                    if (gameMode != GameMode.TRAINING) {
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
                                    color = if (selected) SolarGold.copy(alpha = 0.22f) else ObsidianElevated,
                                    border = BorderStroke(1.dp, if (selected) SolarGold else ObsidianOutline),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .minimumInteractiveComponentSize()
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

                // 10-Fighter Roster: Featured 2-card Android Clash row above symmetrical 4x2 classic grid
                val featuredFighters = remember {
                    FighterCatalog.fighters.filter { it.id in BundledArtCatalog.FEATURED_FIGHTER_IDS }
                }
                val classicFighters = remember {
                    FighterCatalog.fighters.filter { it.id !in BundledArtCatalog.FEATURED_FIGHTER_IDS }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (featuredFighters.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            featuredFighters.forEach { f ->
                                RosterFighterCard(
                                    fighter = f,
                                    isP1 = p1.id == f.id,
                                    isP2 = gameMode != GameMode.ARCADE && p2.id == f.id,
                                    isActive = activeFighter.id == f.id,
                                    isFeatured = true,
                                    record = records[f.id],
                                    clearedTrials = clearedTrials,
                                    customPortraits = customPortraits,
                                    onClick = {
                                        if (isSelectingP2) onSelectP2(f) else onSelectP1(f)
                                        onTurntableFocus(f)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    val rows = classicFighters.chunked(4)
                    rows.forEach { rowFighters ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFighters.forEach { f ->
                                RosterFighterCard(
                                    fighter = f,
                                    isP1 = p1.id == f.id,
                                    isP2 = gameMode != GameMode.ARCADE && p2.id == f.id,
                                    isActive = activeFighter.id == f.id,
                                    isFeatured = false,
                                    record = records[f.id],
                                    clearedTrials = clearedTrials,
                                    customPortraits = customPortraits,
                                    onClick = {
                                        if (isSelectingP2) onSelectP2(f) else onSelectP1(f)
                                        onTurntableFocus(f)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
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

                if (gameMode == GameMode.ARCADE) {
                    val gauntlet = remember(p1.id) {
                        val opponents = FighterCatalog.fighters.filter { it.id != p1.id && it.id != "drax" }
                        val boss = FighterCatalog.byId(if (p1.id == "drax") "nyx" else "drax")
                        listOf(opponents[0], opponents[1 % opponents.size], opponents[2 % opponents.size], boss)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        gauntlet.forEachIndexed { idx, foe ->
                            val isBoss = idx == gauntlet.lastIndex
                            Surface(
                                color = if (isBoss) SolarGold.copy(alpha = 0.16f) else ObsidianElevated,
                                border = BorderStroke(1.dp, if (isBoss) SolarGold.copy(alpha = 0.7f) else ObsidianOutline),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isBoss) "BOSS: ${foe.name}" else "${idx + 1}. ${foe.name}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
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
                        containerColor = AetherCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("char_select_confirm_button")
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (gameMode == GameMode.ARCADE) "START ARCADE GAUNTLET" else "SELECT ARENA",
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
    }
}

@Composable
private fun RosterFighterCard(
    fighter: FighterSpec,
    isP1: Boolean,
    isP2: Boolean,
    isActive: Boolean,
    isFeatured: Boolean,
    record: FighterRecord?,
    clearedTrials: Set<String>,
    customPortraits: Map<String, Bitmap>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isP1 && isP2 -> SolarGold
        isP1 -> AetherCyan
        isP2 -> CrimsonStrike
        isFeatured -> SolarGold.copy(alpha = 0.52f)
        else -> ObsidianOutline
    }
    Surface(
        color = if (isActive) fighter.accentColor.copy(alpha = 0.22f) else ObsidianElevated,
        border = BorderStroke(if (isP1 || isP2) 2.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(if (isFeatured) 64.dp else 56.dp)
            .testTag("fighter_card_${fighter.id}")
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            fighter.accentColor.copy(alpha = if (isFeatured) 0.24f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isFeatured) 10.dp else 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FighterPortraitVisual(
                    fighter = fighter,
                    customPortraits = customPortraits,
                    size = if (isFeatured) 42.dp else 30.dp,
                    borderWidth = if (isFeatured) 1.5.dp else 1.dp
                )
                Spacer(modifier = Modifier.width(if (isFeatured) 8.dp else 6.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fighter.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isFeatured) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isFeatured) {
                            Surface(
                                color = SolarGold.copy(alpha = 0.20f),
                                border = BorderStroke(0.75.dp, SolarGold),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "NEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SolarGold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        val fTrials = ComboTrialsCatalog.trialsFor(fighter)
                        if (fTrials.all { it.id in clearedTrials }) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "All trials mastered",
                                tint = SolarGold,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isFeatured) "${fighter.style} • ${fighter.signatureSpecialName}" else fighter.style,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = fighter.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (record != null && (record.wins > 0 || record.losses > 0)) {
                        Text(
                            text = "${record.wins}W-${record.losses}L",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            if (isP1 || isP2) {
                val tagText = when {
                    isP1 && isP2 -> "1/2"
                    isP1 -> "P1"
                    else -> "CPU"
                }
                Surface(
                    color = borderColor,
                    shape = RoundedCornerShape(bottomStart = 6.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = tagText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                        color = if (isP1) ObsidianVoid else Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FighterPortraitEmblem(
    fighter: FighterSpec,
    modifier: Modifier = Modifier
) {
    val primary = Color(fighter.primaryOutfitRgb[0], fighter.primaryOutfitRgb[1], fighter.primaryOutfitRgb[2])
    val energy = Color(fighter.energyRgb[0], fighter.energyRgb[1], fighter.energyRgb[2])
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(energy.copy(alpha = 0.45f), primary.copy(alpha = 0.9f)),
                center = c,
                radius = w * 0.5f
            ),
            radius = w * 0.46f,
            center = c
        )
        drawCircle(
            color = fighter.accentColor,
            radius = w * 0.46f,
            center = c,
            style = Stroke(width = w * 0.08f)
        )
        when (fighter.silhouette) {
            FighterSilhouette.KARATE_GI -> {
                // Lightning bolt motif
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.22f)
                    lineTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.78f)
                    lineTo(w * 0.66f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.46f)
                    close()
                }
                drawPath(p, color = energy)
            }
            FighterSilhouette.MUAY_THAI -> {
                // Crossed knee/elbow chevron
                drawLine(fighter.accentColor, Offset(w * 0.28f, h * 0.30f), Offset(w * 0.72f, h * 0.70f), strokeWidth = w * 0.10f)
                drawLine(energy, Offset(w * 0.72f, h * 0.30f), Offset(w * 0.28f, h * 0.70f), strokeWidth = w * 0.10f)
            }
            FighterSilhouette.ARMORED_WRESTLER -> {
                // Heavy octagon armor crest
                drawRect(fighter.accentColor, topLeft = Offset(w * 0.26f, h * 0.28f), size = Size(w * 0.48f, h * 0.44f), style = Stroke(w * 0.10f))
                drawCircle(energy, radius = w * 0.12f, center = c)
            }
            FighterSilhouette.CYBER_NINJA -> {
                // Dual shuriken blades
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.80f)
                    lineTo(w * 0.38f, h * 0.50f)
                    close()
                }
                drawPath(p, color = energy)
            }
            FighterSilhouette.BARE_BOXER -> {
                // Championship glove fist block
                drawRoundRect(fighter.accentColor, topLeft = Offset(w * 0.28f, h * 0.30f), size = Size(w * 0.44f, h * 0.40f))
            }
            FighterSilhouette.TAEKWONDO_DOBOK -> {
                // Crescent kick arc
                drawArc(energy, startAngle = -35f, sweepAngle = 210f, useCenter = false, style = Stroke(w * 0.11f))
            }
            FighterSilhouette.TRIBAL_MMA -> {
                // Triple claw slashes
                drawLine(energy, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.46f, h * 0.26f), strokeWidth = w * 0.08f)
                drawLine(energy, Offset(w * 0.44f, h * 0.72f), Offset(w * 0.60f, h * 0.26f), strokeWidth = w * 0.08f)
                drawLine(energy, Offset(w * 0.58f, h * 0.72f), Offset(w * 0.74f, h * 0.30f), strokeWidth = w * 0.08f)
            }
            FighterSilhouette.MECH_BRAWLER -> {
                // Cyber visor bar
                drawRect(energy, topLeft = Offset(w * 0.22f, h * 0.42f), size = Size(w * 0.56f, h * 0.16f))
            }
            FighterSilhouette.BLADE_ANDROID -> {
                // Sleek diagonal energy blade & gold diamond emitter
                drawLine(energy, Offset(w * 0.26f, h * 0.72f), Offset(w * 0.76f, h * 0.22f), strokeWidth = w * 0.11f)
                drawLine(Color.White, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.74f, h * 0.24f), strokeWidth = w * 0.04f)
                drawCircle(SolarGold, radius = w * 0.09f, center = Offset(w * 0.32f, h * 0.66f))
            }
            FighterSilhouette.WAR_MACHINE -> {
                // Heavy glowing red visor slit flanked by hydraulic ticks
                drawRect(energy, topLeft = Offset(w * 0.20f, h * 0.43f), size = Size(w * 0.60f, h * 0.14f))
                drawLine(Color(0xFFC2CCD9), Offset(w * 0.24f, h * 0.28f), Offset(w * 0.24f, h * 0.72f), strokeWidth = w * 0.07f)
                drawLine(Color(0xFFC2CCD9), Offset(w * 0.76f, h * 0.28f), Offset(w * 0.76f, h * 0.72f), strokeWidth = w * 0.07f)
            }
        }
    }
}

@Composable
fun ScoutingModalCard(
    title: String,
    scoutingState: ScoutingUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AetherCyan),
            shape = RoundedCornerShape(14.dp),
            modifier = modifier
                .fillMaxWidth(0.68f)
                .fillMaxHeight(0.72f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = AetherCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("scout_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close scouting briefing", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ObsidianElevated, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (scoutingState) {
                        is ScoutingUiState.Idle, is ScoutingUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = AetherCyan, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Scouting matchup frame data & arena physics...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        is ScoutingUiState.Streaming -> {
                            Text(
                                text = scoutingState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        is ScoutingUiState.Success -> {
                            Text(
                                text = scoutingState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        is ScoutingUiState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = scoutingState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrimsonStrike
                                )
                                OutlinedButton(
                                    onClick = onRetry,
                                    border = BorderStroke(1.dp, CrimsonStrike)
                                ) {
                                    Text("RETRY SCOUT", style = MaterialTheme.typography.labelSmall, color = CrimsonStrike)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterSlotChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else ObsidianElevated,
        border = BorderStroke(1.dp, if (selected) accent else ObsidianOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatMeter(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.width(54.dp)
        )
        LinearProgressIndicator(
            progress = { (value / 10f).coerceIn(0f, 1f) },
            color = color,
            trackColor = ObsidianElevated,
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$value",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
