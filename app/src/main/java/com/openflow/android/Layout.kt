package com.openflow.android

/**
 * Smart layout used by [Cleanup]: lists announced in words ("the following", "three things", "shopping list")
 * and the shape of an email (greeting, text, sign-off). Careful on purpose: when in doubt the text stays as it was.
 * The Swift version is ios/Shared/Layout.swift.
 */
object Layout {
    private val I = RegexOption.IGNORE_CASE
    private val COUNTS = mapOf("two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
        "2" to 2, "3" to 3, "4" to 4, "5" to 5, "6" to 6)

    // The sentence that announces a list ends with the announcement itself.
    private val COUNT_CUE = Regex("""\b(two|three|four|five|six|[2-6]) (?:things|items|points|tasks|steps)\s*[:.]\s*""", I)
    private val FOLLOWING_CUE = Regex("""\bthe following(?: things| items| points| tasks| steps)?\s*[:.]\s*""", I)
    // "Shopping list: ..." must be the whole announcing sentence, so "check the shopping list." is not one.
    private val NAMED_CUE = Regex(
        """(?:^|(?<=[.!?]\s)|(?<=\n))(?:(?:my|our|the) )?(?:shopping|grocery|to-?do|to do|packing) list""" +
            """(?: for [\w'’]+(?: [\w'’]+)?)?\s*[:.,]\s*""", I
    )
    private val SERIES_END = Regex("""[.!?](?=\s|$)|\n|$""")
    // A part that starts like a clause means the next sentence just carried on.
    private val NOT_AN_ITEM = Regex(
        """^(?:if|but|because|so|when|which|who|while|although|then|i|he|she|they|we|you|it|this|that|these|those|there)\b""", I
    )

    /** "I need three things: milk, eggs and bread." -> a numbered list; "shopping list: ..." -> bullets. */
    fun announcedLists(text: String): String {
        COUNT_CUE.find(text)?.let { m -> listAfter(text, m, COUNTS.getValue(m.groupValues[1].lowercase()))?.let { return it } }
        FOLLOWING_CUE.find(text)?.let { m -> listAfter(text, m, null)?.let { return it } }
        NAMED_CUE.find(text)?.let { m -> listAfter(text, m, null)?.let { return it } }
        return text
    }

    /** [count] items numbered when the speaker said how many; otherwise three or more as bullets. */
    private fun listAfter(text: String, cue: MatchResult, count: Int?): String? {
        val from = cue.range.last + 1
        val end = SERIES_END.find(text, from) ?: return null
        val series = text.substring(from, end.range.first)
        val parts = series.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
        if (parts.isEmpty()) return null
        // The last two are often joined only by "and".
        val last = parts.removeAt(parts.lastIndex).replace(Regex("""^and\s+""", I), "")
        val joined = last.split(Regex("""\s+and\s+""", I))
        val needsSplit = if (count != null) parts.size + 1 < count else parts.size >= 1 && joined.size == 2
        if (needsSplit && joined.size == 2) parts.addAll(joined) else parts.add(last)
        if (if (count != null) parts.size != count else parts.size < 3) return null
        if (parts.any { it.split(Regex("\\s+")).size > 6 || NOT_AN_ITEM.containsMatchIn(it) }) return null
        val head = text.substring(0, from).trim().trimEnd(':', '.', ',').trim()
        val tail = text.substring(end.range.last + 1).trim()
        val sb = StringBuilder(head).append(':')
        parts.forEachIndexed { i, p -> sb.append('\n').append(if (count != null) "${i + 1}. " else "- ").append(p) }
        if (tail.isNotEmpty()) sb.append('\n').append(tail)
        return sb.toString()
    }

    // ---------- email ----------
    // After the greeting word only names (capitalised) or words like "team": "Hey can you," is not a greeting.
    private val GREETING = Regex(
        """^((?i:hi|hello|hey|dear|good (?:morning|afternoon|evening))""" +
            """(?: (?:(?i:mr|mrs|ms|dr)\. )?(?:\p{Lu}[\p{L}'’-]*|(?i:team|all|there|everyone|sir|madam|folks|both)\b)){0,3})""" +
            """\s*[,.!]\s+(?=\S)"""
    )
    private const val FORMAL_CLOSE = "best regards|kind regards|warm regards|regards|best wishes|yours sincerely|sincerely"
    private const val CASUAL_CLOSE = "many thanks|thanks so much|thanks|thank you|cheers|best"
    // Only after a finished sentence, and only followed by a name or nothing.
    private val SIGN_OFF = Regex(
        """(?<=[.!?\n])\s*\b((?i:$FORMAL_CLOSE|$CASUAL_CLOSE))\b[,.]?(?:\s+(\p{Lu}[\p{L}'’-]*(?:\s+\p{Lu}[\p{L}'’-]*)?))?\s*\.?\s*$"""
    )
    private val FORMAL_ONLY = Regex("^(?:$FORMAL_CLOSE)$", I)

    /**
     * Greeting, text and sign-off on their own lines. In an email app either one is enough; elsewhere only a
     * message with both a greeting and a formal sign-off ("regards", "sincerely") is laid out.
     */
    fun email(text: String, emailApp: Boolean): String {
        val greeting = GREETING.find(text)
        val close = SIGN_OFF.find(text)?.takeIf { greeting == null || it.range.first > greeting.range.last }
        val formal = close != null && FORMAL_ONLY.matches(close.groupValues[1])
        if (!emailApp && !(greeting != null && formal)) return text
        if (greeting == null && close == null) return text
        var body = text.substring(greeting?.let { it.range.last + 1 } ?: 0, close?.range?.first ?: text.length).trim()
        // A closing word alone with nothing before it is just a sentence.
        if (body.isEmpty()) return text
        body = body.replaceFirstChar { it.uppercaseChar() }
        val sb = StringBuilder()
        if (greeting != null) sb.append(greeting.groupValues[1].replaceFirstChar { it.uppercaseChar() }).append(",\n\n")
        sb.append(body)
        if (close != null) {
            val word = close.groupValues[1].replaceFirstChar { it.uppercaseChar() }
            val name = close.groupValues[2]
            sb.append("\n\n").append(word)
            if (name.isNotEmpty()) sb.append(",\n").append(name)
        }
        return sb.toString()
    }

    private val CLOSING_BLOCK = Regex("""\n\n(?:$FORMAL_CLOSE|$CASUAL_CLOSE)(?:,\n[^\n]+)?$""", I)

    /** True when the text ends in a sign-off block, which takes no full stop. */
    fun endsWithSignOff(text: String) = CLOSING_BLOCK.containsMatchIn(text)
}
