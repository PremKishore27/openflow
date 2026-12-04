package com.openflow.android

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.View

/**
 * Live level bars shown while recording. Levels arrive about ten times a second; the bars slide and ease between
 * them on every frame, so they move smoothly. With [loading] up they turn into a ripple while words are written.
 */
class WaveformView(context: Context) : View(context) {
    // One bar more than is visible: it slides in from the right while the oldest slides out on the left.
    private val levels = FloatArray(BARS + 1)
    private val shown = FloatArray(BARS + 1)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var lastPush = 0L
    private var interval = 100L
    private var lastFrame = 0L

    /** 0 = voice bars, 1 = writing ripple, in between while one turns into the other. */
    var loading = 0f
        set(v) { field = v; invalidate() }

    /** True while listening or writing: only then does it redraw by itself. */
    var active = false
        set(v) { field = v; if (v) invalidate() }

    /** A fixed moment for still pictures (render tests); null = it moves with the clock. */
    var frozenAt: Long? = null

    fun push(level: Float) {
        val now = SystemClock.uptimeMillis()
        if (lastPush != 0L) interval = (now - lastPush).coerceIn(40L, 200L)
        lastPush = now
        System.arraycopy(levels, 1, levels, 0, BARS)
        System.arraycopy(shown, 1, shown, 0, BARS)
        levels[BARS] = level
        shown[BARS] = 0f
        invalidate()
    }

    fun clear() {
        levels.fill(0f)
        shown.fill(0f)
        lastPush = 0L
        loading = 0f
    }

    override fun onDraw(canvas: Canvas) {
        val still = frozenAt != null || !ValueAnimator.areAnimatorsEnabled()
        val now = frozenAt ?: SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 16L else (now - lastFrame).coerceIn(0L, 100L)
        lastFrame = now
        // While writing no new levels come, so the bars come to rest in their places.
        val slide = if (still || loading > 0f || lastPush == 0L) 1f else WaveMotion.slide(now, lastPush, interval)
        val pitch = width.toFloat() / BARS
        val barW = pitch / 2f
        val h = height.toFloat()
        for (i in 0..BARS) {
            shown[i] = if (still) levels[i] else WaveMotion.ease(shown[i], levels[i], dt)
            val voice = maxOf(barW, shown[i] * h)
            val ripple = if (frozenAt == null && still) 0.35f else WaveMotion.ripple(i, now)
            val writing = barW + ripple * (h * 0.55f - barW)
            val bh = voice + (writing - voice) * loading
            val x = (i - slide) * pitch + (pitch - barW) / 2f
            val edge = when (i) { 0 -> 1f - slide; BARS -> slide; else -> 1f }
            val alpha = 1f - loading * (1f - ripple) * 0.6f
            paint.color = mix(WHITE, Palette.YELLOW, loading * ripple)
            paint.alpha = (255 * edge * alpha).toInt().coerceIn(0, 255)
            rect.set(x, (h - bh) / 2f, x + barW, (h + bh) / 2f)
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, paint)
        }
        if (active && !still && isShown) postInvalidateOnAnimation()
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun c(shift: Int) = (((a shr shift) and 0xFF) + (((b shr shift) and 0xFF) - ((a shr shift) and 0xFF)) * t).toInt()
        return (0xFF shl 24) or (c(16) shl 16) or (c(8) shl 8) or c(0)
    }

    private companion object {
        const val BARS = 21
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
