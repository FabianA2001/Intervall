package de.fabian.intervall.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Monotone Uhr in Millisekunden (Produktion: SystemClock.elapsedRealtime). */
fun interface Clock {
    fun elapsedMillis(): Long
}

sealed interface TimerState {
    data object Idle : TimerState

    data class Active(
        val config: WorkoutConfig,
        val source: WorkoutSource,
        val phases: List<Phase>,
        val index: Int,
        /** Gesetzt, solange der Timer läuft. */
        val phaseEndsAtMillis: Long?,
        /** Restzeit der Phase, Stand letzter Tick bzw. eingefroren bei Pause. */
        val remainingMillis: Long,
        /** Gesamtlänge der aktuellen Phase inkl. hinzugefügter Zeit. */
        val phaseTotalMillis: Long,
        val isRunning: Boolean,
    ) : TimerState {
        val phase: Phase get() = phases[index]
        val nextPhase: Phase? get() = phases.getOrNull(index + 1)
        val remainingSec: Int get() = ceilSeconds(remainingMillis)
        val phaseProgress: Float
            get() = if (phaseTotalMillis <= 0) 1f
            else (1f - remainingMillis.toFloat() / phaseTotalMillis).coerceIn(0f, 1f)
        val totalRemainingMillis: Long
            get() = remainingMillis + phases.drop(index + 1).sumOf { it.durationMillis }
        val elapsedMillis: Long
            get() = phases.take(index).sumOf { it.durationMillis } + (phaseTotalMillis - remainingMillis)
        val plannedTotalMillis: Long get() = elapsedMillis + totalRemainingMillis
        val showSets: Boolean get() = config.normalized().sets > 1
    }

    data class Finished(
        val config: WorkoutConfig,
        val source: WorkoutSource,
        val totalSec: Int,
    ) : TimerState
}

sealed interface TimerEvent {
    data class PhaseChanged(val phase: Phase, val index: Int) : TimerEvent
    data object Finished : TimerEvent
}

/**
 * Zustandsmaschine des Timers. Nicht thread-sicher: alle Aufrufe auf demselben Thread.
 * Zeitbasis ist ausschließlich [clock]; [tick] muss regelmäßig aufgerufen werden.
 */
class TimerEngine(private val clock: Clock) {
    private val _state = MutableStateFlow<TimerState>(TimerState.Idle)
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private val active: TimerState.Active? get() = _state.value as? TimerState.Active

    fun start(config: WorkoutConfig, source: WorkoutSource = WorkoutSource()) {
        val normalized = config.normalized()
        val phases = normalized.toPhases()
        _state.value = enterPhase(normalized, source, phases, 0, running = true)
    }

    fun pause() {
        val s = active ?: return
        if (!s.isRunning) return
        val now = clock.elapsedMillis()
        _state.value = s.copy(
            isRunning = false,
            phaseEndsAtMillis = null,
            remainingMillis = (s.phaseEndsAtMillis!! - now).coerceAtLeast(0),
        )
    }

    fun resume() {
        val s = active ?: return
        if (s.isRunning) return
        _state.value = s.copy(isRunning = true, phaseEndsAtMillis = clock.elapsedMillis() + s.remainingMillis)
    }

    fun toggle() {
        val s = active ?: return
        if (s.isRunning) pause() else resume()
    }

    /** Springt zur nächsten Phase; auf der letzten Phase endet das Workout. */
    fun next() {
        val s = syncedActive() ?: return
        if (s.index + 1 >= s.phases.size) {
            finish(s)
        } else {
            _state.value = enterPhase(s.config, s.source, s.phases, s.index + 1, s.isRunning)
        }
    }

    /** Nach mehr als 3 s in der Phase: Phase neu starten, sonst vorherige Phase. */
    fun previous() {
        val s = syncedActive() ?: return
        val elapsedInPhase = s.phaseTotalMillis - s.remainingMillis
        val target = if (elapsedInPhase > RESTART_THRESHOLD_MILLIS) s.index else (s.index - 1).coerceAtLeast(0)
        _state.value = enterPhase(s.config, s.source, s.phases, target, s.isRunning)
    }

    fun addTime(millis: Long = 10_000) {
        val s = syncedActive() ?: return
        _state.value = s.copy(
            remainingMillis = s.remainingMillis + millis,
            phaseTotalMillis = s.phaseTotalMillis + millis,
            phaseEndsAtMillis = s.phaseEndsAtMillis?.plus(millis),
        )
    }

    fun stop() {
        _state.value = TimerState.Idle
    }

    /** Nach dem Fertig-Bildschirm: zurück in den Ruhezustand. */
    fun reset() = stop()

    /**
     * Aktualisiert die Restzeit und wechselt bei Bedarf die Phase. Überhang wird
     * übernommen, damit sich keine Verzögerung aufsummiert.
     * @return Ereignis für Ton/Benachrichtigung oder null.
     */
    fun tick(): TimerEvent? {
        val s = active ?: return null
        if (!s.isRunning) return null
        val now = clock.elapsedMillis()
        var end = s.phaseEndsAtMillis!!
        var index = s.index
        var total = s.phaseTotalMillis
        var changed = false
        while (now >= end) {
            index++
            if (index >= s.phases.size) {
                finish(s)
                return TimerEvent.Finished
            }
            total = s.phases[index].durationMillis
            end += total
            changed = true
        }
        _state.value = s.copy(
            index = index,
            phaseEndsAtMillis = end,
            remainingMillis = end - now,
            phaseTotalMillis = total,
        )
        return if (changed) TimerEvent.PhaseChanged(s.phases[index], index) else null
    }

    /** Millisekunden bis zum nächsten Sekundenwechsel der Anzeige bzw. Phasenende. */
    fun millisUntilNextTick(): Long? {
        val s = active ?: return null
        if (!s.isRunning) return null
        val remaining = (s.phaseEndsAtMillis!! - clock.elapsedMillis()).coerceAtLeast(0)
        return if (remaining == 0L) 0L else ((remaining - 1) % 1000) + 1
    }

    private fun syncedActive(): TimerState.Active? {
        val s = active ?: return null
        if (!s.isRunning) return s
        val synced = s.copy(remainingMillis = (s.phaseEndsAtMillis!! - clock.elapsedMillis()).coerceAtLeast(0))
        _state.value = synced
        return synced
    }

    private fun finish(s: TimerState.Active) {
        _state.value = TimerState.Finished(s.config, s.source, s.config.totalDurationSec())
    }

    private fun enterPhase(
        config: WorkoutConfig,
        source: WorkoutSource,
        phases: List<Phase>,
        index: Int,
        running: Boolean,
    ): TimerState.Active {
        val duration = phases[index].durationMillis
        return TimerState.Active(
            config = config,
            source = source,
            phases = phases,
            index = index,
            phaseEndsAtMillis = if (running) clock.elapsedMillis() + duration else null,
            remainingMillis = duration,
            phaseTotalMillis = duration,
            isRunning = running,
        )
    }

    companion object {
        const val RESTART_THRESHOLD_MILLIS = 3_000L
    }
}
