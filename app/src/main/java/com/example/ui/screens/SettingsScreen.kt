package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.model.BackdropScreenId
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.PlayerCustomization
import com.example.model.SavedUiProfile
import com.example.model.SettingsStudioTab
import com.example.model.TouchLayoutPreset
import com.example.model.UiCustomizationConfig
import com.example.model.UiPresetPack
import com.example.model.VisualStyle
import com.example.ui.components.ControlRemapSection
import com.example.ui.components.CustomizableBackdropLayer
import com.example.ui.components.JsonBackupDialog
import com.example.ui.components.ResetProgressDialog
import com.example.ui.components.StudioAccordionCard
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioLivePreviewCard
import com.example.ui.components.StudioToggleRow
import com.example.ui.components.shouldStackPanes
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens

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
    customization: PlayerCustomization = PlayerCustomization(),
    uiConfig: UiCustomizationConfig = UiCustomizationConfig(),
    savedProfiles: List<SavedUiProfile> = emptyList(),
    onUpdateCustomization: ((PlayerCustomization) -> PlayerCustomization) -> Unit = {},
    onUpdateUiConfig: ((UiCustomizationConfig) -> UiCustomizationConfig) -> Unit = {},
    onApplyPresetPack: (UiPresetPack) -> Unit = {},
    onSaveProfile: (String) -> Boolean = { false },
    onApplyProfile: (SavedUiProfile) -> Unit = {},
    onDeleteProfile: (String) -> Unit = {},
    onExportJson: () -> String = { uiConfig.toJson() },
    onImportJson: (String) -> Boolean = { false },
    onResetUiConfig: () -> Unit = {},
    onPreviewVoice: () -> Unit = {},
    onPreviewSfx: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = LocalThemeTokens.current
    var activeTab by remember { mutableStateOf(SettingsStudioTab.LOOK) }
    var searchQuery by remember { mutableStateOf("") }
    var showResetProgressDialog by remember { mutableStateOf(false) }
    var showJsonBackupDialog by remember { mutableStateOf(false) }
    var progressCleared by remember { mutableStateOf(false) }
    val settingsBgRes = remember { BundledArtCatalog.cloudNexusBannerRes() }

    Box(modifier = Modifier.fillMaxSize()) {
        CustomizableBackdropLayer(
            screenId = BackdropScreenId.SETTINGS,
            imageRes = settingsBgRes,
            contentDescription = "Settings sanctuary atmosphere"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = (16f * tokens.paddingScale).dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = tokens.accentPrimary
                        )
                    }
                    Column {
                        Text(
                            text = if (isFromPause) "PAUSE SETTINGS" else "SETTINGS STUDIO",
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Themes, tabs, screens, HUD, controls & profiles",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        onResetDefaults()
                        onResetUiConfig()
                    },
                    border = BorderStroke(0.75.dp, tokens.outline),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_reset_defaults_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = tokens.accentTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("DEFAULTS", style = MaterialTheme.typography.labelSmall, color = tokens.accentTertiary, maxLines = 1)
                }
            }

            // Live Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search theme, hex, blur, font, tabs, HUD, dodge, audio...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.accentPrimary)
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("settings_search_clear")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = tokens.textSecondary)
                        }
                    }
                } else null,
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_input")
            )

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val twoPane = !shouldStackPanes(maxWidth.value)

                val tabContent: @Composable () -> Unit = {
                    val isSearching = searchQuery.isNotBlank()
                    val q = searchQuery.trim().lowercase()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)
                    ) {
                        if (!twoPane) {
                            StudioLivePreviewCard(
                                accentLabel = if (uiConfig.customAccentHex.isNotEmpty()) {
                                    uiConfig.customAccentHex
                                } else {
                                    customization.uiAccentTheme.displayLabel
                                }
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
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (isSearching || activeTab == SettingsStudioTab.LOOK) {
                            LookCustomizationTab(
                                uiConfig = uiConfig,
                                customization = customization,
                                searchQuery = searchQuery,
                                onUpdateUiConfig = onUpdateUiConfig,
                                onUpdateCustomization = onUpdateCustomization,
                                onOpenCustomizeStudio = onOpenCustomizeStudio
                            )
                        }

                        if (isSearching || activeTab == SettingsStudioTab.LAYOUT) {
                            LayoutCustomizationTab(
                                uiConfig = uiConfig,
                                menuCinematicBackdrop = settings.menuCinematicBackdrop,
                                searchQuery = searchQuery,
                                onMenuBackdropToggle = onMenuBackdropToggle,
                                onUpdateUiConfig = onUpdateUiConfig
                            )
                        }

                        if (!isSearching && activeTab == SettingsStudioTab.HUD ||
                            (isSearching && listOf("hud", "bar", "badge", "focus", "tip", "scale", "opacity", "hazard", "perk", "gamepad").any { q.contains(it) })
                        ) {
                            HudCustomizationTab(
                                uiConfig = uiConfig,
                                hudScale = settings.hudScale,
                                hudOpacity = settings.hudOpacity,
                                onHudScaleChange = onHudScaleChange,
                                onHudScaleFinished = onHudScaleFinished,
                                onHudOpacityChange = onHudOpacityChange,
                                onHudOpacityFinished = onHudOpacityFinished,
                                onUpdateUiConfig = onUpdateUiConfig,
                                onOpenTouchEditor = onOpenTouchEditor
                            )
                        }

                        if (!isSearching && activeTab == SettingsStudioTab.CONTROLS ||
                            (isSearching && listOf("control", "key", "pad", "dodge", "combo", "difficulty", "graphics", "visual", "pbr", "hazard", "hitbox", "survival").any { q.contains(it) })
                        ) {
                            GameplayAndControlsTab(
                                settings = settings,
                                onDifficultyChange = onDifficultyChange,
                                onQualityChange = onQualityChange,
                                onVisualStyleChange = onVisualStyleChange,
                                onStageHazardsToggle = onStageHazardsToggle,
                                onTrainingHitboxesToggle = onTrainingHitboxesToggle,
                                onSurvivalRampToggle = onSurvivalRampToggle,
                                onDedicatedDodgeToggle = onDedicatedDodgeToggle,
                                onAutoComboToggle = onAutoComboToggle,
                                onTouchLayoutPresetChange = onTouchLayoutPresetChange,
                                onTouchEdgeInsetChange = onTouchEdgeInsetChange,
                                onPersistSettings = onHudScaleFinished,
                                onRebindAction = onRebindAction,
                                onResetBindingProfile = onResetBindingProfile,
                                onOpenTouchEditor = onOpenTouchEditor
                            )
                        }

                        if (!isSearching && activeTab == SettingsStudioTab.AUDIO ||
                            (isSearching && listOf("audio", "sfx", "music", "voice", "announcer", "pitch", "speed", "haptic", "callsign", "title", "badge", "border").any { q.contains(it) })
                        ) {
                            AudioIdentityTab(
                                customization = customization,
                                sfxVolume = settings.sfxVolume,
                                musicVolume = settings.musicVolume,
                                announcerEnabled = settings.announcerEnabled,
                                hapticsEnabled = settings.hapticsEnabled,
                                onSfxVolumeChange = onSfxVolumeChange,
                                onSfxVolumeFinished = onSfxVolumeFinished,
                                onMusicVolumeChange = onMusicVolumeChange,
                                onMusicVolumeFinished = onMusicVolumeFinished,
                                onAnnouncerToggle = onAnnouncerToggle,
                                onHapticsToggle = onHapticsToggle,
                                onUpdateCustomization = onUpdateCustomization,
                                onPreviewVoice = onPreviewVoice,
                                onPreviewSfx = onPreviewSfx
                            )
                        }

                        if (!isSearching && activeTab == SettingsStudioTab.PROFILES ||
                            (isSearching && listOf("preset", "profile", "backup", "json", "export", "import", "cloud", "reset").any { q.contains(it) })
                        ) {
                            ProfilesBackupTab(
                                savedProfiles = savedProfiles,
                                onApplyPreset = onApplyPresetPack,
                                onSaveProfile = onSaveProfile,
                                onApplyProfile = onApplyProfile,
                                onDeleteProfile = onDeleteProfile,
                                onOpenJsonBackup = { showJsonBackupDialog = true },
                                onResetUiConfig = onResetUiConfig,
                                onResetDefaults = onResetDefaults,
                                onOpenResetProgress = {
                                    progressCleared = false
                                    showResetProgressDialog = true
                                },
                                onOpenCloudHub = onOpenCloudHub
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (twoPane) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(236.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioLivePreviewCard(
                                accentLabel = if (uiConfig.customAccentHex.isNotEmpty()) {
                                    uiConfig.customAccentHex
                                } else {
                                    customization.uiAccentTheme.displayLabel
                                }
                            )
                            SettingsStudioTab.entries.forEach { tab ->
                                val selected = activeTab == tab && searchQuery.isBlank()
                                Surface(
                                    color = if (selected) tokens.accentPrimary.copy(alpha = 0.20f) else tokens.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        if (selected) 1.dp else 0.5.dp,
                                        if (selected) tokens.accentPrimary else tokens.outline.copy(alpha = 0.55f)
                                    ),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_tab_${tab.name.lowercase()}")
                                        .clickable {
                                            searchQuery = ""
                                            activeTab = tab
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = tab.displayLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) tokens.accentPrimary else tokens.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            tabContent()
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("settings_quick_jump_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsStudioTab.entries.forEach { tab ->
                                val selected = activeTab == tab && searchQuery.isBlank()
                                Surface(
                                    color = if (selected) tokens.accentPrimary.copy(alpha = 0.20f) else tokens.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        if (selected) 1.dp else 0.5.dp,
                                        if (selected) tokens.accentPrimary else tokens.outline.copy(alpha = 0.55f)
                                    ),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                                        .testTag("settings_tab_${tab.name.lowercase()}")
                                        .clickable {
                                            searchQuery = ""
                                            activeTab = tab
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            text = tab.displayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (selected) tokens.accentPrimary else tokens.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            tabContent()
                        }
                    }
                }
            }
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

    if (showJsonBackupDialog) {
        JsonBackupDialog(
            initialExportJson = onExportJson(),
            onImportJson = onImportJson,
            onDismiss = { showJsonBackupDialog = false }
        )
    }
}

@Composable
private fun GameplayAndControlsTab(
    settings: GameSettings,
    onDifficultyChange: (Difficulty) -> Unit,
    onQualityChange: (GraphicsQuality) -> Unit,
    onVisualStyleChange: (VisualStyle) -> Unit,
    onStageHazardsToggle: (Boolean) -> Unit,
    onTrainingHitboxesToggle: (Boolean) -> Unit,
    onSurvivalRampToggle: (Boolean) -> Unit,
    onDedicatedDodgeToggle: (Boolean) -> Unit,
    onAutoComboToggle: (Boolean) -> Unit,
    onTouchLayoutPresetChange: (TouchLayoutPreset) -> Unit,
    onTouchEdgeInsetChange: (Float) -> Unit,
    onPersistSettings: () -> Unit,
    onRebindAction: (BindingProfile, BindableAction, Int) -> BindableAction?,
    onResetBindingProfile: (BindingProfile) -> Unit,
    onOpenTouchEditor: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    var gameplayOpen by remember { mutableStateOf(true) }
    var remapOpen by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)) {
        StudioAccordionCard(
            title = "GAMEPLAY & GRAPHICS",
            subtitle = "${settings.difficulty.label} • ${settings.graphicsQuality.label} • ${settings.visualStyle.label}",
            expanded = gameplayOpen,
            onToggle = { gameplayOpen = !gameplayOpen },
            testTag = "settings_acc_gameplay"
        ) {
            StudioChipSelector("AI DIFFICULTY", Difficulty.entries, settings.difficulty, tokens.accentTertiary, { it.label }, { "settings_diff_${it.name.lowercase()}" }, onDifficultyChange)
            StudioChipSelector("GRAPHICS QUALITY", GraphicsQuality.entries, settings.graphicsQuality, tokens.accentPrimary, { it.label }, { "settings_gfx_${it.name.lowercase()}" }, onQualityChange)
            StudioChipSelector(
                "VISUAL SHADER STYLE",
                VisualStyle.entries,
                settings.visualStyle,
                tokens.accentSecondary,
                {
                    when (it) {
                        VisualStyle.PBR_REALISTIC -> "PBR"
                        VisualStyle.CEL_ANIME -> "CEL-ANIME"
                        VisualStyle.NEON_ARCADE -> "NEON"
                    }
                },
                { "settings_style_${it.name.lowercase()}" },
                onVisualStyleChange
            )
            StudioToggleRow("Stage Hazards & Gravity", "Volcanic Edge Heat & Space Low Gravity", settings.stageHazardsEnabled, "settings_hazards_switch", onStageHazardsToggle)
            StudioToggleRow("Training Hitboxes & Hurtboxes", "Show 3D collision & attack boxes in Training mode", settings.trainingShowHitboxes, "settings_hitboxes_switch", onTrainingHitboxesToggle)
            StudioToggleRow(stringResource(R.string.settings_survival_ramp_title), stringResource(R.string.settings_survival_ramp_desc), settings.survivalDifficultyRamp, "settings_survival_ramp_switch", onSurvivalRampToggle)
            StudioToggleRow("Dedicated Dodge Button", "Adds tactile Dodge button to right cluster", settings.dedicatedDodgeButton, "settings_dodge_button_switch", onDedicatedDodgeToggle)
            StudioToggleRow("One-Button Auto-Combo", "Tap Light repeatedly to chain L → L → H → Special", settings.autoComboEnabled, "settings_auto_combo_switch", onAutoComboToggle)
        }

        StudioAccordionCard(
            title = "TOUCH, KEYBOARD & GAMEPAD",
            subtitle = "${settings.touchLayoutPreset.label} preset & custom bindings",
            expanded = remapOpen,
            onToggle = { remapOpen = !remapOpen },
            accent = tokens.accentTertiary,
            testTag = "settings_acc_remap"
        ) {
            ControlRemapSection(
                bindings = settings.controlBindings,
                touchLayoutPreset = settings.touchLayoutPreset,
                touchEdgeInsetDp = settings.touchEdgeInsetDp,
                onSelectTouchPreset = onTouchLayoutPresetChange,
                onTouchEdgeInsetChange = onTouchEdgeInsetChange,
                onPersistSettings = onPersistSettings,
                onRebindAction = onRebindAction,
                onResetProfile = onResetBindingProfile,
                isCustomTouchLayout = settings.customTouchLayout.hasCustomPlacements,
                onOpenTouchEditor = onOpenTouchEditor,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
