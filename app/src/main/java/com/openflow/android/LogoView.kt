package com.openflow.android

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.View

/**
 * The OpenFlow disc: a near-black record with fine grooves and five white voice bars (the logo).
 * The same disc is the floating bubble and the status on Home.
 * - [look] READY: the logo. HOLLOW: an outlined disc (setup not finished). RESTING: bars flat (bubble hidden).
 * - [working]: a yellow arc runs round the edge, like a needle on a record, while words are being written.
 */
class LogoView(context: Context) : View(context) {
    enum class Look { READY, HOLLOW, RESTING }

    var look = Look.READY
        set(v) { field = v; invalidate() }
    var grooves = true
        set(v) { field = v; invalidate() }
    var working = false
        set(v) { field = v; invalidate() }
    /** Fixed arc angle for still pictures (render tests); null = it moves with the clock. */
    var arcAngle: Float? = null
    /** Outline colour for the HOLLOW look (it sits on a coloured band). */
    var hollowColor = 0xFF141416.toInt()

    private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.VINYL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x30FFFFFF; style = Paint.Style.STROKE }
    private val groove = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x16FFFFFF; style = Paint.Style.STROKE }
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.YELLOW
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val oval = RectF()
    // Same proportions as the launcher icon: x offsets and bar heights in an 80-unit box.
    private val xs = floatArrayOf(-20f, -10f, 0f, 10f, 20f)
    private val hs = floatArrayOf(14f, 26f, 40f, 26f, 14f)

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val k = s / 80f
        if (look == Look.HOLLOW) {
            ring.color = hollowColor
            ring.strokeWidth = maxOf(1.5f, 2.2f * k)
            canvas.drawCircle(cx, cy, s / 2f - ring.strokeWidth, ring)
            bar.color = hollowColor
        } else {
            canvas.drawCircle(cx, cy, s / 2f, disc)
            if (grooves && s > 0) {
                groove.strokeWidth = maxOf(1f, 0.6f * k)
                var r = s / 2f - 4f * k
                while (r > 30f * k) { canvas.drawCircle(cx, cy, r, groove); r -= 3.2f * k }
            }
            ring.color = 0x30FFFFFF
            ring.strokeWidth = maxOf(1f, s / 48f)
            canvas.drawCircle(cx, cy, s / 2f - ring.strokeWidth / 2f, ring)
            bar.color = 0xFFFFFFFF.toInt()
        }
        bar.strokeWidth = 6f * k
        bar.alpha = if (working) 150 else 255
        for (i in xs.indices) {
            val h = if (look == Look.RESTING) 0f else hs[i]
            val half = (h * k) / 2f
            canvas.drawLine(cx + xs[i] * k, cy - half, cx + xs[i] * k, cy + half, bar)
        }
        if (working) {
            arc.strokeWidth = 4.5f * k
            val inset = arc.strokeWidth / 2f + 1.5f * k
            oval.set(cx - s / 2f + inset, cy - s / 2f + inset, cx + s / 2f - inset, cy + s / 2f - inset)
            val moving = arcAngle == null && ValueAnimator.areAnimatorsEnabled()
            val start = arcAngle ?: if (moving) (SystemClock.uptimeMillis() % 1400L) * 360f / 1400f else -90f
            canvas.drawArc(oval, start, 90f, false, arc)
            if (moving) postInvalidateOnAnimation()
        }
    }
}
