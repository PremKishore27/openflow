package com.openflow.android

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * First run: the setup steps, in order, each opening the right Android screen, then the speech model download.
 * The current step is the yellow one; done steps keep a green check. Shown over the tabs until the microphone and
 * the service are on and the model is downloading, downloaded or turned down.
 */
class SetupScreen(a: SettingsActivity) : Screen(a) {
    private val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val steps = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val footer = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val finish = kit.button("Not now") { onMain() }
    private val skip = kit.button("Skip: use the phone's recognizer", Kit.ButtonStyle.TEXT) { a.prefs.modelSkipped = true; a.closeSetup() }
    private var shown = ""

    override val view: View = build()

    private fun build(): View {
        val disc = LogoView(a).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        col.addView(disc, LinearLayout.LayoutParams(kit.dp(64), kit.dp(64)))
        col.addView(kit.text("Set up OpenFlow", Role.DISPLAY).apply { accessibilityHeading() },
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(20) })
        col.addView(kit.text("Do these in order. Come back here after each.",
            Role.BODY, p.sub), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(8) })
        steps.background = kit.rounded(p.surface, 16)
        col.addView(steps, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(24) })
        col.addView(kit.text(
            "Why step 3? Android blocks apps installed from outside the Play Store from using accessibility until you " +
                "allow restricted settings. If step 2 lets you switch OpenFlow on straight away, skip step 3.",
            Role.SMALL, p.sub
        ), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(12) })
        col.addView(kit.text(
            "OpenFlow uses accessibility only to show its bubble and type your words into the box you are in. " +
                "It skips password boxes. Until you download a speech model, your voice goes to " +
                "Google's speech recognizer. Nothing goes to an AI service unless you add your own key in Settings.",
            Role.SMALL, p.sub
        ), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(8) })

        footer.apply {
            setBackgroundColor(p.ground)
            addView(finish, LinearLayout.LayoutParams(-1, -2))
            addView(skip, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(8) })
        }
        val scroll = ScrollView(a).apply {
            isFillViewport = true
            addView(col)
        }
        return LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.ground)
            isClickable = true   // the tabs underneath must not get taps
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(footer, LinearLayout.LayoutParams(-1, -2))
        }
    }

    fun applyInsets(top: Int, bottom: Int) {
        col.setPadding(kit.dp(24), top + kit.dp(32), kit.dp(24), kit.dp(24))
        footer.setPadding(kit.dp(24), kit.dp(12), kit.dp(24), bottom + kit.dp(16))
    }

    override fun onShow() = render()
    override fun tick() = render()

    /** The model is the one thing still to do. */
    private fun askForModel() = a.setupComplete() && a.modelMissing() && !ModelDownloader.running

    private fun download() {
        ModelDownloader.start(a, Models.byId(a.prefs.localModel))
        render()
    }

    private fun onMain() { if (askForModel()) download() else a.closeSetup() }

    private fun render() {
        val mic = a.micAllowed()
        val service = a.serviceOn()
        val spec = Models.byId(a.prefs.localModel)
        val ready = Models.isReady(a, spec)
        val busy = ModelDownloader.running && ModelDownloader.activeId == spec.id
        val percent = if (busy) (ModelDownloader.doneBytes * 100 / ModelDownloader.totalBytes.coerceAtLeast(1)).toInt() else -1
        val inUse = ready && a.prefs.useLocal && !LocalSpeech.loadCrashed(a, spec)
        val key = "$mic$service$ready$inUse$percent${ModelDownloader.error}"
        if (key == shown) return
        shown = key
        steps.removeAllViews()
        // Steps 2 and 3 have no state Android can tell us; they count as done once the overlay is on.
        val done = listOf(mic, service, service, service)
        val current = done.indexOfFirst { !it }
        // The side-by-side preview build is listed under its own name in Android's settings.
        val name = a.applicationInfo.loadLabel(a.packageManager).toString()
        val items = listOf(
            Triple("Allow the microphone", "So OpenFlow can hear you.", { a.askMic() }),
            Triple("Open Accessibility", "Find $name. Android may say it's a restricted setting. That's expected: come back for step 3.", { a.openAccessibility() }),
            Triple("Allow restricted settings", "In App info, tap the three dots in the top corner, then Allow restricted settings.", { a.openAppInfo() }),
            Triple("Turn on OpenFlow", "Back in Accessibility, open $name and switch it on.", { a.openAccessibility() })
        )
        items.forEachIndexed { i, (title, sub, action) ->
            if (i > 0) kit.divider(steps, 62)
            val status = when {
                done[i] && (i == 0 || i == 3) -> kit.text(if (i == 0) "Allowed" else "On", Role.LABEL, p.good)
                i == current -> kit.glyphView(Glyph.Kind.CHEVRON, p.ink)
                else -> null
            }
            val r = kit.row(title, sub, status, kit.stepBadge(i + 1, done[i], i == current)) { action() }
            r.view.gravity = Gravity.CENTER_VERTICAL
            r.view.contentDescription = "Step ${i + 1}: $title. ${if (done[i]) "Done." else sub}"
            steps.addView(r.view)
        }
        // Without the model speech goes to the less accurate phone recognizer, usually Google's.
        kit.divider(steps, 62)
        val title = "Download the speech model"
        val sub = when {
            inUse -> "Downloaded. Your voice stays on the phone."
            ready -> "Downloaded, but not in use. Check Speech in Settings."
            busy -> "Downloading: $percent%. You can carry on meanwhile."
            else -> ModelDownloader.error
                ?: "More accurate than the phone's recognizer, and your voice stays here. English only. ${spec.totalMb} MB, use Wi-Fi."
        }
        val status = if (inUse) kit.text("Ready", Role.LABEL, p.good) else null
        val r = kit.row(title, sub, status, kit.stepBadge(5, inUse, mic && service && !inUse)) {
            if (!ready && !ModelDownloader.running) download()
        }
        r.view.gravity = Gravity.CENTER_VERTICAL
        r.view.contentDescription = "Step 5: $title. $sub"
        steps.addView(r.view)
        val complete = mic && service
        val ask = askForModel()
        skip.visibility = if (ask) View.VISIBLE else View.GONE
        finish.text = when {
            !complete -> "Not now"
            ask && ModelDownloader.error != null -> "Try the download again"
            ask -> "Download the speech model (${spec.totalMb} MB)"
            busy -> "Carry on while it downloads"
            else -> "Done: start using OpenFlow"
        }
        finish.setTextColor(if (complete) p.onAccent else p.ink)
        finish.background = kit.ripple(if (complete) kit.pill(p.accent) else kit.pill(0, p.edge), kit.pill(-1))
    }
}
