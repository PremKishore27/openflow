import Foundation

/// The ways one dictation can read. A port of Versions.kt: after typing, the keyboard offers them as buttons that swap the text.
enum Version: String, CaseIterable {
    case exact = "Exact", clean = "Clean", formal = "Formal", chill = "Chill"
}

enum Versions {
    struct Option: Equatable {
        let version: Version
        let text: String
    }

    /// [raw] is what was heard; [clean] is what OpenFlow types. [fit] adapts a text to what is before the cursor.
    /// A version that reads the same as an earlier one is left out; clean is always there.
    static func of(raw: String, clean: String, fit: (String) -> String = { $0 }) -> [Option] {
        let cleanText = fit(clean)
        var seen: Set<String> = [cleanText]
        return [(Version.exact, raw.trimmed), (.clean, clean), (.formal, formal(clean)), (.chill, Styles.apply(clean, Styles.veryCasual))]
            .compactMap { version, text in
                if version == .clean { return Option(version: version, text: cleanText) }
                guard !text.trimmed.isEmpty else { return nil }
                let fitted = fit(text)
                return seen.insert(fitted).inserted ? Option(version: version, text: fitted) : nil
            }
    }

    /// Whether [text] is still right before the cursor. iOS may show a keyboard only the last part of a long text.
    static func isThere(_ text: String, before: String) -> Bool {
        if before.hasSuffix(text) { return true }
        guard !before.trimmed.isEmpty, text.hasSuffix(before) else { return false }
        return before.count >= 30 || before.first?.isWhitespace == true || text.dropLast(before.count).last?.isWhitespace == true
    }

    /// The formal style with contractions written out.
    static func formal(_ text: String) -> String { Styles.apply(expandContractions(text), Styles.formal) }

    private static let sentence = Rx(#"[^.!?\n]+[.!?]*|[.!?\n]+"#)
    /// Only forms with one meaning: "it's" (is, has) and "I'd" (would, had) are left alone.
    private static let endings: [(Rx, String)] = [
        (Rx(#"\b(I)['’]m\b"#, ci: true), " am"),
        (Rx(#"\b(you|we|they)['’]re\b"#, ci: true), " are"),
        (Rx(#"\b(I|you|we|they)['’]ve\b"#, ci: true), " have"),
        (Rx(#"\b(I|you|he|she|it|we|they)['’]ll\b"#, ci: true), " will"),
    ]
    /// Turned round in questions ("don't you", "isn't the"), where writing it out reads wrong.
    private static let notBefore = #"(?!\s+(?:I|you|he|she|it|we|they|there|this|that)\b)"#
    private static let negatives: [(Rx, String)] = [
        (Rx(#"\b(can)['’]t\b"# + notBefore, ci: true), "not"),
        (Rx(#"\b(w)on['’]t\b"# + notBefore, ci: true), "ill not"),
        (Rx(#"\b(do|does|did|is|are|was|were|have|has|had|would|could|should)n['’]t\b"# + notBefore, ci: true), " not"),
    ]

    static func expandContractions(_ text: String) -> String {
        sentence.replace(text) { m in
            var t = m.value
            for (rx, word) in endings { t = rx.replace(t) { $0[1] + word } }
            if !t.trimmed.hasSuffix("?") { for (rx, word) in negatives { t = rx.replace(t) { $0[1] + word } } }
            return t
        }
    }
}
