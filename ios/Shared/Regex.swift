import Foundation

/// A small wrapper so the Swift text rules read like the Kotlin ones. Positions are NSString (UTF-16) positions.
struct Rx {
    private let re: NSRegularExpression

    /// Patterns are fixed in the source, so a failure here is a programming error.
    init(_ pattern: String, ci: Bool = false, dotAll: Bool = false) {
        var o: NSRegularExpression.Options = []
        if ci { o.insert(.caseInsensitive) }
        if dotAll { o.insert(.dotMatchesLineSeparators) }
        re = try! NSRegularExpression(pattern: pattern, options: o)
    }

    struct Match {
        let range: NSRange
        let value: String
        private let groups: [String?]
        var end: Int { range.location + range.length }

        fileprivate init(_ r: NSTextCheckingResult, _ s: NSString) {
            range = r.range
            value = s.substring(with: r.range)
            groups = (0..<r.numberOfRanges).map { r.range(at: $0).location == NSNotFound ? nil : s.substring(with: r.range(at: $0)) }
        }

        /// The group, or "" when it took no part.
        subscript(_ i: Int) -> String { groups[i] ?? "" }
        func optional(_ i: Int) -> String? { groups[i] }
    }

    func all(_ s: String, from: Int = 0) -> [Match] {
        let ns = s as NSString
        return re.matches(in: s, options: [.withTransparentBounds], range: NSRange(location: from, length: ns.length - from))
            .map { Match($0, ns) }
    }

    func first(_ s: String, from: Int = 0) -> Match? {
        let ns = s as NSString
        guard from <= ns.length,
              let r = re.firstMatch(in: s, options: [.withTransparentBounds], range: NSRange(location: from, length: ns.length - from))
        else { return nil }
        return Match(r, ns)
    }

    func matches(_ s: String) -> Bool { first(s) != nil }

    /// True when the whole of [s] is one match.
    func matchesAll(_ s: String) -> Bool {
        guard let m = first(s) else { return false }
        return m.range.location == 0 && m.range.length == (s as NSString).length
    }

    /// Rebuilds [s], putting what [transform] returns in place of every match.
    func replace(_ s: String, _ transform: (Match) -> String) -> String {
        let ns = s as NSString
        var out = ""
        var last = 0
        for m in all(s) {
            out += ns.substring(with: NSRange(location: last, length: m.range.location - last))
            out += transform(m)
            last = m.end
        }
        return out + ns.substring(from: last)
    }

    /// Replaces every match with [text] exactly as written.
    func replace(_ s: String, with text: String) -> String { replace(s) { _ in text } }
}

extension String {
    /// The part before NSString position [i].
    func head(_ i: Int) -> String { (self as NSString).substring(to: i) }
    /// The part from NSString position [i].
    func tail(_ i: Int) -> String { (self as NSString).substring(from: i) }
    func slice(_ from: Int, _ to: Int) -> String { (self as NSString).substring(with: NSRange(location: from, length: to - from)) }
    var length16: Int { (self as NSString).length }
    var trimmed: String { trimmingCharacters(in: .whitespacesAndNewlines) }
    func trimmingEnd(_ chars: String) -> String {
        var t = Substring(self)
        while let c = t.last, chars.contains(c) { t = t.dropLast() }
        return String(t)
    }
    var upperFirst: String { prefix(1).uppercased() + dropFirst() }
    var lowerFirst: String { prefix(1).lowercased() + dropFirst() }
    var words: [String] { split(whereSeparator: { $0.isWhitespace }).map(String.init) }
}
