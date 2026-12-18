package de.fabian.intervall.domain

import kotlinx.serialization.Serializable

/** Aufbau eines Workouts. Zeiten in Sekunden. */
@Serializable
data class WorkoutConfig(
    val warmupSec: Int = 0,
    val workSec: Int = 30,
    val restSec: Int = 15,
    val rounds: Int = 8,
    val sets: Int = 1,
    val setRestSec: Int = 60,
    val cooldownSec: Int = 0,
    val workLabel: String? = null,
    val restLabel: String? = null,
) {
    /** Liefert eine Kopie, deren Werte in den erlaubten Bereichen liegen. */
    fun normalized(): WorkoutConfig = copy(
        warmupSec = warmupSec.coerceIn(0, MAX_SEC),
        workSec = workSec.coerceIn(1, MAX_SEC),
        restSec = restSec.coerceIn(0, MAX_SEC),
        rounds = rounds.coerceIn(1, MAX_ROUNDS),
        sets = sets.coerceIn(1, MAX_SETS),
        setRestSec = setRestSec.coerceIn(0, MAX_SEC),
        cooldownSec = cooldownSec.coerceIn(0, MAX_SEC),
        workLabel = workLabel?.trim()?.take(MAX_LABEL)?.ifEmpty { null },
        restLabel = restLabel?.trim()?.take(MAX_LABEL)?.ifEmpty { null },
    )

    companion object {
        const val MAX_SEC = 5999
        const val MAX_ROUNDS = 99
        const val MAX_SETS = 20
        const val MAX_LABEL = 20
    }
}

enum class PhaseType(val defaultLabel: String) {
    WARMUP("Aufwärmen"),
    WORK("Intervall"),
    REST("Pause"),
    SET_REST("Satzpause"),
    COOLDOWN("Auslaufen"),
}

data class Phase(
    val type: PhaseType,
    val durationSec: Int,
    val label: String,
    /** 1-basiert, nur bei WORK und REST. */
    val round: Int? = null,
    /** 1-basiert, bei WORK, REST und SET_REST. */
    val set: Int? = null,
) {
    val durationMillis: Long get() = durationSec * 1000L
}

/** Expandiert die Konfiguration in die Abfolge der Phasen (siehe Spec 3.3). */
fun WorkoutConfig.toPhases(): List<Phase> {
    val c = normalized()
    val workName = c.workLabel ?: PhaseType.WORK.defaultLabel
    val restName = c.restLabel ?: PhaseType.REST.defaultLabel
    val phases = mutableListOf<Phase>()

    if (c.warmupSec > 0) phases += Phase(PhaseType.WARMUP, c.warmupSec, PhaseType.WARMUP.defaultLabel)

    for (set in 1..c.sets) {
        for (round in 1..c.rounds) {
            phases += Phase(PhaseType.WORK, c.workSec, workName, round, set)
            if (round < c.rounds && c.restSec > 0) {
                phases += Phase(PhaseType.REST, c.restSec, restName, round, set)
            }
        }
        if (set < c.sets) {
            when {
                c.setRestSec > 0 ->
                    phases += Phase(PhaseType.SET_REST, c.setRestSec, PhaseType.SET_REST.defaultLabel, set = set)
                c.restSec > 0 ->
                    phases += Phase(PhaseType.REST, c.restSec, restName, c.rounds, set)
            }
        }
    }

    if (c.cooldownSec > 0) phases += Phase(PhaseType.COOLDOWN, c.cooldownSec, PhaseType.COOLDOWN.defaultLabel)
    return phases
}

fun WorkoutConfig.totalDurationSec(): Int = toPhases().sumOf { it.durationSec }

/** Kurzbeschreibung, z. B. "8 × 0:30 / 0:15" oder "2 × 8 × 0:30". */
fun WorkoutConfig.describe(): String {
    val c = normalized()
    return buildString {
        if (c.sets > 1) append("${c.sets} × ")
        append("${c.rounds} × ${formatDuration(c.workSec)}")
        if (c.restSec > 0) append(" / ${formatDuration(c.restSec)}")
    }
}
