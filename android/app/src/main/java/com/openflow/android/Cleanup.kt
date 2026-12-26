package com.openflow.android

/** Rule-based "auto-edit": a port of openflow/cleanup.py from the Mac app. */
object Cleanup {
    private val I = RegexOption.IGNORE_CASE

    private val FILLER = Regex("""\b(?:um+|uh+|uhm+|erm+|er|ah+|hmm+|mmm+)\b[,.]?\s*""", I)

    private val SPOKEN = listOf(
        "new paragraph" to "\n\n", "new line" to "\n", "newline" to "\n",
        "question mark" to "?", "exclamation mark" to "!", "exclamation point" to "!",
        "full stop" to ".", "period" to ".", "comma" to ",", "colon" to ":", "semicolon" to ";"
    )
    private val SPOKEN_RES = SPOKEN.map { (w, rep) ->
        Regex("""([,.?!]?)\s*\b""" + Regex.escape(w) + """\b[,.?!]?""", I) to rep
    }

    // The spoken commands below are also ordinary words ("don't forget that...", "what I mean by that"), so they
    // act only as a clause of their own: after punctuation or a hesitation, and (to delete) before one too.
    private const val HESITATION = """(?:(?:um+|uh+|uhm+|erm+|er)\b[,.]?\s+)"""
    private const val LEAD_IN = """(?:(?:um+|uh+|uhm+|erm+|er|oh|no|wait|actually|sorry|okay|ok)\b[,.]?\s+)"""
    private const val CLAUSE_OVER = """\b(?:\s*[,.!;:…—–]+\s*|[ \t]*\n\s*|\s+(?=$HESITATION)|\s*$)"""
    // "Hey Sam, delete that." is a message: after only a comma, "delete/forget that" needs words to follow it.
    private val SCRATCH = Regex(
        """(?:^\s*$LEAD_IN*|[,.!?;:…—–\n]+\s*$LEAD_IN*|\s$LEAD_IN+)scratch that$CLAUSE_OVER""" +
            """|[.!?;…—–\n]+\s*$HESITATION*(?:delete|forget) that(?![,.]?\s*please\b)$CLAUSE_OVER""" +
            """|(?:,\s*$HESITATION*|\s$HESITATION+)(?:delete|forget) that(?![,.]?\s*please\b)$CLAUSE_OVER(?=\S)""", I
    )
    // Not "no wait time", "actually no one", or "I mean" before a new clause ("I mean it", "I mean, we left").
    private val CORRECT = Regex(
        """(?:(?:[,;…—–]\s*|(?<=[.!\n])\s*)$HESITATION*|\s$HESITATION+)""" +
            """(?:no,? wait\b(?!\s+(?:times?|lists?|at all|for|until|till|here)\b)(?![,.]?\s+(?:and|or)\b)|actually no\b(?!\s+(?:one|longer|more|matter)\b))[,.]?\s*""" +
            """|(?:(?:[,;…—–]|\.{2,})\s*$HESITATION*|\s$HESITATION+)(i mean)\b""" +
            """(?![,.]?\s*(?:i|we|you|he|she|it|they|there|that|this|these|those|who|what|when|if|how|why|because)\b)[,.]?\s*""", I
    )
    private val STUTTER = Regex("""\b(\w+)(?:\s+\1\b)+""", I)
    private val STUTTER_EXEMPT = setOf("had", "that")

    private val WS = Regex("[ \\t]+")
    private val NL_WS = Regex("[ \\t]*\\n[ \\t]*")
    private val SPACE_BEFORE_PUNCT = Regex("[ \\t]+([,.!?;:])")
    private val DUP_PUNCT = Regex("([,.!?;:])\\1+")
    private val LEADING_PUNCT = Regex("^[,.;:\\s]+")
    private val LONE_I = Regex("\\bi\\b(?!\\.)")
    private val SENTENCE_START = Regex("""(^(?:- )?|[.!?]\s+|\n(?:- )?)([a-z][\w']*)""")
    private val FIRST_WORD_BREAK = Regex("""^[^,.!?;\n]+""")
    private val WHITESPACE = Regex("\\s+")
    // "a period of time", "the new line of phones": the word is meant, not the punctuation.
    // Not the "that" of "scratch that comma buy eggs".
    private val DETERMINER_BEFORE = Regex("""\b(?:a|an|the|this|(?<!scratch )that|each|every|per|my|your|our)\s*$""", I)
    private val OF_AFTER = Regex("""^\s*of\b""", I)
    // "trial period", "a long period", "a 30 day period". Words that also end sentences ("too long period") count
    // only after a determiner.
    private val PERIOD_NOUN_BEFORE = Regex(
        """(?:\b(?:trial|(?<!further )notice|grace|probation|probationary|cooling[- ]off|incubation|transition|""" +
            """transitional|billing|reporting|retention|rental|menstrual|another|their|its)""" +
            """|\b(?:a|an|the|this|that|each|every|my|your|our|their|its)\s+(?:very\s+)?(?:long|longer|short|shorter|""" +
            """brief|limited|extended|entire|whole|same|current|previous|following|initial|final|first|second|third|""" +
            """last|next|difficult|busy|quiet|waiting|time)""" +
            """|\b(?:\d{2,}|[2-9]|two|three|four|five|six|seven|eight|nine|ten|twelve|thirty|sixty|ninety)[- ]""" +
            """(?:minute|hour|day|week|month|year))\s*$""", I
    )
    // "the contract period ends Friday", "a period drama".
    private val PERIOD_NOUN_AFTER = Regex(
        """^\s*(?:ends|ended|starts|started|begins|began|expires|expired|lasts|lasted|dramas?|pieces?|pains?|cramps?)\b""", I
    )

