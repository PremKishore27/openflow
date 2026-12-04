package com.openflow.android

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup

/**
 * The one translucent capsule of the bubble. It is a disc when idle and grows into the bar; [shape] says how it
 * looks right now, and the cancel button, the middle and the done button follow its edges.
 */
class BubblePill(
    context: Context,
    private val cancel: View,
    private val center: View,
    private val done: View,
    private val logo: View,
    private val waveRow: View
) : ViewGroup(context) {
    private val density = context.resources.displayMetrics.density
    private fun px(dp: Float) = (dp * density).toInt()
    private val disc = px(PillShape.DISC)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FILL }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x38FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = maxOf(1f, density)
    }
    private val rect = RectF()

    var shape = PillShape.of(BubbleView.Mode.IDLE)
        set(v) { field = v; applyShape() }

    /** Pixels from this view's middle to the disc's own spot (see [BubbleLayout.place]). */
    var shift = 0f
        set(v) { if (field != v) { field = v; applyShape() } }

    init {
        setWillNotDraw(false)
        clipChildren = false
        addView(cancel)
        addView(center)
        addView(done)
    }

    private fun capsuleWidth() = (shape.width * density + 0.5f).toInt()

    /** Left edge of the capsule inside this view. */
    private fun capsuleLeft(): Int = ((width - capsuleWidth()) / 2f + shift * (1f - shape.centred) + 0.5f).toInt()

    private fun applyShape() {
        cancel.show(shape.cancel)
        done.show(shape.done)
        // The logo and the bars share the middle, so one is nearly gone before the other shows.
        logo.alpha = late(shape.logo)
        logo.visibility = if (logo.alpha > 0f) View.VISIBLE else View.GONE
        waveRow.alpha = late(shape.wave)
        waveRow.visibility = if (shape.wave > 0f) View.VISIBLE else View.GONE
        requestLayout()
        invalidate()
    }

    /** 0 until [amount] is half, then up to 1: the two never show on top of each other. */
    private fun late(amount: Float) = ((amount - 0.5f) * 2f).coerceIn(0f, 1f)

    private fun View.show(amount: Float) {
        alpha = amount
        val s = 0.6f + 0.4f * amount
        scaleX = s
        scaleY = s
        visibility = if (amount > 0f) View.VISIBLE else View.GONE
    }

    private fun middle(): Pair<Int, Int> {
        val left = (disc * shape.cancel).toInt()
        val right = capsuleWidth() - (disc * shape.done).toInt()
        return left to maxOf(left, right)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // The window's width while expanded, or the capsule itself.
        val wanted = layoutParams?.width?.takeIf { it > 0 } ?: capsuleWidth()
        val exact = MeasureSpec.makeMeasureSpec(disc, MeasureSpec.EXACTLY)
        cancel.measure(exact, exact)
        done.measure(exact, exact)
        val (l, r) = middle()
        center.measure(MeasureSpec.makeMeasureSpec(r - l, MeasureSpec.EXACTLY), exact)
        setMeasuredDimension(wanted, disc)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val x = capsuleLeft()
        cancel.layout(x, 0, x + disc, disc)
        done.layout(x + capsuleWidth() - disc, 0, x + capsuleWidth(), disc)
        val (l, r) = middle()
        center.layout(x + l, 0, x + r, disc)
    }

    override fun onDraw(canvas: Canvas) {
        val x = capsuleLeft().toFloat()
        val inset = rim.strokeWidth / 2f
        rect.set(x + inset, inset, x + capsuleWidth() - inset, height - inset)
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, fill)
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, rim)
    }

    companion object {
        /** Near-black at about three quarters: what is behind shows through, white bars stay readable. */
        const val FILL = 0xB80B0B0F.toInt()
    }
}
