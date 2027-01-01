package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppFontStyle
import com.example.model.CardBorderId
import com.example.model.CardShapeStyle
import com.example.model.ColorblindPaletteId
import com.example.model.HealthBarStyle
import com.example.model.MotionSpeedMode
import com.example.model.MusicMoodId
import com.example.model.NavBarStyle
import com.example.model.PlayerBadgeId
import com.example.model.PlayerCustomization
import com.example.model.PlayerTitleId
import com.example.model.SavedUiProfile
import com.example.model.SfxPackId
import com.example.model.StageMoodId
import com.example.model.StartupRouteOption
import com.example.model.SurfaceThemeId
import com.example.model.UiAccentThemeId
import com.example.model.UiCustomizationConfig
import com.example.model.UiDensityMode
import com.example.model.UiPresetCatalog
import com.example.model.UiPresetPack
import com.example.model.VfxHueId
import com.example.ui.components.CustomHexAccentEditor
import com.example.ui.components.HomeCardsCustomizerSection
import com.example.ui.components.MenuTabCustomizerSection
import com.example.ui.components.PerScreenBackdropEditor
import com.example.ui.components.StudioAccordionCard
import com.example.ui.components.StudioChipSelector
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.StudioToggleRow
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens

@Composable
fun LookCustomizationTab(
    uiConfig: UiCustomizationConfig,
    customization: PlayerCustomization,
    searchQuery: String,
    onUpdateUiConfig: ((UiCustomizationConfig) -> UiCustomizationConfig) -> Unit,
    onUpdateCustomization: ((PlayerCustomization) -> PlayerCustomization) -> Unit,
    onOpenCustomizeStudio: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val q = searchQuery.trim().lowercase()
    fun matches(vararg words: String): Boolean = q.isEmpty() || words.any { it.contains(q, ignoreCase = true) }

    var themeOpen by remember { mutableStateOf(true) }
    var shapeOpen by remember { mutableStateOf(true) }
    var fontOpen by remember { mutableStateOf(false) }
    var backdropOpen by remember { mutableStateOf(false) }
    var fxOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)) {
        if (matches("theme", "surface", "oled", "light", "dark", "slate", "accent", "color", "hex", "colorblind")) {
            StudioAccordionCard(
                title = "THEME & COLORS",
                subtitle = "${uiConfig.surfaceTheme.displayLabel} • ${customization.uiAccentTheme.displayLabel}",
                expanded = themeOpen || q.isNotEmpty(),
                onToggle = { themeOpen = !themeOpen },
                testTag = "settings_acc_theme"
            ) {
                StudioChipSelector(
                    label = "SURFACE THEME",
                    options = SurfaceThemeId.entries,
                    selected = uiConfig.surfaceTheme,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_surface_${it.name.lowercase()}" },
                    onSelect = { id -> onUpdateUiConfig { it.copy(surfaceTheme = id) } }
                )
                StudioChipSelector(
                    label = "ACCENT PRESET",
                    options = UiAccentThemeId.entries,
                    selected = customization.uiAccentTheme,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_accent_${it.name.lowercase()}" },
                    onSelect = { accent ->
                        onUpdateCustomization { it.copy(uiAccentTheme = accent) }
                        onUpdateUiConfig { it.copy(customAccentHex = "") }
                    }
                )
                CustomHexAccentEditor(
                    currentHex = uiConfig.customAccentHex,
                    onApplyHex = { hex -> onUpdateUiConfig { it.copy(customAccentHex = hex) } },
                    onClearHex = { onUpdateUiConfig { it.copy(customAccentHex = "") } }
                )
                StudioChipSelector(
                    label = "COLORBLIND & COMBAT PALETTE",
                    options = ColorblindPaletteId.entries,
                    selected = customization.colorblindPalette,
                    accent = tokens.accentTertiary,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_colorblind_${it.name.lowercase()}" },
                    onSelect = { pal -> onUpdateCustomization { it.copy(colorblindPalette = pal) } }
                )
            }
        }

        if (matches("shape", "corner", "round", "sharp", "pill", "density", "spacing", "glow", "border")) {
            StudioAccordionCard(
                title = "SHAPE, BORDER & DENSITY",
                subtitle = "${uiConfig.cardShapeStyle.displayLabel} • ${uiConfig.densityMode.displayLabel}",
                expanded = shapeOpen || q.isNotEmpty(),
                onToggle = { shapeOpen = !shapeOpen },
                accent = tokens.accentTertiary,
                testTag = "settings_acc_shape"
            ) {
                StudioChipSelector(
                    label = "CARD CORNER STYLE",
                    options = CardShapeStyle.entries,
                    selected = uiConfig.cardShapeStyle,
                    accent = tokens.accentTertiary,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_shape_${it.name.lowercase()}" },
                    onSelect = { s -> onUpdateUiConfig { it.copy(cardShapeStyle = s) } }
                )
                StudioSliderRow(
                    label = "Corner Roundness Scale",
                    valueText = "${(uiConfig.cornerScale * 100).toInt()}%",
                    value = uiConfig.cornerScale,
                    valueRange = 0.5f..1.5f,
                    accent = tokens.accentTertiary,
                    testTag = "settings_corner_scale_slider",
                    onValueChange = { v -> onUpdateUiConfig { it.copy(cornerScale = v) } }
                )
                StudioChipSelector(
                    label = "UI DENSITY",
                    options = UiDensityMode.entries,
                    selected = uiConfig.densityMode,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_density_${it.name.lowercase()}" },
                    onSelect = { d -> onUpdateUiConfig { it.copy(densityMode = d) } }
                )
                StudioToggleRow(
                    title = "Accent Border Glow",
                    subtitle = "Highlight active cards and headers with stronger accent borders",
                    checked = uiConfig.borderGlowEnabled,
                    tag = "settings_border_glow_switch",
                    onCheckedChange = { on -> onUpdateUiConfig { it.copy(borderGlowEnabled = on) } }
                )
            }
        }

        if (matches("font", "typography", "text", "scale", "motion", "animation", "speed", "reduced")) {
            StudioAccordionCard(
                title = "TYPOGRAPHY & MOTION",
                subtitle = "${uiConfig.fontStyle.displayLabel} • ${(uiConfig.fontScale * 100).toInt()}% • ${uiConfig.motionSpeed.displayLabel}",
                expanded = fontOpen || q.isNotEmpty(),
                onToggle = { fontOpen = !fontOpen },
                testTag = "settings_acc_font"
            ) {
                StudioChipSelector(
                    label = "FONT FAMILY",
                    options = AppFontStyle.entries,
                    selected = uiConfig.fontStyle,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_font_${it.name.lowercase()}" },
                    onSelect = { f -> onUpdateUiConfig { it.copy(fontStyle = f) } }
                )
                StudioSliderRow(
                    label = "Text Size Scale",
                    valueText = "${(uiConfig.fontScale * 100).toInt()}%",
                    value = uiConfig.fontScale,
                    valueRange = 0.85f..1.30f,
                    testTag = "settings_font_scale_slider",
                    onValueChange = { v -> onUpdateUiConfig { it.copy(fontScale = v) } }
                )
                StudioChipSelector(
                    label = "ANIMATION & MOTION SPEED",
                    options = MotionSpeedMode.entries,
                    selected = uiConfig.motionSpeed,
                    accent = tokens.accentTertiary,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_motion_${it.name.lowercase()}" },
                    onSelect = { m -> onUpdateUiConfig { it.copy(motionSpeed = m) } }
                )
            }
        }

        if (matches("backdrop", "dim", "blur", "gradient", "wallpaper", "background", "spotlight")) {
            StudioAccordionCard(
                title = "BACKDROP DIM, BLUR & GRADIENT",
                subtitle = "Global or per-screen atmosphere",
                expanded = backdropOpen || q.isNotEmpty(),
                onToggle = { backdropOpen = !backdropOpen },
                accent = tokens.accentTertiary,
                testTag = "settings_acc_backdrop"
            ) {
                PerScreenBackdropEditor(
                    config = uiConfig,
                    onUpdateGlobal = { g -> onUpdateUiConfig { it.copy(globalBackdrop = g) } },
                    onUpdateScreen = { scr, ov ->
                        onUpdateUiConfig { cur ->
                            val next = cur.screenBackdropOverrides.toMutableMap()
                            if (ov == null) next.remove(scr) else next[scr] = ov
                            cur.copy(screenBackdropOverrides = next)
                        }
                    }
                )
            }
        }

        if (matches("stage", "mood", "vfx", "hue", "art", "skin", "fighter")) {
            StudioAccordionCard(
                title = "STAGE MOOD & VFX HUE",
                subtitle = "${customization.stageMood.displayLabel} • ${customization.vfxHue.displayLabel}",
                expanded = fxOpen || q.isNotEmpty(),
                onToggle = { fxOpen = !fxOpen },
                testTag = "settings_acc_fx"
            ) {
                StudioChipSelector(
                    label = "STAGE LIGHTING MOOD",
                    options = StageMoodId.entries,
                    selected = customization.stageMood,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_stagemood_${it.name.lowercase()}" },
                    onSelect = { mood -> onUpdateCustomization { it.copy(stageMood = mood) } }
                )
                StudioChipSelector(
                    label = "COMBAT VFX HUE",
                    options = VfxHueId.entries,
                    selected = customization.vfxHue,
                    accent = tokens.accentTertiary,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_vfxhue_${it.name.lowercase()}" },
                    onSelect = { hue -> onUpdateCustomization { it.copy(vfxHue = hue) } }
                )
                OutlinedButton(
                    onClick = onOpenCustomizeStudio,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_open_customize_button")
                ) {
                    Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Fighter Skins & Art Studio", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun LayoutCustomizationTab(
    uiConfig: UiCustomizationConfig,
    menuCinematicBackdrop: Boolean,
    searchQuery: String,
    onMenuBackdropToggle: (Boolean) -> Unit,
    onUpdateUiConfig: ((UiCustomizationConfig) -> UiCustomizationConfig) -> Unit
) {
    val tokens = LocalThemeTokens.current
    val q = searchQuery.trim().lowercase()
    fun matches(vararg words: String): Boolean = q.isEmpty() || words.any { it.contains(q, ignoreCase = true) }

    var tabsOpen by remember { mutableStateOf(true) }
    var cardsOpen by remember { mutableStateOf(true) }
    var startupOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)) {
        if (matches("tab", "menu", "reorder", "hide", "show", "order")) {
            StudioAccordionCard(
                title = "MAIN MENU TABS",
                subtitle = "Reorder or hide tabs (${uiConfig.visibleMenuTabs.size} visible)",
                expanded = tabsOpen || q.isNotEmpty(),
                onToggle = { tabsOpen = !tabsOpen },
                testTag = "settings_acc_menu_tabs"
            ) {
                MenuTabCustomizerSection(
                    config = uiConfig,
                    onMoveTab = { tab, delta -> onUpdateUiConfig { it.moveMenuTab(tab, delta) } },
                    onToggleTab = { tab ->
                        val (updated, ok) = uiConfig.toggleMenuTabVisible(tab)
                        if (ok) onUpdateUiConfig { updated }
                        ok
                    }
                )
            }
        }

        if (matches("card", "home", "pin", "quick", "goal", "bounty", "loadout", "daily")) {
            StudioAccordionCard(
                title = "HOME QUICK-ACTION CARDS",
                subtitle = "Pin or hide dashboard cards",
                expanded = cardsOpen || q.isNotEmpty(),
                onToggle = { cardsOpen = !cardsOpen },
                accent = tokens.accentTertiary,
                testTag = "settings_acc_home_cards"
            ) {
                HomeCardsCustomizerSection(
                    config = uiConfig,
                    onToggleVisible = { card -> onUpdateUiConfig { it.toggleHomeCardVisible(card) } },
                    onTogglePinned = { card -> onUpdateUiConfig { it.toggleHomeCardPinned(card) } }
                )
            }
        }

        if (matches("startup", "start", "screen", "nav", "rail", "bar", "backdrop", "cinematic")) {
            StudioAccordionCard(
                title = "STARTUP SCREEN & NAVIGATION",
                subtitle = "Opens on ${uiConfig.startupRoute.displayLabel} • ${uiConfig.navBarStyle.displayLabel}",
                expanded = startupOpen || q.isNotEmpty(),
                onToggle = { startupOpen = !startupOpen },
                testTag = "settings_acc_startup"
            ) {
                StudioChipSelector(
                    label = "DEFAULT STARTUP SCREEN",
                    options = StartupRouteOption.entries,
                    selected = uiConfig.startupRoute,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_startup_${it.name.lowercase()}" },
                    onSelect = { r -> onUpdateUiConfig { it.copy(startupRoute = r) } }
                )
                StudioChipSelector(
                    label = "NAVIGATION BAR STYLE",
                    options = NavBarStyle.entries,
                    selected = uiConfig.navBarStyle,
                    accent = tokens.accentTertiary,
                    itemLabel = { it.displayLabel },
                    itemTag = { "settings_navstyle_${it.name.lowercase()}" },
                    onSelect = { n -> onUpdateUiConfig { it.copy(navBarStyle = n) } }
                )
                StudioToggleRow(
                    title = "Main Menu Cinematic Backdrop",
                    subtitle = "Show key art backdrop instead of live 3D showcase",
                    checked = menuCinematicBackdrop,
                    tag = "settings_menu_backdrop_switch",
                    onCheckedChange = onMenuBackdropToggle
                )
            }
        }
    }
}

@Composable
fun HudCustomizationTab(
    uiConfig: UiCustomizationConfig,
    hudScale: Float,
    hudOpacity: Float,
    onHudScaleChange: (Float) -> Unit,
    onHudScaleFinished: () -> Unit,
    onHudOpacityChange: (Float) -> Unit,
    onHudOpacityFinished: () -> Unit,
    onUpdateUiConfig: ((UiCustomizationConfig) -> UiCustomizationConfig) -> Unit,
    onOpenTouchEditor: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    val hud = uiConfig.hud
    var barsOpen by remember { mutableStateOf(true) }
    var badgesOpen by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)) {
        StudioAccordionCard(
            title = "HEALTH BARS, SCALE & OPACITY",
            subtitle = "${hud.healthBarStyle.displayLabel} • ${(hudScale * 100).toInt()}% scale",
            expanded = barsOpen,
            onToggle = { barsOpen = !barsOpen },
            testTag = "settings_acc_hud_bars"
        ) {
            StudioChipSelector(
                label = "HEALTH BAR STYLE",
                options = HealthBarStyle.entries,
                selected = hud.healthBarStyle,
                itemLabel = { it.displayLabel },
                itemTag = { "settings_hbar_${it.name.lowercase()}" },
                onSelect = { s -> onUpdateUiConfig { it.copy(hud = it.hud.copy(healthBarStyle = s)) } }
            )
            StudioSliderRow(
                label = "HUD Scale",
                valueText = "${(hudScale * 100).toInt()}%",
                value = hudScale,
                valueRange = 0.8f..1.2f,
                testTag = "settings_hud_scale_slider",
                onValueChange = onHudScaleChange,
                onValueChangeFinished = onHudScaleFinished
            )
            StudioSliderRow(
                label = "HUD Opacity",
                valueText = "${(hudOpacity * 100).toInt()}%",
                value = hudOpacity,
                valueRange = 0.5f..1.0f,
                accent = tokens.accentTertiary,
                testTag = "settings_hud_opacity_slider",
                onValueChange = onHudOpacityChange,
                onValueChangeFinished = onHudOpacityFinished
            )
            OutlinedButton(
                onClick = onOpenTouchEditor,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_hud_open_touch_editor")
            ) {
                Text("Customize On-Screen Button Positions", maxLines = 1)
            }
        }

        StudioAccordionCard(
            title = "IN-MATCH HUD BADGES",
            subtitle = "Choose which live pills & prompts appear",
            expanded = badgesOpen,
            onToggle = { badgesOpen = !badgesOpen },
            accent = tokens.accentTertiary,
            testTag = "settings_acc_hud_badges"
        ) {
            StudioToggleRow("Start in Focus Mode", "Hide secondary HUD badges automatically each match", hud.defaultFocusMode, "settings_hud_default_focus") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(defaultFocusMode = v)) }
            }
            StudioToggleRow("Tactical Tip Pill", "Contextual tips for Rage Art, Training & guard breaks", hud.showTacticalTip, "settings_hud_tip") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showTacticalTip = v)) }
            }
            StudioToggleRow("Corner, Ghost & Destruction Strip", "Show stage damage level, corner HP & ghost name", hud.showCornerStrip, "settings_hud_corner_strip") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showCornerStrip = v)) }
            }
            StudioToggleRow("Hazard Warnings", "Show live stage hazard alert pills", hud.showHazardWarnings, "settings_hud_hazard") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showHazardWarnings = v)) }
            }
            StudioToggleRow("Overdrive Badge", "Highlight comeback Overdrive activation", hud.showOverdriveBadge, "settings_hud_overdrive") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showOverdriveBadge = v)) }
            }
            StudioToggleRow("Active Perk Badges", "Show drafted Survival & Tower perks", hud.showPerkBadges, "settings_hud_perks") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showPerkBadges = v)) }
            }
            StudioToggleRow("Combo Damage Scaling", "Show live scaling % during multi-hit combos", hud.showComboScaling, "settings_hud_scaling") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showComboScaling = v)) }
            }
            StudioToggleRow("Controller Connected Badge", "Show PAD badge when Bluetooth gamepad is active", hud.showGamepadBadge, "settings_hud_gamepad") { v ->
                onUpdateUiConfig { it.copy(hud = it.hud.copy(showGamepadBadge = v)) }
            }
        }
    }
}

