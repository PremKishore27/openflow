package com.openflow.android

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The floating bubble's views (one overlay window). Idle: the disc. Listening: [ cancel | waveform 0:07 | done ]
 * with what you said so far above it. Working: [ cancel | disc with a running yellow arc | (space) ], so the disc
 * never moves. Above it, a small dark note for messages, undo and copy offers, and the hide hint while dragging.
 * It draws only; the service decides what happens.
 */
class BubbleView(private val ctx: Context) {
    enum class Mode { IDLE, LISTENING, WORKING }
    enum class Drag { NONE, MOVING, OVER_HIDE }

    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
    val note = TextView(ctx)
    val pill = LinearLayout(ctx)
    val cancel = View(ctx)
    val done = View(ctx)
    val center = FrameLayout(ctx)
    val logo = LogoView(ctx)
    val wave = WaveformView(ctx)
    val timer = TextView(ctx)
    private val spacer = View(ctx)
    private val waveRow = LinearLayout(ctx)

    var mode = Mode.IDLE; private set
    var drag = Drag.NONE; private set
    private var message = ""
    private var messageIcon: Glyph.Kind? = null

    init {
        note.apply {
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            maxLines = 3
            maxWidth = dp(264)
            gravity = Gravity.CENTER_VERTICAL
            setLineSpacing(0f, 1.12f)
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = capsule(0xF2161619.toInt(), 16)
            compoundDrawablePadding = dp(8)
            visibility = View.GONE
            isSoundEffectsEnabled = false
        }
        root.addView(note, LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(8) })

        roundButton(cancel, 0xFF2E2E33.toInt(), Glyph(Glyph.Kind.CLOSE, 0xFFFFFFFF.toInt(), 2.4f))
        cancel.contentDescription = "Cancel, type nothing"
        roundButton(done, Palette.YELLOW, Glyph(Glyph.Kind.CHECK, 0xFF141416.toInt(), 2.6f))
        done.contentDescription = "Done, type it"

        timer.apply {
            setTextColor(0xCCFFFFFF.toInt())
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            text = Bubble.elapsed(0)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        waveRow.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
            addView(wave, LinearLayout.LayoutParams(0, dp(24), 1f))
            addView(timer, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
        }
        center.apply {
            isSoundEffectsEnabled = false
            addView(logo, FrameLayout.LayoutParams(dp(ICON), dp(ICON), Gravity.CENTER))
            addView(waveRow, FrameLayout.LayoutParams(-1, -1))
        }
        pill.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(cancel, LinearLayout.LayoutParams(dp(ICON), dp(ICON)))
            addView(center, LinearLayout.LayoutParams(dp(ICON), dp(ICON)))
            addView(done, LinearLayout.LayoutParams(dp(ICON), dp(ICON)))
            addView(spacer, LinearLayout.LayoutParams(dp(ICON), dp(ICON)))
        }
        root.addView(pill, LinearLayout.LayoutParams(-2, -2))
        setMode(Mode.IDLE)
    }

    /** A 40 dp circle inside a 48 dp touch target. */
    private fun roundButton(v: View, color: Int, glyph: Glyph) {
        val inset = dp(4)
        v.background = LayerDrawable(arrayOf(
            InsetDrawable(GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }, inset),
            InsetDrawable(glyph, dp(11))
        ))
        v.isClickable = true
        v.isFocusable = true
        v.isSoundEffectsEnabled = false
    }

    private fun capsule(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(maxOf(1, dp(1) / 2), 0x29FFFFFF)
    }

    fun setMode(m: Mode) {
        mode = m
        val listening = m == Mode.LISTENING
        val working = m == Mode.WORKING
        cancel.visibility = if (listening || working) View.VISIBLE else View.GONE
        done.visibility = if (listening) View.VISIBLE else View.GONE
        // While working, an empty space as wide as the cancel button on the other side keeps the disc in place.
        spacer.visibility = if (working) View.INVISIBLE else View.GONE
        logo.visibility = if (listening) View.GONE else View.VISIBLE
        logo.working = working
        waveRow.visibility = if (listening) View.VISIBLE else View.GONE
        // Working: no bar behind, just the cancel button beside the disc.
        pill.background = if (listening) capsule(0xF20B0B0F.toInt(), 24) else null
        (center.layoutParams as LinearLayout.LayoutParams).width = if (listening) dp(140) else dp(ICON)
        center.contentDescription = when (m) {
            Mode.IDLE -> "OpenFlow: tap to dictate, or press and hold to talk"
            Mode.LISTENING -> "Listening. Tap to stop and type"
            Mode.WORKING -> "Writing your words"
        }
        if (!listening) { wave.clear(); timer.text = Bubble.elapsed(0) }
        center.requestLayout()
        applyLook()
    }

    fun setElapsed(ms: Long) { timer.text = Bubble.elapsed(ms) }

    /** A message above the bubble; [icon] marks a tappable offer (undo, copy). Empty text hides it. */
    fun setMessage(text: String, icon: Glyph.Kind? = null) {
        message = text
        messageIcon = icon
        applyNote()
    }

    fun setDrag(d: Drag) {
        drag = d
        applyNote()
        applyLook()
    }

    private fun applyLook() {
        logo.look = if (drag == Drag.OVER_HIDE) LogoView.Look.RESTING else LogoView.Look.READY
    }

    private fun applyNote() {
        val (text, icon, hot) = when (drag) {
            Drag.OVER_HIDE -> Triple("Let go to hide for an hour", Glyph.Kind.HIDE, true)
            // No note while moving: it would widen the window, and the window is clamped to the screen, so the
            // disc could not reach the edges. The yellow note shows only once the finger is over the hide strip.
            Drag.MOVING -> Triple("", null, false)
            Drag.NONE -> Triple(message, messageIcon, false)
        }
        note.text = text
        note.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
        note.background = if (hot) capsule(Palette.YELLOW, 16) else capsule(0xF2161619.toInt(), 16)
        note.setTextColor(if (hot) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
        if (icon != null) {
            val g = Glyph(icon, if (hot) 0xFF141416.toInt() else Palette.YELLOW, 2.2f).apply { setBounds(0, 0, dp(18), dp(18)) }
            note.setCompoundDrawables(g, null, null, null)
        } else note.setCompoundDrawables(null, null, null, null)
    }

    companion object {
        const val ICON = 48
    }
}
