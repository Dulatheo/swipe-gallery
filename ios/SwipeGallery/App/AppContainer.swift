/// Composition root: builds the object graph once and hands dependencies to view models.
@MainActor
final class AppContainer {
    let permission: LibraryPermissionProviding
    let navigator: SystemNavigating

    init(
        permission: LibraryPermissionProviding = PhotoLibraryPermission(),
        navigator: SystemNavigating = SystemNavigator()
    ) {
        self.permission = permission
        self.navigator = navigator
    }

    func makeRootViewModel() -> RootViewModel {
        RootViewModel(permission: permission, navigator: navigator)
    }
}
