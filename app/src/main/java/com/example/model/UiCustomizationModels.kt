package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class SurfaceThemeId(
    val displayLabel: String,
    val description: String,
    val isLight: Boolean,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val elevatedHex: Long,
    val outlineHex: Long,
    val textPrimaryHex: Long,
    val textSecondaryHex: Long
) {
    OBSIDIAN(
        displayLabel = "Obsidian",
        description = "Deep blue-black arena glass",
        isLight = false,
        backgroundHex = 0xFF0A0E17L,
        surfaceHex = 0xFF121826L,
        elevatedHex = 0xFF1B2438L,
        outlineHex = 0xFF2D3A55L,
        textPrimaryHex = 0xFFF4F7FFL,
        textSecondaryHex = 0xFFA3B1C6L
    ),
    OLED_BLACK(
        displayLabel = "OLED Black",
        description = "Pure #000000 battery-saving dark",
        isLight = false,
        backgroundHex = 0xFF000000L,
        surfaceHex = 0xFF090B10L,
        elevatedHex = 0xFF141821L,
        outlineHex = 0xFF262D3DL,
        textPrimaryHex = 0xFFFFFFFFL,
        textSecondaryHex = 0xFF9EABC0L
    ),
    SLATE_STEEL(
        displayLabel = "Slate Steel",
        description = "Cool gunmetal studio contrast",
        isLight = false,
        backgroundHex = 0xFF131922L,
        surfaceHex = 0xFF1D2532L,
        elevatedHex = 0xFF273142L,
        outlineHex = 0xFF3F4E66L,
        textPrimaryHex = 0xFFF2F6FCL,
        textSecondaryHex = 0xFFB0BDD1L
    ),
    DAYLIGHT_LIGHT(
        displayLabel = "Daylight",
        description = "Bright frosted studio light mode",
        isLight = true,
        backgroundHex = 0xFFF2F5FAL,
        surfaceHex = 0xFFFFFFFFL,
        elevatedHex = 0xFFE6ECF5L,
        outlineHex = 0xFFBAC6D8L,
        textPrimaryHex = 0xFF0F172AL,
        textSecondaryHex = 0xFF475569L
    );

    companion object {
        fun fromNameOrDefault(raw: String?): SurfaceThemeId =
            entries.firstOrNull { it.name == raw } ?: OBSIDIAN
    }
}

enum class CardShapeStyle(
    val displayLabel: String,
    val xsDp: Float,
    val smDp: Float,
    val mdDp: Float,
    val lgDp: Float,
    val xlDp: Float
) {
    SHARP("Sharp", 0f, 2f, 4f, 6f, 8f),
    TACTICAL("Tactical", 4f, 8f, 12f, 16f, 24f),
    ROUNDED("Rounded", 8f, 14f, 18f, 22f, 28f),
    PILL("Pill", 12f, 18f, 24f, 28f, 34f);

    companion object {
        fun fromNameOrDefault(raw: String?): CardShapeStyle =
            entries.firstOrNull { it.name == raw } ?: TACTICAL
    }
}

