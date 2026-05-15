package com.focusflow.app.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.data.local.dao.*
import com.focusflow.app.data.local.entity.*
import com.focusflow.app.data.repository.UsageStatsRepository
import com.focusflow.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardState(
    val loading: Boolean = true,
    val profile: UserProfileEntity? = null,
    val screenMs: Long = 0,
    val screenGoalMs: Long = 7_200_000,
    val focusMs: Long = 0,
    val focusGoalMs: Long = 7_200_000,
    val sessionsToday: Int = 0,
    val topApps: List<AppUsageEntity> = emptyList(),
    val score: Int = 0,
    val message: String = "",
    val activeSession: FocusSessionEntity? = null,
    val weeklyData: List<Pair<String, Long>> = emptyList()
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val prefs: UserPreferencesDataStore,
    private val profileDao: UserProfileDao,
    private val sessionDao: FocusSessionDao,
    private val usageDao: UsageStatsDao,
    private val usageRepo: UsageStatsRepository
) : ViewModel() {

    private val _s = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _s.asStateFlow()
    private val today = DateUtils.getTodayString()

    init { observe(); syncUsage() }

    private fun observe() {
        viewModelScope.launch {
            combine(
                listOf(
                    prefs.flow,
                    profileDao.observe(),
                    usageDao.totalScreenMs(today),
                    sessionDao.totalFocusMs(today),
                    sessionDao.completedCount(today),
                    usageDao.topApps(today, 6)
                )
            ) { arr ->
                @Suppress("UNCHECKED_CAST")
                val p     = arr[0] as com.focusflow.app.data.datastore.UserPreferences
                val prof  = arr[1] as? com.focusflow.app.data.local.entity.UserProfileEntity
                val screen= arr[2] as? Long
                val focus = arr[3] as? Long
                val count = arr[4] as Int
                @Suppress("UNCHECKED_CAST")
                val apps  = arr[5] as List<com.focusflow.app.data.local.entity.AppUsageEntity>
                val sc = score(screen ?: 0, p.screenTimeGoalMs, focus ?: 0, p.focusGoalMs)
                DashboardState(
                    loading = false,
                    profile = prof,
                    screenMs = screen ?: 0,
                    screenGoalMs = p.screenTimeGoalMs,
                    focusMs = focus ?: 0,
                    focusGoalMs = p.focusGoalMs,
                    sessionsToday = count,
                    topApps = apps,
                    score = sc,
                    message = msg(count)
                )
            }.collect { base ->
                val active = sessionDao.getActive()
                _s.value = base.copy(activeSession = active)
            }
        }
        viewModelScope.launch {
            val last7 = DateUtils.getLast7Days()
            usageDao.dailyTotals(last7.first(), last7.last()).collect { totals ->
                val map = totals.associateBy { it.date }
                val pairs = last7.map { d -> DateUtils.getDayLabel(d) to (map[d]?.totalTimeMs ?: 0L) }
                _s.update { it.copy(weeklyData = pairs) }
            }
        }
    }

    fun refresh() { syncUsage() }

    private fun syncUsage() {
        viewModelScope.launch { runCatching { usageRepo.syncToday() } }
    }

    private fun score(sMs: Long, sGoal: Long, fMs: Long, fGoal: Long): Int {
        val s1 = if (sGoal > 0) (1f - sMs.toFloat() / sGoal).coerceIn(0f, 1f) * 50 else 50f
        val s2 = if (fGoal > 0) (fMs.toFloat() / fGoal).coerceIn(0f, 1f) * 50 else 0f
        return (s1 + s2).toInt()
    }

    private fun msg(n: Int) = when {
        n == 0 -> "Start your first focus session! 🚀"
        n == 1 -> "Great start — keep going! ⚡"
        n in 2..3 -> "On fire! $n sessions done 🔥"
        n in 4..5 -> "Incredible focus today! 💪"
        else -> "Legendary: $n sessions! 🏆"
    }
}
