package de.fabian.intervall

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import de.fabian.intervall.data.AppPreferences
import de.fabian.intervall.data.EditorStore
import de.fabian.intervall.data.IntervallDatabase
import de.fabian.intervall.data.ProfileRepository
import de.fabian.intervall.data.WorkoutLauncher
import de.fabian.intervall.service.ShortcutPublisher
import de.fabian.intervall.service.TimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Manuelle Dependency Injection: hält alle prozessweiten Singletons. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    /** Scope für Arbeit, die einen Bildschirm überdauern soll. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database by lazy { IntervallDatabase.create(appContext) }
    val profiles by lazy { ProfileRepository(database.profileDao()) }
    val preferences by lazy { AppPreferences(appContext.dataStore) }
    val editor by lazy { EditorStore(preferences, appScope) }
    val timer by lazy { TimerController(appContext) }
    val launcher by lazy { WorkoutLauncher(profiles, preferences, appScope, timer::start) }
    val shortcuts by lazy { ShortcutPublisher(appContext, profiles, preferences) }
}
