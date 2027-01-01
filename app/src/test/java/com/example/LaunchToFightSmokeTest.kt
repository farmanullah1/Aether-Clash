package com.example

import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
class LaunchToFightSmokeTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun pumpFrames(totalMs: Long = 450L) {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(totalMs)
        composeRule.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `launch splash through versus character and stage select enters combat and exits cleanly`() {
        // MainMenuScreen and CombatHudOverlay host infinite transitions, so advance the clock manually.
        composeRule.mainClock.autoAdvance = false

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                pumpFrames(150L)

                composeRule.onNodeWithTag("launch_splash_overlay").assertExists().performClick()
                pumpFrames(500L)

                composeRule.scrollTagIntoViewAndClick("menu_versus_button", fallbackXFraction = 0.28f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.scrollTagIntoViewAndClick("char_select_confirm_button", fallbackXFraction = 0.72f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.onNodeWithTag("stage_select_fight_button").assertExists().performClick()
                pumpFrames(300L)

                composeRule.onNodeWithTag("vs_clash_banner_overlay").assertExists().performClick()
                pumpFrames(500L)

                composeRule.onNodeWithTag("hud_pause_button").assertExists().performClick()
                pumpFrames(250L)

                composeRule.onNodeWithTag("pause_exit_button").assertExists().performClick()
                pumpFrames(300L)

                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    assertEquals(ScreenRoute.MAIN_MENU, vm.route.value)
                }
            } finally {
                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    vm.navigateTo(ScreenRoute.MAIN_MENU)
                    vm.audioEngine.release()
                }
                shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }
}
