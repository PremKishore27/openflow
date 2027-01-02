package com.openflow.android

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The floating bubble's views (one overlay window): one translucent capsule ([BubblePill]) with a note above it.
 * Idle: the disc. Listening: the disc grows into [ cancel | waveform 0:07 | done ] with what you said so far above.
 * Working: the bar draws in to [ cancel | ripple ] while the words are written. Then it shrinks back to the disc.
 * It draws only; the service decides what happens and where the window sits.
 *
 * The window has only two widths ([frameWidth]): the disc, or a wide frame while anything else shows. All growing
 * and shrinking is drawn inside the wide frame, so the window itself never resizes in the middle of a movement.
 */
class BubbleView(private val ctx: Context) {
    enum class Mode { IDLE, LISTENING, WORKING }
    enum class Drag { NONE, MOVING, OVER_HIDE }

    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    val root = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
    val note = TextView(ctx)
    /** Exact | Clean | Formal | Chill, above the note for a few seconds after typing. */
    val versions = LinearLayout(ctx)
    val cancel = View(ctx)
    val done = View(ctx)
    val center = FrameLayout(ctx)
    val logo = LogoView(ctx)
    val wave = WaveformView(ctx)
    val timer = TextView(ctx)
    private val waveRow = LinearLayout(ctx)
    val pill = BubblePill(ctx, cancel, center, done, logo, waveRow)

    var mode = Mode.IDLE; private set
    var drag = Drag.NONE; private set
    private var message = ""
    private var messageIcon: Glyph.Kind? = null

    /** The width the window must have now, in pixels. */
    var frameWidth = dp(PillShape.DISC.toInt()); private set
    /** Called when [frameWidth] changes: the service moves the window and calls [setAnchorShift]. */
    var onFrameChanged: (() -> Unit)? = null

    private var morph: ValueAnimator? = null
    private var noteLeaving = false

    init {
        note.apply {
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            maxLines = 3
            maxWidth = dp(WIDE_DP)
            gravity = Gravity.CENTER_VERTICAL
            setLineSpacing(0f, 1.12f)
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = capsule(NOTE_FILL, 16)
            compoundDrawablePadding = dp(8)
            visibility = View.GONE
            isSoundEffectsEnabled = false
        }
        versions.apply {
            orientation = LinearLayout.HORIZONTAL
            background = capsule(NOTE_FILL, 24)
            setPadding(dp(4), 0, dp(4), 0)
            visibility = View.GONE
        }
        root.addView(versions, LinearLayout.LayoutParams(dp(WIDE_DP), dp(48)).apply { bottomMargin = dp(6) })
        root.addView(note, LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(8) })

        roundButton(cancel, 0x33FFFFFF, Glyph(Glyph.Kind.CLOSE, 0xFFFFFFFF.toInt(), 2.4f))
        cancel.contentDescription = "Cancel, type nothing"
        roundButton(done, Palette.YELLOW, Glyph(Glyph.Kind.CHECK, 0xFF141416.toInt(), 2.6f))
        done.contentDescription = "Done, type it"

