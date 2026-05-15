package com.focusflow.app.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getTodayString(): String = fmt.format(Date())

    fun getDateString(ts: Long): String = fmt.format(Date(ts))

    fun getDaysAgoString(n: Int): String {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -n) }
        return fmt.format(c.time)
    }

    fun getLast7Days(): List<String>  = (6 downTo 0).map { getDaysAgoString(it) }
    fun getLast30Days(): List<String> = (29 downTo 0).map { getDaysAgoString(it) }

    fun formatDurationHuman(ms: Long): String {
        val h = ms / 3_600_000
        val m = (ms % 3_600_000) / 60_000
        return when {
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m}m"
            else  -> "${ms / 1000}s"
        }
    }

    fun formatTimer(ms: Long): String {
        val m = ms / 60_000
        val s = (ms % 60_000) / 1000
        return "%02d:%02d".format(m, s)
    }

    fun getCurrentWeek(): Int = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)

    fun getDayLabel(dateStr: String): String {
        return try {
            val date = fmt.parse(dateStr) ?: return dateStr
            val cal = Calendar.getInstance().apply { time = date }
            listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat")[cal.get(Calendar.DAY_OF_WEEK) - 1]
        } catch (e: Exception) { dateStr }
    }
}
