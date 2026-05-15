package com.focusflow.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.*
import com.focusflow.app.workers.ReminderWorker
import com.focusflow.app.workers.StreakWorker
import com.focusflow.app.workers.UsageSyncWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FocusFlowApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        val wm = WorkManager.getInstance(this)
        wm.enqueueUniquePeriodicWork(UsageSyncWorker.NAME, ExistingPeriodicWorkPolicy.KEEP, UsageSyncWorker.request())
        wm.enqueueUniquePeriodicWork(StreakWorker.NAME,    ExistingPeriodicWorkPolicy.KEEP, StreakWorker.request())
        wm.enqueueUniquePeriodicWork(ReminderWorker.NAME,  ExistingPeriodicWorkPolicy.KEEP, ReminderWorker.request())
    }
}
