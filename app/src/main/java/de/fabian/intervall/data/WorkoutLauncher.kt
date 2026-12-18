package de.fabian.intervall.data

import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.WorkoutSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Startet ein Workout: merkt es als „zuletzt“, aktualisiert das Profil und
 * übergibt an den Timer ([startTimer], im Service implementiert).
 */
class WorkoutLauncher(
    private val profiles: ProfileRepository,
    private val prefs: AppPreferences,
    private val scope: CoroutineScope,
    private val startTimer: (WorkoutConfig, WorkoutSource) -> Unit,
) {
    fun launch(config: WorkoutConfig, source: WorkoutSource) {
        val normalized = config.normalized()
        startTimer(normalized, source)
        scope.launch {
            prefs.setLastWorkout(LastWorkout(normalized, source))
            source.profileId?.let { profiles.markUsed(it) }
        }
    }

    /** Startet ein gespeichertes Profil per ID (z. B. aus einem Shortcut). */
    fun launchProfile(id: Long) {
        scope.launch {
            val profile = profiles.get(id) ?: return@launch
            launch(profile.config, WorkoutSource(profile.id, profile.name))
        }
    }
}
