package com.openflow.android

/** The ways one dictation can read. After typing, the bubble offers them as buttons that swap the text. */
enum class Version(val label: String, val spoken: String) {
    EXACT("Exact", "Use the exact words"),
    CLEAN("Clean", "Use the clean version"),
    FORMAL("Formal", "Use the formal version"),
    CHILL("Chill", "Use the casual version")
}

/** Plain code, offline, unit tested. */
object Versions {
    data class Option(val version: Version, val text: String)

    /**
     * [raw] is what the speech engine heard; [clean] is what OpenFlow would type. [fit] adapts a text to what is
     * before the cursor. A version that reads the same as an earlier one is left out; CLEAN is always there.
     */
    fun of(raw: String, clean: String, fit: (String) -> String = { it }): List<Option> {
        val cleanText = fit(clean)
        val seen = mutableSetOf(cleanText)
        return listOf(
            Version.EXACT to raw.trim(),
            Version.CLEAN to clean,
            Version.FORMAL to formal(clean),
            Version.CHILL to Styles.apply(clean, Styles.VERY_CASUAL)
        ).mapNotNull { (version, text) ->
            when {
                version == Version.CLEAN -> Option(version, cleanText)
                text.isBlank() -> null
                else -> fit(text).takeIf { seen.add(it) }?.let { Option(version, it) }
            }
        }
    }

    /** [field] with [old] at [start] replaced by [new], or null if [old] is no longer exactly there. */
    fun swap(field: String, start: Int, old: String, new: String): String? =
        if (start < 0 || !field.startsWith(old, start)) null
        else field.replaceRange(start, start + old.length, new)

    /** The formal style with contractions written out. */
    fun formal(text: String): String = Styles.apply(expandContractions(text), Styles.FORMAL)

    private val I = RegexOption.IGNORE_CASE
    private val SENTENCE = Regex("""[^.!?\n]+[.!?]*|[.!?\n]+""")
    /** Only forms with one meaning: "it's" (is, has) and "I'd" (would, had) are left alone. */
    private val ENDINGS = listOf(
        Regex("""\b(I)['’]m\b""", I) to " am",
        Regex("""\b(you|we|they)['’]re\b""", I) to " are",
        Regex("""\b(I|you|we|they)['’]ve\b""", I) to " have",
        Regex("""\b(I|you|he|she|it|we|they)['’]ll\b""", I) to " will"
    )
    /** Turned round in questions ("don't you", "isn't the"), where writing it out reads wrong. */
    private const val NOT_BEFORE = """(?!\s+(?:I|you|he|she|it|we|they|there|this|that)\b)"""
    private val CANNOT = Regex("""\b(can)['’]t\b$NOT_BEFORE""", I)
    private val WILL_NOT = Regex("""\b(w)on['’]t\b$NOT_BEFORE""", I)
    private val NOT = Regex("""\b(do|does|did|is|are|was|were|have|has|had|would|could|should)n['’]t\b$NOT_BEFORE""", I)

    fun expandContractions(text: String): String = SENTENCE.replace(text) { m ->
        var t = m.value
        for ((rx, word) in ENDINGS) t = rx.replace(t) { it.groupValues[1] + word }
        if (!t.trimEnd().endsWith("?")) {
            t = CANNOT.replace(t) { it.groupValues[1] + "not" }
            t = WILL_NOT.replace(t) { it.groupValues[1] + "ill not" }
            t = NOT.replace(t) { it.groupValues[1] + " not" }
        }
        t
    }
}
