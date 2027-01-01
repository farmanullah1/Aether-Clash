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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.cloud.CloudSyncRepository
import com.example.cloud.onGoogleSignInClicked
import com.example.cloud.signOutGoogle
import com.example.model.CloudProfileSnapshot
import com.example.model.LeaderboardBoardType
import com.example.model.LeaderboardEntry
import com.example.model.MilestoneSpec
import com.example.model.sanitizeDisplayName
import com.example.ui.components.PlayerEmblemAvatar
import com.example.ui.components.menuFocusableCard
import com.example.ui.components.shouldStackPanes
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CrimsonText
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.viewmodel.CloudSyncUiState
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.LeaderboardUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun CloudHubScreen(
    localSnapshot: CloudProfileSnapshot,
    onApplyMerged: suspend (CloudProfileSnapshot) -> Unit,
    onBack: () -> Unit,
    milestones: List<MilestoneSpec> = emptyList(),
    tournamentCrowns: Int = localSnapshot.tournamentCrowns,
    towerBestTimes: Map<Int, Int> = emptyMap(),
    drillBestStreaks: Map<com.example.model.TrainingDummyPreset, Int> = emptyMap(),
    onOpenCareer: () -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var authLoading by remember { mutableStateOf(false) }
    var authNotice by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull() ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { a -> currentUser = a.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val cancelledMsg = stringResource(R.string.cloud_auth_cancelled)

    val cloudBannerRes = remember { BundledArtCatalog.cloudNexusBannerRes() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(id = cloudBannerRes) else null

    val tokens = LocalThemeTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .testTag("cloud_hub_screen")
    ) {
        com.example.ui.components.CustomizableBackdropLayer(
            screenId = com.example.model.BackdropScreenId.CLOUD_HUB,
            imageRes = cloudBannerRes,
            contentDescription = "Cloud nexus sanctuary atmosphere"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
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
                    modifier = Modifier.testTag("cloud_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back_cd),
                        tint = tokens.accentPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.cloud_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Surface(
                    color = tokens.elevated.copy(alpha = 0.80f),
                    border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.45f)),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("cloud_open_career_pill")
                        .clickable(onClick = onOpenCareer)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "CAREER →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
                            color = tokens.accentPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            val user = currentUser
            if (user == null) {
                SignedOutCloudPanel(
                    localSnapshot = localSnapshot,
                    authLoading = authLoading,
                    authNotice = authNotice,
                    milestones = milestones,
                    tournamentCrowns = tournamentCrowns,
                    towerBestTimes = towerBestTimes,
                    drillBestStreaks = drillBestStreaks,
                    onSignIn = {
                        authLoading = true
                        authNotice = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                authLoading = false
                                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                            },
                            onAuthCancelled = {
                                authLoading = false
                                authNotice = cancelledMsg
                            },
                            onAuthError = { msg ->
                                authLoading = false
                                authNotice = msg
                            }
                        )
                    }
                )
            } else {
                // Key ViewModel by authenticated uid so account switches cleanly isolate listeners
                val cloudVm: CloudSyncViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val appCtx = context.applicationContext
                            val dbId = appCtx.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            CloudSyncViewModel(CloudSyncRepository(db), user.uid)
                        }
                    }
                )
                val syncState by cloudVm.syncState.collectAsStateWithLifecycle()
                val selectedBoard by cloudVm.selectedBoard.collectAsStateWithLifecycle()
                val boardState by cloudVm.leaderboardState.collectAsStateWithLifecycle()

                SignedInCloudPanel(
                    uid = user.uid,
                    displayName = sanitizeDisplayName(user.displayName ?: localSnapshot.displayName),
                    localSnapshot = localSnapshot,
                    syncState = syncState,
                    selectedBoard = selectedBoard,
                    boardState = boardState,
                    milestones = milestones,
                    tournamentCrowns = tournamentCrowns,
                    towerBestTimes = towerBestTimes,
                    drillBestStreaks = drillBestStreaks,
                    onSyncNow = {
                        cloudVm.syncNow(
                            localSnapshot = localSnapshot.copy(
                                displayName = sanitizeDisplayName(user.displayName ?: localSnapshot.displayName)
                            ),
                            onMerged = onApplyMerged
                        )
                    },
                    onSelectBoard = cloudVm::selectBoard,
                    onRetryBoard = { cloudVm.loadBoard(selectedBoard) },
                    onSignOut = {
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun LocalSpeedrunSummaryCard(
    towerBestTimes: Map<Int, Int>,
    drillBestStreaks: Map<com.example.model.TrainingDummyPreset, Int>
) {
    val fastestTower = remember(towerBestTimes) {
        towerBestTimes.entries.minByOrNull { it.value }
    }
    val bestDrill = remember(drillBestStreaks) {
        drillBestStreaks.entries.filter { it.value > 0 }.maxByOrNull { it.value }
    }
    val speedrunSummary = remember(towerBestTimes) {
        com.example.model.computeTowerSpeedrunSummary(towerBestTimes)
    }
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.elevated,
        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.34f)),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_local_pbs_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "SPEEDRUN & DRILL PBs",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accentPrimary
                )
                val towerText = if (fastestTower != null) {
                    "Tower F${fastestTower.key}: ${com.example.model.TowerBestTimesCodec.formatSeconds(fastestTower.value)} (${towerBestTimes.size} floors)"
                } else {
                    "Tower: No timed clears yet"
                }
                val drillText = if (bestDrill != null) {
                    "Drill Best: ${bestDrill.key.label} ${bestDrill.value}×"
                } else {
                    "Drill Best: None yet"
                }
                Text(
                    text = "$towerText • $drillText",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tip: Share Ghost DNA & Matchup Codes from Career or Fighter Select to duel friends.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarGold.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (speedrunSummary.timedFloorsCount > 0) {
                Surface(
                    color = SolarGold.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.70f)),
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = speedrunSummary.rankLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black),
                        color = SolarGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}


