package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AltPaletteCatalog
import com.example.model.AltPaletteSpec
import com.example.model.ArcadeEpilogueSpec
import com.example.model.DailyBountyCatalog
import com.example.model.DailyBountyProgressState
import com.example.model.PhotoCameraPreset
import com.example.model.PhotoColorFilter
import com.example.model.PhotoModeState
import com.example.model.RageArtCutInState
import com.example.model.TrialTimingFeedback
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.LocalThemeTokens

/**
 * Letterboxed dramatic splash overlay shown during an Ultimate Rage Art camera cut-in.
 */
@Composable
fun RageArtCutInOverlay(
    state: RageArtCutInState,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.active,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top & bottom cinema letterbox bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.16f)
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.88f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.16f)
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.88f))
            )
            // Dramatic angled hero splash banner
            Surface(
                color = Color(0xFF0A0E17).copy(alpha = 0.88f),
                border = BorderStroke(2.dp, CrimsonStrike),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(if (state.casterIsP1) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 360.dp)
                    .testTag("rage_art_cutin_banner")
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(CrimsonStrike.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "RAGE ART · ${state.fighterName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        ),
                        color = Color(0xFFFACC15)
                    )
                    Text(
                        text = state.moveTitle.uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Compact live beat-window timing badge for Combo Trials in Training Lab.
 */
@Composable
fun TrialTimingBarBadge(
    feedback: TrialTimingFeedback?,
    modifier: Modifier = Modifier
) {
    if (feedback == null) return
    val accent = Color(feedback.grade.colorHex)
    val deltaLabel = when {
        feedback.deltaFrames == 0 -> "0F"
        feedback.deltaFrames > 0 -> "+${feedback.deltaFrames}F"
        else -> "${feedback.deltaFrames}F"
    }
    val tokens = LocalThemeTokens.current
    val markerPos = ((feedback.deltaFrames + 6).coerceIn(0, 12)) / 12f
    Surface(
        color = tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.2.dp, accent),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.testTag("trial_timing_bar_badge")
    ) {
        Column(
            modifier = Modifier
                .width(176.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = feedback.grade.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = accent
                )
                Text(
                    text = deltaLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tokens.outline.copy(alpha = 0.35f))
            ) {
                // Center sweet-spot window
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.28f)
                        .fillMaxHeight()
                        .align(Alignment.Center)
                        .background(Color(0xFFFACC15).copy(alpha = 0.45f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(markerPos.coerceIn(0.08f, 1f))
                        .fillMaxHeight()
                        .background(accent.copy(alpha = 0.65f))
                )
            }
        }
    }
}

/**
 * Full-screen interactive Photo Mode overlay with free drag-orbit, pinch-zoom, angle presets, and color filters.
 */
