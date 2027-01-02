import SwiftUI

/// The same translucent capsule as the Android bubble: a disc when idle, it grows into
/// [ cancel | waveform 0:07 | done ] while you speak and shows a ripple while your words are written.
struct DictationBar: View {
    @ObservedObject var session: DictationSession
    var height: CGFloat = 68
    /// The keyboard keeps one width, so its row doesn't jump. Narrower screens shrink it.
    var fixedWidth: CGFloat?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var inset: CGFloat { height / 10 }

    private var width: CGFloat {
        if let fixedWidth { return fixedWidth }
        switch session.phase {
        case .idle: return 68
        case .listening: return 300
        case .writing: return 190
        }
    }

    var body: some View {
        HStack(spacing: 0) {
            if session.phase != .idle {
                roundButton("xmark", label: "Cancel, type nothing", fill: .white.opacity(0.2), ink: .white) { session.cancel() }
                    .transition(.scale(scale: 0.6).combined(with: .opacity))
            }
            middle
                .frame(maxWidth: .infinity)
            if session.phase == .listening {
                roundButton("checkmark", label: "Done", fill: Theme.yellow, ink: Theme.vinyl) { session.stop() }
                    .transition(.scale(scale: 0.6).combined(with: .opacity))
            }
        }
        .frame(minWidth: fixedWidth == nil ? width : nil, maxWidth: width, minHeight: height, maxHeight: height)
        .background(Theme.vinyl.opacity(0.72), in: Capsule())
        .background(.ultraThinMaterial, in: Capsule())
        .overlay(Capsule().strokeBorder(.white.opacity(0.2), lineWidth: 1))
        .shadow(color: .black.opacity(0.18), radius: 14, y: 6)
        .animation(reduceMotion ? nil : .spring(response: 0.34, dampingFraction: 0.86), value: session.phase)
    }

    @ViewBuilder private var middle: some View {
        switch session.phase {
        case .idle:
            Button { session.start() } label: {
                LogoBars(size: 68).frame(width: 68, height: 68).contentShape(Circle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Start dictation")
            .transition(.opacity)
        case .listening:
            HStack(spacing: 8) {
                Waveform(levels: session.levels, writing: false, still: reduceMotion)
                if let start = session.startedAt {
                    Text(start, style: .timer)
                        .font(.subheadline.weight(.medium).monospacedDigit())
                        .foregroundStyle(.white.opacity(0.8))
                        .frame(width: 42, alignment: .trailing)
                }
            }
            .padding(.horizontal, 12)
            .transition(.opacity)
        case .writing:
            Waveform(levels: session.levels, writing: true, still: reduceMotion)
                .padding(.horizontal, 16)
                .transition(.opacity)
                .accessibilityLabel("Writing your words")
        }
    }

    private func roundButton(_ symbol: String, label: String, fill: Color, ink: Color, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 20, weight: .bold))
                .foregroundStyle(ink)
                .frame(width: height - 2 * inset, height: height - 2 * inset)
                .background(fill, in: Circle())
                .padding(inset)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

/// Voice bars drawn on every frame; while writing they turn into a ripple running left to right.
struct Waveform: View {
    let levels: [CGFloat]
    let writing: Bool
    let still: Bool

    var body: some View {
        TimelineView(.animation(paused: still)) { timeline in
            Canvas { context, size in
                let count = levels.count
                guard count > 0 else { return }
                let pitch = size.width / CGFloat(count)
                let bar = pitch / 2
                let phase = timeline.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1.1) / 1.1
                for i in 0..<count {
                    let ripple = CGFloat(0.5 + 0.5 * sin(2 * Double.pi * (phase - Double(i) / 14)))
                    let tall = writing ? bar + ripple * (size.height * 0.55 - bar) : max(bar, levels[i] * size.height)
                    let rect = CGRect(x: CGFloat(i) * pitch + bar / 2, y: (size.height - tall) / 2, width: bar, height: tall)
                    let colour = writing ? Theme.yellow.opacity(0.4 + 0.6 * ripple) : Color.white
                    context.fill(Path(roundedRect: rect, cornerRadius: bar / 2), with: .color(colour))
                }
            }
        }
        .frame(height: 30)
        .accessibilityHidden(true)
    }
}
