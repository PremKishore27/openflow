import Foundation

/// Lists announced in words and the shape of an email. A port of Layout.kt.
enum Layout {
    private static let counts = ["two": 2, "three": 3, "four": 4, "five": 5, "six": 6, "2": 2, "3": 3, "4": 4, "5": 5, "6": 6]

    private static let countCue = Rx(#"\b(two|three|four|five|six|[2-6]) (?:things|items|points|tasks|steps)\s*[:.]\s*"#, ci: true)
    private static let followingCue = Rx(#"\bthe following(?: things| items| points| tasks| steps)?\s*[:.]\s*"#, ci: true)
    private static let namedCue = Rx(
        #"(?:^|(?<=[.!?]\s)|(?<=\n))(?:(?:my|our|the) )?(?:shopping|grocery|to-?do|to do|packing) list"#
        + #"(?: for [\w'’]+(?: [\w'’]+)?)?\s*[:.,]\s*"#, ci: true)
    private static let seriesEnd = Rx(#"[.!?](?=\s|$)|\n|$"#)
    // A part that starts like a clause means the next sentence just carried on.
    private static let notAnItem = Rx(
        #"^(?:if|but|because|so|when|which|who|while|although|then|i|he|she|they|we|you|it|this|that|these|those|there)\b"#, ci: true)
    private static let leadingAnd = Rx(#"^and\s+"#, ci: true)
    private static let joiningAnd = Rx(#"\s+and\s+"#, ci: true)

    static func announcedLists(_ text: String) -> String {
        if let m = countCue.first(text), let l = list(text, m, count: counts[m[1].lowercased()]) { return l }
        if let m = followingCue.first(text), let l = list(text, m, count: nil) { return l }
        if let m = namedCue.first(text), let l = list(text, m, count: nil) { return l }
        return text
    }

    private static func list(_ text: String, _ cue: Rx.Match, count: Int?) -> String? {
        let from = cue.end
        guard let end = seriesEnd.first(text, from: from) else { return nil }
        let series = text.slice(from, end.range.location)
        var parts = series.split(whereSeparator: { $0 == "," || $0 == ";" }).map { String($0).trimmed }.filter { !$0.isEmpty }
        if parts.isEmpty { return nil }
        let last = leadingAnd.replace(parts.removeLast(), with: "")
        let joined = joiningAnd.replace(last, with: "\u{1}").components(separatedBy: "\u{1}")
        let needsSplit = count.map { parts.count + 1 < $0 } ?? (parts.count >= 1 && joined.count == 2)
        if needsSplit && joined.count == 2 { parts += joined } else { parts.append(last) }
        if let count { if parts.count != count { return nil } } else if parts.count < 3 { return nil }
        if parts.contains(where: { $0.words.count > 6 || notAnItem.matches($0) }) { return nil }
        let head = text.head(from).trimmed.trimmingEnd(":.,").trimmed
        let tail = text.tail(end.end).trimmed
        var out = head + ":"
        for (i, p) in parts.enumerated() { out += "\n" + (count != nil ? "\(i + 1). " : "- ") + p }
        if !tail.isEmpty { out += "\n" + tail }
        return out
    }

    // MARK: email
    // After the greeting word only names (capitalised) or words like "team": "Hey can you," is not a greeting.
    private static let greetingRx = Rx(
        #"^((?i:hi|hello|hey|dear|good (?:morning|afternoon|evening))"#
        + #"(?: (?:(?i:mr|mrs|ms|dr)\. )?(?:\p{Lu}[\p{L}'’-]*|(?i:team|all|there|everyone|sir|madam|folks|both)\b)){0,3})"#
        + #"\s*[,.!]\s+(?=\S)"#)
    private static let formalClose = "best regards|kind regards|warm regards|regards|best wishes|yours sincerely|sincerely"
    private static let casualClose = "many thanks|thanks so much|thanks|thank you|cheers|best"
    private static let signOff = Rx(
        #"(?<=[.!?\n])\s*\b((?i:"# + formalClose + "|" + casualClose
        + #"))\b[,.]?(?:\s+(\p{Lu}[\p{L}'’-]*(?:\s+\p{Lu}[\p{L}'’-]*)?))?\s*\.?\s*$"#)
    private static let formalOnly = Rx("^(?:" + formalClose + ")$", ci: true)
    private static let closingBlock = Rx(#"\n\n(?:"# + formalClose + "|" + casualClose + #")(?:,\n[^\n]+)?$"#, ci: true)

    /// Greeting, text and sign-off on their own lines. In email either one is enough; elsewhere only a message
    /// with both a greeting and a formal sign-off is laid out.
    static func email(_ text: String, emailApp: Bool) -> String {
        let greeting = greetingRx.first(text)
        var close = signOff.first(text)
        if let g = greeting, let c = close, c.range.location < g.end { close = nil }
        let formal = close.map { formalOnly.matches($0[1]) } ?? false
        if !emailApp && !(greeting != nil && formal) { return text }
        if greeting == nil && close == nil { return text }
        var body = text.slice(greeting?.end ?? 0, close?.range.location ?? text.length16).trimmed
        if body.isEmpty { return text }
        body = body.upperFirst
        var out = ""
        if let greeting { out += greeting[1].upperFirst + ",\n\n" }
        out += body
        if let close {
            out += "\n\n" + close[1].upperFirst
            if !close[2].isEmpty { out += ",\n" + close[2] }
        }
        return out
    }

    static func endsWithSignOff(_ text: String) -> Bool { closingBlock.matches(text) }
}
