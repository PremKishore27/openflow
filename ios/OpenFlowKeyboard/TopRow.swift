import SwiftUI

@MainActor
final class TopRowModel: ObservableObject {
    static let ready = "Tap to dictate"
    @Published var notice = ready
    /// What the last dictation can be swapped to, while it is still right before the cursor.
    @Published var options: [Versions.Option] = []
    @Published var chosen = Version.clean
}

/// The row above the keys: the mic capsule, the capsule while you speak, or the versions of what you just said.
struct TopRow: View {
    @ObservedObject var session: DictationSession
    @ObservedObject var model: TopRowModel
    var dictate: () -> Void
    var openApp: () -> Void
    var pick: (Versions.Option) -> Void
    var undo: () -> Void

    var body: some View {
        Group {
            if session.phase != .idle {
                DictationBar(session: session, height: 48, fixedWidth: 560)
            } else if !model.options.isEmpty {
                HStack(spacing: 6) {
                    round("arrow.uturn.backward", "Undo dictation", action: undo)
                    ForEach(model.options, id: \.version) { chip($0) }
                    round("mic.fill", "Dictate", dark: true, action: dictate)
                }
                .frame(maxWidth: 640)
            } else {
                HStack(spacing: 8) {
                    round("gearshape", "Open OpenFlow", action: openApp)
                    Button(action: dictate) {
                        Label(model.notice, systemImage: "mic.fill")
                            .font(.system(size: 16, weight: .medium))
                            .lineLimit(2)
                            .minimumScaleFactor(0.7)
                            .foregroundStyle(.white)
                            .padding(.horizontal, 16)
                            .frame(maxWidth: 420, minHeight: 46, maxHeight: 46)
                            .background(Theme.vinyl.opacity(0.82), in: Capsule())
                            .overlay(Capsule().strokeBorder(.white.opacity(0.2), lineWidth: 1))
                            .contentShape(Capsule())
                    }
                    .buttonStyle(.plain)
                    Color.clear.frame(width: 44, height: 44)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .dynamicTypeSize(...DynamicTypeSize.xLarge)   // the row has a fixed height
    }

    private func chip(_ option: Versions.Option) -> some View {
        let on = option.version == model.chosen
        return Button { pick(option) } label: {
            Text(option.version.rawValue)
                .font(.system(size: 15, weight: on ? .semibold : .regular))
                .lineLimit(1)
                .minimumScaleFactor(0.7)
                .foregroundStyle(on ? Theme.vinyl : Color.primary)
                .frame(maxWidth: .infinity, minHeight: 42)
                .background(on ? Theme.yellow : Color(.systemBackground).opacity(0.7), in: Capsule())
                .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(on ? .isSelected : [])
    }

    private func round(_ symbol: String, _ label: String, dark: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 18, weight: .medium))
                .foregroundStyle(dark ? Color.white : Color.primary)
                .frame(width: 44, height: 44)
                .background(dark ? Theme.vinyl.opacity(0.82) : Color.clear, in: Circle())
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}