enum class UiDensityMode(
    val displayLabel: String,
    val paddingScale: Float,
    val spacingScale: Float
) {
    COMPACT("Compact", 0.78f, 0.75f),
    BALANCED("Balanced", 1.0f, 1.0f),
    SPACIOUS("Spacious", 1.22f, 1.25f);

    companion object {
        fun fromNameOrDefault(raw: String?): UiDensityMode =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class AppFontStyle(
    val displayLabel: String,
    val subtitle: String
) {
    SCI_FI("Orbitron", "Bold sci-fi display"),
    CYBER("Chakra Petch", "Sharp cyber-athletic"),
    GEOMETRIC("Space Grotesk", "Clean modern tech"),
    CLEAN("Plus Jakarta", "Soft legible sans"),
    MONO("JetBrains Mono", "Tactical monospace");

    companion object {
        fun fromNameOrDefault(raw: String?): AppFontStyle =
            entries.firstOrNull { it.name == raw } ?: SCI_FI
    }
}

enum class MotionSpeedMode(
    val displayLabel: String,
    val durationScale: Float
) {
    CINEMATIC("Cinematic", 1.45f),
    NORMAL("Normal", 1.0f),
    SNAPPY("Snappy", 0.55f),
    REDUCED("Reduced", 0.0f);

    fun scaleMs(baseMs: Int): Int =
        if (durationScale <= 0f) 0 else (baseMs * durationScale).roundToInt().coerceAtLeast(16)

    companion object {
        fun fromNameOrDefault(raw: String?): MotionSpeedMode =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class BackdropGradientStyle(val displayLabel: String) {
    VERTICAL_FADE("Vertical"),
    DIAGONAL_GLOW("Diagonal"),
    RADIAL_SPOTLIGHT("Spotlight"),
    SOLID_MINIMAL("Solid");

    companion object {
        fun fromNameOrDefault(raw: String?): BackdropGradientStyle =
            entries.firstOrNull { it.name == raw } ?: VERTICAL_FADE
    }
}

enum class BackdropScreenId(val displayLabel: String) {
    MAIN_MENU("Main Menu"),
    CHARACTER_SELECT("Fighter Select"),
    STAGE_SELECT("Stage Select"),
    CHALLENGE_TOWER("Challenge Tower"),
    TOURNAMENT_BRACKET("Tournament"),
    CAREER_HUB("Career Hub"),
    REPLAY_THEATER("Replay Theater"),
    CUSTOMIZE_STUDIO("Customize"),
    CLOUD_HUB("Cloud Hub"),
    POST_MATCH("Post-Match"),
    SETTINGS("Settings");

    companion object {
        fun fromNameOrDefault(raw: String?): BackdropScreenId =
            entries.firstOrNull { it.name == raw } ?: MAIN_MENU
    }
}

data class ScreenBackdropOverride(
    val dimAlpha: Float = 0.84f,
    val blurDp: Float = 0f,
    val gradientStyle: BackdropGradientStyle = BackdropGradientStyle.VERTICAL_FADE
) {
    fun sanitized(): ScreenBackdropOverride = copy(
        dimAlpha = dimAlpha.coerceIn(0.20f, 0.98f),
        blurDp = blurDp.coerceIn(0f, 20f)
    )
}

enum class MenuTabId(val displayLabel: String) {
    ALL("ALL"),
    MODES("MODES"),
    HUB("HUB"),
    LAB("LAB");

    companion object {
        fun fromNameOrDefault(raw: String?): MenuTabId? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class HomeCardId(val displayLabel: String) {
    NEXT_GOAL("Next-Best Goal"),
    QUICK_MATCH("Quick Match"),
    CONTINUE_CHIPS("Continue & Ghost Row"),
    DAILY_BOUNTY("Daily Bounty Pill"),
    LOADOUTS("Loadout Chips"),
    DAILY_CHALLENGE("Daily Challenge Card");

    companion object {
        fun fromNameOrDefault(raw: String?): HomeCardId? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class StartupRouteOption(val displayLabel: String) {
    MAIN_MENU("Main Menu"),
    CHARACTER_SELECT("Fighter Select"),
    CHALLENGE_TOWER("Challenge Tower"),
    CAREER_HUB("Career Hub"),
    TRAINING_LAB("Training Lab"),
    CLOUD_HUB("Cloud Hub");

    companion object {
        fun fromNameOrDefault(raw: String?): StartupRouteOption =
            entries.firstOrNull { it.name == raw } ?: MAIN_MENU
    }
}

enum class NavBarStyle(val displayLabel: String) {
    AUTO("Auto"),
    RAIL("Side Rail"),
    TOP_TABS("Top Tabs"),
    COMPACT_STRIP("Compact");

    companion object {
        fun fromNameOrDefault(raw: String?): NavBarStyle =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class HealthBarStyle(val displayLabel: String) {
    CLASSIC("Classic"),
    SLIM("Slim"),
    TACTICAL("Tactical");

    companion object {
        fun fromNameOrDefault(raw: String?): HealthBarStyle =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

enum class SettingsStudioTab(val displayLabel: String) {
    LOOK("LOOK"),
    LAYOUT("LAYOUT"),
    HUD("HUD"),
    CONTROLS("CONTROLS"),
    AUDIO("AUDIO"),
    PROFILES("PROFILES")
}

data class HudCustomizationConfig(
    val defaultFocusMode: Boolean = false,
    val showTacticalTip: Boolean = true,
    val showCornerStrip: Boolean = true,
    val showHazardWarnings: Boolean = true,
    val showOverdriveBadge: Boolean = true,
    val showPerkBadges: Boolean = true,
    val showComboScaling: Boolean = true,
    val showGamepadBadge: Boolean = true,
    val healthBarStyle: HealthBarStyle = HealthBarStyle.CLASSIC
)

data class UiCustomizationConfig(
    val surfaceTheme: SurfaceThemeId = SurfaceThemeId.OBSIDIAN,
    val customAccentHex: String = "",
    val borderGlowEnabled: Boolean = true,
    val cardShapeStyle: CardShapeStyle = CardShapeStyle.TACTICAL,
    val cornerScale: Float = 1.0f,
    val densityMode: UiDensityMode = UiDensityMode.BALANCED,
    val fontStyle: AppFontStyle = AppFontStyle.SCI_FI,
    val fontScale: Float = 1.0f,
    val motionSpeed: MotionSpeedMode = MotionSpeedMode.NORMAL,
    val globalBackdrop: ScreenBackdropOverride = ScreenBackdropOverride(),
    val screenBackdropOverrides: Map<BackdropScreenId, ScreenBackdropOverride> = emptyMap(),
    val menuTabOrder: List<MenuTabId> = MenuTabId.entries.toList(),
    val hiddenMenuTabs: Set<MenuTabId> = emptySet(),
    val hiddenHomeCards: Set<HomeCardId> = emptySet(),
    val pinnedHomeCards: Set<HomeCardId> = setOf(HomeCardId.NEXT_GOAL, HomeCardId.QUICK_MATCH),
    val startupRoute: StartupRouteOption = StartupRouteOption.MAIN_MENU,
    val navBarStyle: NavBarStyle = NavBarStyle.AUTO,
    val hud: HudCustomizationConfig = HudCustomizationConfig()
) {
    val visibleMenuTabs: List<MenuTabId>
        get() = menuTabOrder.filterNot { it in hiddenMenuTabs }.ifEmpty { listOf(MenuTabId.ALL) }

    fun backdropFor(screen: BackdropScreenId): ScreenBackdropOverride =
        (screenBackdropOverrides[screen] ?: globalBackdrop).sanitized()

    fun isCardVisible(card: HomeCardId): Boolean = card !in hiddenHomeCards

    fun isCardPinned(card: HomeCardId): Boolean = card in pinnedHomeCards

    fun moveMenuTab(tab: MenuTabId, delta: Int): UiCustomizationConfig {
        val list = menuTabOrder.toMutableList()
        val idx = list.indexOf(tab)
        if (idx < 0) return this
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return this
        val item = list.removeAt(idx)
        list.add(target, item)
        return copy(menuTabOrder = list)
    }

    fun toggleMenuTabVisible(tab: MenuTabId): Pair<UiCustomizationConfig, Boolean> {
        return if (tab in hiddenMenuTabs) {
            copy(hiddenMenuTabs = hiddenMenuTabs - tab) to true
        } else {
            val currentlyVisible = menuTabOrder.count { it !in hiddenMenuTabs }
            if (currentlyVisible <= 1) {
                this to false
            } else {
                copy(hiddenMenuTabs = hiddenMenuTabs + tab) to true
            }
        }
    }

    fun toggleHomeCardVisible(card: HomeCardId): UiCustomizationConfig =
        if (card in hiddenHomeCards) {
            copy(hiddenHomeCards = hiddenHomeCards - card)
        } else {
            copy(hiddenHomeCards = hiddenHomeCards + card, pinnedHomeCards = pinnedHomeCards - card)
        }

    fun toggleHomeCardPinned(card: HomeCardId): UiCustomizationConfig =
        if (card in pinnedHomeCards) {
            copy(pinnedHomeCards = pinnedHomeCards - card)
        } else {
            copy(pinnedHomeCards = pinnedHomeCards + card, hiddenHomeCards = hiddenHomeCards - card)
        }

    fun sanitized(): UiCustomizationConfig {
        val normalizedTabs = (menuTabOrder + MenuTabId.entries).distinct()
        val safeHidden = hiddenMenuTabs.toMutableSet()
        if (safeHidden.size >= normalizedTabs.size) {
            safeHidden.remove(normalizedTabs.first())
        }
        val cleanHex = normalizeHexInput(customAccentHex)
        val safeHex = if (cleanHex.isNotEmpty() && isValidHexColor(cleanHex)) cleanHex else ""
        return copy(
            customAccentHex = safeHex,
            cornerScale = cornerScale.coerceIn(0.5f, 1.5f),
            fontScale = fontScale.coerceIn(0.85f, 1.30f),
            globalBackdrop = globalBackdrop.sanitized(),
            screenBackdropOverrides = screenBackdropOverrides.mapValues { it.value.sanitized() },
            menuTabOrder = normalizedTabs,
            hiddenMenuTabs = safeHidden
        )
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("surfaceTheme", surfaceTheme.name)
        put("customAccentHex", customAccentHex)
        put("borderGlowEnabled", borderGlowEnabled)
        put("cardShapeStyle", cardShapeStyle.name)
        put("cornerScale", cornerScale.toDouble())
        put("densityMode", densityMode.name)
        put("fontStyle", fontStyle.name)
        put("fontScale", fontScale.toDouble())
        put("motionSpeed", motionSpeed.name)
        put("globalBackdrop", JSONObject().apply {
            put("dimAlpha", globalBackdrop.dimAlpha.toDouble())
            put("blurDp", globalBackdrop.blurDp.toDouble())
            put("gradientStyle", globalBackdrop.gradientStyle.name)
        })
        put("screenBackdropOverrides", JSONObject().apply {
            screenBackdropOverrides.forEach { (scr, ov) ->
                put(scr.name, JSONObject().apply {
                    put("dimAlpha", ov.dimAlpha.toDouble())
                    put("blurDp", ov.blurDp.toDouble())
                    put("gradientStyle", ov.gradientStyle.name)
                })
            }
        })
        put("menuTabOrder", JSONArray().apply { menuTabOrder.forEach { put(it.name) } })
        put("hiddenMenuTabs", JSONArray().apply { hiddenMenuTabs.forEach { put(it.name) } })
        put("hiddenHomeCards", JSONArray().apply { hiddenHomeCards.forEach { put(it.name) } })
        put("pinnedHomeCards", JSONArray().apply { pinnedHomeCards.forEach { put(it.name) } })
        put("startupRoute", startupRoute.name)
        put("navBarStyle", navBarStyle.name)
        put("hud", JSONObject().apply {
            put("defaultFocusMode", hud.defaultFocusMode)
            put("showTacticalTip", hud.showTacticalTip)
            put("showCornerStrip", hud.showCornerStrip)
            put("showHazardWarnings", hud.showHazardWarnings)
            put("showOverdriveBadge", hud.showOverdriveBadge)
            put("showPerkBadges", hud.showPerkBadges)
            put("showComboScaling", hud.showComboScaling)
            put("showGamepadBadge", hud.showGamepadBadge)
            put("healthBarStyle", hud.healthBarStyle.name)
        })
    }

    fun toJson(): String = toJsonObject().toString()

    companion object {
        fun normalizeHexInput(raw: String): String {
            val stripped = raw.trim().removePrefix("#").uppercase()
            return if (stripped.isEmpty()) "" else "#$stripped"
        }

        fun isValidHexColor(raw: String): Boolean {
            val trimmed = raw.trim().removePrefix("#")
            return trimmed.length == 6 && trimmed.all { it in '0'..'9' || it in 'A'..'F' || it in 'a'..'f' }
        }

        fun parseHexColorArgb(raw: String): Long? {
            if (!isValidHexColor(raw)) return null
            val clean = raw.trim().removePrefix("#")
            return runCatching { 0xFF000000L or clean.toLong(16) }.getOrNull()
        }

        fun deriveContainerArgb(argb: Long, isLightSurface: Boolean): Long {
            val r = ((argb shr 16) and 0xFF).toInt()
            val g = ((argb shr 8) and 0xFF).toInt()
            val b = (argb and 0xFF).toInt()
            return if (isLightSurface) {
                val nr = (r + (255 - r) * 0.78).roundToInt().coerceIn(0, 255)
                val ng = (g + (255 - g) * 0.78).roundToInt().coerceIn(0, 255)
                val nb = (b + (255 - b) * 0.78).roundToInt().coerceIn(0, 255)
                0xFF000000L or (nr.toLong() shl 16) or (ng.toLong() shl 8) or nb.toLong()
            } else {
                val nr = (r * 0.36).roundToInt().coerceIn(0, 255)
                val ng = (g * 0.36).roundToInt().coerceIn(0, 255)
                val nb = (b * 0.36).roundToInt().coerceIn(0, 255)
                0xFF000000L or (nr.toLong() shl 16) or (ng.toLong() shl 8) or nb.toLong()
            }
        }

        fun readableOnAccentArgb(argb: Long): Long {
            val r = ((argb shr 16) and 0xFF) / 255.0
            val g = ((argb shr 8) and 0xFF) / 255.0
            val b = (argb and 0xFF) / 255.0
            val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
            return if (luminance > 0.54) 0xFF0A0E17L else 0xFFFFFFFFL
        }

        fun fromJsonObject(obj: JSONObject): UiCustomizationConfig {
            val globalObj = obj.optJSONObject("globalBackdrop")
            val globalBackdrop = if (globalObj != null) {
                ScreenBackdropOverride(
                    dimAlpha = globalObj.optDouble("dimAlpha", 0.84).toFloat(),
                    blurDp = globalObj.optDouble("blurDp", 0.0).toFloat(),
                    gradientStyle = BackdropGradientStyle.fromNameOrDefault(globalObj.optString("gradientStyle"))
                )
            } else {
                ScreenBackdropOverride()
            }

            val overridesMap = mutableMapOf<BackdropScreenId, ScreenBackdropOverride>()
            obj.optJSONObject("screenBackdropOverrides")?.let { ovRoot ->
                val keys = ovRoot.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val screen = BackdropScreenId.entries.firstOrNull { it.name == key } ?: continue
                    val entry = ovRoot.optJSONObject(key) ?: continue
                    overridesMap[screen] = ScreenBackdropOverride(
                        dimAlpha = entry.optDouble("dimAlpha", globalBackdrop.dimAlpha.toDouble()).toFloat(),
                        blurDp = entry.optDouble("blurDp", globalBackdrop.blurDp.toDouble()).toFloat(),
                        gradientStyle = BackdropGradientStyle.fromNameOrDefault(entry.optString("gradientStyle"))
                    )
                }
            }

            val tabOrder = buildList {
                obj.optJSONArray("menuTabOrder")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        MenuTabId.fromNameOrDefault(arr.optString(i))?.let { add(it) }
                    }
                }
            }
            val hiddenTabs = buildSet {
                obj.optJSONArray("hiddenMenuTabs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        MenuTabId.fromNameOrDefault(arr.optString(i))?.let { add(it) }
                    }
                }
            }
            val hiddenCards = buildSet {
                obj.optJSONArray("hiddenHomeCards")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        HomeCardId.fromNameOrDefault(arr.optString(i))?.let { add(it) }
                    }
                }
            }
            val pinnedCards = buildSet {
                val arr = obj.optJSONArray("pinnedHomeCards")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        HomeCardId.fromNameOrDefault(arr.optString(i))?.let { add(it) }
                    }
                } else {
                    add(HomeCardId.NEXT_GOAL)
                    add(HomeCardId.QUICK_MATCH)
                }
            }
            val hudObj = obj.optJSONObject("hud")
            val hud = if (hudObj != null) {
                HudCustomizationConfig(
                    defaultFocusMode = hudObj.optBoolean("defaultFocusMode", false),
                    showTacticalTip = hudObj.optBoolean("showTacticalTip", true),
                    showCornerStrip = hudObj.optBoolean("showCornerStrip", true),
                    showHazardWarnings = hudObj.optBoolean("showHazardWarnings", true),
                    showOverdriveBadge = hudObj.optBoolean("showOverdriveBadge", true),
                    showPerkBadges = hudObj.optBoolean("showPerkBadges", true),
                    showComboScaling = hudObj.optBoolean("showComboScaling", true),
                    showGamepadBadge = hudObj.optBoolean("showGamepadBadge", true),
                    healthBarStyle = HealthBarStyle.fromNameOrDefault(hudObj.optString("healthBarStyle"))
                )
            } else {
                HudCustomizationConfig()
            }

            return UiCustomizationConfig(
                surfaceTheme = SurfaceThemeId.fromNameOrDefault(obj.optString("surfaceTheme")),
                customAccentHex = obj.optString("customAccentHex", ""),
                borderGlowEnabled = obj.optBoolean("borderGlowEnabled", true),
                cardShapeStyle = CardShapeStyle.fromNameOrDefault(obj.optString("cardShapeStyle")),
                cornerScale = obj.optDouble("cornerScale", 1.0).toFloat(),
                densityMode = UiDensityMode.fromNameOrDefault(obj.optString("densityMode")),
                fontStyle = AppFontStyle.fromNameOrDefault(obj.optString("fontStyle")),
                fontScale = obj.optDouble("fontScale", 1.0).toFloat(),
                motionSpeed = MotionSpeedMode.fromNameOrDefault(obj.optString("motionSpeed")),
                globalBackdrop = globalBackdrop,
                screenBackdropOverrides = overridesMap,
                menuTabOrder = tabOrder.ifEmpty { MenuTabId.entries.toList() },
                hiddenMenuTabs = hiddenTabs,
                hiddenHomeCards = hiddenCards,
                pinnedHomeCards = pinnedCards,
                startupRoute = StartupRouteOption.fromNameOrDefault(obj.optString("startupRoute")),
                navBarStyle = NavBarStyle.fromNameOrDefault(obj.optString("navBarStyle")),
                hud = hud
            ).sanitized()
        }

        fun fromJson(raw: String?): UiCustomizationConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { fromJsonObject(JSONObject(raw)) }.getOrNull()
        }
    }
}

data class UiPresetPack(
    val id: String,
    val name: String,
    val subtitle: String,
    val accentTheme: UiAccentThemeId,
    val colorblindPalette: ColorblindPaletteId,
    val config: UiCustomizationConfig
)

object UiPresetCatalog {
    val packs: List<UiPresetPack> = listOf(
        UiPresetPack(
            id = "preset_default",
            name = "Aether Default",
            subtitle = "Obsidian glass & cyan glow",
            accentTheme = UiAccentThemeId.AETHER_CYAN,
            colorblindPalette = ColorblindPaletteId.STANDARD,
            config = UiCustomizationConfig()
        ),
        UiPresetPack(
            id = "preset_minimal_pro",
            name = "Minimal Pro",
            subtitle = "Zero clutter, snappy, sharp",
            accentTheme = UiAccentThemeId.AETHER_CYAN,
            colorblindPalette = ColorblindPaletteId.STANDARD,
            config = UiCustomizationConfig(
                surfaceTheme = SurfaceThemeId.OLED_BLACK,
                borderGlowEnabled = false,
                cardShapeStyle = CardShapeStyle.SHARP,
                densityMode = UiDensityMode.COMPACT,
                fontStyle = AppFontStyle.MONO,
                motionSpeed = MotionSpeedMode.SNAPPY,
                globalBackdrop = ScreenBackdropOverride(0.94f, 0f, BackdropGradientStyle.SOLID_MINIMAL),
                hiddenHomeCards = setOf(HomeCardId.DAILY_CHALLENGE, HomeCardId.LOADOUTS),
                navBarStyle = NavBarStyle.COMPACT_STRIP,
                hud = HudCustomizationConfig(
                    defaultFocusMode = true,
                    showTacticalTip = false,
                    showCornerStrip = false,
                    showHazardWarnings = true,
                    showOverdriveBadge = true,
                    showPerkBadges = false,
                    showComboScaling = true,
                    showGamepadBadge = true,
                    healthBarStyle = HealthBarStyle.SLIM
                )
            )
        ),
        UiPresetPack(
            id = "preset_cinematic",
            name = "Cinematic",
            subtitle = "Spotlight depth & slow polish",
            accentTheme = UiAccentThemeId.SOLAR_GOLD,
            colorblindPalette = ColorblindPaletteId.STANDARD,
            config = UiCustomizationConfig(
                surfaceTheme = SurfaceThemeId.OBSIDIAN,
                borderGlowEnabled = true,
                cardShapeStyle = CardShapeStyle.ROUNDED,
                densityMode = UiDensityMode.SPACIOUS,
                fontStyle = AppFontStyle.CYBER,
                motionSpeed = MotionSpeedMode.CINEMATIC,
                globalBackdrop = ScreenBackdropOverride(0.66f, 6f, BackdropGradientStyle.RADIAL_SPOTLIGHT),
                hud = HudCustomizationConfig(healthBarStyle = HealthBarStyle.TACTICAL)
            )
        ),
        UiPresetPack(
            id = "preset_oled",
            name = "True OLED",
            subtitle = "Pure black & neon violet",
            accentTheme = UiAccentThemeId.VIOLET_PLASMA,
            colorblindPalette = ColorblindPaletteId.STANDARD,
            config = UiCustomizationConfig(
                surfaceTheme = SurfaceThemeId.OLED_BLACK,
                borderGlowEnabled = true,
                cardShapeStyle = CardShapeStyle.TACTICAL,
                fontStyle = AppFontStyle.GEOMETRIC,
                globalBackdrop = ScreenBackdropOverride(0.95f, 0f, BackdropGradientStyle.DIAGONAL_GLOW)
            )
        ),
        UiPresetPack(
            id = "preset_daylight",
            name = "Daylight",
            subtitle = "Bright clean outdoor studio",
            accentTheme = UiAccentThemeId.CRIMSON_OVERDRIVE,
            colorblindPalette = ColorblindPaletteId.STANDARD,
            config = UiCustomizationConfig(
                surfaceTheme = SurfaceThemeId.DAYLIGHT_LIGHT,
                borderGlowEnabled = false,
                cardShapeStyle = CardShapeStyle.ROUNDED,
                fontStyle = AppFontStyle.CLEAN,
                globalBackdrop = ScreenBackdropOverride(0.88f, 10f, BackdropGradientStyle.VERTICAL_FADE)
            )
        ),
        UiPresetPack(
            id = "preset_accessible",
            name = "Accessible",
            subtitle = "High-contrast, large text, calm",
            accentTheme = UiAccentThemeId.EMERALD_GUARD,
            colorblindPalette = ColorblindPaletteId.HIGH_CONTRAST,
            config = UiCustomizationConfig(
                surfaceTheme = SurfaceThemeId.SLATE_STEEL,
                borderGlowEnabled = true,
                cardShapeStyle = CardShapeStyle.PILL,
                densityMode = UiDensityMode.SPACIOUS,
                fontStyle = AppFontStyle.CLEAN,
                fontScale = 1.18f,
                motionSpeed = MotionSpeedMode.REDUCED,
                globalBackdrop = ScreenBackdropOverride(0.94f, 0f, BackdropGradientStyle.SOLID_MINIMAL),
                hud = HudCustomizationConfig(
                    showTacticalTip = true,
                    healthBarStyle = HealthBarStyle.TACTICAL
                )
            )
        )
    )
}

data class SavedUiProfile(
    val id: String,
    val name: String,
    val updatedAtMillis: Long,
    val accentTheme: UiAccentThemeId,
    val colorblindPalette: ColorblindPaletteId,
    val config: UiCustomizationConfig
)

object SavedUiProfilesCodec {
    private const val MAX_PROFILES = 12

    fun encode(profiles: List<SavedUiProfile>): String = JSONArray().apply {
        profiles.take(MAX_PROFILES).forEach { profile ->
            put(JSONObject().apply {
                put("id", profile.id)
                put("name", profile.name.take(28))
                put("updatedAtMillis", profile.updatedAtMillis)
                put("accentTheme", profile.accentTheme.name)
                put("colorblindPalette", profile.colorblindPalette.name)
                put("config", profile.config.toJsonObject())
            })
        }
    }.toString()

    fun decode(raw: String?): List<SavedUiProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val cfgObj = obj.optJSONObject("config") ?: continue
                    add(
                        SavedUiProfile(
                            id = id,
                            name = name,
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                            accentTheme = UiAccentThemeId.fromNameOrDefault(obj.optString("accentTheme")),
                            colorblindPalette = ColorblindPaletteId.fromNameOrDefault(obj.optString("colorblindPalette")),
                            config = UiCustomizationConfig.fromJsonObject(cfgObj)
                        )
                    )
                }
            }.take(MAX_PROFILES)
        }.getOrDefault(emptyList())
    }

    /** Exports the active theme + customization bundle as human-readable JSON for copy/share backup. */
    fun exportBackupJson(
        accentTheme: UiAccentThemeId,
        colorblindPalette: ColorblindPaletteId,
        config: UiCustomizationConfig
    ): String = JSONObject().apply {
        put("format", "aether_clash_ui_v1")
        put("accentTheme", accentTheme.name)
        put("colorblindPalette", colorblindPalette.name)
        put("config", config.toJsonObject())
    }.toString(2)

    /** Imports a backup JSON bundle; returns null if malformed. */
    fun importBackupJson(raw: String?): Triple<UiAccentThemeId, ColorblindPaletteId, UiCustomizationConfig>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val accent = UiAccentThemeId.fromNameOrDefault(root.optString("accentTheme"))
            val palette = ColorblindPaletteId.fromNameOrDefault(root.optString("colorblindPalette"))
            val cfgObj = root.optJSONObject("config") ?: root
            val hasRecognizedKey = cfgObj.has("surfaceTheme") ||
                cfgObj.has("cardShapeStyle") ||
                cfgObj.has("fontStyle") ||
                cfgObj.has("menuTabOrder") ||
                cfgObj.has("hud") ||
                cfgObj.has("globalBackdrop")
            if (!hasRecognizedKey) return null
            Triple(accent, palette, UiCustomizationConfig.fromJsonObject(cfgObj))
        }.getOrNull()
    }
}
