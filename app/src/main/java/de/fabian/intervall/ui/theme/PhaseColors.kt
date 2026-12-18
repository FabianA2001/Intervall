package de.fabian.intervall.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import de.fabian.intervall.domain.PhaseType

/** Feste Phasenfarben (Spec 3.2). Text darauf ist immer weiß. */
object PhaseColors {
    val Warmup = Color(0xFFF59E0B)
    val Work = Color(0xFFEA580C)
    val Rest = Color(0xFF16A34A)
    val SetRest = Color(0xFF2563EB)
    val Cooldown = Color(0xFF7C3AED)
    val Finished = Color(0xFF1F2937)

    fun of(type: PhaseType): Color = when (type) {
        PhaseType.WARMUP -> Warmup
        PhaseType.WORK -> Work
        PhaseType.REST -> Rest
        PhaseType.SET_REST -> SetRest
        PhaseType.COOLDOWN -> Cooldown
    }

    fun argb(type: PhaseType): Int = of(type).toArgb()
}
