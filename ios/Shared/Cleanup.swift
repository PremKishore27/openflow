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
    private static let scratch = Rx(#"[,.]?\s*\b(?:scratch that|delete that|forget that)\b[,.]?\s*"#, ci: true)
    private static let correct = Rx(#"[,;]?\s*\b(?:no,? wait|i mean|actually no)\b[,.]?\s*"#, ci: true)
    private static let stutter = Rx(#"\b(\w+)(?:\s+\1\b)+"#, ci: true)
    private static let firstWordBreak = Rx(#"^[^,.!?;\n]+"#)
    // "a period of time", "the new line of phones": the word is meant, not the punctuation.
    private static let determinerBefore = Rx(#"\b(?:a|an|the|this|that|each|every|per|my|your|our)\s*$"#, ci: true)
    private static let ofAfter = Rx(#"^\s*of\b"#, ci: true)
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
                if determinerBefore.matches(src.head(m.range.location)) || ofAfter.matches(src.tail(m.end)) { return m.value }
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
        while let m = correct.first(t) {
            let before = t.head(m.range.location).trimmingEnd(" \t\n")
            let after = t.tail(m.end)
            guard let mm = firstWordBreak.first(after) else { t = before + " " + after; continue }
            let n = mm.value.words.count
            var words = before.components(separatedBy: " ")
            words[words.count - 1] = words[words.count - 1].trimmingEnd(",;")
            let kept = n < words.count ? Array(words[0..<(words.count - n)]) : []
            t = (kept.joined(separator: " ") + " " + after).trimmed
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
