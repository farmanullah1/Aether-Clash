package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Hardware
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CardBorderId
import com.example.model.PlayerBadgeId
import com.example.model.PlayerTitleId
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary

fun badgeIconFor(badge: PlayerBadgeId): ImageVector = when (badge) {
    PlayerBadgeId.BOLT -> Icons.Filled.Bolt
    PlayerBadgeId.FLAME -> Icons.Filled.LocalFireDepartment
    PlayerBadgeId.CROWN -> Icons.Filled.WorkspacePremium
    PlayerBadgeId.SHIELD -> Icons.Filled.Shield
    PlayerBadgeId.STAR -> Icons.Filled.Star
    PlayerBadgeId.DIAMOND -> Icons.Filled.Diamond
    PlayerBadgeId.SWORD -> Icons.Outlined.Hardware
    PlayerBadgeId.NOVA -> Icons.Filled.AutoAwesome
    PlayerBadgeId.WING -> Icons.Outlined.MilitaryTech
    PlayerBadgeId.TARGET -> Icons.Filled.GpsFixed
}

@Composable
fun PlayerEmblemAvatar(
    badge: PlayerBadgeId,
    border: CardBorderId,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val accent = Color(border.colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.28f), ObsidianElevated)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = badgeIconFor(badge),
            contentDescription = badge.displayLabel,
            tint = accent,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun PlayerIdentityCard(
    callsign: String,
    title: PlayerTitleId,
    badge: PlayerBadgeId,
    border: CardBorderId,
    modifier: Modifier = Modifier,
    trailingTag: String? = null
) {
    val accent = Color(border.colorHex)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianSurface.copy(alpha = 0.94f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(horizontal = AetherDimens.Space16, vertical = AetherDimens.Space10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                PlayerEmblemAvatar(badge = badge, border = border, size = 42.dp)
                Spacer(Modifier.width(AetherDimens.Space10))
                Column {
                    Text(
                        text = callsign.ifBlank { "Challenger" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title.displayLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!trailingTag.isNullOrBlank()) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = trailingTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
