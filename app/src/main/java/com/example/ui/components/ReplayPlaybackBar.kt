package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReplayPlaybackBar(
    isPaused: Boolean,
    speed: Float,
    currentFrame: Int,
    totalFrames: Int,
    roundCount: Int,
    showHitboxes: Boolean,
    onTogglePause: () -> Unit,
    onStepFrame: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onJumpRound: (Int) -> Unit,
    onToggleHitboxes: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    bookmarkFrames: List<Int> = emptyList(),
    onToggleBookmark: () -> Unit = {},
    onJumpBookmark: (Int) -> Unit = {},
    highlightReelActive: Boolean = false,
    onToggleHighlightReel: () -> Unit = {},
    onJumpNextBookmark: () -> Unit = {}
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.94f),
        border = BorderStroke(AetherDimens.StrokeThin, AetherCyan.copy(alpha = 0.65f)),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AetherDimens.Space12, vertical = AetherDimens.Space8)
            .testTag("replay_playback_bar")
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = AetherDimens.Space10, vertical = AetherDimens.Space6),
            horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReplayChipButton(
                label = if (isPaused) stringResource(R.string.replay_play) else stringResource(R.string.replay_pause),
                accent = AetherCyan,
                active = true,
                tag = "replay_toggle_pause_button",
                leadingIcon = {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = null,
                        tint = AetherCyan,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = onTogglePause
            )
            ReplayChipButton(
                label = stringResource(R.string.replay_step),
                accent = SolarGold,
                active = isPaused,
                tag = "replay_step_button",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = null,
                        tint = if (isPaused) SolarGold else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = onStepFrame
            )
            listOf(0.5f to "0.5x", 1f to "1x", 2f to "2x").forEach { (spd, lbl) ->
                ReplayChipButton(
                    label = stringResource(R.string.replay_speed_label, lbl),
                    accent = AetherCyan,
                    active = speed == spd,
                    tag = "replay_speed_${lbl}",
                    onClick = { onSelectSpeed(spd) }
                )
            }
            for (r in 0 until roundCount.coerceAtLeast(1)) {
                ReplayChipButton(
                    label = stringResource(R.string.replay_round_jump, r + 1),
                    accent = EmeraldGuard,
                    active = false,
                    tag = "replay_jump_round_$r",
                    onClick = { onJumpRound(r) }
                )
            }
            ReplayChipButton(
                label = stringResource(R.string.replay_hitboxes),
                accent = SolarGold,
                active = showHitboxes,
                tag = "replay_toggle_hitboxes_button",
                onClick = onToggleHitboxes
            )
            val isNearBookmark = bookmarkFrames.any { kotlin.math.abs(it - currentFrame) <= 15 }
            ReplayChipButton(
                label = if (isNearBookmark) "MARKED" else "BOOKMARK",
                accent = SolarGold,
                active = isNearBookmark,
                tag = "replay_toggle_bookmark_button",
                leadingIcon = {
                    Icon(
                        imageVector = if (isNearBookmark) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Toggle keyframe bookmark",
                        tint = if (isNearBookmark) SolarGold else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = onToggleBookmark
            )
            bookmarkFrames.forEachIndexed { idx, bmFrame ->
                ReplayChipButton(
                    label = "★${idx + 1}",
                    accent = SolarGold,
                    active = kotlin.math.abs(bmFrame - currentFrame) <= 15,
                    tag = "replay_jump_bookmark_$idx",
                    onClick = { onJumpBookmark(bmFrame) }
                )
            }
            if (bookmarkFrames.isNotEmpty()) {
                ReplayChipButton(
                    label = if (highlightReelActive) "REEL ON" else "REEL",
                    accent = EmeraldGuard,
                    active = highlightReelActive,
                    tag = "replay_highlight_reel_toggle",
                    onClick = onToggleHighlightReel
                )
                ReplayChipButton(
                    label = "NEXT ★",
                    accent = AetherCyan,
                    active = false,
                    tag = "replay_next_bookmark_button",
                    onClick = onJumpNextBookmark
                )
            }
            Text(
                text = stringResource(R.string.replay_frame_counter, currentFrame, totalFrames),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            ReplayChipButton(
                label = stringResource(R.string.replay_exit),
                accent = CrimsonStrike,
                active = true,
                tag = "replay_exit_button",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = CrimsonStrike,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = onExit
            )
        }
    }
}

@Composable
private fun ReplayChipButton(
    label: String,
    accent: Color,
    active: Boolean,
    tag: String,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.2f) else ObsidianElevated,
        border = BorderStroke(AetherDimens.StrokeThin, if (active) accent else ObsidianOutline),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
            .minimumInteractiveComponentSize()
            .menuFocusableCard(accent = accent, shape = MaterialTheme.shapes.small)
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) accent else TextSecondary,
                maxLines = 1
            )
        }
    }
}
