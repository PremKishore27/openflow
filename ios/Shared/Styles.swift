import Foundation

/// Writing styles. A port of the style rules in Styles.kt. (iOS does not tell a keyboard which app it is in,
/// so on iPhone you choose one style.)
enum Styles {
    static let asSpoken = "default"
    static let formal = "formal"
    static let casual = "casual"
    static let veryCasual = "very casual"
    static let all = [asSpoken, formal, casual, veryCasual]

    static func name(_ style: String) -> String {
        switch style {
        case formal: return "Formal"
        case casual: return "Casual"
        case veryCasual: return "Very casual"
        default: return "As spoken"
        }
    }

    static func hint(_ style: String) -> String {
        switch style {
        case formal: return "Full words and a full stop at the end:"
        case casual: return "No full stop on a one-line, one-sentence message:"
        case veryCasual: return "Small letters, no full stop:"
        default: return "Tidied up, otherwise as you said it:"
        }
    }

    private static let sentenceStart = Rx(#"(^|[.!?]\s+|\n(?:- |\d{1,2}\. )?)([A-Z][\w'’]*)"#)
    private static let listLine = Rx(#"^(?:- |\d{1,2}\. )"#)
    private static let sentenceMark = Rx("[.!?]")
    private static let haveGotta = Rx(#"(?<=['’]ve |\bhave )gotta\b"#, ci: true)
    private static let slang: [(Rx, String)] = [("gonna", "going to"), ("wanna", "want to"), ("gotta", "have to"), ("kinda", "kind of")]
        .map { (Rx(#"\b"# + $0.0 + #"\b"#, ci: true), $0.1) }

    private static func sameCase(_ original: String, _ replacement: String) -> String {
        original.first?.isUppercase == true ? replacement.upperFirst : replacement
    }

    static func apply(_ text: String, _ style: String) -> String {
        switch style {
        case casual:
            if !text.contains("\n") && sentenceMark.all(text).count <= 1 && text.hasSuffix(".") { return String(text.dropLast()) }
            return text
        case veryCasual: return lower(text)
        case formal: return formalise(text)
        default: return text
        }
    }

    private static func lower(_ text: String) -> String {
        let t = sentenceStart.replace(text) { m in
            let w = m[2]
            let keep = w == "I" || w.hasPrefix("I'") || w.hasPrefix("I’") || w.dropFirst().contains { $0.isUppercase }
            return keep ? m.value : m[1] + w.lowercased()
        }
        return t.hasSuffix(".") ? String(t.dropLast()) : t
    }

    private static func formalise(_ text: String) -> String {
        var t = haveGotta.replace(text) { sameCase($0.value, "got to") }
        for (rx, rep) in slang { t = rx.replace(t) { sameCase($0.value, rep) } }
        let lastLine = t.components(separatedBy: "\n").last ?? t
        if let c = t.last, c.isLetter || c.isNumber || c == ")" || c == "\"", !listLine.matches(lastLine), !Layout.endsWithSignOff(t) {
            t += "."
        }
        return t
    }
}
