package com.focusflow.app.ui.screens.focus

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.data.local.dao.BlockedAppDao
import com.focusflow.app.data.local.dao.FocusSessionDao
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.data.local.entity.BlockedAppEntity
import com.focusflow.app.data.local.entity.FocusSessionEntity
import com.focusflow.app.services.FocusForegroundService
import com.focusflow.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class SessionMode(val ms: Long, val label: String, val emoji: String) {
    POMODORO(25 * 60_000L, "Pomodoro", "🍅"),
    DEEP_WORK(50 * 60_000L, "Deep Work", "🧠"),
    FLOW(90 * 60_000L, "Flow State", "⚡"),
    CUSTOM(0L, "Custom", "✏️")
}

data class FocusState(
    val mode: SessionMode = SessionMode.POMODORO,
    val customMs: Long = 25 * 60_000L,
    val isBlocking: Boolean = true,
    val blockedApps: List<BlockedAppEntity> = emptyList(),
    val timerState: FocusForegroundService.TimerState = FocusForegroundService.TimerState.Idle,
    val sessionsToday: Int = 0,
    val focusMsToday: Long = 0,
    val coinsToday: Int = 0,
    val showDone: Boolean = false,
    val recentSessions: List<FocusSessionEntity> = emptyList()
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val sessionDao: FocusSessionDao,
    private val blockedAppDao: BlockedAppDao,
    private val userProfileDao: UserProfileDao,
    private val prefs: UserPreferencesDataStore
) : ViewModel() {

    private val _s = MutableStateFlow(FocusState())
    val state: StateFlow<FocusState> = _s.asStateFlow()
    private val today = DateUtils.getTodayString()

    init {
        viewModelScope.launch {
            FocusForegroundService.state.collect { ts ->
                _s.update { it.copy(timerState = ts, showDone = ts is FocusForegroundService.TimerState.Done) }
            }
        }
        viewModelScope.launch {
            combine(
                sessionDao.completedCount(today),
                sessionDao.totalFocusMs(today),
                sessionDao.totalCoins(today),
                blockedAppDao.all(),
                sessionDao.recent(10)
            ) { count, fMs, coins, blocked, recent ->
                _s.update { it.copy(sessionsToday = count, focusMsToday = fMs ?: 0, coinsToday = coins ?: 0, blockedApps = blocked, recentSessions = recent) }
            }.collect()
        }
    }

    fun selectMode(m: SessionMode)    { _s.update { it.copy(mode = m) } }
    fun setCustomMs(ms: Long)         { _s.update { it.copy(customMs = ms) } }
    fun toggleBlocking()              { _s.update { it.copy(isBlocking = !it.isBlocking) } }
    fun dismissDone()                 { _s.update { it.copy(showDone = false) } }

    fun start() {
        viewModelScope.launch {
            val durMs = if (_s.value.mode == SessionMode.CUSTOM) _s.value.customMs else _s.value.mode.ms
            val id = sessionDao.insert(FocusSessionEntity(
                startTime = System.currentTimeMillis(),
                plannedDurationMs = durMs,
                sessionType = _s.value.mode.name,
                status = "ACTIVE",
                isBlocking = _s.value.isBlocking,
                date = today,
                weekNumber = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)
            ))
            ctx.startForegroundService(Intent(ctx, FocusForegroundService::class.java).apply {
                action = FocusForegroundService.A_START
                putExtra(FocusForegroundService.EX_SID, id)
                putExtra(FocusForegroundService.EX_DUR, durMs)
            })
        }
    }

    fun pause()  { ctx.startService(Intent(ctx, FocusForegroundService::class.java).apply { action = FocusForegroundService.A_PAUSE }) }
    fun resume() { ctx.startService(Intent(ctx, FocusForegroundService::class.java).apply { action = FocusForegroundService.A_RESUME }) }
    fun stop()   { ctx.startService(Intent(ctx, FocusForegroundService::class.java).apply { action = FocusForegroundService.A_STOP }) }
}
