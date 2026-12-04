package com.openflow.android

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws every bubble state to PNG (see [Renders]), over a light and a dark app background, and checks that the
 * disc does not move sideways between idle, listening and working. Computer renders, not phone screenshots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class BubbleRenderTest {
    private val ctx get() = RuntimeEnvironment.getApplication()
    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    private fun bubble(): BubbleView = BubbleView(ctx).also { it.logo.arcAngle = -60f }

    private fun shot(b: BubbleView, name: String) {
        Renders.standalone(b.root, "bubble-$name-on-light", 0xFFF4F4F4.toInt(), dp(320), dp(180))
        Renders.standalone(b.root, "bubble-$name-on-dark", 0xFF202124.toInt(), dp(320), dp(180))
    }

    @Test fun states() {
        bubble().also { shot(it, "1-idle") }

        bubble().apply {
            setMode(BubbleView.Mode.LISTENING)
            setMessage("Can we move the call to 3:30? Something came up")
            floatArrayOf(.1f, .3f, .6f, .4f, .8f, .5f, .2f, .7f, .9f, .4f, .3f, .6f, .5f, .2f, .1f, .4f, .7f, .3f, .2f, .5f, .3f).forEach { wave.push(it) }
            setElapsed(7_400)
        }.also { shot(it, "2-listening") }

        bubble().apply {
            setMode(BubbleView.Mode.LISTENING)
            setMessage("Listening. Let go to type it")
            setElapsed(2_100)
        }.also { shot(it, "3-hold-to-talk") }

        bubble().apply {
            setMode(BubbleView.Mode.WORKING)
            setMessage("Transcribing…")
        }.also { shot(it, "4-working") }

        bubble().apply { setMessage("Typed. Tap to undo", Glyph.Kind.UNDO) }.also { shot(it, "5-undo") }

        bubble().apply { setMessage("The text box changed, nothing typed. Tap to copy what you said", Glyph.Kind.COPY) }
            .also { shot(it, "6-copy-offer") }

        bubble().apply { setDrag(BubbleView.Drag.MOVING) }.also { shot(it, "7-dragging") }

        bubble().apply { setDrag(BubbleView.Drag.OVER_HIDE) }.also { shot(it, "8-over-hide") }
    }

    /**
     * While moving, the window must stay as narrow as the disc: a wider note would stop the disc short of the
     * screen edges (the window is clamped to the screen) and that clamped spot would be saved.
     */
    @Test fun movingShowsNoNoteSoTheWindowStaysDiscWide() {
        val b = bubble()
        b.setMessage("Typed. Tap to undo", Glyph.Kind.UNDO)
        b.setDrag(BubbleView.Drag.MOVING)
        b.root.measure(View.MeasureSpec.makeMeasureSpec(dp(400), View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(dp(400), View.MeasureSpec.AT_MOST))
        assertEquals(View.GONE, b.note.visibility)
        assertEquals(dp(BubbleView.ICON), b.root.measuredWidth)
        b.setDrag(BubbleView.Drag.NONE)
        assertEquals(View.VISIBLE, b.note.visibility)   // the message comes back after the drag
    }

    /** The window is kept centred on the disc, so the disc must sit in the middle of the bubble in every state. */
    @Test fun discStaysCentred() {
        val b = bubble()
        for (m in BubbleView.Mode.values()) {
            b.setMode(m)
            b.root.measure(View.MeasureSpec.makeMeasureSpec(dp(400), View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(dp(400), View.MeasureSpec.AT_MOST))
            b.root.layout(0, 0, b.root.measuredWidth, b.root.measuredHeight)
            val centreOfDisc = b.pill.left + b.center.left + b.center.width / 2
            assertEquals("$m: disc in the middle", b.root.width / 2, centreOfDisc)
            assertEquals("$m: bubble height", dp(BubbleView.ICON), b.pill.height)
        }
    }
}
