package com.focusflow.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────
// User Profile (single-row local identity)
// ─────────────────────────────────────────────
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Focus Hero",
    val avatarIndex: Int = 0,
    val coins: Int = 0,
    val totalXp: Int = 0,
    val level: Int = 1,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStreakDate: String = "",
    val totalFocusMinutes: Long = 0,
    val totalSessionsCompleted: Int = 0,
    val productivityScore: Int = 0,
    val totalDistractionsBlocked: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// Focus Session
// ─────────────────────────────────────────────
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long? = null,
    val plannedDurationMs: Long,
    val actualDurationMs: Long = 0,
    val sessionType: String,        // POMODORO | DEEP_WORK | FLOW | CUSTOM
    val status: String,             // ACTIVE | COMPLETED | ABANDONED
    val coinsEarned: Int = 0,
    val xpEarned: Int = 0,
    val isBlocking: Boolean = false,
    val blockedApps: String = "[]",
    val date: String,
    val weekNumber: Int,
    val breaksTaken: Int = 0
)

// ─────────────────────────────────────────────
// App Usage
// ─────────────────────────────────────────────
@Entity(
    tableName = "app_usage",
    indices = [androidx.room.Index(value = ["packageName", "date"], unique = true)]
)
data class AppUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val date: String,
    val totalTimeMs: Long,
    val launchCount: Int,
    val category: String,
    val isDistraction: Boolean = false,
    val lastUsed: Long
)

// ─────────────────────────────────────────────
// Goal
// ─────────────────────────────────────────────
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,               // SCREEN_TIME | FOCUS_SESSIONS | APP_LIMIT | BEDTIME
    val title: String,
    val description: String = "",
    val targetValue: Long,
    val currentValue: Long = 0,
    val unit: String = "MS",        // MS | COUNT
    val packageName: String = "",
    val isActive: Boolean = true,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val repeatType: String = "DAILY"
)

// ─────────────────────────────────────────────
// Reward / Achievement
// ─────────────────────────────────────────────
@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,               // ACHIEVEMENT | SESSION_COMPLETE | STREAK | DAILY_BONUS
    val title: String,
    val description: String,
    val emoji: String = "🏆",
    val coinsEarned: Int = 0,
    val xpEarned: Int = 0,
    val unlockedAt: Long = System.currentTimeMillis(),
    val rarity: String = "COMMON"   // COMMON | RARE | EPIC | LEGENDARY
)

// ─────────────────────────────────────────────
// Blocked App config
// ─────────────────────────────────────────────
@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isActive: Boolean = true,
    val addedAt: Long = System.currentTimeMillis()
)
