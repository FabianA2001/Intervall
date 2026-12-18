package de.fabian.intervall.data

import de.fabian.intervall.domain.Profile
import de.fabian.intervall.domain.ProfileNameError
import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.validateProfileName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface SaveResult {
    data class Saved(val profile: Profile) : SaveResult
    data class Invalid(val error: ProfileNameError) : SaveResult
}

class ProfileRepository(
    private val dao: ProfileDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val profiles: Flow<List<Profile>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun get(id: Long): Profile? = dao.getById(id)?.toDomain()

    suspend fun create(name: String, config: WorkoutConfig): SaveResult {
        validateProfileName(name, dao.namesExcept(NO_ID))?.let { return SaveResult.Invalid(it) }
        val entity = ProfileEntity(name = name.trim(), config = config.toColumns(), createdAt = now())
        val id = dao.insert(entity)
        return SaveResult.Saved(entity.copy(id = id).toDomain())
    }

    suspend fun updateConfig(id: Long, config: WorkoutConfig): Profile? {
        val existing = dao.getById(id) ?: return null
        val updated = existing.copy(config = config.toColumns())
        dao.update(updated)
        return updated.toDomain()
    }

    suspend fun rename(id: Long, newName: String): SaveResult {
        val existing = dao.getById(id) ?: return SaveResult.Invalid(ProfileNameError.EMPTY)
        validateProfileName(newName, dao.namesExcept(id))?.let { return SaveResult.Invalid(it) }
        val updated = existing.copy(name = newName.trim())
        dao.update(updated)
        return SaveResult.Saved(updated.toDomain())
    }

    /** Legt eine Kopie mit freiem Namen an ("Name (2)", "Name (3)", …). */
    suspend fun duplicate(id: Long): Profile? {
        val existing = dao.getById(id) ?: return null
        val names = dao.namesExcept(NO_ID).map { it.lowercase() }.toSet()
        val base = existing.name.take(34)
        val name = (2..999).asSequence().map { "$base ($it)" }.first { it.lowercase() !in names }
        val copy = existing.copy(id = 0, name = name, isFavorite = false, createdAt = now(), lastUsedAt = null)
        return copy.copy(id = dao.insert(copy)).toDomain()
    }

    /** Löscht und gibt das Profil zurück, damit es per [restore] wiederhergestellt werden kann. */
    suspend fun delete(id: Long): Profile? {
        val existing = dao.getById(id) ?: return null
        dao.delete(id)
        return existing.toDomain()
    }

    suspend fun restore(profile: Profile) {
        dao.insert(profile.toEntity())
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    suspend fun markUsed(id: Long) = dao.markUsed(id, now())

    private companion object {
        const val NO_ID = -1L
    }
}
