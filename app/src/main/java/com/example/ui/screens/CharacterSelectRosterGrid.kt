package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.BundledArtCatalog
import com.example.model.FighterArchetype
import com.example.model.FighterCatalog
import com.example.model.FighterMasteryCatalog
import com.example.model.FighterMatchupTipsCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.filterFightersByArchetype
import com.example.model.pickRandomDifferentFighter
import com.example.ui.components.RosterFighterCard
import com.example.ui.components.StatMeter
import com.example.ui.components.computeAdaptiveGridColumns
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.accentColor

@Composable
internal fun CharacterSelectRosterGridSection(
    panelWidthDp: Float,
    selectedArchetype: FighterArchetype,
    onSelectArchetype: (FighterArchetype) -> Unit,
    p1: FighterSpec,
    p2: FighterSpec,
    activeFighter: FighterSpec,
    isSingleFighterMode: Boolean,
    p2RoleLabel: String,
    records: Map<String, FighterRecord>,
    survivalPerFighterBest: Map<String, Int>,
    clearedTrials: Set<String>,
    fighterMasteryXp: Map<String, Int>,
    customPortraits: Map<String, Bitmap>,
    gameMode: GameMode,
    onPickFighter: (FighterSpec) -> Unit
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("char_select_archetype_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FighterArchetype.entries.forEach { arch ->
            val active = arch == selectedArchetype
            Surface(
                color = if (active) tokens.accentPrimary.copy(alpha = 0.18f) else tokens.elevated.copy(alpha = 0.85f),
                border = BorderStroke(0.5.dp, if (active) tokens.accentPrimary.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("char_filter_${arch.name.lowercase()}")
                    .clickable { onSelectArchetype(arch) }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text(
                        text = arch.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) tokens.accentPrimary else tokens.textSecondary,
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
                    val pool = filterFightersByArchetype(FighterCatalog.fighters, selectedArchetype)
                    val picked = pickRandomDifferentFighter(activeFighter.id, pool) ?: return@clickable
                    onPickFighter(picked)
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

    val visibleRoster = remember(selectedArchetype) {
        filterFightersByArchetype(FighterCatalog.fighters, selectedArchetype)
    }
    val featuredFighters = remember(visibleRoster) {
        visibleRoster.filter { it.id in BundledArtCatalog.FEATURED_FIGHTER_IDS }
    }
    val classicFighters = remember(visibleRoster) {
        visibleRoster.filter { it.id !in BundledArtCatalog.FEATURED_FIGHTER_IDS }
    }
    val rosterColumns = computeAdaptiveGridColumns(
        availableWidthDp = panelWidthDp,
        minCellWidthDp = 98f,
        spacingDp = 8f
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (visibleRoster.isEmpty()) {
            Surface(
                color = tokens.elevated,
                border = BorderStroke(1.dp, tokens.outline),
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
                        color = tokens.textSecondary
                    )
                    Surface(
                        color = tokens.accentPrimary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, tokens.accentPrimary),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("char_select_clear_filter_button")
                            .clickable { onSelectArchetype(FighterArchetype.ALL) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "SHOW ALL FIGHTERS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.accentPrimary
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
                        onClick = { onPickFighter(f) },
                        modifier = Modifier.weight(1f),
                        p2BadgeLabel = p2RoleLabel,
                        survivalBestStreak = survivalPerFighterBest[f.id] ?: 0,
                        masteryXp = fighterMasteryXp[f.id] ?: 0
                    )
                }
            }
        }
        classicFighters.chunked(rosterColumns).forEach { rowFighters ->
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
                        onClick = { onPickFighter(f) },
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

    val activeMastery = remember(activeFighter.id, fighterMasteryXp) {
        FighterMasteryCatalog.computeMastery(fighterMasteryXp[activeFighter.id] ?: 0)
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
                color = tokens.textSecondary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(tokens.elevated, RoundedCornerShape(3.dp))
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
            FighterMatchupTipsCatalog.tipFor(p1, p2)
        }
        Surface(
            color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.72f),
            border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.36f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("select_matchup_tip_card")
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                Text(
                    text = "TIP: ${tip.headline} (${tip.dangerRange})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                    color = tokens.accentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tip.advice,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = tokens.textSecondary,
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
                    color = if (isBoss) SolarGold.copy(alpha = 0.14f) else tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.72f),
                    border = BorderStroke(0.5.dp, if (isBoss) SolarGold.copy(alpha = 0.55f) else tokens.outline.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(if (isBoss) 1.35f else 1f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isBoss) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isBoss) SolarGold else tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CharacterSelectChallengeCodeDialog(
    codeInputText: String,
    codeStatusText: String?,
    onCodeChange: (String) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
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
                    color = tokens.textSecondary
                )
                OutlinedTextField(
                    value = codeInputText,
                    onValueChange = onCodeChange,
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
                onClick = onApply,
                modifier = Modifier.testTag("cs_challenge_code_apply_button")
            ) {
                Text("APPLY CODE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = tokens.textSecondary)
            }
        }
    )
}