@Composable
fun AudioIdentityTab(
    customization: PlayerCustomization,
    sfxVolume: Float,
    musicVolume: Float,
    announcerEnabled: Boolean,
    hapticsEnabled: Boolean,
    onSfxVolumeChange: (Float) -> Unit,
    onSfxVolumeFinished: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onMusicVolumeFinished: () -> Unit,
    onAnnouncerToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onUpdateCustomization: ((PlayerCustomization) -> PlayerCustomization) -> Unit,
    onPreviewVoice: () -> Unit,
    onPreviewSfx: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    var audioOpen by remember { mutableStateOf(true) }
    var voiceOpen by remember { mutableStateOf(true) }
    var identityOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)) {
        StudioAccordionCard(
            title = "VOLUME, MUSIC & SFX PACK",
            subtitle = "${customization.musicMood.displayLabel} • ${customization.sfxPack.displayLabel}",
            expanded = audioOpen,
            onToggle = { audioOpen = !audioOpen },
            testTag = "settings_acc_audio"
        ) {
            StudioSliderRow("SFX Volume", "${(sfxVolume * 100).toInt()}%", sfxVolume, 0f..1f, tokens.accentPrimary, "settings_sfx_slider", onSfxVolumeChange, onSfxVolumeFinished)
            StudioSliderRow("Combat Music", "${(musicVolume * 100).toInt()}%", musicVolume, 0f..1f, tokens.accentTertiary, "settings_music_slider", onMusicVolumeChange, onMusicVolumeFinished)
            StudioChipSelector(
                label = "MUSIC MOOD",
                options = MusicMoodId.entries,
                selected = customization.musicMood,
                itemLabel = { it.displayLabel },
                itemTag = { "settings_musicmood_${it.name.lowercase()}" },
                onSelect = { m -> onUpdateCustomization { it.copy(musicMood = m) } }
            )
            StudioChipSelector(
                label = "SFX IMPACT PACK",
                options = SfxPackId.entries,
                selected = customization.sfxPack,
                accent = tokens.accentTertiary,
                itemLabel = { it.displayLabel },
                itemTag = { "settings_sfxpack_${it.name.lowercase()}" },
                onSelect = { p -> onUpdateCustomization { it.copy(sfxPack = p) } }
            )
            OutlinedButton(
                onClick = onPreviewSfx,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("settings_preview_sfx")
            ) { Text("Test Impact Sound") }
            StudioToggleRow("Haptic Feedback", "Vibration on strikes, parries & joystick flicks", hapticsEnabled, "settings_haptics_switch", onHapticsToggle)
        }

        StudioAccordionCard(
            title = "VOICE ANNOUNCER",
            subtitle = "Pitch ${(customization.announcerPitch * 100).toInt()}% • Speed ${(customization.announcerSpeed * 100).toInt()}%",
            expanded = voiceOpen,
            onToggle = { voiceOpen = !voiceOpen },
            accent = tokens.accentTertiary,
            testTag = "settings_acc_voice"
        ) {
            StudioToggleRow("Voice Announcer", "Round & K.O. speech callouts", announcerEnabled, "settings_announcer_switch", onAnnouncerToggle)
            StudioSliderRow("Voice Pitch", "${(customization.announcerPitch * 100).toInt()}%", customization.announcerPitch, 0.60f..1.40f, tokens.accentTertiary, "settings_voice_pitch", { v ->
                onUpdateCustomization { it.copy(announcerPitch = v) }
            })
            StudioSliderRow("Voice Speed", "${(customization.announcerSpeed * 100).toInt()}%", customization.announcerSpeed, 0.75f..1.35f, tokens.accentPrimary, "settings_voice_speed", { v ->
                onUpdateCustomization { it.copy(announcerSpeed = v) }
            })
            OutlinedButton(
                onClick = onPreviewVoice,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("settings_preview_voice")
            ) { Text("Preview Announcer Voice") }
        }

        StudioAccordionCard(
            title = "PLAYER CARD IDENTITY",
            subtitle = "${customization.playerCallsign} • ${customization.titleId.displayLabel}",
            expanded = identityOpen,
            onToggle = { identityOpen = !identityOpen },
            testTag = "settings_acc_identity"
        ) {
            var callsignDraft by remember(customization.playerCallsign) { mutableStateOf(customization.playerCallsign) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = callsignDraft,
                    onValueChange = { callsignDraft = it.take(18) },
                    label = { Text("Callsign") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("settings_callsign_input")
                )
                Button(
                    onClick = { onUpdateCustomization { it.copy(playerCallsign = callsignDraft) } },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("settings_callsign_save")
                ) { Text("SAVE") }
            }
            StudioChipSelector("TITLE", PlayerTitleId.entries, customization.titleId, itemLabel = { it.displayLabel }, itemTag = { "settings_title_${it.name.lowercase()}" }) { t ->
                onUpdateCustomization { it.copy(titleId = t) }
            }
            StudioChipSelector("BADGE", PlayerBadgeId.entries, customization.badgeId, accent = tokens.accentTertiary, itemLabel = { it.displayLabel }, itemTag = { "settings_badge_${it.name.lowercase()}" }) { b ->
                onUpdateCustomization { it.copy(badgeId = b) }
            }
            StudioChipSelector("CARD BORDER", CardBorderId.entries, customization.cardBorderId, itemLabel = { it.displayLabel }, itemTag = { "settings_border_${it.name.lowercase()}" }) { cb ->
                onUpdateCustomization { it.copy(cardBorderId = cb) }
            }
        }
    }
}

