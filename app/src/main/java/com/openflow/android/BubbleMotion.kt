package com.openflow.android

import kotlin.math.exp
import kotlin.math.sin

/** Where the bubble's window goes and how the capsule inside it looks. Plain code, unit tested. */
object BubbleLayout {
    /**
     * [x]: left edge of the window. [shift]: how far from the window's middle the disc must be drawn so that it
     * stays at [anchor], the spot on screen where the user left it. All in pixels.
     */
    data class Placement(val x: Int, val shift: Float, val anchor: Float)

    /**
     * A window of width [frame] around a disc of width [disc] centred at [cx], kept fully on a screen of width
     * [screen]. The window may have to sit beside the disc (near an edge); the disc itself does not move.
     */
    fun place(cx: Float, frame: Int, screen: Int, disc: Int): Placement {
        val anchor = cx.coerceIn(disc / 2f, maxOf(disc / 2f, screen - disc / 2f))
        val x = (anchor - frame / 2f).toInt().coerceIn(0, maxOf(0, screen - frame))
        return Placement(x, anchor - (x + frame / 2f), anchor)
    }
}

/**
 * The capsule at one moment: [width] in dp; [centred] 0 = on the disc's spot, 1 = middle of the window;
 * [cancel], [done], [logo], [wave] how visible each part is; [loading] 0 = voice bars, 1 = writing ripple.
 */
data class PillShape(
    val width: Float, val centred: Float, val cancel: Float, val done: Float,
    val logo: Float, val wave: Float, val loading: Float
) {
    companion object {
        const val DISC = 48f
        const val LISTENING = 236f
        const val WORKING = 144f

        fun of(mode: BubbleView.Mode) = when (mode) {
            BubbleView.Mode.IDLE -> PillShape(DISC, 0f, 0f, 0f, 1f, 0f, 0f)
            BubbleView.Mode.LISTENING -> PillShape(LISTENING, 1f, 1f, 1f, 0f, 1f, 0f)
            BubbleView.Mode.WORKING -> PillShape(WORKING, 1f, 1f, 0f, 0f, 1f, 1f)
        }

        fun mix(a: PillShape, b: PillShape, t: Float): PillShape {
            fun m(x: Float, y: Float) = x + (y - x) * t
            return PillShape(m(a.width, b.width), m(a.centred, b.centred), m(a.cancel, b.cancel), m(a.done, b.done),
                m(a.logo, b.logo), m(a.wave, b.wave), m(a.loading, b.loading))
        }
    }
}

/** How the voice bars move between the ten level readings a second. Plain code, unit tested. */
object WaveMotion {
    private const val EASE_MS = 70f
    private const val RIPPLE_MS = 1100f

    /** How far (0..1) the bars have slid towards the next place since the last level arrived. */
    fun slide(now: Long, lastPush: Long, interval: Long): Float =
        ((now - lastPush).toFloat() / interval.coerceAtLeast(1)).coerceIn(0f, 1f)

    /** [shown] moved towards [target] after [dtMs], the same at 60, 90 or 120 frames a second. */
    fun ease(shown: Float, target: Float, dtMs: Long): Float =
        target + (shown - target) * exp(-dtMs.coerceAtLeast(0) / EASE_MS)

    /** The writing ripple: height 0..1 of bar [i] at time [now], a wave running from left to right. */
    fun ripple(i: Int, now: Long): Float {
        val phase = (now % RIPPLE_MS.toLong()) / RIPPLE_MS
        return (0.5f + 0.5f * sin(2.0 * Math.PI * (phase - i / 14.0)).toFloat()).coerceIn(0f, 1f)
    }
}
