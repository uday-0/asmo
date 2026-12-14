package com.asmo.browser.history

import java.util.Calendar
import java.util.TimeZone

enum class HistoryTimeGroup(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    THIS_WEEK("This Week"),
    OLDER("Older"),
}

data class HistoryEntry(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val visitedAtMs: Long,
)

object HistoryGrouping {
    fun classify(
        visitedAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): HistoryTimeGroup {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfToday = cal.timeInMillis
        val startOfYesterday = startOfToday - DAY_MS
        val startOfWeek = startOfToday - (6L * DAY_MS)

        return when {
            visitedAtMs >= startOfToday -> HistoryTimeGroup.TODAY
            visitedAtMs >= startOfYesterday -> HistoryTimeGroup.YESTERDAY
            visitedAtMs >= startOfWeek -> HistoryTimeGroup.THIS_WEEK
            else -> HistoryTimeGroup.OLDER
        }
    }

    fun groupEntries(
        entries: List<HistoryEntry>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<Pair<HistoryTimeGroup, List<HistoryEntry>>> {
        val grouped = entries
            .sortedByDescending { it.visitedAtMs }
            .groupBy { classify(it.visitedAtMs, nowMs, timeZone) }

        return HistoryTimeGroup.entries.mapNotNull { group ->
            val items = grouped[group].orEmpty()
            if (items.isEmpty()) null else group to items
        }
    }

    private const val DAY_MS = 86_400_000L
}
