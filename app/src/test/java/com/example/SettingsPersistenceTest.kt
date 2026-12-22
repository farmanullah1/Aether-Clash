package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ArtStudioViewModel
import com.example.data.PlayerPrefsRepository
import com.example.model.GameSettings
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsPersistenceTest {

    private fun awaitCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15L)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not satisfied within ${timeoutMs}ms", predicate())
    }

    @Test
    fun `slider updates stay in memory until persistSettings is called`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        val initial = GameSettings()
        runBlocking(Dispatchers.IO) { repo.saveSettings(initial) }

        val vm = GameViewModel(app)
        awaitCondition { vm.settings.value == initial }
        val baselineSaves = vm.settingsSaveCount.get()

        try {
            vm.updateSfxVolume(0.25f)
            vm.updateSfxVolume(0.45f)
            vm.updateSfxVolume(1.5f)
            vm.updateMusicVolume(0.10f)
            vm.updateMusicVolume(0.30f)
            vm.updateHudScale(0.90f)
            vm.updateHudScale(1.15f)
            vm.updateHudOpacity(0.60f)
            vm.updateHudOpacity(0.72f)
            shadowOf(Looper.getMainLooper()).idle()

            assertEquals(1.0f, vm.settings.value.sfxVolume, 0.0001f)
            assertEquals(1.0f, vm.audioEngine.sfxVolume, 0.0001f)
            assertEquals(0.30f, vm.settings.value.musicVolume, 0.0001f)
            assertEquals(0.30f, vm.audioEngine.musicVolume, 0.0001f)
            assertEquals(1.15f, vm.settings.value.hudScale, 0.0001f)
            assertEquals(0.72f, vm.settings.value.hudOpacity, 0.0001f)

            // No DataStore writes during drag
            assertEquals(baselineSaves, vm.settingsSaveCount.get())
            val storedBeforeRelease = runBlocking(Dispatchers.IO) { repo.settingsFlow.first() }
            assertEquals(initial, storedBeforeRelease)

            // Single DataStore write on release
            vm.persistSettings()
            assertEquals(baselineSaves + 1, vm.settingsSaveCount.get())
            awaitCondition {
                val saved = runBlocking(Dispatchers.IO) { repo.settingsFlow.first() }
                saved.sfxVolume == 1.0f &&
                    saved.musicVolume == 0.30f &&
                    saved.hudScale == 1.15f &&
                    saved.hudOpacity == 0.72f
            }

            // Calling persistSettings again with no pending change is a no-op
            vm.persistSettings()
            assertEquals(baselineSaves + 1, vm.settingsSaveCount.get())
        } finally {
            vm.audioEngine.release()
        }
    }

    @Test
    fun `closeSettings flushes pending slider changes`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        val initial = GameSettings()
        runBlocking(Dispatchers.IO) { repo.saveSettings(initial) }

        val vm = GameViewModel(app)
        awaitCondition { vm.settings.value == initial }
        val baselineSaves = vm.settingsSaveCount.get()

        try {
            vm.openSettings()
            vm.updateMusicVolume(0.22f)
            assertEquals(baselineSaves, vm.settingsSaveCount.get())

            vm.closeSettings()
            assertEquals(baselineSaves + 1, vm.settingsSaveCount.get())
            awaitCondition {
                runBlocking(Dispatchers.IO) { repo.settingsFlow.first() }.musicVolume == 0.22f
            }
        } finally {
            vm.audioEngine.release()
        }
    }

    @Test
    fun `unrelated DataStore write does not overwrite in-flight slider value`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        runBlocking(Dispatchers.IO) { repo.saveSettings(GameSettings()) }

        val vm = GameViewModel(app)
        awaitCondition { vm.settings.value == GameSettings() }

        try {
            vm.updateHudOpacity(0.62f)
            runBlocking(Dispatchers.IO) {
                repo.recordMatchResult(fighterId = "seraph", won = true, maxCombo = 4)
            }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50L)
            shadowOf(Looper.getMainLooper()).idle()

            assertEquals(0.62f, vm.settings.value.hudOpacity, 0.0001f)
        } finally {
            vm.audioEngine.release()
        }
    }

    @Test
    fun `ArtStudioViewModel cancelActiveGeneration emits warning banner`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ArtStudioViewModel(app)
        val activeJobField = ArtStudioViewModel::class.java.getDeclaredField("activeJob").apply {
            isAccessible = true
        }
        val dummyJob = Job()
        activeJobField.set(vm, dummyJob)

        vm.cancelActiveGeneration()
        assertTrue(dummyJob.isCancelled)
        val banner = vm.statusBanner.value
        assertNotNull(banner)
        assertEquals("Generation canceled.", banner!!.message)
        assertTrue(banner.isWarning)

        vm.showStatusMessage("Equipped.")
        assertFalse(vm.statusBanner.value!!.isWarning)
    }
}
