package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleTest {
    @Test fun hideLastsOneHour() = assertEquals(1_000L + 3_600_000L, Bubble.hideUntil(1_000L))
    @Test fun hiddenBeforeTheTime() = assertTrue(Bubble.hiddenNow(5_000L, 4_999L))
    @Test fun shownAtTheTime() = assertFalse(Bubble.hiddenNow(5_000L, 5_000L))
    @Test fun neverHiddenByDefault() = assertFalse(Bubble.hiddenNow(0L, 123L))
    // A clock set back by the user must not hide the bubble for days.
    @Test fun clockMovedBackShowsIt() = assertFalse(Bubble.hiddenNow(10 * 3_600_000L, 1_000L))

    @Test fun elapsedClock() {
        assertEquals("0:00", Bubble.elapsed(0))
        assertEquals("0:07", Bubble.elapsed(7_400))
        assertEquals("1:05", Bubble.elapsed(65_000))
        assertEquals("10:00", Bubble.elapsed(600_000))
    }
}
