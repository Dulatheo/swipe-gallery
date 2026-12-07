import SwiftUI

extension View {
    /// On iPadOS 26+ the app can run in a window whose top-leading corner holds
    /// the window controls; move the bar out from under them.
    @ViewBuilder
    func avoidingWindowControls() -> some View {
        if #available(iOS 26.0, *) {
            containerCornerOffset(.leading, sizeToFit: true)
        } else {
            self
        }
    }
}
