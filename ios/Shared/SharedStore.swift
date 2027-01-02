import Foundation

/// Data shared between the OpenFlow app and its keyboard through the App Group container.
enum SharedStore {
    static let suite = UserDefaults(suiteName: "group.com.openflow.ios") ?? .standard
    private static let resultKey = "lastResult"
    private static let resultHeardKey = "lastResultHeard"
    private static let resultAtKey = "lastResultAt"

    static var spoken: Bool {
        get { suite.object(forKey: "spoken") as? Bool ?? true }
        set { suite.set(newValue, forKey: "spoken") }
    }

    static var dictionaryText: String {
        get { suite.string(forKey: "dictionary") ?? "open flow = OpenFlow" }
        set { suite.set(newValue, forKey: "dictionary") }
    }

    /// One "heard = written" pair per line. Blank or malformed lines are skipped.
    static func parseMap(_ text: String) -> [String: String] {
        var out: [String: String] = [:]
        for line in text.components(separatedBy: .newlines) {
            guard let i = line.firstIndex(of: "=") else { continue }
            let k = line[..<i].trimmingCharacters(in: .whitespaces)
            let v = line[line.index(after: i)...].trimmingCharacters(in: .whitespaces)
            if !k.isEmpty { out[k] = v }
        }
        return out
    }

    static var dictionary: [String: String] { parseMap(dictionaryText) }
    /// Dictionary lines without "=": words to spell exactly as written.
    static var vocabulary: [String] { Formatting.parseVocabulary(dictionaryText) }

    static var snippetsText: String {
        get { suite.string(forKey: "snippets") ?? "my email = you@example.com" }
        set { suite.set(newValue, forKey: "snippets") }
    }
    static var snippets: [String: String] { parseMap(snippetsText) }

    static var style: String {
        get { suite.string(forKey: "style") ?? Styles.asSpoken }
        set { suite.set(newValue, forKey: "style") }
    }

    /// Put greetings and sign-offs on their own lines, as in an email.
    static var emailLayout: Bool {
        get { suite.bool(forKey: "emailLayout") }
        set { suite.set(newValue, forKey: "emailLayout") }
    }

    static var historyEnabled: Bool {
        get { suite.object(forKey: "historyEnabled") as? Bool ?? true }
        set { suite.set(newValue, forKey: "historyEnabled") }
    }

    private static func read<T: Decodable>(_ key: String) -> T? {
        suite.data(forKey: key).flatMap { try? JSONDecoder().decode(T.self, from: $0) }
    }
    private static func write<T: Encodable>(_ value: T, _ key: String) { suite.set(try? JSONEncoder().encode(value), forKey: key) }

    static var stats: StatsState {
        get { read("stats") ?? StatsState() }
        set { write(newValue, "stats") }
    }

    static var history: [HistoryEntry] {
        get { read("history") ?? [] }
        set { write(newValue, "history") }
    }

    static func clearHistory() { suite.removeObject(forKey: "history") }

    /// Cleans what was heard with your settings.
    static func cleaned(_ heard: String) -> String {
        Cleanup.clean(heard, dictionary: dictionary, snippets: snippets, style: style, spoken: spoken,
                      vocabulary: vocabulary, email: emailLayout)
    }

    /// Counts the dictation and, if history is on, keeps it on this device.
    static func record(text: String, heard: String, seconds: Double, at date: Date = Date()) {
        stats = Stats.record(stats, text: text, seconds: seconds, day: Stats.day(date))
        if historyEnabled { history = History.adding(HistoryEntry(time: date, text: text, heard: heard), to: history) }
    }

    /// What the person said they type most (from onboarding). Stored only on this device.
    static var useCases: [String] {
        get { suite.stringArray(forKey: "useCases") ?? [] }
        set { suite.set(newValue, forKey: "useCases") }
    }

    /// The keyboard records that it has been shown, and whether Full Access is on, so the app can show setup ✓ marks.
    static func markKeyboardSeen(fullAccess: Bool) {
        suite.set(Date().timeIntervalSince1970, forKey: "kbSeenAt")
        suite.set(fullAccess, forKey: "kbFullAccess")
    }
    static var keyboardSeen: Bool { suite.double(forKey: "kbSeenAt") > 0 }
    static var keyboardFullAccess: Bool { suite.bool(forKey: "kbFullAccess") }

    /// The keyboard reads this once, shortly after you come back from OpenFlow.
    static func saveResult(_ text: String, heard: String) {
        suite.set(text, forKey: resultKey)
        suite.set(heard, forKey: resultHeardKey)
        suite.set(Date().timeIntervalSince1970, forKey: resultAtKey)
    }

    static func takeResult(maxAge: TimeInterval = 120) -> (text: String, heard: String)? {
        guard let text = suite.string(forKey: resultKey) else { return nil }
        let at = suite.double(forKey: resultAtKey)
        let heard = suite.string(forKey: resultHeardKey) ?? ""
        suite.removeObject(forKey: resultKey)
        suite.removeObject(forKey: resultHeardKey)
        suite.removeObject(forKey: resultAtKey)
        guard Date().timeIntervalSince1970 - at <= maxAge, !text.isEmpty else { return nil }
        return (text, heard)
    }
}
