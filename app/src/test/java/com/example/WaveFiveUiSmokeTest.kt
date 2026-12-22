package com.example

import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.model.CardBorderId
import com.example.model.ColorblindPaletteId
import com.example.model.CustomMatchRuleset
import com.example.model.FighterCatalog
import com.example.model.MatchModifier
import com.example.model.PlayerBadgeId
import com.example.model.PlayerCustomization
import com.example.model.PlayerTitleId
import com.example.model.UiAccentThemeId
import com.example.ui.components.PlayerIdentityCard
import com.example.ui.screens.CustomizeStudioScreen
import com.example.ui.theme.AetherClashTheme
import com.example.ui.theme.LocalCombatColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h480dp-land-xhdpi")
class WaveFiveUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun customizeStudio_switchesTabs_validatesCallsign_andResetsRules() {
        var current = PlayerCustomization(
            matchRuleset = CustomMatchRuleset(
                roundsToWin = 3,
                roundTimerSec = 60,
                startingMeter = 50f,
                modifiers = setOf(MatchModifier.LOW_GRAVITY)
            )
        )
        var previewFighter = FighterCatalog.fighters.first()
        var sfxCount = 0
        var voiceCount = 0

        composeRule.setContent {
            AetherClashTheme(
                accentTheme = current.uiAccentTheme,
                colorblindPalette = current.colorblindPalette
            ) {
                CustomizeStudioScreen(
                    customization = current,
                    previewFighter = previewFighter,
                    onSelectPreviewFighter = { previewFighter = it },
                    onUpdate = { transform -> current = transform(current) },
                    onPreviewSfx = { sfxCount++ },
                    onPreviewVoice = { voiceCount++ },
                    onOpenCloudHub = {},
                    onBack = {}
                )
            }
        }

        // Fighters tab visible by default
        composeRule.onNodeWithTag("customize_fighter_${previewFighter.id}").assertExists()

        // Theme tab
        composeRule.onNodeWithTag("customize_tab_theme").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Blue-Amber").assertExists()

        // Profile tab validates callsign containing '@'
        composeRule.onNodeWithTag("customize_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customize_callsign_input").performTextReplacement("bad@email.com")
        composeRule.onNodeWithTag("customize_callsign_save_button").assertIsNotEnabled()

        // Audio tab preview buttons fire callbacks
        composeRule.onNodeWithTag("customize_tab_audio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customize_test_sfx_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("customize_preview_voice_button").performScrollTo().performClick()
        assertEquals(1, sfxCount)
        assertEquals(1, voiceCount)

        // Rules tab reset restores standard ruleset
        composeRule.onNodeWithTag("customize_tab_rules").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customize_rules_reset_button").performScrollTo().performClick()
        assertTrue(current.matchRuleset.isStandard)
    }

    @Test
    fun aetherClashTheme_exposesColorblindCombatTokens_andIdentityCardRenders() {
        var observedP1Bar: Color? = null
        var observedP2Bar: Color? = null
        composeRule.setContent {
            AetherClashTheme(
                accentTheme = UiAccentThemeId.SOLAR_GOLD,
                colorblindPalette = ColorblindPaletteId.TEAL_MAGENTA
            ) {
                val colors = LocalCombatColors.current
                observedP1Bar = colors.p1Bar
                observedP2Bar = colors.p2Bar
                PlayerIdentityCard(
                    callsign = "NovaPilot",
                    title = PlayerTitleId.FRAME_WIZARD,
                    badge = PlayerBadgeId.CROWN,
                    border = CardBorderId.GOLD,
                    trailingTag = "STYLE"
                )
                Text(text = "OK")
            }
        }
        assertEquals(Color(ColorblindPaletteId.TEAL_MAGENTA.p1BarHex), observedP1Bar)
        assertEquals(Color(ColorblindPaletteId.TEAL_MAGENTA.p2BarHex), observedP2Bar)
        composeRule.onNodeWithText("NovaPilot").assertExists()
        composeRule.onNodeWithText("FRAME WIZARD").assertExists()
    }
}
