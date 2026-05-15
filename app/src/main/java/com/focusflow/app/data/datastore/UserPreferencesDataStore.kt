package com.focusflow.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "prefs")

data class UserPreferences(
    val isOnboardingComplete: Boolean  = false,
    val isDarkMode: Boolean            = true,
    val focusDurationMs: Long          = 25 * 60_000L,
    val breakDurationMs: Long          = 5  * 60_000L,
    val screenTimeGoalMs: Long         = 2  * 3_600_000L,
    val focusGoalMs: Long              = 2  * 3_600_000L,
    val notificationsEnabled: Boolean  = true,
    val soundEnabled: Boolean          = true,
    val hapticEnabled: Boolean         = true,
    val strictModeEnabled: Boolean     = false,
    val reminderHour: Int              = 9,
    val lastStreakCheck: String        = ""
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val ctx: Context
) {
    private val ds = ctx.dataStore

    private object K {
        val ONBOARDING   = booleanPreferencesKey("onboarding")
        val DARK_MODE    = booleanPreferencesKey("dark_mode")
        val FOCUS_DUR    = longPreferencesKey("focus_dur")
        val BREAK_DUR    = longPreferencesKey("break_dur")
        val SCREEN_GOAL  = longPreferencesKey("screen_goal")
        val FOCUS_GOAL   = longPreferencesKey("focus_goal")
        val NOTIFS       = booleanPreferencesKey("notifs")
        val SOUND        = booleanPreferencesKey("sound")
        val HAPTIC       = booleanPreferencesKey("haptic")
        val STRICT       = booleanPreferencesKey("strict")
        val REM_HOUR     = intPreferencesKey("rem_hour")
        val STREAK_CHECK = stringPreferencesKey("streak_check")
    }

    val flow: Flow<UserPreferences> = ds.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            UserPreferences(
                isOnboardingComplete = p[K.ONBOARDING]  ?: false,
                isDarkMode           = p[K.DARK_MODE]   ?: true,
                focusDurationMs      = p[K.FOCUS_DUR]   ?: (25 * 60_000L),
                breakDurationMs      = p[K.BREAK_DUR]   ?: (5  * 60_000L),
                screenTimeGoalMs     = p[K.SCREEN_GOAL] ?: (2  * 3_600_000L),
                focusGoalMs          = p[K.FOCUS_GOAL]  ?: (2  * 3_600_000L),
                notificationsEnabled = p[K.NOTIFS]      ?: true,
                soundEnabled         = p[K.SOUND]       ?: true,
                hapticEnabled        = p[K.HAPTIC]      ?: true,
                strictModeEnabled    = p[K.STRICT]      ?: false,
                reminderHour         = p[K.REM_HOUR]    ?: 9,
                lastStreakCheck      = p[K.STREAK_CHECK] ?: ""
            )
        }

    suspend fun setOnboardingDone()             = ds.edit { it[K.ONBOARDING]  = true }
    suspend fun setDarkMode(v: Boolean)         = ds.edit { it[K.DARK_MODE]   = v }
    suspend fun setFocusDuration(ms: Long)      = ds.edit { it[K.FOCUS_DUR]   = ms }
    suspend fun setBreakDuration(ms: Long)      = ds.edit { it[K.BREAK_DUR]   = ms }
    suspend fun setScreenTimeGoal(ms: Long)     = ds.edit { it[K.SCREEN_GOAL] = ms }
    suspend fun setFocusGoal(ms: Long)          = ds.edit { it[K.FOCUS_GOAL]  = ms }
    suspend fun setNotifications(v: Boolean)    = ds.edit { it[K.NOTIFS]      = v }
    suspend fun setSound(v: Boolean)            = ds.edit { it[K.SOUND]       = v }
    suspend fun setHaptic(v: Boolean)           = ds.edit { it[K.HAPTIC]      = v }
    suspend fun setStrictMode(v: Boolean)       = ds.edit { it[K.STRICT]      = v }
    suspend fun setReminderHour(h: Int)         = ds.edit { it[K.REM_HOUR]    = h }
    suspend fun setLastStreakCheck(d: String)   = ds.edit { it[K.STREAK_CHECK]= d }
    suspend fun resetAll()                      = ds.edit { it.clear() }
}
