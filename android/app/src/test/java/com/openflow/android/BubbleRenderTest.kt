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
 * Draws every bubble state to PNG (see [Renders]), over a light and a dark app background, and checks where the
 * disc and the bar sit inside the window. Computer renders, not phone screenshots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class BubbleRenderTest {
    private val ctx get() = RuntimeEnvironment.getApplication()
    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    private fun bubble(): BubbleView = BubbleView(ctx).also { it.wave.frozenAt = 300L }

    private val levels = floatArrayOf(.1f, .3f, .6f, .4f, .8f, .5f, .2f, .7f, .9f, .4f, .3f, .6f, .5f, .2f, .1f, .4f, .7f, .3f, .2f, .5f, .3f, .4f)

    private fun listening() = bubble().apply {
        setMode(BubbleView.Mode.LISTENING)
        levels.forEach { wave.push(it) }
        setElapsed(7_400)
    }

    private fun shot(b: BubbleView, name: String) {
        Renders.standalone(b.root, "bubble-$name-on-light", 0xFFF4F4F4.toInt(), dp(320), dp(180))
        Renders.standalone(b.root, "bubble-$name-on-dark", 0xFF202124.toInt(), dp(320), dp(180))
        Renders.standalone(b.root, "bubble-$name-on-text", 0xFFF4F4F4.toInt(), dp(320), dp(180), busy = true)
    }

    private fun lay(b: BubbleView) {
        b.root.measure(View.MeasureSpec.makeMeasureSpec(dp(400), View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(dp(400), View.MeasureSpec.AT_MOST))
        b.root.layout(0, 0, b.root.measuredWidth, b.root.measuredHeight)
    }

    @Test fun states() {
        bubble().also { shot(it, "1-idle") }
        listening().apply { setMessage("Can we move the call to 3:30? Something came up") }.also { shot(it, "2-listening") }
        bubble().apply { setMode(BubbleView.Mode.LISTENING); setMessage("Listening. Let go to type it"); setElapsed(2_100) }
            .also { shot(it, "3-hold-to-talk") }
        listening().apply { setMode(BubbleView.Mode.WORKING); setMessage("Transcribing…") }.also { shot(it, "4-working") }
        bubble().apply { setMessage("Typed. Tap to undo", Glyph.Kind.UNDO) }.also { shot(it, "5-undo") }
        bubble().apply { setVersions(Version.values().toList(), Version.CLEAN); setMessage("Typed. Tap to undo", Glyph.Kind.UNDO) }
            .also { shot(it, "5b-versions") }
        bubble().apply { setMessage("The text box changed, nothing typed. Tap to copy what you said", Glyph.Kind.COPY) }
            .also { shot(it, "6-copy-offer") }
        bubble().apply { setDrag(BubbleView.Drag.MOVING) }.also { shot(it, "7-dragging") }
        bubble().apply { setDrag(BubbleView.Drag.OVER_HIDE) }.also { shot(it, "8-over-hide") }
    }

    /** Frames from the middle of each movement, for the near-right-edge spot the bubble starts in. */
    @Test fun movements() {
        for ((n, t) in listOf(0f, 0.25f, 0.5f, 0.75f, 1f).withIndex()) {
            listening().also { it.setAnchorShift(dp(100).toFloat()); it.freeze(BubbleView.Mode.IDLE, t); shot(it, "9-grow-$n") }
            listening().apply { setMode(BubbleView.Mode.WORKING) }
                .also { it.freeze(BubbleView.Mode.LISTENING, t); shot(it, "10-writing-$n") }
        }
    }

    /** One picture with every state and the middle of each movement, over text. */
    @Test fun sheet() {
        val cells = listOf(
            "idle" to bubble().also { it.setAnchorShift(dp(100).toFloat()); it.setMessage(" "); it.setMessage("Typed. Tap to undo", Glyph.Kind.UNDO) },
            "growing" to listening().also { it.setAnchorShift(dp(100).toFloat()); it.freeze(BubbleView.Mode.IDLE, 0.5f) },
            "listening" to listening().apply { setMessage("Can we move the call to 3:30?") },
            "to writing" to listening().apply { setMode(BubbleView.Mode.WORKING); freeze(BubbleView.Mode.LISTENING, 0.5f) },
            "writing" to listening().apply { setMode(BubbleView.Mode.WORKING); setMessage("Transcribing…") },
            // The note keeps the window wide, as the running animation does on a phone.
            "shrinking" to listening().apply { setAnchorShift(dp(100).toFloat()); setMessage("Typed. Tap to undo", Glyph.Kind.UNDO); setMode(BubbleView.Mode.IDLE); freeze(BubbleView.Mode.WORKING, 0.5f) }
        )
        val w = dp(320)
        val h = dp(130)
        val sheet = android.graphics.Bitmap.createBitmap(w * 2, h * 3, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(sheet)
        cells.forEachIndexed { i, (name, b) ->
            Renders.standalone(b.root, "cell", 0xFFF4F4F4.toInt(), w, h, busy = true)
            val cell = android.graphics.BitmapFactory.decodeFile(java.io.File(Renders.dir, "cell.png").path)
            canvas.drawBitmap(cell, (i % 2 * w).toFloat(), (i / 2 * h).toFloat(), null)
            val label = android.graphics.Paint().apply { color = 0xFFB00020.toInt(); textSize = dp(13).toFloat() }
            canvas.drawText(name, (i % 2 * w + dp(8)).toFloat(), (i / 2 * h + h - dp(8)).toFloat(), label)
        }
        Renders.save(sheet, "bubble-sheet")
        java.io.File(Renders.dir, "cell.png").delete()
    }

    @Test fun movingShowsNoNoteSoTheWindowStaysDiscWide() {
        val b = bubble()
        b.setMessage("Typed. Tap to undo", Glyph.Kind.UNDO)
        b.setDrag(BubbleView.Drag.MOVING)
        lay(b)
        assertEquals(View.GONE, b.note.visibility)
        assertEquals(dp(BubbleView.ICON), b.root.measuredWidth)
        b.setDrag(BubbleView.Drag.NONE)
        assertEquals(View.VISIBLE, b.note.visibility)   // the message comes back after the drag
    }

    @Test fun theWindowHasOnlyTwoWidths() {
        val b = bubble()
        val widths = ArrayList<Int>()
        b.onFrameChanged = { widths.add(b.frameWidth) }
        b.setMode(BubbleView.Mode.LISTENING)
        b.setMessage("Listening…")
        b.setMessage("a much longer partial result that has to wrap onto more than one line of the note")
        b.setMode(BubbleView.Mode.WORKING)
        b.setMode(BubbleView.Mode.IDLE)   // the note is still up, so the window stays wide
        b.setMessage("Typed. Tap to undo", Glyph.Kind.UNDO)
        b.setMessage("")
        b.setMessage("Copied")
        b.setMessage("")
        assertEquals(listOf(dp(BubbleView.WIDE_DP), dp(48), dp(BubbleView.WIDE_DP), dp(48)), widths)
    }

    @Test fun theBarSitsInTheMiddleOfTheWindow() {
        val b = bubble()
        b.setAnchorShift(dp(100).toFloat())   // the disc's own spot is far to the right
        b.setMode(BubbleView.Mode.LISTENING)
        lay(b)
        assertEquals(b.root.width / 2, (b.cancel.left + b.done.right) / 2)
        assertEquals(dp(236), b.done.right - b.cancel.left)
        b.setMode(BubbleView.Mode.WORKING)
        lay(b)
        assertEquals(b.root.width / 2, (b.cancel.left + b.center.right) / 2)
        assertEquals(View.GONE, b.done.visibility)
    }

    @Test fun theDiscStaysOnItsSpotInAWideWindow() {
        val b = bubble()
        b.setAnchorShift(dp(100).toFloat())
        b.setMessage("Typed. Tap to undo", Glyph.Kind.UNDO)
        lay(b)
        assertEquals(b.root.width / 2 + dp(100), (b.center.left + b.center.right) / 2)
        assertEquals(dp(48), b.center.width)   // only the disc is touchable, not the room beside it
    }

    @Test fun halfWayThroughGrowingTheCapsuleIsBetweenTheTwo() {
        val b = bubble()
        b.setAnchorShift(dp(100).toFloat())
        b.setMode(BubbleView.Mode.LISTENING)
        b.freeze(BubbleView.Mode.IDLE, 0.5f)
        lay(b)
        assertEquals(dp(142), b.done.right - b.cancel.left)
        assertEquals(b.root.width / 2 + dp(50), (b.cancel.left + b.done.right) / 2)
        assertEquals(0.5f, b.cancel.alpha, 0.01f)
    }

    @Test fun onlyButtonsOfTheCurrentStateCanBePressed() {
        val b = bubble()
        b.setMode(BubbleView.Mode.LISTENING)
        assertEquals(true, b.done.isEnabled)
        b.setMode(BubbleView.Mode.WORKING)
        assertEquals(false, b.done.isEnabled)
        assertEquals(true, b.cancel.isEnabled)
        b.setMode(BubbleView.Mode.IDLE)
        assertEquals(false, b.cancel.isEnabled)
    }
}
