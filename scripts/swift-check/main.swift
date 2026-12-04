import Foundation

// Checks the iPhone's text rules on a Mac against shared-tests/formatting-cases.tsv. Run: bash scripts/check-swift.sh
var failures = 0
var checks = 0
func check<T: Equatable>(_ got: T, _ want: T, _ what: String) {
    checks += 1
    if got != want { failures += 1; print("FAIL \(what)\n  want: \(String(reflecting: want))\n  got:  \(String(reflecting: got))") }
}

let file = try! String(contentsOfFile: CommandLine.arguments[1], encoding: .utf8)
for line in file.components(separatedBy: "\n") where !line.isEmpty && !line.hasPrefix("#") {
    let c = line.components(separatedBy: "\t").map { $0.replacingOccurrences(of: "\\n", with: "\n") }
    check(Cleanup.clean(c[2], style: c[0], email: c[1] == "yes"), c[3], c[2])
}

// The same examples the Android tests use.
check(Cleanup.clean("um, meet at 3, no wait, 4."), "Meet at 4.", "readme example")
check(Cleanup.clean("I'm home. Meet at 3. Scratch that. Meet at 4."), "I'm home. Meet at 4.", "scratch that")
check(Cleanup.clean("So, um, I think uh we should go"), "So, I think we should go", "fillers")
check(Cleanup.clean("Can you, uh, can you bring the the slides?"), "Can you bring the slides?", "restart")
check(Cleanup.clean("hello comma how are you question mark"), "Hello, how are you?", "spoken punctuation")
check(Cleanup.clean("a period of time"), "A period of time", "determiner")
check(Cleanup.clean("let's meet at 4 pm, actually 3 pm"), "Let's meet at 3 pm", "like for like")
check(Cleanup.clean("call me open parenthesis after 5 close parenthesis tomorrow"), "Call me (after 5) tomorrow", "parentheses")
check(Cleanup.clean("groceries bullet point milk bullet point eggs"), "Groceries\n- Milk\n- Eggs", "bullets")
check(Cleanup.clean("[BLANK_AUDIO] hello (music) world [silence]"), "Hello world", "artefacts")
check(Cleanup.clean("deploy to kubernetis", vocabulary: ["Kubernetes"]), "Deploy to Kubernetes", "vocabulary slip")
check(Cleanup.clean("the motion passed", vocabulary: ["Notion", "Mark"]), "The motion passed", "ordinary words")
check(Cleanup.clean("update ios today", vocabulary: ["iOS"]), "Update iOS today", "unusual casing")
check(Cleanup.clean("Send it to my email", snippets: ["my email": "a@b.de"]), "Send it to a@b.de", "snippet")
check(Cleanup.clean("sounds good.", style: "casual"), "Sounds good", "casual")
check(Cleanup.clean("i gotta go", style: "formal"), "I have to go.", "formal")
check(Cleanup.clean("Sounds Good. See you.", style: "very casual"), "sounds Good. see you", "very casual")
check(Cleanup.clean("We're number one in sales and number two in support."), "We're number one in sales and number two in support.", "not a list")

var s = Stats.record(StatsState(), text: "one two three", seconds: 60, day: 10)
s = Stats.record(s, text: "four five", seconds: 60, day: 11)
check(s.words, 5, "words")
check(s.streak, 2, "streak")
check(Stats.streak(s, today: 13), 0, "streak ends")
check(Stats.duration(192), "3 hours 12 minutes", "duration")
check(History.adding(HistoryEntry(time: Date(), text: "x"), to: Array(repeating: HistoryEntry(time: Date(), text: "y"), count: 200)).count, 200, "history limit")
check(ContextFit.fit("Hello", before: "I said"), " hello", "context fit")

// Apple's recognizer closes a stretch of speech at a pause and starts the next from nothing.
func heard(_ updates: [(String, Bool)]) -> String {
    var u = Utterances()
    for (text, closed) in updates { u.add(text, closed: closed) }
    return u.text
}
check(heard([("I need", false), ("I need milk", false)]), "I need milk", "one stretch grows")
check(heard([("I need milk", false), ("I need milk", true), ("", false)]), "I need milk", "empty last result keeps the words")
check(heard([("Hi there", false), ("Hi there", true), ("Call", false), ("Call me", false)]), "Hi there Call me", "a pause keeps earlier words")
check(heard([("One", true), ("Two", true), ("Three", false)]), "One Two Three", "several pauses")
check(heard([("Buy milk", false), ("Buy milk.", true)]), "Buy milk.", "closing text replaces the draft")
check(heard([("Yes", true), ("Yes", false), ("Yes", true)]), "Yes Yes", "saying it twice stays twice")
check(heard([("Hi there", true), ("Hi there", true)]), "Hi there", "a repeated closing result is not doubled")
check(heard([("Yes", true), ("Yes please", false)]), "Yes Yes please", "a new stretch may start like the last one")
check(heard([("Hi", false), ("", true)]), "Hi", "empty closing result keeps the draft")

print("\(checks) checks, \(failures) failed")
exit(failures == 0 ? 0 : 1)
