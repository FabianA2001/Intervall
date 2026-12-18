package de.fabian.intervall.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {

    private var now = 1_000_000L
    private val engine = TimerEngine { now }

    // warmup 10, dann 3 × (work 20 / rest 5), cooldown 30 → 10,20,5,20,5,20,30
    private val config = WorkoutConfig(warmupSec = 10, workSec = 20, restSec = 5, rounds = 3, cooldownSec = 30)

    private val active get() = engine.state.value as TimerState.Active

    private fun advance(millis: Long): TimerEvent? {
        now += millis
        return engine.tick()
    }

    @Test
    fun `start laeuft sofort in phase null`() {
        engine.start(config, WorkoutSource(name = "Test"))
        assertTrue(active.isRunning)
        assertEquals(0, active.index)
        assertEquals(10, active.remainingSec)
        assertEquals("Test", active.source.name)
        assertEquals(110_000L, active.totalRemainingMillis)
    }

    @Test
    fun `tick zaehlt herunter mit aufrundung`() {
        engine.start(config)
        assertNull(advance(200))
        assertEquals(10, active.remainingSec)
        assertNull(advance(800))
        assertEquals(9, active.remainingSec)
        assertEquals(0.1f, active.phaseProgress, 0.001f)
    }

    @Test
    fun `phasenwechsel uebernimmt ueberhang`() {
        engine.start(config)
        val event = advance(10_300)
        assertTrue(event is TimerEvent.PhaseChanged)
        assertEquals(1, active.index)
        assertEquals(19_700L, active.remainingMillis)
    }

    @Test
    fun `mehrere phasen auf einmal ueberspringen`() {
        engine.start(config)
        val event = advance(10_000 + 20_000 + 5_000 + 1_000)
        assertEquals(TimerEvent.PhaseChanged(active.phase, 3), event)
        assertEquals(3, active.index)
        assertEquals(19_000L, active.remainingMillis)
    }

    @Test
    fun `ende des workouts`() {
        engine.start(config)
        assertEquals(TimerEvent.Finished, advance(110_000))
        val finished = engine.state.value as TimerState.Finished
        assertEquals(110, finished.totalSec)
        assertNull(engine.tick())
    }

    @Test
    fun `pause und weiter ohne drift`() {
        engine.start(config)
        advance(3_400)
        engine.pause()
        assertFalse(active.isRunning)
        assertEquals(6_600L, active.remainingMillis)
        now += 60_000 // lange Pause
        assertNull(engine.tick())
        assertEquals(6_600L, active.remainingMillis)
        engine.resume()
        advance(6_599)
        assertEquals(0, active.index)
        assertTrue(advance(1) is TimerEvent.PhaseChanged)
        assertEquals(1, active.index)
    }

    @Test
    fun `toggle wechselt zwischen pause und laufen`() {
        engine.start(config)
        engine.toggle()
        assertFalse(active.isRunning)
        engine.toggle()
        assertTrue(active.isRunning)
    }

    @Test
    fun `next springt mit voller dauer`() {
        engine.start(config)
        advance(4_000)
        engine.next()
        assertEquals(1, active.index)
        assertEquals(20_000L, active.remainingMillis)
        assertTrue(active.isRunning)
    }

    @Test
    fun `next im pausierten zustand bleibt pausiert`() {
        engine.start(config)
        engine.pause()
        engine.next()
        assertEquals(1, active.index)
        assertFalse(active.isRunning)
        assertNull(active.phaseEndsAtMillis)
    }

    @Test
    fun `next auf letzter phase beendet`() {
        engine.start(WorkoutConfig(workSec = 10, restSec = 0, rounds = 1))
        engine.next()
        assertTrue(engine.state.value is TimerState.Finished)
    }

    @Test
    fun `previous nach mehr als drei sekunden startet phase neu`() {
        engine.start(config)
        advance(10_000) // jetzt Phase 1
        advance(5_000)
        engine.previous()
        assertEquals(1, active.index)
        assertEquals(20_000L, active.remainingMillis)
    }

    @Test
    fun `previous innerhalb von drei sekunden geht zurueck`() {
        engine.start(config)
        advance(10_000)
        advance(2_000)
        engine.previous()
        assertEquals(0, active.index)
        assertEquals(10_000L, active.remainingMillis)
    }

    @Test
    fun `previous auf phase null startet neu`() {
        engine.start(config)
        advance(1_000)
        engine.previous()
        assertEquals(0, active.index)
        assertEquals(10_000L, active.remainingMillis)
    }

    @Test
    fun `plus zehn sekunden laufend`() {
        engine.start(config)
        advance(5_000)
        engine.addTime()
        assertEquals(15_000L, active.remainingMillis)
        assertEquals(20_000L, active.phaseTotalMillis)
        assertNull(advance(14_999))
        assertTrue(advance(1) is TimerEvent.PhaseChanged)
    }

    @Test
    fun `plus zehn sekunden pausiert`() {
        engine.start(config)
        advance(5_000)
        engine.pause()
        engine.addTime()
        assertEquals(15_000L, active.remainingMillis)
        engine.resume()
        assertNull(advance(14_000))
        assertEquals(0, active.index)
    }

    @Test
    fun `stop geht in ruhezustand`() {
        engine.start(config)
        engine.stop()
        assertEquals(TimerState.Idle, engine.state.value)
        assertNull(engine.tick())
    }

    @Test
    fun `naechster tick auf sekundengrenze`() {
        engine.start(config)
        assertEquals(1_000L, engine.millisUntilNextTick())
        now += 250
        assertEquals(750L, engine.millisUntilNextTick())
        engine.pause()
        assertNull(engine.millisUntilNextTick())
    }

    @Test
    fun `fortschritt gesamt`() {
        engine.start(config)
        advance(15_000)
        assertEquals(15_000L, active.elapsedMillis)
        assertEquals(110_000L, active.plannedTotalMillis)
    }

    @Test
    fun `saetze nur bei mehreren saetzen anzeigen`() {
        engine.start(config)
        assertFalse(active.showSets)
        engine.start(config.copy(sets = 2))
        assertTrue(active.showSets)
    }
}
