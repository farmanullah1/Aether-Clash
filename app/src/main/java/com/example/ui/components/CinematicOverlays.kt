package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.engine.AiFighterProfile
import com.example.model.Difficulty
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.HeadToHeadRecord
import com.example.model.StageSpec
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.accentColor
import com.example.ui.theme.badgeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Resolves a fighter portrait visual in priority order:
 * 1. User-saved custom AI Art Studio bitmap
 * 2. Pre-bundled high-resolution drawable (e.g., Seraph & Titan)
 * 3. Procedural vector [FighterPortraitEmblem]
 */
@Composable
fun FighterPortraitVisual(
    fighter: FighterSpec,
    customPortraits: Map<String, Bitmap>,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = fighter.accentColor,
    borderWidth: Dp = 1.5.dp
) {
    val customBitmap = customPortraits[fighter.id]
    val bundledRes = remember(fighter.id) { BundledArtCatalog.fighterPortraitRes(fighter.id) }
    when {
        customBitmap != null -> {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = "${fighter.name} custom portrait",
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(borderWidth, borderColor, CircleShape)
            )
        }
        bundledRes != null -> {
            val previewPainter = if (LocalInspectionMode.current) painterResource(id = bundledRes) else null
            AsyncImage(
                model = bundledRes,
                contentDescription = "${fighter.name} portrait",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(borderWidth, borderColor, CircleShape)
            )
        }
        else -> {
            FighterPortraitEmblem(
                fighter = fighter,
                modifier = modifier.size(size)
            )
        }
    }
}

@Composable
fun LaunchSplashOverlay(
    customKeyArt: Bitmap?,
    onFinished: () -> Unit
) {
    var completed by remember { mutableStateOf(false) }
    val finish = remember(onFinished) {
        {
            if (!completed) {
                completed = true
                onFinished()
            }
        }
    }
    BackHandler { finish() }

    val zoom = remember { Animatable(1.0f) }
    val titleAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            zoom.animateTo(1.06f, animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        }
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing))
        }
        launch {
            barProgress.animateTo(1f, animationSpec = tween(durationMillis = 1080, easing = LinearEasing))
        }
        delay(1150L)
        finish()
    }

    val cinemaDark = Color(0xFF070A12)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cinemaDark)
            .testTag("launch_splash_overlay")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = finish
            )
    ) {
        KeyArtBackdropImage(
            customKeyArt = customKeyArt,
            contentDescription = "Aether Clash android clash key art",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom.value
                    scaleY = zoom.value
                }
        )

        // Cinematic dark vignette scrim preserving clash focal impact
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to cinemaDark.copy(alpha = 0.86f),
                        0.46f to cinemaDark.copy(alpha = 0.44f),
                        1.0f to cinemaDark.copy(alpha = 0.24f)
                    )
                )
                .background(
                    Brush.verticalGradient(
                        0.0f to cinemaDark.copy(alpha = 0.42f),
                        0.55f to Color.Transparent,
                        1.0f to cinemaDark.copy(alpha = 0.88f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 36.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .graphicsLayer { alpha = titleAlpha.value },
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = SolarGold.copy(alpha = 0.14f),
                border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.52f)),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "ANDROID CLASH",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    ),
                    color = SolarGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "AETHER CLASH",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                ),
                color = Color.White,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(AetherCyan, Color.White, CrimsonStrike)
                        )
                    )
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "SERAPH VS TITAN • RUINED SECTOR",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp),
                color = Color.White.copy(alpha = 0.88f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 36.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "TAP TO ENTER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp
                ),
                color = AetherCyan.copy(alpha = 0.92f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.value.coerceIn(0f, 1f))
                        .background(Brush.horizontalGradient(listOf(AetherCyan, CrimsonStrike)))
                )
            }
        }
    }
}

