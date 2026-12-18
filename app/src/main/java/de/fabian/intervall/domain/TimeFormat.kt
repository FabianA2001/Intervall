package de.fabian.intervall.domain

import java.util.Locale

/** Formatiert Sekunden als m:ss bzw. ab einer Stunde als h:mm:ss. */
fun formatDuration(totalSec: Int): String {
    val sec = totalSec.coerceAtLeast(0)
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) else String.format(Locale.ROOT, "%d:%02d", m, s)
}

/** Restzeit in ganzen Sekunden, aufgerundet (0,2 s übrig → "0:01"). */
fun ceilSeconds(millis: Long): Int = ((millis.coerceAtLeast(0) + 999) / 1000).toInt()

/** Schrittweite für +/- im Editor abhängig vom aktuellen Wert. */
fun stepFor(valueSec: Int): Int = when {
    valueSec < 60 -> 5
    valueSec < 300 -> 15
    else -> 30
}

/** Erhöht auf das nächste Vielfache der passenden Schrittweite. */
fun incrementTime(valueSec: Int, max: Int = WorkoutConfig.MAX_SEC): Int {
    val step = stepFor(valueSec)
    return ((valueSec / step + 1) * step).coerceAtMost(max)
}

/** Verringert auf das vorherige Vielfache der passenden Schrittweite. */
fun decrementTime(valueSec: Int, min: Int = 0): Int {
    if (valueSec <= min) return min
    val step = stepFor(valueSec - 1)
    val snapped = ((valueSec - 1) / step) * step
    return snapped.coerceAtLeast(min)
}
