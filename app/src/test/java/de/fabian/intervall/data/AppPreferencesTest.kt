package de.fabian.intervall.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.WorkoutSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppPreferencesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.prefs() = AppPreferences(
        PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("test.preferences_pb").also { it.delete() } },
    )

    @Test
    fun standardwerte() = runTest(UnconfinedTestDispatcher()) {
        val p = prefs()
        assertEquals(EditorState(), p.editor.first())
        assertNull(p.lastWorkout.first())
        assertEquals(Settings(), p.settings.first())
    }

    @Test
    fun editorUndLetztesWorkout() = runTest(UnconfinedTestDispatcher()) {
        val p = prefs()
        val editor = EditorState(WorkoutConfig(rounds = 4, restLabel = "Gehen"), 7, "Laufen")
        p.setEditor(editor)
        p.setLastWorkout(LastWorkout(editor.config, WorkoutSource(7, "Laufen")))
        assertEquals(editor, p.editor.first())
        assertEquals(WorkoutSource(7, "Laufen"), p.lastWorkout.first()!!.source)

        p.forgetProfile(7)
        assertEquals(WorkoutSource(null, "Laufen"), p.lastWorkout.first()!!.source)
        assertNull(p.editor.first().profileId)
        assertEquals(4, p.editor.first().config.rounds)
    }

    @Test
    fun einstellungen() = runTest(UnconfinedTestDispatcher()) {
        val p = prefs()
        p.setSoundEnabled(false)
        p.setBatteryHintShown()
        assertFalse(p.settings.first().soundEnabled)
        assertEquals(true, p.settings.first().batteryHintShown)
    }
}
