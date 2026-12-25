package com.example

import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import com.example.model.ScreenRoute
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h480dp-land-xhdpi")
class UiFlowsSmokeTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun pumpFrames(totalMs: Long = 350L) {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(totalMs)
        composeRule.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun releaseActivity(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { activity ->
            val vm = ViewModelProvider(activity)[GameViewModel::class.java]
            vm.navigateTo(ScreenRoute.MAIN_MENU)
            vm.audioEngine.release()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `settings screen toggles hazard switch and returns to main menu`() {
        composeRule.mainClock.autoAdvance = false

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                pumpFrames(150L)
                composeRule.onNodeWithTag("launch_splash_overlay").assertExists().performClick()
                pumpFrames(500L)

                var initialHazards = true
                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    initialHazards = vm.settings.value.stageHazardsEnabled
                }

                composeRule.onNodeWithTag("menu_settings_button").assertExists().performClick()
                pumpFrames(350L)
                if (runCatching {
                        composeRule.onNodeWithTag("settings_hazards_switch").assertExists()
                    }.isFailure
                ) {
                    composeRule.onRoot().performTouchInput {
                        val start = Offset(centerX, bottom * 0.78f)
                        down(start)
                        moveBy(Offset(0f, -height * 0.35f))
                        advanceEventTime(250L)
                        up()
                    }
                    pumpFrames(350L)
                    composeRule.onNodeWithTag("menu_settings_button").assertExists().performClick()
                    pumpFrames(350L)
                }

                composeRule.onNodeWithTag("settings_hazards_switch").assertExists()
                composeRule.onRoot().performTouchInput {
                    val start = Offset(centerX, bottom * 0.75f)
                    down(start)
                    moveBy(Offset(0f, -height * 0.40f))
                    advanceEventTime(250L)
                    up()
                }
                pumpFrames(400L)

                composeRule.onNodeWithTag("settings_hazards_switch").performClick()
                pumpFrames(200L)

                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    assertEquals(!initialHazards, vm.settings.value.stageHazardsEnabled)
                }

                composeRule.onRoot().performTouchInput {
                    val start = Offset(centerX, bottom * 0.30f)
                    down(start)
                    moveBy(Offset(0f, height * 0.55f))
                    advanceEventTime(250L)
                    up()
                }
                pumpFrames(400L)

                composeRule.onNodeWithTag("settings_back_button").assertExists().performClick()
                pumpFrames(350L)

                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    assertEquals(ScreenRoute.MAIN_MENU, vm.route.value)
                }
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun `controls guide and art studio mode switching open and close cleanly`() {
        composeRule.mainClock.autoAdvance = false

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                pumpFrames(150L)
                composeRule.onNodeWithTag("launch_splash_overlay").assertExists().performClick()
                pumpFrames(500L)

                composeRule.onNodeWithTag("menu_controls_button").assertExists().performClick()
                pumpFrames(300L)
                if (runCatching {
                        composeRule.onNodeWithTag("controls_guide_modal").assertExists()
                    }.isFailure
                ) {
                    // On compact/shorter viewports, swipe the menu column down and retry tap
                    composeRule.onRoot().performTouchInput {
                        val start = Offset(centerX, bottom * 0.78f)
                        down(start)
                        moveBy(Offset(0f, -height * 0.35f))
                        advanceEventTime(250L)
                        up()
                    }
                    pumpFrames(350L)
                    composeRule.onNodeWithTag("menu_controls_button").assertExists().performClick()
                    pumpFrames(300L)
                }
                composeRule.onNodeWithTag("controls_guide_modal").assertExists()

                composeRule.onNodeWithTag("controls_guide_close_button").assertExists().performClick()
                pumpFrames(300L)
                composeRule.onNodeWithTag("controls_guide_modal").assertDoesNotExist()

                composeRule.onNodeWithTag("menu_art_studio_button").assertExists().performClick()
                pumpFrames(300L)
                composeRule.onNodeWithTag("art_studio_modal", useUnmergedTree = true).assertExists()
                composeRule.onNodeWithTag("art_target_next_button").assertDoesNotExist()

                composeRule.onNodeWithTag("art_mode_fighter_portrait").assertExists().performClick()
                pumpFrames(200L)

                composeRule.onNodeWithTag("art_target_next_button").assertExists().performClick()
                pumpFrames(200L)

                composeRule.onNodeWithTag("art_studio_close_button").assertExists().performClick()
                pumpFrames(300L)
                composeRule.onNodeWithTag("art_studio_modal", useUnmergedTree = true).assertDoesNotExist()
            } finally {
                releaseActivity(scenario)
            }
        }
    }
}
