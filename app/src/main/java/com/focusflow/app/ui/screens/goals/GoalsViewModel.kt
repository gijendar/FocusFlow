package com.focusflow.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.local.dao.FocusSessionDao
import com.focusflow.app.data.local.dao.GoalDao
import com.focusflow.app.data.local.dao.UsageStatsDao
import com.focusflow.app.data.local.entity.GoalEntity
import com.focusflow.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoalsState(
    val goals: List<GoalEntity> = emptyList(),
    val showAddSheet: Boolean = false,
    val newTitle: String = "",
    val newType: String = "SCREEN_TIME",
    val newTargetHours: Float = 2f,
    val newTargetSessions: Int = 3
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalDao: GoalDao,
    private val sessionDao: FocusSessionDao,
    private val usageDao: UsageStatsDao
) : ViewModel() {

    private val _s = MutableStateFlow(GoalsState())
    val state: StateFlow<GoalsState> = _s.asStateFlow()
    private val today = DateUtils.getTodayString()

    init {
        viewModelScope.launch {
            goalDao.active().collect { goals ->
                // Sync progress for each goal
                val updated = goals.map { g ->
                    val cur = when (g.type) {
                        "SCREEN_TIME"     -> usageDao.totalScreenMs(today).first() ?: 0L
                        "FOCUS_SESSIONS"  -> (sessionDao.completedCount(today).first()).toLong()
                        "FOCUS_TIME"      -> sessionDao.totalFocusMs(today).first() ?: 0L
                        else -> g.currentValue
                    }
                    if (cur != g.currentValue) goalDao.updateProgress(g.id, cur)
                    g.copy(currentValue = cur)
                }
                _s.update { it.copy(goals = updated) }
            }
        }
    }

    fun showAdd()  { _s.update { it.copy(showAddSheet = true) } }
    fun hideAdd()  { _s.update { it.copy(showAddSheet = false, newTitle = "", newType = "SCREEN_TIME") } }
    fun setTitle(v: String)  { _s.update { it.copy(newTitle = v) } }
    fun setType(v: String)   { _s.update { it.copy(newType = v) } }
    fun setTargetHours(v: Float)    { _s.update { it.copy(newTargetHours = v) } }
    fun setTargetSessions(v: Int)   { _s.update { it.copy(newTargetSessions = v) } }

    fun addGoal() {
        val s = _s.value
        viewModelScope.launch {
            val (target, unit) = when (s.newType) {
                "FOCUS_SESSIONS" -> s.newTargetSessions.toLong() to "COUNT"
                else             -> (s.newTargetHours * 3_600_000).toLong() to "MS"
            }
            goalDao.insert(GoalEntity(
                type        = s.newType,
                title       = s.newTitle.ifBlank { defaultTitle(s.newType) },
                targetValue = target,
                unit        = unit,
                createdAt   = System.currentTimeMillis()
            ))
            hideAdd()
        }
    }

    fun deleteGoal(g: GoalEntity) { viewModelScope.launch { goalDao.delete(g) } }

    private fun defaultTitle(type: String) = when (type) {
        "SCREEN_TIME"    -> "Limit screen time"
        "FOCUS_SESSIONS" -> "Complete focus sessions"
        "FOCUS_TIME"     -> "Accumulate focus time"
        else             -> "New goal"
    }
}
