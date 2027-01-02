import SwiftUI

/// The recorder the keyboard opens if it can't use the microphone itself: your words, and the dictation capsule.
struct RecordView: View {
    @ObservedObject var session: DictationSession
    var onClose: (() -> Void)? = nil

    var body: some View {
        NavigationStack {
            VStack(spacing: 20) {
                Spacer()
                Text(statusLine)
                    .font(.headline)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 32)
                if session.phase != .idle || session.finished != nil {
                    ScrollView {
                        DictationText(session: session)
                            .padding()
                            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                    }
                    .frame(maxHeight: 320)
                    .padding(.horizontal)
                }
                Spacer()
                if let message = session.message {
                    Text(message).font(.footnote).foregroundStyle(.orange)
                }
                DictationBar(session: session)
                    .padding(.bottom, 24)
            }
            .navigationTitle("OpenFlow")
            .toolbar {
                if let onClose {
                    ToolbarItem(placement: .topBarTrailing) { Button("Done", action: onClose).bold() }
                }
            }
        }
    }

    private var statusLine: String {
        switch session.phase {
        case .listening: return "Listening… tap the yellow tick when you're done."
        case .writing: return "Writing your words…"
        case .idle: return session.finished != nil
            ? "Done. Switch back to your app. Your text will appear in the keyboard."
            : "Tap the disc, speak, then tap the tick."
        }
    }
}
