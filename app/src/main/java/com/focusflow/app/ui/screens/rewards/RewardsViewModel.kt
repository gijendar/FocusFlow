package com.focusflow.app.ui.screens.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.local.dao.RewardDao
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.data.local.entity.RewardEntity
import com.focusflow.app.data.local.entity.UserProfileEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RewardsState(
    val profile: UserProfileEntity? = null,
    val rewards: List<RewardEntity> = emptyList(),
    val achievements: List<Achievement> = emptyList()
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val isUnlocked: Boolean,
    val rarity: String = "COMMON"
)

@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val profileDao: UserProfileDao,
    private val rewardDao: RewardDao
) : ViewModel() {

    private val _s = MutableStateFlow(RewardsState())
    val state: StateFlow<RewardsState> = _s.asStateFlow()

    init {
        viewModelScope.launch {
            combine(profileDao.observe(), rewardDao.all()) { prof, rewards ->
                val achievements = buildAchievements(prof)
                RewardsState(profile = prof, rewards = rewards, achievements = achievements)
            }.collect { _s.value = it }
        }
    }

    private fun buildAchievements(p: UserProfileEntity?): List<Achievement> {
        if (p == null) return emptyList()
        return listOf(
            Achievement("first_session","First Session","Complete your very first focus session","🎯", p.totalSessionsCompleted >= 1),
            Achievement("sessions_5","Consistent","Complete 5 focus sessions","⭐", p.totalSessionsCompleted >= 5),
            Achievement("sessions_25","Dedicated","Complete 25 focus sessions","🌟", p.totalSessionsCompleted >= 25, "RARE"),
            Achievement("sessions_100","Master","Complete 100 focus sessions","👑", p.totalSessionsCompleted >= 100, "EPIC"),
            Achievement("streak_3","On a Roll","Maintain a 3-day streak","🔥", p.currentStreak >= 3),
            Achievement("streak_7","Week Warrior","Maintain a 7-day streak","⚡", p.currentStreak >= 7, "RARE"),
            Achievement("streak_30","Iron Will","Maintain a 30-day streak","💎", p.longestStreak >= 30, "LEGENDARY"),
            Achievement("focus_60","Hour of Power","Accumulate 60 minutes of focus","⏱", p.totalFocusMinutes >= 60),
            Achievement("focus_600","Deep Worker","Accumulate 10 hours of focus","🧠", p.totalFocusMinutes >= 600, "RARE"),
            Achievement("focus_3000","Flow Master","Accumulate 50 hours of focus","🌊", p.totalFocusMinutes >= 3000, "EPIC"),
            Achievement("coins_100","Coin Collector","Earn 100 coins","🪙", p.coins >= 100),
            Achievement("coins_1000","Treasure Chest","Earn 1,000 coins","💰", p.coins >= 1000, "RARE"),
            Achievement("block_10","Resistance","Block 10 distraction attempts","🛡️", p.totalDistractionsBlocked >= 10),
            Achievement("block_100","Fortress","Block 100 distraction attempts","🏰", p.totalDistractionsBlocked >= 100, "EPIC"),
            Achievement("level_5","Rising Star","Reach Level 5","🌠", p.level >= 5),
            Achievement("level_10","Elite","Reach Level 10","🏆", p.level >= 10, "LEGENDARY")
        )
    }
}