    // "the exam period is in May": any word after a determiner, when a verb follows.
    private val DETERMINER_WORD_BEFORE = Regex("""\b(?:a|an|the|this|that|each|every|my|your|our|their|its)\s+[\w'-]+\s*$""", I)
    private val VERB_AFTER = Regex("""^\s*(?:is|was|will|has|had)\b""", I)
    // Where the current sentence starts: a correction never deletes further back than this.
    private val SENTENCE_HEAD = Regex("""^[\s\S]*(?:[.!?][ \t\n]+|\n)""")

    private fun periodIsAWord(before: String, after: String) =
        PERIOD_NOUN_BEFORE.containsMatchIn(before) || PERIOD_NOUN_AFTER.containsMatchIn(after) ||
            (DETERMINER_WORD_BEFORE.containsMatchIn(before) && VERB_AFTER.containsMatchIn(after))

    fun spokenPunctuation(text: String): String {
        var t = text
        for ((rx, rep) in SPOKEN_RES) {
            val src = t
            t = rx.replace(src) { m ->
                val before = src.substring(0, m.range.first)
                val after = src.substring(m.range.last + 1)
                val lead = m.groupValues[1]
                if (DETERMINER_BEFORE.containsMatchIn(before) || OF_AFTER.containsMatchIn(after)) return@replace m.value
                if (lead.isEmpty() && m.value.contains("period", ignoreCase = true) && periodIsAWord(before, after)) return@replace m.value
                if (rep.startsWith("\n")) (if (lead == "." || lead == "?" || lead == "!") lead else "") + rep else rep
            }
        }
        return t
    }

    /** "Meet at 3. Scratch that. Meet at 4." -> "Meet at 4." */
    fun scratchThat(text: String): String {
        var t = text
        while (true) {
            val m = SCRATCH.find(t) ?: return t
            val before = t.substring(0, m.range.first)
            val after = t.substring(m.range.last + 1)
            val idx = maxOf(before.lastIndexOf('.'), before.lastIndexOf('!'), before.lastIndexOf('?'), before.lastIndexOf('\n'))
            val kept = if (idx >= 0) before.substring(0, idx + 1) else ""
            t = (kept + " " + after).trim()
        }
    }

    /** "Send it to John, no wait, to Mike." -> "Send it to Mike." (the correction replaces as many words as it has) */
    fun selfCorrect(text: String): String {
        var t = text
        var from = 0
        while (true) {
            val m = CORRECT.find(t, from) ?: return t
            val before = t.substring(0, m.range.first).trimEnd()
            val after = t.substring(m.range.last + 1)
            val mm = FIRST_WORD_BREAK.find(after)
            if (mm == null) {
                t = before + " " + after
                from = 0
                continue
            }
            val n = wordCount(mm.value)
            // "It was late, I mean the kids were asleep": longer than what it would replace, so not a correction.
            if (m.groupValues[1].isNotEmpty() && n > wordCount(before.substring(before.lastIndexOfAny(charArrayOf('.', '!', '?', '\n')) + 1))) {
                from = m.range.last + 1
                continue
            }
            val words = before.split(" ").toMutableList()
            words[words.size - 1] = words.last().trimEnd(',', ';')
            val core = before.trimEnd('.', '!', '?', ' ')
            val drop = minOf(n, wordCount(core.substring(SENTENCE_HEAD.find(core)?.value?.length ?: 0)))
            val kept = if (drop < words.size) words.subList(0, words.size - drop) else emptyList()
            t = (kept.joinToString(" ") + " " + after).trim()
            from = 0 // the text got shorter
        }
    }

