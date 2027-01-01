package com.example.ui.screens

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BackdropGradientStyle
import com.example.model.BackdropScreenId
import com.example.model.FighterSpec
import com.example.model.StageSpec
import com.example.ui.components.FighterPortraitVisual
import com.example.ui.components.KeyArtBackdropImage
import com.example.ui.components.menuFocusableCard
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma
import com.example.ui.theme.accentColor

@Composable
internal fun MainMenuShowcasePanel(
    menuCinematicBackdrop: Boolean,
    showcaseFighter: FighterSpec,
    showcaseStage: StageSpec,
    customPortraits: Map<String, Bitmap>,
    onToggleBackdrop: () -> Unit,
    onEditKeyArt: () -> Unit,
    onPlayFeaturedClash: () -> Unit,
    onCycleShowcase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val cardBg = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.70f)
    Column(
        modifier = modifier
            .widthIn(max = 304.dp)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = cardBg,
            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .menuFocusableCard(accent = if (menuCinematicBackdrop) tokens.accentPrimary else SolarGold, shape = RoundedCornerShape(10.dp))
                .testTag("menu_backdrop_toggle_button")
                .clickable(onClick = onToggleBackdrop)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (menuCinematicBackdrop) Icons.Filled.ViewInAr else Icons.Filled.Image,
                    contentDescription = if (menuCinematicBackdrop) "Switch to live 3D showcase" else "Switch to cinematic key art",
                    tint = if (menuCinematicBackdrop) tokens.accentPrimary else SolarGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (menuCinematicBackdrop) "LIVE 3D" else "KEY ART",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1
                )
            }
        }

        if (menuCinematicBackdrop) {
            Surface(
                color = cardBg,
                border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.58f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "FEATURED CLASH",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            ),
                            color = SolarGold
                        )
                        Text(
                            text = "SERAPH VS TITAN • RUINED SECTOR",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = VioletPlasma.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("menu_edit_key_art_button")
                                .clickable(onClick = onEditKeyArt)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit key art in AI Art Studio",
                                    tint = VioletPlasma,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "EDIT ART",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VioletPlasma,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = CrimsonStrike,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(8.dp))
                                .testTag("menu_play_clash_button")
                                .clickable(onClick = onPlayFeaturedClash)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Play featured Seraph vs Titan clash",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "PLAY CLASH",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                color = cardBg,
                border = BorderStroke(0.5.dp, showcaseFighter.accentColor.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("menu_cycle_showcase_button")
                    .clickable(onClick = onCycleShowcase)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "Cycle showcase fighter and stage",
                                    tint = showcaseFighter.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = showcaseFighter.name.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = showcaseFighter.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${showcaseFighter.style} • ${showcaseStage.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "SPECIAL: ${showcaseFighter.signatureSpecialName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                color = SolarGold.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FighterPortraitVisual(
                            fighter = showcaseFighter,
                            customPortraits = customPortraits,
                            size = 46.dp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShowcaseMicroStat("PWR", showcaseFighter.statPower, CrimsonStrike, Modifier.weight(1f))
                        ShowcaseMicroStat("SPD", showcaseFighter.statSpeed, tokens.accentPrimary, Modifier.weight(1f))
                        ShowcaseMicroStat("RCH", showcaseFighter.statReach, SolarGold, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun BreathingKeyArtBackdrop(customKeyArt: Bitmap?) {
    val tokens = LocalThemeTokens.current
    val uiConfig = LocalUiCustomization.current
    val backdropCfg = uiConfig.backdropFor(BackdropScreenId.MAIN_MENU)
    val motionScale = uiConfig.motionSpeed.durationScale
    val bgTransition = rememberInfiniteTransition(label = "menu_key_art_breathe")
    val rawZoom by bgTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (motionScale <= 0f) 1000 else (9000f * motionScale).toInt().coerceAtLeast(3000),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "menu_key_art_zoom"
    )
    val keyArtZoom = if (motionScale <= 0f) 1.0f else rawZoom
    val imgModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = keyArtZoom
            scaleY = keyArtZoom
        }
        .let { m ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropCfg.blurDp > 0.5f) {
                m.blur(backdropCfg.blurDp.dp)
            } else {
                m
            }
        }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        KeyArtBackdropImage(
            customKeyArt = customKeyArt,
            contentDescription = "Android clash cinematic menu backdrop",
            modifier = imgModifier
        )
        val dim = backdropCfg.dimAlpha.coerceIn(0.20f, 0.98f)
        val veilBrush = when (backdropCfg.gradientStyle) {
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.16f else 0.14f),
                    tokens.background.copy(alpha = dim),
                    tokens.background.copy(alpha = (dim * 0.65f).coerceIn(0.15f, 0.95f))
                )
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (dim * 0.72f).coerceIn(0.18f, 0.96f)),
                    tokens.background.copy(alpha = (dim + 0.10f).coerceIn(0.35f, 0.99f))
                )
            )
            BackdropGradientStyle.SOLID_MINIMAL -> Brush.verticalGradient(
                listOf(tokens.background.copy(alpha = dim), tokens.background.copy(alpha = dim))
            )
            BackdropGradientStyle.VERTICAL_FADE -> Brush.horizontalGradient(
                0.0f to tokens.background.copy(alpha = dim),
                0.44f to tokens.background.copy(alpha = (dim * 0.50f).coerceIn(0.12f, 0.95f)),
                1.0f to tokens.background.copy(alpha = (dim * 0.14f).coerceIn(0.06f, 0.85f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
        )
    }
}

@Composable
internal fun MenuActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.95f else 0.74f),
        border = BorderStroke(
            if (tokens.borderGlowEnabled) 0.75.dp else 0.5.dp,
            if (tokens.borderGlowEnabled) accent.copy(alpha = 0.35f) else tokens.outline.copy(alpha = 0.55f)
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .menuFocusableCard(accent = accent, shape = MaterialTheme.shapes.medium)
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(26.dp)
                    .background(accent.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShowcaseMicroStat(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val fraction = (value / 100f).coerceIn(0.08f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = tokens.textSecondary
            )
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(tokens.outline.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(accent.copy(alpha = 0.88f), RoundedCornerShape(2.dp))
            )
        }
    }
}
