package de.fabian.intervall.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.fabian.intervall.ui.home.HomeScreen
import de.fabian.intervall.ui.home.HomeViewModel
import de.fabian.intervall.ui.home.NotificationsOffBanner
import de.fabian.intervall.ui.profiles.ProfilesScreen
import de.fabian.intervall.ui.profiles.ProfilesViewModel
import de.fabian.intervall.ui.settings.SettingsScreen
import de.fabian.intervall.ui.settings.SettingsViewModel
import de.fabian.intervall.ui.timer.TimerScreen
import de.fabian.intervall.ui.timer.TimerViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * @param timerActive ob beim Erzeugen bereits ein Workout läuft (dann direkt Timer-Bildschirm)
 * @param openTimerRequests Anfragen, den Timer-Bildschirm zu zeigen (z. B. aus der Benachrichtigung)
 */
@Composable
fun IntervallNavHost(
    timerActive: Boolean,
    openTimerRequests: Flow<Unit> = emptyFlow(),
    isInPip: Boolean = false,
) {
    val initial: Array<NavKey> = if (timerActive) arrayOf(HomeRoute, TimerRoute) else arrayOf(HomeRoute)
    val backStack = rememberNavBackStack(*initial)

    fun openTimer() {
        backStack.removeAll { it != HomeRoute }
        backStack.add(TimerRoute)
    }

    fun closeTimer() {
        backStack.removeAll { it == TimerRoute }
        if (backStack.isEmpty()) backStack.add(HomeRoute)
    }

    LaunchedEffect(openTimerRequests) {
        openTimerRequests.collect { if (backStack.lastOrNull() != TimerRoute) openTimer() }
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
                    topBanner = { NotificationsOffBanner() },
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
            entry<TimerRoute> {
                TimerScreen(
                    viewModel = appViewModel { TimerViewModel(it) },
                    settingsViewModel = appViewModel { SettingsViewModel(it) },
                    onClose = ::closeTimer,
                    isInPip = isInPip,
                )
            }
            entry<SettingsRoute> {
                SettingsScreen(
                    viewModel = appViewModel { SettingsViewModel(it) },
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
