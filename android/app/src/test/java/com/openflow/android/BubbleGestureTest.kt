package com.openflow.android

import com.openflow.android.BubbleGesture.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleGestureTest {
    // 10 px slop, hold after 350 ms, hide zone from y = 1800 down, at least 200 px downward travel to hide.
    private fun g() = BubbleGesture(holdMs = 350, slopPx = 10f, hideZoneTop = 1800f, minHideTravelPx = 200f)

    @Test fun shortDragFromJustAboveTheStripDoesNotHide() {
        // Default spot without a keyboard sits just above the strip: a small nudge down must not hide it.
        val g = g()
        g.down(0, 900f, 1780f)
        assertEquals(Action.DRAG_START, g.move(50, 900f, 1830f))
        assertFalse(g.overHide)
        assertEquals(Action.DRAG_MOVE, g.move(80, 900f, 1900f))
        assertEquals(Action.DRAG_END, g.up(120, 900f, 1900f))
    }

    @Test fun dragStartingInsideTheStripDoesNotHide() {
        val g = g()
        g.down(0, 900f, 1850f)
        g.move(50, 600f, 1860f)
        assertFalse(g.overHide)
        assertEquals(Action.DRAG_END, g.up(120, 600f, 1860f))
    }

    @Test fun enteringFromWellAboveArmsHiding() {
        val g = g()
        g.down(0, 900f, 1780f)
        g.move(30, 900f, 1500f)            // up first
        assertEquals(Action.DRAG_MOVE, g.move(60, 900f, 1810f))   // back in: only 30 px below the start
        assertFalse(g.overHide)
        assertEquals(Action.ENTER_HIDE, g.move(90, 900f, 1990f))  // 210 px below the start
        assertEquals(Action.HIDE, g.up(120, 900f, 1990f))
    }

    @Test fun pressThatBeganWhileBusyNeverStartsTalking() {
        // Finger already down while the last dictation was being written: no new recording when it ends.
        val g = g()
        g.down(0, 100f, 100f, canHold = false)
        assertEquals(Action.NONE, g.tick(400))
        assertEquals(Action.NONE, g.move(500, 101f, 100f))
        assertEquals(Action.TAP, g.up(900, 101f, 100f))
    }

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

    /** As the service sets it up: beyond 24 px it is a drag at once, between 10 and 24 px only after the hold time. */
    private fun roomy() = BubbleGesture(holdMs = 350, slopPx = 10f, hideZoneTop = 1800f, minHideTravelPx = 200f, tapTravelPx = 24f)

    @Test fun slowTapKeepsListening() {
        // Lifted soon after the hold began: nobody has said anything yet, so this was a tap, not a talk.
        val g = g()
        g.down(0, 100f, 100f)
        assertEquals(Action.HOLD_START, g.tick(350))
        assertEquals(Action.LATCH, g.up(450, 100f, 100f))
    }

    @Test fun quickTapThatSlidesALittleIsStillATap() {
        val g = roomy()
        g.down(0, 100f, 100f)
        assertEquals(Action.NONE, g.move(60, 120f, 100f))
        assertEquals(Action.TAP, g.up(90, 120f, 100f))
    }

    @Test fun slowSmallSlideIsADragAndNeverTalks() {
        val g = roomy()
        g.down(0, 100f, 100f)
        g.move(200, 115f, 100f)
        assertEquals(Action.NONE, g.tick(350))
        assertEquals(Action.DRAG_START, g.move(400, 116f, 100f))
        assertEquals(Action.DRAG_END, g.up(500, 116f, 100f))
    }

    @Test fun aRealSlideIsADragAtOnce() {
        val g = roomy()
        g.down(0, 100f, 100f)
        assertEquals(Action.DRAG_START, g.move(40, 130f, 100f))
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
        assertEquals(Action.HOLD_END, g.up(1_900, 180f, 300f))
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
