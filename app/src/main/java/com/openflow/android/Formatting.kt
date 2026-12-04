package com.openflow.android

/**
 * Text formatting steps used by [Cleanup]: recognizer artefacts, spoken brackets/quotes/bullets,
 * like-for-like corrections ("4 pm, actually 3 pm"), numbered lists, vocabulary and "press enter".
 * Plain code with unit tests; each step leaves ordinary sentences alone.
 */
object Formatting {
    private val I = RegexOption.IGNORE_CASE

    // ---------- recognizer artefacts ----------
    private val ARTEFACT = Regex(
        """[\[(]\s*(?:blank[_ ]audio|silence|music|applause|laughter|laughs|laughing|noise|background noise|""" +
            """inaudible|no speech|static|wind|beep|bell|coughs?|coughing|sighs?|clears throat)\s*[\])]""", I
    )

    /** Removes tags such as "[BLANK_AUDIO]", "(music)" or "[silence]" that recognizers put in instead of words. */
    fun removeArtefacts(text: String) = ARTEFACT.replace(text, " ")

    // ---------- spoken brackets, quotes, bullets ----------
    private val OPEN_PAREN = Regex("""\s*\bopen (?:parenthesis|parentheses|paren|bracket)\b[,.]?\s*""", I)
    private val CLOSE_PAREN = Regex("""[,.]?\s*\bclose (?:parenthesis|parentheses|paren|bracket)\b""", I)
    private val OPEN_QUOTE = Regex("""\s*\bopen (?:quotes?|quotation marks?)\b[,.]?\s*""", I)
    private val CLOSE_QUOTE = Regex("""[,.]?\s*\b(?:close (?:quotes?|quotation marks?)|end quote|unquote)\b""", I)
    private val BULLET = Regex("""[,;]?\s*\bbullet point\b[,.:]?\s*""", I)

    /** "open parenthesis" ( , "close quote" " , "bullet point" starts a "- " line. */
    fun spokenCommands(text: String): String {
        var t = text
        t = OPEN_PAREN.replace(t, " (")
        t = CLOSE_PAREN.replace(t, ")")
        t = OPEN_QUOTE.replace(t, " \"")
        t = CLOSE_QUOTE.replace(t, "\"")
        t = BULLET.replace(t, "\n- ")
        return t
    }

    // ---------- like-for-like self-correction ----------
    private const val AMPM = """(?:\s?(?:[ap]\.?m\.?|o'clock))?"""
    private const val NUM_WORDS = "one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve"
    private const val NUM = """(?:\d{1,2}(?::\d{2})?$AMPM|\d+(?:\.\d+)?|(?:$NUM_WORDS)$AMPM)"""
    private const val DAY = """(?:(?:mon|tues|wednes|thurs|fri|satur|sun)day|today|tomorrow|tonight|yesterday)"""
    private val FIX_NUM = Regex("""\b$NUM\s*,?\s+actually,?\s+($NUM)(?!\w)""", I)
    private val FIX_DAY = Regex("""\b$DAY\s*,?\s+actually,?\s+($DAY)(?!\w)""", I)

    /** "at 4 pm, actually 3 pm" -> "at 3 pm". Only when both sides are numbers/times, or both are days. */
    fun likeForLike(text: String): String {
        var t = FIX_NUM.replace(text) { it.groupValues[1] }
        t = FIX_DAY.replace(t) { it.groupValues[1] }
        return t
    }

    // ---------- numbered lists ----------
    private val WORD_NUMBERS = listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")
    private val MARKER = Regex(
        """(?:\bnumber\s+(one|two|three|four|five|six|seven|eight|nine|ten|\d{1,2})\b[,.:]?|(?<![\w.,])(\d{1,2})[.)](?=\s|$))\s*""",
        I
    )
    private val SENTENCE_BREAK = Regex("""[.!?]\s+""")
    private const val LIST_START_AFTER = ".:!?\n"

    private fun markerValue(m: MatchResult): Int {
        val w = (m.groups[1]?.value ?: m.groups[2]?.value ?: return -1).lowercase()
        return w.toIntOrNull() ?: (WORD_NUMBERS.indexOf(w) + 1)
    }