        timer.apply {
            setTextColor(0xCCFFFFFF.toInt())
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            maxLines = 1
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
        logo.bare = true   // the capsule behind it is the disc
        center.apply {
            isSoundEffectsEnabled = false
            addView(logo, FrameLayout.LayoutParams(dp(ICON), dp(ICON), Gravity.CENTER))
            addView(waveRow, FrameLayout.LayoutParams(-1, -1))
        }
        root.addView(pill, LinearLayout.LayoutParams(frameWidth, dp(ICON)))
        pill.shape = PillShape.of(Mode.IDLE)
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

    private fun canMove() = root.isAttachedToWindow && ValueAnimator.areAnimatorsEnabled()

    fun setMode(m: Mode) {
        val before = mode
        mode = m
        if (m == Mode.LISTENING && before != Mode.LISTENING) { wave.clear(); timer.text = Bubble.elapsed(0) }
        // A button on its way out can't be pressed any more.
        cancel.isEnabled = m != Mode.IDLE
        done.isEnabled = m == Mode.LISTENING
        if (m != Mode.IDLE) timer.visibility = if (m == Mode.LISTENING) View.VISIBLE else View.GONE
        wave.active = m != Mode.IDLE
        center.contentDescription = when (m) {
            Mode.IDLE -> "OpenFlow: tap to dictate, or press and hold to talk"
            Mode.LISTENING -> "Listening. Tap to stop and type"
            Mode.WORKING -> "Writing your words"
        }
        applyLook()
        morphTo(PillShape.of(m))
    }

    /** Grows or shrinks the capsule from how it looks now, also in the middle of an earlier movement. */
    private fun morphTo(target: PillShape) {
        morph?.let { it.removeAllListeners(); it.removeAllUpdateListeners(); it.cancel() }
        morph = null
        val from = pill.shape
        if (from == target || !canMove()) { draw(target); updateFrame(); return }
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = MORPH_MS
            interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
            addUpdateListener { draw(PillShape.mix(from, target, it.animatedValue as Float)) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { morph = null; draw(target); updateFrame() }
            })
        }
        morph = animator
        updateFrame()   // the window gets its room before anything grows
        animator.start()
    }

    private fun draw(shape: PillShape) {
        pill.shape = shape
        wave.loading = shape.loading
    }

    /** A still picture part of the way from [from] to the current mode (render tests). */
    fun freeze(from: Mode, t: Float) = draw(PillShape.mix(PillShape.of(from), PillShape.of(mode), t))

    /** Pixels from the middle of the window to the disc's own spot. */
    fun setAnchorShift(px: Float) { pill.shift = px }

    private fun updateFrame() {
        val wide = mode != Mode.IDLE || morph != null || note.visibility != View.GONE || versions.visibility != View.GONE
        val w = dp(if (wide) WIDE_DP else ICON)
        if (w == frameWidth) return
        frameWidth = w
        pill.layoutParams.width = w
        pill.requestLayout()
        onFrameChanged?.invoke()
    }

    fun setElapsed(ms: Long) { timer.text = Bubble.elapsed(ms) }

    /** A message above the bubble; [icon] marks a tappable offer (undo, copy). Empty text hides it. */
    fun setMessage(text: String, icon: Glyph.Kind? = null) {
        message = text
        messageIcon = icon
        applyNote()
    }

    /** One button per version, [picked] marked. An empty list takes the row away. */
    fun setVersions(options: List<Version>, picked: Version?, onPick: (Version) -> Unit = {}) {
        versions.removeAllViews()
        for (v in options) {
            val on = v == picked
            val b = TextView(ctx).apply {
                text = v.label
                contentDescription = v.spoken
                isSelected = on
                gravity = Gravity.CENTER
                maxLines = 1
                setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, TypedValue.COMPLEX_UNIT_SP)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(if (on) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
                setPadding(dp(4), dp(12), dp(4), dp(12))
                // The touch target is the full 48 dp; only the drawn pill is smaller.
                if (on) background = InsetDrawable(GradientDrawable().apply {
                    setColor(Palette.YELLOW); cornerRadius = dp(18).toFloat()
                }, dp(1), dp(6), dp(1), dp(6))
                isClickable = true
                isSoundEffectsEnabled = false
                setOnClickListener { onPick(v) }
            }
            versions.addView(b, LinearLayout.LayoutParams(0, -1, 1f))
        }
        showVersions()
    }

    /** Hidden while the bubble is being dragged, like the note. */
    private fun showVersions() {
        versions.visibility = if (versions.childCount > 0 && drag == Drag.NONE) View.VISIBLE else View.GONE
        updateFrame()
    }

    fun setDrag(d: Drag) {
        drag = d
        showVersions()
        applyNote()
        applyLook()
    }

    private fun applyLook() {
        logo.look = if (drag == Drag.OVER_HIDE) LogoView.Look.RESTING else LogoView.Look.READY
    }

    private fun applyNote() {
        val (text, icon, hot) = when (drag) {
            Drag.OVER_HIDE -> Triple("Let go to hide for an hour", Glyph.Kind.HIDE, true)
            // No note while moving: nothing but the disc follows the finger. The yellow note shows only once the
            // finger is over the hide strip.
            Drag.MOVING -> Triple("", null, false)
            Drag.NONE -> Triple(message, messageIcon, false)
        }
        if (text.isEmpty()) { removeNote(fade = drag != Drag.MOVING); return }
        val wasHidden = note.visibility != View.VISIBLE
        note.animate().cancel()
        noteLeaving = false
        note.text = text
        note.visibility = View.VISIBLE
        note.background = if (hot) capsule(Palette.YELLOW, 16) else capsule(NOTE_FILL, 16)
        note.setTextColor(if (hot) 0xFF141416.toInt() else 0xFFFFFFFF.toInt())
        if (icon != null) {
            val g = Glyph(icon, if (hot) 0xFF141416.toInt() else Palette.YELLOW, 2.2f).apply { setBounds(0, 0, dp(18), dp(18)) }
            note.setCompoundDrawables(g, null, null, null)
        } else note.setCompoundDrawables(null, null, null, null)
        if (wasHidden && canMove()) {
            note.alpha = 0f
            note.translationY = dp(6).toFloat()
            note.animate().alpha(1f).translationY(0f).setDuration(NOTE_MS).start()
        } else if (!wasHidden && note.alpha < 1f) {
            note.animate().alpha(1f).translationY(0f).setDuration(NOTE_MS).start()
        } else { note.alpha = 1f; note.translationY = 0f }
        updateFrame()
    }

    private fun removeNote(fade: Boolean) {
        if (note.visibility == View.GONE) return
        if (fade && canMove()) {
            if (noteLeaving) return
            noteLeaving = true
            note.animate().alpha(0f).translationY(dp(4).toFloat()).setDuration(NOTE_MS)
                .withEndAction { noteGone() }.start()
        } else {
            note.animate().cancel()
            noteGone()
        }
    }

    private fun noteGone() {
        noteLeaving = false
        note.visibility = View.GONE
        updateFrame()
    }

    /** The disc gives a little under the finger, so a touch is seen to have landed. */
    fun press(down: Boolean) {
        if (!canMove()) return
        pill.pivotX = pill.width / 2f + pill.shift
        pill.pivotY = pill.height / 2f
        val s = if (down) 0.9f else 1f
        pill.animate().scaleX(s).scaleY(s).setDuration(PRESS_MS).start()
    }

    /** Fades and grows in, from wherever a fade-out had got to. */
    fun appear(fresh: Boolean) {
        root.animate().cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) { settle(); return }
        if (fresh) { root.alpha = 0f; root.scaleX = 0.8f; root.scaleY = 0.8f }
        root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(APPEAR_MS).withEndAction(null).start()
    }

    /** Fades and shrinks away, then [gone]. */
    fun disappear(gone: () -> Unit) {
        root.animate().cancel()
        if (!canMove()) { gone(); return }
        root.animate().alpha(0f).scaleX(0.8f).scaleY(0.8f).setDuration(APPEAR_MS).withEndAction { gone() }.start()
    }

    fun settle() {
        // A note fading when the window went would never finish: finish it here.
        if (noteLeaving) { note.animate().cancel(); noteGone() }
        root.animate().cancel()
        pill.animate().cancel()
        pill.scaleX = 1f
        pill.scaleY = 1f
        root.alpha = 1f
        root.scaleX = 1f
        root.scaleY = 1f
    }

    companion object {
        const val ICON = 48
        /** The window's width while the bar or a note shows. */
        const val WIDE_DP = 264
        private const val NOTE_FILL = 0xD9161619.toInt()
        private const val MORPH_MS = 280L
        private const val NOTE_MS = 150L
        private const val PRESS_MS = 90L
        private const val APPEAR_MS = 170L
    }
}
