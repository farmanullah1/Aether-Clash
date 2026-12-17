package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.VisualStyle
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPlasma

@Composable
fun SettingsScreen(
    settings: GameSettings,
    isFromPause: Boolean = false,
    onDifficultyChange: (Difficulty) -> Unit,
    onQualityChange: (GraphicsQuality) -> Unit,
    onVisualStyleChange: (VisualStyle) -> Unit = {},
    onSfxVolumeChange: (Float) -> Unit,
    onSfxVolumeFinished: () -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit,
    onAnnouncerToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit = {},
    onDedicatedDodgeToggle: (Boolean) -> Unit = {},
    onStageHazardsToggle: (Boolean) -> Unit = {},
    onTrainingHitboxesToggle: (Boolean) -> Unit = {},
    onMenuBackdropToggle: (Boolean) -> Unit = {},
    onHudScaleChange: (Float) -> Unit = {},
    onHudOpacityChange: (Float) -> Unit = {},
    onResetDefaults: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState())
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
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isFromPause) "Back to paused match" else "Back to main menu",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isFromPause) "MATCH SETTINGS & CONTROLS" else "SETTINGS & PERFORMANCE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onResetDefaults,
                border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = "Reset settings to defaults",
                    tint = CrimsonStrike,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "RESET DEFAULTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonStrike,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Gameplay, Graphics & Hazards
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("AI DIFFICULTY", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Difficulty.entries.forEach { d ->
                            val selected = settings.difficulty == d
                            Surface(
                                color = if (selected) SolarGold.copy(alpha = 0.22f) else ObsidianElevated,
                                border = BorderStroke(1.dp, if (selected) SolarGold else ObsidianOutline),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_diff_${d.name.lowercase()}")
                                    .clickable { onDifficultyChange(d) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = d.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) SolarGold else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Text("3D RENDER RESOLUTION", style = MaterialTheme.typography.labelLarge, color = AetherCyan)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            val selected = settings.graphicsQuality == q
                            Surface(
                                color = if (selected) AetherCyan.copy(alpha = 0.2f) else ObsidianElevated,
                                border = BorderStroke(1.dp, if (selected) AetherCyan else ObsidianOutline),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_gfx_${q.name.lowercase()}")
                                    .clickable { onQualityChange(q) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = q.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) Color.White else TextSecondary
                                    )
                                    Text(
                                        text = if (selected) "ACTIVE" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AetherCyan
                                    )
                                }
                            }
                        }
                    }

                    Text("3D VISUAL STYLE", style = MaterialTheme.typography.labelLarge, color = VioletPlasma)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VisualStyle.entries.forEach { style ->
                            val selected = settings.visualStyle == style
                            Surface(
                                color = if (selected) VioletPlasma.copy(alpha = 0.24f) else ObsidianElevated,
                                border = BorderStroke(1.dp, if (selected) VioletPlasma else ObsidianOutline),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_style_${style.name.lowercase()}")
                                    .clickable { onVisualStyleChange(style) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when (style) {
                                            VisualStyle.PBR_REALISTIC -> "PBR"
                                            VisualStyle.CEL_ANIME -> "CEL-ANIME"
                                            VisualStyle.NEON_ARCADE -> "NEON"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VioletPlasma else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    SettingsToggleRow(
                        title = "Stage Hazards & Gravity",
                        subtitle = "Volcanic Edge Heat & Space Low Gravity",
                        checked = settings.stageHazardsEnabled,
                        tag = "settings_hazards_switch",
                        onCheckedChange = onStageHazardsToggle
                    )

                    SettingsToggleRow(
                        title = "Training Hitboxes & Hurtboxes",
                        subtitle = "Show 3D collision & attack boxes in Training mode",
                        checked = settings.trainingShowHitboxes,
                        tag = "settings_hitboxes_switch",
                        onCheckedChange = onTrainingHitboxesToggle
                    )

                    SettingsToggleRow(
                        title = "Main Menu Cinematic Backdrop",
                        subtitle = "Show Android Clash key art instead of live 3D showcase",
                        checked = settings.menuCinematicBackdrop,
                        tag = "settings_menu_backdrop_switch",
                        onCheckedChange = onMenuBackdropToggle
                    )
                }
            }

            // Right: Audio & HUD Controls
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("PROCEDURAL AUDIO", style = MaterialTheme.typography.labelLarge, color = AetherCyan)

                    Text("SFX Volume (${(settings.sfxVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = onSfxVolumeChange,
                        onValueChangeFinished = onSfxVolumeFinished,
                        colors = SliderDefaults.colors(thumbColor = AetherCyan, activeTrackColor = AetherCyan),
                        modifier = Modifier.testTag("settings_sfx_slider")
                    )

                    Text("Combat Music (${(settings.musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = onMusicVolumeChange,
                        colors = SliderDefaults.colors(thumbColor = SolarGold, activeTrackColor = SolarGold),
                        modifier = Modifier.testTag("settings_music_slider")
                    )

                    SettingsToggleRow(
                        title = "Voice Announcer",
                        subtitle = "Round & K.O. speech callouts",
                        checked = settings.announcerEnabled,
                        tag = "settings_announcer_switch",
                        onCheckedChange = onAnnouncerToggle
                    )

                    SettingsToggleRow(
                        title = "Haptic Feedback",
                        subtitle = "Vibration on attacks, parries & impacts",
                        checked = settings.hapticsEnabled,
                        tag = "settings_haptics_switch",
                        onCheckedChange = onHapticsToggle
                    )

                    SettingsToggleRow(
                        title = "Dedicated Dodge Button",
                        subtitle = "Adds tactile Dodge button to right cluster",
                        checked = settings.dedicatedDodgeButton,
                        tag = "settings_dodge_button_switch",
                        onCheckedChange = onDedicatedDodgeToggle
                    )

                    Text("HUD Scale (${(settings.hudScale * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Slider(
                        value = settings.hudScale,
                        onValueChange = onHudScaleChange,
                        valueRange = 0.8f..1.2f,
                        colors = SliderDefaults.colors(thumbColor = AetherCyan, activeTrackColor = AetherCyan),
                        modifier = Modifier.testTag("settings_hud_scale_slider")
                    )

                    Text("HUD Opacity (${(settings.hudOpacity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Slider(
                        value = settings.hudOpacity,
                        onValueChange = onHudOpacityChange,
                        valueRange = 0.5f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = SolarGold, activeTrackColor = SolarGold),
                        modifier = Modifier.testTag("settings_hud_opacity_slider")
                    )

                    Text(
                        text = "Keyboard: A/D Move • W Jump / Anti-Air (W+L) • S Crouch / Sweep (S+J) • Q/E Sidestep • Shift Dodge • J/K/L/R(EX)/I/O/U • B Burst • Esc Pause • Tab Reset (Training)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = AetherCyan),
            modifier = Modifier.testTag(tag)
        )
    }
}
