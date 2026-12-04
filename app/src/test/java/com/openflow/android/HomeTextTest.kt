package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HomeTextTest {
    private val zone = ZoneId.of("UTC")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    private val now = at(2026, 12, 4, 15, 30)

    @Test fun justNowUnderAMinute() = assertEquals("Just now", HomeText.whenLabel(now - 30_000, now, zone, false))
    @Test fun minutesAgo() = assertEquals("12 min ago", HomeText.whenLabel(now - 12 * 60_000, now, zone, false))
    @Test fun todayWithTime12h() = assertEquals("Today, 9:05 AM", HomeText.whenLabel(at(2026, 12, 4, 9, 5), now, zone, false))
    @Test fun todayWithTime24h() = assertEquals("Today, 09:05", HomeText.whenLabel(at(2026, 12, 4, 9, 5), now, zone, true))
    @Test fun yesterday() = assertEquals("Yesterday, 11:40 PM", HomeText.whenLabel(at(2026, 12, 3, 23, 40), now, zone, false))
    @Test fun thisYear() = assertEquals("28 Nov", HomeText.whenLabel(at(2026, 11, 28, 10, 0), now, zone, false))
    @Test fun olderYear() = assertEquals("28 Nov 2025", HomeText.whenLabel(at(2025, 11, 28, 10, 0), now, zone, false))
    @Test fun futureClockSkewIsJustNow() = assertEquals("Just now", HomeText.whenLabel(now + 90_000, now, zone, false))

    @Test fun durationWords() {
        assertEquals("under a minute", HomeText.duration(0.4))
        assertEquals("1 minute", HomeText.duration(1.2))
        assertEquals("12 minutes", HomeText.duration(12.4))
        assertEquals("1 hour", HomeText.duration(60.2))
        assertEquals("3 hours 12 minutes", HomeText.duration(192.0))
        assertEquals("2 hours 1 minute", HomeText.duration(121.0))
    }

    @Test fun nothingYet() {
        val parts = HomeText.statsParts(StatsState(), LocalDate.of(2026, 12, 4))
        assertEquals("Nothing dictated yet. Tap any text box, then tap the bubble and speak.", parts.joinToString("") { it.text })
        assertEquals(0, parts.count { it.strong })
    }

    @Test fun sentenceWithNumbersBold() {
        // 12,480 words in 88 minutes: 142 wpm; typing at 40 wpm would take 312 min, so 224 min saved.
        val s = StatsState(words = 12_480, seconds = 88 * 60.0, lastDay = LocalDate.of(2026, 12, 4).toEpochDay(), streak = 5)
        val parts = HomeText.statsParts(s, LocalDate.of(2026, 12, 4))
        assertEquals(
            "You've dictated 12,480 words at 142 words a minute. That's about 3 hours 44 minutes saved over typing. 5 days in a row.",
            parts.joinToString("") { it.text }
        )
        assertEquals(listOf("12,480", "142", "3 hours 44 minutes", "5 days"), parts.filter { it.strong }.map { it.text })
    }

    @Test fun oneWordOneDayNoSavingSkipsSavedSentence() {
        val s = StatsState(words = 1, seconds = 3.0, lastDay = LocalDate.of(2026, 12, 3).toEpochDay(), streak = 1)
        val text = HomeText.statsParts(s, LocalDate.of(2026, 12, 4)).joinToString("") { it.text }
        assertEquals("You've dictated 1 word at 20 words a minute. 1 day in a row.", text)
    }

    @Test fun brokenStreakIsLeftOut() {
        val s = StatsState(words = 300, seconds = 120.0, lastDay = LocalDate.of(2026, 11, 1).toEpochDay(), streak = 9)
        val text = HomeText.statsParts(s, LocalDate.of(2026, 12, 4)).joinToString("") { it.text }
        assertEquals("You've dictated 300 words at 150 words a minute. That's about 5 minutes saved over typing.", text)
    }
}
