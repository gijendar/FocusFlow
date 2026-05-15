package com.focusflow.app.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.data.local.entity.UserProfileEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingState(
    val page: Int = 0,
    val name: String = "",
    val avatar: Int = 0,
    val goalHours: Int = 2
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: UserPreferencesDataStore,
    private val profileDao: UserProfileDao
) : ViewModel() {

    private val _s = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _s.asStateFlow()

    fun next()              { _s.update { it.copy(page = it.page + 1) } }
    fun setName(v: String)  { _s.update { it.copy(name = v) } }
    fun setAvatar(i: Int)   { _s.update { it.copy(avatar = i) } }
    fun setGoal(h: Int)     { _s.update { it.copy(goalHours = h) } }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            val s = _s.value
            profileDao.upsert(UserProfileEntity(
                id          = 1,
                displayName = s.name.ifBlank { "Focus Hero" },
                avatarIndex = s.avatar
            ))
            prefs.setScreenTimeGoal(s.goalHours * 3_600_000L)
            prefs.setOnboardingDone()
            onDone()
        }
    }
}
