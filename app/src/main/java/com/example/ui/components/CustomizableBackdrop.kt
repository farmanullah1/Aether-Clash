package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.BackdropGradientStyle
import com.example.model.BackdropScreenId
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization

/**
 * Reusable atmospheric backdrop honoring global or per-screen dim opacity, blur radius
 * (API 31+ RenderEffect with smooth alpha veil fallback), and gradient mood.
 */
@Composable
fun CustomizableBackdropLayer(
    screenId: BackdropScreenId,
    imageRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val uiConfig = LocalUiCustomization.current
    val cfg = uiConfig.backdropFor(screenId)
    val previewPainter = if (LocalInspectionMode.current) painterResource(id = imageRes) else null

    val imageModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cfg.blurDp > 0.5f) {
        Modifier
            .fillMaxSize()
            .blur(cfg.blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }

    val veilAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && cfg.blurDp > 0.5f) {
        (cfg.dimAlpha + (cfg.blurDp / 20f) * 0.14f).coerceIn(0.20f, 0.98f)
    } else {
        cfg.dimAlpha
    }

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = imageRes,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = imageModifier
        )
        val overlayBrush = when (cfg.gradientStyle) {
            BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
                0.0f to tokens.background.copy(alpha = (veilAlpha * 0.78f).coerceIn(0.15f, 0.98f)),
                0.35f to tokens.background.copy(alpha = veilAlpha.coerceIn(0.20f, 0.98f)),
                1.0f to tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.30f, 0.99f))
            )
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.18f else 0.16f),
                    tokens.background.copy(alpha = veilAlpha),
                    tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.35f, 0.99f))
                ),
                start = Offset(0f, 0f),
                end = Offset(1400f, 1200f)
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (veilAlpha * 0.85f).coerceIn(0.20f, 0.98f)),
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
                .background(overlayBrush)
        )
    }
}
