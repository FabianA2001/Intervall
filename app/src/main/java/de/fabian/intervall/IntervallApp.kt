package de.fabian.intervall

import android.app.Application

class IntervallApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.shortcuts.start(container.appScope)
    }
}
