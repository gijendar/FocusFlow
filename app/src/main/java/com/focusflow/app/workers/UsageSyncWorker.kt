package com.focusflow.app.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.focusflow.app.data.repository.UsageStatsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class UsageSyncWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val repo: UsageStatsRepository
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = try {
        repo.syncToday(); Result.success()
    } catch (_: Exception) {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }

    companion object {
        const val NAME = "usage_sync"
        fun request() = PeriodicWorkRequestBuilder<UsageSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .build()
    }
}
