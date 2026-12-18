package de.fabian.intervall.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import de.fabian.intervall.domain.Profile
import de.fabian.intervall.domain.WorkoutConfig

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @Embedded val config: ConfigColumns,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "last_used_at") val lastUsedAt: Long? = null,
)

data class ConfigColumns(
    @ColumnInfo(name = "warmup_sec") val warmupSec: Int,
    @ColumnInfo(name = "work_sec") val workSec: Int,
    @ColumnInfo(name = "rest_sec") val restSec: Int,
    val rounds: Int,
    val sets: Int,
    @ColumnInfo(name = "set_rest_sec") val setRestSec: Int,
    @ColumnInfo(name = "cooldown_sec") val cooldownSec: Int,
    @ColumnInfo(name = "work_label") val workLabel: String?,
    @ColumnInfo(name = "rest_label") val restLabel: String?,
)

fun ConfigColumns.toDomain() = WorkoutConfig(
    warmupSec, workSec, restSec, rounds, sets, setRestSec, cooldownSec, workLabel, restLabel,
)

fun WorkoutConfig.toColumns(): ConfigColumns = normalized().let {
    ConfigColumns(
        it.warmupSec, it.workSec, it.restSec, it.rounds, it.sets, it.setRestSec, it.cooldownSec,
        it.workLabel, it.restLabel,
    )
}

fun ProfileEntity.toDomain() = Profile(id, name, config.toDomain(), isFavorite, createdAt, lastUsedAt)

fun Profile.toEntity() = ProfileEntity(id, name, config.toColumns(), isFavorite, createdAtMillis, lastUsedAtMillis)
