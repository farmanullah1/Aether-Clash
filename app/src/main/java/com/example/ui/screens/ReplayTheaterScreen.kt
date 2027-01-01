package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import android.content.Intent
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.platform.LocalContext
import com.example.model.ReplayGradeFilter
import com.example.model.ReplayHighlightFormatter
import com.example.model.ReplaySortMode
import com.example.model.gradeRankScore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.engine.MatchReplayMetadata
import com.example.model.FighterCatalog
import com.example.model.GameMode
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
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import com.example.model.BackdropGradientStyle
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.TextSecondary

private enum class ReplayFilterChip(val label: String) {
    ALL("ALL"),
    FAVORITES("★ FAV"),
    TOURNAMENT("TOURNEY"),
    TOWER("TOWER"),
    ARCADE("ARCADE"),
    SURVIVAL("SURVIVAL"),
    VERSUS("VERSUS")
}

@Composable
fun ReplayTheaterScreen(
    replays: List<MatchReplayMetadata>,
    onWatchReplay: (String) -> Unit,
    onDeleteReplay: (String) -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    replayBookmarks: Map<String, List<Int>> = emptyMap(),
    onClearNonFavorites: () -> Unit = {},
    onFightGhost: (MatchReplayMetadata) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onBack() }
    var activeFilter by remember { mutableStateOf(ReplayFilterChip.ALL) }
    var gradeFilter by remember { mutableStateOf(ReplayGradeFilter.ALL) }
    var sortMode by remember { mutableStateOf(ReplaySortMode.NEWEST) }
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    val nonFavCount = remember(replays) { replays.count { !it.isFavorite } }

    val shareHighlight: (MatchReplayMetadata) -> Unit = { item ->
        val p1Name = FighterCatalog.byId(item.p1FighterId).name
        val p2Name = FighterCatalog.byId(item.p2FighterId).name
        val stageName = StageCatalog.byId(item.stageId).name
        val text = ReplayHighlightFormatter.buildShareText(
            p1Name = p1Name,
            p2Name = p2Name,
            stageName = stageName,
            modeLabel = item.mode.label,
            grade = item.grade,
            p1RoundsWon = item.p1RoundsWon,
            p2RoundsWon = item.p2RoundsWon,
            durationSeconds = (item.totalFrames / 60).coerceAtLeast(1),
            bookmarkCount = replayBookmarks[item.id]?.size ?: 0
        )
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Share Replay Highlight"))
        }
    }

    val filteredReplays = remember(replays, activeFilter, gradeFilter, sortMode, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val matched = replays.filter { item ->
            val matchesFilter = when (activeFilter) {
                ReplayFilterChip.ALL -> true
                ReplayFilterChip.FAVORITES -> item.isFavorite
                ReplayFilterChip.TOURNAMENT -> item.mode == GameMode.TOURNAMENT
                ReplayFilterChip.TOWER -> item.mode == GameMode.CHALLENGE_TOWER
                ReplayFilterChip.ARCADE -> item.mode == GameMode.ARCADE
                ReplayFilterChip.SURVIVAL -> item.mode == GameMode.SURVIVAL
                ReplayFilterChip.VERSUS -> item.mode == GameMode.VERSUS
            }
            if (!matchesFilter) return@filter false
            val rank = gradeRankScore(item.grade)
            val matchesGrade = when (gradeFilter) {
                ReplayGradeFilter.ALL -> true
                ReplayGradeFilter.S -> rank >= 4
                ReplayGradeFilter.A_PLUS -> rank >= 3
                ReplayGradeFilter.B_PLUS -> rank >= 2
            }
            if (!matchesGrade) return@filter false
            if (q.isEmpty()) return@filter true
            val p1Name = FighterCatalog.byId(item.p1FighterId).name.lowercase()
            val p2Name = FighterCatalog.byId(item.p2FighterId).name.lowercase()
            val stageName = StageCatalog.byId(item.stageId).name.lowercase()
            p1Name.contains(q) || p2Name.contains(q) || stageName.contains(q) || item.grade.lowercase().contains(q)
        }
        when (sortMode) {
            ReplaySortMode.NEWEST -> matched.sortedByDescending { it.timestampMillis }
            ReplaySortMode.GRADE -> matched.sortedWith(compareByDescending<MatchReplayMetadata> { gradeRankScore(it.grade) }.thenByDescending { it.timestampMillis })
            ReplaySortMode.LONGEST -> matched.sortedWith(compareByDescending<MatchReplayMetadata> { it.totalFrames }.thenByDescending { it.timestampMillis })
        }
    }

    var selectedId by remember(filteredReplays) { mutableStateOf(filteredReplays.firstOrNull()?.id) }
    val selected = filteredReplays.firstOrNull { it.id == selectedId } ?: filteredReplays.firstOrNull()

    val archiveBannerRes = remember { BundledArtCatalog.replayArchiveBannerRes() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(id = archiveBannerRes) else null
    val tokens = LocalThemeTokens.current
    val globalBackdrop = LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.REPLAY_THEATER)
    val bgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && globalBackdrop.blurDp > 0.5f) {
        Modifier.fillMaxSize().blur(globalBackdrop.blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }
    val veilAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && globalBackdrop.blurDp > 0.5f) {
        (globalBackdrop.dimAlpha + (globalBackdrop.blurDp / 20f) * 0.14f).coerceIn(0.20f, 0.98f)
    } else {
        globalBackdrop.dimAlpha
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .testTag("replay_theater_screen")
    ) {
        AsyncImage(
            model = archiveBannerRes,
            contentDescription = "Replay archive hall atmosphere",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = bgModifier
        )
        val veilBrush = when (globalBackdrop.gradientStyle) {
            BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
                0.0f to tokens.background.copy(alpha = (veilAlpha * 0.80f).coerceIn(0.18f, 0.98f)),
                0.32f to tokens.background.copy(alpha = veilAlpha.coerceIn(0.24f, 0.98f)),
                1.0f to tokens.background.copy(alpha = (veilAlpha + 0.14f).coerceIn(0.36f, 0.99f))
            )
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.18f else 0.15f),
                    tokens.background.copy(alpha = veilAlpha),
                    tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.36f, 0.99f))
                ),
                start = Offset(0f, 0f),
                end = Offset(1400f, 1200f)
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (veilAlpha * 0.86f).coerceIn(0.22f, 0.98f)),
                    tokens.background.copy(alpha = (veilAlpha + 0.14f).coerceIn(0.45f, 0.99f))
                ),
                radius = 1100f
            )
            BackdropGradientStyle.SOLID_MINIMAL -> Brush.verticalGradient(
                listOf(
                    tokens.background.copy(alpha = veilAlpha.coerceIn(0.35f, 0.99f)),
                    tokens.background.copy(alpha = veilAlpha.coerceIn(0.35f, 0.99f))
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = AetherDimens.ScreenHorizontalPadding, vertical = AetherDimens.ScreenVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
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
                        tint = tokens.accentPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.replay_theater_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    val totalKeyframes = remember(replayBookmarks) { replayBookmarks.values.sumOf { it.size } }
                    val bestGrade = remember(replays) {
                        replays.maxByOrNull { gradeRankScore(it.grade) }?.grade
                    }
                    val totalSecs = remember(replays) {
                        replays.sumOf { (it.totalFrames / 60).coerceAtLeast(1) }
                    }
                    Text(
                        text = if (replays.isEmpty()) {
                            stringResource(R.string.replay_theater_subtitle)
                        } else {
                            val favCount = replays.count { it.isFavorite }
                            val markSuffix = if (totalKeyframes > 0) " • $totalKeyframes MARKS" else ""
                            val gradeSuffix = bestGrade?.let { " • BEST $it" } ?: ""
                            val durSuffix = " • ${totalSecs / 60}m${totalSecs % 60}s"
                            "${filteredReplays.size}/${replays.size} • $favCount FAV$gradeSuffix$durSuffix$markSuffix"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (nonFavCount > 0) {
                    Surface(
                        color = com.example.ui.theme.CrimsonStrike.copy(alpha = 0.12f),
                        border = BorderStroke(0.5.dp, com.example.ui.theme.CrimsonStrike.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("replay_clear_non_fav_button")
                            .clickable { showClearConfirm = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Clear non-favorite replays",
                                tint = com.example.ui.theme.CrimsonStrike,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "CLEAR ($nonFavCount)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = com.example.ui.theme.CrimsonStrike,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (showClearConfirm) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showClearConfirm = false },
                    containerColor = tokens.surface,
                    title = {
                        Text(
                            text = "CLEAR NON-FAVORITE REPLAYS?",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = tokens.textPrimary
                        )
                    },
                    text = {
                        Text(
                            text = "This removes $nonFavCount unstarred replay(s). Your favorited replays will be kept safe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showClearConfirm = false
                                onClearNonFavorites()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonStrike,
                                contentColor = androidx.compose.ui.graphics.Color.White
                            ),
                            modifier = Modifier.testTag("replay_confirm_clear_button")
                        ) {
                            Text("DELETE $nonFavCount")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { showClearConfirm = false },
                            modifier = Modifier.testTag("replay_cancel_clear_button")
                        ) {
                            Text("CANCEL", color = tokens.accentPrimary)
                        }
                    }
                )
            }

            if (replays.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReplayFilterChip.entries.forEach { chip ->
                        val active = chip == activeFilter
                        val accent = if (chip == ReplayFilterChip.FAVORITES) SolarGold else tokens.accentPrimary
                        Surface(
                            color = if (active) accent.copy(alpha = 0.22f) else tokens.elevated,
                            border = BorderStroke(AetherDimens.StrokeThin, if (active) accent else tokens.outline),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("replay_filter_${chip.name.lowercase()}")
                                .clickable { activeFilter = chip }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) accent else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReplaySortMode.entries.forEach { sm ->
                        val active = sm == sortMode
                        Surface(
                            color = if (active) SolarGold.copy(alpha = 0.22f) else tokens.elevated,
                            border = BorderStroke(AetherDimens.StrokeThin, if (active) SolarGold else tokens.outline),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("replay_sort_${sm.name.lowercase()}")
                                .clickable { sortMode = sm }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = sm.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) SolarGold else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    ReplayGradeFilter.entries.forEach { gf ->
                        val active = gf == gradeFilter
                        Surface(
                            color = if (active) EmeraldGuard.copy(alpha = 0.22f) else tokens.elevated,
                            border = BorderStroke(AetherDimens.StrokeThin, if (active) EmeraldGuard else tokens.outline),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("replay_grade_${gf.name.lowercase()}")
                                .clickable { gradeFilter = gf }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = gf.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) EmeraldGuard else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text("Search fighter, stage, or grade…", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary.copy(alpha = 0.72f))
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = tokens.textSecondary)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.accentPrimary,
                        unfocusedBorderColor = tokens.outline,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        focusedContainerColor = tokens.surface,
                        unfocusedContainerColor = tokens.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replay_search_input")
                )
            }

            if (replays.isEmpty() || filteredReplays.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AetherDimens.Space24),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = tokens.surface,
                        border = BorderStroke(AetherDimens.StrokeThin, tokens.outline),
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
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (replays.isEmpty()) {
                                    stringResource(R.string.replay_empty_title)
                                } else {
                                    "No matching replays"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = if (replays.isEmpty()) {
                                    stringResource(R.string.replay_empty_body)
                                } else {
                                    "Try clearing your filter or search query to see saved matches."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                            if (replays.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        activeFilter = ReplayFilterChip.ALL
                                        searchQuery = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.accentPrimary,
                                        contentColor = ObsidianVoid
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                        .testTag("replay_clear_filters_button")
                                ) {
                                    Text("CLEAR FILTERS", style = MaterialTheme.typography.labelLarge)
                                }
                            }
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
                            items(filteredReplays, key = { it.id }) { item ->
                                ReplayRowCard(
                                    metadata = item,
                                    selected = item.id == selected?.id,
                                    showInlineActions = true,
                                    bookmarkCount = replayBookmarks[item.id]?.size ?: 0,
                                    onSelect = { selectedId = item.id },
                                    onWatch = { onWatchReplay(item.id) },
                                    onShare = { shareHighlight(item) },
                                    onToggleFavorite = { onToggleFavorite(item.id) },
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
                                items(filteredReplays, key = { it.id }) { item ->
                                    ReplayRowCard(
                                        metadata = item,
                                        selected = item.id == selected?.id,
                                        showInlineActions = false,
                                        bookmarkCount = replayBookmarks[item.id]?.size ?: 0,
                                        onSelect = { selectedId = item.id },
                                        onWatch = { onWatchReplay(item.id) },
                                        onShare = { shareHighlight(item) },
                                        onToggleFavorite = { onToggleFavorite(item.id) },
                                        onDelete = { onDeleteReplay(item.id) }
                                    )
                                }
                            }
                            if (selected != null) {
                                ReplayDetailPane(
                                    metadata = selected,
                                    bookmarkCount = replayBookmarks[selected.id]?.size ?: 0,
                                    onWatch = { onWatchReplay(selected.id) },
                                    onFightGhost = { onFightGhost(selected) },
                                    onShare = { shareHighlight(selected) },
                                    onToggleFavorite = { onToggleFavorite(selected.id) },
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
    bookmarkCount: Int = 0,
    onSelect: () -> Unit,
    onWatch: () -> Unit,
    onShare: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val p1 = remember(metadata.p1FighterId) { FighterCatalog.byId(metadata.p1FighterId) }
    val p2 = remember(metadata.p2FighterId) { FighterCatalog.byId(metadata.p2FighterId) }
    val accent = if (metadata.p1Won) EmeraldGuard else CrimsonStrike

    Surface(
        color = if (selected) tokens.elevated else tokens.surface,
        border = BorderStroke(
            if (selected) AetherDimens.StrokeMedium else AetherDimens.StrokeThin,
            when {
                selected -> tokens.accentPrimary
                metadata.isFavorite -> SolarGold.copy(alpha = 0.7f)
                else -> tokens.outline
            }
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .menuFocusableCard(accent = tokens.accentPrimary, shape = MaterialTheme.shapes.medium)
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
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("replay_fav_button_${metadata.id}")
                ) {
                    Icon(
                        imageVector = if (metadata.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (metadata.isFavorite) "Remove bookmark" else "Bookmark replay",
                        tint = if (metadata.isFavorite) SolarGold else tokens.textSecondary
                    )
                }
                Text(
                    text = metadata.mode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Text(
                text = buildString {
                    append(stringResource(R.string.replay_frames_meta, metadata.totalFrames, StageCatalog.byId(metadata.stageId).name))
                    if (bookmarkCount > 0) append(" • ★ $bookmarkCount BM")
                },
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary.copy(alpha = 0.72f),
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
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                            .testTag("replay_watch_inline_${metadata.id}")
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(text = stringResource(R.string.replay_watch_cta), modifier = Modifier.padding(start = 4.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("replay_share_inline_${metadata.id}")) {
                        Icon(imageVector = Icons.Filled.Share, contentDescription = "Share highlight card", tint = SolarGold)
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
    bookmarkCount: Int = 0,
    onWatch: () -> Unit,
    onFightGhost: () -> Unit = {},
    onShare: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val p1 = remember(metadata.p1FighterId) { FighterCatalog.byId(metadata.p1FighterId) }
    val p2 = remember(metadata.p2FighterId) { FighterCatalog.byId(metadata.p2FighterId) }
    val stage = remember(metadata.stageId) { StageCatalog.byId(metadata.stageId) }

    Surface(
        color = tokens.surface,
        border = BorderStroke(0.75.dp, if (metadata.isFavorite) SolarGold.copy(alpha = 0.72f) else tokens.accentPrimary.copy(alpha = 0.45f)),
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
                color = tokens.accentPrimary
            )
            Text(
                text = "${stage.name} • ${metadata.mode.label} • ${metadata.difficulty.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            Surface(
                color = tokens.elevated.copy(alpha = 0.80f),
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.50f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replay_matchup_snapshot")
            ) {
                val secs = (metadata.totalFrames / 60).coerceAtLeast(1)
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${p1.style}  •  PWR ${p1.statPower} / SPD ${p1.statSpeed}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "VS ${p2.style}  •  PWR ${p2.statPower} / SPD ${p2.statSpeed}  •  ${secs}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "SCORE ${metadata.p1RoundsWon} - ${metadata.p2RoundsWon} • GRADE ${metadata.grade}",
                style = MaterialTheme.typography.titleMedium,
                color = SolarGold
            )
            Text(
                text = buildString {
                    append(stringResource(R.string.replay_frames_meta, metadata.totalFrames, "${metadata.roundStartFrames.size} ROUNDS"))
                    if (bookmarkCount > 0) append(" • ★ $bookmarkCount BOOKMARKS")
                },
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary.copy(alpha = 0.72f)
            )
            Spacer(modifier = Modifier.height(AetherDimens.Space8))
            Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onWatch,
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = ObsidianVoid),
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
                androidx.compose.material3.OutlinedButton(
                    onClick = onFightGhost,
                    border = BorderStroke(1.dp, com.example.ui.theme.VioletPlasma.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                        .testTag("replay_fight_ghost_button")
                ) {
                    Text(
                        text = "GHOST",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = com.example.ui.theme.VioletPlasma,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("replay_detail_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share replay highlight card",
                        tint = SolarGold
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("replay_detail_fav_button")
                ) {
                    Icon(
                        imageVector = if (metadata.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (metadata.isFavorite) "Remove bookmark" else "Bookmark replay",
                        tint = if (metadata.isFavorite) SolarGold else tokens.textSecondary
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
