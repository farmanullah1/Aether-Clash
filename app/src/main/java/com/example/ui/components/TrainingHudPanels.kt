package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.model.CombatFrameDataCatalog
import com.example.model.ComboTrialState
import com.example.model.FighterSpec
import com.example.model.InputHistoryEntry
import com.example.model.TrainingDummyPreset
import com.example.model.TrainingRecorderMode
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold

@Composable
fun TrainingHudBar(
    activePreset: TrainingDummyPreset,
    showHitboxes: Boolean,
    lastFrameAdvantage: Int,
    lastHitDamage: Float,
    onPresetChange: (TrainingDummyPreset) -> Unit,
    onToggleHitboxes: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    comboDamage: Float = 0f,
    onResetTraining: () -> Unit = {},
    onOpenFrameData: () -> Unit = {},
    recorderMode: TrainingRecorderMode = TrainingRecorderMode.IDLE,
    recordedFrames: Int = 0,
    recordElapsedFrames: Int = 0,
    onToggleRecord: () -> Unit = {},
    onTogglePlayback: () -> Unit = {},
    activeSlot: Int = 0,
    slotFrameCounts: List<Int> = listOf(0, 0, 0),
    isRandomPlayback: Boolean = false,
    onSelectSlot: (Int) -> Unit = {},
    onToggleRandomPlayback: () -> Unit = {},
    onClearSlot: () -> Unit = {},
    dummyRegenEnabled: Boolean = true,
    onToggleDummyRegen: (Boolean) -> Unit = {},
    onRefillMeters: () -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    val chipBg = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.84f)
    val elevBg = tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.86f)
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = SolarGold.copy(alpha = 0.14f),
            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.60f)),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_reset_button")
                .clickable(onClick = onResetTraining)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Reset training positions",
                    tint = SolarGold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "RESET",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = SolarGold
                )
            }
        }
        Surface(
            color = EmeraldGuard.copy(alpha = 0.14f),
            border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.60f)),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_refill_meter_button")
                .clickable(onClick = onRefillMeters)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(
                    text = "MAX METER",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = EmeraldGuard,
                    maxLines = 1
                )
            }
        }
        Surface(
            color = if (dummyRegenEnabled) AetherCyan.copy(alpha = 0.18f) else chipBg,
            border = BorderStroke(0.5.dp, if (dummyRegenEnabled) AetherCyan.copy(alpha = 0.72f) else tokens.outline.copy(alpha = 0.48f)),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_regen_toggle_button")
                .clickable { onToggleDummyRegen(!dummyRegenEnabled) }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(
                    text = if (dummyRegenEnabled) "REGEN ON" else "REGEN OFF",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (dummyRegenEnabled) tokens.accentPrimary else tokens.textSecondary,
                    maxLines = 1
                )
            }
        }
        Surface(
            color = AetherCyan.copy(alpha = 0.14f),
            border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.56f)),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_frames_button")
                .clickable(onClick = onOpenFrameData)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = "Open frame data sheet",
                    tint = AetherCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "FRAMES",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = AetherCyan
                )
            }
        }
        // 3-slot recording selector chips (1 / 2 / 3)
        repeat(3) { slotIdx ->
            val selected = slotIdx == activeSlot
            val filled = (slotFrameCounts.getOrNull(slotIdx) ?: 0) > 0
            val cd = if (filled) {
                stringResource(R.string.training_slot_filled_cd, slotIdx + 1)
            } else {
                stringResource(R.string.training_slot_cd, slotIdx + 1)
            }
            Surface(
                color = if (selected) SolarGold.copy(alpha = 0.24f) else elevBg,
                border = BorderStroke(
                    width = if (selected) 0.75.dp else 0.5.dp,
                    color = when {
                        selected -> SolarGold.copy(alpha = 0.80f)
                        filled -> AetherCyan.copy(alpha = 0.55f)
                        else -> tokens.outline.copy(alpha = 0.48f)
                    }
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .semantics { contentDescription = cd }
                    .testTag("training_slot_${slotIdx + 1}_button")
                    .clickable { onSelectSlot(slotIdx) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.training_slot_label, slotIdx + 1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (selected) SolarGold else if (filled) tokens.textPrimary else tokens.textSecondary
                    )
                    if (filled) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (selected) SolarGold else AetherCyan)
                        )
                    }
                }
            }
        }
        val isRecording = recorderMode == TrainingRecorderMode.RECORDING
        val isPlaying = recorderMode == TrainingRecorderMode.PLAYING
        val hasAnySlot = slotFrameCounts.any { it > 0 } || recordedFrames > 0
        val canPlay = recordedFrames > 0 || isPlaying
        val recPulseAlpha = if (isRecording) {
            val transition = rememberInfiniteTransition(label = "training_rec_pulse")
            val animated by transition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
                label = "training_rec_alpha"
            )
            animated
        } else {
            1f
        }
        Surface(
            color = if (isRecording) CrimsonStrike.copy(alpha = 0.30f) else elevBg,
            border = BorderStroke(
                width = if (isRecording) 1.5.dp else 1.dp,
                color = if (isRecording) CrimsonStrike.copy(alpha = recPulseAlpha) else CrimsonStrike.copy(alpha = 0.65f)
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_rec_button")
                .clickable(onClick = onToggleRecord)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    contentDescription = stringResource(R.string.training_rec_cd),
                    tint = CrimsonStrike,
                    modifier = Modifier
                        .size(14.dp)
                        .alpha(recPulseAlpha)
                )
                Text(
                    text = if (isRecording) {
                        stringResource(R.string.training_rec_active, recordElapsedFrames / 60f)
                    } else {
                        stringResource(R.string.training_rec)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (isRecording) tokens.textPrimary else CrimsonStrike,
                    maxLines = 1
                )
            }
        }
        Surface(
            color = when {
                isPlaying -> AetherCyan.copy(alpha = 0.28f)
                canPlay -> AetherCyan.copy(alpha = 0.14f)
                else -> elevBg.copy(alpha = 0.72f)
            },
            border = BorderStroke(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = when {
                    isPlaying -> AetherCyan
                    canPlay -> AetherCyan.copy(alpha = 0.68f)
                    else -> tokens.outline
                }
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_play_button")
                .clickable(enabled = canPlay, onClick = onTogglePlayback)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.training_play_cd),
                    tint = if (canPlay) tokens.accentPrimary else tokens.textSecondary.copy(alpha = 0.55f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(if (isPlaying) R.string.training_play_active else R.string.training_play),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = when {
                        isPlaying -> tokens.textPrimary
                        canPlay -> tokens.accentPrimary
                        else -> tokens.textSecondary.copy(alpha = 0.55f)
                    },
                    maxLines = 1
                )
            }
        }
        Surface(
            color = when {
                isRandomPlayback -> EmeraldGuard.copy(alpha = 0.28f)
                hasAnySlot -> elevBg
                else -> elevBg.copy(alpha = 0.68f)
            },
            border = BorderStroke(
                width = if (isRandomPlayback) 1.5.dp else 1.dp,
                color = when {
                    isRandomPlayback -> EmeraldGuard
                    hasAnySlot -> EmeraldGuard.copy(alpha = 0.6f)
                    else -> tokens.outline
                }
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_rnd_button")
                .clickable(enabled = hasAnySlot || isRandomPlayback, onClick = onToggleRandomPlayback)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = stringResource(R.string.training_rnd_cd),
                    tint = when {
                        isRandomPlayback -> tokens.textPrimary
                        hasAnySlot -> EmeraldGuard
                        else -> tokens.textSecondary.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(if (isRandomPlayback) R.string.training_rnd_active else R.string.training_rnd),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = when {
                        isRandomPlayback -> tokens.textPrimary
                        hasAnySlot -> EmeraldGuard
                        else -> tokens.textSecondary.copy(alpha = 0.55f)
                    },
                    maxLines = 1
                )
            }
        }
        if (recordedFrames > 0 || isRecording) {
            val totalCap = if (isRecording) 300f else recordedFrames.coerceAtLeast(1).toFloat()
            val progressFrac = (recordElapsedFrames / totalCap).coerceIn(0f, 1f)
            val secs = (if (isRecording) recordElapsedFrames else recordedFrames) / 60f
            Surface(
                color = chipBg,
                border = BorderStroke(0.5.dp, if (isRecording) CrimsonStrike.copy(alpha = 0.62f) else AetherCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("training_recorder_timeline")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format("%.1fs", secs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (isRecording) CrimsonStrike else AetherCyan
                    )
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.outline.copy(alpha = 0.32f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(if (isRecording || isPlaying) progressFrac else 1f)
                                .background(if (isRecording) CrimsonStrike else AetherCyan)
                        )
                    }
                }
            }
            Surface(
                color = elevBg,
                border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("training_clear_slot_button")
                    .clickable(onClick = onClearSlot)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = "CLR",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = CrimsonStrike
                    )
                }
            }
        }
        Surface(
            color = chipBg,
            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.48f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val advText = if (lastFrameAdvantage >= 0) "+${lastFrameAdvantage}f" else "${lastFrameAdvantage}f"
                val advColor = when {
                    lastFrameAdvantage > 0 -> EmeraldGuard
                    lastFrameAdvantage < 0 -> CrimsonStrike
                    else -> tokens.textSecondary
                }
                Text(
                    text = "ADV: $advText",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = advColor
                )
                Text(
                    text = "DMG: ${lastHitDamage.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarGold
                )
                if (comboDamage > 0f) {
                    Text(
                        text = "COMBO: ${comboDamage.toInt()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AetherCyan
                    )
                }
            }
        }
        Surface(
            color = if (showHitboxes) EmeraldGuard.copy(alpha = 0.20f) else elevBg,
            border = BorderStroke(0.5.dp, if (showHitboxes) EmeraldGuard.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("training_hitboxes_toggle")
                .clickable { onToggleHitboxes(!showHitboxes) }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Text(
                    text = if (showHitboxes) "BOXES: ON" else "BOXES: OFF",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (showHitboxes) EmeraldGuard else tokens.textSecondary
                )
            }
        }
        TrainingDummyPreset.entries.forEach { preset ->
            val selected = preset == activePreset
            Surface(
                color = if (selected) AetherCyan.copy(alpha = 0.20f) else elevBg,
                border = BorderStroke(0.5.dp, if (selected) AetherCyan.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.48f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("training_preset_${preset.name.lowercase()}")
                    .clickable { onPresetChange(preset) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) tokens.accentPrimary else tokens.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun TrainingInputHistoryTape(
    entries: List<InputHistoryEntry>,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) return
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.76f),
        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.48f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "INPUTS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary
            )
            entries.take(6).forEach { entry ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = tokens.elevated,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = entry.tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = "${entry.label} (+${entry.frameDelta}f)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun TrainingComboTrialCard(
    trialState: ComboTrialState,
    onCycleTrial: () -> Unit,
    modifier: Modifier = Modifier,
    clearedTrialIds: Set<String> = emptySet(),
    onOpenBrowser: (() -> Unit)? = null
) {
    val tokens = LocalThemeTokens.current
    val justCleared = trialState.justClearedFrames > 0
    val previouslyMastered = trialState.trial.id in clearedTrialIds
    val borderCol = if (justCleared || previouslyMastered) EmeraldGuard else SolarGold.copy(alpha = 0.75f)
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.82f),
        border = BorderStroke(0.5.dp, borderCol.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TRIAL ${trialState.trialIndex + 1}/${trialState.totalTrials}: ${trialState.trial.title.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (justCleared) EmeraldGuard else SolarGold
                    )
                    if (justCleared) {
                        Text(
                            text = "CLEARED!",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = EmeraldGuard
                        )
                    } else if (previouslyMastered) {
                        Text(
                            text = if (trialState.clearedCount > 0) "MASTERED ×${trialState.clearedCount}" else "MASTERED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldGuard
                        )
                    } else if (trialState.clearedCount > 0) {
                        Text(
                            text = "×${trialState.clearedCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherCyan
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    trialState.trial.stepLabels.forEachIndexed { idx, stepLabel ->
                        val done = idx < trialState.completedSteps || justCleared
                        val current = idx == trialState.completedSteps && !justCleared
                        Surface(
                            color = when {
                                done -> EmeraldGuard.copy(alpha = 0.25f)
                                current -> AetherCyan.copy(alpha = 0.22f)
                                else -> tokens.elevated
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    done -> EmeraldGuard
                                    current -> AetherCyan
                                    else -> tokens.outline
                                }
                            ),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stepLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = when {
                                    done -> EmeraldGuard
                                    current -> tokens.textPrimary
                                    else -> tokens.textSecondary
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (onOpenBrowser != null) {
                Surface(
                    color = tokens.elevated,
                    border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .size(width = 48.dp, height = 48.dp)
                        .testTag("trial_open_browser_button")
                        .clickable(onClick = onOpenBrowser)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "LIST",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = SolarGold
                        )
                    }
                }
            }
            IconButton(
                onClick = onCycleTrial,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("trial_cycle_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = "Next combo trial",
                    tint = AetherCyan
                )
            }
        }
    }
}

@Composable
fun FrameDataSideSheet(
    fighter: FighterSpec,
    opponentFighter: FighterSpec? = null,
    onClose: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    var showOpponent by remember(fighter.id, opponentFighter?.id) { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("ALL") }
    val activeFighter = if (showOpponent && opponentFighter != null) opponentFighter else fighter

    Surface(
        color = tokens.surface.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.50f)),
        shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.56f)
            .widthIn(min = 310.dp, max = 430.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeFighter.name.uppercase()} MOVE LIST & FRAMES",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = SolarGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.frame_data_first_active_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("frame_data_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close frame data", tint = tokens.textPrimary)
                }
            }
            val trainingBannerRes = remember { BundledArtCatalog.trainingLabBannerRes() }
            val previewPainter = if (LocalInspectionMode.current) painterResource(id = trainingBannerRes) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp)
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("frame_data_training_banner")
            ) {
                AsyncImage(
                    model = trainingBannerRes,
                    contentDescription = "Training Lab frame data banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to tokens.background.copy(alpha = 0.88f),
                                0.55f to tokens.background.copy(alpha = 0.35f),
                                1.0f to tokens.background.copy(alpha = 0.84f)
                            )
                        )
                )
                Text(
                    text = "TRAINING LAB • ${activeFighter.style.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp
                    ),
                    color = AetherCyan,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            val summaryEntries = remember(activeFighter.id) { CombatFrameDataCatalog.entriesFor(activeFighter) }
            val fastestMove = remember(summaryEntries) {
                summaryEntries.filter { it.action.startupFrames > 0 }.minByOrNull { it.action.startupFrames }
            }
            val safeCount = remember(summaryEntries) { summaryEntries.count { (it.onBlockAdvantage ?: -99) >= -2 } }
            val plusCount = remember(summaryEntries) { summaryEntries.count { (it.onBlockAdvantage ?: -99) > 0 } }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState())
                    .testTag("frame_data_quick_summary_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fastestMove?.let { m ->
                    Surface(
                        color = AetherCyan.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "FASTEST: ${m.title} (${m.action.startupFrames}f)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = AetherCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    color = EmeraldGuard.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "SAFE: $safeCount MOVES",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = EmeraldGuard,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = SolarGold.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "PLUS: $plusCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = SolarGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (opponentFighter != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        false to "P1: ${fighter.name.uppercase()}",
                        true to "P2: ${opponentFighter.name.uppercase()}"
                    ).forEach { (isP2, label) ->
                        val active = showOpponent == isP2
                        val accent = if (isP2) CrimsonStrike else AetherCyan
                        Surface(
                            color = if (active) accent.copy(alpha = 0.22f) else tokens.elevated,
                            border = BorderStroke(1.dp, if (active) accent else tokens.outline),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(if (isP2) "frame_data_toggle_p2" else "frame_data_toggle_p1")
                                .clickable { showOpponent = isP2 }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) accent else tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ALL", "NORMALS", "SPECIALS", "DEFENSE").forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        color = if (active) SolarGold.copy(alpha = 0.20f) else tokens.elevated,
                        border = BorderStroke(1.dp, if (active) SolarGold else tokens.outline),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("frame_data_cat_${cat.lowercase()}")
                            .clickable { selectedCategory = cat }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) SolarGold else tokens.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allEntries = remember(activeFighter.id) { CombatFrameDataCatalog.entriesFor(activeFighter) }
                val entries = remember(allEntries, selectedCategory) {
                    when (selectedCategory) {
                        "NORMALS" -> allEntries.filter {
                            it.action in setOf(
                                com.example.model.ActionType.LIGHT_1,
                                com.example.model.ActionType.LIGHT_2,
                                com.example.model.ActionType.LIGHT_3,
                                com.example.model.ActionType.LOW_SWEEP,
                                com.example.model.ActionType.HEAVY,
                                com.example.model.ActionType.ANTI_AIR_LAUNCHER,
                                com.example.model.ActionType.AIR_LIGHT,
                                com.example.model.ActionType.AIR_HEAVY
                            )
                        }
                        "SPECIALS" -> allEntries.filter {
                            it.action in setOf(
                                com.example.model.ActionType.SPECIAL,
                                com.example.model.ActionType.EX_SPECIAL,
                                com.example.model.ActionType.AIR_SPECIAL,
                                com.example.model.ActionType.ULTIMATE,
                                com.example.model.ActionType.GRAB
                            )
                        }
                        "DEFENSE" -> allEntries.filter {
                            it.action in setOf(
                                com.example.model.ActionType.DODGE,
                                com.example.model.ActionType.SIDESTEP,
                                com.example.model.ActionType.AETHER_BURST,
                                com.example.model.ActionType.GUARD_BREAK
                            )
                        }
                        else -> allEntries
                    }
                }
                entries.forEach { entry ->
                    Surface(
                        color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.82f),
                        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.48f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "${entry.damageText} • ${entry.action.staminaCost.toInt()} STM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGuard,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            val startup = entry.action.startupFrames
                            val active = entry.action.activeFrames
                            val recovery = entry.action.recoveryFrames
                            val total = entry.action.totalFrames
                            if (total > 0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(tokens.outline.copy(alpha = 0.30f)),
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    if (startup > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(startup.toFloat())
                                                .fillMaxHeight()
                                                .background(SolarGold)
                                        )
                                    }
                                    if (active > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(active.toFloat())
                                                .fillMaxHeight()
                                                .background(CrimsonStrike)
                                        )
                                    }
                                    if (recovery > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(recovery.toFloat())
                                                .fillMaxHeight()
                                                .background(AetherCyan.copy(alpha = 0.65f))
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = "Startup: ${startup}f  •  Active: ${active}f  •  Recovery: ${recovery}f  (Total ${total}f)",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentPrimary
                            )
                            val hitColor = when {
                                entry.onHitText.contains("KD") || (entry.onHitAdvantage ?: 0) > 0 -> EmeraldGuard
                                (entry.onHitAdvantage ?: 0) < 0 -> CrimsonStrike
                                else -> tokens.textSecondary
                            }
                            val blockColor = when {
                                entry.onBlockText == "UNBLK" -> SolarGold
                                (entry.onBlockAdvantage ?: 0) > 0 -> EmeraldGuard
                                (entry.onBlockAdvantage ?: 0) < 0 -> CrimsonStrike
                                else -> tokens.textSecondary
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 3.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FrameTagChip(
                                    label = stringResource(R.string.frame_data_hit_label, entry.onHitText),
                                    accent = hitColor
                                )
                                FrameTagChip(
                                    label = stringResource(R.string.frame_data_blk_label, entry.onBlockText),
                                    accent = blockColor
                                )
                                entry.cancelTags.forEach { tag ->
                                    FrameTagChip(label = tag, accent = tokens.accentPrimary)
                                }
                            }
                            Text(
                                text = entry.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameTagChip(
    label: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun TrainingFrameMeterBar(
    frameMeter: com.example.model.FrameMeterState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.86f),
        border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.testTag("training_frame_meter_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FRAME METER • ${frameMeter.lastStartup}S/${frameMeter.lastActive}A/${frameMeter.lastRecovery}R",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = tokens.accentPrimary,
                    maxLines = 1
                )
                val adv = frameMeter.lastAdvantage
                val advText = if (adv > 0) "+${adv}F" else "${adv}F"
                val advColor = when {
                    adv > 0 -> EmeraldGuard
                    adv < 0 -> CrimsonStrike
                    else -> tokens.textSecondary
                }
                Text(
                    text = "ADV $advText",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Black
                    ),
                    color = advColor,
                    maxLines = 1
                )
            }
            FrameMeterStripRow(label = "P1", frames = frameMeter.p1Frames)
            FrameMeterStripRow(label = "P2", frames = frameMeter.p2Frames)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    com.example.model.FrameBarKind.STARTUP,
                    com.example.model.FrameBarKind.ACTIVE,
                    com.example.model.FrameBarKind.RECOVERY,
                    com.example.model.FrameBarKind.HITSTUN,
                    com.example.model.FrameBarKind.BLOCKSTUN,
                    com.example.model.FrameBarKind.INVULN
                ).forEach { kind ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(kind.colorHex), RoundedCornerShape(1.dp))
                        )
                        Text(
                            text = kind.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameMeterStripRow(
    label: String,
    frames: List<com.example.model.FrameBarKind>
) {
    val tokens = LocalThemeTokens.current
    val totalSlots = 48
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = tokens.textSecondary
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            val padCount = (totalSlots - frames.size).coerceAtLeast(0)
            for (i in 0 until padCount) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (tokens.isLight) tokens.outline.copy(alpha = 0.28f)
                            else Color(com.example.model.FrameBarKind.NEUTRAL.colorHex)
                        )
                )
            }
            for (kind in frames.takeLast(totalSlots)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(kind.colorHex))
                )
            }
        }
    }
}

