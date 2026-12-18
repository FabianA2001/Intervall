package de.fabian.intervall.domain

import de.fabian.intervall.domain.PhaseType.COOLDOWN
import de.fabian.intervall.domain.PhaseType.REST
import de.fabian.intervall.domain.PhaseType.SET_REST
import de.fabian.intervall.domain.PhaseType.WARMUP
import de.fabian.intervall.domain.PhaseType.WORK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutConfigTest {

    private fun WorkoutConfig.shape() = toPhases().map { it.type to it.durationSec }

    @Test
    fun `beispiel aus dem spec`() {
        val config = WorkoutConfig(
            warmupSec = 60, workSec = 30, restSec = 15, rounds = 3, sets = 2, setRestSec = 90, cooldownSec = 0,
        )
        assertEquals(
            listOf(
                WARMUP to 60, WORK to 30, REST to 15, WORK to 30, REST to 15, WORK to 30,
                SET_REST to 90, WORK to 30, REST to 15, WORK to 30, REST to 15, WORK to 30,
            ),
            config.shape(),
        )
    }

    @Test
    fun `ein satz ohne aufwaermen und auslaufen`() {
        val config = WorkoutConfig(workSec = 20, restSec = 10, rounds = 3, sets = 1)
        assertEquals(listOf(WORK to 20, REST to 10, WORK to 20, REST to 10, WORK to 20), config.shape())
    }

    @Test
    fun `keine pause bedeutet intervalle direkt hintereinander`() {
        val config = WorkoutConfig(workSec = 20, restSec = 0, rounds = 3, cooldownSec = 120)
        assertEquals(listOf(WORK to 20, WORK to 20, WORK to 20, COOLDOWN to 120), config.shape())
    }

    @Test
    fun `satzpause null faellt auf normale pause zurueck`() {
        val config = WorkoutConfig(workSec = 20, restSec = 10, rounds = 2, sets = 2, setRestSec = 0)
        assertEquals(
            listOf(WORK to 20, REST to 10, WORK to 20, REST to 10, WORK to 20, REST to 10, WORK to 20),
            config.shape(),
        )
    }

    @Test
    fun `ohne jede pause stossen saetze aneinander`() {
        val config = WorkoutConfig(workSec = 20, restSec = 0, rounds = 2, sets = 2, setRestSec = 0)
        assertEquals(listOf(WORK to 20, WORK to 20, WORK to 20, WORK to 20), config.shape())
    }

    @Test
    fun `satzpause wird bei einem satz ignoriert`() {
        val config = WorkoutConfig(workSec = 20, restSec = 0, rounds = 1, sets = 1, setRestSec = 90)
        assertEquals(listOf(WORK to 20), config.shape())
    }

    @Test
    fun `runden und saetze sind nummeriert`() {
        val phases = WorkoutConfig(workSec = 10, restSec = 5, rounds = 2, sets = 2, setRestSec = 30).toPhases()
        val work = phases.filter { it.type == WORK }
        assertEquals(listOf(1 to 1, 2 to 1, 1 to 2, 2 to 2), work.map { it.round to it.set })
        assertEquals(1, phases.single { it.type == SET_REST }.set)
    }

    @Test
    fun `eigene namen werden verwendet`() {
        val phases = WorkoutConfig(workSec = 10, restSec = 5, rounds = 2, workLabel = " Sprint ", restLabel = "Gehen")
            .toPhases()
        assertEquals(listOf("Sprint", "Gehen", "Sprint"), phases.map { it.label })
    }

    @Test
    fun `leere namen fallen auf standard zurueck`() {
        val phases = WorkoutConfig(workSec = 10, restSec = 5, rounds = 2, workLabel = "  ").toPhases()
        assertEquals("Intervall", phases.first().label)
        assertEquals("Pause", phases[1].label)
    }

    @Test
    fun `grenzwerte werden begrenzt`() {
        val config = WorkoutConfig(warmupSec = -5, workSec = 0, restSec = 10_000, rounds = 0, sets = 50).normalized()
        assertEquals(0, config.warmupSec)
        assertEquals(1, config.workSec)
        assertEquals(WorkoutConfig.MAX_SEC, config.restSec)
        assertEquals(1, config.rounds)
        assertEquals(WorkoutConfig.MAX_SETS, config.sets)
    }

    @Test
    fun `nie phasen mit dauer null und nie leer`() {
        val phases = WorkoutConfig(warmupSec = 0, workSec = 0, restSec = 0, rounds = 0, sets = 0).toPhases()
        assertTrue(phases.isNotEmpty())
        assertTrue(phases.all { it.durationSec > 0 })
    }

    @Test
    fun `gesamtdauer`() {
        val config = WorkoutConfig(
            warmupSec = 60, workSec = 30, restSec = 15, rounds = 3, sets = 2, setRestSec = 90, cooldownSec = 120,
        )
        // 60 + 2*(3*30 + 2*15) + 90 + 120
        assertEquals(60 + 2 * 120 + 90 + 120, config.totalDurationSec())
    }

    @Test
    fun `kurzbeschreibung`() {
        assertEquals("8 × 0:30 / 0:15", WorkoutConfig().describe())
        assertEquals("2 × 8 × 1:00", WorkoutConfig(workSec = 60, restSec = 0, sets = 2).describe())
    }
}
