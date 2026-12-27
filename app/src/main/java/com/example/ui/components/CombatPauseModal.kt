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
import androidx.compose.runtime.remember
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
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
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
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val matchupTip = remember(snapshot.p1.fighter.id, snapshot.p2.fighter.id) {
        FighterMatchupTipsCatalog.tipFor(snapshot.p1.fighter, snapshot.p2.fighter)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.78f))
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
            color = ObsidianSurface.copy(alpha = 0.94f),
            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.55f)),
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
                    color = Color.White
                )
                Text(
                    text = "${snapshot.p1.fighter.name} vs ${snapshot.p2.fighter.name} • ${snapshot.stage.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pause_matchup_tip_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            text = "${matchupTip.headline} • ${matchupTip.dangerRange.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AetherCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = matchupTip.advice,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onTogglePause,
                    colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RESUME", style = MaterialTheme.typography.labelLarge)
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
                        border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SETUP", style = MaterialTheme.typography.labelSmall, color = AetherCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_edit_touch_button")
                ) {
                    Text(
                        text = stringResource(R.string.pause_edit_touch),
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherCyan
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
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = Color.White),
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
