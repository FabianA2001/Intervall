package de.fabian.intervall.service

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import de.fabian.intervall.domain.TimerEngine
import de.fabian.intervall.domain.TimerState
import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.WorkoutSource
import kotlinx.coroutines.flow.StateFlow

/**
 * Prozessweiter Zugang zum Timer. Hält die einzige [TimerEngine]; der [TimerService]
 * sorgt für Ticks, Ton, Benachrichtigung und WakeLock, solange ein Workout aktiv ist.
 */
class TimerController(private val context: Context) {
    val engine = TimerEngine(SystemClock::elapsedRealtime)
    val state: StateFlow<TimerState> = engine.state

    fun start(config: WorkoutConfig, source: WorkoutSource) {
        engine.start(config, source)
        ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
    }

    fun toggle() = engine.toggle()
    fun next() = engine.next()
    fun previous() = engine.previous()
    fun addTime() = engine.addTime(ADD_MILLIS)
    fun stop() = engine.stop()

    /** Fertig-Bildschirm schließen. */
    fun dismissFinished() {
        if (engine.state.value is TimerState.Finished) engine.reset()
    }

    companion object {
        const val ADD_MILLIS = 10_000L
    }
}
