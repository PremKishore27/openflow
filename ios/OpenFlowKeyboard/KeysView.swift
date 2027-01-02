import UIKit

/// The letters, numbers and symbols. It only draws keys and reports them; the controller does the typing.
final class KeysView: UIView {
    enum Key: Hashable {
        case character(String), shift, delete, page(Page), globe, space, enter, hide
    }
    enum Page { case letters, numbers, symbols }
    enum Shift { case off, once, locked }

    var onKey: ((Key) -> Void)?
    var onDeleteHold: (() -> Void)?
    /// iOS wants the raw touches of the globe key: a tap switches keyboard, a hold shows the list.
    weak var globeTarget: UIInputViewController?

    var page = Page.letters { didSet { if page != oldValue { rebuild() } } }
    var shift = Shift.off { didSet { if shift != oldValue { refreshShift() } } }
    var showsGlobe = true { didSet { if showsGlobe != oldValue { rebuild() } } }
    var returnTitle = "return" { didSet { if returnTitle != oldValue { rebuild() } } }

    private var rows: [[(button: KeyButton, width: CGFloat)]] = []
    private var repeating: Timer?
    private var lastShift = Date.distantPast

    override init(frame: CGRect) {
        super.init(frame: frame)
        isMultipleTouchEnabled = true
        rebuild()
    }
    required init?(coder: NSCoder) { fatalError("not used") }

    // MARK: - Layout. Each row is ten units wide.

    private func rebuild() {
        stopRepeating()
        rows.joined().forEach { $0.button.removeFromSuperview() }
        func characters(_ s: String, _ width: CGFloat = 1) -> [(Key, CGFloat)] { s.map { (.character(String($0)), width) } }
        let top: [[(Key, CGFloat)]]
        switch page {
        case .letters:
            top = [characters("qwertyuiop"), characters("asdfghjkl"), [(.shift, 1.5)] + characters("zxcvbnm") + [(.delete, 1.5)]]
        case .numbers:
            top = [characters("1234567890"), characters("-/:;()€&@\""), [(.page(.symbols), 1.5)] + characters(".,?!'", 1.4) + [(.delete, 1.5)]]
        case .symbols:
            top = [characters("[]{}#%^*+="), characters("_\\|~<>$£¥•"), [(.page(.numbers), 1.5)] + characters(".,?!'", 1.4) + [(.delete, 1.5)]]
        }
        var bottom: [(Key, CGFloat)] = [(.page(page == .letters ? .numbers : .letters), 1.5)]
        if showsGlobe { bottom.append((.globe, 1)) }
        let pad = UIDevice.current.userInterfaceIdiom == .pad   // iPads have no other way to put this keyboard away
        let marks = pad && page == .letters   // there is room, and Apple's iPad keyboard shows them too
        bottom.append((.space, 10 - 1.5 - (showsGlobe ? 1 : 0) - 2 - (pad ? 1 : 0) - (marks ? 1.6 : 0)))
        if marks { bottom += characters(",.", 0.8) }
        bottom.append((.enter, 2))
        if pad { bottom.append((.hide, 1)) }
        rows = (top + [bottom]).map { $0.map { (make($0.0), $0.1) } }
        refreshShift()
        setNeedsLayout()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        let unit = bounds.width / 10, height = bounds.height / CGFloat(rows.count)
        for (r, row) in rows.enumerated() {
            var x = (10 - row.reduce(0) { $0 + $1.width }) / 2 * unit
            for (button, width) in row {
                button.frame = CGRect(x: x, y: CGFloat(r) * height, width: width * unit, height: height)
                x += width * unit
            }
        }
    }

    // MARK: - Keys

