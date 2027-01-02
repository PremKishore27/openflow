import Combine
import SwiftUI
import UIKit

/// The OpenFlow keyboard: ordinary keys with dictation in the row above them. It listens and types right here.
/// If iOS refuses it the microphone, it opens the OpenFlow app, which records; the text is inserted when you come back.
final class KeyboardViewController: UIInputViewController {
    private let session = DictationSession()
    private let mic = WebAudioCapture()
    private let row = TopRowModel()
    private let keys = KeysView()
    private var watching = Set<AnyCancellable>()
    private var height: NSLayoutConstraint!
    /// What was just dictated, for undo and for swapping versions.
    private var typed: String?
    /// iOS has shown the dictated text in the field. Just after the keyboard opens it still reports an empty one.
    private var landed = false
    private var lastSpace = Date.distantPast

    // MARK: - Lifecycle

    override func viewDidLoad() {
        super.viewDidLoad()
        build()
        mic.attach(to: view)
        mic.onStarted = { [weak self] in self?.session.micStarted() }
        mic.onAudio = { [weak self] data, _ in if let buffer = WebAudioCapture.buffer(data) { self?.session.heard(buffer) } }
        mic.onEnded = { [weak self] reason in if reason != "stopped" { self?.session.micEnded() } }
        session.startMic = { [weak self] in self?.mic.start() }
        session.stopMic = { [weak self] in self?.mic.stop() }
        session.$phase.sink { [weak self] in
            if $0 == .idle { self?.row.notice = TopRowModel.ready } else { self?.forgetDictation() }
        }.store(in: &watching)
        session.$finished.compactMap { $0 }.receive(on: DispatchQueue.main)
            .sink { [weak self] _ in self?.insertPendingDictation() }.store(in: &watching)
        session.$message.compactMap { $0 }.sink { [weak self] in self?.say($0) }.store(in: &watching)
        session.$micFailed.filter { $0 }.receive(on: DispatchQueue.main)
            .sink { [weak self] _ in self?.recordInApp() }.store(in: &watching)
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        SharedStore.markKeyboardSeen(fullAccess: hasFullAccess)
        if !hasFullAccess { say("Turn on Allow Full Access for OpenFlow in Settings") }
        insertPendingDictation()
        matchField()
        updateShift()
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        keys.stopRepeating()
        // Never keep listening once the keyboard is gone.
        if session.phase == .listening { session.stop() } else if session.phase == .idle { session.cancel() }
    }

    override func viewWillLayoutSubviews() {
        super.viewWillLayoutSubviews()
        keys.showsGlobe = needsInputModeSwitchKey
        let pad = traitCollection.userInterfaceIdiom == .pad && traitCollection.horizontalSizeClass == .regular
        let keyHeight: CGFloat = pad ? 58 : traitCollection.verticalSizeClass == .compact ? 38 : 52
        height.constant = 56 + 4 * keyHeight + 8
    }

    override func textDidChange(_ textInput: UITextInput?) {
        super.textDidChange(textInput)
        if textDocumentProxy.hasText { landed = typed != nil }
        else if landed { forgetDictation() }   // sent, or cleared by the app
        matchField()
        updateShift()
    }

    /// Keys near the edge must react at once, not wait to see whether a swipe begins.
    override var preferredScreenEdgesDeferringSystemGestures: UIRectEdge { .all }

