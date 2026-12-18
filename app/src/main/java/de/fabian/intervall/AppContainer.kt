package de.fabian.intervall

import android.content.Context

/** Manuelle Dependency Injection: hält alle prozessweiten Singletons. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
}
