package de.fabian.intervall.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data object ProfilesRoute : NavKey

@Serializable
data object TimerRoute : NavKey

@Serializable
data object SettingsRoute : NavKey