@Composable
fun ProfilesBackupTab(
    savedProfiles: List<SavedUiProfile>,
    onApplyPreset: (UiPresetPack) -> Unit,
    onSaveProfile: (String) -> Boolean,
    onApplyProfile: (SavedUiProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenJsonBackup: () -> Unit,
    onResetUiConfig: () -> Unit,
    onResetDefaults: () -> Unit,
    onOpenResetProgress: () -> Unit,
    onOpenCloudHub: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    var profileName by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy((10f * tokens.spacingScale).dp)) {
        StudioAccordionCard(
            title = "ONE-TAP PRESET PACKS",
            subtitle = "Instant curated looks for every style",
            expanded = true,
            onToggle = {},
            testTag = "settings_acc_presets"
        ) {
            UiPresetCatalog.packs.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { pack ->
                        Surface(
                            color = tokens.elevated,
                            border = BorderStroke(0.5.dp, tokens.accentPrimary.copy(alpha = 0.50f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                                .testTag("settings_preset_${pack.id}")
                                .clickable {
                                    onApplyPreset(pack)
                                    statusText = "Applied preset: ${pack.name}"
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(pack.name, style = MaterialTheme.typography.labelLarge, color = tokens.accentPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pack.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        StudioAccordionCard(
            title = "SAVED CUSTOM PROFILES (${savedProfiles.size})",
            subtitle = "Save, switch & manage your setups",
            expanded = true,
            onToggle = {},
            accent = tokens.accentTertiary,
            testTag = "settings_acc_profiles"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it.take(28) },
                    placeholder = { Text("Profile name (e.g. Night Pro)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("settings_profile_name_input")
                )
                Button(
                    onClick = {
                        val ok = onSaveProfile(profileName)
                        if (ok) {
                            statusText = "Saved profile \"$profileName\""
                            profileName = ""
                        } else {
                            statusText = "Enter a profile name first."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("settings_profile_save_btn")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SAVE", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            if (savedProfiles.isEmpty()) {
                Text(
                    text = "No custom profiles saved yet. Tune your look and tap SAVE.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            } else {
                savedProfiles.forEach { profile ->
                    Surface(
                        color = tokens.elevated,
                        border = BorderStroke(0.5.dp, tokens.outline),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).clickable {
                                onApplyProfile(profile)
                                statusText = "Loaded profile: ${profile.name}"
                            }) {
                                Text(profile.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${profile.config.surfaceTheme.displayLabel} • ${profile.config.fontStyle.displayLabel} • ${profile.accentTheme.displayLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onApplyProfile(profile)
                                    statusText = "Loaded profile: ${profile.name}"
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("settings_profile_apply_${profile.id}")
                            ) { Text("USE") }
                            IconButton(
                                onClick = { onDeleteProfile(profile.id) },
                                modifier = Modifier.testTag("settings_profile_delete_${profile.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${profile.name}", tint = CrimsonStrike, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            statusText?.let { msg ->
                Surface(
                    color = EmeraldGuard.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = EmeraldGuard, modifier = Modifier.padding(10.dp))
                }
            }
        }

        StudioAccordionCard(
            title = "BACKUP, CLOUD & RESET",
            subtitle = "Export/import JSON or reset defaults",
            expanded = true,
            onToggle = {},
            testTag = "settings_acc_backup"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenJsonBackup,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("settings_open_json_backup_btn")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("JSON BACKUP", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenCloudHub,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("settings_open_cloud_button")
                ) {
                    Icon(Icons.Filled.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CLOUD HUB", maxLines = 1)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onResetUiConfig()
                        statusText = "Appearance & layout reset to defaults."
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("settings_reset_ui_btn")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("RESET LOOK", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onResetDefaults()
                        onResetUiConfig()
                        statusText = "All settings restored to factory defaults."
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("settings_reset_all_btn")
                ) {
                    Text("RESET ALL", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onOpenResetProgress,
                border = BorderStroke(1.dp, CrimsonStrike.copy(alpha = 0.72f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("settings_reset_progress_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = CrimsonStrike, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Career & Mode Progress", color = CrimsonStrike, maxLines = 1)
            }
        }
    }
}
