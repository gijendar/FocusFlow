package com.focusflow.app.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.data.local.dao.FocusSessionDao
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.utils.DateUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@HiltWorker
class StreakWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val prefs: UserPreferencesDataStore,
    private val sessionDao: FocusSessionDao,
    private val profileDao: UserProfileDao
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val today     = DateUtils.getTodayString()
        val yesterday = DateUtils.getDaysAgoString(1)
        val lastCheck = prefs.flow.first().lastStreakCheck
        if (lastCheck == today) return Result.success()

        val profile = profileDao.get() ?: return Result.success()
        val sessionsToday = sessionDao.completedCount(today).first()

        val newStreak = if (sessionsToday > 0) {
            if (lastCheck == yesterday) profile.currentStreak + 1 else 1
        } else {
            if (lastCheck == yesterday) profile.currentStreak else 0
        }

        profileDao.updateStreak(newStreak, maxOf(profile.longestStreak, newStreak), today)
        prefs.setLastStreakCheck(today)
        return Result.success()
    }

    companion object {
        const val NAME = "streak_check"
        fun request() = PeriodicWorkRequestBuilder<StreakWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .build()
    }
}
