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
    let deleter: MediaDeleting
    let videos: VideoProviding
    let favorites: FavoritesEditing
    let preferences: PreferencesStoring

    init(
        permission: LibraryPermissionProviding = PhotoLibraryPermission(),
        navigator: SystemNavigating = SystemNavigator(),
        library: MediaLibraryProviding = PhotoMediaLibrary(),
        images: ImageProviding? = nil,
        deleter: MediaDeleting = PhotoDeleter(),
        videos: VideoProviding = PhotoVideoProvider(),
        favorites: FavoritesEditing = PhotoFavorites(),
        preferences: PreferencesStoring? = nil,
        store: DecisionStoring? = nil
    ) {
        self.deleter = deleter
        self.videos = videos
        self.favorites = favorites
        self.preferences = preferences ?? UserDefaultsPreferences()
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
        MainViewModel(
            library: library,
            images: images,
            videos: videos,
            favorites: favorites,
            preferences: preferences,
            engine: engine,
            allAlbum: .all(title: L10n.Album.all)
        )
    }

    func makeReviewViewModel(onFinish: @escaping (ReviewOutcome) -> Void) -> ReviewViewModel {
        ReviewViewModel(library: library, deleter: deleter, images: images, engine: engine, onFinish: onFinish)
    }

    private static func makeStore() -> DecisionStoring {
        do {
            return try SQLiteDecisionStore(url: SQLiteDecisionStore.defaultURL())
        } catch {
            Logger(subsystem: "com.swipe-gallery.app", category: "storage")
                .error("Decision database unavailable, decisions will not persist: \(String(describing: error))")
            return InMemoryDecisionStore()
        }
    }
}
