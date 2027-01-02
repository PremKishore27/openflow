import SwiftUI
import UIKit

/// Home: what to do, your numbers, recent dictations, and the dictation capsule at the bottom.
struct HomeView: View {
    @ObservedObject var session: DictationSession
    @State private var stats = SharedStore.stats
    @State private var history = SharedStore.history
    @State private var keepHistory = SharedStore.historyEnabled
    @State private var confirmClear = false
    @State private var copiedID: UUID?

    var body: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 14) {
                    LogoMark(size: 56)
                    Text("OpenFlow").font(.largeTitle.bold())
                    Text("Dictate in any app with the OpenFlow keyboard, or tap the disc below and speak.")
                        .font(.body)
                }
                .foregroundStyle(Theme.vinyl)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .listRowBackground(Theme.yellow)
            }

            if session.phase != .idle || session.finished != nil {
                Section {
                    DictationText(session: session)
                }
            }

            Section("Your numbers") {
                Text(Stats.sentence(stats, today: Stats.day(Date())))
                    .foregroundStyle(stats.words == 0 ? .secondary : .primary)
            }

            Section {
                Toggle("Keep history", isOn: $keepHistory)
                if history.isEmpty {
                    Text(keepHistory ? "Your dictations will show here." : "History is off.").foregroundStyle(.secondary)
                }
                ForEach(history.prefix(30)) { entry in
                    Button {
                        copy(entry.text, entry.id)
                    } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(entry.text).lineLimit(4).foregroundStyle(.primary)
                            Text(copiedID == entry.id ? "Copied" : entry.time.formatted(.relative(presentation: .named)))
                                .font(.footnote).foregroundStyle(.secondary)
                        }
                    }
                    .contextMenu {
                        Button("Copy") { copy(entry.text, entry.id) }
                        if !entry.heard.isEmpty { Button("Copy what was heard") { copy(entry.heard, entry.id) } }
                    }
                }
                if !history.isEmpty {
                    Button("Clear history", role: .destructive) { confirmClear = true }
                }
            } header: {
                Text("Recent")
            } footer: {
                Text("Tap to copy. Hold for the recognizer's own words. History stays on this device.")
            }
        }
        .safeAreaInset(edge: .bottom) {
            VStack(spacing: 8) {
                if let message = session.message {
                    Text(message).font(.footnote).padding(10).background(.regularMaterial, in: Capsule())
                }
                DictationBar(session: session)
            }
            .padding(.bottom, 10)
        }
        .onAppear(perform: reload)
        .onChange(of: session.finished) { _, _ in reload() }
        .onChange(of: keepHistory) { _, new in SharedStore.historyEnabled = new }
        .confirmationDialog("Clear history?", isPresented: $confirmClear, titleVisibility: .visible) {
            Button("Clear", role: .destructive) { SharedStore.clearHistory(); reload() }
        } message: {
            Text("This deletes all past dictations from this device. Your numbers stay.")
        }
    }

    private func reload() {
        stats = SharedStore.stats
        history = SharedStore.history
    }

    private func copy(_ text: String, _ id: UUID) {
        UIPasteboard.general.string = text
        copiedID = id
    }
}

/// What is being said now, or what was just written, with a copy button.
struct DictationText: View {
    @ObservedObject var session: DictationSession
    @State private var copied = false

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            if session.phase != .idle {
                Text(session.transcript.isEmpty ? "Listening…" : session.transcript)
                    .foregroundStyle(session.transcript.isEmpty ? .secondary : .primary)
            } else if let finished = session.finished {
                Text(finished).textSelection(.enabled)
                Button(copied ? "Copied" : "Copy") {
                    UIPasteboard.general.string = finished
                    copied = true
                }
                .buttonStyle(.bordered)
                Text("Or switch back to your app: the OpenFlow keyboard types it.").font(.footnote).foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .onChange(of: session.finished) { _, _ in copied = false }
    }
}
