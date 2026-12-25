package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import android.content.Intent
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import com.example.model.TournamentBracketRecapFormatter
import com.example.model.rivalStyleForFighterId
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.BundledArtCatalog
import com.example.model.FighterCatalog
import com.example.model.StageCatalog
import com.example.model.TournamentBracketState
import com.example.model.TournamentMatch
import com.example.model.TournamentRound
import com.example.ui.components.FighterPortraitVisual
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
fun TournamentBracketScreen(
    bracket: TournamentBracketState,
    tournamentCrowns: Int,
    customPortraits: Map<String, Bitmap>,
    onFightNext: () -> Unit,
    onNewBracket: () -> Unit,
    onToggleBestOfFinal: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activeMatch = remember(bracket) { bracket.currentPlayerMatch() }
    val bannerRes = remember { BundledArtCatalog.tournamentBannerRes() }
    val shareBracket: () -> Unit = {
        val recapText = TournamentBracketRecapFormatter.buildShareText(bracket, tournamentCrowns)
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, recapText)
            }
            context.startActivity(Intent.createChooser(intent, "Share Tournament Bracket"))
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = bannerRes),
            contentDescription = "Tournament arena banner backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.86f),
                        0.5f to ObsidianVoid.copy(alpha = 0.78f),
                        1.0f to ObsidianVoid.copy(alpha = 0.94f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tournament_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to main menu",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "TOURNAMENT BRACKET",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                bracket.championWon -> "CHAMPION CROWNED • SCORE ${bracket.totalScore}"
                                bracket.eliminated -> "ELIMINATED IN ${bracket.currentRound.label} • SCORE ${bracket.totalScore}"
                                else -> "8-FIGHTER ELIMINATION • ${bracket.currentRound.label}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bracket.championWon) SolarGold else if (bracket.eliminated) CrimsonStrike else AetherCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = SolarGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("tournament_crowns_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Tournament crowns earned",
                            tint = SolarGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$tournamentCrowns CROWNS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolarGold
                        )
                    }
                }
            }

            // Champion or elimination banner
            if (bracket.championWon || bracket.eliminated) {
                val accent = if (bracket.championWon) SolarGold else CrimsonStrike
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tournament_outcome_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (bracket.championWon) {
                                    "${FighterCatalog.byId(bracket.playerFighterId).name.uppercase()} IS CHAMPION!"
                                } else {
                                    "RUN ENDED IN ${bracket.currentRound.label}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = accent
                            )
                            Text(
                                text = if (bracket.championWon) {
                                    "Crown recorded to your profile • Total Score ${bracket.totalScore}"
                                } else {
                                    "Start a fresh 8-fighter draw to chase the crown."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Responsive bracket tree
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val useColumns = maxWidth >= 680.dp
                if (useColumns) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BracketRoundColumn(
                            title = "QUARTERFINALS",
                            matches = bracket.quarterfinals,
                            playerFighterId = bracket.playerFighterId,
                            activeMatch = activeMatch,
                            customPortraits = customPortraits,
                            modifier = Modifier.weight(1f)
                        )
                        BracketRoundColumn(
                            title = "SEMIFINALS",
                            matches = bracket.semifinals,
                            placeholderCount = 2,
                            playerFighterId = bracket.playerFighterId,
                            activeMatch = activeMatch,
                            customPortraits = customPortraits,
                            modifier = Modifier.weight(1f)
                        )
                        BracketRoundColumn(
                            title = "GRAND FINAL",
                            matches = listOfNotNull(bracket.grandFinal),
                            placeholderCount = 1,
                            playerFighterId = bracket.playerFighterId,
                            activeMatch = activeMatch,
                            customPortraits = customPortraits,
                            isFinalColumn = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BracketRoundColumn(
                            title = "GRAND FINAL",
                            matches = listOfNotNull(bracket.grandFinal),
                            placeholderCount = 1,
                            playerFighterId = bracket.playerFighterId,
                            activeMatch = activeMatch,
                            customPortraits = customPortraits,
                            isFinalColumn = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        BracketRoundColumn(
                            title = "SEMIFINALS",
                            matches = bracket.semifinals,
                            placeholderCount = 2,
                            playerFighterId = bracket.playerFighterId,
                            activeMatch = activeMatch,
                            customPortraits = customPortraits,
                            modifier = Modifier.fillMaxWidth()
                        )
                        BracketRoundColumn(
                            title = "QUARTERFINALS",
                            matches = bracket.quarterfinals,
                            playerFighterId = bracket.playerFighterId,
                            activeMatch = activeMatch,
                            customPortraits = customPortraits,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Bottom action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = shareBracket,
                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tournament_share_bracket_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share bracket recap", modifier = Modifier.size(16.dp), tint = AetherCyan)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("SHARE", style = MaterialTheme.typography.labelLarge, color = AetherCyan, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onToggleBestOfFinal(!bracket.bestOfFinal) },
                    border = BorderStroke(
                        1.dp,
                        if (bracket.bestOfFinal) SolarGold.copy(alpha = 0.9f) else ObsidianOutline
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tournament_bo5_toggle_button")
                ) {
                    Text(
                        text = if (bracket.bestOfFinal) "FINAL: BO5" else "FINAL: BO3",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (bracket.bestOfFinal) SolarGold else Color.White,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onNewBracket,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tournament_new_bracket_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("NEW", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                if (activeMatch != null) {
                    Button(
                        onClick = onFightNext,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (bracket.currentRound == TournamentRound.FINAL) SolarGold else AetherCyan,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(min = 180.dp)
                            .testTag("tournament_fight_next_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        val oppName = FighterCatalog.byId(activeMatch.opponentOf(bracket.playerFighterId)).name.uppercase()
                        Text(
                            text = "FIGHT $oppName",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketRoundColumn(
    title: String,
    matches: List<TournamentMatch>,
    playerFighterId: String,
    activeMatch: TournamentMatch?,
    customPortraits: Map<String, Bitmap>,
    modifier: Modifier = Modifier,
    placeholderCount: Int = 0,
    isFinalColumn: Boolean = false
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp
            ),
            color = if (isFinalColumn) SolarGold else AetherCyan
        )
        if (matches.isNotEmpty()) {
            matches.forEach { match ->
                BracketMatchCard(
                    match = match,
                    playerFighterId = playerFighterId,
                    isActive = activeMatch != null &&
                        activeMatch.round == match.round &&
                        activeMatch.slotIndex == match.slotIndex,
                    isFinal = isFinalColumn,
                    customPortraits = customPortraits
                )
            }
        } else {
            repeat(placeholderCount) {
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "TBD",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketMatchCard(
    match: TournamentMatch,
    playerFighterId: String,
    isActive: Boolean,
    isFinal: Boolean,
    customPortraits: Map<String, Bitmap>
) {
    val a = remember(match.fighterAId) { FighterCatalog.byId(match.fighterAId) }
    val b = remember(match.fighterBId) { FighterCatalog.byId(match.fighterBId) }
    val stage = remember(match.stageId) { StageCatalog.byId(match.stageId) }
    val hasPlayer = match.contains(playerFighterId)
    val borderColor = when {
        isActive && isFinal -> SolarGold
        isActive -> AetherCyan
        hasPlayer && match.winnerId == playerFighterId -> EmeraldGuard
        hasPlayer && match.isComplete -> CrimsonStrike
        else -> ObsidianOutline
    }
    Surface(
        color = if (isActive) ObsidianElevated.copy(alpha = 0.96f) else ObsidianSurface.copy(alpha = 0.86f),
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isActive) "UP NEXT • ${stage.name.uppercase()}" else stage.name.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (isActive) borderColor else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BracketSeedRow(
                fighter = a,
                isPlayer = a.id == playerFighterId,
                isWinner = match.winnerId == a.id,
                isEliminated = match.isComplete && match.winnerId != a.id,
                customPortraits = customPortraits
            )
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ObsidianOutline.copy(alpha = 0.5f)))
            BracketSeedRow(
                fighter = b,
                isPlayer = b.id == playerFighterId,
                isWinner = match.winnerId == b.id,
                isEliminated = match.isComplete && match.winnerId != b.id,
                customPortraits = customPortraits
            )
        }
    }
}

@Composable
private fun BracketSeedRow(
    fighter: com.example.model.FighterSpec,
    isPlayer: Boolean,
    isWinner: Boolean,
    isEliminated: Boolean,
    customPortraits: Map<String, Bitmap>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            FighterPortraitVisual(
                fighter = fighter,
                customPortraits = customPortraits,
                size = 24.dp,
                borderColor = when {
                    isWinner -> SolarGold
                    isPlayer -> AetherCyan
                    else -> ObsidianOutline
                },
                borderWidth = 1.dp
            )
            Text(
                text = if (isPlayer) "${fighter.name.uppercase()} (YOU)" else fighter.name.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isWinner || isPlayer) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = when {
                    isEliminated -> TextSecondary.copy(alpha = 0.55f)
                    isWinner -> SolarGold
                    isPlayer -> AetherCyan
                    else -> Color.White
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isPlayer) {
                val aiStyle = rivalStyleForFighterId(fighter.id)
                Surface(
                    color = ObsidianElevated,
                    border = BorderStroke(0.8.dp, AetherCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = aiStyle.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = AetherCyan,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            if (isWinner) {
                Text(
                    text = "WIN",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black),
                    color = EmeraldGuard
                )
            }
        }
    }
}
