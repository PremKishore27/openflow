package com.openflow.android

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * OpenFlow as ONE floating bubble (the OpenFlow disc), in one small overlay window above the keyboard.
 *
 * Tap it: it listens hands-free and grows into  [ cancel | waveform 0:07 | done ]; tap done to type.
 * Press and hold it: it listens while you hold; let go to type. Drag it to move it, or drop it on the bottom
 * edge of the screen to hide it for an hour. The views live in [BubbleView]; touch rules in [BubbleGesture].
 */
class OpenFlowService : AccessibilityService(), Dictation.Callback {
    private enum class State { IDLE, LISTENING, WORKING }

    private lateinit var prefs: Prefs
    private var engine: SpeechEngine? = null
    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())

    private lateinit var ui: BubbleView
    private val root get() = ui.root
    private val wave get() = ui.wave
    private lateinit var params: WindowManager.LayoutParams
    private var shown = false
    /** The bubble is fading out; its window goes when that ends. */
    private var leaving = false
    /** The window position and width last handed to the window manager. */
    private var applied: Triple<Int, Int, Int>? = null
    private var dragging = false
    /** Where the finger has put the disc's centre / bottom during a drag (before any clamping to the window). */
    private var dropCx = 0f
    private var dropBy = 0f
    private val clockTick = object : Runnable {
        override fun run() {
            if (state != State.LISTENING) return
            ui.setElapsed(System.currentTimeMillis() - listenStartMs)
            main.postDelayed(this, 250)
        }
    }
    private var anchorCx = 0f     // where the icon's centre is, in screen pixels
    private var anchorBy = 0f     // where the bottom of the icon is, in screen pixels

    private var state = State.IDLE
    private var mode = "dictate"
    private var pendingSelection = ""
    private var generation = 0                 // +1 on every new dictation, cancel and error
    private var expectedField: FieldRef? = null
    private var listenStartMs = 0L
    private var spokenSeconds = 0.0
    private var heard = ""
    private var target: AccessibilityNodeInfo? = null
    private var pkg = ""
    private var undoStart = -1
    private var undoText: String? = null

    private val hideRunnable = Runnable { if (state == State.IDLE && !holding()) hide() }
    private val expireCopy = Runnable { copyText = null; holdUntil = 0L; setBubble(""); refresh() }

    /** Text the user can still copy after a refused write ("Tap to copy what you said"). */
    private var copyText: String? = null
    /** Keep the overlay up until then (uptime ms), even with no text box focused, so the copy offer stays. */
    private var holdUntil = 0L
    private var undoField: FieldRef? = null

    private val COPY_OFFER_MS = 8000L

    private fun holding() =android.os.SystemClock.uptimeMillis() < holdUntil
    private val refreshRunnable = Runnable { refresh() }
    private val clearBubble = Runnable { setBubble("") }
    private val expireUndo = Runnable { dropUndo(); setBubble("") }

    /** The versions of the text just typed; offered for as long as Undo is. */
    private var versionOptions: List<Versions.Option> = emptyList()
    private val VERSIONS_MS = 10_000L

    /** Ends the undo offer and takes the version buttons away. */
    private fun dropUndo() {
        undoText = null
        versionOptions = emptyList()
        main.removeCallbacks(expireUndo)
        if (::ui.isInitialized) ui.setVersions(emptyList(), null)
    }

    private fun offerVersions(picked: Version) =
        ui.setVersions(versionOptions.map { it.version }, picked) { pickVersion(it) }

    private val ICON = BubbleView.ICON

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ---------- lifecycle ----------
    override fun onServiceConnected() {
        super.onServiceConnected()
        CrashLog.install(this)
        Dictation.restoreSounds(this)
        prefs = Prefs(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        buildOverlay()
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
        screenOffRegistered = true
        preloadWhisper()
    }

    /** Screen off ends a recording, so a forgotten microphone does not stay on in a pocket. */
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { if (state == State.LISTENING) finish() }
    }
    private var screenOffRegistered = false

    private fun unregisterScreenOff() {
        if (!screenOffRegistered) return
        screenOffRegistered = false
        try { unregisterReceiver(screenOff) } catch (_: Exception) {}
    }

    /** Android asks to stop "feedback"; another app can cause this, so it must never throw away speech. */
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        unregisterScreenOff()
        abort()
        removeNow()
        return super.onUnbind(intent)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Whisper holds a few hundred MB; give it back when Android is short of memory. It reloads on the next use.
        // UI_HIDDEN only means our own screen was left, and a dictation in progress needs the model.
        if (level != TRIM_MEMORY_UI_HIDDEN && level >= TRIM_MEMORY_RUNNING_LOW && state == State.IDLE) LocalSpeech.release()
    }

    private fun localSpec(): ModelSpec? {
        if (!prefs.useLocal) return null
        val spec = Models.byId(prefs.localModel)
        return if (Models.isReady(this, spec)) spec else null
    }

    private fun preloadWhisper() {
        val spec = localSpec() ?: return
        LocalSpeech.preload(applicationContext, spec)
    }

    override fun onDestroy() {
        unregisterScreenOff()
        generation++          // any result still on its way is now stale
        engine?.cancel()
        engine = null
        LocalSpeech.release()
        main.removeCallbacksAndMessages(null)
        if (::wm.isInitialized) removeNow()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::ui.isInitialized) return
        main.removeCallbacks(refreshRunnable)
        main.postDelayed(refreshRunnable, 80)
    }

    // ---------- overlay UI (one window, one icon) ----------
    private fun buildOverlay() {
        ui = BubbleView(this)
        ui.note.setOnClickListener {
            when {
                copyText != null -> copyOffered()
                undoText != null -> undo()
            }
        }
        ui.cancel.setOnClickListener { haptic(false); abort() }
        ui.done.setOnClickListener { if (!justStarted()) finish() }
        ui.center.setOnClickListener { onTapIcon() }   // also what TalkBack triggers
        attachGestures(ui.center)
        // The bubble needs a wider or narrower window: move it and tell the view where the disc belongs, in one go.
        ui.onFrameChanged = { placeWindow(anchorCx, anchorBy); relayout() }

        params = WindowManager.LayoutParams(
            ui.frameWidth, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START   // x = distance from the left, y = distance from the bottom
            x = dp(12)
            y = dp(96)
            // The window must go where it is put at once: all movement is drawn by the view itself.
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= 34) setCanPlayMoveAnimation(false)
        }
        // A note that appears or wraps changes the height; keep the whole bubble on screen.
        root.addOnLayoutChangeListener { _, _, t, _, b, _, ot, _, ob ->
            if (shown && (b - t) != (ob - ot)) { placeWindow(anchorCx, anchorBy); relayout() }
        }
        applyState()
    }

    private fun show() {
        main.removeCallbacks(hideRunnable)
        if (!dragging) applyPosition()
        if (!shown) {
            try {
                ui.appear(fresh = true)
                wm.addView(root, params)
                shown = true
                applied = placement()
            } catch (_: Exception) {}
        } else {
            if (leaving) { leaving = false; ui.appear(fresh = false) }   // wanted again while fading out
            relayout()
        }
    }

    /** Fades the bubble out, then takes its window away. */
    private fun hide() {
        if (!shown || leaving) return
        leaving = true
        ui.disappear { if (leaving) removeNow() }
    }

    private fun removeNow() {
        leaving = false
        if (shown) {
            try { wm.removeView(root) } catch (_: Exception) {}
            shown = false
        }
        if (::ui.isInitialized) ui.settle()
    }

    private fun placement() = Triple(params.x, params.y, params.width)

    private fun relayout() {
        // Only when something moved: many accessibility events arrive while nothing about the window changes.
        if (!shown || applied == placement()) return
        try { wm.updateViewLayout(root, params); applied = placement() } catch (_: Exception) {}
    }

    // ---------- position: draggable, remembered ----------
    private fun realMetrics(): DisplayMetrics {
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(dm)
        return dm
    }

    /** Top edge of the keyboard on screen, or null when no keyboard is showing. */
    private fun imeTop(): Int? {
        val ime = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD } ?: return null
        val r = Rect()
        ime.getBoundsInScreen(r)
        return r.top
    }

    /** Where the icon should be: where you left it, or by default on the right just above the keyboard. */
    private fun applyPosition() {
        val dm = realMetrics()
        val top = imeTop()
        val saved = prefs.overlayPos(top != null)
        val cx: Float
        val by: Float
        if (saved != null) {
            cx = saved.first * dm.widthPixels
            by = saved.second * dm.heightPixels
        } else {
            cx = dm.widthPixels - dp(12) - dp(ICON) / 2f
            by = if (top != null) (top - dp(8)).toFloat() else (dm.heightPixels - dp(96)).toFloat()
        }
        placeWindow(cx, by)
    }

    /**
     * Puts the window so the disc's centre is at [cx] and its bottom at [by]. A wide window stays fully on
     * screen and the disc is drawn off its middle, so the disc itself does not jump (see [BubbleLayout]).
     */
    private fun placeWindow(cx: Float, by: Float) {
        val dm = realMetrics()
        val h = if (root.height > 0) root.height else dp(ICON)
        val p = BubbleLayout.place(cx, ui.frameWidth, dm.widthPixels, dp(ICON))
        anchorCx = p.anchor
        anchorBy = by.coerceIn(dp(ICON).toFloat(), maxOf(dp(ICON), dm.heightPixels).toFloat())
        params.width = ui.frameWidth
        params.x = p.x
        params.y = (dm.heightPixels - anchorBy).toInt().coerceIn(0, maxOf(0, dm.heightPixels - h))
        ui.setAnchorShift(p.shift)
    }

    /**
     * One finger on the disc: tap = hands-free; press and hold = talk until you let go; drag = move;
     * drop on the bottom edge = hide for an hour. The decisions are in [BubbleGesture] (unit tested).
     */
    private fun attachGestures(v: View) {
        // Hiding needs the finger to come down into the bottom strip from above it, at least HIDE_TRAVEL_DP down,
        // so a bubble parked near the bottom (the default spot without a keyboard) is not hidden by a nudge.
        val gesture = BubbleGesture(HOLD_MS, ViewConfiguration.get(this).scaledTouchSlop.toFloat(), Float.MAX_VALUE,
            dp(HIDE_TRAVEL_DP).toFloat(), tapTravelPx = dp(TAP_TRAVEL_DP).toFloat())
        var startCx = 0f
        var startBy = 0f
        var downX = 0f
        var downY = 0f
        val holdCheck = Runnable { onGesture(gesture.tick(android.os.SystemClock.uptimeMillis())) }
        v.setOnTouchListener { view, e ->
            val t = android.os.SystemClock.uptimeMillis()
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    gesture.hideZoneTop = realMetrics().heightPixels - dp(HIDE_ZONE_DP).toFloat()
                    downX = e.rawX; downY = e.rawY
                    startCx = anchorCx; startBy = anchorBy
                    dropCx = anchorCx; dropBy = anchorBy
                    dragging = false
                    if (state == State.IDLE) ui.press(true)   // the disc answers the finger at once
                    // A press that starts while a dictation is still being written can never start a new one,
                    // even if the finger is still down when the writing ends.
                    gesture.down(t, e.rawX, e.rawY, canHold = state == State.IDLE)
                    main.postDelayed(holdCheck, HOLD_MS)
                }
                MotionEvent.ACTION_MOVE -> {
                    val a = gesture.move(t, e.rawX, e.rawY)
                    when (a) {
                        BubbleGesture.Action.DRAG_START -> {
                            main.removeCallbacks(holdCheck)
                            dragging = true
                            ui.press(false)
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                            if (state == State.IDLE) ui.setDrag(if (gesture.overHide) BubbleView.Drag.OVER_HIDE else BubbleView.Drag.MOVING)
                        }
                        BubbleGesture.Action.ENTER_HIDE -> if (state == State.IDLE) { ui.setDrag(BubbleView.Drag.OVER_HIDE); haptic(false) }
                        BubbleGesture.Action.LEAVE_HIDE -> if (state == State.IDLE) ui.setDrag(BubbleView.Drag.MOVING)
                        else -> onGesture(a)
                    }
                    if (dragging) {
                        dropCx = startCx + e.rawX - downX
                        dropBy = startBy + e.rawY - downY
                        placeWindow(dropCx, dropBy)
                        relayout()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    main.removeCallbacks(holdCheck)
                    ui.press(false)
                    when (val a = gesture.up(t, e.rawX, e.rawY)) {
                        BubbleGesture.Action.TAP -> view.performClick()   // runs onTapIcon()
                        BubbleGesture.Action.HIDE -> if (state == State.IDLE) hideForAnHour() else endDrag()
                        BubbleGesture.Action.DRAG_END -> endDrag()
                        else -> onGesture(a)
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    main.removeCallbacks(holdCheck)
                    ui.press(false)
                    val a = gesture.cancel()
                    if (a == BubbleGesture.Action.DRAG_END) endDrag() else onGesture(a)
                }
            }
            true
        }
    }

    private fun onGesture(a: BubbleGesture.Action) {
        when (a) {
            BubbleGesture.Action.HOLD_START -> if (state == State.IDLE) begin(hold = true)
            BubbleGesture.Action.HOLD_END -> if (state == State.LISTENING) finish()
            // A slow tap: carry on hands-free. The notes that replace "Listening" (edit, crash) stay.
            BubbleGesture.Action.LATCH -> if (state == State.LISTENING && readyMessage.isNotEmpty()) {
                readyMessage = "Listening…"
                if (!waitingForMic) setBubble(readyMessage, announce = false)
            }
            else -> {}
        }
    }

    private fun endDrag() {
        dragging = false
        ui.setDrag(BubbleView.Drag.NONE)
        // Save where the finger put the disc (kept on screen at the disc's own size), not the window's clamped
        // spot: a note shown at that moment may make the window wider than the disc for a frame.
        val dm = realMetrics()
        val half = dp(ICON) / 2f
        val cx = dropCx.coerceIn(half, dm.widthPixels - half)
        val by = dropBy.coerceIn(dp(ICON).toFloat(), dm.heightPixels.toFloat())
        prefs.saveOverlayPos(imeTop() != null, cx / dm.widthPixels, by / dm.heightPixels)
        placeWindow(cx, by)
        relayout()
    }

    /** Dropped on the bottom edge: gone for an hour (Home in the app can bring it back). Its spot is not saved. */
    private fun hideForAnHour() {
        dragging = false
        ui.setDrag(BubbleView.Drag.NONE)
        haptic(true)
        prefs.bubbleHiddenUntil = Bubble.hideUntil(System.currentTimeMillis())
        // Drop any copy or undo offer: otherwise holding() keeps the bubble up and the offer comes back later.
        copyText = null
        holdUntil = 0L
        dropUndo()
        main.removeCallbacks(expireCopy)
        setBubble("")
        main.removeCallbacks(hideRunnable)
        hide()
    }

    /** A short tick under the finger; [confirm] for "done" moments. Follows the phone's touch-feedback setting. */
    private fun haptic(confirm: Boolean) {
        if (!::ui.isInitialized) return
        val c = if (confirm && Build.VERSION.SDK_INT >= 30) android.view.HapticFeedbackConstants.CONFIRM
        else android.view.HapticFeedbackConstants.KEYBOARD_TAP
        ui.center.performHapticFeedback(c)
    }

    /** The note above the bubble. [icon] marks a tappable offer (undo, copy). */
    private fun setBubble(text: String, autoClearMs: Long = 0, icon: Glyph.Kind? = null, announce: Boolean = true) {
        main.removeCallbacks(clearBubble)
        // Screen readers read notes out. Never the live words: that speech would go straight into the microphone.
        ui.note.accessibilityLiveRegion =
            if (announce) View.ACCESSIBILITY_LIVE_REGION_POLITE else View.ACCESSIBILITY_LIVE_REGION_NONE
        ui.setMessage(text, icon)
        if (autoClearMs > 0) main.postDelayed(clearBubble, readingTime(autoClearMs))
        relayout()
    }

    /** Longer if the user asked Android for more time to read and act on messages. */
    private fun readingTime(ms: Long): Long {
        if (Build.VERSION.SDK_INT < 29) return ms
        val am = getSystemService(AccessibilityManager::class.java) ?: return ms
        return am.getRecommendedTimeoutMillis(ms.toInt(),
            AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS).toLong()
    }

    /** Idle: the disc. Listening: [ cancel | waveform 0:07 | done ]. Working: [ cancel | ripple ]. */
    private fun applyState() {
        ui.setMode(when (state) {
            State.IDLE -> BubbleView.Mode.IDLE
            State.LISTENING -> BubbleView.Mode.LISTENING
            State.WORKING -> BubbleView.Mode.WORKING
        })
        main.removeCallbacks(clockTick)
        if (state == State.LISTENING) main.post(clockTick)
        relayout()
    }

    // ---------- focus tracking ----------
    private fun findEditable(): AccessibilityNodeInfo? {
        return try {
            // The window the user is in comes first: in split screen both apps can have a focused box.
            val apps = windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                .sortedWith(compareByDescending<AccessibilityWindowInfo> { it.isFocused }.thenByDescending { it.isActive })
            for (w in apps) {
                val f = w.root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                if (f != null && f.isEditable) return f
            }
            rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable }
        } catch (_: Exception) { null }
    }

    private fun hasSelection(n: AccessibilityNodeInfo) =
        n.textSelectionStart >= 0 && n.textSelectionStart != n.textSelectionEnd

    private fun refresh() {
        if (state != State.IDLE) { if (shown) show(); return }
        if (Bubble.hiddenNow(prefs.bubbleHiddenUntil, System.currentTimeMillis()) && !holding()) {
            main.removeCallbacks(hideRunnable)
            hide()   // hidden for an hour by the user; Home has "Show it again"
            return
        }
        val node = findEditable()
        if (node != null) {
            target = node
            show()
        } else if (holding()) {
            if (shown) show()   // the copy offer is showing: stay up until it expires
        } else {
            main.removeCallbacks(hideRunnable)
            main.postDelayed(hideRunnable, 400)
        }
    }

    // ---------- tap flow ----------
    /** Tap the icon to start; tap ✓ (or the icon again) to finish. */
    private fun onTapIcon() {
        when (state) {
            State.IDLE -> begin()
            State.LISTENING -> if (!justStarted()) finish()
            State.WORKING -> {}
        }
    }

    /** The second half of a double tap lands on the bar that just opened: it must not end the dictation. */
    private fun justStarted() = System.currentTimeMillis() - listenStartMs in 0 until DOUBLE_TAP_MS

    /** [hold]: started by press-and-hold, so letting go types it. */
    private fun begin(hold: Boolean = false) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            setBubble("Microphone not allowed. Opening OpenFlow…", 3000)
            startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val node = findEditable() ?: target
        if (node == null) { setBubble("Tap a text field first", 2000); return }
        target = node
        if (isSecret(node)) { setBubble("OpenFlow doesn't type into password fields", 3000); return }
        pkg = node.packageName?.toString() ?: ""
        generation++                       // results of any earlier dictation are now stale
        expectedField = fieldRef(node)     // results of this one may only go into this very field
        // With text selected and an API key set, speaking is an instruction ("make this more formal").
        val editing = hasSelection(node) && prefs.aiReady()
        mode = if (editing) "edit" else "dictate"
        pendingSelection = if (editing) selectedText(node) else ""
        dropUndo()
        copyText = null
        holdUntil = 0L
        cutNote = null
        main.removeCallbacks(expireCopy)
        state = State.LISTENING
        engine?.cancel()   // never let an older engine deliver into this dictation
        var spec = localSpec()
        var note: String? = null
        if (spec != null && LocalSpeech.loadCrashed(this, spec)) {
            // Loading this model killed the app last time (usually not enough memory): don't try again silently.
            note = "${spec.title} didn't load last time. Using the phone's recognizer."
            spec = null
        }
        engine = if (spec != null) LocalDictation(applicationContext, this, spec)
        else Dictation(this, this)
        listenStartMs = System.currentTimeMillis()
        spokenSeconds = 0.0
        heard = ""                   // the speech model's raw text for this dictation
        // A crash note or the edit prompt matters more than the hold hint, so the hint never replaces them.
        // The bubble says "Listening" and buzzes only once the microphone is open, so no first words are lost.
        readyMessage = when {
            note != null || editing -> ""   // these stay up: they matter more
            hold -> "Listening. Let go to type it"
            else -> "Listening…"
        }
        waitingForMic = true
        setBubble(note ?: if (editing) "Say how to change the selected text" else "Starting…")
        applyState()
        if (!shown || leaving) show()   // tapped while fading out: never record without the bubble on screen
        engine?.start()
    }

    private fun finish() {
        if (state != State.LISTENING) return
        haptic(true)
        spokenSeconds = (System.currentTimeMillis() - listenStartMs) / 1000.0   // before any transcribing
        state = State.WORKING   // the voice bars settle into the writing ripple
        setBubble(if (engine is LocalDictation) "Transcribing…" else "Working…")
        applyState()
        engine?.stop()
    }

    /** ✕ while listening or while working: nothing from this dictation is typed afterwards. */
    private fun abort() {
        generation++
        engine?.cancel()
        engine = null
        if (::ui.isInitialized) idle()
    }

    private fun isSecret(n: AccessibilityNodeInfo) = Passwords.isSecret(n.isPassword, n.inputType)

    private fun fieldRef(n: AccessibilityNodeInfo) =
        FieldRef(n.windowId, n.packageName?.toString() ?: "", n.hashCode(), isSecret(n))

    /**
     * The field this dictation ([gen]) may read or write now: the same field in the same app as at the start,
     * not a password field, and the dictation not cancelled or replaced. Otherwise null (with a short message,
     * except for a stale result, which is dropped silently).
     */
    private fun guardedTarget(gen: Int, onRefused: (WriteVerdict) -> Unit): AccessibilityNodeInfo? {
        val node = currentField()
        val v = WriteGuard.check(gen, generation, expectedField, node?.let { fieldRef(it) })
        if (v == WriteVerdict.OK) return node
        onRefused(v)
        return null
    }

    /** The focused text box, or the remembered one if it still exists. */
    private fun currentField(): AccessibilityNodeInfo? =
        findEditable() ?: target?.takeIf { try { it.refresh() } catch (_: Exception) { false } }

    /**
     * A finished result could not be typed. Keep what the user said (their own words, never anything read from a
     * box) in history if it's on, and offer it to copy; the overlay stays up while the offer shows.
     * [dictation] is false for voice edits, which are not kept in history.
     */
    private fun refuse(v: WriteVerdict, text: String, dictation: Boolean) {
        val r = WriteGuard.refusal(v, prefs.historyEnabled) ?: return   // stale: the user cancelled or moved on
        if (dictation && r.keepInHistory && text.isNotBlank()) {
            val ctx = applicationContext
            val entry = HistoryEntry(System.currentTimeMillis(), text, pkg, spokenSeconds, heard)
            Thread { try { History.open(ctx).add(entry) } catch (_: Throwable) {} }.start()
        }
        if (!r.offerCopy || text.isBlank()) { idle(WriteGuard.message(v) ?: "", 3500); return }
        offerCopy(text, r.message)
    }

    private fun offerCopy(text: String, message: String) {
        // Recording also ends when the screen goes off: the offer must still be there when the user is back.
        val awake = (getSystemService(POWER_SERVICE) as android.os.PowerManager).isInteractive
        val time = if (awake) readingTime(COPY_OFFER_MS) else 10 * 60_000L
        copyText = text
        holdUntil = android.os.SystemClock.uptimeMillis() + time
        main.removeCallbacks(expireCopy)
        main.postDelayed(expireCopy, time)
        idle(message, icon = Glyph.Kind.COPY)
        if (!shown || leaving) show()
    }

    /** The app would not let us write: keep the words (history if on) and offer them to copy. */
    private fun writeFailed(text: String, dictation: Boolean) {
        if (dictation && prefs.historyEnabled) {
            val ctx = applicationContext
            val entry = HistoryEntry(System.currentTimeMillis(), text.trim(), pkg, spokenSeconds, heard)
            Thread { try { History.open(ctx).add(entry) } catch (_: Throwable) {} }.start()
        }
        offerCopy(text.trim(), "This app didn't accept the text. Tap to copy it")
    }

    private fun copyOffered() {
        val text = copyText ?: return
        copyText = null
        holdUntil = 0L
        main.removeCallbacks(expireCopy)
        val ok = try {
            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("OpenFlow", text)
            // Keeps dictated words out of Android 13's on-screen clipboard preview.
            clip.description.extras = android.os.PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
            cm.setPrimaryClip(clip)
            true
        } catch (_: Exception) { false }
        setBubble(if (ok) "Copied" else "Couldn't copy", 1500)
        main.postDelayed({ refresh() }, 1600)
    }

    private fun idle(message: String = "", clearMs: Long = 0, icon: Glyph.Kind? = null) {
        state = State.IDLE
        applyState()
        setBubble(message, clearMs, icon)
    }

    // ---------- Dictation.Callback ----------
    private var waitingForMic = false
    private var readyMessage = ""

    override fun onReady() {
        if (!waitingForMic || state != State.LISTENING) return
        waitingForMic = false
        haptic(false)
        if (readyMessage.isNotEmpty()) setBubble(readyMessage, announce = false)
    }

    override fun onLevel(level: Float) { wave.push(level) }

    override fun onPartial(text: String) { if (state == State.LISTENING) setBubble(text.takeLast(120), announce = false) }

    /** Why this dictation ended early; shown with the text, or alone if nothing was heard. */
    private var cutNote: String? = null

    override fun onAutoStop(reason: String) {
        if (state != State.LISTENING) return
        cutNote = reason
        finish()
    }

    override fun onCutShort(text: String, reason: String) {
        cutNote = reason
        if (state == State.LISTENING) {   // same steps as finish(), but the engine is already done
            spokenSeconds = (System.currentTimeMillis() - listenStartMs) / 1000.0
            state = State.WORKING
            applyState()
        }
        onFinal(text)
    }

    override fun onHeard(report: String) { heard = report }

    /** Any engine error ends the dictation: the engine (and its microphone) is stopped and dropped. */
    override fun onError(message: String) {
        generation++
        engine?.cancel()
        engine = null
        idle(message, 3500)
    }

    override fun onFinal(text: String) {
        val cut = cutNote
        cutNote = null
        if (text.isBlank()) { idle(cut ?: "Didn't catch that", if (cut != null) 3500 else 2000); return }
        val gen = generation
        val eng = engine
        // Optional: Groq's Whisper on the same recording. The on-device text is the fallback for any failure.
        // Skipped when the phone heard nothing (cloud Whisper invents words in silence) or the audio is too big.
        if (mode == "dictate" && eng is LocalDictation && prefs.cloudTranscriptionReady()) {
            setBubble("Transcribing…")
            val key = prefs.groqKey
            Thread {
                val (chosen, note) = try {
                    val audio = eng.recorded()   // a copy of up to ~19 MB: made here, not on the main thread
                    if (audio.isEmpty() || !CloudAi.canUpload(audio.size)) text to null
                    else CloudAi.choose(text, Groq().transcribe(key, audio))
                } catch (t: Throwable) {          // out of memory included: keep the on-device text
                    CloudAi.choose(text, CloudResult.Failed(t.javaClass.simpleName))
                }
                main.post { if (gen == generation && state == State.WORKING) handleDictation(chosen, cut ?: note, gen) }
            }.start()
            return
        }
        if (mode == "edit" && cut != null) { idle("$cut. Nothing was changed", 3500); return }
        if (mode == "edit") handleEdit(text, gen) else handleDictation(text, cut, gen)
    }

    // ---------- text handling ----------
    /** The real text in the box. A grey hint ("Message") counts as empty. */
    private fun fieldText(n: AccessibilityNodeInfo): String {
        val raw = n.text?.toString() ?: return ""
        return if (Placeholder.isHint(raw, n.hintText?.toString(), n.isShowingHintText,
                n.textSelectionStart, n.textSelectionEnd, prefs.placeholders())) "" else raw
    }

    private fun selection(n: AccessibilityNodeInfo): Pair<Int, Int> {
        val len = fieldText(n).length
        var s = n.textSelectionStart
        var e = n.textSelectionEnd
        if (s < 0 || e < 0) { s = len; e = len }
        if (s > e) { val t = s; s = e; e = t }
        return s.coerceIn(0, len) to e.coerceIn(0, len)
    }

    private fun selectedText(n: AccessibilityNodeInfo): String {
        val (s, e) = selection(n)
        return fieldText(n).substring(s, e)
    }

    private fun handleDictation(text: String, note: String?, gen: Int) {
        val style = prefs.styleFor(pkg)
        val dict = prefs.dictionary()
        val vocab = prefs.vocabulary()
        // Cleanup uses only what was said and the settings, nothing from the box.
        val result = Cleanup.process(text, dict, prefs.snippets(), style, prefs.spoken, vocab, prefs.pressEnter,
            email = Styles.categoryOf(pkg) == AppCategory.EMAIL)
        val cleaned = result.text
        val submit = result.submit
        val protectedWords = Cleanup.protectedWords(dict, emptyMap(), vocab)
        fun versionsOf(clean: String, before: String) =
            if (!prefs.showVersions || submit) emptyList()
            else Versions.of(text, clean) { ContextFit.fit(it, before, protectedWords) }
        // Checked before the field is read (its text may go to the cloud as context) and again before writing.
        val node = guardedTarget(gen) { v -> refuse(v, cleaned, dictation = true) } ?: return
        val (s, _) = selection(node)
        val before = fieldText(node).substring(0, s).takeLast(300)

        if (cleaned.isEmpty()) {
            if (!submit) { idle("Didn't catch that", 2000); return }
            val msg = WriteGuard.enterMessage(Build.VERSION.SDK_INT, pressImeEnter(node))
            idle(msg ?: "", if (msg != null) 3000 else 0)
            return
        }
        if (prefs.polish && prefs.aiReady()) {
            setBubble("Polishing…")
            val ctx = if (prefs.sendContext) before else null
            Thread {
                val r = try { Llm.polish(cleaned, style, ctx, prefs) } catch (t: Throwable) { CloudResult.Failed(t.javaClass.simpleName) }
                val (polished, polishNote) = CloudAi.choose(cleaned, r)
                main.post {
                    if (gen == generation) insert(ContextFit.fit(polished, before, protectedWords), submit, note ?: polishNote, gen, versionsOf(polished, before))
                }
            }.start()
        } else {
            insert(ContextFit.fit(cleaned, before, protectedWords), submit, note, gen, versionsOf(cleaned, before))
        }
    }

    /** "press enter": the keyboard's enter / send action. Only Android 11+ lets an accessibility service do this. */
    private fun pressImeEnter(node: AccessibilityNodeInfo): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        return try {
            node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        } catch (_: Exception) { false }
    }

    private fun handleEdit(instruction: String, gen: Int) {
        if (!prefs.aiReady()) { idle("Choose an AI provider and add your key in the OpenFlow app first", 4000); return }
        setBubble("Editing…")
        val selection = pendingSelection
        Thread {
            val result = try { Llm.edit(selection, instruction, prefs) } catch (t: Throwable) { CloudResult.Failed(t.javaClass.simpleName) }
            main.post {
                if (gen != generation) return@post
                when (result) {
                    is CloudResult.RateLimited -> idle("Free limit reached. Try again later", 3500)
                    !is CloudResult.Ok -> idle("The AI didn't answer. Check internet and your key", 4000)
                    else -> {
                        val node = guardedTarget(gen) { v -> refuse(v, result.text, dictation = false) } ?: return@post
                        // Moved the cursor while the AI was working: don't write over something else.
                        if (selectedText(node) != selection) offerCopy(result.text, "The selection changed. Tap to copy the edit")
                        else if (replaceSelection(node, result.text)) idle()
                        else writeFailed(result.text, dictation = false)
                    }
                }
            }
        }.start()
    }

    private fun replaceSelection(node: AccessibilityNodeInfo, text: String): Boolean {
        val cur = fieldText(node)
        val (s, e) = selection(node)
        val out = cur.substring(0, s) + text + cur.substring(e)
        return setText(node, out, s + text.length)
    }

    private fun insert(text: String, submit: Boolean, note: String?, gen: Int, versions: List<Versions.Option>) {
        // Never into another field, app or a password box; the text is then kept and offered to copy.
        val node = guardedTarget(gen) { v -> refuse(v, text.trim(), dictation = true) } ?: return
        val start = selection(node).first
        if (!replaceSelection(node, text)) { writeFailed(text, dictation = true); return }
        recordDictation(text)
        undoField = fieldRef(node)
        var message = note
        if (submit) {
            val enterMsg = WriteGuard.enterMessage(Build.VERSION.SDK_INT, pressImeEnter(node))
            if (enterMsg == null) { idle(note ?: "", if (note != null) 3000 else 0); return }
            message = if (note != null) "$note · $enterMsg" else enterMsg
        }
        undoStart = start
        undoText = text
        main.removeCallbacks(expireUndo)
        versionOptions = if (versions.size > 1) versions else emptyList()
        main.postDelayed(expireUndo, readingTime(if (versionOptions.isEmpty()) 6000 else VERSIONS_MS))
        offerVersions(Version.CLEAN)
        idle(if (message != null) "$message · Tap to undo" else "Typed. Tap to undo", icon = Glyph.Kind.UNDO)
    }

    /** Stats (counts only) always; the text itself only when history is on. Stored on this phone only. */
    private fun recordDictation(text: String) {
        val seconds = spokenSeconds
        val app = pkg
        val keepText = prefs.historyEnabled
        val raw = heard
        prefs.saveStats(Stats.record(prefs.stats(), text, seconds, java.time.LocalDate.now()))
        if (!keepText) return
        val ctx = applicationContext
        Thread {
            try { History.open(ctx).add(HistoryEntry(System.currentTimeMillis(), text, app, seconds, raw)) } catch (_: Exception) {}
        }.start()
    }

    /** Swaps the text just typed for another version of it, if it is still exactly where we put it. */
    private fun pickVersion(v: Version) {
        val old = undoText ?: return
        val new = versionOptions.firstOrNull { it.version == v }?.text ?: return
        val node = currentField()
        if (node == null || !WriteGuard.sameField(undoField, fieldRef(node))) {
            dropUndo()
            setBubble("Can't change it here", 1500)
            return
        }
        val swapped = Versions.swap(fieldText(node), undoStart, old, new)
        if (swapped == null) {
            dropUndo()
            setBubble("Can't change it: you've typed since", 2000)
            return
        }
        val ok = new == old || setText(node, swapped, undoStart + new.length)
        if (!ok) { setBubble("This app didn't accept the change", 2000); return }
        haptic(false)
        undoText = new
        offerVersions(v)
        main.removeCallbacks(expireUndo)
        main.postDelayed(expireUndo, readingTime(VERSIONS_MS))
        setBubble("${v.label}. Tap to undo", icon = Glyph.Kind.UNDO)
    }

    private fun setText(node: AccessibilityNodeInfo, text: String, cursor: Int): Boolean {
        val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        })
        if (ok) node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
        })
        return ok
    }

    /** Removes the last dictation if it is still exactly where we put it. */
    private fun undo() {
        val s = undoText ?: return
        val node = currentField()
        if (node == null || !WriteGuard.sameField(undoField, fieldRef(node))) {
            // Only in the box the text went into, and never in a password box.
            setBubble("Can't undo here", 1500)
            dropUndo()
            return
        }
        val cur = fieldText(node)
        if (undoStart >= 0 && cur.startsWith(s, undoStart)) {
            val out = cur.removeRange(undoStart, undoStart + s.length)
            node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, out)
            })
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, undoStart)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, undoStart)
            })
            setBubble("Removed last dictation", 1500)
        } else {
            setBubble("Can't undo: you've typed since", 1500)
        }
        dropUndo()
    }

    companion object {
        /** Press this long without moving to talk while holding. */
        const val HOLD_MS = 350L
        /** A quick tap may slide this far and still be a tap. */
        const val TAP_TRAVEL_DP = 24
        const val DOUBLE_TAP_MS = 500L
        /** Dropping the bubble with the finger in this strip at the bottom of the screen hides it for an hour. */
        const val HIDE_ZONE_DP = 112
        /** ...but only after the finger has travelled at least this far down from where the press began. */
        const val HIDE_TRAVEL_DP = 96
    }
}
