import SwiftUI

/// Words: the dictionary (words to spell your way, and fixes) and snippets.
struct WordsView: View {
    @State private var dictionary = SharedStore.dictionaryText
    @State private var snippets = SharedStore.snippetsText
    @FocusState private var typing: Bool

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    editor($dictionary, label: "Dictionary")
                } header: {
                    Text("Dictionary")
                } footer: {
                    Text("One per line. Write a word to always spell it your way, like OpenFlow or Kubernetes. Or write heard = written to fix a word it keeps getting wrong.")
                }
                Section {
                    editor($snippets, label: "Snippets")
                } header: {
                    Text("Snippets")
                } footer: {
                    Text("Say a short phrase, get longer text. One per line: what you say = what gets typed.")
                }
            }
            .navigationTitle("Words")
            .toolbar {
                ToolbarItemGroup(placement: .keyboard) {
                    Spacer()
                    Button("Done") { typing = false }
                }
            }
            .onChange(of: dictionary) { _, new in SharedStore.dictionaryText = new }
            .onChange(of: snippets) { _, new in SharedStore.snippetsText = new }
        }
    }

    private func editor(_ text: Binding<String>, label: String) -> some View {
        TextEditor(text: text)
            .frame(minHeight: 130)
            .font(.body.monospaced())
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
            .focused($typing)
            .accessibilityLabel(label)
    }
}
