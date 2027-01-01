package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CombatSnapshot
import com.example.model.FighterMatchupTipsCatalog
import com.example.model.GameSettings
import com.example.model.VisualStyle
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
fun PauseModalOverlay(
    snapshot: CombatSnapshot,
    settings: GameSettings,
    onTogglePause: () -> Unit,
    onOpenFrameData: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTouchEditor: () -> Unit,
    onVisualStyleChange: (VisualStyle) -> Unit,
    onSwapFighter: () -> Unit = {},
    onSwapStage: () -> Unit = {},
    onToggleAutoCombo: (Boolean) -> Unit = {},
    onOpenPhotoMode: () -> Unit = {},
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    var showMoveList by remember { mutableStateOf(false) }
    val matchupTip = remember(snapshot.p1.fighter.id, snapshot.p2.fighter.id) {
        FighterMatchupTipsCatalog.tipFor(snapshot.p1.fighter, snapshot.p2.fighter)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = if (tokens.isLight) 0.62f else 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.surface.copy(alpha = 0.96f),
            border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(min = 300.dp, max = 350.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PAUSED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${snapshot.p1.fighter.name} vs ${snapshot.p2.fighter.name} • ${snapshot.stage.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = tokens.elevated.copy(alpha = 0.85f),
                    border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.48f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pause_matchup_tip_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            text = "${matchupTip.headline} • ${matchupTip.dangerRange.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.accentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = matchupTip.advice,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = tokens.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showMoveList = !showMoveList },
                        border = BorderStroke(0.5.dp, if (showMoveList) tokens.accentPrimary else tokens.accentPrimary.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_move_list_button")
                    ) {
                        Text(
                            text = if (showMoveList) "HIDE MOVES" else "MOVE LIST",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary,
                            maxLines = 1
                        )
                    }
                    Surface(
                        color = if (settings.autoComboEnabled) SolarGold.copy(alpha = 0.22f) else tokens.elevated.copy(alpha = 0.86f),
                        border = BorderStroke(
                            0.5.dp,
                            if (settings.autoComboEnabled) SolarGold else tokens.outline.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onToggleAutoCombo(!settings.autoComboEnabled) }
                            .testTag("pause_auto_combo_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = if (settings.autoComboEnabled) "AUTO: ON" else "AUTO: OFF",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (settings.autoComboEnabled) SolarGold else tokens.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (showMoveList) {
                    val p1Spec = snapshot.p1.fighter
                    Surface(
                        color = tokens.elevated.copy(alpha = 0.90f),
                        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.50f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pause_move_list_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${p1Spec.name.uppercase()} • MOVES & CONTROLS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.accentPrimary,
                                maxLines = 1
                            )
                            PauseMoveRow("L / AUTO", "Light Chain → Heavy → Special", tokens.textPrimary)
                            PauseMoveRow("H", "Heavy Strike / Launcher (W+H)", tokens.textPrimary)
                            PauseMoveRow("S", p1Spec.signatureSpecialName, tokens.accentPrimary)
                            PauseMoveRow("EX", "EX ${p1Spec.signatureSpecialName} (35 MTR)", VioletPlasma)
                            PauseMoveRow("ULT", "${p1Spec.ultimateName} (100 MTR)", SolarGold)
                            PauseMoveRow("DC", "Drive-Cancel Dash (25 MTR)", tokens.accentPrimary)
                            PauseMoveRow("AST", "Tag-Assist Striker (12s CD)", EmeraldGuard)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onTogglePause,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RESUME", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenPhotoMode,
                    border = BorderStroke(0.75.dp, tokens.accentPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_photo_mode_button")
                ) {
                    Text(
                        text = "PHOTO MODE • FREE ORBIT",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFrameData,
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_frame_data_button")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = SolarGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("FRAMES", style = MaterialTheme.typography.labelSmall, color = SolarGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenControls,
                        border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_controls_button")
                    ) {
                        Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = VioletPlasma, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("GUIDE", style = MaterialTheme.typography.labelSmall, color = VioletPlasma, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SETUP", style = MaterialTheme.typography.labelSmall, color = tokens.accentPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val styles = VisualStyle.entries
                        val nextStyle = styles[(styles.indexOf(settings.visualStyle) + 1) % styles.size]
                        onVisualStyleChange(nextStyle)
                    },
                    border = BorderStroke(0.5.dp, VioletPlasma.copy(alpha = 0.58f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_style_button")
                ) {
                    Text(
                        text = "STYLE: ${settings.visualStyle.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletPlasma
                    )
                }
                OutlinedButton(
                    onClick = onOpenTouchEditor,
                    border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_edit_touch_button")
                ) {
                    Text(
                        text = stringResource(R.string.pause_edit_touch),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentPrimary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onSwapFighter,
                        border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_swap_fighter_button")
                    ) {
                        Text("FIGHTER", style = MaterialTheme.typography.labelSmall, color = SolarGold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSwapStage,
                        border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_swap_stage_button")
                    ) {
                        Text("ARENA", style = MaterialTheme.typography.labelSmall, color = EmeraldGuard, maxLines = 1)
                    }
                }
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.elevated, contentColor = tokens.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RESTART MATCH", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onExitToMenu,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike.copy(alpha = 0.85f), contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_exit_button")
                ) {
                    Text("EXIT TO MENU", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PauseMoveRow(keyLabel: String, desc: String, accent: Color) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = keyLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
            color = accent,
            maxLines = 1
        )
        Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

