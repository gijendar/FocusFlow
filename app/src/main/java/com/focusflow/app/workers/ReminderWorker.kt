package com.focusflow.app.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.focusflow.app.R
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.data.local.dao.UserProfileDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val ctx: Context,
    @Assisted params: WorkerParameters,
    private val prefs: UserPreferencesDataStore,
    private val profileDao: UserProfileDao
) : CoroutineWorker(ctx, params) {

    companion object {
        const val CH = "reminders"
        const val NAME = "daily_reminder"
        fun request() = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
    }

    override suspend fun doWork(): Result {
        if (!prefs.flow.first().notificationsEnabled) return Result.success()
        val profile = profileDao.get()
        val streak  = profile?.currentStreak ?: 0
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH, "Daily Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val (title, body) = if (streak > 0)
            "🔥 ${streak}-day streak!" to "Don't break it — complete a focus session today!"
        else
            "⏰ Time to focus" to "Build your discipline — start a focus session now!"
        nm.notify(System.currentTimeMillis().toInt(),
            NotificationCompat.Builder(ctx, CH)
                .setContentTitle(title).setContentText(body)
                .setSmallIcon(R.drawable.ic_focus)
                .setAutoCancel(true).build())
        return Result.success()
    }
}
