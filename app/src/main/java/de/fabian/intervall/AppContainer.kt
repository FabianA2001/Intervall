package de.fabian.intervall

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import de.fabian.intervall.data.AppPreferences
import de.fabian.intervall.data.IntervallDatabase
import de.fabian.intervall.data.ProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Manuelle Dependency Injection: hält alle prozessweiten Singletons. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    /** Scope für Arbeit, die einen Bildschirm überdauern soll (z. B. Speichern beim Start). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database by lazy { IntervallDatabase.create(appContext) }
    val profiles by lazy { ProfileRepository(database.profileDao()) }
    val preferences by lazy { AppPreferences(appContext.dataStore) }
}
