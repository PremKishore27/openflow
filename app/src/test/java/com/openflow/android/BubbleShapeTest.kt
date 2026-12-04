package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleShapeTest {
    // screen 1080 wide, disc 126, wide window 693
    private fun place(cx: Float, frame: Int) = BubbleLayout.place(cx, frame, 1080, 126)

    @Test fun narrowWindowSitsExactlyOnTheDisc() {
        val p = place(500f, 126)
        assertEquals(437, p.x)
        assertEquals(0f, p.shift, 0.5f)
        assertEquals(500f, p.anchor, 0.5f)
    }

    @Test fun wideWindowStaysOnScreenAndRemembersWhereTheDiscIs() {
        val p = place(981f, 693)                 // the default spot, near the right edge
        assertEquals(1080 - 693, p.x)
        assertEquals(981f, p.x + 693 / 2f + p.shift, 0.5f)   // the disc is drawn where it was
        assertEquals(981f, p.anchor, 0.5f)
    }

    @Test fun theAnchorItselfNeverLeavesTheScreen() {
        assertEquals(1017f, place(5000f, 126).anchor, 0.5f)
        assertEquals(63f, place(-20f, 693).anchor, 0.5f)
    }

    @Test fun eachModeHasItsOwnShape() {
        val idle = PillShape.of(BubbleView.Mode.IDLE)
        val listening = PillShape.of(BubbleView.Mode.LISTENING)
        val working = PillShape.of(BubbleView.Mode.WORKING)
        assertEquals(48f, idle.width, 0f)
        assertEquals(0f, idle.centred, 0f)
        assertTrue(listening.width > working.width && working.width > idle.width)
        assertEquals(1f, working.loading, 0f)
        assertEquals(0f, working.done, 0f)
        assertEquals(1f, working.cancel, 0f)
    }

    @Test fun halfWayIsHalfWay() {
        val m = PillShape.mix(PillShape.of(BubbleView.Mode.IDLE), PillShape.of(BubbleView.Mode.LISTENING), 0.5f)
        assertEquals((48f + 236f) / 2, m.width, 0.01f)
        assertEquals(0.5f, m.cancel, 0.01f)
        assertEquals(0.5f, m.logo, 0.01f)
    }

    @Test fun waveSlidesSmoothlyBetweenTwoLevels() {
        assertEquals(0f, WaveMotion.slide(now = 1000, lastPush = 1000, interval = 100), 0.001f)
        assertEquals(0.5f, WaveMotion.slide(now = 1050, lastPush = 1000, interval = 100), 0.001f)
        assertEquals(1f, WaveMotion.slide(now = 1500, lastPush = 1000, interval = 100), 0.001f)   // waits, never runs ahead
    }

    @Test fun barsEaseTowardsTheLevelAtAnyFrameRate() {
        var at60 = 0f
        repeat(6) { at60 = WaveMotion.ease(at60, 1f, 16) }
        val at30 = (1..3).fold(0f) { v, _ -> WaveMotion.ease(v, 1f, 32) }
        assertEquals(at60, at30, 0.01f)
        assertTrue(at60 > 0.6f && at60 < 1f)
    }

    @Test fun loadingRippleMovesAndStaysInRange() {
        val a = (0 until 21).map { WaveMotion.ripple(it, 0) }
        val b = (0 until 21).map { WaveMotion.ripple(it, 200) }
        assertTrue(a != b)
        assertTrue((a + b).all { it in 0f..1f })
    }
}
