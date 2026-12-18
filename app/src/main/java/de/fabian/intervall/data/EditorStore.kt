package de.fabian.intervall.data

import de.fabian.intervall.domain.WorkoutConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Einzige Quelle für den Editorzustand im Speicher. Wird beim Start aus DataStore
 * geladen und bei jeder Änderung zurückgeschrieben. `null`, solange noch nicht geladen.
 */
class EditorStore(private val prefs: AppPreferences, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow<EditorState?>(null)
    val state: StateFlow<EditorState?> = _state.asStateFlow()

    init {
        scope.launch {
            val loaded = prefs.editor.first()
            if (_state.value == null) _state.value = loaded
        }
    }

    fun update(transform: (EditorState) -> EditorState) {
        val current = _state.value ?: EditorState()
        val next = transform(current)
        if (next == current) return
        _state.value = next
        scope.launch { prefs.setEditor(next) }
    }

    fun updateConfig(transform: (WorkoutConfig) -> WorkoutConfig) = update { it.copy(config = transform(it.config)) }

    fun loadProfile(id: Long, name: String, config: WorkoutConfig) =
        update { EditorState(config, id, name) }

    fun detachProfile() = update { it.copy(profileId = null, profileName = null) }

    /** Wird aufgerufen, wenn ein Profil umbenannt oder gelöscht wurde. */
    fun onProfileChanged(id: Long, newName: String?) = update {
        if (it.profileId != id) it
        else if (newName == null) it.copy(profileId = null, profileName = null)
        else it.copy(profileName = newName)
    }
}
