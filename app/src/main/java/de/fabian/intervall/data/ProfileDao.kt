package de.fabian.intervall.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    /** Favoriten zuerst, dann zuletzt benutzt, dann Name. */
    @Query(
        """
        SELECT * FROM profiles
        ORDER BY is_favorite DESC, last_used_at IS NULL, last_used_at DESC, name COLLATE NOCASE
        """
    )
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getById(id: Long): ProfileEntity?

    @Query("SELECT name FROM profiles WHERE id != :excludeId")
    suspend fun namesExcept(excludeId: Long): List<String>

    @Insert
    suspend fun insert(entity: ProfileEntity): Long

    @Update
    suspend fun update(entity: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE profiles SET is_favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE profiles SET last_used_at = :timestamp WHERE id = :id")
    suspend fun markUsed(id: Long, timestamp: Long)
}
