import Foundation

/// Small typing rules for the keyboard's letters.
enum Typing {
    /// Whether the next letter starts a sentence. [before] is the text before the cursor; nil means an empty field.
    static func startsSentence(_ before: String?) -> Bool {
        guard let before, !before.trimmed.isEmpty else { return true }
        let text = before.trimmingEnd(" \t")
        if text.last == "\n" { return true }
        return text.count < before.count && ".!?".contains(text.last ?? " ")
    }

    /// Whether a second space should turn the first into a full stop: "word " + space = "word. "
    static func makesFullStop(_ before: String?) -> Bool {
        guard let before, before.last == " ", let previous = before.dropLast().last else { return false }
        return previous.isLetter || previous.isNumber || ")\"”’".contains(previous)
    }
}
