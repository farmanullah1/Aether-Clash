package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
fun ControlsGuideModal(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val accent = tokens.accentPrimary
    val scrim = if (tokens.isLight) Color(0xFF0A0E17).copy(alpha = 0.56f) else tokens.background.copy(alpha = 0.80f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scrim),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.surface,
            border = BorderStroke(1.5.dp, accent),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.74f)
                .fillMaxHeight(0.84f)
                .testTag("controls_guide_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CONTROLS & COMBAT SYSTEM",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("controls_guide_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close controls guide",
                            tint = tokens.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuideSectionCard(
                        title = "MOVEMENT & 3D EVASION",
                        accent = accent,
                        rows = listOf(
                            "Walk / Dash" to "Joystick Left/Right (A / D or Arrow keys)",
                            "Jump / Crouch" to "Flick Up / Hold Down (W / Space / S)",
                            "3D Sidestep" to "STEP IN / OUT (Q / E or Shift+W/S) — dodges linear attacks",
                            "Backdash / Dodge" to "Double-tap joystick center (Shift) — 12f invulnerability",
                            "Wake-up Roll" to "Hold Left/Right or Dodge late during Knockdown"
                        )
                    )
                    GuideSectionCard(
                        title = "OFFENSE, CHAINS & CANCELS",
                        accent = SolarGold,
                        rows = listOf(
                            "Light Chain" to "LIGHT x3 (J -> J -> J) — rapid knockdown combo",
                            "Jump & Special Cancel" to "Cancel Light 1/2, Heavy, or Sweep into Special/EX on hit or block; Jump-cancel Light 2",
                            "Low Sweep" to "Down + Light/Heavy — beats standing guard",
                            "Anti-Air Launcher" to "Up + Special — launches airborne foes; jump-cancel on hit",
                            "Throw / Grab" to "THROW (O) — breaks guard & swaps sides; simultaneous grab triggers Throw Tech (TECH!)",
                            "Projectile Clash" to "Equal beams burst mid-air; EX/Beams pierce standard shots"
                        )
                    )
                    GuideSectionCard(
                        title = "DEFENSE & METER BREAKERS",
                        accent = EmeraldGuard,
                        rows = listOf(
                            "Guard & Perfect Parry" to "Hold BLOCK (I) — <=7f timing reflects chip damage & projectiles",
                            "EX Special (35% Meter)" to "EX (R or Heavy+Special) — armored fast burst",
                            "Aether Burst (50% Meter)" to "BURST (B or Block+Special) in Hitstun/Blockstun — combo breaker",
                            "Ultimate Art (100% Meter)" to "ULTIMATE (U) — cinematic finisher"
                        )
                    )
                    GuideSectionCard(
                        title = "PAUSE & TRAINING SHORTCUTS",
                        accent = VioletPlasma,
                        rows = listOf(
                            "Pause / Frame Data" to "Pause button or Escape — view character Frame Data sheet",
                            "Practice Lab" to "Training mode tracks input history, hitbox viewer & combo trials; press Tab to quick-reset"
                        )
                    )
                    GuideSectionCard(
                        title = stringResource(R.string.controls_section_p2_title),
                        accent = CrimsonStrike,
                        rows = listOf(
                            stringResource(R.string.controls_p2_move) to stringResource(R.string.controls_p2_move_desc),
                            stringResource(R.string.controls_p2_numpad) to stringResource(R.string.controls_p2_numpad_desc),
                            stringResource(R.string.controls_p2_numpad_util) to stringResource(R.string.controls_p2_numpad_util_desc),
                            stringResource(R.string.controls_p2_numpad_step) to stringResource(R.string.controls_p2_numpad_step_desc),
                            stringResource(R.string.controls_p2_tkl) to stringResource(R.string.controls_p2_tkl_desc),
                            stringResource(R.string.controls_gamepad_face) to stringResource(R.string.controls_gamepad_face_desc),
                            stringResource(R.string.controls_gamepad_shoulders) to stringResource(R.string.controls_gamepad_shoulders_desc),
                            stringResource(R.string.controls_gamepad_pause) to stringResource(R.string.controls_gamepad_pause_desc),
                            stringResource(R.string.controls_training_record) to stringResource(R.string.controls_training_record_desc)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideSectionCard(
    title: String,
    accent: Color,
    rows: List<Pair<String, String>>
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.elevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            rows.forEach { (action, desc) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = action,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                        modifier = Modifier.width(156.dp)
                    )
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
