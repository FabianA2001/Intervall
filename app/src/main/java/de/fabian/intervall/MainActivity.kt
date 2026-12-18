package de.fabian.intervall

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import de.fabian.intervall.domain.TimerState
import de.fabian.intervall.service.ShortcutPublisher
import de.fabian.intervall.ui.IntervallNavHost
import de.fabian.intervall.ui.rememberIsInPipMode
import de.fabian.intervall.ui.theme.IntervallTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as IntervallApp).container }
    private val openTimerRequests = Channel<Unit>(Channel.CONFLATED)
    private val openTimerFlow = openTimerRequests.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val timerActive = container.timer.state.value != TimerState.Idle
        if (savedInstanceState == null) handleQuickStart(intent)
        setContent {
            IntervallTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    IntervallNavHost(
                        timerActive = timerActive,
                        openTimerRequests = openTimerFlow,
                        isInPip = rememberIsInPipMode(),
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!handleQuickStart(intent) && container.timer.state.value != TimerState.Idle) {
            openTimerRequests.trySend(Unit)
        }
    }

    /** Startet ein Workout aus einem App-Shortcut. Ein laufendes Workout wird nicht ersetzt. */
    private fun handleQuickStart(intent: Intent?): Boolean {
        if (intent?.action != ShortcutPublisher.ACTION_QUICK_START) return false
        setIntent(Intent(this, MainActivity::class.java))
        if (container.timer.state.value is TimerState.Active) {
            openTimerRequests.trySend(Unit)
            return true
        }
        val profileId = intent.getLongExtra(ShortcutPublisher.EXTRA_PROFILE_ID, -1)
        val last = intent.getBooleanExtra(ShortcutPublisher.EXTRA_LAST, false)
        lifecycleScope.launch {
            val started = when {
                profileId >= 0 -> container.launcher.launchProfile(profileId)
                last -> container.launcher.launchLast()
                else -> false
            }
            if (started) openTimerRequests.send(Unit)
        }
        return true
    }
}
