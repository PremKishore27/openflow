import SwiftUI
import UIKit

enum Theme {
    /// The same colours as the Android app: a yellow record label on near-black vinyl.
    static let yellow = Color(red: 0.949, green: 0.761, blue: 0.188)
    static let vinyl = Color(red: 0.043, green: 0.043, blue: 0.059)
    /// Text and symbols that must stand out: near-black on light screens, yellow on dark ones.
    static let accent = Color(UIColor { $0.userInterfaceStyle == .dark
        ? UIColor(red: 0.949, green: 0.761, blue: 0.188, alpha: 1)
        : UIColor(red: 0.078, green: 0.078, blue: 0.086, alpha: 1) })
    /// Dark fill that carries white symbols, on light and dark screens.
    static let gradient = LinearGradient(colors: [Color(red: 0.22, green: 0.22, blue: 0.25), vinyl],
                                         startPoint: .topLeading, endPoint: .bottomTrailing)
}

/// The five yellow voice bars of the logo, without the disc behind them.
struct LogoBars: View {
    var size: CGFloat
    private let heights: [CGFloat] = [0.175, 0.325, 0.5, 0.325, 0.175]

    var body: some View {
        HStack(spacing: size * 0.07) {
            ForEach(0..<5, id: \.self) { i in
                Capsule().fill(Theme.yellow).frame(width: size * 0.075, height: size * heights[i])
            }
        }
        .accessibilityHidden(true)
    }
}

/// The OpenFlow logo: five yellow voice bars on a flat near-black circle. Same shape as the app icon.
struct LogoMark: View {
    var size: CGFloat = 80

    var body: some View {
        ZStack {
            Circle().fill(Theme.vinyl)
            Circle().strokeBorder(Color.white.opacity(0.18), lineWidth: max(1, size / 48))
            LogoBars(size: size)
        }
        .frame(width: size, height: size)
        .accessibilityHidden(true)
    }
}

/// A soft rounded card used by all the infographics.
struct Card<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        content
            .padding(18)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 24, style: .continuous))
            .shadow(color: .black.opacity(0.08), radius: 16, y: 6)
    }
}

struct PrimaryButtonStyle: ButtonStyle {
    var enabled = true
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(enabled ? Theme.vinyl : .white)
            .frame(maxWidth: .infinity)
            .frame(height: 56)
            .background(enabled ? AnyShapeStyle(Theme.yellow) : AnyShapeStyle(Color.gray.opacity(0.4)),
                        in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            .scaleEffect(configuration.isPressed ? 0.98 : 1)
            .animation(.easeOut(duration: 0.12), value: configuration.isPressed)
    }
}
