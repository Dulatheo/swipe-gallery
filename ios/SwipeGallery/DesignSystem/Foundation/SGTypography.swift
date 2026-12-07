import SwiftUI
import UIKit

/// A text style from the design type scale.
struct SGTypeStyle: Sendable, Equatable {
    enum Family: Sendable {
        case display
        case body

        var name: String {
            switch self {
            case .display: "Unbounded"
            case .body: "Rubik"
            }
        }
    }

    let family: Family
    let size: CGFloat
    let weight: Int

    func with(size: CGFloat? = nil, weight: Int? = nil) -> SGTypeStyle {
        SGTypeStyle(family: family, size: size ?? self.size, weight: weight ?? self.weight)
    }
}

enum SGFontFactory {
    /// The OpenType `wght` variation axis tag.
    private static let weightAxis = 0x7767_6874

    /// Builds a UIFont from the bundled variable font at the given weight,
    /// scaled for the given Dynamic Type size.
    static func uiFont(_ style: SGTypeStyle, dynamicTypeSize: DynamicTypeSize = .large) -> UIFont {
        let traits = UITraitCollection(preferredContentSizeCategory: dynamicTypeSize.contentSizeCategory)
        let size = UIFontMetrics.default.scaledValue(for: style.size, compatibleWith: traits)
        let descriptor = UIFontDescriptor(fontAttributes: [
            .family: style.family.name,
            UIFontDescriptor.AttributeName(rawValue: kCTFontVariationAttribute as String): [weightAxis: style.weight],
        ])
        return UIFont(descriptor: descriptor, size: size)
    }

    static func isRegistered(_ family: SGTypeStyle.Family) -> Bool {
        UIFont.fontNames(forFamilyName: family.name).isEmpty == false
    }
}

private struct SGFontModifier: ViewModifier {
    let style: SGTypeStyle
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    func body(content: Content) -> some View {
        content.font(Font(SGFontFactory.uiFont(style, dynamicTypeSize: dynamicTypeSize)))
    }
}

/// Limits for Dynamic Type where the layout cannot grow.
enum SGTypeScale {
    /// Unbounded display titles: larger sizes break single words across lines.
    static let displayCap = DynamicTypeSize.xxLarge
}

extension View {
    /// Applies a design text style. Scales with Dynamic Type; cap it in dense places
    /// with `.dynamicTypeSize(...)`.
    func sgFont(_ style: SGTypeStyle) -> some View {
        modifier(SGFontModifier(style: style))
    }
}

private extension DynamicTypeSize {
    var contentSizeCategory: UIContentSizeCategory {
        switch self {
        case .xSmall: .extraSmall
        case .small: .small
        case .medium: .medium
        case .large: .large
        case .xLarge: .extraLarge
        case .xxLarge: .extraExtraLarge
        case .xxxLarge: .extraExtraExtraLarge
        case .accessibility1: .accessibilityMedium
        case .accessibility2: .accessibilityLarge
        case .accessibility3: .accessibilityExtraLarge
        case .accessibility4: .accessibilityExtraExtraLarge
        case .accessibility5: .accessibilityExtraExtraExtraLarge
        @unknown default: .large
        }
    }
}
