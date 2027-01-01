package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.CoachMessage
import com.example.ai.CoachUiState
import com.example.ai.RecapCardData
import com.example.ai.shareMatchRecapCard
import com.example.model.ArcadeProgress
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.GameMode
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.SurvivalProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.components.PostMatchCombatBreakdownCard
import com.example.ui.components.PostMatchH2HDeltaCard
import com.example.ui.components.PostMatchPbBadgesRow
import com.example.ui.components.menuFocusableCard
import com.example.ui.components.shouldStackPanes
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.accentColor

@Composable
fun PostMatchScreen(
    telemetry: MatchTelemetry,
    arcadeStageIndex: Int,
    arcadeProgress: ArcadeProgress = ArcadeProgress(),
    completedArcadeScore: Int = 0,
    completedArcadeStreak: Int = 0,
    fighterRecords: Map<String, FighterRecord> = emptyMap(),
    customPortraits: Map<String, Bitmap> = emptyMap(),
    coachState: CoachUiState,
    onAnalyzeMatch: (MatchTelemetry) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onOpenPosterStudio: (String, Boolean) -> Unit = { _, _ -> },
    onRematchOrNext: () -> Unit,
    onPracticeMatchup: () -> Unit = {},
    onCharacterSelect: () -> Unit,
    onMainMenu: () -> Unit,
    survivalProgress: SurvivalProgress = SurvivalProgress(),
    survivalWave: Int = 1,
    survivalLastClearedStreak: Int = 0,
    survivalCarryHealthFraction: Float = 1f,
    replaySaved: Boolean = false,
    onSaveReplay: (String) -> Unit = {},
    onViewBracket: () -> Unit = {},
    playerCallsign: String = "Challenger",
    playerTitleLabel: String = "Aether Contender",
    tournamentCrowns: Int = 0,
    p1MasteryXp: Int = 0,
    masteryXpAwarded: Int = 0,
    activeTowerFloorNumber: Int = 1,
    lastTowerStarsEarned: Int = 0,
    onOpenTower: () -> Unit = {},
    isDailyTowerBounty: Boolean = false,
    onRetryTowerBounty: () -> Unit = {},
    personalBests: com.example.model.PersonalBestFlags = com.example.model.PersonalBestFlags(),
    h2hDelta: Pair<String, com.example.model.HeadToHeadRecord>? = null,
    previousTelemetry: MatchTelemetry? = null,
    onLaunchPrescribedDrill: (com.example.model.TrainingDummyPreset) -> Unit = {},
    highlightRecapState: com.example.model.HighlightRecapUiState = com.example.model.HighlightRecapUiState.Idle,
    onGenerateHighlightRecap: (MatchTelemetry) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharingRecap by remember { mutableStateOf(false) }
    BackHandler(onBack = onMainMenu)

    LaunchedEffect(telemetry) {
        onAnalyzeMatch(telemetry)
    }

    val p1 = FighterCatalog.byId(telemetry.p1FighterId)
    val p2 = FighterCatalog.byId(telemetry.p2FighterId)
    val p1Record = fighterRecords[p1.id]
    val isSurvival = telemetry.gameMode == GameMode.SURVIVAL
    val isSurvivalWin = isSurvival && telemetry.p1Won
    val isArcadeNext = telemetry.gameMode == GameMode.ARCADE && telemetry.p1Won && arcadeStageIndex < 3
    val isArcadeChampion = telemetry.gameMode == GameMode.ARCADE && telemetry.p1Won && arcadeStageIndex >= 3
    val accuracyPercent = remember(telemetry) { computeMatchAccuracyPercent(telemetry) }
    val matchGrade = remember(telemetry) { computeMatchGrade(telemetry) }
    val playstyleTag = remember(telemetry) { computePlaystyleTag(telemetry) }
    val gradeColor = when (matchGrade) {
        "S" -> SolarGold
        "A" -> AetherCyan
        "B" -> EmeraldGuard
        else -> CrimsonStrike
    }
    var followUpText by remember { mutableStateOf("") }
    val tokens = LocalThemeTokens.current
    val pmBackdrop = LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.POST_MATCH)
    val pmVeilAlpha = pmBackdrop.dimAlpha.coerceIn(0.60f, 0.96f)
    val pmBrush = when (pmBackdrop.gradientStyle) {
        com.example.model.BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
            listOf(tokens.background.copy(alpha = (pmVeilAlpha * 0.92f).coerceIn(0.55f, 0.96f)), tokens.background.copy(alpha = pmVeilAlpha))
        )
        com.example.model.BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
            listOf(
                tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.14f else 0.16f),
                tokens.background.copy(alpha = pmVeilAlpha),
                tokens.background.copy(alpha = (pmVeilAlpha + 0.06f).coerceIn(0.62f, 0.98f))
            )
        )
        com.example.model.BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
            listOf(
                tokens.accentPrimary.copy(alpha = 0.08f),
                tokens.background.copy(alpha = pmVeilAlpha)
            ),
            radius = 1200f
        )
        com.example.model.BackdropGradientStyle.SOLID_MINIMAL -> Brush.verticalGradient(
            listOf(tokens.background.copy(alpha = pmVeilAlpha), tokens.background.copy(alpha = pmVeilAlpha))
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(pmBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        val stackPanes = shouldStackPanes(maxWidth.value)

        val summaryCard: @Composable (Modifier, Boolean) -> Unit = { cardModifier, isStacked ->
            Surface(
                color = tokens.surface.copy(alpha = 0.94f),
                border = BorderStroke(
                    0.75.dp,
                    when {
                        isSurvivalWin -> EmeraldGuard.copy(alpha = 0.58f)
                        telemetry.p1Won -> SolarGold.copy(alpha = 0.58f)
                        else -> CrimsonStrike.copy(alpha = 0.58f)
                    }
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = cardModifier
            ) {
                Column(
                    modifier = if (isStacked) {
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    },
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = if (isStacked) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        }
                    ) {
                    PostMatchPbBadgesRow(personalBests = personalBests)
                    h2hDelta?.takeIf { it.first == p2.id }?.let { (_, rec) ->
                        PostMatchH2HDeltaCard(
                            opponentName = p2.name,
                            record = rec,
                            p1Won = telemetry.p1Won
                        )
                    }
                    PostMatchCombatBreakdownCard(
                        telemetry = telemetry,
                        p1Name = p1.name,
                        p2Name = p2.name
                    )
                    com.example.ui.components.HighlightRecapCard(
                        state = highlightRecapState,
                        onGenerate = { onGenerateHighlightRecap(telemetry) }
                    )
                    if (telemetry.isSpectatorMode) {
                        val winnerName = if (telemetry.p1Won) p1.name.uppercase() else p2.name.uppercase()
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, VioletPlasma.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("spectator_recap_banner")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = "$winnerName WINS EXHIBITION",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = VioletPlasma
                                )
                                Text(
                                    text = "EXHIBITION • CPU VS CPU • STATS UNCHANGED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    } else if (telemetry.gameMode == GameMode.CHALLENGE_TOWER) {
                        val towerAccent = if (telemetry.p1Won) SolarGold else CrimsonStrike
                        val starsEarned = if (telemetry.p1Won) lastTowerStarsEarned.coerceIn(1, 3) else 0
                        Surface(
                            color = towerAccent.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, towerAccent.copy(alpha = 0.72f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("tower_recap_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (telemetry.p1Won) {
                                            "FLOOR $activeTowerFloorNumber CLEARED"
                                        } else {
                                            "FLOOR $activeTowerFloorNumber FAILED"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = towerAccent
                                    )
                                    Text(
                                        text = if (telemetry.p1Won) {
                                            "Earned $starsEarned/3 ★ • +$masteryXpAwarded Mastery XP"
                                        } else {
                                            "Adjust your strategy and retry Floor $activeTowerFloorNumber"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (s in 1..3) {
                                        Text(
                                            text = if (s <= starsEarned) "★" else "☆",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (s <= starsEarned) SolarGold else tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isArcadeChampion) {
                        Surface(
                            color = SolarGold.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, SolarGold.copy(alpha = 0.72f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("arcade_champion_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(SolarGold.copy(alpha = 0.25f), Color.Transparent)
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Arcade Champion Trophy",
                                    tint = SolarGold,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ARCADE CHAMPION!",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SolarGold
                                    )
                                    val displayScore = if (completedArcadeScore > 0) completedArcadeScore else arcadeProgress.score
                                    val displayStreak = if (completedArcadeStreak > 0) completedArcadeStreak else arcadeProgress.winStreak
                                    val displayBest = maxOf(arcadeProgress.bestScore, displayScore)
                                    Text(
                                        text = "Score: $displayScore • Best: $displayBest • Streak: $displayStreak • Time +${telemetry.timeBonus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textPrimary
                                    )
                                    val endingText = remember(p1.id) {
                                        com.example.model.FighterDialogueCatalog.forFighter(p1.id).arcadeEnding
                                    }
                                    Text(
                                        text = endingText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SolarGold.copy(alpha = 0.92f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    } else if (telemetry.gameMode == GameMode.ARCADE && telemetry.p1Won) {
                        Surface(
                            color = tokens.elevated.copy(alpha = 0.88f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.48f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "ARCADE STAGE ${arcadeStageIndex + 1}/4 CLEARED • STREAK ${arcadeProgress.winStreak} • SCORE ${arcadeProgress.score} (+${telemetry.timeBonus} TIME)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else if (isSurvival) {
                        val accent = if (isSurvivalWin) EmeraldGuard else CrimsonStrike
                        val clearedCount = if (isSurvivalWin) {
                            maxOf(survivalLastClearedStreak, survivalWave)
                        } else {
                            survivalLastClearedStreak
                        }
                        val bestStreak = maxOf(survivalProgress.bestStreak, clearedCount)
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, accent.copy(alpha = 0.72f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("survival_summary_banner")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = if (isSurvivalWin) {
                                        stringResource(R.string.post_survival_wave_cleared, clearedCount)
                                    } else {
                                        stringResource(R.string.post_survival_run_ended, clearedCount)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent
                                )
                                val detailText = if (isSurvivalWin) {
                                    val nextPct = (survivalCarryHealthFraction * 100f).toInt().coerceIn(1, 100)
                                    "${stringResource(R.string.post_survival_next_hp, nextPct)} • ${stringResource(R.string.post_survival_best, bestStreak)}"
                                } else {
                                    stringResource(R.string.post_survival_best, bestStreak)
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when {
                                    telemetry.isP2Human && telemetry.p1Won -> stringResource(R.string.post_p1_wins)
                                    telemetry.isP2Human -> stringResource(R.string.post_p2_wins)
                                    isSurvivalWin -> stringResource(R.string.post_survival_headline_win)
                                    isSurvival -> stringResource(R.string.post_survival_headline_loss)
                                    telemetry.p1Won -> "VICTORY"
                                    else -> "DEFEAT"
                                },
                                style = MaterialTheme.typography.displayMedium,
                                color = when {
                                    isSurvivalWin -> EmeraldGuard
                                    telemetry.p1Won -> SolarGold
                                    else -> CrimsonStrike
                                }
                            )
                            Surface(
                                color = gradeColor.copy(alpha = 0.16f),
                                border = BorderStroke(0.5.dp, gradeColor.copy(alpha = 0.78f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("post_match_grade_badge")
                            ) {
                                Text(
                                    text = matchGrade,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = gradeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                color = AetherCyan.copy(alpha = 0.10f),
                                border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.42f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("post_match_playstyle_badge")
                            ) {
                                Text(
                                    text = playstyleTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AetherCyan,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (p1Record != null && !telemetry.isP2Human) {
                            Surface(
                                color = tokens.elevated.copy(alpha = 0.84f),
                                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.50f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${p1.name}: ${p1Record.wins}W-${p1Record.losses}L • ${p1Record.highestCombo}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    val stageSpec = remember(telemetry.stageId) { StageCatalog.byId(telemetry.stageId) }
                    Surface(
                        color = tokens.elevated.copy(alpha = 0.72f),
                        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.50f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FighterPortraitVisual(
                                fighter = p1,
                                customPortraits = customPortraits,
                                size = 40.dp,
                                borderColor = if (telemetry.p1Won) SolarGold else tokens.accentPrimary,
                                borderWidth = 1.5.dp,
                                modifier = Modifier.testTag("post_match_p1_portrait")
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${p1.name} (${telemetry.p1RoundsWon}) vs ${p2.name} (${telemetry.p2RoundsWon})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (telemetry.isP2Human) {
                                        "${stageSpec.name} • ${telemetry.totalMatchSeconds}s • ${stringResource(R.string.post_p2_local_subtitle)}"
                                    } else {
                                        "${stageSpec.name} • ${telemetry.totalMatchSeconds}s"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FighterPortraitVisual(
                                fighter = p2,
                                customPortraits = customPortraits,
                                size = 40.dp,
                                borderColor = if (!telemetry.p1Won) SolarGold else CrimsonStrike,
                                borderWidth = 1.5.dp,
                                modifier = Modifier.testTag("post_match_p2_portrait")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val winner = if (telemetry.p1Won) p1 else p2
                    val victoryQuote = remember(winner.id) {
                        com.example.model.FighterDialogueCatalog.forFighter(winner.id).victoryQuote
                    }
                    val masteryInfo = remember(p1MasteryXp) {
                        com.example.model.FighterMasteryCatalog.computeMastery(p1MasteryXp)
                    }
                    val rankColor = Color(masteryInfo.rank.colorHex)
                    Surface(
                        color = tokens.elevated.copy(alpha = 0.80f),
                        border = BorderStroke(0.5.dp, rankColor.copy(alpha = 0.48f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("post_match_mastery_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${winner.name.uppercase()}: \"$victoryQuote\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${p1.name.uppercase()} • LV ${masteryInfo.level} ${masteryInfo.rank.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = rankColor
                                )
                                if (masteryXpAwarded > 0) {
                                    Text(
                                        text = "+${masteryXpAwarded} XP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = EmeraldGuard
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(tokens.background, RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(masteryInfo.progressFraction)
                                        .background(rankColor, RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Minimal 3x2 Telemetry Matrix (faster to scan than 5 stacked rows)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TelemetryChip("DAMAGE", "${telemetry.p1DamageDealt.toInt()}", AetherCyan, Modifier.weight(1f))
                        TelemetryChip("COMBO", "${telemetry.p1MaxCombo}x", SolarGold, Modifier.weight(1f))
                        TelemetryChip("ACCURACY", "$accuracyPercent%", EmeraldGuard, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TelemetryChip("PARRIES", "${telemetry.p1PerfectBlocks}", EmeraldGuard, Modifier.weight(1f))
                        TelemetryChip("COUNTERS", "${telemetry.p1CounterHits}", SolarGold, Modifier.weight(1f))
                        TelemetryChip("SPECIALS", "${telemetry.p1SpecialsHit}/${telemetry.p1SpecialsUsed}", p1.accentColor, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = tokens.elevated.copy(alpha = 0.72f),
                        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.48f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "GRABS ${telemetry.p1GrabsLanded} • EX ${telemetry.p1ExSpecialsUsed} • BLOCKS ${telemetry.p1BlocksSucceeded} • WHIFFS ${telemetry.p1WhiffedAttacks}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TelemetryChip(
                        label = "OPP (${p2.name.uppercase()}) HABITS",
                        value = "${telemetry.p2SpecialsHit}/${telemetry.p2SpecialsUsed} SP • ${telemetry.p2BlocksSucceeded} BLK • ${telemetry.p2WhiffedAttacks} WHF",
                        accent = CrimsonStrike,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!telemetry.isSpectatorMode) {
                        val instantTip = remember(telemetry, accuracyPercent) {
                            computeInstantCoachingTip(telemetry, accuracyPercent)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = tokens.accentPrimary.copy(alpha = 0.08f),
                            border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.42f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_match_instant_tip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Instant coaching tip",
                                    tint = tokens.accentPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = instantTip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textPrimary.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (previousTelemetry != null) {
                            val delta = remember(telemetry, previousTelemetry) {
                                com.example.model.MatchDeltaSummary.compute(telemetry, previousTelemetry)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = if (delta.hasImprovement) EmeraldGuard.copy(alpha = 0.10f) else tokens.elevated.copy(alpha = 0.78f),
                                border = BorderStroke(0.5.dp, if (delta.hasImprovement) EmeraldGuard.copy(alpha = 0.55f) else tokens.outline.copy(alpha = 0.50f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_match_delta_strip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "VS LAST",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (delta.hasImprovement) EmeraldGuard else tokens.textSecondary
                                    )
                                    val dmgStr = "${if (delta.damageDelta >= 0) "+" else ""}${delta.damageDelta} DMG"
                                    val cmbStr = "${if (delta.maxComboDelta >= 0) "+" else ""}${delta.maxComboDelta} CMB"
                                    val prryStr = "${if (delta.perfectBlockDelta >= 0) "+" else ""}${delta.perfectBlockDelta} PRY"
                                    val whfStr = "${if (delta.whiffRateDeltaPct >= 0) "+" else ""}${delta.whiffRateDeltaPct}% WHF"
                                    Text(
                                        text = "$dmgStr • $cmbStr • $prryStr • $whfStr",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        val prescribedDrill = remember(telemetry) {
                            com.example.model.TrainingDrillPrescription.recommend(telemetry)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("post_match_prescribed_drill_button")
                                .clickable { onLaunchPrescribedDrill(prescribedDrill.preset) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FitnessCenter,
                                        contentDescription = "Launch prescribed training drill",
                                        tint = VioletPlasma,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = prescribedDrill.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = VioletPlasma,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = prescribedDrill.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "TRAIN →",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = tokens.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = when {
                            telemetry.gameMode == GameMode.TOURNAMENT -> onViewBracket
                            telemetry.gameMode == GameMode.CHALLENGE_TOWER && telemetry.p1Won && activeTowerFloorNumber >= com.example.model.ChallengeTowerCatalog.floors.size -> onOpenTower
                            else -> onRematchOrNext
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                telemetry.isSpectatorMode -> VioletPlasma
                                isArcadeNext || telemetry.gameMode == GameMode.TOURNAMENT || (telemetry.gameMode == GameMode.CHALLENGE_TOWER && telemetry.p1Won) -> SolarGold
                                isSurvivalWin -> EmeraldGuard
                                else -> AetherCyan
                            },
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .menuFocusableCard(accent = Color.White, shape = RoundedCornerShape(10.dp))
                            .testTag("post_match_rematch_button")
                    ) {
                        Icon(
                            if (telemetry.gameMode == GameMode.TOURNAMENT || telemetry.gameMode == GameMode.CHALLENGE_TOWER) Icons.Filled.EmojiEvents else Icons.Filled.Refresh,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                telemetry.isSpectatorMode -> "RUN EXHIBITION AGAIN"
                                telemetry.gameMode == GameMode.TOURNAMENT -> "VIEW BRACKET"
                                telemetry.gameMode == GameMode.CHALLENGE_TOWER && telemetry.p1Won && activeTowerFloorNumber < com.example.model.ChallengeTowerCatalog.floors.size -> "NEXT FLOOR (${activeTowerFloorNumber + 1})"
                                telemetry.gameMode == GameMode.CHALLENGE_TOWER && telemetry.p1Won -> "TOWER LADDER"
                                telemetry.gameMode == GameMode.CHALLENGE_TOWER -> "RETRY FLOOR $activeTowerFloorNumber"
                                isArcadeNext -> "NEXT ARCADE CHALLENGER"
                                isArcadeChampion -> "NEW ARCADE RUN"
                                telemetry.gameMode == GameMode.ARCADE && !telemetry.p1Won -> "RETRY ARCADE"
                                isSurvivalWin -> stringResource(R.string.post_survival_next_cta)
                                isSurvival -> stringResource(R.string.post_survival_retry_cta)
                                else -> "REMATCH"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (telemetry.gameMode == GameMode.CHALLENGE_TOWER) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (activeTowerFloorNumber < com.example.model.ChallengeTowerCatalog.floors.size && telemetry.p1Won) {
                                OutlinedButton(
                                    onClick = onOpenTower,
                                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.56f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("post_tower_ladder_button")
                                ) {
                                    Text("TOWER LADDER", style = MaterialTheme.typography.labelSmall, color = SolarGold, maxLines = 1)
                                }
                            }
                            if (isDailyTowerBounty) {
                                OutlinedButton(
                                    onClick = onRetryTowerBounty,
                                    border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.60f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("post_retry_bounty_button")
                                ) {
                                    Text("RETRY BOUNTY", style = MaterialTheme.typography.labelSmall, color = AetherCyan, maxLines = 1)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPracticeMatchup,
                            border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.56f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .menuFocusableCard(accent = EmeraldGuard, shape = RoundedCornerShape(10.dp))
                                .testTag("post_match_train_button")
                        ) {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = "Drill matchup in training", modifier = Modifier.size(15.dp), tint = EmeraldGuard)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("DRILL", style = MaterialTheme.typography.labelSmall, color = EmeraldGuard, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onCharacterSelect,
                            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .menuFocusableCard(accent = tokens.accentPrimary, shape = RoundedCornerShape(10.dp))
                                .testTag("post_match_roster_button")
                        ) {
                            Icon(Icons.Filled.People, contentDescription = "Select fighters", modifier = Modifier.size(15.dp), tint = tokens.textPrimary)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("FIGHTERS", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onMainMenu,
                            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(10.dp))
                                .testTag("post_match_menu_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = "Return to main menu", modifier = Modifier.size(15.dp), tint = tokens.textPrimary)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("MENU", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            }
        }

        val coachCard: @Composable (Modifier) -> Unit = { cardModifier ->
            Surface(
                color = tokens.surface.copy(alpha = 0.92f),
                border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.42f)),
                shape = MaterialTheme.shapes.medium,
                modifier = cardModifier
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Coach",
                            tint = tokens.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "AI FIGHT COACH",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Deep Matchup & Telemetry Strategy",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onSaveReplay(matchGrade) },
                            enabled = !replaySaved,
                            border = BorderStroke(
                                0.5.dp,
                                if (replaySaved) EmeraldGuard.copy(alpha = 0.65f) else AetherCyan.copy(alpha = 0.65f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("post_save_replay_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = stringResource(
                                    if (replaySaved) R.string.replay_saved_badge else R.string.replay_save_cta
                                ),
                                tint = if (replaySaved) EmeraldGuard else AetherCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (replaySaved) R.string.replay_saved_badge else R.string.replay_save_cta
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (replaySaved) EmeraldGuard else AetherCyan,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (sharingRecap) return@OutlinedButton
                                sharingRecap = true
                                val cardData = RecapCardData(
                                    telemetry = telemetry,
                                    matchGrade = matchGrade,
                                    accuracyPercent = accuracyPercent,
                                    callsign = playerCallsign,
                                    titleLabel = playerTitleLabel,
                                    score = if (completedArcadeScore > 0) completedArcadeScore else arcadeProgress.score,
                                    tournamentCrowns = tournamentCrowns
                                )
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        shareMatchRecapCard(context, cardData)
                                    }
                                    sharingRecap = false
                                }
                            },
                            enabled = !sharingRecap,
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("post_share_recap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share match recap card",
                                tint = SolarGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "SHARE",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarGold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenPosterStudio(matchGrade, isArcadeChampion) },
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("post_match_poster_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Create AI match poster",
                                tint = VioletPlasma,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "POSTER",
                                style = MaterialTheme.typography.labelSmall,
                                color = VioletPlasma,
                                maxLines = 1
                            )
                        }
                        if (coachState is CoachUiState.Error) {
                            OutlinedButton(
                                onClick = { onAnalyzeMatch(telemetry) },
                                border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.78f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("coach_retry_button")
                            ) {
                                Text("RETRY", style = MaterialTheme.typography.labelSmall, color = CrimsonStrike)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Streaming / Conversation body
                val scrollState = rememberScrollState()
                val coachScrollKey = when (coachState) {
                    is CoachUiState.Streaming -> coachState.messages.size to coachState.text.length
                    is CoachUiState.Success -> coachState.messages.size to -1
                    is CoachUiState.Error -> coachState.messages.size to -2
                    else -> 0 to 0
                }
                LaunchedEffect(coachScrollKey) {
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(tokens.elevated.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val existingMessages: List<CoachMessage> = when (coachState) {
                            is CoachUiState.Streaming -> coachState.messages
                            is CoachUiState.Success -> coachState.messages
                            is CoachUiState.Error -> coachState.messages
                            else -> emptyList()
                        }

                        existingMessages.forEach { msg ->
                            Surface(
                                color = if (msg.isUser) tokens.accentPrimary.copy(alpha = 0.14f) else tokens.surface.copy(alpha = 0.90f),
                                border = BorderStroke(
                                    0.5.dp,
                                    if (msg.isUser) tokens.accentPrimary.copy(alpha = 0.42f) else tokens.outline.copy(alpha = 0.48f)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (msg.isUser) "You: ${msg.text}" else msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        when (coachState) {
                            is CoachUiState.Idle, is CoachUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = tokens.accentPrimary,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Analyzing matchup frame habits & telemetry...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                            is CoachUiState.Streaming -> {
                                Surface(
                                    color = tokens.surface.copy(alpha = 0.90f),
                                    border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = coachState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            is CoachUiState.Error -> {
                                Surface(
                                    color = CrimsonStrike.copy(alpha = 0.14f),
                                    border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.72f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = coachState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CrimsonStrike,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            is CoachUiState.Success -> Unit
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Contextual AI Coach quick-prompt pills (>= 48dp accessible touch targets)
                val coachBusy = coachState is CoachUiState.Loading || coachState is CoachUiState.Streaming
                val defenseLabel = stringResource(R.string.coach_prompt_defense)
                val antiAirLabel = stringResource(R.string.coach_prompt_antiair)
                val quickPrompts = listOf(
                    "Counter ${p2.signatureSpecialName}" to "How do I punish or sidestep ${p2.name}'s ${p2.signatureSpecialName} after taking ${telemetry.p2DamageDealt.toInt()} DMG?",
                    "Best EX route" to "What is the optimal EX Special combo or counter-hit route for ${p1.name} in this matchup?",
                    "Fix my whiffs" to "I had ${telemetry.p1WhiffedAttacks} whiffed attacks and ${telemetry.p1PerfectBlocks} parries—what spacing drill should I run next?",
                    defenseLabel to "I had ${telemetry.p1BlocksSucceeded} blocks and ${telemetry.p1PerfectBlocks} perfect parries—how do I tighten my guard and avoid guard breaks against ${p2.name}?",
                    antiAirLabel to "When should I use Low Sweep (Down+J/K) versus Anti-Air Launcher (Up+L) against ${p2.name} in this matchup?"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPrompts.forEachIndexed { idx, (pillLabel, fullPrompt) ->
                        Surface(
                            color = tokens.elevated.copy(alpha = 0.86f),
                            border = BorderStroke(0.5.dp, if (coachBusy) tokens.outline.copy(alpha = 0.40f) else tokens.accentPrimary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("coach_quick_pill_$idx")
                                .clickable(enabled = !coachBusy) { onAskFollowUp(fullPrompt) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = pillLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (coachBusy) tokens.textSecondary else tokens.accentPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Follow-up strategy question bar
                val submitFollowUp = {
                    if (!coachBusy && followUpText.isNotBlank()) {
                        onAskFollowUp(followUpText.trim())
                        followUpText = ""
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = followUpText,
                        onValueChange = { followUpText = it },
                        placeholder = {
                            Text(
                                text = "Ask Coach how to counter ${p2.signatureSpecialName}...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitFollowUp() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accentPrimary,
                            unfocusedBorderColor = tokens.outline,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_followup_input")
                    )
                    IconButton(
                        onClick = submitFollowUp,
                        enabled = !coachBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .background(tokens.accentPrimary, RoundedCornerShape(10.dp))
                            .testTag("coach_followup_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send question to AI Coach",
                            tint = ObsidianVoid
                        )
                    }
                }
            }
            }
        }

        if (stackPanes) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                summaryCard(Modifier.fillMaxWidth(), true)
                coachCard(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 380.dp, max = 520.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                summaryCard(
                    Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    false
                )
                coachCard(
                    Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.elevated.copy(alpha = 0.84f),
        border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.50f)),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = accent, maxLines = 1)
        }
    }
}

internal fun computeMatchAccuracyPercent(telemetry: MatchTelemetry): Int {
    val totalHits = telemetry.p1LightHits + telemetry.p1HeavyHits + telemetry.p1SpecialsHit + telemetry.p1GrabsLanded
    val totalAttempts = totalHits + telemetry.p1WhiffedAttacks
    return if (totalAttempts > 0) ((totalHits * 100f) / totalAttempts).toInt().coerceIn(0, 100) else 0
}

internal fun computeMatchGrade(telemetry: MatchTelemetry): String {
    var score = if (telemetry.p1Won) 55 else 20
    score += (telemetry.p1RoundsWon - telemetry.p2RoundsWon).coerceIn(-2, 2) * 8
    score += (telemetry.p1MaxCombo * 4).coerceAtMost(20)
    score += (telemetry.p1PerfectBlocks * 6).coerceAtMost(12)
    score += (telemetry.p1CounterHits * 4).coerceAtMost(12)
    val accuracy = computeMatchAccuracyPercent(telemetry)
    score += when {
        accuracy >= 70 -> 10
        accuracy >= 50 -> 5
        else -> 0
    }
    return when {
        telemetry.p1Won && score >= 90 -> "S"
        score >= 70 -> "A"
        score >= 48 -> "B"
        else -> "C"
    }
}

internal fun computePlaystyleTag(telemetry: MatchTelemetry): String {
    val accuracy = computeMatchAccuracyPercent(telemetry)
    return when {
        telemetry.p1PerfectBlocks >= 3 -> "PARRY MASTER"
        telemetry.p1MaxCombo >= 6 -> "COMBO SPECIALIST"
        telemetry.p1CounterHits >= 3 -> "COUNTER PUNCHER"
        telemetry.p1ExSpecialsUsed >= 2 || telemetry.p1SpecialsHit >= 4 -> "PRESSURE ENGINE"
        telemetry.p1BlocksSucceeded >= 5 && accuracy >= 55 -> "IRON GUARD"
        telemetry.p1GrabsLanded >= 3 -> "GRAPPLER"
        accuracy >= 70 -> "SNIPER"
        else -> "ALL-ROUNDER"
    }
}

internal fun computeInstantCoachingTip(telemetry: MatchTelemetry, accuracyPercent: Int): String {
    return when {
        telemetry.p1WhiffedAttacks >= 8 && accuracyPercent < 50 ->
            "TIP: Tighten spacing before committing to heavy swings (${telemetry.p1WhiffedAttacks} whiffs)."
        telemetry.p1BlocksSucceeded == 0 && !telemetry.p1Won ->
            "TIP: Hold guard more on wake-up and look for parry timing windows."
        telemetry.p2WhiffedAttacks >= 6 && telemetry.p1CounterHits == 0 ->
            "TIP: Opponent whiffed ${telemetry.p2WhiffedAttacks}x—punish recovery with a quick combo starter."
        telemetry.p1GrabsLanded == 0 && telemetry.p2BlocksSucceeded >= 4 ->
            "TIP: Mix in throws to crack high guard (${telemetry.p2BlocksSucceeded} blocks)."
        telemetry.p1MaxCombo <= 2 && telemetry.p1DamageDealt > 0f ->
            "TIP: Chain Light → Heavy → Special to push combo scaling past 3 hits."
        telemetry.p1PerfectBlocks >= 2 ->
            "TIP: Sharp parries (${telemetry.p1PerfectBlocks})—convert them immediately with an EX punish."
        else ->
            "TIP: Balanced match—save EX meter for whiff punishes and corner carry."
    }
}

