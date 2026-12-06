import Combine
import Foundation

/// Decides which top-level screen to show based on photo library access.
@MainActor
final class RootViewModel: ObservableObject {
    enum Screen: Equatable {
        case onboarding
        case denied
        case limited
        case main
    }

    enum Action {
        case appeared
        case becameActive
        case requestAccess
        case openSettings
        case selectMorePhotos
        case continueWithLimited
    }

    @Published private(set) var screen: Screen

    private let permission: LibraryPermissionProviding
    private let navigator: SystemNavigating
    private var acceptedLimited = false

    init(permission: LibraryPermissionProviding, navigator: SystemNavigating) {
        self.permission = permission
        self.navigator = navigator
        screen = Self.screen(for: permission.currentAccess(), acceptedLimited: false)
    }

    func onAction(_ action: Action) async {
        switch action {
        case .appeared, .becameActive:
            refresh(permission.currentAccess())
        case .requestAccess:
            refresh(await permission.requestAccess())
        case .openSettings:
            navigator.openAppSettings()
        case .selectMorePhotos:
            navigator.presentLimitedLibraryPicker()
        case .continueWithLimited:
            acceptedLimited = true
            refresh(permission.currentAccess())
        }
    }

    private func refresh(_ access: LibraryAccess) {
        screen = Self.screen(for: access, acceptedLimited: acceptedLimited)
    }

    static func screen(for access: LibraryAccess, acceptedLimited: Bool) -> Screen {
        switch access {
        case .notDetermined: .onboarding
        case .denied: .denied
        case .limited: acceptedLimited ? .main : .limited
        case .full: .main
        }
    }
}
