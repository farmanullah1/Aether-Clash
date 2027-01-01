package com.example

import com.example.model.AppFontStyle
import com.example.model.BackdropGradientStyle
import com.example.model.BackdropScreenId
import com.example.model.CardShapeStyle
import com.example.model.ColorblindPaletteId
import com.example.model.HealthBarStyle
import com.example.model.HomeCardId
import com.example.model.HudCustomizationConfig
import com.example.model.MenuTabId
import com.example.model.MotionSpeedMode
import com.example.model.NavBarStyle
import com.example.model.SavedUiProfile
import com.example.model.SavedUiProfilesCodec
import com.example.model.ScreenBackdropOverride
import com.example.model.StartupRouteOption
import com.example.model.SurfaceThemeId
import com.example.model.UiAccentThemeId
import com.example.model.UiCustomizationConfig
import com.example.model.UiDensityMode
import com.example.model.UiPresetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiCustomizationTest {

    @Test
    fun hexColorValidationAndContrastPickReadableForeground() {
        assertTrue(UiCustomizationConfig.isValidHexColor("#00E5FF"))
        assertTrue(UiCustomizationConfig.isValidHexColor("ff2a55"))
        assertFalse(UiCustomizationConfig.isValidHexColor("#1234"))
        assertFalse(UiCustomizationConfig.isValidHexColor("#ZZZZZZ"))

        assertEquals(0xFF00E5FFL, UiCustomizationConfig.parseHexColorArgb("#00e5ff"))
        assertNull(UiCustomizationConfig.parseHexColorArgb("bad"))

        // Light yellow needs dark text; deep navy needs white text
        assertEquals(0xFF0A0E17L, UiCustomizationConfig.readableOnAccentArgb(0xFFFFEA00L))
        assertEquals(0xFFFFFFFFL, UiCustomizationConfig.readableOnAccentArgb(0xFF0A1433L))
    }

    @Test
    fun menuTabReorderAndVisibilityGuardNeverLeaveZeroTabs() {
        var cfg = UiCustomizationConfig()
        cfg = cfg.moveMenuTab(MenuTabId.LAB, -2)
        assertEquals(listOf(MenuTabId.ALL, MenuTabId.LAB, MenuTabId.MODES, MenuTabId.HUB), cfg.menuTabOrder)

        val (c1, ok1) = cfg.toggleMenuTabVisible(MenuTabId.MODES)
        val (c2, ok2) = c1.toggleMenuTabVisible(MenuTabId.HUB)
        val (c3, ok3) = c2.toggleMenuTabVisible(MenuTabId.LAB)
        assertTrue(ok1 && ok2 && ok3)
        assertEquals(listOf(MenuTabId.ALL), c3.visibleMenuTabs)

        // Attempting to hide final visible tab is blocked safely
        val (c4, ok4) = c3.toggleMenuTabVisible(MenuTabId.ALL)
        assertFalse(ok4)
        assertEquals(listOf(MenuTabId.ALL), c4.visibleMenuTabs)
    }

    @Test
    fun configJsonRoundTripPreservesEveryCustomizationField() {
        val original = UiCustomizationConfig(
            surfaceTheme = SurfaceThemeId.DAYLIGHT_LIGHT,
            customAccentHex = "#FF6B00",
            borderGlowEnabled = false,
            cardShapeStyle = CardShapeStyle.ROUNDED,
            cornerScale = 1.25f,
            densityMode = UiDensityMode.COMPACT,
            fontStyle = AppFontStyle.CYBER,
            fontScale = 1.15f,
            motionSpeed = MotionSpeedMode.SNAPPY,
            globalBackdrop = ScreenBackdropOverride(0.72f, 8f, BackdropGradientStyle.RADIAL_SPOTLIGHT),
            screenBackdropOverrides = mapOf(
                BackdropScreenId.SETTINGS to ScreenBackdropOverride(0.90f, 4f, BackdropGradientStyle.DIAGONAL_GLOW)
            ),
            menuTabOrder = listOf(MenuTabId.MODES, MenuTabId.ALL, MenuTabId.LAB, MenuTabId.HUB),
            hiddenMenuTabs = setOf(MenuTabId.HUB),
            hiddenHomeCards = setOf(HomeCardId.LOADOUTS),
            pinnedHomeCards = setOf(HomeCardId.QUICK_MATCH),
            startupRoute = StartupRouteOption.CHALLENGE_TOWER,
            navBarStyle = NavBarStyle.TOP_TABS,
            hud = HudCustomizationConfig(
                defaultFocusMode = true,
                showTacticalTip = false,
                showCornerStrip = false,
                showHazardWarnings = true,
                showOverdriveBadge = false,
                showPerkBadges = true,
                showComboScaling = false,
                showGamepadBadge = true,
                healthBarStyle = HealthBarStyle.SLIM
            )
        )

        val decoded = UiCustomizationConfig.fromJson(original.toJson())
        assertNotNull(decoded)
        assertEquals(original, decoded)
    }

    @Test
    fun presetCatalogAndProfileJsonBackupWorkSafely() {
        val packs = UiPresetCatalog.packs
        assertEquals(6, packs.size)
        assertEquals(6, packs.map { it.id }.toSet().size)

        val sample = SavedUiProfile(
            id = "p1",
            name = "Night Pro",
            updatedAtMillis = 12345L,
            accentTheme = UiAccentThemeId.VIOLET_PLASMA,
            colorblindPalette = ColorblindPaletteId.BLUE_AMBER,
            config = packs[1].config
        )
        val decodedList = SavedUiProfilesCodec.decode(SavedUiProfilesCodec.encode(listOf(sample)))
        assertEquals(1, decodedList.size)
        assertEquals(sample, decodedList.first())

        val backup = SavedUiProfilesCodec.exportBackupJson(
            accentTheme = sample.accentTheme,
            colorblindPalette = sample.colorblindPalette,
            config = sample.config
        )
        val imported = SavedUiProfilesCodec.importBackupJson(backup)
        assertNotNull(imported)
        assertEquals(sample.accentTheme, imported?.first)
        assertEquals(sample.colorblindPalette, imported?.second)
        assertEquals(sample.config, imported?.third)

        assertNull(SavedUiProfilesCodec.importBackupJson("{not valid json"))
        assertNull(SavedUiProfilesCodec.importBackupJson("{\"unrelated\":true}"))
    }

    @Test
    fun allBackdropScreenIdsRoundTripAndFallbackToGlobal() {
        val expectedIds = setOf(
            BackdropScreenId.MAIN_MENU,
            BackdropScreenId.CHARACTER_SELECT,
            BackdropScreenId.STAGE_SELECT,
            BackdropScreenId.CHALLENGE_TOWER,
            BackdropScreenId.TOURNAMENT_BRACKET,
            BackdropScreenId.CAREER_HUB,
            BackdropScreenId.REPLAY_THEATER,
            BackdropScreenId.CUSTOMIZE_STUDIO,
            BackdropScreenId.CLOUD_HUB,
            BackdropScreenId.POST_MATCH,
            BackdropScreenId.SETTINGS
        )
        assertEquals(expectedIds, BackdropScreenId.entries.toSet())
        assertEquals(11, BackdropScreenId.entries.size)

        val fallback = ScreenBackdropOverride(0.68f, 6f, BackdropGradientStyle.RADIAL_SPOTLIGHT)
        val overrides = BackdropScreenId.entries.mapIndexed { idx, id ->
            val style = BackdropGradientStyle.entries[idx % BackdropGradientStyle.entries.size]
            id to ScreenBackdropOverride(
                dimAlpha = (0.40f + idx * 0.04f).coerceIn(0.25f, 0.98f),
                blurDp = (idx * 1.5f).coerceIn(0f, 20f),
                gradientStyle = style
            )
        }.toMap()

        val full = UiCustomizationConfig(
            globalBackdrop = fallback,
            screenBackdropOverrides = overrides
        )
        val decodedFull = UiCustomizationConfig.fromJson(full.toJson())
        assertNotNull(decodedFull)
        assertEquals(overrides, decodedFull!!.screenBackdropOverrides)
        BackdropScreenId.entries.forEach { id ->
            assertEquals(overrides[id], decodedFull.backdropFor(id))
        }

        val partial = UiCustomizationConfig(
            globalBackdrop = fallback,
            screenBackdropOverrides = mapOf(
                BackdropScreenId.STAGE_SELECT to ScreenBackdropOverride(0.88f, 12f, BackdropGradientStyle.DIAGONAL_GLOW)
            )
        )
        val decodedPartial = UiCustomizationConfig.fromJson(partial.toJson())
        assertNotNull(decodedPartial)
        assertEquals(
            ScreenBackdropOverride(0.88f, 12f, BackdropGradientStyle.DIAGONAL_GLOW),
            decodedPartial!!.backdropFor(BackdropScreenId.STAGE_SELECT)
        )
        BackdropScreenId.entries.filter { it != BackdropScreenId.STAGE_SELECT }.forEach { id ->
            assertEquals(fallback, decodedPartial.backdropFor(id))
        }
    }
}
