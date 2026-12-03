package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

class HistoryStatsTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun entry(i: Int) = HistoryEntry(time = 1_000L * i, text = "text $i", app = "com.example", seconds = 2.0)

    @Test fun newestFirstAndKeptBetweenRuns() {
        val f = File(tmp.root, "history.jsonl")
        val h = History(f)
        h.add(entry(1)); h.add(entry(2))
        assertEquals(listOf("text 2", "text 1"), History(f).all().map { it.text })
        assertEquals(entry(2), History(f).all().first())
    }

    @Test fun keepsAtMost200() {
        val h = History(File(tmp.root, "h.jsonl"))
        for (i in 1..205) h.add(entry(i))
        val all = h.all()
        assertEquals(200, all.size)
        assertEquals("text 205", all.first().text)
        assertEquals("text 6", all.last().text)
    }

    @Test fun clearDeletesEverything() {
        val f = File(tmp.root, "h.jsonl")
        val h = History(f)
        h.add(entry(1))
        h.clear()
        assertEquals(0, h.all().size)
        assertTrue(!f.exists())
    }

    @Test fun textWithNewlinesAndQuotesSurvives() {
        val h = History(File(tmp.root, "h.jsonl"))
        val e = HistoryEntry(5L, "1. \"Apples\"\n2. Bananas", "com.whatsapp", 3.5)
        h.add(e)
        assertEquals(e, h.all().single())
    }

    @Test fun twoInstancesWritingAtOnceLoseNothing() {
        val f = File(tmp.root, "h.jsonl")
        val threads = (0 until 4).map { t ->
            Thread { val h = History(f); for (i in 0 until 25) h.add(entry(t * 100 + i)) }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join(10_000) }
        assertEquals(100, History(f).all().size)
    }

    @Test fun aDamagedLineIsSkipped() {
        val f = File(tmp.root, "h.jsonl")
        History(f).add(entry(1))
        f.appendText("{broken\n")
        assertEquals(1, History(f).all().size)
    }

    // ---------- stats ----------
    private val day = LocalDate.of(2026, 12, 3)

    @Test fun wordsAndWordsPerMinute() {
        var s = StatsState()
        s = Stats.record(s, "one two three four five six", 3.0, day)
        s = Stats.record(s, "seven eight nine ten eleven twelve", 6.0, day)
        assertEquals(12L, s.words)
        assertEquals(80, Stats.wordsPerMinute(s))          // 12 words in 9 s
    }

    @Test fun minutesSavedVersusTypingAt40() {
        val s = Stats.record(StatsState(), List(400) { "w" }.joinToString(" "), 120.0, day)
        assertEquals(8.0, Stats.minutesSaved(s), 1e-9)       // typing 10 min, speaking 2 min
        assertEquals(0.0, Stats.minutesSaved(Stats.record(StatsState(), "slow", 600.0, day)), 1e-9)
    }

    @Test fun noSpeechMeansZeroNotNaN() {
        assertEquals(0, Stats.wordsPerMinute(StatsState()))
        assertEquals(0.0, Stats.minutesSaved(StatsState()), 0.0)
    }

    @Test fun dayStreak() {
        var s = StatsState()
        s = Stats.record(s, "a", 1.0, day)
        s = Stats.record(s, "b", 1.0, day)                  // same day: still 1
        assertEquals(1, Stats.streak(s, day))
        s = Stats.record(s, "c", 1.0, day.plusDays(1))
        assertEquals(2, Stats.streak(s, day.plusDays(1)))
        assertEquals(2, Stats.streak(s, day.plusDays(2)))   // not yet today: the streak is still alive
        assertEquals(0, Stats.streak(s, day.plusDays(3)))   // a whole day missed
        s = Stats.record(s, "d", 1.0, day.plusDays(4))
        assertEquals(1, Stats.streak(s, day.plusDays(4)))
    }

    @Test fun wordCountIgnoresPunctuationOnlyTokens() =
        assertEquals(3, Stats.countWords("Hello, world - again!"))
}
