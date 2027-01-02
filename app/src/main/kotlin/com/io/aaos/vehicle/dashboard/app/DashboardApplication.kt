package com.io.aaos.vehicle.dashboard.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import javax.inject.Named

@HiltAndroidApp
class DashboardApplication : Application() {
    /** データ層が起動時に1回だけ始める処理。`demo` では空になる。 */
    @Inject
    @Named("startup")
    lateinit var startupTasks: Set<@JvmSuppressWildcards Runnable>

    override fun onCreate() {
        super.onCreate()
        startupTasks.forEach(Runnable::run)
    }
}