@Composable
fun VsClashBannerOverlay(
    p1: FighterSpec,
    p2: FighterSpec,
    stage: StageSpec,
    gameMode: GameMode,
    arcadeStageIndex: Int,
    customKeyArt: Bitmap?,
    customPortraits: Map<String, Bitmap>,
    survivalWave: Int = 1,
    isP2Human: Boolean = false,
    survivalDifficulty: Difficulty = Difficulty.NORMAL,
    survivalTierEscalated: Boolean = false,
    headToHead: HeadToHeadRecord? = null,
    tournamentRoundLabel: String? = null,
    onFinished: () -> Unit
) {
    var completed by remember { mutableStateOf(false) }
    val finish = remember(onFinished) {
        {
            if (!completed) {
                completed = true
                onFinished()
            }
        }
    }
    BackHandler { finish() }

    val isFeaturedClash = remember(p1.id, p2.id, stage.id) {
        val fighters = setOf(p1.id, p2.id)
        fighters == BundledArtCatalog.FEATURED_FIGHTER_IDS && stage.id == BundledArtCatalog.FEATURED_STAGE_ID
    }
    val slide = remember { Animatable(0f) }
    val vsScale = remember { Animatable(0.25f) }
    val loadProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            slide.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            vsScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        launch {
            loadProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1040, easing = LinearEasing)
            )
        }
        delay(1100L)
        finish()
    }

    val tokens = LocalThemeTokens.current
    val cinemaDark = Color(0xFF070A12)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cinemaDark)
            .testTag("vs_clash_banner_overlay")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = finish
            )
    ) {
        if (customKeyArt != null) {
            Image(
                bitmap = customKeyArt.asImageBitmap(),
                contentDescription = "Pre-match versus clash banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1.02f + (1f - loadProgress.value) * 0.03f
                        scaleX = s
                        scaleY = s
                    }
            )
        } else {
            val vsBgRes = BundledArtCatalog.vsClashBgRes()
            val previewPainter = if (LocalInspectionMode.current) painterResource(id = vsBgRes) else null
            AsyncImage(
                model = vsBgRes,
                contentDescription = "Pre-match versus clash banner",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1.02f + (1f - loadProgress.value) * 0.03f
                        scaleX = s
                        scaleY = s
                    }
            )
        }

        // Cyan-left / crimson-right clash tint over dark scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cinemaDark.copy(alpha = 0.56f))
                .background(
                    Brush.horizontalGradient(
                        0.0f to AetherCyan.copy(alpha = 0.30f),
                        0.45f to cinemaDark.copy(alpha = 0.22f),
                        0.55f to cinemaDark.copy(alpha = 0.22f),
                        1.0f to CrimsonStrike.copy(alpha = 0.32f)
                    )
                )
        )

        // Diagonal clash slash spark line with kinetic embers
        val sparkProgress = loadProgress.value
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topX = size.width * 0.56f
            val bottomX = size.width * 0.44f
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, AetherCyan, Color.White, CrimsonStrike, Color.Transparent)
                ),
                start = Offset(topX, 0f),
                end = Offset(bottomX, size.height),
                strokeWidth = 4.dp.toPx()
            )
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, SolarGold.copy(alpha = 0.55f), Color.Transparent)
                ),
                start = Offset(topX + 8.dp.toPx(), 0f),
                end = Offset(bottomX + 8.dp.toPx(), size.height),
                strokeWidth = 1.5.dp.toPx()
            )
            for (i in 0..7) {
                val baseT = ((i * 0.13f) + sparkProgress * 0.55f) % 1f
                val sx = topX + (bottomX - topX) * baseT + kotlin.math.sin(baseT * 18f + i) * 18.dp.toPx()
                val sy = size.height * baseT
                val sparkColor = if (i % 2 == 0) AetherCyan else SolarGold
                drawCircle(
                    color = sparkColor.copy(alpha = (1f - kotlin.math.abs(baseT - 0.5f) * 1.9f).coerceIn(0f, 0.9f)),
                    radius = (2.2f + (i % 3) * 1.1f).dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top badges: Featured Clash + Mode / Arcade Stage
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFeaturedClash) {
                    Surface(
                        color = SolarGold.copy(alpha = 0.18f),
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.68f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "FEATURED CLASH",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp
                            ),
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                val modeText = when (gameMode) {
                    GameMode.ARCADE -> {
                        val stageNum = (arcadeStageIndex + 1).coerceIn(1, 4)
                        if (stageNum == 4) "ARCADE • FINAL BOSS (4/4)" else "ARCADE • STAGE $stageNum/4"
                    }
                    GameMode.SURVIVAL -> stringResource(
                        R.string.vs_banner_survival_tier,
                        survivalWave,
                        survivalDifficulty.label.uppercase()
                    )
                    GameMode.TOURNAMENT -> "TOURNAMENT • ${(tournamentRoundLabel ?: "BRACKET").uppercase()}"
                    GameMode.CHALLENGE_TOWER -> "CHALLENGE TOWER"
                    else -> gameMode.label.uppercase()
                }
                val isSurvival = gameMode == GameMode.SURVIVAL
                val isTournament = gameMode == GameMode.TOURNAMENT
                Surface(
                    color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.82f),
                    border = BorderStroke(
                        0.5.dp,
                        when {
                            isTournament -> SolarGold.copy(alpha = 0.72f)
                            isSurvival -> EmeraldGuard.copy(alpha = 0.72f)
                            else -> tokens.outline.copy(alpha = 0.62f)
                        }
                    ),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = modeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = when {
                            isTournament -> SolarGold
                            isSurvival -> EmeraldGuard
                            else -> tokens.textPrimary
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (headToHead != null && (headToHead.wins > 0 || headToHead.losses > 0)) {
                    Surface(
                        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.82f),
                        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.52f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("vs_banner_h2h_badge")
                    ) {
                        Text(
                            text = "RIVALRY ${headToHead.wins}W–${headToHead.losses}L",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = AetherCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isSurvival && survivalTierEscalated) {
                    Surface(
                        color = SolarGold.copy(alpha = 0.20f),
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.70f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("vs_banner_tier_up_badge")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.vs_banner_survival_tier_up,
                                survivalDifficulty.label.uppercase()
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            ),
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Center P1 vs P2 cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VsFighterBannerCard(
                    fighter = p1,
                    slotLabel = "PLAYER 1",
                    accent = AetherCyan,
                    alignEnd = false,
                    customPortraits = customPortraits,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            translationX = -size.width * 0.45f * (1f - slide.value)
                            alpha = slide.value.coerceIn(0f, 1f)
                        }
                )

                // Central VS emblem
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {
                            scaleX = vsScale.value
                            scaleY = vsScale.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = cinemaDark.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.85f)),
                        shape = CircleShape,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(SolarGold.copy(alpha = 0.28f), cinemaDark)
                                    )
                                )
                        ) {
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                VsFighterBannerCard(
                    fighter = p2,
                    slotLabel = when {
                        gameMode == GameMode.TRAINING -> "DUMMY"
                        isP2Human -> "PLAYER 2"
                        else -> "CPU"
                    },
                    accent = CrimsonStrike,
                    alignEnd = true,
                    customPortraits = customPortraits,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            translationX = size.width * 0.45f * (1f - slide.value)
                            alpha = slide.value.coerceIn(0f, 1f)
                        }
                )
            }

            // Bottom stage chip + animated loading bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.82f),
                    border = BorderStroke(0.5.dp, stage.badgeColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = "Arena",
                            tint = stage.badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stage.name.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "• ${stage.subtitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "LOADING ARENA • TAP TO SKIP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = Color.White.copy(alpha = 0.78f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(loadProgress.value.coerceIn(0f, 1f))
                            .background(Brush.horizontalGradient(listOf(AetherCyan, SolarGold, CrimsonStrike)))
                    )
                }
            }
        }
    }
}

