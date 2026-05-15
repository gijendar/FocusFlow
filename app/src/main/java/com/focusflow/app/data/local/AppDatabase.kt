package com.focusflow.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.focusflow.app.data.local.dao.*
import com.focusflow.app.data.local.entity.*

@Database(
    entities = [
        UserProfileEntity::class,
        FocusSessionEntity::class,
        AppUsageEntity::class,
        GoalEntity::class,
        RewardEntity::class,
        BlockedAppEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun usageStatsDao(): UsageStatsDao
    abstract fun goalDao(): GoalDao
    abstract fun rewardDao(): RewardDao
    abstract fun blockedAppDao(): BlockedAppDao

    companion object { const val NAME = "focusflow.db" }
}
