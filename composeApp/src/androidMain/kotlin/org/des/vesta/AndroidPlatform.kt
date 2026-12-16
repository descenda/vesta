package org.des.vesta

import android.app.Application

/**
 * Holds the process-wide Android application context so platform actuals in
 * common code can resolve services without passing Context through every layer.
 */
object AndroidPlatform {
    lateinit var application: Application
        private set

    fun init(app: Application) {
        application = app
    }
}

class VestaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidPlatform.init(this)
    }
}
