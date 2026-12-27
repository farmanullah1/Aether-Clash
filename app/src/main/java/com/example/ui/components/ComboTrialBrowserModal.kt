package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComboTrialTier
import com.example.model.ComboTrialsCatalog
import com.example.model.FighterSpec
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary

@Composable
fun ComboTrialBrowserModal(
    fighter: FighterSpec,
    activeTrialIndex: Int,
    clearedTrialIds: Set<String>,
    onSelectTrial: (Int) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var selectedTier by remember { mutableStateOf(ComboTrialTier.ALL) }
    val allTrials = remember(fighter.id) { ComboTrialsCatalog.trialsFor(fighter) }
    val filtered = remember(allTrials, selectedTier) {
        allTrials.mapIndexedNotNull { idx, spec ->
            val tier = ComboTrialTier.classify(spec)
            if (selectedTier == ComboTrialTier.ALL || tier == selectedTier) {
                Triple(idx, spec, tier)
            } else null
        }
    }
    val masteredCount = remember(allTrials, clearedTrialIds) { allTrials.count { it.id in clearedTrialIds } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .clickable(onClick = onClose)
            .testTag("combo_trial_browser_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, SolarGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(min = 320.dp, max = 560.dp)
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${fighter.name.uppercase()} COMBO TRIALS",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = SolarGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$masteredCount/${allTrials.size} MASTERED • TAP ANY TRIAL TO LOAD",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("combo_trial_browser_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close combo trial browser", tint = Color.White)
                    }
                }

                // Difficulty tier filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComboTrialTier.entries.forEach { tier ->
                        val active = tier == selectedTier
                        val chipColor = when (tier) {
                            ComboTrialTier.ALL -> AetherCyan
                            ComboTrialTier.FUNDAMENTALS -> EmeraldGuard
                            ComboTrialTier.INTERMEDIATE -> SolarGold
                            ComboTrialTier.ADVANCED -> CrimsonStrike
                        }
                        Surface(
                            color = if (active) chipColor.copy(alpha = 0.20f) else ObsidianElevated.copy(alpha = 0.82f),
                            border = BorderStroke(
                                if (active) 0.75.dp else 0.5.dp,
                                if (active) chipColor.copy(alpha = 0.78f) else ObsidianOutline.copy(alpha = 0.55f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("trial_tier_chip_${tier.name.lowercase()}")
                                .clickable { selectedTier = tier }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) chipColor else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No ${selectedTier.label.lowercase()} trials for ${fighter.name}. Try another tier.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(filtered, key = { _, pair -> pair.second.id }) { _, (origIdx, spec, tier) ->
                            val isActive = origIdx == activeTrialIndex
                            val isCleared = spec.id in clearedTrialIds
                            val tierAccent = when (tier) {
                                ComboTrialTier.FUNDAMENTALS -> EmeraldGuard
                                ComboTrialTier.INTERMEDIATE -> SolarGold
                                ComboTrialTier.ADVANCED -> CrimsonStrike
                                ComboTrialTier.ALL -> AetherCyan
                            }
                            Surface(
                                color = if (isActive) ObsidianElevated.copy(alpha = 0.92f) else ObsidianVoid.copy(alpha = 0.64f),
                                border = BorderStroke(
                                    if (isActive) 0.75.dp else 0.5.dp,
                                    when {
                                        isActive -> AetherCyan.copy(alpha = 0.78f)
                                        isCleared -> EmeraldGuard.copy(alpha = 0.52f)
                                        else -> ObsidianOutline.copy(alpha = 0.52f)
                                    }
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("trial_browser_item_${spec.id}")
                                    .clickable {
                                        onSelectTrial(origIdx)
                                        onClose()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCleared) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                                        contentDescription = if (isCleared) "Trial mastered" else "Load trial",
                                        tint = if (isCleared) EmeraldGuard else if (isActive) AetherCyan else SolarGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${origIdx + 1}. ${spec.title.uppercase()}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                color = tierAccent.copy(alpha = 0.14f),
                                                border = BorderStroke(0.5.dp, tierAccent.copy(alpha = 0.48f)),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = tier.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                                    color = tierAccent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = spec.stepLabels.joinToString("  →  "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AetherCyan,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
