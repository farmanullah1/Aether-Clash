package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.TouchLayoutPreset
import com.example.model.VisualStyle
import com.example.ui.components.ControlRemapSection
import com.example.ui.components.ResetProgressDialog
import com.example.ui.components.menuFocusableCard
import com.example.ui.components.shouldStackPanes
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
fun SettingsScreen(
    settings: GameSettings,
    isFromPause: Boolean = false,
    onDifficultyChange: (Difficulty) -> Unit,
    onQualityChange: (GraphicsQuality) -> Unit,
    onVisualStyleChange: (VisualStyle) -> Unit = {},
    onSfxVolumeChange: (Float) -> Unit,
    onSfxVolumeFinished: () -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit,
    onMusicVolumeFinished: () -> Unit = {},
    onAnnouncerToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit = {},
    onDedicatedDodgeToggle: (Boolean) -> Unit = {},
    onAutoComboToggle: (Boolean) -> Unit = {},
    onStageHazardsToggle: (Boolean) -> Unit = {},
    onTrainingHitboxesToggle: (Boolean) -> Unit = {},
    onMenuBackdropToggle: (Boolean) -> Unit = {},
    onHudScaleChange: (Float) -> Unit = {},
    onHudScaleFinished: () -> Unit = {},
    onHudOpacityChange: (Float) -> Unit = {},
    onHudOpacityFinished: () -> Unit = {},
    onSurvivalRampToggle: (Boolean) -> Unit = {},
    onTouchLayoutPresetChange: (TouchLayoutPreset) -> Unit = {},
    onTouchEdgeInsetChange: (Float) -> Unit = {},
    onRebindAction: (BindingProfile, BindableAction, Int) -> BindableAction? = { _, _, _ -> null },
    onResetBindingProfile: (BindingProfile) -> Unit = {},
    onResetDefaults: () -> Unit = {},
    onResetProgress: (clearRecords: Boolean, clearArcadeAndSurvival: Boolean, clearTrials: Boolean) -> Unit = { _, _, _ -> },
    onOpenTouchEditor: () -> Unit = {},
    onOpenCustomizeStudio: () -> Unit = {},
    onOpenCloudHub: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showResetProgressDialog by remember { mutableStateOf(false) }
    var progressCleared by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var controlsOffsetY by remember { mutableStateOf(0f) }
    var hubsOffsetY by remember { mutableStateOf(0f) }
    val settingsBgRes = remember { BundledArtCatalog.cloudNexusBannerRes() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(id = settingsBgRes) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        AsyncImage(
            model = settingsBgRes,
            contentDescription = "Settings sanctuary atmosphere",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.78f),
                        0.28f to ObsidianVoid.copy(alpha = 0.90f),
                        1.0f to ObsidianVoid.copy(alpha = 0.97f)
                    )
                )
        )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .verticalScroll(scrollState)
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
                    text = if (isFromPause) "MATCH SETTINGS" else "SETTINGS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onResetDefaults,
                border = BorderStroke(0.5.dp, CrimsonStrike.copy(alpha = 0.55f)),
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
                    text = "RESET",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonStrike,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact quick-jump bar for effortless single-tap navigation inside Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_quick_jump_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("GAMEPLAY", AetherCyan) { scope.launch { scrollState.animateScrollTo(0) } },
                Triple("CONTROLS", SolarGold) { scope.launch { scrollState.animateScrollTo(controlsOffsetY.toInt().coerceAtLeast(0)) } },
                Triple("HUBS", VioletPlasma) { scope.launch { scrollState.animateScrollTo(hubsOffsetY.toInt().coerceAtLeast(0)) } }
            ).forEach { (label, accent, onJump) ->
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.78f),
                    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.48f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_jump_${label.lowercase()}")
                        .clickable { onJump() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackPanes = shouldStackPanes(maxWidth.value)
            val leftCard: @Composable (Modifier) -> Unit = { cardModifier ->
                Surface(
                    color = ObsidianSurface,
                    border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.50f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = cardModifier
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
                                color = if (selected) SolarGold.copy(alpha = 0.22f) else ObsidianElevated.copy(alpha = 0.80f),
                                border = BorderStroke(if (selected) 0.75.dp else 0.5.dp, if (selected) SolarGold else ObsidianOutline.copy(alpha = 0.52f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .menuFocusableCard(accent = SolarGold, shape = RoundedCornerShape(8.dp))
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
                                color = if (selected) AetherCyan.copy(alpha = 0.2f) else ObsidianElevated.copy(alpha = 0.80f),
                                border = BorderStroke(if (selected) 0.75.dp else 0.5.dp, if (selected) AetherCyan else ObsidianOutline.copy(alpha = 0.52f)),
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
                                color = if (selected) VioletPlasma.copy(alpha = 0.24f) else ObsidianElevated.copy(alpha = 0.80f),
                                border = BorderStroke(if (selected) 0.75.dp else 0.5.dp, if (selected) VioletPlasma else ObsidianOutline.copy(alpha = 0.52f)),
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

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_survival_ramp_title),
                        subtitle = stringResource(R.string.settings_survival_ramp_desc),
                        checked = settings.survivalDifficultyRamp,
                        tag = "settings_survival_ramp_switch",
                        onCheckedChange = onSurvivalRampToggle
                    )
                }
                }
            }

            val rightCard: @Composable (Modifier) -> Unit = { cardModifier ->
                Surface(
                    color = ObsidianSurface,
                    border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.50f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = cardModifier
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
                        onValueChangeFinished = onMusicVolumeFinished,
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

                    SettingsToggleRow(
                        title = "One-Button Auto-Combo",
                        subtitle = "Tap Light repeatedly to chain L → L → H → Special",
                        checked = settings.autoComboEnabled,
                        tag = "settings_auto_combo_switch",
                        onCheckedChange = onAutoComboToggle
                    )

                    Text("HUD Scale (${(settings.hudScale * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Slider(
                        value = settings.hudScale,
                        onValueChange = onHudScaleChange,
                        onValueChangeFinished = onHudScaleFinished,
                        valueRange = 0.8f..1.2f,
                        colors = SliderDefaults.colors(thumbColor = AetherCyan, activeTrackColor = AetherCyan),
                        modifier = Modifier.testTag("settings_hud_scale_slider")
                    )

                    Text("HUD Opacity (${(settings.hudOpacity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Slider(
                        value = settings.hudOpacity,
                        onValueChange = onHudOpacityChange,
                        onValueChangeFinished = onHudOpacityFinished,
                        valueRange = 0.5f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = SolarGold, activeTrackColor = SolarGold),
                        modifier = Modifier.testTag("settings_hud_opacity_slider")
                    )

                    Text(
                        text = "Keyboard: A/D Move • W Jump / Anti-Air (W+L) • S Crouch / Sweep (S+J/K) • Q/E Sidestep • Shift Dodge • J/K/L/R(EX)/I/O/U • B Burst • Esc Pause • Tab Reset • F1/F2 Dummy Rec/Play",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            progressCleared = false
                            showResetProgressDialog = true
                        },
                        border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.72f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reset_progress_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = CrimsonStrike,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_reset_progress_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonStrike
                        )
                    }
                    if (progressCleared) {
                        Surface(
                            color = EmeraldGuard.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldGuard.copy(alpha = 0.65f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reset_progress_feedback")
                        ) {
                            Text(
                                text = stringResource(R.string.settings_reset_done),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGuard,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                }
            }

            if (stackPanes) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    leftCard(Modifier.fillMaxWidth())
                    rightCard(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    leftCard(Modifier.weight(1f))
                    rightCard(Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = ObsidianSurface.copy(alpha = 0.90f),
            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.50f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { controlsOffsetY = it.positionInParent().y }
        ) {
            ControlRemapSection(
                bindings = settings.controlBindings,
                touchLayoutPreset = settings.touchLayoutPreset,
                touchEdgeInsetDp = settings.touchEdgeInsetDp,
                onSelectTouchPreset = onTouchLayoutPresetChange,
                onTouchEdgeInsetChange = onTouchEdgeInsetChange,
                onPersistSettings = onHudScaleFinished,
                onRebindAction = onRebindAction,
                onResetProfile = onResetBindingProfile,
                isCustomTouchLayout = settings.customTouchLayout.hasCustomPlacements,
                onOpenTouchEditor = onOpenTouchEditor,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = ObsidianSurface.copy(alpha = 0.90f),
            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.50f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { hubsOffsetY = it.positionInParent().y }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_customize_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.settings_customize_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onOpenCustomizeStudio,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_open_customize_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_customize_open),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = ObsidianSurface,
            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.50f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_cloud_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherCyan
                    )
                    Text(
                        text = stringResource(R.string.cloud_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onOpenCloudHub,
                    border = BorderStroke(1.dp, AetherCyan),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_open_cloud_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cloud,
                        contentDescription = null,
                        tint = AetherCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_cloud_open),
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherCyan,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
    }

    if (showResetProgressDialog) {
        ResetProgressDialog(
            onDismiss = { showResetProgressDialog = false },
            onConfirm = { clearRecords, clearArcadeAndSurvival, clearTrials ->
                onResetProgress(clearRecords, clearArcadeAndSurvival, clearTrials)
                showResetProgressDialog = false
                progressCleared = true
            }
        )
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
