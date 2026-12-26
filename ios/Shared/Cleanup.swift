import Foundation

/// Rule-based cleanup. A port of Cleanup.kt (and the Mac app's cleanup.py), so every platform cleans text the same way.
enum Cleanup {
    private static let filler = Rx(#"\b(?:um+|uh+|uhm+|erm+|er|ah+|hmm+|mmm+)\b[,.]?\s*"#, ci: true)

    private static let spokenPairs: [(String, String)] = [
        ("new paragraph", "\n\n"), ("new line", "\n"), ("newline", "\n"),
        ("question mark", "?"), ("exclamation mark", "!"), ("exclamation point", "!"),
        ("full stop", "."), ("period", "."), ("comma", ","), ("colon", ":"), ("semicolon", ";"),
    ]
    private static let spokenRules: [(Rx, String)] = spokenPairs.map { word, rep in
        (Rx(#"([,.?!]?)\s*\b"# + NSRegularExpression.escapedPattern(for: word) + #"\b[,.?!]?"#, ci: true), rep)
    }
    // The spoken commands below are also ordinary words ("don't forget that...", "what I mean by that"), so they
    // act only as a clause of their own: after punctuation or a hesitation, and (to delete) before one too.
    private static let hesitation = #"(?:(?:um+|uh+|uhm+|erm+|er)\b[,.]?\s+)"#
    private static let leadIn = #"(?:(?:um+|uh+|uhm+|erm+|er|oh|no|wait|actually|sorry|okay|ok)\b[,.]?\s+)"#
    private static let clauseOver = #"\b(?:\s*[,.!;:…—–]+\s*|[ \t]*\n\s*|\s+(?=\#(hesitation))|\s*$)"#
    // "Hey Sam, delete that." is a message: after only a comma, "delete/forget that" needs words to follow it.
    private static let scratch = Rx(
        #"(?:^\s*\#(leadIn)*|[,.!?;:…—–\n]+\s*\#(leadIn)*|\s\#(leadIn)+)scratch that\#(clauseOver)"#
        + #"|[.!?;…—–\n]+\s*\#(hesitation)*(?:delete|forget) that(?![,.]?\s*please\b)\#(clauseOver)"#
        + #"|(?:,\s*\#(hesitation)*|\s\#(hesitation)+)(?:delete|forget) that(?![,.]?\s*please\b)\#(clauseOver)(?=\S)"#, ci: true)
    // Not "no wait time", "actually no one", or "I mean" before a new clause ("I mean it", "I mean, we left").
    private static let correct = Rx(
        #"(?:(?:[,;…—–]\s*|(?<=[.!\n])\s*)\#(hesitation)*|\s\#(hesitation)+)"#
        + #"(?:no,? wait\b(?!\s+(?:times?|lists?|at all|for|until|till|here)\b)(?![,.]?\s+(?:and|or)\b)|actually no\b(?!\s+(?:one|longer|more|matter)\b))[,.]?\s*"#
        + #"|(?:(?:[,;…—–]|\.{2,})\s*\#(hesitation)*|\s\#(hesitation)+)(i mean)\b"#
        + #"(?![,.]?\s*(?:i|we|you|he|she|it|they|there|that|this|these|those|who|what|when|if|how|why|because)\b)[,.]?\s*"#, ci: true)
    private static let stutter = Rx(#"\b(\w+)(?:\s+\1\b)+"#, ci: true)
    private static let firstWordBreak = Rx(#"^[^,.!?;\n]+"#)
    // "a period of time", "the new line of phones": the word is meant, not the punctuation.
    // Not the "that" of "scratch that comma buy eggs".
    private static let determinerBefore = Rx(#"\b(?:a|an|the|this|(?<!scratch )that|each|every|per|my|your|our)\s*$"#, ci: true)
    private static let ofAfter = Rx(#"^\s*of\b"#, ci: true)
    // "trial period", "a long period", "a 30 day period". Words that also end sentences ("too long period") count
    // only after a determiner.
    private static let periodNounBefore = Rx(
        #"(?:\b(?:trial|(?<!further )notice|grace|probation|probationary|cooling[- ]off|incubation|transition|"#
        + #"transitional|billing|reporting|retention|rental|menstrual|another|their|its)"#
        + #"|\b(?:a|an|the|this|that|each|every|my|your|our|their|its)\s+(?:very\s+)?(?:long|longer|short|shorter|"#
        + #"brief|limited|extended|entire|whole|same|current|previous|following|initial|final|first|second|third|"#
        + #"last|next|difficult|busy|quiet|waiting|time)"#
        + #"|\b(?:\d{2,}|[2-9]|two|three|four|five|six|seven|eight|nine|ten|twelve|thirty|sixty|ninety)[- ]"#
        + #"(?:minute|hour|day|week|month|year))\s*$"#, ci: true)
    // "the contract period ends Friday", "a period drama".
    private static let periodNounAfter = Rx(
        #"^\s*(?:ends|ended|starts|started|begins|began|expires|expired|lasts|lasted|dramas?|pieces?|pains?|cramps?)\b"#, ci: true)
    // "the exam period is in May": any word after a determiner, when a verb follows.
    private static let determinerWordBefore = Rx(#"\b(?:a|an|the|this|that|each|every|my|your|our|their|its)\s+[\w'-]+\s*$"#, ci: true)
    private static let verbAfter = Rx(#"^\s*(?:is|was|will|has|had)\b"#, ci: true)
    // Where the current sentence starts: a correction never deletes further back than this.
    private static let sentenceHead = Rx(#"^[\s\S]*(?:[.!?][ \t\n]+|\n)"#)
    // "Can you, uh, can you" or "Can you,. Can you": words started again after a hesitation.
    private static let restart = Rx(
        #"\b(\w+(?:['’]\w+)?(?:[ \t]+\w+(?:['’]\w+)?){0,2})"#
        + #"(?:[,.…]*[ \t]*\b(?:um+|uh+|erm+)\b[,.…]*|[ \t]*(?:,[ \t]*\.+|,?[ \t]*(?:\.{2,}|…)))"#
        + #"[ \t]*\1\b"#, ci: true)

    static func spokenPunctuation(_ text: String) -> String {
        var t = text
        for (rule, rep) in spokenRules {
            let src = t
            t = rule.replace(src) { m in
                let before = src.head(m.range.location)
                let after = src.tail(m.end)
                if determinerBefore.matches(before) || ofAfter.matches(after) { return m.value }
                if m[1].isEmpty, m.value.lowercased().contains("period"),
                   periodNounBefore.matches(before) || periodNounAfter.matches(after)
                    || (determinerWordBefore.matches(before) && verbAfter.matches(after)) { return m.value }
                if rep.hasPrefix("\n") {
                    let lead = m[1]
                    return ((lead == "." || lead == "?" || lead == "!") ? lead : "") + rep
                }
                return rep
            }
        }
        return t
    }

    /// "Meet at 3. Scratch that. Meet at 4." -> "Meet at 4."
    static func scratchThat(_ text: String) -> String {
        var t = text
        while let m = scratch.first(t) {
            let before = t.head(m.range.location)
            let after = t.tail(m.end)
            var kept = ""
            if let i = before.lastIndex(where: { ".!?\n".contains($0) }) { kept = String(before[...i]) }
            t = (kept + " " + after).trimmed
        }
        return t
    }

    /// "Send it to John, no wait, to Mike." -> "Send it to Mike."
    static func selfCorrect(_ text: String) -> String {
        var t = text
        var from = 0
        while let m = correct.first(t, from: from) {
            let before = t.head(m.range.location).trimmingEnd(" \t\n")
            let after = t.tail(m.end)
            guard let mm = firstWordBreak.first(after) else { t = before + " " + after; from = 0; continue }
            let n = mm.value.words.count
            // "It was late, I mean the kids were asleep": longer than what it would replace, so not a correction.
            let sentence = before.lastIndex(where: { ".!?\n".contains($0) }).map { String(before[before.index(after: $0)...]) } ?? before
            if !m[1].isEmpty && n > sentence.words.count { from = m.end; continue }
            var words = before.components(separatedBy: " ")
            words[words.count - 1] = words[words.count - 1].trimmingEnd(",;")
            let core = before.trimmingEnd(".!? ")
            let current = sentenceHead.first(core).map { core.tail($0.end) } ?? core
            let drop = min(n, current.words.count)
            let kept = drop < words.count ? Array(words[0..<(words.count - drop)]) : []
            t = (kept.joined(separator: " ") + " " + after).trimmed
            from = 0 // the text got shorter
        }
        return t
    }

    static func removeRestarts(_ text: String) -> String { restart.replace(text) { $0[1] } }

    static func removeFillers(_ text: String) -> String { filler.replace(text, with: "") }

    static func removeStutters(_ text: String) -> String {
        stutter.replace(text) { m in
            let word = m[1]
            let exempt = ["had", "that"].contains(word.lowercased()) || word.allSatisfy { $0.isNumber }
            return exempt ? m.value : word
        }
    }

    private static let ws = Rx(#"[ \t]+"#)
    private static let newlineWs = Rx(#"[ \t]*\n[ \t]*"#)
    private static let spaceBeforePunct = Rx(#"[ \t]+([,.!?;:])"#)
    private static let doublePunct = Rx(#"([,.!?;:])\1+"#)
    private static let leadingPunct = Rx(#"^[,.;:\s]+"#)
    private static let loneI = Rx(#"\bi\b(?!\.)"#)
    private static let sentenceStart = Rx(#"(^(?:- )?|[.!?]\s+|\n(?:- )?)([a-z][\w']*)"#)

    static func tidy(_ text: String, protectedWords: Set<String> = []) -> String {
        var t = ws.replace(text, with: " ")
        t = newlineWs.replace(t, with: "\n")
        t = spaceBeforePunct.replace(t) { $0[1] }
        t = doublePunct.replace(t) { $0[1] }
        t = leadingPunct.replace(t, with: "")
        t = loneI.replace(t, with: "I")
        t = sentenceStart.replace(t) { m in
            protectedWords.contains(m[2]) ? m.value : m[1] + m[2].upperFirst
        }
        return t.trimmed
    }

    private static func replacePhrases(_ text: String, _ mapping: [String: String]) -> String {
        var t = text
        for src in mapping.keys.sorted(by: { $0.count > $1.count }) {
            t = Rx(#"\b"# + NSRegularExpression.escapedPattern(for: src) + #"\b"#, ci: true).replace(t, with: mapping[src] ?? "")
        }
        return t
    }

    static func protectedWords(_ dictionary: [String: String], snippets: [String: String] = [:],
                               vocabulary: [String] = []) -> Set<String> {
        Set((Array(dictionary.values) + Array(snippets.values) + vocabulary).compactMap { $0.words.first })
    }

    static func clean(_ text: String, dictionary: [String: String] = [:], snippets: [String: String] = [:],
                      style: String = Styles.asSpoken, spoken: Bool = true, vocabulary: [String] = [],
                      email: Bool = false) -> String {
        var t = Formatting.removeArtefacts(text)
        if spoken {
            t = spokenPunctuation(t)
            t = Formatting.spokenCommands(t)
        }
        t = scratchThat(t)
        t = Formatting.likeForLike(t)
        t = selfCorrect(t)
        t = removeRestarts(t)
        t = removeFillers(t)
        t = removeStutters(t)
        let numbered = Formatting.numberedLists(t)
        t = numbered != t ? numbered : Layout.announcedLists(t)
        t = tidy(t, protectedWords: protectedWords(dictionary, snippets: snippets, vocabulary: vocabulary))
        t = Formatting.applyVocabulary(t, vocabulary)
        t = replacePhrases(t, dictionary)
        t = replacePhrases(t, snippets)
        t = Layout.email(t, emailApp: email)
        return Styles.apply(t, style)
    }
}
