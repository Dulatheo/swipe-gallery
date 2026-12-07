import SwiftUI

/// Underlined text button for secondary actions ("Open Settings", "Privacy policy").
struct SGTextLink: View {
    let title: String
    let action: () -> Void

    var body: some View {
        Button(title, action: action)
            .sgFont(SGTextStyle.button)
            .foregroundStyle(SGColor.text)
            .underline()
            .frame(minHeight: SGSize.touchMin)
    }
}
