package com.openflow.android

import android.content.Context
import android.content.SharedPreferences

/** Settings, stored privately in this app's own storage. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences =
        ctx.applicationContext.getSharedPreferences("openflow", Context.MODE_PRIVATE)

    var apiKey: String
        get() = sp.getString("apiKey", "") ?: ""
        set(v) { sp.edit().putString("apiKey", v.trim()).apply() }

    var model: String
        get() = sp.getString("model", "claude-haiku-5-5") ?: "claude-haiku-5-5"
        set(v) { sp.edit().putString("model", v.trim()).apply() }

    var polish: Boolean
        get() = sp.getBoolean("polish", false)
        set(v) { sp.edit().putBoolean("polish", v).apply() }

    var sendContext: Boolean
        get() = sp.getBoolean("sendContext", false)
        set(v) { sp.edit().putBoolean("sendContext", v).apply() }

    /** Which cloud AI to use, if any. Off by default; 0.13 users with an Anthropic key stay on Anthropic. */
    var aiProvider: AiProvider
        get() = AiProvider.resolve(sp.getString("aiProvider", null), polish, apiKey)
        set(v) { sp.edit().putString("aiProvider", v.key).apply() }

    /** The user's own Groq key (gsk_…). [apiKey] stays the Anthropic key. */
    var groqKey: String
        get() = sp.getString("groqKey", "") ?: ""
        set(v) { sp.edit().putString("groqKey", v.trim()).apply() }

    /** Also send the recording to Groq's Whisper (more accurate). Only with Groq chosen and a model downloaded. */
    var cloudTranscription: Boolean
        get() = sp.getBoolean("cloudTranscription", false)
        set(v) { sp.edit().putBoolean("cloudTranscription", v).apply() }

    /** The key for the chosen provider ("" when off). */
    fun aiKey(): String = when (aiProvider) {
        AiProvider.OFF -> ""
        AiProvider.ANTHROPIC -> apiKey
        AiProvider.GROQ -> groqKey
    }

    /** A provider is chosen and has a key: polish and edit-by-voice can run. */
    fun aiReady(): Boolean = aiProvider != AiProvider.OFF && aiKey().isNotBlank()

    fun cloudTranscriptionReady(): Boolean =
        cloudTranscription && aiProvider == AiProvider.GROQ && groqKey.isNotBlank()

    /** Keep a private list of past dictations on this phone (newest 200). */
    var historyEnabled: Boolean
        get() = sp.getBoolean("historyEnabled", true)
        set(v) { sp.edit().putBoolean("historyEnabled", v).apply() }

    /** Totals for the Home screen: words, time spoken, day streak. Counts only, no text. */
    fun stats(): StatsState = StatsState(
        words = sp.getLong("statsWords", 0L),
        seconds = java.lang.Double.longBitsToDouble(sp.getLong("statsSeconds", 0L)),
        lastDay = sp.getLong("statsLastDay", StatsState.NO_DAY),
        streak = sp.getInt("statsStreak", 0)
    )

    fun saveStats(s: StatsState) {
        sp.edit().putLong("statsWords", s.words)
            .putLong("statsSeconds", java.lang.Double.doubleToRawLongBits(s.seconds))
            .putLong("statsLastDay", s.lastDay)
            .putInt("statsStreak", s.streak).apply()
    }

    fun resetStats() {
        sp.edit().remove("statsWords").remove("statsSeconds").remove("statsLastDay").remove("statsStreak").apply()
    }

    /** Use the on-device Whisper model when it has been downloaded. */
    var useLocal: Boolean
        get() = sp.getBoolean("useLocal", true)
        set(v) { sp.edit().putBoolean("useLocal", v).apply() }

    /** The user chose the phone's recognizer over downloading a speech model: setup stops asking. */
    var modelSkipped: Boolean
        get() = sp.getBoolean("modelSkipped", false)
        set(v) { sp.edit().putBoolean("modelSkipped", v).apply() }

    var localModel: String
        get() = sp.getString("localModel", Models.SMALL.id) ?: Models.SMALL.id
        set(v) { sp.edit().putString("localModel", v).apply() }

    /** The phone's built-in recognizer: allow Google's online engine (more accurate) instead of offline only. */
    var onlineSpeech: Boolean
        get() = sp.getBoolean("onlineSpeech", true)
        set(v) { sp.edit().putBoolean("onlineSpeech", v).apply() }

    /** Silence the beeps the phone's speech recognizer plays when listening starts and stops. */
    /** Streams OpenFlow muted and has not unmuted yet. */
    var mutedStreams: Set<Int>
        get() = sp.getStringSet("mutedStreams", null)?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet("mutedStreams", v.map { it.toString() }.toSet()).apply() }

    var showVersions: Boolean
        get() = sp.getBoolean("showVersions", true)
        set(v) { sp.edit().putBoolean("showVersions", v).apply() }

    var muteSounds: Boolean
        get() = sp.getBoolean("muteSounds", true)
        set(v) { sp.edit().putBoolean("muteSounds", v).apply() }

    /** Grey hint texts that apps show in empty boxes ("Message"), one per line. OpenFlow treats them as empty. */
    var placeholdersText: String
        get() = sp.getString("placeholders", Placeholder.DEFAULTS) ?: Placeholder.DEFAULTS
        set(v) { sp.edit().putString("placeholders", v).apply() }

    fun placeholders() = Placeholder.parse(placeholdersText)

    var spoken: Boolean
        get() = sp.getBoolean("spoken", true)
        set(v) { sp.edit().putBoolean("spoken", v).apply() }

    var dictionaryText: String
        get() = sp.getString("dictionary", "open flow = OpenFlow") ?: ""
        set(v) { sp.edit().putString("dictionary", v).apply() }

    var snippetsText: String
        get() = sp.getString("snippets", "my email = you@example.com") ?: ""
        set(v) { sp.edit().putString("snippets", v).apply() }

    /**
     * Per-app overrides, "package = style" per line. They win over the app's category style.
     * 0.13's untouched default list is read as empty: the category styles give the same result.
     */
    var appStylesText: String
        get() = Styles.migrateAppStyles(sp.getString("appStyles", "") ?: "")
        set(v) { sp.edit().putString("appStyles", v).apply() }

    /** Style for a whole category of apps ("default", "formal", "casual", "very casual"). Key: style_<category key>. */
    fun categoryStyle(cat: AppCategory): String =
        Styles.normalise(sp.getString("style_${cat.key}", null)) ?: Styles.CATEGORY_DEFAULTS.getValue(cat)

    fun setCategoryStyle(cat: AppCategory, style: String) {
        sp.edit().putString("style_${cat.key}", Styles.normalise(style) ?: Styles.DEFAULT).apply()
    }

    fun categoryStyles(): Map<AppCategory, String> = AppCategory.values().associateWith { categoryStyle(it) }

    /** The style to use when typing into the app with this package name. */
    fun styleFor(pkg: String): String = Styles.styleFor(pkg, appStyles(), categoryStyles())

    /** Saying "press enter" at the very end sends the message (Android 11 and newer). Off by default. */
    var pressEnter: Boolean
        get() = sp.getBoolean("pressEnter", false)
        set(v) { sp.edit().putBoolean("pressEnter", v).apply() }

    /** The bubble stays hidden until this time (ms since 1970); 0 = shown. Set by dropping it on "Hide". */
    var bubbleHiddenUntil: Long
        get() = sp.getLong("bubbleHiddenUntil", 0L)
        set(v) { sp.edit().putLong("bubbleHiddenUntil", v).apply() }

    /** Where you left the floating icon, as fractions of the screen (centre x, bottom y). One per keyboard state. */
    fun overlayPos(keyboardOpen: Boolean): Pair<Float, Float>? {
        val k = if (keyboardOpen) "ime" else "free"
        val x = sp.getFloat("ovx_$k", -1f)
        val y = sp.getFloat("ovy_$k", -1f)
        return if (x in 0f..1f && y in 0f..1f) x to y else null
    }

    fun saveOverlayPos(keyboardOpen: Boolean, fx: Float, fy: Float) {
        val k = if (keyboardOpen) "ime" else "free"
        sp.edit().putFloat("ovx_$k", fx.coerceIn(0f, 1f)).putFloat("ovy_$k", fy.coerceIn(0f, 1f)).apply()
    }

    fun resetOverlayPos() {
        sp.edit().remove("ovx_ime").remove("ovy_ime").remove("ovx_free").remove("ovy_free").apply()
    }

    fun dictionary() = parseMap(dictionaryText)
    /** Dictionary lines without "=": words to spell exactly as written. */
    fun vocabulary() = Formatting.parseVocabulary(dictionaryText)
    fun snippets() = parseMap(snippetsText)
    fun appStyles() = parseMap(appStylesText)

    companion object {
        /** One "left = right" pair per line; blank or malformed lines are skipped. */
        fun parseMap(text: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            for (line in text.lines()) {
                val i = line.indexOf('=')
                if (i <= 0) continue
                val k = line.substring(0, i).trim()
                val v = line.substring(i + 1).trim()
                if (k.isNotEmpty()) out[k] = v
            }
            return out
        }
    }
}
