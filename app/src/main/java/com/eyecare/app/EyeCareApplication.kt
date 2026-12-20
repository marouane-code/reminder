package com.eyecare.app

import android.app.Application
import com.eyecare.app.di.AppContainer
import com.eyecare.app.notifications.DailyMaintenanceWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class EyeCareApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createNotificationChannel()
        DailyMaintenanceWorker.enqueuePeriodic(this)
        appScope.launch {
            container.runMaintenanceAndReschedule()
        }
    }
}
