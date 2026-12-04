import SwiftUI

/// Style: how your words are written, with a live example.
struct StyleView: View {
    @State private var style = SharedStore.style
    @State private var email = SharedStore.emailLayout

    private let sample = "Hi Sam, thanks for the update. I'm gonna review it tomorrow. Best regards, Alex."

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Picker("Writing style", selection: $style) {
                        ForEach(Styles.all, id: \.self) { Text(Styles.name($0)).tag($0) }
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                } header: {
                    Text("Writing style")
                } footer: {
                    Text("iPhone doesn't tell a keyboard which app it is in, so one style is used everywhere.")
                }
                Section {
                    Toggle("Lay out as email", isOn: $email)
                } footer: {
                    Text("Puts the greeting and the sign-off on their own lines. A message with both is laid out even when this is off.")
                }
                Section {
                    Text(Cleanup.clean(sample, style: style, spoken: false, email: email))
                } header: {
                    Text("Example")
                } footer: {
                    Text(Styles.hint(style))
                }
            }
            .navigationTitle("Style")
            .onChange(of: style) { _, new in SharedStore.style = new }
            .onChange(of: email) { _, new in SharedStore.emailLayout = new }
        }
    }
}
