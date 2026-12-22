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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.cloud.CloudSyncRepository
import com.example.cloud.onGoogleSignInClicked
import com.example.cloud.signOutGoogle
import com.example.model.CloudProfileSnapshot
import com.example.model.LeaderboardBoardType
import com.example.model.LeaderboardEntry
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
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
    onBack: () -> Unit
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("cloud_hub_screen")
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
                    modifier = Modifier.testTag("cloud_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back_cd),
                        tint = AetherCyan
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.cloud_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            val user = currentUser
            if (user == null) {
                SignedOutCloudPanel(
                    localSnapshot = localSnapshot,
                    authLoading = authLoading,
                    authNotice = authNotice,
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
private fun SignedOutCloudPanel(
    localSnapshot: CloudProfileSnapshot,
    authLoading: Boolean,
    authNotice: String?,
    onSignIn: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        border = BorderStroke(AetherDimens.StrokeThin, AetherCyan.copy(alpha = 0.55f)),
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
                color = TextSecondary
            )
            Text(
                text = stringResource(
                    R.string.cloud_local_summary,
                    localSnapshot.arcadeBestScore,
                    localSnapshot.survivalBestStreak,
                    localSnapshot.dailyBestStreak
                ),
                style = MaterialTheme.typography.labelMedium,
                color = AetherCyan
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
                    containerColor = AetherCyan,
                    contentColor = ObsidianVoid
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                    .testTag("cloud_google_signin_button")
            ) {
                if (authLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ObsidianVoid,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.cloud_sign_in_google),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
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
    onSyncNow: () -> Unit,
    onSelectBoard: (LeaderboardBoardType) -> Unit,
    onRetryBoard: () -> Unit,
    onSignOut: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val stacked = shouldStackPanes(maxWidth.value, breakpointDp = 720f)
        val profileCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, EmeraldGuard.copy(alpha = 0.5f)),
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
                            color = TextPrimary,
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
                        color = AetherCyan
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
                        else -> TextSecondary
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
                            colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("cloud_sync_now_button")
                        ) {
                            Icon(imageVector = Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = stringResource(R.string.cloud_sync_now), modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(AetherDimens.StrokeThin, CrimsonStrike.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                .testTag("cloud_sign_out_button")
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonText, modifier = Modifier.size(16.dp))
                            Text(text = stringResource(R.string.cloud_sign_out), color = CrimsonText, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }

        val boardCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(AetherDimens.StrokeThin, ObsidianOutline),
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                    ) {
                        LeaderboardBoardType.entries.forEach { board ->
                            val active = board == selectedBoard
                            val label = when (board) {
                                LeaderboardBoardType.ARCADE_BEST -> stringResource(R.string.cloud_board_arcade)
                                LeaderboardBoardType.SURVIVAL_BEST -> stringResource(R.string.cloud_board_survival)
                                LeaderboardBoardType.DAILY_STREAK -> stringResource(R.string.cloud_board_daily)
                            }
                            Surface(
                                color = if (active) SolarGold.copy(alpha = 0.22f) else ObsidianElevated,
                                border = BorderStroke(AetherDimens.StrokeThin, if (active) SolarGold else ObsidianOutline),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
                                    .minimumInteractiveComponentSize()
                                    .menuFocusableCard(accent = SolarGold, shape = MaterialTheme.shapes.small)
                                    .testTag("cloud_board_tab_${board.name.lowercase()}")
                                    .clickable { onSelectBoard(board) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) SolarGold else TextSecondary,
                                        maxLines = 1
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
                                color = TextSecondary
                            )
                        }
                        LeaderboardUiState.Loading -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AetherCyan)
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
                                        tint = AetherCyan
                                    )
                                }
                            }
                        }
                        is LeaderboardUiState.Success -> {
                            if (boardState.entries.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.cloud_board_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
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
                                if (myIdx >= 0) {
                                    Spacer(modifier = Modifier.height(AetherDimens.Space4))
                                    Text(
                                        text = "${stringResource(R.string.cloud_rank_you)}: #${myIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SolarGold
                                    )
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
    }
    val borderAccent = Color(entry.borderColorId.colorHex)
    Surface(
        color = if (isSelf) borderAccent.copy(alpha = 0.14f) else ObsidianElevated,
        border = BorderStroke(
            AetherDimens.StrokeThin,
            if (isSelf) borderAccent else ObsidianOutline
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
                    color = if (rank <= 3) SolarGold else TextSecondary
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
                        color = if (isSelf) borderAccent else TextPrimary,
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
