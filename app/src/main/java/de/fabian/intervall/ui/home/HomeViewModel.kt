package de.fabian.intervall.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.fabian.intervall.AppContainer
import de.fabian.intervall.data.EditorState
import de.fabian.intervall.data.LastWorkout
import de.fabian.intervall.data.SaveResult
import de.fabian.intervall.domain.Profile
import de.fabian.intervall.domain.ProfileNameError
import de.fabian.intervall.domain.WorkoutConfig
import de.fabian.intervall.domain.WorkoutSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val editor: EditorState? = null,
    val lastWorkout: LastWorkout? = null,
    val favorites: List<Profile> = emptyList(),
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val editorStore = container.editor
    private val profiles = container.profiles

    val state: StateFlow<HomeUiState> = combine(
        editorStore.state,
        container.preferences.lastWorkout,
        profiles.profiles,
    ) { editor, last, all ->
        HomeUiState(editor, last, all.filter { it.isFavorite })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun updateConfig(transform: (WorkoutConfig) -> WorkoutConfig) = editorStore.updateConfig(transform)

    fun detachProfile() = editorStore.detachProfile()

    fun start() {
        val editor = state.value.editor ?: return
        container.launcher.launch(editor.config, WorkoutSource(editor.profileId, editor.profileName))
    }

    fun startLast() {
        val last = state.value.lastWorkout ?: return
        container.launcher.launch(last.config, last.source)
    }

    fun startProfile(profile: Profile) {
        container.launcher.launch(profile.config, WorkoutSource(profile.id, profile.name))
    }

    /** Speichert als neues Profil. Liefert einen Fehler oder null bei Erfolg. */
    fun saveAsNew(name: String, onResult: (ProfileNameError?) -> Unit) {
        val config = state.value.editor?.config ?: return
        viewModelScope.launch {
            when (val result = profiles.create(name, config)) {
                is SaveResult.Invalid -> onResult(result.error)
                is SaveResult.Saved -> {
                    editorStore.loadProfile(result.profile.id, result.profile.name, result.profile.config)
                    onResult(null)
                }
            }
        }
    }

    /** Überschreibt das geladene Profil mit den aktuellen Werten. */
    fun updateLoadedProfile(onDone: () -> Unit) {
        val editor = state.value.editor ?: return
        val id = editor.profileId ?: return
        viewModelScope.launch {
            if (profiles.updateConfig(id, editor.config) == null) editorStore.detachProfile()
            onDone()
        }
    }
}
