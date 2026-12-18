package de.fabian.intervall

import android.Manifest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import de.fabian.intervall.domain.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Editor → Start → Timer zeigt Zeit → Pause → Beenden → zurück im Editor. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class TimerSmokeTest {
    @get:Rule(order = 0)
    val notifications: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val container get() = (compose.activity.application as IntervallApp).container

    @Test
    fun startPauseBeenden() {
        compose.runOnUiThread { container.timer.stop() }
        compose.waitUntilAtLeastOneExists(hasText("Start"), 5_000)
        compose.onNodeWithText("Start").performClick()

        // Einmaliger Akku-Hinweis kann erscheinen.
        compose.waitForIdle()
        if (compose.onAllNodes(hasText("Später")).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Später").performClick()
        }

        compose.waitUntilAtLeastOneExists(hasContentDescription("Pause"), 5_000)
        val active = container.timer.state.value
        assertTrue(active is TimerState.Active)
        val first = (active as TimerState.Active).phase
        compose.onNode(hasText(first.label.uppercase())).assertExists()

        compose.onNodeWithContentDescription("Pause").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Weiter"), 5_000)
        val paused = container.timer.state.value as TimerState.Active
        assertEquals(false, paused.isRunning)

        compose.onNodeWithContentDescription("Workout beenden").performClick()
        compose.onNodeWithText("Beenden").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Start"), 5_000)
        assertEquals(TimerState.Idle, container.timer.state.value)
    }
}
