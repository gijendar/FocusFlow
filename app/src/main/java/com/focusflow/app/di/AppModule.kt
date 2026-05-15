package com.focusflow.app.di

import android.app.NotificationManager
import android.app.usage.UsageStatsManager
import android.content.Context
import androidx.room.Room
import com.focusflow.app.data.local.AppDatabase
import com.focusflow.app.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, AppDatabase.NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideUserProfileDao(db: AppDatabase): UserProfileDao   = db.userProfileDao()
    @Provides fun provideFocusSessionDao(db: AppDatabase): FocusSessionDao = db.focusSessionDao()
    @Provides fun provideUsageStatsDao(db: AppDatabase): UsageStatsDao     = db.usageStatsDao()
    @Provides fun provideGoalDao(db: AppDatabase): GoalDao                 = db.goalDao()
    @Provides fun provideRewardDao(db: AppDatabase): RewardDao             = db.rewardDao()
    @Provides fun provideBlockedAppDao(db: AppDatabase): BlockedAppDao     = db.blockedAppDao()

    @Provides @Singleton
    fun provideUsageStatsManager(@ApplicationContext ctx: Context): UsageStatsManager =
        ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    @Provides @Singleton
    fun provideNotificationManager(@ApplicationContext ctx: Context): NotificationManager =
        ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
