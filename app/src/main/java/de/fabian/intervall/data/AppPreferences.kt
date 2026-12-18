package de.fabian.intervall.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.WorkoutSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Zustand des Editors: aktuelle Werte und ggf. das geladene Profil. */
@Serializable
data class EditorState(
    val config: WorkoutConfig = WorkoutConfig(),
    val profileId: Long? = null,
    val profileName: String? = null,
)

/** Zuletzt gestartetes Workout für den Schnellstart. */
@Serializable
data class LastWorkout(
    val config: WorkoutConfig,
    val source: WorkoutSource = WorkoutSource(),
)

data class Settings(
    val soundEnabled: Boolean = true,
    val batteryHintShown: Boolean = false,
)

class AppPreferences(private val store: DataStore<Preferences>) {
    private val json = Json { ignoreUnknownKeys = true }

    val editor: Flow<EditorState> = store.data
        .map { prefs -> prefs[EDITOR]?.let { decode<EditorState>(it) } ?: EditorState() }
        .distinctUntilChanged()

    val lastWorkout: Flow<LastWorkout?> = store.data
        .map { prefs -> prefs[LAST_WORKOUT]?.let { decode<LastWorkout>(it) } }
        .distinctUntilChanged()

    val settings: Flow<Settings> = store.data
        .map { prefs ->
            Settings(
                soundEnabled = prefs[SOUND] ?: true,
                batteryHintShown = prefs[BATTERY_HINT] ?: false,
            )
        }
        .distinctUntilChanged()

    suspend fun currentSettings(): Settings = settings.first()

    suspend fun setEditor(state: EditorState) {
        store.edit { it[EDITOR] = json.encodeToString(state) }
    }

    suspend fun setLastWorkout(last: LastWorkout) {
        store.edit { it[LAST_WORKOUT] = json.encodeToString(last) }
    }

    /** Wird ein Profil gelöscht, verliert das letzte Workout den Bezug, bleibt aber startbar. */
    suspend fun forgetProfile(profileId: Long) {
        store.edit { prefs ->
            prefs[LAST_WORKOUT]?.let { decode<LastWorkout>(it) }?.let { last ->
                if (last.source.profileId == profileId) {
                    prefs[LAST_WORKOUT] = json.encodeToString(last.copy(source = last.source.copy(profileId = null)))
                }
            }
            prefs[EDITOR]?.let { decode<EditorState>(it) }?.let { editor ->
                if (editor.profileId == profileId) {
                    prefs[EDITOR] = json.encodeToString(editor.copy(profileId = null, profileName = null))
                }
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        store.edit { it[SOUND] = enabled }
    }

    suspend fun setBatteryHintShown() {
        store.edit { it[BATTERY_HINT] = true }
    }

    private inline fun <reified T> decode(raw: String): T? =
        runCatching { json.decodeFromString<T>(raw) }.getOrNull()

    private companion object {
        val EDITOR = stringPreferencesKey("editor")
        val LAST_WORKOUT = stringPreferencesKey("last_workout")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val BATTERY_HINT = booleanPreferencesKey("battery_hint_shown")
    }
}