@Composable
fun PhotoModeOverlay(
    state: PhotoModeState,
    onUpdate: (PhotoModeState) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.enabled) return
    val filterOverlayColor = when (state.filter) {
        PhotoColorFilter.RAW -> Color.Transparent
        PhotoColorFilter.NOIR -> Color(0xFF0A0A0C).copy(alpha = 0.36f)
        PhotoColorFilter.CYBER_NEON -> Color(0xFF06B6D4).copy(alpha = 0.18f)
        PhotoColorFilter.WARM_FILM -> Color(0xFFF97316).copy(alpha = 0.16f)
        PhotoColorFilter.COMIC_INK -> Color(0xFFA855F7).copy(alpha = 0.14f)
    }
    val tokens = LocalThemeTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(filterOverlayColor)
            .pointerInput(state) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val next = state
                        .orbitBy(deltaYaw = -pan.x * 0.18f, deltaPitch = pan.y * 0.12f)
                        .zoomBy(zoom)
                    onUpdate(next)
                }
            }
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = tokens.surface.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "PHOTO MODE · DRAG TO ORBIT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                }
            }
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .background(tokens.surface.copy(alpha = 0.84f), CircleShape)
                    .testTag("photo_mode_exit_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Exit Photo Mode", tint = tokens.textPrimary)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PhotoCameraPreset.entries) { preset ->
                    val selected = state.preset == preset
                    Surface(
                        color = if (selected) tokens.accentPrimary.copy(alpha = 0.25f) else tokens.surface.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable { onUpdate(state.applyPreset(preset)) }
                            .testTag("photo_preset_${preset.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) tokens.accentPrimary else tokens.textPrimary
                            )
                        }
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PhotoColorFilter.entries) { filter ->
                    val selected = state.filter == filter
                    Surface(
                        color = if (selected) Color(0xFFFACC15).copy(alpha = 0.25f) else tokens.surface.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, if (selected) Color(0xFFFACC15) else tokens.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable { onUpdate(state.copy(filter = filter)) }
                            .testTag("photo_filter_${filter.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color(0xFFFACC15) else tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Multi-panel illustrated Arcade Ending Epilogue modal deck.
 */
@Composable
fun ArcadeEpilogueDialog(
    epilogue: ArcadeEpilogueSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    var index by remember(epilogue.fighterId) { mutableIntStateOf(0) }
    val chapter = epilogue.chapters.getOrNull(index) ?: epilogue.chapters.first()
    val accent = Color(chapter.accentHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = if (tokens.isLight) 0.70f else 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.surface,
            border = BorderStroke(1.5.dp, accent),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 560.dp)
                .testTag("arcade_epilogue_dialog")
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ARCADE EPILOGUE · ${epilogue.codexCode}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Text(
                            text = epilogue.endingTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = tokens.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("epilogue_close_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close epilogue", tint = tokens.textPrimary)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.22f), tokens.elevated)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = chapter.chapterTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent
                        )
                        Text(
                            text = chapter.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        epilogue.chapters.indices.forEach { dot ->
                            Box(
                                modifier = Modifier
                                    .size(if (dot == index) 10.dp else 7.dp)
                                    .background(if (dot == index) accent else tokens.outline.copy(alpha = 0.45f), CircleShape)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (index > 0) {
                            OutlinedButton(onClick = { index-- }) {
                                Text("PREV")
                            }
                        }
                        if (index < epilogue.chapters.lastIndex) {
                            Button(
                                onClick = { index++ },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                modifier = Modifier.testTag("epilogue_next_button")
                            ) {
                                Text("NEXT", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                modifier = Modifier.testTag("epilogue_done_button")
                            ) {
                                Text("CLAIM CODEX", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Daily Bounties + 6-tier Seasonal Reward Track card displayed in Career Hub.
 */
@Composable
fun DailyBountiesSeasonCard(
    todayDateKey: String,
    state: DailyBountyProgressState,
    onClaimBounty: (String) -> Unit,
    onClaimSeasonTier: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val synced = state.resetIfNewDay(todayDateKey)
    val bounties = remember(todayDateKey) { DailyBountyCatalog.bountiesForDate(todayDateKey) }
    val nextTier = DailyBountyCatalog.seasonTiers.firstOrNull { synced.seasonXp < it.xpRequired }
    val xpDenom = (nextTier?.xpRequired ?: DailyBountyCatalog.MAX_SEASON_XP).coerceAtLeast(1)
    val xpProgress = (synced.seasonXp.toFloat() / xpDenom.toFloat()).coerceIn(0f, 1f)

    Surface(
        color = tokens.surface,
        border = BorderStroke(1.dp, Color(0xFFFACC15).copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_bounties_season_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(18.dp))
                    Text(
                        text = "SEASON TRACK · TIER ${synced.currentSeasonTier}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.textPrimary
                    )
                }
                Text(
                    text = "${synced.seasonXp} XP",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFACC15)
                )
            }
            LinearProgressIndicator(
                progress = { xpProgress },
                color = Color(0xFFFACC15),
                trackColor = tokens.outline.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DailyBountyCatalog.seasonTiers) { tier ->
                    val unlocked = synced.seasonXp >= tier.xpRequired
                    val claimed = tier.tier in synced.claimedSeasonTiers
                    Surface(
                        color = if (claimed) Color(0xFF4ADE80).copy(alpha = 0.16f) else tokens.elevated,
                        border = BorderStroke(1.dp, if (unlocked) Color(0xFFFACC15) else tokens.outline.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable(enabled = unlocked && !claimed) { onClaimSeasonTier(tier.tier) }
                            .testTag("season_tier_${tier.tier}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("T${tier.tier}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = if (unlocked) Color(0xFFFACC15) else tokens.textSecondary)
                            Text(
                                text = if (claimed) "CLAIMED" else if (unlocked) "CLAIM" else "${tier.xpRequired} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (claimed) Color(0xFF4ADE80) else tokens.textPrimary
                            )
                        }
                    }
                }
            }
            bounties.forEach { spec ->
                val cur = synced.progressFor(spec.id)
                val claimable = synced.canClaim(spec)
                val claimed = synced.isClaimed(spec.id)
                Surface(
                    color = tokens.elevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                            Text(
                                "${spec.subtitle} ($cur/${spec.target}) · +${spec.xpReward} XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        when {
                            claimed -> Icon(Icons.Filled.Check, contentDescription = "Claimed", tint = Color(0xFF4ADE80))
                            claimable -> Button(
                                onClick = { onClaimBounty(spec.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color.Black),
                                modifier = Modifier.testTag("claim_bounty_${spec.id}")
                            ) {
                                Text("CLAIM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            else -> Text(
                                "$cur/${spec.target}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.accentPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Mastery-gated alternate shader palette swatch strip for Character Select.
 */
@Composable
fun AltPalettePickerRow(
    fighterMasteryLevel: Int,
    selectedPaletteId: String,
    enforceLocks: Boolean,
    onSelectPalette: (AltPaletteSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(14.dp))
            Text(
                text = "PALETTE (MASTERY LV.$fighterMasteryLevel)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.textSecondary
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AltPaletteCatalog.palettes) { pal ->
                val unlocked = AltPaletteCatalog.isUnlocked(pal, fighterMasteryLevel, enforceLocks)
                val selected = pal.id == selectedPaletteId
                Surface(
                    color = if (selected) Color(pal.previewPrimaryHex).copy(alpha = 0.25f) else tokens.elevated,
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) Color(pal.previewPrimaryHex) else tokens.outline.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clickable(enabled = unlocked) { onSelectPalette(pal) }
                        .testTag("alt_palette_${pal.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(Color(pal.previewPrimaryHex), CircleShape)
                        )
                        Text(
                            text = if (unlocked) pal.label else "Lv.${pal.requiredMasteryLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (unlocked) tokens.textPrimary else tokens.textSecondary
                        )
                        if (!unlocked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = tokens.textSecondary, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
    }
}
