package com.openflow.android

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Words for the Home screen. Plain code, unit tested. */
object HomeText {
    /** A piece of a sentence; [strong] pieces (the numbers) are drawn bold. */
    data class Part(val text: String, val strong: Boolean = false)

    private val T12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val T24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val DAY_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    /** "Just now", "12 min ago", "Today, 9:05 AM", "Yesterday, 11:40 PM", "28 Nov", "28 Nov 2025". */
    fun whenLabel(time: Long, now: Long, zone: ZoneId, is24h: Boolean): String {
        val ago = now - time
        if (ago < 60_000) return "Just now"
        if (ago < 60 * 60_000) return "${ago / 60_000} min ago"
        val t = Instant.ofEpochMilli(time).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val clock = (if (is24h) T24 else T12).format(t)
        return when (t.toLocalDate()) {
            today -> "Today, $clock"
            today.minusDays(1) -> "Yesterday, $clock"
            else -> if (t.year == today.year) DAY.format(t) else DAY_YEAR.format(t)
        }
    }

    /** "under a minute", "12 minutes", "3 hours 12 minutes" (whole minutes, rounded down). */
    fun duration(minutes: Double): String {
        val m = minutes.toLong()
        if (m < 1) return "under a minute"
        val h = m / 60
        val r = m % 60
        val mins = if (r == 1L) "1 minute" else "$r minutes"
        if (h == 0L) return mins
        val hours = if (h == 1L) "1 hour" else "$h hours"
        return if (r == 0L) hours else "$hours $mins"
    }

    private fun plural(n: Long, one: String, many: String) = if (n == 1L) "$n $one" else "$n $many"

    /** One plain sentence with the user's numbers, or a hint when nothing has been dictated yet. */
    fun statsParts(s: StatsState, today: LocalDate): List<Part> {
        if (s.words <= 0) return listOf(Part("Nothing dictated yet. Tap any text box, then tap the bubble and speak."))
        val out = mutableListOf<Part>()
        val words = String.format(Locale.ENGLISH, "%,d", s.words)
        out += Part("You've dictated ")
        out += Part(words, true)
        out += Part(if (s.words == 1L) " word" else " words")
        val wpm = Stats.wordsPerMinute(s)
        if (wpm > 0) {
            out += Part(" at ")
            out += Part("$wpm", true)
            out += Part(" words a minute")
        }
        out += Part(".")
        val saved = Stats.minutesSaved(s)
        if (saved >= 1.0) {
            out += Part(" That's about ")
            out += Part(duration(saved), true)
            out += Part(" saved over typing.")
        }
        val streak = Stats.streak(s, today)
        if (streak > 0) {
            out += Part(" ")
            out += Part(plural(streak.toLong(), "day", "days"), true)
            out += Part(" in a row.")
        }
        return out
    }
}
