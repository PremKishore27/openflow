package com.openflow.android

import android.app.AlertDialog
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.format.DateFormat
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.time.LocalDate
import java.time.ZoneId

/** Home: is the bubble ready, your numbers in one sentence, a box to try it, and your recent dictations. */
class HomeScreen(a: SettingsActivity) : Screen(a) {
    override val bandOnTop = true
    private val band = LinearLayout(a)
    private val disc = LogoView(a)
    private val title = kit.text("OpenFlow", Role.DISPLAY, p.onLabel)
    private val status = kit.text("", Role.BODY, p.onLabel)
    private val speechLine = kit.text("", Role.SMALL, p.labelSub)
    private val bandButton = kit.button("Finish setup") { onBandButton() }
    private val notices = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val numbers = kit.text("", Role.LEAD).apply { setPadding(kit.dp(24), kit.dp(24), kit.dp(24), 0) }
    private val tryField = kit.field("Tap here, then tap the bubble and speak", "", 3)
    private lateinit var historySwitch: Switch
    private val historyNote = kit.text("", Role.SMALL, p.sub)
    private val clearButton = kit.button("Clear", Kit.ButtonStyle.TEXT) { confirmClear() }
    private val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private var entries: List<HistoryEntry> = emptyList()
    @Volatile private var loading = false

    override val view: View = build()

