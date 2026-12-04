package com.openflow.android

import com.openflow.android.BubbleGesture.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleGestureTest {
    // 10 px slop, hold after 350 ms, hide zone from y = 1800 down.
    private fun g() = BubbleGesture(holdMs = 350, slopPx = 10f, hideZoneTop = 1800f)

    @Test fun quickTapIsTap() {
        val g = g()
        assertEquals(Action.NONE, g.down(0, 100f, 100f))
        assertEquals(Action.TAP, g.up(120, 101f, 100f))
    }

    @Test fun smallWiggleIsStillTap() {
        val g = g()
        g.down(0, 100f, 100f)
        assertEquals(Action.NONE, g.move(50, 106f, 104f))
        assertEquals(Action.TAP, g.up(150, 106f, 104f))
    }

    @Test fun holdingStartsTalkAndReleaseEnds() {
        val g = g()
        g.down(0, 100f, 100f)
        assertEquals(Action.NONE, g.tick(200))
        assertEquals(Action.HOLD_START, g.tick(350))
        assertEquals(Action.NONE, g.tick(400))   // only once
        assertEquals(Action.HOLD_END, g.up(2_000, 100f, 100f))
    }

    @Test fun holdIsNoticedOnMoveIfTheTimerWasLate() {
        val g = g()
        g.down(0, 100f, 100f)
        assertEquals(Action.HOLD_START, g.move(400, 102f, 101f))
    }

    @Test fun movingWhileTalkingDoesNotDrag() {
        val g = g()
        g.down(0, 100f, 100f)
        g.tick(360)
        assertEquals(Action.NONE, g.move(500, 180f, 300f))
        assertEquals(Action.HOLD_END, g.up(900, 180f, 300f))
    }

    @Test fun movingBeforeTheHoldIsADrag() {
        val g = g()
        g.down(0, 100f, 100f)
        assertEquals(Action.DRAG_START, g.move(100, 130f, 100f))
        assertEquals(Action.NONE, g.tick(400))     // no hold once dragging
        assertEquals(Action.DRAG_MOVE, g.move(150, 160f, 200f))
        assertEquals(Action.DRAG_END, g.up(300, 160f, 200f))
    }

    @Test fun dropOnHideZoneHides() {
        val g = g()
        g.down(0, 500f, 1000f)
        g.move(50, 500f, 1100f)
        assertEquals(Action.ENTER_HIDE, g.move(100, 500f, 1850f))
        assertTrue(g.overHide)
        assertEquals(Action.DRAG_MOVE, g.move(120, 520f, 1900f))
        assertEquals(Action.HIDE, g.up(200, 520f, 1900f))
        assertFalse(g.overHide)
    }

    @Test fun leavingHideZoneThenDropMoves() {
        val g = g()
        g.down(0, 500f, 1000f)
        g.move(50, 500f, 1850f)   // drag start already over the zone
        assertTrue(g.overHide)
        assertEquals(Action.LEAVE_HIDE, g.move(100, 500f, 1500f))
        assertEquals(Action.DRAG_END, g.up(200, 500f, 1500f))
    }

    @Test fun cancelWhileTalkingEndsTheTalk() {
        val g = g()
        g.down(0, 100f, 100f)
        g.tick(400)
        assertEquals(Action.HOLD_END, g.cancel())
    }

    @Test fun cancelWhileDraggingNeverHides() {
        val g = g()
        g.down(0, 500f, 1000f)
        g.move(50, 500f, 1900f)
        assertEquals(Action.DRAG_END, g.cancel())
    }

    @Test fun eventsWithoutDownDoNothing() {
        val g = g()
        assertEquals(Action.NONE, g.move(10, 5f, 5f))
        assertEquals(Action.NONE, g.tick(1_000))
        assertEquals(Action.NONE, g.up(20, 5f, 5f))
        assertEquals(Action.NONE, g.cancel())
    }

    @Test fun eachGestureStartsFresh() {
        val g = g()
        g.down(0, 100f, 100f); g.tick(400); g.up(500, 100f, 100f)
        g.down(1_000, 100f, 100f)
        assertEquals(Action.TAP, g.up(1_100, 100f, 100f))
    }
}
