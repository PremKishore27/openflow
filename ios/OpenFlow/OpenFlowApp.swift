import SwiftUI

@main
struct OpenFlowApp: App {
    @StateObject private var session = DictationSession()
    @AppStorage("onboarded") private var onboarded = false
    @State private var showRecorder = false

    var body: some Scene {
        WindowGroup {
            Group {
                if onboarded {
                    TabView {
                        HomeView(session: session)
                            .tabItem { Label("Home", systemImage: "house.fill") }
                        WordsView()
                            .tabItem { Label("Words", systemImage: "character.book.closed.fill") }
                        StyleView()
                            .tabItem { Label("Style", systemImage: "textformat") }
                        SettingsView()
                            .tabItem { Label("Settings", systemImage: "slider.horizontal.3") }
                    }
                } else {
                    OnboardingView(session: session) { onboarded = true }
                }
            }
            .tint(Theme.accent)
            // The keyboard's mic key opens openflow://record: show the recorder over whatever is on screen.
            .fullScreenCover(isPresented: $showRecorder) {
                RecordView(session: session, onClose: { session.cancel(); showRecorder = false })
                    .tint(Theme.accent)
            }
            .onOpenURL { url in
                if url.host == "record" {
                    session.requestStart()
                    showRecorder = true
                }
            }
        }
    }
}
