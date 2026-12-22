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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.example.model.CombatFrameDataCatalog
import com.example.model.ComboTrialState
import com.example.model.FighterSpec
import com.example.model.InputHistoryEntry
import com.example.model.TrainingDummyPreset
import com.example.model.TrainingRecorderMode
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
    onToggleRandomPlayback: () -> Unit = {}
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = SolarGold.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.8f)),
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
            color = AetherCyan.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.72f)),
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
                color = if (selected) SolarGold.copy(alpha = 0.24f) else ObsidianElevated.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = when {
                        selected -> SolarGold
                        filled -> AetherCyan.copy(alpha = 0.65f)
                        else -> ObsidianOutline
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
                        color = if (selected) SolarGold else if (filled) Color.White else TextSecondary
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
            color = if (isRecording) CrimsonStrike.copy(alpha = 0.30f) else ObsidianElevated.copy(alpha = 0.88f),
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
                    color = if (isRecording) Color.White else CrimsonStrike,
                    maxLines = 1
                )
            }
        }
        Surface(
            color = when {
                isPlaying -> AetherCyan.copy(alpha = 0.28f)
                canPlay -> AetherCyan.copy(alpha = 0.14f)
                else -> ObsidianElevated.copy(alpha = 0.60f)
            },
            border = BorderStroke(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = when {
                    isPlaying -> AetherCyan
                    canPlay -> AetherCyan.copy(alpha = 0.68f)
                    else -> ObsidianOutline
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
                    tint = if (canPlay) AetherCyan else TextSecondary.copy(alpha = 0.55f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(if (isPlaying) R.string.training_play_active else R.string.training_play),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = when {
                        isPlaying -> Color.White
                        canPlay -> AetherCyan
                        else -> TextSecondary.copy(alpha = 0.55f)
                    },
                    maxLines = 1
                )
            }
        }
        Surface(
            color = when {
                isRandomPlayback -> EmeraldGuard.copy(alpha = 0.28f)
                hasAnySlot -> ObsidianElevated.copy(alpha = 0.88f)
                else -> ObsidianElevated.copy(alpha = 0.55f)
            },
            border = BorderStroke(
                width = if (isRandomPlayback) 1.5.dp else 1.dp,
                color = when {
                    isRandomPlayback -> EmeraldGuard
                    hasAnySlot -> EmeraldGuard.copy(alpha = 0.6f)
                    else -> ObsidianOutline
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
                        isRandomPlayback -> Color.White
                        hasAnySlot -> EmeraldGuard
                        else -> TextSecondary.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(if (isRandomPlayback) R.string.training_rnd_active else R.string.training_rnd),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = when {
                        isRandomPlayback -> Color.White
                        hasAnySlot -> EmeraldGuard
                        else -> TextSecondary.copy(alpha = 0.55f)
                    },
                    maxLines = 1
                )
            }
        }
        Surface(
            color = ObsidianSurface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, ObsidianOutline),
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
                    else -> TextSecondary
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
            color = if (showHitboxes) EmeraldGuard.copy(alpha = 0.25f) else ObsidianElevated.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, if (showHitboxes) EmeraldGuard else ObsidianOutline),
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
                    color = if (showHitboxes) EmeraldGuard else TextSecondary
                )
            }
        }
        TrainingDummyPreset.entries.forEach { preset ->
            val selected = preset == activePreset
            Surface(
                color = if (selected) AetherCyan.copy(alpha = 0.25f) else ObsidianElevated.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, if (selected) AetherCyan else ObsidianOutline),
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
                        color = if (selected) AetherCyan else TextSecondary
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
    Surface(
        color = ObsidianSurface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, ObsidianOutline),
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
                color = AetherCyan
            )
            entries.take(6).forEach { entry ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ObsidianElevated,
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
                        color = Color.White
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
    clearedTrialIds: Set<String> = emptySet()
) {
    val justCleared = trialState.justClearedFrames > 0
    val previouslyMastered = trialState.trial.id in clearedTrialIds
    val borderCol = if (justCleared || previouslyMastered) EmeraldGuard else SolarGold.copy(alpha = 0.75f)
    Surface(
        color = ObsidianSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, borderCol),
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
                                else -> ObsidianElevated
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    done -> EmeraldGuard
                                    current -> AetherCyan
                                    else -> ObsidianOutline
                                }
                            ),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stepLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = when {
                                    done -> EmeraldGuard
                                    current -> Color.White
                                    else -> TextSecondary
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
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
    onClose: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.5.dp, SolarGold.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.54f)
            .widthIn(min = 310.dp, max = 420.dp)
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
                        text = "${fighter.name.uppercase()} FRAME DATA",
                        style = MaterialTheme.typography.titleLarge,
                        color = SolarGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.frame_data_first_active_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("frame_data_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close frame data", tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val entries = remember(fighter.id) { CombatFrameDataCatalog.entriesFor(fighter) }
                entries.forEach { entry ->
                    Surface(
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianOutline),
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
                                    color = Color.White,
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
                                        .background(ObsidianVoid),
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
                                color = AetherCyan
                            )
                            val hitColor = when {
                                entry.onHitText.contains("KD") || (entry.onHitAdvantage ?: 0) > 0 -> EmeraldGuard
                                (entry.onHitAdvantage ?: 0) < 0 -> CrimsonStrike
                                else -> TextSecondary
                            }
                            val blockColor = when {
                                entry.onBlockText == "UNBLK" -> SolarGold
                                (entry.onBlockAdvantage ?: 0) > 0 -> EmeraldGuard
                                (entry.onBlockAdvantage ?: 0) < 0 -> CrimsonStrike
                                else -> TextSecondary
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
                                    FrameTagChip(label = tag, accent = AetherCyan)
                                }
                            }
                            Text(
                                text = entry.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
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
