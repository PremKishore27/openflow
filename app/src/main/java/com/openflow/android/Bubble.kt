package com.openflow.android

/** Small rules for the floating bubble. Plain code, unit tested. */
object Bubble {
    const val HIDE_MS = 3_600_000L

    /** Dropped on "Hide": hidden for one hour from now. */
    fun hideUntil(now: Long): Long = now + HIDE_MS

    /** Hidden until [until]; a time more than an hour ahead (clock moved back) counts as not hidden. */
    fun hiddenNow(until: Long, now: Long): Boolean = now < until && until - now <= HIDE_MS

    /** "0:07", "1:05", "10:00". */
    fun elapsed(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}
