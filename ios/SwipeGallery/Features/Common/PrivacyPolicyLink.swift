import SwiftUI

/// Opens the privacy policy in the browser. App Store and Google Play require it to be reachable inside the app.
struct PrivacyPolicyLink: View {
    static let address = "https://github.com/Dulatheo/swipe-gallery/blob/main/docs/PRIVACY.md"

    @Environment(\.openURL) private var openURL

    var body: some View {
        SGTextLink(title: L10n.Links.privacyPolicy) {
            if let url = URL(string: Self.address) { openURL(url) }
        }
    }
}