    private fun build(): View {
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, kit.dp(32)) }

        band.apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.label)
            setPadding(kit.dp(24), kit.dp(20), kit.dp(20), kit.dp(24))
        }
        val head = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val words = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            addView(title)
            addView(status, LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(6) })
            addView(speechLine, LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(4) })
        }
        head.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
        disc.hollowColor = p.onLabel
        disc.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        head.addView(disc, LinearLayout.LayoutParams(kit.dp(84), kit.dp(84)).apply { marginStart = kit.dp(16) })
        band.addView(head)
        // On the yellow band the button is always ink on yellow's opposite: black with white text.
        bandButton.setTextColor(0xFFFFFFFF.toInt())
        bandButton.background = kit.ripple(kit.pill(p.onLabel), kit.pill(-1))
        band.addView(bandButton, LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(16) })
        col.addView(band)

        col.addView(notices)
        col.addView(numbers)

        col.addView(kit.section("Try it here"))
        col.addView(tryField, kit.cardParams())

        val header = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(kit.dp(24), kit.dp(28), kit.dp(12), kit.dp(2))
        }
        header.addView(kit.text("Recent", Role.HEADING).apply { accessibilityHeading() }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(kit.text("Keep history", Role.SMALL, p.sub))
        historySwitch = kit.switch(prefs.historyEnabled) { on -> setHistory(on) }.apply {
            contentDescription = "Keep history of past dictations"
        }
        header.addView(historySwitch, LinearLayout.LayoutParams(-2, -2).apply { marginStart = kit.dp(4) })
        col.addView(header)

        val noteRow = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(kit.dp(24), 0, kit.dp(8), kit.dp(8))
            addView(historyNote, LinearLayout.LayoutParams(0, -2, 1f))
            addView(clearButton)
        }
        col.addView(noteRow)
        col.addView(list, kit.cardParams())

        return ScrollView(a).apply {
            setBackgroundColor(p.ground)
            isFillViewport = true
            addView(col)
        }
    }

    override fun applyInsets(top: Int) {
        band.setPadding(kit.dp(24), top + kit.dp(20), kit.dp(20), kit.dp(24))
    }

    override fun onShow() {
        refreshBand()
        refreshNotices()
        refreshNumbers()
        historySwitch.isChecked = prefs.historyEnabled
        loadHistory()
    }

    override fun tick() { refreshBand() }

    private fun stepsLeft() = listOf(a.micAllowed(), a.serviceOn()).count { !it }

    private fun refreshBand() {
        val left = stepsLeft()
        val hidden = Bubble.hiddenNow(prefs.bubbleHiddenUntil, System.currentTimeMillis())
        when {
            left > 0 -> {
                disc.look = LogoView.Look.HOLLOW
                status.text = if (left == 1) "One setup step left before the bubble can appear." else "A few setup steps left before the bubble can appear."
                bandButton.text = "Finish setup"
                bandButton.visibility = View.VISIBLE
            }
            hidden -> {
                disc.look = LogoView.Look.RESTING
                status.text = "The bubble is hidden until ${clock(prefs.bubbleHiddenUntil)}."
                bandButton.text = "Show it again"
                bandButton.visibility = View.VISIBLE
            }
            else -> {
                disc.look = LogoView.Look.READY
                status.text = "Ready. Tap any text box and the bubble appears."
                bandButton.visibility = View.GONE
            }
        }
        val spec = Models.byId(prefs.localModel)
        speechLine.text = when {
            prefs.useLocal && ModelDownloader.running && ModelDownloader.activeId == spec.id ->
                "Speech model downloading: ${ModelDownloader.doneBytes * 100 / ModelDownloader.totalBytes.coerceAtLeast(1)}%"
            prefs.useLocal && Models.isReady(a, spec) && !LocalSpeech.loadCrashed(a, spec) ->
                "Speech: ${spec.title}, on this phone" +
                    if (prefs.cloudTranscriptionReady()) ", recordings also sent to Groq" else ""
            prefs.onlineSpeech -> "Speech: Google's online recognizer (your voice goes to Google)"
            else -> "Speech: your phone's recognizer, asked to stay offline"
        }
    }

    private fun clock(ms: Long): String =
        java.time.Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime()
            .format(java.time.format.DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(a)) "HH:mm" else "h:mm a"))

    private fun onBandButton() {
        if (stepsLeft() > 0) a.showSetup()
        else { prefs.bubbleHiddenUntil = 0L; refreshBand(); a.toast(Bubble.BACK_MESSAGE) }
    }

    /** A model that crashed the app while loading gets a visible way back. */
    private fun refreshNotices() {
        notices.removeAllViews()
        val spec = Models.byId(prefs.localModel)
        if (prefs.useLocal && LocalSpeech.loadCrashed(a, spec)) {
            notices.addView(crashCard(a, kit, spec) { refreshNotices(); refreshBand() }, kit.cardParams(16))
        }
    }

    private fun refreshNumbers() {
        val parts = HomeText.statsParts(prefs.stats(), LocalDate.now())
        val sb = SpannableStringBuilder()
        for (part in parts) {
            val start = sb.length
            sb.append(part.text)
            if (part.strong) sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        numbers.text = sb
        numbers.setTextColor(if (parts.size == 1) p.sub else p.ink)
    }

    private fun setHistory(on: Boolean) {
        prefs.historyEnabled = on
        renderList()
    }

    private fun loadHistory() {
        if (loading) return
        loading = true
        val app = a.applicationContext
        Thread {
            val got = try { History.open(app).all() } catch (_: Exception) { emptyList() }
            a.runOnUiThread { loading = false; entries = got; renderList() }
        }.start()
    }

    private fun confirmClear() {
        AlertDialog.Builder(a)
            .setTitle("Clear history?")
            .setMessage("This deletes all ${entries.size} past dictations from this phone. Your numbers on Home stay.")
            .setPositiveButton("Clear") { _, _ ->
                val app = a.applicationContext
                Thread {
                    try { History.open(app).clear() } catch (_: Exception) {}
                    a.runOnUiThread { entries = emptyList(); renderList() }
                }.start()
            }
            .setNegativeButton("Keep", null)
            .show()
    }

    private fun renderList() {
        val on = prefs.historyEnabled
        historyNote.text = when {
            !on && entries.isNotEmpty() -> "History is off. New dictations are not kept; these stay until you clear them."
            !on -> "History is off. New dictations are not kept."
            entries.isEmpty() -> "On. Kept only on this phone, never sent."
            else -> "On. Kept only on this phone, newest ${History.MAX}. Tap one to copy it; hold to copy what was heard too."
        }
        clearButton.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
        list.removeAllViews()
        list.background = kit.rounded(p.surface, 16)
        if (entries.isEmpty()) {
            list.addView(kit.text(
                if (on) "Your dictations will show up here." else "Switch on Keep history to see your dictations here.",
                Role.BODY, p.sub
            ).apply { setPadding(kit.dp(16), kit.dp(20), kit.dp(16), kit.dp(20)) })
            return
        }
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val is24 = DateFormat.is24HourFormat(a)
        entries.take(50).forEachIndexed { i, e ->
            if (i > 0) kit.divider(list)
            list.addView(entryRow(e, now, zone, is24))
        }
        if (entries.size > 50) {
            kit.divider(list)
            list.addView(kit.text("${entries.size - 50} older dictations are kept but not shown.", Role.SMALL, p.sub)
                .apply { setPadding(kit.dp(16), kit.dp(14), kit.dp(16), kit.dp(14)) })
        }
    }

    private fun entryRow(e: HistoryEntry, now: Long, zone: ZoneId, is24: Boolean): View {
        val meta = "${appName(e.app)} · ${HomeText.whenLabel(e.time, now, zone, is24)}"
        val body = kit.text(e.text, Role.BODY).apply { maxLines = 4; ellipsize = TextUtils.TruncateAt.END }
        val sub = kit.text(meta, Role.SMALL, p.sub)
        return LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            minimumHeight = kit.dp(56)
            setPadding(kit.dp(16), kit.dp(14), kit.dp(16), kit.dp(14))
            addView(body)
            addView(sub, LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(6) })
            background = kit.ripple(null, android.graphics.drawable.ColorDrawable(-1))
            isClickable = true
            isFocusable = true
            contentDescription = "${e.text}. $meta. Tap to copy."
            setOnClickListener { a.copy(e.text) }
            if (e.heard.isNotEmpty()) setOnLongClickListener {
                a.copy("Typed:\n${e.text}\n\nHeard by the speech model:\n${e.heard}")
                true
            }
        }
    }

    private fun appName(pkg: String): String {
        if (pkg.isBlank()) return "An app"
        KNOWN[pkg]?.let { return it }
        return try {
            val pm = a.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.').replaceFirstChar { it.uppercaseChar() }
        }
    }

    companion object {
        /** Names for common apps (Android 11+ hides other apps' names from OpenFlow unless it asks for them). */
        val KNOWN = mapOf(
            "com.whatsapp" to "WhatsApp", "com.whatsapp.w4b" to "WhatsApp Business", "org.telegram.messenger" to "Telegram",
            "org.thoughtcrime.securesms" to "Signal", "com.google.android.apps.messaging" to "Messages",
            "com.samsung.android.messaging" to "Messages", "com.facebook.orca" to "Messenger", "com.instagram.android" to "Instagram",
            "com.discord" to "Discord", "com.Slack" to "Slack", "com.microsoft.teams" to "Teams",
            "com.google.android.apps.dynamite" to "Google Chat", "com.linkedin.android" to "LinkedIn",
            "com.google.android.gm" to "Gmail", "com.microsoft.office.outlook" to "Outlook", "ch.protonmail.android" to "Proton Mail",
            "com.google.android.keep" to "Keep", "com.samsung.android.app.notes" to "Samsung Notes",
            "com.android.chrome" to "Chrome", "com.openflow.android" to "OpenFlow", "com.openflow.android.preview" to "OpenFlow"
        )
    }
}

/** "This model didn't load last time", with Try again. Shared by Home and Settings. */
fun crashCard(a: SettingsActivity, kit: Kit, spec: ModelSpec, onCleared: () -> Unit): View {
    val p = kit.p
    val col = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL
        background = kit.rounded(p.warnBg, 16)
        setPadding(kit.dp(16), kit.dp(16), kit.dp(16), kit.dp(12))
    }
    val head = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
    head.addView(kit.glyphView(Glyph.Kind.WARN, p.warn))
    head.addView(LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL
        addView(kit.text("${spec.title} didn't load last time", Role.HEADING))
        addView(kit.text(
            "Probably not enough memory. OpenFlow is using your phone's own recognizer for now. " +
                "Try again, or pick a smaller model in Settings.",
            Role.SMALL, p.sub
        ), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(4) })
    }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = kit.dp(12) })
    col.addView(head)
    col.addView(kit.button("Try again", Kit.ButtonStyle.OUTLINE) {
        LocalSpeech.clearLoadCrash(a)
        a.toast("OpenFlow will try ${spec.title} on your next dictation")
        onCleared()
    }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(12); marginStart = kit.dp(36) })
    return col
}
