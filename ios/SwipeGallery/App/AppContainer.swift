import Foundation
import OSLog

/// Composition root: builds the object graph once and hands dependencies to view models.
@MainActor
final class AppContainer {
    let permission: LibraryPermissionProviding
    let navigator: SystemNavigating
    let library: MediaLibraryProviding
    let images: ImageProviding
    let engine: DecisionEngine

    init(
        permission: LibraryPermissionProviding = PhotoLibraryPermission(),
        navigator: SystemNavigating = SystemNavigator(),
        library: MediaLibraryProviding = PhotoMediaLibrary(),
        images: ImageProviding? = nil,
        store: DecisionStoring? = nil
    ) {
        self.permission = permission
        self.navigator = navigator
        self.library = library
        self.images = images ?? PhotoImageProvider()
        engine = DecisionEngine(store: store ?? Self.makeStore())
    }

    func makeRootViewModel() -> RootViewModel {
        RootViewModel(permission: permission, navigator: navigator)
    }

    func makeMainViewModel() -> MainViewModel {
        MainViewModel(library: library, images: images, engine: engine, album: .all(title: L10n.Album.all))
    }

    private static func makeStore() -> DecisionStoring {
        do {
            return try SQLiteDecisionStore(url: SQLiteDecisionStore.defaultURL())
        } catch {
            Logger(subsystem: "app.swipegallery", category: "storage")
                .error("Decision database unavailable, decisions will not persist: \(String(describing: error))")
            return InMemoryDecisionStore()
        }
    }
}
