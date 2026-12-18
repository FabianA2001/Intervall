package de.fabian.intervall.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.fabian.intervall.ui.home.HomeScreen
import de.fabian.intervall.ui.home.HomeViewModel
import de.fabian.intervall.ui.profiles.ProfilesScreen
import de.fabian.intervall.ui.profiles.ProfilesViewModel

@Composable
fun IntervallNavHost(backStack: NavBackStack<NavKey> = rememberNavBackStack(HomeRoute)) {
    fun openTimer() {
        backStack.removeAll { it != HomeRoute }
        backStack.add(TimerRoute)
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeScreen(
                    viewModel = appViewModel { HomeViewModel(it) },
                    onStarted = ::openTimer,
                    onOpenProfiles = { backStack.add(ProfilesRoute) },
                    onOpenSettings = { backStack.add(SettingsRoute) },
                )
            }
            entry<ProfilesRoute> {
                ProfilesScreen(
                    viewModel = appViewModel { ProfilesViewModel(it) },
                    onBack = { backStack.removeLastOrNull() },
                    onLoaded = { backStack.removeLastOrNull() },
                    onStarted = ::openTimer,
                )
            }
            entry<TimerRoute> { Placeholder("Timer") }
            entry<SettingsRoute> { Placeholder("Einstellungen") }
        },
    )
}

@Composable
private fun Placeholder(name: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(name) }
}
