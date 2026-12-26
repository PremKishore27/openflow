package com.openflow.android

import android.app.AlertDialog
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.util.Locale

/** Settings: speech model, optional cloud AI, typing, bubble, privacy, setup and about. */
class SettingsScreen(a: SettingsActivity) : Screen(a) {
    private val top = screenTitle(kit, "Settings", "What leaves your phone right now:")
    /** Plain sentence of what is sent where with the current settings (Privacy.summary), kept live by tick(). */
    private val privacyNow = kit.text("", Role.BODY, p.ink)
    private val modelBox = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val aiBox = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private lateinit var downloadRow: Kit.Row
    private lateinit var placeholders: EditText
    private var groqKey: EditText? = null
    private var anthropicKey: EditText? = null
    private var anthropicModel: EditText? = null
    private lateinit var historySwitch: Switch
    private lateinit var hideRow: Kit.Row
    private lateinit var updateRow: Kit.Row
    private var shownModelState = ""

    override val view: View = build()

    private fun build(): View {
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, kit.dp(40)) }
        col.addView(top)
        col.addView(privacyNow, LinearLayout.LayoutParams(-1, -2).apply { setMargins(kit.dp(24), kit.dp(4), kit.dp(24), 0) })

        col.addView(kit.section("Speech"))
        col.addView(modelBox, kit.cardParams())
        col.addView(kit.note("Download over Wi-Fi, once. After that, dictation needs no internet."))

        col.addView(kit.section("Cloud AI (optional)"))
        col.addView(aiBox, kit.cardParams())

        col.addView(kit.section("Typing"))
        val typing = kit.card()
        typing.addView(kit.switchRow("Spoken punctuation", "Say “comma”, “full stop”, “new line” or “bullet point”.", prefs.spoken) { prefs.spoken = it }.first.view)
        kit.divider(typing)
        typing.addView(kit.switchRow("Say “press enter” to send", "Say it at the very end of a message. Needs Android 11 or newer.", prefs.pressEnter) { prefs.pressEnter = it }.first.view)
        kit.divider(typing)
        typing.addView(kit.switchRow("Pick the version", "After typing, buttons on the bubble swap the text: Exact, Clean, Formal or Chill.", prefs.showVersions) { prefs.showVersions = it }.first.view)
        kit.divider(typing)
        typing.addView(kit.switchRow("Silence microphone beeps", "Mutes the phone's start and stop beeps while you dictate, then puts your volume back.", prefs.muteSounds) { prefs.muteSounds = it }.first.view)
        col.addView(typing, kit.cardParams())

        col.addView(kit.section("Grey hint text to ignore"))
        col.addView(kit.text(
            "Apps like WhatsApp show grey text such as “Message” in an empty box. OpenFlow treats it as empty, " +
                "so it doesn't type after it. Add the hint your app shows, one per line.",
            Role.SMALL, p.sub
        ).apply { setPadding(kit.dp(24), 0, kit.dp(24), kit.dp(12)) })
        placeholders = kit.field("Message", prefs.placeholdersText, 3)
        col.addView(placeholders, kit.cardParams())

        col.addView(kit.section("Bubble"))
        val bubble = kit.card()
        hideRow = kit.row("Hide the bubble for an hour", "You can also drag it to the bottom edge of the screen.", null) { toggleHidden() }
        bubble.addView(hideRow.view)
        kit.divider(bubble)
        bubble.addView(kit.row("Put the bubble back by the keyboard", "Drag it anywhere; this resets where it sits.", null) {
            prefs.resetOverlayPos()
            a.toast("Bubble position reset")
        }.view)
        col.addView(bubble, kit.cardParams())

        col.addView(kit.section("Privacy"))
        val privacy = kit.card()
        val (hRow, hSw) = kit.switchRow("Keep history", "", prefs.historyEnabled) { on -> prefs.historyEnabled = on; refreshHistoryText(hRowText) }
        historySwitch = hSw
        hRowText = hRow
        privacy.addView(hRow.view)
        kit.divider(privacy)
        privacy.addView(kit.row("Clear history", "Deletes every past dictation on this phone.", null) { confirmClearHistory() }.view)
        kit.divider(privacy)
        privacy.addView(kit.row("Reset numbers", "Starts the words, time saved and streak on Home from zero.", null) { confirmResetStats() }.view)
        col.addView(privacy, kit.cardParams())
        col.addView(kit.note("OpenFlow has no account, no ads and no tracking. It reads only the text box you are typing in, and never password boxes."))

        col.addView(kit.section("Setup"))
        val setup = kit.card()
        setup.addView(kit.row("Setup steps", "Microphone, accessibility and the overlay switch.", kit.glyphView(Glyph.Kind.CHEVRON, p.sub)) { a.showSetup() }.view)
        col.addView(setup, kit.cardParams())

        col.addView(kit.section("About"))
        val about = kit.card()
        val version = a.installedVersion()
        updateRow = kit.row("Check for updates", "Version $version", null) { checkForUpdates(version) }
        about.addView(updateRow.view)
        kit.divider(about)
        about.addView(kit.row("Source code and releases", "github.com/${Updates.REPO}", kit.glyphView(Glyph.Kind.CHEVRON, p.sub)) { a.openUrl(Updates.RELEASES_PAGE) }.view)
        CrashLog.read(a)?.let { report ->
            kit.divider(about)
            about.addView(kit.row("Copy last crash report", "Code lines only, nothing you said. Paste it into a bug report.",
                kit.glyphView(Glyph.Kind.COPY, p.sub)) {
                val cm = a.getSystemService(android.content.ClipboardManager::class.java)
                cm.setPrimaryClip(android.content.ClipData.newPlainText("OpenFlow crash", report))
                a.toast("Copied")
                CrashLog.clear(a)
            }.view)
        }
        kit.divider(about)
        about.addView(kit.row("Credits", credits(), null).view)
        col.addView(about, kit.cardParams())

        return ScrollView(a).apply {
            setBackgroundColor(p.ground)
            isFillViewport = true
            addView(col)
        }
    }

    private lateinit var hRowText: Kit.Row

    private fun credits() =
        "Speech by sherpa-onnx (Apache-2.0) and Whisper by OpenAI (MIT). " + (Models.PARAKEET.attribution ?: "")

    override fun applyInsets(top: Int) {
        this.top.setPadding(kit.dp(24), top + kit.dp(28), kit.dp(24), kit.dp(4))
    }

    private fun refreshPrivacy() {
        val s = Privacy.summary(Privacy.of(a, prefs))
        if (privacyNow.text.toString() != s) privacyNow.text = s
    }

    override fun onShow() {
        refreshPrivacy()
        renderModels()
        renderAi()
        historySwitch.isChecked = prefs.historyEnabled
        refreshHistoryText(hRowText)
        refreshHide()
    }

    override fun tick() {
        val state = modelState()
        if (state != shownModelState) renderModels() else refreshDownloadRow()
        refreshHide()
        refreshPrivacy()
    }

    override fun onLeave() {
        // Write only what changed, so leaving the screen never rewrites settings the user did not touch.
        placeholders.text.toString().let { if (it != prefs.placeholdersText) prefs.placeholdersText = it }
        groqKey?.text?.toString()?.let { if (it != prefs.groqKey) prefs.groqKey = it }
        anthropicKey?.text?.toString()?.let { if (it != prefs.apiKey) prefs.apiKey = it }
        anthropicModel?.text?.toString()?.ifBlank { "claude-haiku-5-5" }?.let { if (it != prefs.model) prefs.model = it }
    }

    private fun refreshHistoryText(r: Kit.Row) {
        r.subtitle.visibility = View.VISIBLE
        r.subtitle.text = if (prefs.historyEnabled)
            "On. Past dictations are kept only on this phone (newest ${History.MAX}). Switch off to stop keeping new ones."
        else "Off. New dictations are not kept. Earlier ones stay until you clear them. Your numbers on Home still count."
    }

    // ---------- speech models ----------
    private fun modelState(): String {
        val spec = Models.byId(prefs.localModel)
        return listOf(spec.id, prefs.useLocal, Models.isReady(a, spec), ModelDownloader.running, LocalSpeech.loadCrashed(a, spec)).joinToString()
    }

    private fun radio(on: Boolean): View = View(a).apply {
        background = if (on) LayerDrawable(arrayOf(
            GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(p.label) },
            InsetDrawable(GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(p.onLabel) }, kit.dp(7))
        )) else GradientDrawable().apply { shape = GradientDrawable.OVAL; setStroke(kit.dp(2), p.sub) }
        layoutParams = LinearLayout.LayoutParams(kit.dp(22), kit.dp(22))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun renderModels() {
        shownModelState = modelState()
        modelBox.removeAllViews()
        modelBox.background = kit.rounded(p.surface, 16)
        modelBox.addView(kit.switchRow("Use on-device speech", "Private and free. Works offline once a model is downloaded.", prefs.useLocal) {
            prefs.useLocal = it; renderModels()
        }.first.view)
        val chosen = Models.byId(prefs.localModel)
        for (spec in Models.all) {
            kit.divider(modelBox)
            val ready = Models.isReady(a, spec)
            val tag = if (ready) kit.text("Downloaded", Role.LABEL, p.good) else null
            val r = kit.row(spec.title, "${spec.blurb} · ${spec.totalMb} MB", tag, radio(spec.id == chosen.id)) {
                prefs.localModel = spec.id; renderModels()
            }
            r.view.contentDescription = "${spec.title}. ${spec.blurb}. ${spec.totalMb} megabytes." +
                (if (ready) " Downloaded." else "") + (if (spec.id == chosen.id) " Selected." else "")
            modelBox.addView(r.view)
            val extra = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(kit.dp(52), 0, kit.dp(16), kit.dp(12)) }
            if (Models.memoryAdvice(a, spec) == MemoryAdvice.WARN) {
                val gb = String.format(Locale.ENGLISH, "%.1f", Models.totalRam(a) / 1e9)
                extra.addView(warnLine("This phone reports $gb GB of memory. ${spec.title} may not load here; Whisper Small is the safer choice."))
            }
            spec.attribution?.let { extra.addView(kit.text(it, Role.SMALL, p.sub), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(4) }) }
            if (extra.childCount > 0) modelBox.addView(extra)
        }
        kit.divider(modelBox)
        downloadRow = kit.row("", "", null) { onDownloadTapped() }
        modelBox.addView(downloadRow.view)
        refreshDownloadRow()
        if (prefs.useLocal && LocalSpeech.loadCrashed(a, chosen)) {
            modelBox.addView(crashCard(a, kit, chosen) { renderModels() }, LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(kit.dp(12), 0, kit.dp(12), kit.dp(12))
            })
        }
        kit.divider(modelBox)
        modelBox.addView(kit.switchRow("Allow Google's online recognizer", "Only when no on-device model is ready. Sends your voice to Google.", prefs.onlineSpeech) {
            prefs.onlineSpeech = it
        }.first.view)
    }

    private fun warnLine(s: String) = LinearLayout(a).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(kit.glyphView(Glyph.Kind.WARN, p.warn, 18), LinearLayout.LayoutParams(kit.dp(18), kit.dp(18)).apply { topMargin = kit.dp(1) })
        addView(kit.text(s, Role.SMALL, p.warn), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = kit.dp(8) })
    }

    private fun refreshDownloadRow() {
        if (!::downloadRow.isInitialized) return
        val spec = Models.byId(prefs.localModel)
        val ready = Models.isReady(a, spec)
        val busy = ModelDownloader.running && ModelDownloader.activeId == spec.id
        val r = downloadRow
        r.subtitle.visibility = View.VISIBLE
        when {
            busy -> {
                val done = ModelDownloader.doneBytes
                val total = ModelDownloader.totalBytes.coerceAtLeast(1)
                r.title.text = "Downloading ${spec.title}: ${(done * 100 / total).toInt()}%"
                r.subtitle.text = "${done / 1_000_000} of ${total / 1_000_000} MB. You can leave this screen. Tap to stop."
                r.subtitle.setTextColor(p.sub)
            }
            ModelDownloader.running -> {
                r.title.text = "Another download is running"
                r.subtitle.text = "Wait for it to finish, then download ${spec.title}."
                r.subtitle.setTextColor(p.sub)
            }
            ready -> {
                r.title.text = "Delete ${spec.title}"
                r.subtitle.text = if (prefs.useLocal) "In use now, offline. Deleting frees ${spec.totalMb} MB." else "Switch on on-device speech above to use it. Deleting frees ${spec.totalMb} MB."
                r.subtitle.setTextColor(p.sub)
            }
            else -> {
                r.title.text = "Download ${spec.title}"
                val err = ModelDownloader.error
                r.subtitle.text = err ?: "${spec.totalMb} MB, one time. Use Wi-Fi."
                r.subtitle.setTextColor(if (err != null) p.warn else p.sub)
            }
        }
        r.title.setTextColor(if (ready && !busy) p.bad else p.ink)
    }

    private fun onDownloadTapped() {
        val spec = Models.byId(prefs.localModel)
        when {
            ModelDownloader.running && ModelDownloader.activeId == spec.id -> ModelDownloader.cancel()
            ModelDownloader.running -> {}
            Models.isReady(a, spec) -> AlertDialog.Builder(a)
                .setTitle("Delete ${spec.title}?")
                .setMessage("This frees ${spec.totalMb} MB. You can download it again later.")
                .setPositiveButton("Delete") { _, _ -> Models.delete(a, spec) { renderModels() } }
                .setNegativeButton("Keep", null)
                .show()
            Models.memoryAdvice(a, spec) == MemoryAdvice.WARN -> AlertDialog.Builder(a)
                .setTitle("${spec.title} may not fit")
                .setMessage("This phone reports ${String.format(Locale.ENGLISH, "%.1f", Models.totalRam(a) / 1e9)} GB of memory, " +
                    "and ${spec.title} needs about 6 GB. It may fail to load, and then OpenFlow uses your phone's own " +
                    "recognizer. Download ${spec.totalMb} MB anyway?")
                .setPositiveButton("Download anyway") { _, _ -> startDownload(spec) }
                .setNegativeButton("Cancel", null)
                .show()
            else -> startDownload(spec)
        }
        refreshDownloadRow()
    }

    private fun startDownload(spec: ModelSpec) {
        ModelDownloader.start(a, spec)
        refreshDownloadRow()
    }

    // ---------- cloud AI ----------
    private fun renderAi() {
        onLeave()   // keep anything typed into the key boxes before rebuilding them
        aiBox.removeAllViews()
        aiBox.background = kit.rounded(p.surface, 16)
        val provider = prefs.aiProvider
        val inner = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(kit.dp(16), kit.dp(16), kit.dp(16), kit.dp(12)) }
        inner.addView(kit.text("Send to", Role.LABEL, p.sub))
        val options = listOf(AiProvider.OFF to "Nobody", AiProvider.GROQ to "Groq", AiProvider.ANTHROPIC to "Anthropic")
        inner.addView(kit.chipGrid(options.map { it.second }, options.indexOfFirst { it.first == provider }, 3) { i ->
            onLeave()
            prefs.aiProvider = options[i].first
            renderAi()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(8) })
        inner.addView(kit.text(when (provider) {
            AiProvider.OFF -> "No text goes to an AI service. Polishing, voice edits and cloud transcription are off."
            AiProvider.GROQ -> "Free with your own key from console.groq.com. Once a key is in, editing selected text by voice " +
                "sends that text and what you said to Groq. The switches below send more."
            AiProvider.ANTHROPIC -> "Uses your own Anthropic key (paid). Once a key is in, editing selected text by voice " +
                "sends that text and what you said to Anthropic. The switches below send more."
        }, Role.SMALL, p.sub), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(12) })

        groqKey = null; anthropicKey = null; anthropicModel = null
        when (provider) {
            AiProvider.GROQ -> groqKey = kit.field("Groq key (gsk_…)", prefs.groqKey, secret = true).also {
                inner.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(12) })
            }
            AiProvider.ANTHROPIC -> {
                anthropicKey = kit.field("Anthropic key (sk-ant-…)", prefs.apiKey, secret = true).also {
                    inner.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(12) })
                }
                anthropicModel = kit.field("Model", prefs.model).also {
                    inner.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(8) })
                }
            }
            AiProvider.OFF -> {}
        }
        if (provider != AiProvider.OFF) inner.addView(kit.text("Stored only on this phone.", Role.SMALL, p.sub),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(6) })
        aiBox.addView(inner)
        if (provider == AiProvider.OFF) return

        kit.divider(aiBox)
        aiBox.addView(kit.switchRow("Polish my words", "Smooths grammar and flow. Sends each dictation's text.", prefs.polish) { prefs.polish = it }.first.view)
        kit.divider(aiBox)
        aiBox.addView(kit.switchRow("Also send the text before the cursor", "Helps match names and tone. Up to 300 characters.", prefs.sendContext) { prefs.sendContext = it }.first.view)
        if (provider == AiProvider.GROQ) {
            kit.divider(aiBox)
            val (r, _) = kit.switchRow("Cloud transcription",
                "Sends your recording to Groq with your key. Off by default. Needs an on-device model; if Groq fails, your phone's own result is used.",
                prefs.cloudTranscription) { prefs.cloudTranscription = it }
            if (!Models.isReady(a, Models.byId(prefs.localModel)) || !prefs.useLocal) {
                r.subtitle.text = "Needs an on-device model first (Speech, above). Then it sends your recording to Groq with your key."
            }
            aiBox.addView(r.view)
        }
        aiBox.addView(kit.text("Edit by voice: select text, tap the bubble and say how to change it, like “make this more formal”. " +
                "The selected text and what you said go to ${if (provider == AiProvider.GROQ) "Groq" else "Anthropic"}.",
            Role.SMALL, p.sub).apply { setPadding(kit.dp(16), kit.dp(4), kit.dp(16), kit.dp(16)) })
    }

    // ---------- bubble, privacy, updates ----------
    private fun refreshHide() {
        val until = prefs.bubbleHiddenUntil
        if (Bubble.hiddenNow(until, System.currentTimeMillis())) {
            hideRow.title.text = "Show the bubble again"
            hideRow.subtitle.text = "It is hidden for now and comes back by itself within the hour."
        } else {
            hideRow.title.text = "Hide the bubble for an hour"
            hideRow.subtitle.text = "You can also drag it to the bottom edge of the screen."
        }
    }

    private fun toggleHidden() {
        val now = System.currentTimeMillis()
        val wasHidden = Bubble.hiddenNow(prefs.bubbleHiddenUntil, now)
        prefs.bubbleHiddenUntil = if (wasHidden) 0L else Bubble.hideUntil(now)
        refreshHide()
        if (wasHidden) a.toast(Bubble.BACK_MESSAGE)
    }

    private fun confirmClearHistory() {
        AlertDialog.Builder(a)
            .setTitle("Clear history?")
            .setMessage("This deletes every past dictation kept on this phone. It can't be undone.")
            .setPositiveButton("Clear") { _, _ ->
                val app = a.applicationContext
                Thread { try { History.open(app).clear() } catch (_: Exception) {} }.start()
                a.toast("History cleared")
            }
            .setNegativeButton("Keep", null)
            .show()
    }

    private fun confirmResetStats() {
        AlertDialog.Builder(a)
            .setTitle("Reset numbers?")
            .setMessage("Words, time saved and your streak start again from zero. History is not touched.")
            .setPositiveButton("Reset") { _, _ -> prefs.resetStats() }
            .setNegativeButton("Keep", null)
            .show()
    }

    private fun checkForUpdates(current: String) {
        updateRow.subtitle.text = "Checking GitHub…"
        updateRow.subtitle.setTextColor(p.sub)
        Thread {
            val result = Updates.check(current)
            a.runOnUiThread {
                // The screen may be gone by now; showing a dialog then would crash the app and its bubble.
                if (a.isFinishing || a.isDestroyed) return@runOnUiThread
                when (result) {
                    is Updates.Result.UpToDate -> {
                        updateRow.subtitle.text = "Version $current. You're up to date."
                        updateRow.subtitle.setTextColor(p.good)
                    }
                    is Updates.Result.Failed -> {
                        updateRow.subtitle.text = "Couldn't check: ${result.reason}"
                        updateRow.subtitle.setTextColor(p.warn)
                    }
                    is Updates.Result.Newer -> {
                        updateRow.subtitle.text = "Version ${result.info.tag.removePrefix("v")} is available"
                        updateRow.subtitle.setTextColor(p.ink)
                        showUpdateDialog(current, result.info)
                    }
                }
            }
        }.start()
    }

    private fun showUpdateDialog(current: String, info: Updates.Info) {
        val notes = info.notes.trim().take(600).ifEmpty { "No release notes." }
        val caution = if (Updates.needsReinstall(current))
            "\n\nOne-time step: your version is older than 0.11 and was signed with a temporary key. Android will say " +
                "\"App not installed\" if you install over it. Uninstall OpenFlow first (your settings and the speech " +
                "model are removed), then install the new file. Updates after this one install normally."
        else ""
        AlertDialog.Builder(a)
            .setTitle("Update available: ${info.tag.removePrefix("v")}")
            .setMessage("You have $current.\n\n$notes\n\nTap Download, then open the file to install.$caution")
            .setPositiveButton("Download") { _, _ -> a.openUrl(info.apkUrl ?: info.pageUrl) }
            .setNegativeButton("Later", null)
            .show()
    }
}