    /**
     * "1. apples 2. bananas" or "number one apples number two bananas" -> one item per line.
     * Needs at least two items numbered 1, 2, ... in order, none of them empty; otherwise unchanged.
     */
    fun numberedLists(text: String): String {
        val markers = MARKER.findAll(text).toList()
        for (startIdx in markers.indices) {
            if (markerValue(markers[startIdx]) != 1) continue
            // A list starts at the beginning, or after . : ! ? or a new line; "we're number one in sales" is not one.
            val lead = text.substring(0, markers[startIdx].range.first).trimEnd()
            if (lead.isNotEmpty() && lead.last() !in LIST_START_AFTER) continue
            val run = mutableListOf(markers[startIdx])
            for (j in startIdx + 1 until markers.size) {
                if (markerValue(markers[j]) == run.size + 1) run.add(markers[j])
            }
            if (run.size < 2) continue
            val items = ArrayList<String>()
            for (k in 0 until run.size - 1) {
                items.add(text.substring(run[k].range.last + 1, run[k + 1].range.first).trim().trimEnd(',', ';', '.', ' '))
            }
            val rest = text.substring(run.last().range.last + 1)
            val br = SENTENCE_BREAK.find(rest)
            val remainder: String
            if (br != null) {
                items.add(rest.substring(0, br.range.first + 1).trim())   // keeps its . ! or ?
                remainder = rest.substring(br.range.last + 1).trim()
            } else {
                items.add(rest.trim().trimEnd(',', ';', ' '))             // keeps a final period
                remainder = ""
            }
            if (items.any { it.isBlank() }) continue
            val intro = text.substring(0, run.first().range.first).trim().trimEnd(',', ';').trim()
            val sb = StringBuilder()
            if (intro.isNotEmpty()) sb.append(intro).append('\n')
            items.forEachIndexed { i, item -> if (i > 0) sb.append('\n'); sb.append(i + 1).append(". ").append(item) }
            if (remainder.isNotEmpty()) sb.append('\n').append(remainder)
            return sb.toString()
        }
        return text
    }

    // ---------- vocabulary ----------
    /** Dictionary lines without "=" are vocabulary words (names, jargon) to spell exactly as written. "#" = comment. */
    fun parseVocabulary(text: String): List<String> =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") && !it.contains('=') }

    private val WORD = Regex("""[\p{L}][\p{L}\p{N}'’]*""")

    /** iOS, OpenFlow, GraphQL: capitals after the first letter. Such spellings are never ordinary words. */
    private fun unusualCasing(v: String) = v.drop(1).any { it.isUpperCase() }

    /** Recase only when it can't be an ordinary word: unusual casing, or a word that isn't everyday English. */
    private fun recases(v: String) =
        unusualCasing(v) || v.split(Regex("\\s+")).any { !CommonWords.contains(it) }

    /**
     * Fixes the casing of exact matches (see [recases]) and one-letter slips of vocabulary words of 6+ letters,
     * but only for heard words of 6+ letters with the same first letter that are not everyday English words.
     */
    fun applyVocabulary(text: String, vocabulary: List<String>): String {
        if (vocabulary.isEmpty()) return text
        var t = text
        for (v in vocabulary.filter { recases(it) }.sortedByDescending { it.length }) {
            t = Regex("""(?<![\p{L}\p{N}])""" + Regex.escape(v) + """(?![\p{L}\p{N}])""", I).replace(t) { v }
        }
        val fuzzy = vocabulary.filter { it.length >= 6 && WORD.matches(it) }
        if (fuzzy.isEmpty()) return t
        val exact = vocabulary.map { it.lowercase() }.toSet()
        return WORD.replace(t) { m ->
            val w = m.value
            if (w.length < 6 || w.lowercase() in exact || CommonWords.contains(w)) w
            else fuzzy.firstOrNull {
                val a = w.lowercase()
                val b = it.lowercase()
                // "notions" or "dockers" is the word plus an ending, not a slip of "Notion" or "Docker".
                val inflection = a.startsWith(b) || b.startsWith(a)
                !inflection && a[0] == b[0] && editDistanceAtMostOne(a, b)
            } ?: w
        }
    }

    /** True when [a] and [b] differ by exactly one insertion, deletion or substitution. */
    fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (a == b) return false
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++edits > 1) return false
            when {
                a.length > b.length -> i++
                a.length < b.length -> j++
                else -> { i++; j++ }
            }
        }
        edits += (a.length - i) + (b.length - j)
        return edits == 1
    }

    // ---------- press enter ----------
    private val PRESS_ENTER = Regex("""^(.*?)[,.]?\s*\bpress enter\b[.!]?\s*$""", setOf(I, RegexOption.DOT_MATCHES_ALL))

    /** "see you soon press enter" -> ("see you soon", true). Only at the very end. */
    fun splitPressEnter(text: String): Pair<String, Boolean> {
        val m = PRESS_ENTER.find(text) ?: return text to false
        return m.groupValues[1] to true
    }
}
