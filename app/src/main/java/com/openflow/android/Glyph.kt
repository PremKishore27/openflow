package com.openflow.android

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * The app's icons, drawn as lines on a 24-unit grid with one stroke weight and round ends
 * (the same pen as the logo's voice bars). No icon font, no emoji, no extra library.
 */
class Glyph(private val kind: Kind, color: Int, private val stroke: Float = 2f) : Drawable() {
    enum class Kind { HOME, WORDS, STYLE, SETTINGS, CHECK, CLOSE, COPY, TRASH, UNDO, HIDE, CHEVRON, MIC, WARN }

    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    private val path = Path()
    private val r = RectF()

    fun setColor(color: Int) { pen.color = color; fill.color = color; invalidateSelf() }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val s = minOf(b.width(), b.height()) / 24f
        canvas.save()
        canvas.translate(b.left + (b.width() - 24 * s) / 2f, b.top + (b.height() - 24 * s) / 2f)
        canvas.scale(s, s)
        pen.strokeWidth = stroke
        path.reset()
        when (kind) {
            Kind.HOME -> {
                path.moveTo(4f, 10.5f); path.lineTo(12f, 4f); path.lineTo(20f, 10.5f)
                path.moveTo(6f, 9f); path.lineTo(6f, 20f); path.lineTo(18f, 20f); path.lineTo(18f, 9f)
                path.moveTo(10f, 20f); path.lineTo(10f, 14.5f); path.lineTo(14f, 14.5f); path.lineTo(14f, 20f)
                canvas.drawPath(path, pen)
            }
            Kind.WORDS -> {
                r.set(5f, 3.5f, 19f, 20.5f); canvas.drawRoundRect(r, 2.5f, 2.5f, pen)
                path.moveTo(9f, 8.5f); path.lineTo(15f, 8.5f)
                path.moveTo(9f, 12.5f); path.lineTo(15f, 12.5f)
                path.moveTo(9f, 16.5f); path.lineTo(12.5f, 16.5f)
                canvas.drawPath(path, pen)
            }
            Kind.STYLE -> {
                path.moveTo(5.5f, 17.5f); path.lineTo(11f, 4.5f); path.lineTo(13f, 4.5f); path.lineTo(18.5f, 17.5f)
                path.moveTo(8f, 12.5f); path.lineTo(16f, 12.5f)
                path.moveTo(4f, 21f); path.lineTo(20f, 21f)
                canvas.drawPath(path, pen)
            }
            Kind.SETTINGS -> {
                path.moveTo(4f, 7f); path.lineTo(20f, 7f)
                path.moveTo(4f, 12f); path.lineTo(20f, 12f)
                path.moveTo(4f, 17f); path.lineTo(20f, 17f)
                canvas.drawPath(path, pen)
                canvas.drawCircle(9f, 7f, 2.4f, fill)
                canvas.drawCircle(15.5f, 12f, 2.4f, fill)
                canvas.drawCircle(8f, 17f, 2.4f, fill)
            }
            Kind.CHECK -> {
                path.moveTo(5f, 12.5f); path.lineTo(10f, 17.5f); path.lineTo(19f, 7f)
                canvas.drawPath(path, pen)
            }
            Kind.CLOSE -> {
                path.moveTo(6.5f, 6.5f); path.lineTo(17.5f, 17.5f)
                path.moveTo(17.5f, 6.5f); path.lineTo(6.5f, 17.5f)
                canvas.drawPath(path, pen)
            }
            Kind.COPY -> {
                r.set(8.5f, 8.5f, 19.5f, 19.5f); canvas.drawRoundRect(r, 2f, 2f, pen)
                path.moveTo(4.5f, 15.5f); path.lineTo(4.5f, 6.5f); path.quadTo(4.5f, 4.5f, 6.5f, 4.5f); path.lineTo(15.5f, 4.5f)
                canvas.drawPath(path, pen)
            }
            Kind.TRASH -> {
                path.moveTo(4.5f, 7f); path.lineTo(19.5f, 7f)
                path.moveTo(9.5f, 7f); path.lineTo(9.5f, 4.5f); path.lineTo(14.5f, 4.5f); path.lineTo(14.5f, 7f)
                path.moveTo(6.5f, 7f); path.lineTo(7.5f, 20f); path.lineTo(16.5f, 20f); path.lineTo(17.5f, 7f)
                canvas.drawPath(path, pen)
            }
            Kind.UNDO -> {
                path.moveTo(9f, 5f); path.lineTo(4.5f, 9.5f); path.lineTo(9f, 14f)
                path.moveTo(4.5f, 9.5f); path.lineTo(14f, 9.5f); path.quadTo(19.5f, 9.5f, 19.5f, 14.5f); path.quadTo(19.5f, 19.5f, 14f, 19.5f)
                path.lineTo(11f, 19.5f)
                canvas.drawPath(path, pen)
            }
            Kind.HIDE -> {
                path.moveTo(12f, 4f); path.lineTo(12f, 15f)
                path.moveTo(7f, 10.5f); path.lineTo(12f, 15.5f); path.lineTo(17f, 10.5f)
                path.moveTo(5f, 20f); path.lineTo(19f, 20f)
                canvas.drawPath(path, pen)
            }
            Kind.CHEVRON -> {
                path.moveTo(9.5f, 6f); path.lineTo(15.5f, 12f); path.lineTo(9.5f, 18f)
                canvas.drawPath(path, pen)
            }
            Kind.MIC -> {
                r.set(9f, 3.5f, 15f, 14.5f); canvas.drawRoundRect(r, 3f, 3f, pen)
                path.moveTo(5.5f, 11f); path.quadTo(5.5f, 17.5f, 12f, 17.5f); path.quadTo(18.5f, 17.5f, 18.5f, 11f)
                path.moveTo(12f, 17.5f); path.lineTo(12f, 21f)
                canvas.drawPath(path, pen)
            }
            Kind.WARN -> {
                path.moveTo(12f, 4f); path.lineTo(21f, 19.5f); path.lineTo(3f, 19.5f); path.close()
                path.moveTo(12f, 10f); path.lineTo(12f, 13.5f)
                canvas.drawPath(path, pen)
                canvas.drawCircle(12f, 16.6f, 1.2f, fill)
            }
        }
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { pen.alpha = alpha; fill.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { pen.colorFilter = colorFilter; fill.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
