package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ArtMode
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.VioletPlasma

@Composable
internal fun ArtStudioIdlePlaceholder(
    mode: ArtMode,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.elevated.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, tokens.outline),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = VioletPlasma.copy(alpha = 0.85f),
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (mode) {
                    ArtMode.KEY_ART -> "Generate or remix 16:9 Android Clash key art for the splash, main menu, and VS banner."
                    ArtMode.FIGHTER_PORTRAIT -> "Generate a custom 1:1 fighter portrait to equip on the roster."
                    ArtMode.ARENA_CONCEPT -> "Generate 16:9 concept art to customize this arena's card."
                    ArtMode.VICTORY_POSTER -> "Generate a 16:9 championship poster stamped with your exact match stats."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap Generate • Typically takes 30–60s",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accentPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun ArtStudioLoadingShimmer(
    statusLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val transition = rememberInfiniteTransition(label = "art_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "art_shimmer_shift"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tokens.elevated,
                        VioletPlasma.copy(alpha = 0.24f),
                        AetherCyan.copy(alpha = 0.16f),
                        tokens.elevated
                    ),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 320f, 320f)
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                color = VioletPlasma,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Synthesizing with Nano Banana 3 (may take 30–60s)...",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, tokens.outline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("art_studio_cancel_button")
            ) {
                Text("CANCEL", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }
    }
}

@Composable
internal fun ArtStudioErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = CrimsonStrike.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, CrimsonStrike),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Generation error",
                tint = CrimsonStrike,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "GENERATION FAILED",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CrimsonStrike
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, CrimsonStrike),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("art_studio_retry_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Retry generation", tint = CrimsonStrike, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("RETRY", style = MaterialTheme.typography.labelLarge, color = CrimsonStrike)
            }
        }
    }
}
