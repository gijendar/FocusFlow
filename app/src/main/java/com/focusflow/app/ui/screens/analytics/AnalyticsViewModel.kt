package com.focusflow.app.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.local.dao.FocusSessionDao
import com.focusflow.app.data.local.dao.UsageStatsDao
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.data.local.entity.AppUsageEntity
import com.focusflow.app.data.local.entity.UserProfileEntity
import com.focusflow.app.data.repository.UsageStatsRepository
import com.focusflow.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalyticsState(
    val profile: UserProfileEntity? = null,
    val weeklyScreenMs: List<Pair<String, Long>> = emptyList(),
    val weeklyFocusMs: List<Pair<String, Long>> = emptyList(),
    val topApps: List<AppUsageEntity> = emptyList(),
    val distractingApps: List<AppUsageEntity> = emptyList(),
    val todayScreenMs: Long = 0,
    val todayFocusMs: Long = 0,
    val totalFocusMin: Long = 0,
    val totalSessions: Int = 0,
    val insight: String = "",
    val loading: Boolean = true
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val profileDao: UserProfileDao,
    private val usageDao: UsageStatsDao,
    private val sessionDao: FocusSessionDao,
    private val usageRepo: UsageStatsRepository
) : ViewModel() {

    private val _s = MutableStateFlow(AnalyticsState())
    val state: StateFlow<AnalyticsState> = _s.asStateFlow()

    private val today = DateUtils.getTodayString()
    private val last7 = DateUtils.getLast7Days()

    init { load() }

    private fun load() {
        viewModelScope.launch {
            runCatching { usageRepo.syncToday() }

            combine(
                profileDao.observe(),
                usageDao.totalScreenMs(today),
                sessionDao.totalFocusMs(today),
                usageDao.topApps(today, 8),
                usageDao.distractingApps(today)
            ) { prof, screen, focus, top, dist ->
                val tFocusMin = prof?.totalFocusMinutes ?: 0
                val tSessions = prof?.totalSessionsCompleted ?: 0
                AnalyticsState(
                    profile = prof,
                    topApps = top,
                    distractingApps = dist,
                    todayScreenMs = screen ?: 0,
                    todayFocusMs = focus ?: 0,
                    totalFocusMin = tFocusMin,
                    totalSessions = tSessions,
                    insight = buildInsight(screen ?: 0, focus ?: 0, dist),
                    loading = false
                )
            }.collect { base ->
                // Overlay weekly data
                _s.value = base
            }
        }

        // Weekly screen time
        viewModelScope.launch {
            usageDao.dailyTotals(last7.first(), last7.last()).collect { totals ->
                val map = totals.associateBy { it.date }
                val pairs = last7.map { d -> DateUtils.getDayLabel(d) to (map[d]?.totalTimeMs ?: 0L) }
                _s.update { it.copy(weeklyScreenMs = pairs) }
            }
        }

        // Weekly focus time (from sessions)
        viewModelScope.launch {
            sessionDao.forRange(last7.first(), last7.last()).collect { sessions ->
                val map = sessions.filter { it.status == "COMPLETED" }.groupBy { it.date }
                    .mapValues { (_, v) -> v.sumOf { it.actualDurationMs } }
                val pairs = last7.map { d -> DateUtils.getDayLabel(d) to (map[d] ?: 0L) }
                _s.update { it.copy(weeklyFocusMs = pairs) }
            }
        }
    }

    private fun buildInsight(screenMs: Long, focusMs: Long, distracting: List<AppUsageEntity>): String {
        val screenH = screenMs / 3_600_000f
        val focusH  = focusMs  / 3_600_000f
        return when {
            screenH > 5  -> "⚠️ High screen time detected. Try scheduling focus blocks after meals."
            focusH > 2   -> "🌟 Excellent focus today! You're building strong habits."
            distracting.isNotEmpty() -> "📱 ${distracting.first().appName} is your top distraction today. Consider blocking it."
            focusMs == 0L -> "🎯 No focus sessions yet. Even 25 minutes makes a huge difference."
            else -> "✅ Good balance today. Keep the momentum going!"
        }
    }
}