    private func make(_ key: Key) -> KeyButton {
        let b = KeyButton(key)
        switch key {
        case .character(let c): b.setTitle(c, for: .normal)
        case .shift: b.accessibilityLabel = "Shift"
        case .delete: b.symbol("delete.left", "Delete")
        case .page(let p):
            b.setTitle(p == .letters ? "ABC" : p == .numbers ? "123" : "#+=", for: .normal)
            b.accessibilityLabel = p == .letters ? "Letters" : p == .numbers ? "Numbers" : "Symbols"
        case .globe: b.symbol("globe", "Next keyboard")
        case .space: b.setTitle("space", for: .normal)
        case .enter: b.setTitle(returnTitle, for: .normal)
        case .hide: b.symbol("keyboard.chevron.compact.down", "Hide keyboard")
        }
        switch key {
        case .globe:
            b.addTarget(globeTarget, action: #selector(UIInputViewController.handleInputModeList(from:with:)), for: .allTouchEvents)
        case .hide:
            b.addAction(UIAction { [weak self] _ in self?.onKey?(.hide) }, for: .touchUpInside)
        default:
            // On touch down, so fast typing with overlapping fingers loses nothing.
            b.addAction(UIAction { [weak self] _ in self?.pressed(key) }, for: .touchDown)
        }
        if key == .delete {
            b.addAction(UIAction { [weak self] _ in self?.stopRepeating() }, for: [.touchUpInside, .touchUpOutside, .touchCancel])
        }
        addSubview(b)
        return b
    }

    private func pressed(_ key: Key) {
        switch key {
        case .page(let p):
            page = p
        case .shift:
            let double = Date().timeIntervalSince(lastShift) < 0.35
            lastShift = Date()
            shift = double ? .locked : shift == .off ? .once : .off
        case .character(let c):
            onKey?(.character(page == .letters && shift != .off ? c.uppercased() : c))
        case .delete:
            onKey?(.delete)
            stopRepeating()
            let t = Timer(fire: Date().addingTimeInterval(0.45), interval: 0.08, repeats: true) { [weak self] _ in self?.onDeleteHold?() }
            RunLoop.main.add(t, forMode: .common)
            repeating = t
        default:
            onKey?(key)
        }
    }

    func stopRepeating() {
        repeating?.invalidate()
        repeating = nil
    }

    private func refreshShift() {
        for (button, _) in rows.joined() {
            if case .character(let c) = button.key, page == .letters { button.setTitle(shift == .off ? c : c.uppercased(), for: .normal) }
            if button.key == .shift {
                button.symbol(shift == .locked ? "capslock.fill" : shift == .once ? "shift.fill" : "shift", "Shift")
                button.accessibilityValue = shift == .locked ? "Caps lock" : shift == .once ? "On" : "Off"
            }
        }
    }
}

/// One key. The whole cell takes touches; only the face inside it is drawn, so there are no dead gaps.
final class KeyButton: UIButton {
    let key: KeysView.Key
    private let face = UIView()
    private let fill: UIColor
    private let pressedFill: UIColor

    private static func shade(_ light: UIColor, _ dark: UIColor) -> UIColor { UIColor { $0.userInterfaceStyle == .dark ? dark : light } }
    private static let plain = shade(.white, UIColor(white: 1, alpha: 0.28))
    private static let grey = shade(UIColor(red: 0.68, green: 0.70, blue: 0.74, alpha: 1), UIColor(white: 1, alpha: 0.13))

    init(_ key: KeysView.Key) {
        self.key = key
        var light = key == .space
        if case .character = key { light = true }
        fill = light ? Self.plain : Self.grey
        pressedFill = light ? Self.grey : Self.plain
        super.init(frame: .zero)
        face.isUserInteractionEnabled = false
        face.backgroundColor = fill
        face.layer.cornerRadius = 6
        face.layer.cornerCurve = .continuous
        insertSubview(face, at: 0)
        setTitleColor(.label, for: .normal)
        tintColor = .label
        var character = false
        if case .character = key { character = true }
        titleLabel?.font = .systemFont(ofSize: character ? 23 : 16)
        titleLabel?.adjustsFontSizeToFitWidth = true
        accessibilityTraits = .keyboardKey
    }
    required init?(coder: NSCoder) { fatalError("not used") }

    func symbol(_ name: String, _ label: String) {
        setImage(UIImage(systemName: name, withConfiguration: UIImage.SymbolConfiguration(pointSize: 18)), for: .normal)
        accessibilityLabel = label
    }

    override var isHighlighted: Bool { didSet { face.backgroundColor = isHighlighted ? pressedFill : fill } }

    override func layoutSubviews() {
        super.layoutSubviews()
        face.frame = bounds.insetBy(dx: 3, dy: 4)
        sendSubviewToBack(face)
    }
}
