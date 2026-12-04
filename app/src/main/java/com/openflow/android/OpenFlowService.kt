package com.openflow.android

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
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
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * OpenFlow as ONE floating icon, in the style of Wispr Flow.
 *
 * The icon is the OpenFlow logo itself. Tap it: it starts listening and grows into a small bar  [ ✕ | waveform | ✓ ].
 * Tap ✓ and your words are typed into the focused text field, then the pill shrinks back to the icon.
 * Everything lives in a single small window above the keyboard.
 */
class OpenFlowService : AccessibilityService(), Dictation.Callback {
    private enum class State { IDLE, LISTENING, WORKING }

    private lateinit var prefs: Prefs
    private var engine: SpeechEngine? = null
    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())

    private lateinit var root: LinearLayout
    private lateinit var bubble: TextView
    private lateinit var cancel: TextView
    private lateinit var done: TextView
    private lateinit var center: FrameLayout
    private lateinit var logo: LogoView
    private lateinit var pill: LinearLayout
    private lateinit var wave: WaveformView
    private lateinit var params: WindowManager.LayoutParams
    private var shown = false
    private var dragging = false
    private var anchorCx = 0f     // where the icon's centre is, in screen pixels
    private var anchorBy = 0f     // where the bottom of the icon is, in screen pixels

    private var state = State.IDLE
    private var mode = "dictate"
    private var pendingSelection = ""
    private var generation = 0                 // +1 on every new dictation, cancel and error
    private var expectedField: FieldRef? = null
    private var listenStartMs = 0L
    private var spokenSeconds = 0.0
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
    private val expireUndo = Runnable { undoText = null; setBubble("") }

    private val ICON = 48

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ---------- lifecycle ----------
    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = Prefs(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        buildOverlay()
        preloadWhisper()
    }

    override fun onInterrupt() { abort() }

    override fun onUnbind(intent: Intent?): Boolean {
        abort()
        hide()
        return super.onUnbind(intent)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Whisper holds a few hundred MB; give it back when Android is short of memory. It reloads on the next use.
        if (level >= TRIM_MEMORY_RUNNING_LOW) LocalSpeech.release()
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
        generation++          // any result still on its way is now stale
        engine?.cancel()
        engine = null
        LocalSpeech.release()
        main.removeCallbacksAndMessages(null)
        if (::wm.isInitialized) hide()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::root.isInitialized) return
        main.removeCallbacks(refreshRunnable)
        main.postDelayed(refreshRunnable, 80)
    }

    // ---------- overlay UI (one window, one icon) ----------
    private fun capsule(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0x33FFFFFF)
    }

    private fun chip(label: String, bg: Int, onTap: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 17f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(bg) }
        layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
        visibility = View.GONE
        isSoundEffectsEnabled = false
        setOnClickListener { onTap() }
    }

    private fun buildOverlay() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        bubble = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            maxLines = 3
            maxWidth = dp(260)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = capsule(0xF21C1C1E.toInt(), 14)
            visibility = View.GONE
            isSoundEffectsEnabled = false
            setOnClickListener {
                when {
                    copyText != null -> copyOffered()
                    undoText != null -> undo()
                }
            }
        }
        root.addView(bubble, LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(8) })

        cancel = chip("✕", 0xFF3A3A3C.toInt()) { abort() }
        done = chip("✓", 0xFF30D158.toInt()) { finish() }
        logo = LogoView(this)
        wave = WaveformView(this).apply { visibility = View.GONE }
        center = FrameLayout(this).apply {
            contentDescription = "OpenFlow: tap to dictate"
            isSoundEffectsEnabled = false
            addView(logo, FrameLayout.LayoutParams(-1, -1))
            addView(wave, FrameLayout.LayoutParams(-1, dp(26), Gravity.CENTER))
            layoutParams = LinearLayout.LayoutParams(dp(ICON), dp(ICON))
            setOnClickListener { onTapIcon() }   // also what TalkBack triggers
            attachDragAndTap(this)
        }

        pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        pill.addView(cancel)
        pill.addView(center)
        pill.addView(done)
        root.addView(pill, LinearLayout.LayoutParams(-2, -2))

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START   // x = distance from the left, y = distance from the bottom
            x = dp(12)
            y = dp(96)
        }
        // When the icon grows into the bar (or the bubble appears), keep the icon where it was.
        root.addOnLayoutChangeListener { _, l, _, r, _, ol, _, or2, _ ->
            if (!dragging && shown && (r - l) != (or2 - ol)) { placeWindow(anchorCx, anchorBy); relayout() }
        }
        applyState()
    }

    private fun show() {
        main.removeCallbacks(hideRunnable)
        if (!dragging) applyPosition()
        if (!shown) {
            try { wm.addView(root, params); shown = true } catch (_: Exception) {}
        } else {
            try { wm.updateViewLayout(root, params) } catch (_: Exception) {}
        }
    }

    private fun hide() {
        if (shown) {
            try { wm.removeView(root) } catch (_: Exception) {}
            shown = false
        }
    }

    private fun relayout() {
        if (shown) try { wm.updateViewLayout(root, params) } catch (_: Exception) {}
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

    /** Puts the window so the icon's centre is at [cx] and its bottom at [by], kept fully on screen. */
    private fun placeWindow(cx: Float, by: Float) {
        val dm = realMetrics()
        val w = if (root.width > 0) root.width else dp(ICON)
        val h = if (root.height > 0) root.height else dp(ICON)
        params.x = (cx - w / 2f).toInt().coerceIn(0, maxOf(0, dm.widthPixels - w))
        params.y = (dm.heightPixels - by).toInt().coerceIn(0, maxOf(0, dm.heightPixels - h))
        anchorCx = params.x + w / 2f
        anchorBy = (dm.heightPixels - params.y).toFloat()
    }

    /** One finger: a tap starts or finishes dictation; dragging moves the icon anywhere on screen. */
    private fun attachDragAndTap(v: View) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startCx = 0f
        var startBy = 0f
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startCx = anchorCx; startBy = anchorBy
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && (dx * dx + dy * dy) > slop * slop) {
                        dragging = true
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    if (dragging) {
                        placeWindow(startCx + dx, startBy + dy)
                        relayout()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        dragging = false
                        val dm = realMetrics()
                        prefs.saveOverlayPos(imeTop() != null, anchorCx / dm.widthPixels, anchorBy / dm.heightPixels)
                    } else {
                        view.performClick()   // runs onTapIcon()
                    }
                }
                MotionEvent.ACTION_CANCEL -> dragging = false
            }
            true
        }
    }

    private fun setBubble(text: String, autoClearMs: Long = 0) {
        main.removeCallbacks(clearBubble)
        bubble.text = text
        bubble.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
        if (autoClearMs > 0) main.postDelayed(clearBubble, autoClearMs)
        relayout()
    }

    /** Idle: just the OpenFlow logo. Listening: it grows into  [ ✕ | waveform | ✓ ]. */
    private fun applyState() {
        val listening = state == State.LISTENING
        // ✕ also while working (transcribing, polishing): cancelling then drops the late result.
        cancel.visibility = if (listening || state == State.WORKING) View.VISIBLE else View.GONE
        done.visibility = if (listening) View.VISIBLE else View.GONE
        logo.visibility = if (listening) View.GONE else View.VISIBLE
        logo.alpha = if (state == State.WORKING) 0.55f else 1f
        wave.visibility = if (listening) View.VISIBLE else View.GONE
        pill.background = if (listening) capsule(0xF2151517.toInt(), 28) else null
        val pad = if (listening) dp(4) else 0
        pill.setPadding(pad, pad, pad, pad)
        (center.layoutParams as LinearLayout.LayoutParams).width = if (listening) dp(112) else dp(ICON)
        center.requestLayout()
        relayout()
    }

    // ---------- focus tracking ----------
    private fun findEditable(): AccessibilityNodeInfo? {
        return try {
            for (w in windows) {
                if (w.type != AccessibilityWindowInfo.TYPE_APPLICATION) continue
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
            State.LISTENING -> finish()
            State.WORKING -> {}
        }
    }

    private fun begin() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            setBubble("Microphone not allowed. Opening OpenFlow…", 3000)
            startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val node = findEditable() ?: target
        if (node == null) { setBubble("Tap a text field first", 2000); return }
        target = node
        if (node.isPassword) { setBubble("OpenFlow doesn't type into password fields", 3000); return }
        pkg = node.packageName?.toString() ?: ""
        generation++                       // results of any earlier dictation are now stale
        expectedField = fieldRef(node)     // results of this one may only go into this very field
        // With text selected and an API key set, speaking is an instruction ("make this more formal").
        val editing = hasSelection(node) && prefs.aiReady()
        mode = if (editing) "edit" else "dictate"
        pendingSelection = if (editing) selectedText(node) else ""
        undoText = null
        copyText = null
        holdUntil = 0L
        main.removeCallbacks(expireCopy)
        main.removeCallbacks(expireUndo)
        state = State.LISTENING
        wave.clear()
        engine?.cancel()   // never let an older engine deliver into this dictation
        var spec = localSpec()
        var note: String? = null
        if (spec != null && LocalSpeech.loadCrashed(this, spec)) {
            // Loading this model killed the app last time (usually not enough memory): don't try again silently.
            note = "${spec.title} didn't load last time. Using the phone's recognizer."
            spec = null
        }
        engine = if (spec != null) LocalDictation(applicationContext, this, spec, keepAudio = prefs.cloudTranscriptionReady())
        else Dictation(this, this)
        listenStartMs = System.currentTimeMillis()
        spokenSeconds = 0.0
        setBubble(note ?: if (editing) "Say how to change the selected text" else "Listening…")
        applyState()
        engine?.start()
    }

    private fun finish() {
        if (state != State.LISTENING) return
        spokenSeconds = (System.currentTimeMillis() - listenStartMs) / 1000.0
        state = State.WORKING
        wave.clear()
        setBubble(if (engine is LocalDictation) "Transcribing…" else "Working…")
        applyState()
        engine?.stop()
    }

    /** ✕ while listening or while working: nothing from this dictation is typed afterwards. */
    private fun abort() {
        generation++
        engine?.cancel()
        engine = null
        if (::wave.isInitialized) idle()
    }

    private fun fieldRef(n: AccessibilityNodeInfo) =
        FieldRef(n.windowId, n.packageName?.toString() ?: "", n.hashCode(), n.isPassword)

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
            val entry = HistoryEntry(System.currentTimeMillis(), text, pkg, spokenSeconds)
            Thread { try { History.open(ctx).add(entry) } catch (_: Throwable) {} }.start()
        }
        if (!r.offerCopy || text.isBlank()) { idle(WriteGuard.message(v) ?: "", 3500); return }
        copyText = text
        holdUntil = android.os.SystemClock.uptimeMillis() + COPY_OFFER_MS
        main.removeCallbacks(expireCopy)
        main.postDelayed(expireCopy, COPY_OFFER_MS)
        idle(r.message)
        if (!shown) show()
    }

    private fun copyOffered() {
        val text = copyText ?: return
        copyText = null
        holdUntil = 0L
        main.removeCallbacks(expireCopy)
        val ok = try {
            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("OpenFlow", text))
            true
        } catch (_: Exception) { false }
        setBubble(if (ok) "Copied" else "Couldn't copy", 1500)
        main.postDelayed({ refresh() }, 1600)
    }

    private fun idle(message: String = "", clearMs: Long = 0) {
        state = State.IDLE
        wave.clear()
        applyState()
        setBubble(message, clearMs)
    }

    // ---------- Dictation.Callback ----------
    override fun onLevel(level: Float) { wave.push(level) }

    override fun onPartial(text: String) { if (state == State.LISTENING) setBubble(text.takeLast(120)) }

    /** Any engine error ends the dictation: the engine (and its microphone) is stopped and dropped. */
    override fun onError(message: String) {
        generation++
        engine?.cancel()
        engine = null
        idle(message, 3500)
    }

    override fun onFinal(text: String) {
        if (text.isBlank()) { idle("Didn't catch that", 2000); return }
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
                main.post { if (gen == generation && state == State.WORKING) handleDictation(chosen, note, gen) }
            }.start()
            return
        }
        if (mode == "edit") handleEdit(text, gen) else handleDictation(text, null, gen)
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
        val result = Cleanup.process(text, dict, prefs.snippets(), style, prefs.spoken, vocab, prefs.pressEnter)
        val cleaned = result.text
        val submit = result.submit
        val protectedWords = Cleanup.protectedWords(dict, emptyMap(), vocab)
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
                    if (gen == generation) insert(ContextFit.fit(polished, before, protectedWords), submit, note ?: polishNote, gen)
                }
            }.start()
        } else {
            insert(ContextFit.fit(cleaned, before, protectedWords), submit, note, gen)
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
                    !is CloudResult.Ok -> idle("AI request failed", 3000)
                    else -> {
                        val node = guardedTarget(gen) { v -> refuse(v, result.text, dictation = false) } ?: return@post
                        if (replaceSelection(node, result.text)) idle() else idle("Couldn't write to the field", 3000)
                    }
                }
            }
        }.start()
    }

    private fun replaceSelection(node: AccessibilityNodeInfo, text: String): Boolean {
        val cur = fieldText(node)
        val (s, e) = selection(node)
        val out = cur.substring(0, s) + text + cur.substring(e)
        val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, out)
        })
        if (ok) node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, s + text.length)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, s + text.length)
        })
        return ok
    }

    private fun insert(text: String, submit: Boolean, note: String?, gen: Int) {
        // Never into another field, app or a password box; the text is then kept and offered to copy.
        val node = guardedTarget(gen) { v -> refuse(v, text.trim(), dictation = true) } ?: return
        val start = selection(node).first
        if (!replaceSelection(node, text)) { idle("Couldn't write to the field", 3000); return }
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
        main.postDelayed(expireUndo, 6000)
        idle(if (message != null) "$message · ↶ Tap to undo" else "↶ Tap to undo")
    }

    /** Stats (counts only) always; the text itself only when history is on. Stored on this phone only. */
    private fun recordDictation(text: String) {
        val seconds = spokenSeconds
        val app = pkg
        val keepText = prefs.historyEnabled
        prefs.saveStats(Stats.record(prefs.stats(), text, seconds, java.time.LocalDate.now()))
        if (!keepText) return
        val ctx = applicationContext
        Thread {
            try { History.open(ctx).add(HistoryEntry(System.currentTimeMillis(), text, app, seconds)) } catch (_: Exception) {}
        }.start()
    }

    /** Removes the last dictation if it is still exactly where we put it. */
    private fun undo() {
        val s = undoText ?: return
        val node = currentField()
        if (node == null || !WriteGuard.sameField(undoField, fieldRef(node))) {
            // Only in the box the text went into, and never in a password box.
            setBubble("Can't undo here", 1500)
            undoText = null
            main.removeCallbacks(expireUndo)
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
        undoText = null
        main.removeCallbacks(expireUndo)
    }
}
