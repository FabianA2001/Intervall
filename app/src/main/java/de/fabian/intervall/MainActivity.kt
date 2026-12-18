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
import de.fabian.intervall.domain.TimerState
import de.fabian.intervall.ui.IntervallNavHost
import de.fabian.intervall.ui.rememberIsInPipMode
import de.fabian.intervall.ui.theme.IntervallTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as IntervallApp).container }
    private val openTimerRequests = Channel<Unit>(Channel.CONFLATED)
    private val openTimerFlow = openTimerRequests.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val timerActive = container.timer.state.value != TimerState.Idle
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
        if (container.timer.state.value != TimerState.Idle) openTimerRequests.trySend(Unit)
    }
}
