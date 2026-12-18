package de.fabian.intervall.ui.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.fabian.intervall.AppContainer
import de.fabian.intervall.data.SaveResult
import de.fabian.intervall.domain.Profile
import de.fabian.intervall.domain.ProfileNameError
import de.fabian.intervall.domain.WorkoutSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfilesViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.profiles

    /** `null` solange noch geladen wird. */
    val profiles: StateFlow<List<Profile>?> = repo.profiles
        .map<List<Profile>, List<Profile>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun load(profile: Profile) = container.editor.loadProfile(profile.id, profile.name, profile.config)

    fun start(profile: Profile) = container.launcher.launch(profile.config, WorkoutSource(profile.id, profile.name))

    fun toggleFavorite(profile: Profile) {
        viewModelScope.launch { repo.setFavorite(profile.id, !profile.isFavorite) }
    }

    fun duplicate(profile: Profile) {
        viewModelScope.launch { repo.duplicate(profile.id) }
    }

    fun rename(profile: Profile, newName: String, onResult: (ProfileNameError?) -> Unit) {
        viewModelScope.launch {
            when (val result = repo.rename(profile.id, newName)) {
                is SaveResult.Invalid -> onResult(result.error)
                is SaveResult.Saved -> {
                    container.editor.onProfileChanged(profile.id, result.profile.name)
                    onResult(null)
                }
            }
        }
    }

    fun delete(profile: Profile, onDeleted: (Profile) -> Unit) {
        viewModelScope.launch {
            val deleted = repo.delete(profile.id) ?: return@launch
            container.editor.onProfileChanged(profile.id, null)
            container.preferences.forgetProfile(profile.id)
            onDeleted(deleted)
        }
    }

    fun restore(profile: Profile) {
        // Über den App-Scope, damit die Wiederherstellung auch nach Verlassen des Bildschirms greift.
        container.appScope.launch { repo.restore(profile) }
    }
}
