import Foundation

/// Running totals for Home: counts only, no text. A port of Stats.kt.
struct StatsState: Codable, Equatable {
    var words = 0
    var seconds = 0.0
    /// Day number of the last dictation, and the run of consecutive days ending then.
    var lastDay: Int? = nil
    var streak = 0
}

enum Stats {
    static let typingWordsPerMinute = 40.0

    static func countWords(_ text: String) -> Int {
        text.words.filter { w in w.contains { $0.isLetter || $0.isNumber } }.count
    }

    static func day(_ date: Date, calendar: Calendar = .current) -> Int {
        let parts = calendar.dateComponents([.year, .month, .day], from: date)
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC")!
        return Int(utc.date(from: parts)!.timeIntervalSince1970 / 86_400)
    }

    static func record(_ s: StatsState, text: String, seconds: Double, day: Int) -> StatsState {
        let streak = s.lastDay == day ? s.streak : (s.lastDay == day - 1 ? s.streak + 1 : 1)
        return StatsState(words: s.words + countWords(text), seconds: s.seconds + max(0, seconds), lastDay: day, streak: streak)
    }

    static func wordsPerMinute(_ s: StatsState) -> Int {
        s.seconds <= 0 ? 0 : Int((Double(s.words) / (s.seconds / 60)).rounded())
    }

    static func minutesSaved(_ s: StatsState) -> Double { max(0, Double(s.words) / typingWordsPerMinute - s.seconds / 60) }

    static func streak(_ s: StatsState, today: Int) -> Int { (s.lastDay == today || s.lastDay == today - 1) ? s.streak : 0 }

    static func duration(_ minutes: Double) -> String {
        let m = Int(minutes)
        if m < 1 { return "under a minute" }
        let h = m / 60, r = m % 60
        let mins = r == 1 ? "1 minute" : "\(r) minutes"
        if h == 0 { return mins }
        let hours = h == 1 ? "1 hour" : "\(h) hours"
        return r == 0 ? hours : "\(hours) \(mins)"
    }

    /// One plain sentence with your numbers, or a hint when nothing has been dictated yet.
    static func sentence(_ s: StatsState, today: Int) -> String {
        if s.words <= 0 { return "Nothing dictated yet. Tap the disc and speak." }
        let f = NumberFormatter()
        f.numberStyle = .decimal
        f.locale = Locale(identifier: "en_US")
        var out = "You've dictated \(f.string(from: NSNumber(value: s.words)) ?? "\(s.words)") \(s.words == 1 ? "word" : "words")"
        let wpm = wordsPerMinute(s)
        if wpm > 0 { out += " at \(wpm) words a minute" }
        out += "."
        let saved = minutesSaved(s)
        if saved >= 1 { out += " That's about \(duration(saved)) saved over typing." }
        let run = streak(s, today: today)
        if run > 0 { out += " \(run) \(run == 1 ? "day" : "days") in a row." }
        return out
    }
}

/// One past dictation, kept only on this device.
struct HistoryEntry: Codable, Equatable, Identifiable {
    var id = UUID()
    var time: Date
    var text: String
    /// The speech recognizer's own words, before cleanup.
    var heard = ""
}

enum History {
    static let limit = 200
    static func adding(_ e: HistoryEntry, to list: [HistoryEntry]) -> [HistoryEntry] { Array(([e] + list).prefix(limit)) }
}
