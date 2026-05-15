package com.focusflow.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.data.local.entity.UserProfileEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val profile: UserProfileEntity? = null,
    val isDarkMode: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val strictMode: Boolean = false,
    val focusDurationMin: Int = 25,
    val breakDurationMin: Int = 5,
    val screenGoalHours: Float = 2f,
    val focusGoalHours: Float = 2f,
    val reminderHour: Int = 9,
    val showResetDialog: Boolean = false,
    val showNameDialog: Boolean = false,
    val newName: String = ""
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPreferencesDataStore,
    private val profileDao: UserProfileDao
) : ViewModel() {

    private val _s = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _s.asStateFlow()

    init {
        viewModelScope.launch {
            combine(prefs.flow, profileDao.observe()) { p, prof ->
                SettingsState(
                    profile = prof,
                    isDarkMode = p.isDarkMode,
                    notificationsEnabled = p.notificationsEnabled,
                    soundEnabled = p.soundEnabled,
                    hapticEnabled = p.hapticEnabled,
                    strictMode = p.strictModeEnabled,
                    focusDurationMin = (p.focusDurationMs / 60_000).toInt(),
                    breakDurationMin = (p.breakDurationMs / 60_000).toInt(),
                    screenGoalHours = p.screenTimeGoalMs / 3_600_000f,
                    focusGoalHours = p.focusGoalMs / 3_600_000f,
                    reminderHour = p.reminderHour
                )
            }.collect { _s.value = it }
        }
    }

    fun setDarkMode(v: Boolean)      { viewModelScope.launch { prefs.setDarkMode(v) } }
    fun setNotifications(v: Boolean) { viewModelScope.launch { prefs.setNotifications(v) } }
    fun setSound(v: Boolean)         { viewModelScope.launch { prefs.setSound(v) } }
    fun setHaptic(v: Boolean)        { viewModelScope.launch { prefs.setHaptic(v) } }
    fun setStrictMode(v: Boolean)    { viewModelScope.launch { prefs.setStrictMode(v) } }
    fun setFocusDuration(min: Int)   { viewModelScope.launch { prefs.setFocusDuration(min * 60_000L) } }
    fun setBreakDuration(min: Int)   { viewModelScope.launch { prefs.setBreakDuration(min * 60_000L) } }
    fun setScreenGoal(h: Float)      { viewModelScope.launch { prefs.setScreenTimeGoal((h * 3_600_000).toLong()) } }
    fun setFocusGoal(h: Float)       { viewModelScope.launch { prefs.setFocusGoal((h * 3_600_000).toLong()) } }
    fun setReminderHour(h: Int)      { viewModelScope.launch { prefs.setReminderHour(h) } }

    fun showReset()  { _s.update { it.copy(showResetDialog = true) } }
    fun hideReset()  { _s.update { it.copy(showResetDialog = false) } }

    fun showNameEdit()           { _s.update { it.copy(showNameDialog = true, newName = it.profile?.displayName ?: "") } }
    fun hideNameEdit()           { _s.update { it.copy(showNameDialog = false) } }
    fun setNewName(v: String)    { _s.update { it.copy(newName = v) } }
    fun saveName() {
        viewModelScope.launch {
            profileDao.updateName(_s.value.newName.ifBlank { "Focus Hero" })
            hideNameEdit()
        }
    }

    fun setAvatar(i: Int) { viewModelScope.launch { profileDao.updateAvatar(i) } }

    fun resetAllData() {
        viewModelScope.launch {
            prefs.resetAll()
            profileDao.upsert(UserProfileEntity(id = 1))
            _s.update { it.copy(showResetDialog = false) }
        }
    }
}
