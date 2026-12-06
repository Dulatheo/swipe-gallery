import SwiftUI

/// Screen container: themed background and the standard side / bottom insets.
struct SGScreen<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        ZStack {
            SGColor.background.ignoresSafeArea()
            content
                .padding(.horizontal, SGSpacing.screenSide)
                .padding(.bottom, SGSpacing.screenBottom)
        }
        .foregroundStyle(SGColor.text)
    }
}
