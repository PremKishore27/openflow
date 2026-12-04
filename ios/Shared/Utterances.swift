import Foundation

/// Everything said in one dictation. Apple's recognizer closes a stretch of speech at a pause and starts the next
/// from nothing, and its very last result can be empty, so the stretches are kept here.
struct Utterances {
    private var closedStretches: [String] = []
    private var draft = ""

    var text: String { (closedStretches + [draft]).filter { !$0.isEmpty }.joined(separator: " ") }

    /// `heard` is the recognizer's text for the current stretch; `closed` is true when it has finished that stretch.
    mutating func add(_ heard: String, closed: Bool) {
        let new = heard.trimmingCharacters(in: .whitespacesAndNewlines)
        // The same closing result sent twice is one stretch.
        if closed, draft.isEmpty, new == closedStretches.last { return }
        if !new.isEmpty { draft = new }
        if closed, !draft.isEmpty {
            closedStretches.append(draft)
            draft = ""
        }
    }
}
