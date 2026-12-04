import UIKit

/// The OpenFlow keyboard. iOS doesn't let keyboards use the microphone, so the mic key opens the
/// OpenFlow app, which records. When you come back, the text is inserted here, and you can undo it.
final class KeyboardViewController: UIInputViewController {
    private let status = UILabel()
    private var micButton: UIButton!
    private var undoButton: UIButton!
    /// What was just typed, for undo.
    private var typed: String?

    private static let yellow = UIColor(red: 0.949, green: 0.761, blue: 0.188, alpha: 1)
    private static let vinyl = UIColor(red: 0.043, green: 0.043, blue: 0.059, alpha: 1)

    override func viewDidLoad() {
        super.viewDidLoad()
        build()
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        SharedStore.markKeyboardSeen(fullAccess: hasFullAccess)
        insertPendingDictation()
    }

    private func build() {
        view.backgroundColor = .clear

        status.text = hasFullAccess ? "Tap to dictate, speak, then swipe back" : "Turn on Allow Full Access for OpenFlow in Settings"
        status.font = .preferredFont(forTextStyle: .footnote)
        status.textColor = .secondaryLabel
        status.textAlignment = .center
        status.numberOfLines = 2

        // One big translucent capsule, the same shape as the Android bubble.
        var mic = UIButton.Configuration.filled()
        mic.title = "Tap to dictate"
        mic.image = UIImage(systemName: "waveform")
        mic.imagePadding = 10
        mic.baseBackgroundColor = Self.vinyl.withAlphaComponent(0.76)
        mic.baseForegroundColor = .white
        mic.cornerStyle = .capsule
        mic.background.strokeColor = UIColor.white.withAlphaComponent(0.22)
        mic.background.strokeWidth = 1
        micButton = UIButton(configuration: mic)
        micButton.addTarget(self, action: #selector(dictateTapped), for: .touchUpInside)
        micButton.heightAnchor.constraint(equalToConstant: 64).isActive = true

        var undo = UIButton.Configuration.filled()
        undo.title = "Undo"
        undo.image = UIImage(systemName: "arrow.uturn.backward")
        undo.imagePadding = 6
        undo.baseBackgroundColor = Self.yellow
        undo.baseForegroundColor = Self.vinyl
        undo.cornerStyle = .capsule
        undoButton = UIButton(configuration: undo)
        undoButton.addTarget(self, action: #selector(undoTapped), for: .touchUpInside)
        undoButton.isHidden = true

        let top = UIStackView(arrangedSubviews: [micButton, undoButton])
        top.axis = .horizontal
        top.spacing = 8
        undoButton.widthAnchor.constraint(equalToConstant: 108).isActive = true

        let globe = makeKey(title: "🌐", background: .tertiarySystemFill, foreground: .label, action: nil)
        globe.addTarget(self, action: #selector(nextKeyboardTapped), for: .touchUpInside)
        globe.isHidden = !needsInputModeSwitchKey
        let space = makeKey(title: "space", background: .systemBackground, foreground: .label, action: #selector(spaceTapped))
        let delete = makeKey(title: "⌫", background: .tertiarySystemFill, foreground: .label, action: #selector(deleteTapped))
        let enter = makeKey(title: "return", background: .tertiarySystemFill, foreground: .label, action: #selector(returnTapped))

        let keys = UIStackView(arrangedSubviews: [globe, space, delete, enter])
        keys.axis = .horizontal
        keys.spacing = 6
        keys.distribution = .fill
        globe.widthAnchor.constraint(equalToConstant: 48).isActive = true
        delete.widthAnchor.constraint(equalToConstant: 56).isActive = true
        enter.widthAnchor.constraint(equalToConstant: 76).isActive = true

        let stack = UIStackView(arrangedSubviews: [status, top, keys])
        stack.axis = .vertical
        stack.spacing = 10
        stack.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 8),
            stack.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -8),
            stack.topAnchor.constraint(equalTo: view.topAnchor, constant: 8),
            stack.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -8),
            view.heightAnchor.constraint(equalToConstant: 216),
        ])
    }

    private func makeKey(title: String, background: UIColor, foreground: UIColor, action: Selector?) -> UIButton {
        let b = UIButton(type: .system)
        b.setTitle(title, for: .normal)
        b.setTitleColor(foreground, for: .normal)
        b.titleLabel?.font = .preferredFont(forTextStyle: .body)
        b.backgroundColor = background
        b.layer.cornerRadius = 8
        b.heightAnchor.constraint(equalToConstant: 46).isActive = true
        if let action { b.addTarget(self, action: action, for: .touchUpInside) }
        return b
    }

    // MARK: - Actions

    @objc private func dictateTapped() {
        guard hasFullAccess else {
            status.text = "Turn on Allow Full Access for OpenFlow in Settings"
            return
        }
        guard let url = URL(string: "openflow://record") else { return }
        if !openApp(url) {
            status.text = "Open the OpenFlow app from your Home Screen, tap the disc, then come back."
        } else {
            status.text = "Speak in OpenFlow, then switch back to this app."
        }
    }

    /// Keyboards can't call UIApplication.open directly. Walk up the responder chain to the host app instead.
    private func openApp(_ url: URL) -> Bool {
        let selector = sel_registerName("openURL:")
        var responder: UIResponder? = self
        while let r = responder {
            if r.responds(to: selector) {
                _ = r.perform(selector, with: url)
                return true
            }
            responder = r.next
        }
        return false
    }

    private func insertPendingDictation() {
        guard let text = SharedStore.takeResult() else { return }
        let before = textDocumentProxy.documentContextBeforeInput
        let protected = Cleanup.protectedWords(SharedStore.dictionary, vocabulary: SharedStore.vocabulary)
        let fitted = ContextFit.fit(text, before: before, protected: protected)
        textDocumentProxy.insertText(fitted)
        typed = fitted
        undoButton.isHidden = false
        status.text = "Typed your dictation"
    }

    /// Removes the last dictation, only if it is still right before the cursor.
    @objc private func undoTapped() {
        guard let text = typed else { return }
        let before = textDocumentProxy.documentContextBeforeInput ?? ""
        // iOS may show only the end of a long text, so compare what both have.
        if !before.isEmpty && (before.hasSuffix(text) || text.hasSuffix(before)) {
            for _ in 0..<text.count { textDocumentProxy.deleteBackward() }
            status.text = "Removed the last dictation"
        } else {
            status.text = "Can't undo: the text has changed"
        }
        forgetUndo()
    }

    private func forgetUndo() {
        typed = nil
        undoButton.isHidden = true
    }

    @objc private func nextKeyboardTapped() { advanceToNextInputMode() }
    @objc private func spaceTapped() { forgetUndo(); textDocumentProxy.insertText(" ") }
    @objc private func deleteTapped() { forgetUndo(); textDocumentProxy.deleteBackward() }
    @objc private func returnTapped() { forgetUndo(); textDocumentProxy.insertText("\n") }
}