    private fun wordCount(text: String) = text.split(WHITESPACE).count { it.isNotEmpty() }

    // "Can you, uh, can you" or "Can you,. Can you": up to three words started again after a hesitation, which
    // the recognizer writes as a filler, as ",." or as an ellipsis. A plain full stop is not one.
    private val RESTART = Regex(
        """\b(\w+(?:['’]\w+)?(?:[ \t]+\w+(?:['’]\w+)?){0,2})""" +
            """(?:[,.…]*[ \t]*\b(?:um+|uh+|erm+)\b[,.…]*|[ \t]*(?:,[ \t]*\.+|,?[ \t]*(?:\.{2,}|…)))""" +
            """[ \t]*\1\b""", I
    )

    fun removeRestarts(text: String) = RESTART.replace(text) { it.groupValues[1] }

    fun removeFillers(text: String) = FILLER.replace(text, "")

    fun removeStutters(text: String) = STUTTER.replace(text) { m ->
        val w = m.groupValues[1]
        if (w.lowercase() in STUTTER_EXEMPT || w.all { it.isDigit() }) m.value else w
    }

    fun tidy(text: String, protectedWords: Set<String> = emptySet()): String {
        var t = text
        t = WS.replace(t, " ")
        t = NL_WS.replace(t, "\n")
        t = SPACE_BEFORE_PUNCT.replace(t, "\$1")
        t = DUP_PUNCT.replace(t, "\$1")
        t = LEADING_PUNCT.replace(t, "")
        t = LONE_I.replace(t, "I")
        t = SENTENCE_START.replace(t) { m ->
            val w = m.groupValues[2]
            if (w in protectedWords) m.value else m.groupValues[1] + w.substring(0, 1).uppercase() + w.substring(1)
        }
        return t.trim()
    }

    private fun replacePhrases(text: String, mapping: Map<String, String>): String {
        var t = text
        for (src in mapping.keys.sortedByDescending { it.length }) {
            val dst = mapping.getValue(src)
            t = Regex("""\b""" + Regex.escape(src) + """\b""", I).replace(t) { dst }
        }
        return t
    }

    fun applyStyle(text: String, style: String): String = Styles.apply(text, style)

    fun clean(
        text: String,
        dictionary: Map<String, String> = emptyMap(),
        snippets: Map<String, String> = emptyMap(),
        style: String = "default",
        spoken: Boolean = true,
        vocabulary: List<String> = emptyList(),
        email: Boolean = false
    ): String {
        var t = Formatting.removeArtefacts(text)
        if (spoken) {
            t = spokenPunctuation(t)
            t = Formatting.spokenCommands(t)
        }
        t = scratchThat(t)
        t = Formatting.likeForLike(t)
        t = selfCorrect(t)
        t = removeRestarts(t)
        t = removeFillers(t)
        t = removeStutters(t)
        val numbered = Formatting.numberedLists(t)
        t = if (numbered != t) numbered else Layout.announcedLists(t)
        val protectedWords = protectedWords(dictionary, snippets, vocabulary)
        t = tidy(t, protectedWords)
        t = Formatting.applyVocabulary(t, vocabulary)
        t = replacePhrases(t, dictionary)
        t = replacePhrases(t, snippets)
        t = Layout.email(t, email)
        return applyStyle(t, style)
    }

    /** Words whose capitalisation must not be changed (first word of each replacement, and vocabulary words). */
    fun protectedWords(
        dictionary: Map<String, String>,
        snippets: Map<String, String> = emptyMap(),
        vocabulary: List<String> = emptyList()
    ): Set<String> = (dictionary.values + snippets.values + vocabulary)
        .filter { it.isNotBlank() }
        .map { it.trim().split(WHITESPACE).first() }
        .toSet()

    /** The cleaned text plus [submit]: the user ended with "press enter" (only when that setting is on). */
    data class Cleaned(val text: String, val submit: Boolean)

    fun process(
        text: String,
        dictionary: Map<String, String> = emptyMap(),
        snippets: Map<String, String> = emptyMap(),
        style: String = "default",
        spoken: Boolean = true,
        vocabulary: List<String> = emptyList(),
        pressEnter: Boolean = false,
        email: Boolean = false
    ): Cleaned {
        val (body, submit) = if (pressEnter) Formatting.splitPressEnter(text) else text to false
        return Cleaned(clean(body, dictionary, snippets, style, spoken, vocabulary, email), submit)
    }
}
