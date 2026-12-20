package dev.srwalkerb.duckhq

import android.app.Application
import dev.srwalkerb.duckhq.data.AppContainer

class DuckHQApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.onAppStart()
    }
}
