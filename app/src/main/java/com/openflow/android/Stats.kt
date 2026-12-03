package com.openflow.android

import java.time.LocalDate

/**
 * Running totals kept in settings (not derived from history, so clearing history keeps them).
 * [lastDay] is the epoch day of the last dictation; [streak] the run of consecutive days ending then.
 */
data class StatsState(
    val words: Long = 0,
    val seconds: Double = 0.0,
    val lastDay: Long = NO_DAY,
    val streak: Int = 0
) {
    companion object { const val NO_DAY = Long.MIN_VALUE }
}

object Stats {
    const val TYPING_WPM = 40.0
    private val WORD = Regex("""[\p{L}\p{N}]""")

    fun countWords(text: String): Int = text.split(Regex("\\s+")).count { WORD.containsMatchIn(it) }

    fun record(s: StatsState, text: String, seconds: Double, day: LocalDate): StatsState {
        val d = day.toEpochDay()
        val streak = when {
            s.lastDay == d -> s.streak
            s.lastDay == d - 1 -> s.streak + 1
            else -> 1
        }
        return StatsState(s.words + countWords(text), s.seconds + seconds.coerceAtLeast(0.0), d, streak)
    }

    fun wordsPerMinute(s: StatsState): Int =
        if (s.seconds <= 0.0) 0 else Math.round(s.words / (s.seconds / 60.0)).toInt()

    /** Time typing the same words at 40 wpm, minus the time spent speaking; never below zero. */
    fun minutesSaved(s: StatsState): Double =
        maxOf(0.0, s.words / TYPING_WPM - s.seconds / 60.0)

    /** Alive if the last dictation was today or yesterday (today's isn't done yet); otherwise 0. */
    fun streak(s: StatsState, today: LocalDate): Int {
        val t = today.toEpochDay()
        return if (s.lastDay == t || s.lastDay == t - 1) s.streak else 0
    }
}
