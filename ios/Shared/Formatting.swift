import Foundation

/// Text formatting steps used by [Cleanup]: recognizer artefacts, spoken brackets, quotes and bullets,
/// like-for-like corrections, numbered lists and vocabulary. A port of Formatting.kt.
enum Formatting {
    // MARK: recognizer artefacts
    private static let artefact = Rx(
        #"[\[(]\s*(?:blank[_ ]audio|silence|music|applause|laughter|laughs|laughing|noise|background noise|"#
        + #"inaudible|no speech|static|wind|beep|bell|coughs?|coughing|sighs?|clears throat)\s*[\])]"#, ci: true)

    static func removeArtefacts(_ text: String) -> String { artefact.replace(text, with: " ") }

    // MARK: spoken brackets, quotes, bullets
    private static let openParen = Rx(#"\s*\bopen (?:parenthesis|parentheses|paren|bracket)\b[,.]?\s*"#, ci: true)
    private static let closeParen = Rx(#"[,.]?\s*\bclose (?:parenthesis|parentheses|paren|bracket)\b"#, ci: true)
    private static let openQuote = Rx(#"\s*\bopen (?:quotes?|quotation marks?)\b[,.]?\s*"#, ci: true)
    private static let closeQuote = Rx(#"[,.]?\s*\b(?:close (?:quotes?|quotation marks?)|end quote|unquote)\b"#, ci: true)
    private static let bullet = Rx(#"[,;]?\s*\bbullet point\b[,.:]?\s*"#, ci: true)

    static func spokenCommands(_ text: String) -> String {
        var t = openParen.replace(text, with: " (")
        t = closeParen.replace(t, with: ")")
        t = openQuote.replace(t, with: " \"")
        t = closeQuote.replace(t, with: "\"")
        return bullet.replace(t, with: "\n- ")
    }

    // MARK: like-for-like self-correction
    private static let ampm = #"(?:\s?(?:[ap]\.?m\.?|o'clock))?"#
    private static let num = #"(?:\d{1,2}(?::\d{2})?"# + ampm + #"|\d+(?:\.\d+)?|(?:one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)"# + ampm + ")"
    private static let day = #"(?:(?:mon|tues|wednes|thurs|fri|satur|sun)day|today|tomorrow|tonight|yesterday)"#
    private static let fixNumber = Rx(#"\b"# + num + #"\s*,?\s+actually,?\s+("# + num + #")(?!\w)"#, ci: true)
    private static let fixDay = Rx(#"\b"# + day + #"\s*,?\s+actually,?\s+("# + day + #")(?!\w)"#, ci: true)

    static func likeForLike(_ text: String) -> String {
        fixDay.replace(fixNumber.replace(text) { $0[1] }) { $0[1] }
    }

    // MARK: numbered lists
    private static let wordNumbers = ["one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"]
    private static let marker = Rx(
        #"(?:\b(?:number|step)\s+(one|two|three|four|five|six|seven|eight|nine|ten|\d{1,2})\b[,.:]?|(?<![\w.,])(\d{1,2})[.)](?=\s|$))\s*"#, ci: true)
    private static let commaMarker = Rx(#"(?<![\w.,'’])(one|two|three|four|five|six|seven|eight|nine|ten|\d{1,2}),(?=\s|$)\s*"#, ci: true)
    private static let ordinalMarker = Rx(
        #"\b(first of all|firstly|first|secondly|second|thirdly|third|fourthly|fourth|fifthly|fifth)\b"#
        + #"(?:,|(?=\s+(?:I|we|you|they|he|she)\b))\s*"#, ci: true)
    private static let nextMarker = Rx(#"\b(then|next|finally|lastly)\b(?:,|(?=\s+(?:I|we|you|they|he|she)\b))\s*"#, ci: true)
    private static let ordinals = ["first", "second", "third", "fourth", "fifth"]

    private static let lastItemEnd = Rx(#"(?<=[.!?])\s+|[ \t]*\n|(?<=[a-z])\s+(?=(?:After that|After this|Also|Thanks|Best regards)\b)"#)
    private static let listStartAfter = ".:!?\n"
    private static let clauseEnd = ".,;:!?\n"

    private static let announces = Rx(#"\b(?:plan|list|things?|items?|steps?|following|agenda|tasks?|points?)\b"#, ci: true)
    private static let openingSo = Rx(#"^(?:(?:okay|ok|alright)[,.]?\s+)?so(?:\s+yeah)?,\s*"#, ci: true)

    private static func intro(_ raw: String) -> String {
        var t = openingSo.replace(raw.trimmed.trimmingEnd(",;").trimmed, with: "")
        let stem = t.trimmingEnd(".")
        let sentence = stem.split(omittingEmptySubsequences: false, whereSeparator: { ".!?\n".contains($0) }).last.map(String.init) ?? stem
        if announces.matches(sentence), let last = t.last, !"!?:".contains(last) { t = t.trimmingEnd(".") + ":" }
        return t.upperFirst
    }

    private static func item(_ raw: String) -> String {
        let t = raw.trimmed.trimmingEnd(",; ")
        return t.hasSuffix(".") && !t.hasSuffix("..") ? String(t.dropLast()) : t
    }

    private static func numberValue(_ w: String) -> Int {
        let l = w.lowercased()
        return Int(l) ?? ((wordNumbers.firstIndex(of: l) ?? -1) + 1)
    }

    private struct Markers {
        let rx: Rx
        let isOrdinal: Bool
        let value: (Rx.Match) -> Int
        let follows: (_ n: Int, _ lead: String) -> Bool
    }

    private static func afterClause(_ lead: String) -> Bool { lead.last.map { clauseEnd.contains($0) } ?? false }

    private static let markerKinds: [Markers] = [
        Markers(rx: marker, isOrdinal: false, value: { numberValue($0.optional(1) ?? $0[2]) }, follows: { _, _ in true }),
        Markers(rx: commaMarker, isOrdinal: false, value: { numberValue($0[1]) }, follows: { n, lead in n > 2 || afterClause(lead) }),
        Markers(rx: ordinalMarker, isOrdinal: true, value: { m in
            (ordinals.firstIndex { m[1].lowercased().hasPrefix($0) } ?? -1) + 1
        }, follows: { _, lead in afterClause(lead) }),
    ]

    static func numberedLists(_ text: String) -> String {
        for kind in markerKinds { if let list = list(from: text, kind) { return list } }
        return text
    }

    private static func list(from text: String, _ kind: Markers) -> String? {
        func lead(_ m: Rx.Match) -> String { text.head(m.range.location).trimmingEnd(" \t") }
        let markers = kind.rx.all(text)
        for start in markers.indices {
            if kind.value(markers[start]) != 1 { continue }
            if let c = lead(markers[start]).last, !listStartAfter.contains(c) { continue }
            var run = [markers[start]]
            for j in (start + 1)..<max(start + 1, markers.count) {
                let n = run.count + 1
                if kind.value(markers[j]) == n && kind.follows(n, lead(markers[j])) { run.append(markers[j]) }
            }
            if kind.isOrdinal {
                for m in nextMarker.all(text, from: run[run.count - 1].end) {
                    if afterClause(lead(m)) && (run.count > 1 || m.value.contains(",")) { run.append(m) }
                    if run.count > 1 && ["finally", "lastly"].contains(m[1].lowercased()) { break }
                }
            }
            if run.count < 2 { continue }
            var items: [String] = []
            for k in 0..<(run.count - 1) { items.append(item(text.slice(run[k].end, run[k + 1].range.location))) }
            let rest = text.tail(run[run.count - 1].end)
            let end = lastItemEnd.first(rest)?.range.location ?? rest.length16
            items.append(item(rest.head(end)))
            let tail = rest.tail(end)
            let remainder = tail.trimmed
            let breaks = max(1, tail.prefix(while: { $0.isWhitespace }).filter { $0 == "\n" }.count)
            if items.contains(where: { $0.trimmed.isEmpty }) { continue }
            let head = intro(text.head(run[0].range.location))
            var out = head.isEmpty ? "" : head + "\n"
            out += items.enumerated().map { "\($0.offset + 1). \($0.element)" }.joined(separator: "\n")
            if !remainder.isEmpty { out += String(repeating: "\n", count: breaks) + remainder }
            return out
        }
        return nil
    }

    // MARK: vocabulary
    /// Dictionary lines without "=" are vocabulary words to spell exactly as written. "#" starts a comment.
    static func parseVocabulary(_ text: String) -> [String] {
        text.components(separatedBy: .newlines).map { $0.trimmed }
            .filter { !$0.isEmpty && !$0.hasPrefix("#") && !$0.contains("=") }
    }

    private static let word = Rx(#"\p{L}[\p{L}\p{N}'’]*"#)

    private static func unusualCasing(_ v: String) -> Bool { v.dropFirst().contains { $0.isUppercase } }
    private static func recases(_ v: String) -> Bool { unusualCasing(v) || v.words.contains { !CommonWords.contains($0) } }

    static func applyVocabulary(_ text: String, _ vocabulary: [String]) -> String {
        if vocabulary.isEmpty { return text }
        var t = text
        for v in vocabulary.filter(recases).sorted(by: { $0.count > $1.count }) {
            t = Rx(#"(?<![\p{L}\p{N}])"# + NSRegularExpression.escapedPattern(for: v) + #"(?![\p{L}\p{N}])"#, ci: true).replace(t, with: v)
        }
        let fuzzy = vocabulary.filter { $0.count >= 6 && word.matchesAll($0) }
        if fuzzy.isEmpty { return t }
        let exact = Set(vocabulary.map { $0.lowercased() })
        return word.replace(t) { m in
            let w = m.value
            if w.count < 6 || exact.contains(w.lowercased()) || CommonWords.contains(w) { return w }
            return fuzzy.first { candidate in
                let a = w.lowercased(), b = candidate.lowercased()
                let inflection = a.hasPrefix(b) || b.hasPrefix(a)
                return !inflection && a.first == b.first && editDistanceAtMostOne(a, b)
            } ?? w
        }
    }

    /// True when the two differ by exactly one insertion, deletion or substitution.
    static func editDistanceAtMostOne(_ x: String, _ y: String) -> Bool {
        let a = Array(x), b = Array(y)
        if a == b || abs(a.count - b.count) > 1 { return false }
        var i = 0, j = 0, edits = 0
        while i < a.count && j < b.count {
            if a[i] == b[j] { i += 1; j += 1; continue }
            edits += 1
            if edits > 1 { return false }
            if a.count > b.count { i += 1 } else if a.count < b.count { j += 1 } else { i += 1; j += 1 }
        }
        return edits + (a.count - i) + (b.count - j) == 1
    }
}
