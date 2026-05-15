package com.focusflow.app.data.repository

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import com.focusflow.app.data.local.dao.UsageStatsDao
import com.focusflow.app.data.local.entity.AppUsageEntity
import com.focusflow.app.utils.DateUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageStatsRepository @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val usm: UsageStatsManager,
    private val dao: UsageStatsDao
) {
    fun dailyFlow(date: String): Flow<List<AppUsageEntity>> = dao.forDate(date)
    fun totalScreenMsFlow(date: String): Flow<Long?> = dao.totalScreenMs(date)
    fun topAppsFlow(date: String, n: Int = 5): Flow<List<AppUsageEntity>> = dao.topApps(date, n)
    fun weeklyTotals(start: String, end: String) = dao.dailyTotals(start, end)

    suspend fun syncToday() = withContext(Dispatchers.IO) {
        val today = DateUtils.getTodayString()
        val cal   = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
        }
        val startMs = cal.timeInMillis
        val endMs   = System.currentTimeMillis()

        val usageMap   = mutableMapOf<String, Long>()
        val launchMap  = mutableMapOf<String, Int>()
        val lastUsedMap= mutableMapOf<String, Long>()
        val foreMap    = mutableMapOf<String, Long>()

        try {
            val events = usm.queryEvents(startMs, endMs)
            val ev     = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val pkg = ev.packageName ?: continue
                when (ev.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        foreMap[pkg]    = ev.timeStamp
                        launchMap[pkg]  = (launchMap[pkg] ?: 0) + 1
                        lastUsedMap[pkg]= ev.timeStamp
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        foreMap.remove(pkg)?.let { usageMap[pkg] = (usageMap[pkg] ?: 0) + (ev.timeStamp - it) }
                    }
                }
            }
            foreMap.forEach { (pkg, t) -> usageMap[pkg] = (usageMap[pkg] ?: 0) + (endMs - t) }
        } catch (_: Exception) { return@withContext }

        val pm = ctx.packageManager
        val entities = usageMap.mapNotNull { (pkg, ms) ->
            if (ms < 2000) return@mapNotNull null
            val name = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (_: PackageManager.NameNotFoundException) { pkg }
            AppUsageEntity(
                packageName  = pkg,
                appName      = name,
                date         = today,
                totalTimeMs  = ms,
                launchCount  = launchMap[pkg] ?: 0,
                category     = categorize(pkg),
                isDistraction= isDistraction(pkg),
                lastUsed     = lastUsedMap[pkg] ?: endMs
            )
        }
        dao.upsertAll(entities)
    }

    private fun categorize(pkg: String) = when {
        pkg.containsAny("instagram","facebook","tiktok","twitter","snapchat","reddit","linkedin","pinterest","tumblr") -> "SOCIAL"
        pkg.containsAny("youtube","netflix","spotify","twitch","disney","prime","hulu","tubi") -> "ENTERTAINMENT"
        pkg.containsAny("gmail","slack","notion","docs.google","sheets","office","outlook","teams","zoom","meet") -> "PRODUCTIVITY"
        pkg.containsAny("chrome","firefox","brave","opera","browser","edge") -> "BROWSER"
        pkg.containsAny("game","candy","clash","angry","minecraft","pubg","fortnite","roblox") -> "GAMING"
        else -> "OTHER"
    }

    private fun isDistraction(pkg: String) = pkg.containsAny(
        "instagram","facebook","tiktok","twitter","snapchat","reddit",
        "youtube","twitch","pinterest","tumblr","discord","telegram","whatsapp"
    )

    private fun String.containsAny(vararg parts: String) = parts.any { this.contains(it, ignoreCase = true) }
}
