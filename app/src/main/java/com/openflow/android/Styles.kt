package com.openflow.android

/** Kinds of app, each with its own writing style. The user can override any single app by package name. */
enum class AppCategory(val key: String, val label: String) {
    PERSONAL("personal", "Personal messages"),
    WORK("work", "Work messages"),
    EMAIL("email", "Email"),
    OTHER("other", "Other apps");
}

/** Writing styles: "default", "formal", "casual", "very casual". Plain code, unit tested. */
object Styles {
    const val DEFAULT = "default"
    const val FORMAL = "formal"
    const val CASUAL = "casual"
    const val VERY_CASUAL = "very casual"

    val ALL = listOf(DEFAULT, FORMAL, CASUAL, VERY_CASUAL)

    /** The per-app list 0.13 shipped with. The categories below now do the same job. */
    const val OLD_DEFAULT_APP_STYLES =
        "com.whatsapp = casual\norg.telegram.messenger = casual\ncom.google.android.apps.messaging = casual\n" +
            "com.Slack = casual\ncom.google.android.gm = formal\ncom.microsoft.office.outlook = formal"

    val PACKAGES: Map<AppCategory, Set<String>> = mapOf(
        AppCategory.PERSONAL to setOf(
            "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thoughtcrime.securesms",
            "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.facebook.orca",
            "com.instagram.android", "com.snapchat.android", "com.viber.voip", "jp.naver.line.android",
            "com.discord", "com.kakao.talk", "com.tencent.mm"
        ),
        AppCategory.WORK to setOf(
            "com.Slack", "com.microsoft.teams", "com.google.android.apps.dynamite", "us.zoom.videomeetings",
            "com.cisco.wx2.android", "com.mattermost.rn", "chat.rocket.android", "com.linkedin.android"
        ),
        AppCategory.EMAIL to setOf(
            "com.google.android.gm", "com.microsoft.office.outlook", "com.yahoo.mobile.client.android.mail",
            "ch.protonmail.android", "com.samsung.android.email.provider", "me.bluemail.mail", "com.fsck.k9",
            "com.readdle.spark", "net.thunderbird.android"
        )
    )

    /** Same results as 0.13's built-in list: chats casual, email formal. */
    val CATEGORY_DEFAULTS: Map<AppCategory, String> = mapOf(
        AppCategory.PERSONAL to CASUAL,
        AppCategory.WORK to CASUAL,
        AppCategory.EMAIL to FORMAL,
        AppCategory.OTHER to DEFAULT
    )

    fun categoryOf(pkg: String): AppCategory =
        PACKAGES.entries.firstOrNull { pkg in it.value }?.key ?: AppCategory.OTHER

    fun normalise(style: String?): String? = style?.trim()?.lowercase()?.takeIf { it in ALL }

    /** A per-app line wins; otherwise the app's category style; otherwise the category default. */
    fun styleFor(pkg: String, appStyles: Map<String, String>, categoryStyles: Map<AppCategory, String>): String {
        appStyles[pkg]?.let { return normalise(it) ?: DEFAULT }
        val cat = categoryOf(pkg)
        return normalise(categoryStyles[cat]) ?: CATEGORY_DEFAULTS.getValue(cat)
    }

    /** Upgrades from 0.13: the untouched old default list is dropped so the categories take over. */
    fun migrateAppStyles(text: String): String =
        if (text.trim() == OLD_DEFAULT_APP_STYLES) "" else text

    private val SENTENCE_START = Regex("""(^|[.!?]\s+|\n(?:- |\d{1,2}\. )?)([A-Z][\w'’]*)""")
    private val LIST_LINE = Regex("""^(?:- |\d{1,2}\. )""")
    private val SLANG = listOf("gonna" to "going to", "wanna" to "want to", "gotta" to "have to", "kinda" to "kind of")
        .map { (a, b) -> Regex("""\b$a\b""", RegexOption.IGNORE_CASE) to b }
    private val HAVE_GOTTA = Regex("""(?<=['’]ve |\bhave )gotta\b""", RegexOption.IGNORE_CASE)

    private fun sameCase(original: String, replacement: String) =
        if (original.first().isUpperCase()) replacement.replaceFirstChar { it.uppercaseChar() } else replacement

    fun apply(text: String, style: String): String = when (style) {
        CASUAL ->
            if (!text.contains('\n') && Regex("[.!?]").findAll(text).count() <= 1) text.replace(Regex("""\.$"""), "")
            else text
        VERY_CASUAL -> veryCasual(text)
        FORMAL -> formal(text)
        else -> text
    }

    /** Lowercase sentence starts (not "I", acronyms or names with inner capitals), no final period. */
    private fun veryCasual(text: String): String {
        val t = SENTENCE_START.replace(text) { m ->
            val w = m.groupValues[2]
            val keep = w == "I" || w.startsWith("I'") || w.startsWith("I’") || w.drop(1).any { it.isUpperCase() }
            if (keep) m.value else m.groupValues[1] + w.lowercase()
        }
        return t.removeSuffix(".")
    }

    private fun formal(text: String): String {
        var t = text
        t = HAVE_GOTTA.replace(t) { sameCase(it.value, "got to") }   // "I've gotta go" -> "I've got to go"
        for ((rx, rep) in SLANG) t = rx.replace(t) { sameCase(it.value, rep) }
        val lastLine = t.substringAfterLast('\n')
        if (t.isNotEmpty() && (t.last().isLetterOrDigit() || t.last() == ')' || t.last() == '"') &&
            !LIST_LINE.containsMatchIn(lastLine) && !Layout.endsWithSignOff(t)) t += "."
        return t
    }
}
