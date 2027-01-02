package com.openflow.android

/**
 * What a finger on the bubble means. Plain code, unit tested; the service feeds it touch events and a timer.
 * - Tap (released before [holdMs] without moving): hands-free, as before.
 * - Press and hold ([holdMs] without moving more than [slopPx]): talk while held; release types it.
 *   Released before [LATCH_MS] it was only a slow tap: LATCH, it goes on listening hands-free.
 *   Once talking, moving the finger does not drag.
 * - Move more than [tapTravelPx], or more than [slopPx] for the hold time: drag. A quick tap that slides less is a tap.
 *   Dropping with the finger at or below [hideZoneTop] (screen y) hides it, but
 *   only when the press began above that line and the finger went at least [minHideTravelPx] down, so a
 *   bubble parked near the bottom is not hidden by a small nudge.
 * - [down] with canHold = false (the bubble was busy when the finger came down): no talking from this press.
 */
class BubbleGesture(val holdMs: Long = 350, val slopPx: Float, var hideZoneTop: Float, var minHideTravelPx: Float = 0f,
                    val tapTravelPx: Float = slopPx) {
    enum class Action { NONE, TAP, HOLD_START, HOLD_END, LATCH, DRAG_START, DRAG_MOVE, DRAG_END, ENTER_HIDE, LEAVE_HIDE, HIDE }

    private enum class Phase { IDLE, PRESSED, HOLDING, DRAGGING }

    private var phase = Phase.IDLE
    private var downT = 0L
    private var downX = 0f
    private var downY = 0f
    private var canHold = true
    /** The finger is further than [slopPx] from where it came down. */
    private var strayed = false

    /** True while dragging with the finger over the hide zone. */
    var overHide = false; private set

    fun down(t: Long, x: Float, y: Float, canHold: Boolean = true): Action {
        phase = Phase.PRESSED
        downT = t; downX = x; downY = y
        this.canHold = canHold
        overHide = false
        strayed = false
        return Action.NONE
    }

    fun move(t: Long, x: Float, y: Float): Action = when (phase) {
        Phase.PRESSED -> {
            val dx = x - downX
            val dy = y - downY
            val moved = dx * dx + dy * dy
            strayed = moved > slopPx * slopPx
            when {
                moved > tapTravelPx * tapTravelPx || (strayed && t - downT >= holdMs) -> {
                    phase = Phase.DRAGGING
                    overHide = inHideZone(y)
                    Action.DRAG_START
                }
                canHold && t - downT >= holdMs -> { phase = Phase.HOLDING; Action.HOLD_START }
                else -> Action.NONE
            }
        }
        Phase.DRAGGING -> {
            val over = inHideZone(y)
            val changed = over != overHide
            overHide = over
            if (!changed) Action.DRAG_MOVE else if (over) Action.ENTER_HIDE else Action.LEAVE_HIDE
        }
        else -> Action.NONE
    }

    fun tick(t: Long): Action =
        if (phase == Phase.PRESSED && canHold && !strayed && t - downT >= holdMs) { phase = Phase.HOLDING; Action.HOLD_START } else Action.NONE

    fun up(t: Long, x: Float, y: Float): Action {
        val was = phase
        val hide = overHide
        reset()
        return when (was) {
            Phase.IDLE -> Action.NONE
            Phase.PRESSED -> Action.TAP
            Phase.HOLDING -> if (t - downT < LATCH_MS) Action.LATCH else Action.HOLD_END
            Phase.DRAGGING -> if (hide) Action.HIDE else Action.DRAG_END
        }
    }

    /** The system took the touch away: a talk ends as if released (the write guard still checks the box). */
    fun cancel(): Action {
        val was = phase
        reset()
        return when (was) {
            Phase.HOLDING -> Action.HOLD_END
            Phase.DRAGGING -> Action.DRAG_END
            else -> Action.NONE
        }
    }

    private fun inHideZone(y: Float) = y >= hideZoneTop && downY < hideZoneTop && y - downY >= minHideTravelPx

    private fun reset() { phase = Phase.IDLE; overHide = false }

    companion object {
        /** A press shorter than this can't hold any speech: the microphone has only just opened. */
        const val LATCH_MS = 1000L
    }
}
