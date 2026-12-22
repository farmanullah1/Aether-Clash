package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.MatchReplayMetadata
import com.example.model.FighterCatalog
import com.example.model.StageCatalog
import com.example.ui.components.menuFocusableCard
import com.example.ui.components.shouldStackPanes
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReplayTheaterScreen(
    replays: List<MatchReplayMetadata>,
    onWatchReplay: (String) -> Unit,
    onDeleteReplay: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var selectedId by remember(replays) { mutableStateOf(replays.firstOrNull()?.id) }
    val selected = replays.firstOrNull { it.id == selectedId } ?: replays.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("replay_theater_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AetherDimens.ScreenHorizontalPadding, vertical = AetherDimens.ScreenVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("replay_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back_cd),
                        tint = AetherCyan
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.replay_theater_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.replay_theater_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (replays.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AetherDimens.Space24),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = ObsidianSurface,
                        border = BorderStroke(AetherDimens.StrokeThin, ObsidianOutline),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .widthIn(max = AetherDimens.MaxFormWidth)
                            .testTag("replay_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(AetherDimens.Space24),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                tint = AetherCyan,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.replay_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.replay_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val stacked = shouldStackPanes(maxWidth.value, breakpointDp = 700f)
                    if (stacked) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                        ) {
                            items(replays, key = { it.id }) { item ->
                                ReplayRowCard(
                                    metadata = item,
                                    selected = item.id == selected?.id,
                                    showInlineActions = true,
                                    onSelect = { selectedId = item.id },
                                    onWatch = { onWatchReplay(item.id) },
                                    onDelete = { onDeleteReplay(item.id) }
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space16)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                            ) {
                                items(replays, key = { it.id }) { item ->
                                    ReplayRowCard(
                                        metadata = item,
                                        selected = item.id == selected?.id,
                                        showInlineActions = false,
                                        onSelect = { selectedId = item.id },
                                        onWatch = { onWatchReplay(item.id) },
                                        onDelete = { onDeleteReplay(item.id) }
                                    )
                                }
                            }
                            if (selected != null) {
                                ReplayDetailPane(
                                    metadata = selected,
                                    onWatch = { onWatchReplay(selected.id) },
                                    onDelete = { onDeleteReplay(selected.id) },
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .fillMaxHeight()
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
private fun ReplayRowCard(
    metadata: MatchReplayMetadata,
    selected: Boolean,
    showInlineActions: Boolean,
    onSelect: () -> Unit,
    onWatch: () -> Unit,
    onDelete: () -> Unit
) {
    val p1 = remember(metadata.p1FighterId) { FighterCatalog.byId(metadata.p1FighterId) }
    val p2 = remember(metadata.p2FighterId) { FighterCatalog.byId(metadata.p2FighterId) }
    val accent = if (metadata.p1Won) EmeraldGuard else CrimsonStrike

    Surface(
        color = if (selected) ObsidianElevated else ObsidianSurface,
        border = BorderStroke(
            if (selected) AetherDimens.StrokeMedium else AetherDimens.StrokeThin,
            if (selected) AetherCyan else ObsidianOutline
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .menuFocusableCard(accent = AetherCyan, shape = MaterialTheme.shapes.medium)
            .testTag("replay_item_${metadata.id}")
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier.padding(AetherDimens.CardPaddingCompact),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.replay_meta_format,
                        p1.name.uppercase(),
                        p2.name.uppercase(),
                        metadata.p1RoundsWon,
                        metadata.p2RoundsWon,
                        metadata.grade
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = metadata.mode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Text(
                text = stringResource(R.string.replay_frames_meta, metadata.totalFrames, StageCatalog.byId(metadata.stageId).name),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showInlineActions) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onWatch,
                        colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("replay_watch_inline_${metadata.id}")
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(text = stringResource(R.string.replay_watch_cta), modifier = Modifier.padding(start = 4.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.replay_delete_cd, metadata.id),
                            tint = CrimsonStrike
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayDetailPane(
    metadata: MatchReplayMetadata,
    onWatch: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p1 = remember(metadata.p1FighterId) { FighterCatalog.byId(metadata.p1FighterId) }
    val p2 = remember(metadata.p2FighterId) { FighterCatalog.byId(metadata.p2FighterId) }
    val stage = remember(metadata.stageId) { StageCatalog.byId(metadata.stageId) }

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(AetherDimens.StrokeThin, AetherCyan.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(AetherDimens.CardPaddingLarge),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space12)
        ) {
            Text(
                text = "${p1.name.uppercase()} VS ${p2.name.uppercase()}",
                style = MaterialTheme.typography.headlineSmall,
                color = AetherCyan
            )
            Text(
                text = "${stage.name} • ${metadata.mode.label} • ${metadata.difficulty.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = "SCORE ${metadata.p1RoundsWon} - ${metadata.p2RoundsWon} • GRADE ${metadata.grade}",
                style = MaterialTheme.typography.titleMedium,
                color = SolarGold
            )
            Text(
                text = stringResource(R.string.replay_frames_meta, metadata.totalFrames, "${metadata.roundStartFrames.size} ROUNDS"),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(AetherDimens.Space8))
            Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10)) {
                Button(
                    onClick = onWatch,
                    colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                        .testTag("replay_watch_button")
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.replay_watch_cta),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("replay_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.replay_delete_cd, metadata.id),
                        tint = CrimsonStrike
                    )
                }
            }
        }
    }
}
