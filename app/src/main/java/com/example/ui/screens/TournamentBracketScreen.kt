package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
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
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import com.example.model.BackdropGradientStyle
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.TextSecondary

@Composable
fun TournamentBracketScreen(
    bracket: TournamentBracketState,
    tournamentCrowns: Int,
    customPortraits: Map<String, Bitmap>,
    onFightNext: () -> Unit,
    onNewBracket: () -> Unit,
    onToggleBestOfFinal: (Boolean) -> Unit = {},
    championStreak: Int = 0,
    bestChampionStreak: Int = 0,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activeMatch = remember(bracket) { bracket.currentPlayerMatch() }
    val bannerRes = remember { BundledArtCatalog.tournamentBannerRes() }
    val seedCode = remember(bracket.seed) { com.example.model.formatTournamentSeedCode(bracket.seed) }
    val shareBracket: () -> Unit = {
        val recapText = TournamentBracketRecapFormatter.buildShareText(bracket, tournamentCrowns) +
            "\nSeed Code: $seedCode • Champion Streak: $championStreak (Best $bestChampionStreak)"
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, recapText)
            }
            context.startActivity(Intent.createChooser(intent, "Share Tournament Bracket"))
        }
    }

    val tokens = LocalThemeTokens.current
    val globalBackdrop = LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.TOURNAMENT_BRACKET)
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

    Box(modifier = Modifier.fillMaxSize().background(tokens.background)) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(id = bannerRes) else null
        AsyncImage(
            model = bannerRes,
            contentDescription = "Tournament arena banner backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = bgModifier
        )
        val veilBrush = when (globalBackdrop.gradientStyle) {
            BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
                0.0f to tokens.background.copy(alpha = (veilAlpha * 0.80f).coerceIn(0.18f, 0.98f)),
                0.5f to tokens.background.copy(alpha = (veilAlpha * 0.72f).coerceIn(0.16f, 0.96f)),
                1.0f to tokens.background.copy(alpha = (veilAlpha + 0.10f).coerceIn(0.32f, 0.99f))
            )
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.18f else 0.15f),
                    tokens.background.copy(alpha = veilAlpha),
                    tokens.background.copy(alpha = (veilAlpha + 0.10f).coerceIn(0.32f, 0.99f))
                ),
                start = Offset(0f, 0f),
                end = Offset(1400f, 1200f)
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (veilAlpha * 0.84f).coerceIn(0.20f, 0.98f)),
                    tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.42f, 0.99f))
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
                            tint = tokens.textPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "TOURNAMENT",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                bracket.championWon -> "Champion • Score ${bracket.totalScore}"
                                bracket.eliminated -> "Out in ${bracket.currentRound.label} • ${bracket.totalScore}"
                                else -> "8-Fighter Bracket • ${bracket.currentRound.label}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bracket.championWon) SolarGold else if (bracket.eliminated) CrimsonStrike else tokens.accentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            val activeOrdinal = if (bracket.championWon) 3 else bracket.currentRound.ordinal
                            listOf("QF", "SF", "FINAL").forEachIndexed { idx, tag ->
                                val cleared = idx < activeOrdinal
                                val current = idx == activeOrdinal && !bracket.eliminated
                                val dotColor = when {
                                    cleared -> EmeraldGuard
                                    current -> SolarGold
                                    else -> tokens.outline.copy(alpha = 0.65f)
                                }
                                Text(
                                    text = if (cleared) "● $tag" else if (current) "◉ $tag" else "○ $tag",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = dotColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (bestChampionStreak > 0 || championStreak > 0) {
                        Surface(
                            color = EmeraldGuard.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.58f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("tournament_streak_badge")
                        ) {
                            Text(
                                text = "STREAK $championStreak (BEST $bestChampionStreak)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = EmeraldGuard,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Surface(
                        color = SolarGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.58f)),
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
            }
            var seedCopied by remember(seedCode) { mutableStateOf(false) }
            val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
            Surface(
                color = if (seedCopied) EmeraldGuard.copy(alpha = 0.18f) else tokens.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, if (seedCopied) EmeraldGuard else tokens.accentPrimary.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tournament_seed_badge")
                    .clickable {
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(seedCode))
                        seedCopied = true
                    }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(
                        text = if (seedCopied) "COPIED $seedCode ✓" else "SEED: $seedCode • TAP TO COPY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (seedCopied) EmeraldGuard else tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                                color = tokens.textPrimary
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
                    border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.72f)),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tournament_share_bracket_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share bracket recap", modifier = Modifier.size(16.dp), tint = tokens.accentPrimary)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("SHARE", style = MaterialTheme.typography.labelLarge, color = tokens.accentPrimary, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onToggleBestOfFinal(!bracket.bestOfFinal) },
                    border = BorderStroke(
                        1.dp,
                        if (bracket.bestOfFinal) SolarGold.copy(alpha = 0.9f) else tokens.outline
                    ),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tournament_bo5_toggle_button")
                ) {
                    Text(
                        text = if (bracket.bestOfFinal) "FINAL: BO5" else "FINAL: BO3",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (bracket.bestOfFinal) SolarGold else tokens.textPrimary,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onNewBracket,
                    border = BorderStroke(1.dp, tokens.outline),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tournament_new_bracket_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = tokens.textPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("NEW", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                }
                if (activeMatch != null) {
                    Button(
                        onClick = onFightNext,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (bracket.currentRound == TournamentRound.FINAL) SolarGold else tokens.accentPrimary,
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
    val tokens = LocalThemeTokens.current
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
            color = if (isFinalColumn) SolarGold else tokens.accentPrimary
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
                    color = tokens.surface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, tokens.outline.copy(alpha = 0.6f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "TBD",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = tokens.textSecondary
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
    val tokens = LocalThemeTokens.current
    val a = remember(match.fighterAId) { FighterCatalog.byId(match.fighterAId) }
    val b = remember(match.fighterBId) { FighterCatalog.byId(match.fighterBId) }
    val stage = remember(match.stageId) { StageCatalog.byId(match.stageId) }
    val hasPlayer = match.contains(playerFighterId)
    val borderColor = when {
        isActive && isFinal -> SolarGold
        isActive -> tokens.accentPrimary
        hasPlayer && match.winnerId == playerFighterId -> EmeraldGuard
        hasPlayer && match.isComplete -> CrimsonStrike
        else -> tokens.outline
    }
    Surface(
        color = if (isActive) tokens.elevated.copy(alpha = 0.96f) else tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isActive) "UP NEXT • ${stage.name.uppercase()}" else stage.name.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (isActive) borderColor else tokens.textSecondary,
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
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(tokens.outline.copy(alpha = 0.5f)))
            BracketSeedRow(
                fighter = b,
                isPlayer = b.id == playerFighterId,
                isWinner = match.winnerId == b.id,
                isEliminated = match.isComplete && match.winnerId != b.id,
                customPortraits = customPortraits
            )
            if (isActive) {
                val player = if (a.id == playerFighterId) a else b
                val opp = if (a.id == playerFighterId) b else a
                val hpDiff = player.maxHealth.toInt() - opp.maxHealth.toInt()
                val pwrDiff = player.statPower - opp.statPower
                val spdDiff = player.statSpeed - opp.statSpeed
                val fmt = { v: Int -> if (v >= 0) "+$v" else "$v" }
                Surface(
                    color = tokens.background.copy(alpha = 0.72f),
                    border = BorderStroke(0.5.dp, borderColor.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_active_tale_of_tape")
                ) {
                    Text(
                        text = "TAPE: HP ${fmt(hpDiff)} • PWR ${fmt(pwrDiff)} • SPD ${fmt(spdDiff)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = borderColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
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
    val tokens = LocalThemeTokens.current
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
                    isPlayer -> tokens.accentPrimary
                    else -> tokens.outline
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
                    isEliminated -> tokens.textSecondary.copy(alpha = 0.55f)
                    isWinner -> SolarGold
                    isPlayer -> tokens.accentPrimary
                    else -> tokens.textPrimary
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
                    color = tokens.elevated,
                    border = BorderStroke(0.8.dp, tokens.accentPrimary.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = aiStyle.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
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
