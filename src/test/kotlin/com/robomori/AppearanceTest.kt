package com.robomori

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.*

class AppearanceTest {
    @TempDir lateinit var root: File

    @Test fun `follows the system until a choice is saved`() {
        val store = AppearanceStore(File(root, "appearance.properties"))
        assertEquals(Appearance.System, store.load())

        store.save(Appearance.Dark)

        assertEquals(Appearance.Dark, AppearanceStore(File(root, "appearance.properties")).load())
    }

    @Test fun `an unknown saved value falls back to the system`() {
        File(root, "appearance.properties").writeText("appearance=Sepia\n")
        assertEquals(Appearance.System, AppearanceStore(File(root, "appearance.properties")).load())
    }

    @Test fun `only System changes with the computer's setting`() {
        assertTrue(Appearance.System.isDark(systemDark = true))
        assertFalse(Appearance.System.isDark(systemDark = false))
        assertFalse(Appearance.Light.isDark(systemDark = true))
        assertTrue(Appearance.Dark.isDark(systemDark = false))
    }

    @Test fun `a choice that can't be saved still applies, and says it wasn't saved`() = runBlocking {
        // A file where the config folder should be, so nothing can be written inside it.
        val blocked = File(root, "config").apply { writeText("") }
        val fake = FakeAndroid(root)
        val state = AppState(this, store = SettingsStore(File(root, "settings.properties")), initial = fake.settings,
            executor = fake, appearanceStore = AppearanceStore(File(blocked, "appearance.properties")))

        state.changeAppearance(Appearance.Dark)

        assertEquals(Appearance.Dark, state.appearance)
        assertEquals(FailedOperation.SaveSetting(SavedSetting.Appearance), withTimeout(5_000) { state.failures.first() })
    }
}
