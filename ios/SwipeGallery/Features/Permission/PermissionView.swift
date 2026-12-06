import SwiftUI

/// "No access" and "limited access" states.
struct PermissionView: View {
    enum Kind { case denied, limited }

    let kind: Kind
    let send: (RootViewModel.Action) -> Void

    var body: some View {
        switch kind {
        case .denied:
            SGStateScreen(
                title: L10n.Permission.deniedTitle,
                message: L10n.Permission.deniedBody,
                primary: .init(title: L10n.Permission.openSettings, icon: .arrowRight) { send(.openSettings) },
                badge: { SGBadgeCircle(icon: .lock, fill: SGColor.delete) },
                extra: { EmptyView() }
            )
        case .limited:
            SGStateScreen(
                title: L10n.Permission.limitedTitle,
                message: L10n.Permission.limitedBody,
                primary: .init(title: L10n.Permission.continueLimited, kind: .keep, icon: .arrowRight) {
                    send(.continueWithLimited)
                },
                secondary: .init(title: L10n.Permission.selectMore, kind: .outline, icon: nil) {
                    send(.selectMorePhotos)
                },
                badge: { SGBadgeCircle(icon: .photos) },
                extra: {
                    Button(L10n.Permission.openSettings) { send(.openSettings) }
                        .sgFont(SGTextStyle.button)
                        .foregroundStyle(SGColor.text)
                        .underline()
                        .frame(minHeight: SGSize.touchMin)
                }
            )
        }
    }
}