    private func build() {
        // Not .clear: iOS drops touches on fully see-through parts of a keyboard (the gaps between keys, thin symbols).
        view.backgroundColor = UIColor(white: 0.5, alpha: 0.01)
        keys.globeTarget = self
        keys.onKey = { [weak self] in self?.press($0) }
        keys.onDeleteHold = { [weak self] in self?.press(.delete) }

        let host = UIHostingController(rootView: TopRow(
            session: session, model: row,
            dictate: { [weak self] in self?.dictate() },
            openApp: { [weak self] in self?.openSettings() },
            pick: { [weak self] in self?.swap(to: $0) },
            undo: { [weak self] in self?.undo() }))
        host.view.backgroundColor = .clear
        addChild(host)
        for v in [host.view!, keys] {
            v.translatesAutoresizingMaskIntoConstraints = false
            view.addSubview(v)
        }
        host.didMove(toParent: self)
        height = view.heightAnchor.constraint(equalToConstant: 272)
        height.priority = UILayoutPriority(999)   // iOS sets its own height for a moment while rotating
        NSLayoutConstraint.activate([
            height,
            host.view.topAnchor.constraint(equalTo: view.topAnchor, constant: 4),
            host.view.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 6),
            host.view.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -6),
            host.view.heightAnchor.constraint(equalToConstant: 52),
            keys.topAnchor.constraint(equalTo: host.view.bottomAnchor),
            keys.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 3),
            keys.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -3),
            keys.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -4),
        ])
    }

    // MARK: - Typing

    private func press(_ key: KeysView.Key) {
        if key == .hide { return dismissKeyboard() }
        forgetDictation()
        if session.phase == .idle && hasFullAccess { row.notice = TopRowModel.ready }
        switch key {
        case .character(let c): textDocumentProxy.insertText(c)
        case .space:
            let now = Date()
            if now.timeIntervalSince(lastSpace) < 0.7, Typing.makesFullStop(textDocumentProxy.documentContextBeforeInput) {
                textDocumentProxy.deleteBackward()
                textDocumentProxy.insertText(". ")
                lastSpace = .distantPast
            } else {
                textDocumentProxy.insertText(" ")
                lastSpace = now
            }
            keys.page = .letters
        case .enter: textDocumentProxy.insertText("\n")
        case .delete: textDocumentProxy.deleteBackward()
        default: break
        }
        if keys.shift == .once { keys.shift = .off }
        updateShift()
    }

    /// Capital at the start of a sentence, unless the field asks for none.
    private func updateShift() {
        guard keys.shift != .locked else { return }
        switch textDocumentProxy.autocapitalizationType ?? .sentences {
        case .none: break
        case .allCharacters: keys.shift = .once
        case .words:
            let last = textDocumentProxy.documentContextBeforeInput?.last
            keys.shift = last == nil || last!.isWhitespace ? .once : .off
        default: keys.shift = Typing.startsSentence(textDocumentProxy.documentContextBeforeInput) ? .once : .off
        }
    }

    private func matchField() {
        overrideUserInterfaceStyle = textDocumentProxy.keyboardAppearance == .dark ? .dark : .unspecified
        switch textDocumentProxy.returnKeyType ?? .default {
        case .go: keys.returnTitle = "go"
        case .search, .google, .yahoo: keys.returnTitle = "search"
        case .send: keys.returnTitle = "send"
        case .next: keys.returnTitle = "next"
        case .done: keys.returnTitle = "done"
        case .join: keys.returnTitle = "join"
        default: keys.returnTitle = "return"
        }
    }

    // MARK: - Dictation

    private func say(_ notice: String) { row.notice = notice }

    private func dictate() {
        forgetDictation()
        guard hasFullAccess else { return say("Turn on Allow Full Access for OpenFlow in Settings") }
        session.start()
    }

    private func recordInApp() {
        openApp("openflow://record") { [weak self] opened in
            self?.say(opened ? "Speak in OpenFlow, then switch back to this app."
                             : "Open the OpenFlow app from your Home Screen, tap the disc, then come back.")
        }
    }

    private func openSettings() {
        openApp("openflow://home") { [weak self] in if !$0 { self?.say("Open the OpenFlow app from your Home Screen.") } }
    }

    /// Keyboards have no UIApplication.shared. Walk up the responder chain to the application instead.
    /// The older openURL: does nothing since iOS 18, and doesn't say so.
    private func openApp(_ address: String, done: @escaping (Bool) -> Void) {
        var responder: UIResponder? = self
        while let r = responder {
            if let app = r as? UIApplication, let url = URL(string: address) { return app.open(url, options: [:], completionHandler: done) }
            responder = r.next
        }
        done(false)
    }

    private func insertPendingDictation() {
        guard let result = SharedStore.takeResult() else { return }
        let before = textDocumentProxy.documentContextBeforeInput
        let protected = Cleanup.protectedWords(SharedStore.dictionary, vocabulary: SharedStore.vocabulary)
        let options = Versions.of(raw: result.heard, clean: result.text) { ContextFit.fit($0, before: before, protected: protected) }
        guard let clean = options.first(where: { $0.version == .clean }) else { return }
        textDocumentProxy.insertText(clean.text)
        typed = clean.text
        landed = false
        row.chosen = .clean
        row.options = options
        updateShift()
    }

    /// Replaces the last dictation with [new], only if it is still right before the cursor.
    private func replaceTyped(with new: String) -> Bool {
        guard let old = typed, Versions.isThere(old, before: textDocumentProxy.documentContextBeforeInput ?? "") else {
            forgetDictation()
            say("The text has changed since you dictated it.")
            return false
        }
        let same = old.commonPrefix(with: new).count
        for _ in 0..<(old.count - same) { textDocumentProxy.deleteBackward() }
        if same < new.count { textDocumentProxy.insertText(String(new.dropFirst(same))) }
        typed = new
        return true
    }

    private func swap(to option: Versions.Option) {
        if option.version != row.chosen, replaceTyped(with: option.text) { row.chosen = option.version }
        updateShift()
    }

    private func undo() {
        if replaceTyped(with: "") { forgetDictation(); say("Removed. Tap to dictate again") }
        updateShift()
    }

    private func forgetDictation() {
        guard typed != nil || !row.options.isEmpty else { return }
        typed = nil
        landed = false
        row.options = []
    }
}