@Composable
private fun SignedOutCloudPanel(
    localSnapshot: CloudProfileSnapshot,
    authLoading: Boolean,
    authNotice: String?,
    milestones: List<MilestoneSpec> = emptyList(),
    tournamentCrowns: Int = 0,
    towerBestTimes: Map<Int, Int> = emptyMap(),
    drillBestStreaks: Map<com.example.model.TrainingDummyPreset, Int> = emptyMap(),
    onSignIn: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface,
        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.40f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_signed_out_card")
    ) {
        Column(
            modifier = Modifier.padding(AetherDimens.CardPaddingLarge),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space12)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = SolarGold,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = stringResource(R.string.cloud_signed_out_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = SolarGold
                )
            }
            Text(
                text = stringResource(R.string.cloud_signed_out_body),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            Text(
                text = stringResource(
                    R.string.cloud_local_summary,
                    localSnapshot.arcadeBestScore,
                    localSnapshot.survivalBestStreak,
                    localSnapshot.dailyBestStreak
                ),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.accentPrimary
            )
            LocalSpeedrunSummaryCard(
                towerBestTimes = towerBestTimes,
                drillBestStreaks = drillBestStreaks
            )
            authNotice?.let { notice ->
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonText
                )
            }
            Button(
                onClick = onSignIn,
                enabled = !authLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                    .testTag("cloud_google_signin_button")
            ) {
                if (authLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.cloud_sign_in_google),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            if (milestones.isNotEmpty()) {
                MasteryMilestonesSection(
                    milestones = milestones,
                    tournamentCrowns = tournamentCrowns
                )
            }
        }
    }
}