@Composable
private fun VsFighterBannerCard(
    fighter: FighterSpec,
    slotLabel: String,
    accent: Color,
    alignEnd: Boolean,
    customPortraits: Map<String, Bitmap>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.82f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.58f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (alignEnd) {
                            listOf(Color.Transparent, accent.copy(alpha = 0.22f))
                        } else {
                            listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                        }
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
        ) {
            if (!alignEnd) {
                FighterPortraitVisual(
                    fighter = fighter,
                    customPortraits = customPortraits,
                    size = 70.dp,
                    borderColor = accent,
                    borderWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    ),
                    color = accent
                )
                Text(
                    text = fighter.name.uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val archetype = remember(fighter.specialStyle) {
                    AiFighterProfile.forStyle(fighter.specialStyle).archetypeLabel.uppercase()
                }
                Text(
                    text = "${fighter.style.uppercase()} • $archetype",
                    style = MaterialTheme.typography.labelSmall,
                    color = fighter.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.94f else 0.84f),
                    border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = SolarGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = fighter.signatureSpecialName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SolarGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (alignEnd) {
                Spacer(modifier = Modifier.width(12.dp))
                FighterPortraitVisual(
                    fighter = fighter,
                    customPortraits = customPortraits,
                    size = 70.dp,
                    borderColor = accent,
                    borderWidth = 2.dp
                )
            }
        }
    }
}

@Composable
internal fun KeyArtBackdropImage(
    customKeyArt: Bitmap?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (customKeyArt != null) {
        Image(
            bitmap = customKeyArt.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val heroRes = BundledArtCatalog.heroKeyArtRes()
        val previewPainter = if (LocalInspectionMode.current) painterResource(id = heroRes) else null
        AsyncImage(
            model = heroRes,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}
