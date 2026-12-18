package de.fabian.intervall.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.fabian.intervall.AppContainer
import de.fabian.intervall.data.Settings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings: StateFlow<Settings?> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSound(enabled: Boolean) {
        viewModelScope.launch { container.preferences.setSoundEnabled(enabled) }
    }

    fun markBatteryHintShown() {
        container.appScope.launch { container.preferences.setBatteryHintShown() }
    }
}
