package de.fabian.intervall.domain

data class Profile(
    val id: Long,
    val name: String,
    val config: WorkoutConfig,
    val isFavorite: Boolean,
    val createdAtMillis: Long,
    val lastUsedAtMillis: Long?,
)

/** Herkunft eines laufenden Workouts: ein gespeichertes Profil oder ad hoc aus dem Editor. */
@kotlinx.serialization.Serializable
data class WorkoutSource(val profileId: Long? = null, val name: String? = null)
