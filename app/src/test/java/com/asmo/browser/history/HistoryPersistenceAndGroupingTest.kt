package com.asmo.browser.history

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPersistenceAndGroupingTest {
    @Test
    fun `private mode visits and blank urls are excluded from history`() {
        val initial = emptyList<HistoryEntry>()
        val afterPrivate = HistoryPersistenceLogic.recordVisit(
            existing = initial,
            url = "https://example.com/secret",
            title = "Secret",
            isPrivate = true,
            nowMs = 10_000L,
        )
        assertTrue(afterPrivate.isEmpty())

        val afterBlank = HistoryPersistenceLogic.recordVisit(
            existing = initial,
            url = "about:blank",
            title = "Blank",
            isPrivate = false,
            nowMs = 10_000L,
        )
        assertTrue(afterBlank.isEmpty())
    }

    @Test
    fun `consecutive visits to same url within 30 minutes deduplicate and update title`() {
        val step1 = HistoryPersistenceLogic.recordVisit(
            existing = emptyList(),
            url = "https://www.reddit.com/r/kotlin",
            title = "reddit.com",
            isPrivate = false,
            nowMs = 1_000_000L,
            idProvider = { "h1" },
        )
        assertEquals(1, step1.size)
        assertEquals("reddit.com", step1.first().title)

        val step2 = HistoryPersistenceLogic.recordVisit(
            existing = step1,
            url = "https://www.reddit.com/r/kotlin",
            title = "Kotlin on Reddit",
            isPrivate = false,
            nowMs = 1_120_000L,
            idProvider = { "h2" },
        )
        assertEquals(1, step2.size)
        assertEquals("h1", step2.first().id)
        assertEquals("Kotlin on Reddit", step2.first().title)
        assertEquals(1_120_000L, step2.first().visitedAtMs)

        // After 30 minutes it creates a distinct chronological entry at the top
        val step3 = HistoryPersistenceLogic.recordVisit(
            existing = step2,
            url = "https://www.reddit.com/r/kotlin",
            title = "Kotlin on Reddit",
            isPrivate = false,
            nowMs = 1_120_000L + 31L * 60L * 1000L,
            idProvider = { "h3" },
        )
        assertEquals(2, step3.size)
        assertEquals("h3", step3.first().id)
    }

    @Test
    fun `pure json serialization round trip preserves quotes and unicode`() {
        val entries = listOf(
            HistoryEntry(
                id = "id1",
                title = "Quote \"Test\" & Backslash \\ Story",
                url = "https://news.ycombinator.com/item?id=1",
                domain = "news.ycombinator.com",
                visitedAtMs = 1_765_000_123L,
            ),
        )
        val encoded = HistoryPersistenceLogic.serialize(entries)
        val decoded = HistoryPersistenceLogic.deserialize(encoded)
        assertEquals(1, decoded.size)
        assertEquals(entries.first(), decoded.first())
    }

    @Test
    fun `chronological grouping buckets into today, yesterday, this week, and older`() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = baseCal.timeInMillis
        val yesterdayMs = nowMs - 24L * 60L * 60L * 1000L
        val fourDaysAgoMs = nowMs - 4L * 24L * 60L * 60L * 1000L
        val twentyDaysAgoMs = nowMs - 20L * 24L * 60L * 60L * 1000L

        val entries = listOf(
            HistoryEntry("1", "Today", "https://a.com", "a.com", nowMs),
            HistoryEntry("2", "Yesterday", "https://b.com", "b.com", yesterdayMs),
            HistoryEntry("3", "Earlier Week", "https://c.com", "c.com", fourDaysAgoMs),
            HistoryEntry("4", "Archive", "https://d.com", "d.com", twentyDaysAgoMs),
        )
        val grouped = HistoryGrouping.groupEntries(entries, nowMs = nowMs)
        assertEquals(4, grouped.size)
        assertEquals(HistoryTimeGroup.TODAY, grouped[0].first)
        assertEquals(HistoryTimeGroup.YESTERDAY, grouped[1].first)
        assertEquals(HistoryTimeGroup.THIS_WEEK, grouped[2].first)
        assertEquals(HistoryTimeGroup.OLDER, grouped[3].first)
    }
}
