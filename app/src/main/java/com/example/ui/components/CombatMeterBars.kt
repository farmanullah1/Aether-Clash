package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gl.ProjectedFloatingText
import com.example.model.ActionType
import com.example.model.CombatFrameDataCatalog
import com.example.model.CombatSnapshot
import com.example.model.FighterState
import com.example.model.MatchPhase
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalCombatColors
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SkyGuard
import com.example.ui.theme.SolarGold
import kotlin.math.roundToInt
import kotlin.math.sin

data class TimedFloatingText(
    val projected: ProjectedFloatingText,
    val createdAtMs: Long,
    val expiresAtMs: Long
)

private val LeftSkewedBarShape = GenericShape { size, _ ->
    val slant = (size.height * 0.45f).coerceAtMost(size.width * 0.15f)
    moveTo(slant, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - slant, size.height)
    lineTo(0f, size.height)
    close()
}

private val RightSkewedBarShape = GenericShape { size, _ ->
    val slant = (size.height * 0.45f).coerceAtMost(size.width * 0.15f)
    moveTo(0f, 0f)
    lineTo(size.width - slant, 0f)
    lineTo(size.width, size.height)
    lineTo(slant, size.height)
    close()
}

@Composable
fun FighterStatusBar(
    state: FighterState,
    isLeft: Boolean,
    ultScale: Float,
    frameTick: Long,
    modifier: Modifier = Modifier,
    customPortraits: Map<String, Bitmap> = emptyMap(),
    roundsToWin: Int = 2
) {
    val combatColors = LocalCombatColors.current
    val tokens = LocalThemeTokens.current
    val barColor = if (isLeft) combatColors.p1Bar else combatColors.p2Bar
    val barShape = if (isLeft) LeftSkewedBarShape else RightSkewedBarShape
    val lowGuardWarning = state.guardMeter < 35f && state.action != ActionType.GUARD_BREAK
    val guardShakeX = if (lowGuardWarning && state.action == ActionType.BLOCK) {
        (sin(frameTick * 1.4f) * 2.5f).dp
    } else {
        0.dp
    }
    val lowHealth = state.healthFraction in 0.001f..0.28f
    val hpBorderAlpha = if (lowHealth) {
        (0.55f + (ultScale - 0.96f) * 4f).coerceIn(0.45f, 1.0f)
    } else {
        0.45f
    }
    val hpBorderColor = if (lowHealth) CrimsonStrike.copy(alpha = hpBorderAlpha) else barColor.copy(alpha = 0.45f)
    val portraitAlert = state.action == ActionType.GUARD_BREAK || lowHealth
    val portraitBorderColor = when {
        portraitAlert -> CrimsonStrike.copy(alpha = hpBorderAlpha.coerceAtLeast(0.75f))
        state.isUltimateReady -> SolarGold
        else -> barColor.copy(alpha = 0.85f)
    }
    val portraitBorderWidth = if (portraitAlert || state.isUltimateReady) 2.dp else 1.5.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isLeft) {
            FighterPortraitVisual(
                fighter = state.fighter,
                customPortraits = customPortraits,
                size = 46.dp,
                borderColor = portraitBorderColor,
                borderWidth = portraitBorderWidth,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag("hud_p1_portrait")
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (isLeft) Alignment.Start else Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLeft) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.fighter.name.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "${state.health.toInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (lowHealth) CrimsonStrike else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                    RoundPips(wins = state.roundsWon, accent = SolarGold, roundsToWin = roundsToWin)
                } else {
                    RoundPips(wins = state.roundsWon, accent = SolarGold, roundsToWin = roundsToWin)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        Text(
                            text = "${state.health.toInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (lowHealth) CrimsonStrike else tokens.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = state.fighter.name.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

        // Health bar honoring user-selected HealthBarStyle (Classic, Slim, Tactical)
        val healthBarStyle = com.example.ui.theme.LocalUiCustomization.current.hud.healthBarStyle
        val hpBarHeight = when (healthBarStyle) {
            com.example.model.HealthBarStyle.CLASSIC -> 17.dp
            com.example.model.HealthBarStyle.SLIM -> 11.dp
            com.example.model.HealthBarStyle.TACTICAL -> 22.dp
        }
        val hpBorderWidth = when {
            lowHealth -> 1.25.dp
            healthBarStyle == com.example.model.HealthBarStyle.TACTICAL -> 1.dp
            else -> 0.5.dp
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(hpBarHeight)
                .clip(barShape)
                .background(tokens.background.copy(alpha = 0.88f))
                .border(hpBorderWidth, hpBorderColor, barShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.trailingHealthFraction)
                    .fillMaxHeight()
                    .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .background(SolarGold.copy(alpha = 0.78f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.healthFraction)
                    .fillMaxHeight()
                    .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isLeft) {
                                listOf(barColor.copy(alpha = 0.78f), barColor)
                            } else {
                                listOf(barColor, barColor.copy(alpha = 0.78f))
                            }
                        )
                    )
            )
            // Subtle top glass sheen hairline for crisp arcade depth
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.healthFraction)
                    .height(2.dp)
                    .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                    .background(Color.White.copy(alpha = 0.24f))
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Stamina + EX/Ultimate Meter with 35% EX divider tick
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val lowStamina = state.stamina < 18f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(barShape)
                    .background(tokens.background.copy(alpha = 0.84f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(state.staminaFraction)
                        .fillMaxHeight()
                        .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                        .background(if (lowStamina) SolarGold else EmeraldGuard)
                )
            }
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tokens.background.copy(alpha = 0.86f))
            ) {
                val meterColor = when {
                    state.isUltimateReady -> combatColors.meter
                    state.isExReady -> SkyGuard
                    else -> combatColors.p1Bar.copy(alpha = 0.65f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(state.ultimateFraction)
                        .fillMaxHeight()
                        .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                        .background(meterColor)
                )
                // 35% EX Special threshold tick
                val exTickFrac = CombatFrameDataCatalog.EX_SPECIAL_METER_COST / 100f
                val exTickOffsetDp = if (isLeft) (78f * exTickFrac).dp else (78f * (1f - exTickFrac)).dp
                Box(
                    modifier = Modifier
                        .offset(x = exTickOffsetDp - 1.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.85f))
                )
                // 50% Aether Burst threshold tick
                val burstTickFrac = CombatFrameDataCatalog.AETHER_BURST_METER_COST / 100f
                val burstTickOffsetDp = if (isLeft) (78f * burstTickFrac).dp else (78f * (1f - burstTickFrac)).dp
                Box(
                    modifier = Modifier
                        .offset(x = burstTickOffsetDp - 1.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(SolarGold.copy(alpha = 0.9f))
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Guard Gauge bar with low-guard warning color & shake
        val guardColor = when {
            state.guardMeter < 35f -> CrimsonStrike
            state.guardMeter < 65f -> SolarGold
            else -> SkyGuard
        }
        Box(
            modifier = Modifier
                .offset(x = guardShakeX)
                .fillMaxWidth(0.55f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tokens.background.copy(alpha = 0.84f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.guardFraction)
                    .fillMaxHeight()
                    .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .background(guardColor)
            )
        }

        if (state.action == ActionType.GUARD_BREAK) {
            Text(
                text = "GUARD BROKEN!",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = CrimsonStrike,
                modifier = Modifier.padding(top = 2.dp)
            )
        } else if (state.isUltimateReady) {
            Text(
                text = "ULTIMATE READY",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SolarGold,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .scale(ultScale)
            )
        } else if (state.isBurstReady) {
            Text(
                text = "EX & BURST READY",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary,
                modifier = Modifier.padding(top = 1.dp)
            )
        } else if (state.isExReady) {
            Text(
                text = "EX READY",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
        }
        if (!isLeft) {
            FighterPortraitVisual(
                fighter = state.fighter,
                customPortraits = customPortraits,
                size = 46.dp,
                borderColor = portraitBorderColor,
                borderWidth = portraitBorderWidth,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag("hud_p2_portrait")
            )
        }
    }
}

@Composable
fun RoundPips(wins: Int, accent: Color, roundsToWin: Int = 2) {
    val tokens = LocalThemeTokens.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until roundsToWin.coerceAtLeast(1)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        if (i < wins) accent else tokens.elevated,
                        CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = if (i < wins) tokens.textPrimary.copy(alpha = 0.85f) else tokens.outline,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
fun ComboBadge(count: Int, accent: Color, damage: Int = 0) {
    val tokens = LocalThemeTokens.current
    val scale by animateFloatAsState(
        targetValue = 1f + ((count.coerceAtMost(8) - 2) * 0.03f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "combo_pop"
    )
    val badgeText = if (damage > 0) "$count HIT • $damage DMG" else "$count HIT COMBO!"
    Surface(
        color = tokens.surface.copy(alpha = 0.88f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.scale(scale)
    ) {
        Text(
            text = badgeText,
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CombatImpactCallout(
    snapshot: CombatSnapshot,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val visible = snapshot.calloutText != null && snapshot.calloutFrames > 0
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            initialScale = 0.68f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        ) + fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val text = snapshot.calloutText.orEmpty()
        val accent = when {
            "COUNTER" in text || "CLASH" in text || "PERFECT" in text || "WALL" in text -> SolarGold
            "PARRY" in text -> EmeraldGuard
            "BURST" in text || "EX" in text || "TECH" in text || "LAB RESET" in text -> tokens.accentPrimary
            else -> CrimsonStrike
        }
        Surface(
            color = tokens.surface.copy(alpha = 0.88f),
            border = BorderStroke(0.75.dp, accent.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun IntroControlLegend(
    phase: MatchPhase,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    AnimatedVisibility(
        visible = phase == MatchPhase.INTRO,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = tokens.surface.copy(alpha = 0.86f),
            border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.48f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = "A/D Move • W Jump • S Crouch • Q/E Sidestep • J/K/L Attacks • R EX (35%) • B Burst (50%) • O Throw • I Block",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun ProjectedFloatingTextLayer(
    texts: List<TimedFloatingText>,
    nowMs: Long,
    modifier: Modifier = Modifier
) {
    if (texts.isEmpty()) return
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        texts.forEach { item ->
            val duration = (item.expiresAtMs - item.createdAtMs).coerceAtLeast(1L).toFloat()
            val progress = ((nowMs - item.createdAtMs).toFloat() / duration).coerceIn(0f, 1f)
            val alpha = (1f - progress * progress).coerceIn(0f, 1f)
            val liftPx = progress * with(density) { 42.dp.toPx() }
            val px = (item.projected.normX * widthPx).roundToInt()
            val py = (item.projected.normY * heightPx - liftPx).roundToInt()
            val rgb = item.projected.colorRgb
            val color = Color(
                red = rgb.getOrElse(0) { 1f }.coerceIn(0f, 1f),
                green = rgb.getOrElse(1) { 1f }.coerceIn(0f, 1f),
                blue = rgb.getOrElse(2) { 1f }.coerceIn(0f, 1f)
            )

            Text(
                text = item.projected.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (15f * item.projected.scale.coerceIn(0.85f, 1.45f)).sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(2f, 2f),
                        blurRadius = 4f
                    )
                ),
                color = color,
                modifier = Modifier
                    .offset { IntOffset(px - 24, py - 14) }
                    .alpha(alpha)
            )
        }
    }
}