@Composable
private fun SignedInCloudPanel(
    uid: String,
    displayName: String,
    localSnapshot: CloudProfileSnapshot,
    syncState: CloudSyncUiState,
    selectedBoard: LeaderboardBoardType,
    boardState: LeaderboardUiState,
    milestones: List<MilestoneSpec> = emptyList(),
    tournamentCrowns: Int = 0,
    towerBestTimes: Map<Int, Int> = emptyMap(),
    drillBestStreaks: Map<com.example.model.TrainingDummyPreset, Int> = emptyMap(),
    onSyncNow: () -> Unit,
    onSelectBoard: (LeaderboardBoardType) -> Unit,
    onRetryBoard: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val stacked = shouldStackPanes(maxWidth.value, breakpointDp = 720f)
        val profileCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = tokens.surface,
                border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.42f)),
                shape = MaterialTheme.shapes.large,
                modifier = mod
            ) {
                Column(
                    modifier = Modifier.padding(AetherDimens.CardPaddingStandard),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space10)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                    ) {
                        Icon(imageVector = Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldGuard)
                        Text(
                            text = stringResource(R.string.cloud_signed_in_as, displayName),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.cloud_local_summary,
                            localSnapshot.arcadeBestScore,
                            localSnapshot.survivalBestStreak,
                            localSnapshot.dailyBestStreak
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accentPrimary
                    )
                    Text(
                        text = "Mastery ${localSnapshot.totalMasteryXp} XP • Tower ${localSnapshot.totalTowerStars}★ • Crowns ${localSnapshot.tournamentCrowns} • ${localSnapshot.favoriteStageIds.size} Fav Arenas",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarGold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("cloud_local_meta_summary")
                    )
                    val syncStatusText = when (syncState) {
                        CloudSyncUiState.Idle -> stringResource(R.string.cloud_sync_idle)
                        CloudSyncUiState.Syncing -> stringResource(R.string.cloud_sync_running)
                        is CloudSyncUiState.Success -> stringResource(R.string.cloud_sync_ok)
                        is CloudSyncUiState.Error -> stringResource(R.string.cloud_sync_error, syncState.message)
                    }
                    val syncStatusColor = when (syncState) {
                        is CloudSyncUiState.Success -> EmeraldGuard
                        is CloudSyncUiState.Error -> CrimsonText
                        else -> tokens.textSecondary
                    }
                    Text(
                        text = syncStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = syncStatusColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)) {
                        Button(
                            onClick = onSyncNow,
                            enabled = syncState !is CloudSyncUiState.Syncing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("cloud_sync_now_button")
                        ) {
                            Icon(imageVector = Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = stringResource(R.string.cloud_sync_now), modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.50f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("cloud_sign_out_button")
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonText, modifier = Modifier.size(16.dp))
                            Text(text = stringResource(R.string.cloud_sign_out), color = CrimsonText, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    if (milestones.isNotEmpty()) {
                        MasteryMilestonesSection(
                            milestones = milestones,
                            tournamentCrowns = tournamentCrowns
                        )
                    }
                    LocalSpeedrunSummaryCard(
                        towerBestTimes = towerBestTimes,
                        drillBestStreaks = drillBestStreaks
                    )
                }
            }
        }

        val boardCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = tokens.surface,
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.large,
                modifier = mod
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AetherDimens.CardPaddingStandard),
                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
                    ) {
                        LeaderboardBoardType.entries.forEach { board ->
                            val active = board == selectedBoard
                            val label = when (board) {
                                LeaderboardBoardType.ARCADE_BEST -> stringResource(R.string.cloud_board_arcade)
                                LeaderboardBoardType.SURVIVAL_BEST -> stringResource(R.string.cloud_board_survival)
                                LeaderboardBoardType.DAILY_STREAK -> stringResource(R.string.cloud_board_daily)
                                LeaderboardBoardType.TOURNAMENT_CROWNS -> stringResource(R.string.cloud_board_crowns)
                                LeaderboardBoardType.TOTAL_MASTERY_XP -> stringResource(R.string.cloud_board_mastery)
                                LeaderboardBoardType.TOWER_STARS -> stringResource(R.string.cloud_board_tower)
                            }
                            Surface(
                                color = if (active) SolarGold.copy(alpha = 0.18f) else tokens.elevated,
                                border = BorderStroke(0.5.dp, if (active) SolarGold.copy(alpha = 0.75f) else tokens.outline.copy(alpha = 0.45f)),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 72.dp, minHeight = AetherDimens.MinTouchTarget)
                                    .minimumInteractiveComponentSize()
                                    .menuFocusableCard(accent = SolarGold, shape = MaterialTheme.shapes.small)
                                    .testTag("cloud_board_tab_${board.name.lowercase()}")
                                    .clickable { onSelectBoard(board) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) SolarGold else tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    when (boardState) {
                        LeaderboardUiState.SignedOut -> {
                            Text(
                                text = stringResource(R.string.cloud_board_signed_out_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                        LeaderboardUiState.Loading -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = tokens.accentPrimary)
                            }
                        }
                        is LeaderboardUiState.Error -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = boardState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onRetryBoard) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = stringResource(R.string.common_retry),
                                        tint = tokens.accentPrimary
                                    )
                                }
                            }
                        }
                        is LeaderboardUiState.Success -> {
                            if (boardState.entries.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.cloud_board_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.padding(vertical = AetherDimens.Space16)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
                                ) {
                                    itemsIndexed(boardState.entries, key = { _, e -> e.id }) { idx, entry ->
                                        LeaderboardRow(rank = idx + 1, entry = entry, isSelf = entry.uid == uid)
                                    }
                                }
                                val myIdx = boardState.entries.indexOfFirst { it.uid == uid }
                                val leader = boardState.entries.firstOrNull()
                                if (leader != null) {
                                    Spacer(modifier = Modifier.height(AetherDimens.Space4))
                                    val myEntry = if (myIdx >= 0) boardState.entries[myIdx] else null
                                    val leaderScore = leader.score.toInt()
                                    val comparisonText = if (myEntry != null) {
                                        val delta = leaderScore - myEntry.score.toInt()
                                        if (myIdx == 0) {
                                            "Rank #1 Leader • You: $leaderScore"
                                        } else {
                                            "#1: $leaderScore • You (#${myIdx + 1}): ${myEntry.score.toInt()} (Δ -$delta)"
                                        }
                                    } else {
                                        "#1 Leader: $leaderScore • Sync to claim your rank"
                                    }
                                    Surface(
                                        color = tokens.elevated,
                                        border = BorderStroke(
                                            0.5.dp,
                                            if (myIdx == 0) SolarGold.copy(alpha = 0.72f) else tokens.accentPrimary.copy(alpha = 0.36f)
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cloud_rank_comparison_strip")
                                    ) {
                                        Text(
                                            text = comparisonText,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = if (myIdx == 0) SolarGold else tokens.accentPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (stacked) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(AetherDimens.Space12)
            ) {
                profileCard(Modifier.fillMaxWidth())
                boardCard(Modifier.fillMaxWidth().weight(1f))
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space16)
            ) {
                profileCard(Modifier.weight(0.85f).fillMaxHeight())
                boardCard(Modifier.weight(1.15f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isSelf: Boolean
) {
    val scoreText = when (entry.boardType) {
        LeaderboardBoardType.ARCADE_BEST -> stringResource(R.string.cloud_score_arcade, entry.score.toInt())
        LeaderboardBoardType.SURVIVAL_BEST -> stringResource(R.string.cloud_score_survival, entry.score.toInt())
        LeaderboardBoardType.DAILY_STREAK -> stringResource(R.string.cloud_score_daily, entry.score.toInt())
        LeaderboardBoardType.TOURNAMENT_CROWNS -> stringResource(R.string.cloud_score_crowns, entry.score.toInt())
        LeaderboardBoardType.TOTAL_MASTERY_XP -> stringResource(R.string.cloud_score_mastery, entry.score.toInt())
        LeaderboardBoardType.TOWER_STARS -> stringResource(R.string.cloud_score_tower, entry.score.toInt())
    }
    val tokens = LocalThemeTokens.current
    val borderAccent = Color(entry.borderColorId.colorHex)
    Surface(
        color = if (isSelf) borderAccent.copy(alpha = 0.12f) else tokens.elevated,
        border = BorderStroke(
            0.5.dp,
            if (isSelf) borderAccent.copy(alpha = 0.72f) else tokens.outline.copy(alpha = 0.42f)
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AetherDimens.Space12, vertical = AetherDimens.Space8),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space10),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (rank <= 3) SolarGold else tokens.textSecondary
                )
                PlayerEmblemAvatar(
                    badge = entry.badgeId,
                    border = entry.borderColorId,
                    size = 32.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelf) borderAccent else tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.titleId.displayLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = borderAccent.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = scoreText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = SolarGold
            )
        }
    }
}

@Composable
private fun MasteryMilestonesSection(
    milestones: List<MilestoneSpec>,
    tournamentCrowns: Int
) {
    val tokens = LocalThemeTokens.current
    val unlockedCount = remember(milestones) { milestones.count { it.unlocked } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AetherDimens.Space8)
            .testTag("cloud_milestones_section"),
        verticalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space6)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Mastery milestones",
                    tint = SolarGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "MASTERY MILESTONES",
                    style = MaterialTheme.typography.labelMedium,
                    color = SolarGold
                )
            }
            Text(
                text = "$unlockedCount/${milestones.size} • $tournamentCrowns CROWNS",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = tokens.accentPrimary
            )
        }
        milestones.forEach { spec ->
            val accent = if (spec.unlocked) EmeraldGuard else tokens.accentPrimary
            Surface(
                color = tokens.elevated,
                border = BorderStroke(0.5.dp, if (spec.unlocked) EmeraldGuard.copy(alpha = 0.50f) else tokens.outline.copy(alpha = 0.42f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = AetherDimens.Space10, vertical = AetherDimens.Space6),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (spec.unlocked) "✓ ${spec.title}" else spec.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (spec.unlocked) EmeraldGuard else tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${spec.current.coerceAtMost(spec.target)}/${spec.target}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = accent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(tokens.background, MaterialTheme.shapes.extraSmall)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(spec.progressFraction)
                                .background(accent, MaterialTheme.shapes.extraSmall)
                        )
                    }
                }
            }
        }
    }
}
