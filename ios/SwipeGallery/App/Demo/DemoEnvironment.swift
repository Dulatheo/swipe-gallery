#if DEBUG
import AVFoundation
import SwiftUI
import UIKit

/// A generated library for UI tests, screenshots and load tests. Debug builds only.
///
/// Launch arguments:
/// - `-demo` turns it on;
/// - `-demoCount N` number of items (default 24; every fifth is a video);
/// - `-demoAccess full|limited|denied|notDetermined` (default `full`);
/// - `-demoPending N` marks the first N items for deletion;
/// - `-demoHint` plays the first-launch hint;
/// - `-demoAlbums` adds an album "Trips" with 6 items and an empty album "Empty";
/// - `-demoAppearance light|dark` overrides the system appearance (also works without `-demo`).
struct DemoEnvironment {
    static func colorScheme(_ arguments: [String] = ProcessInfo.processInfo.arguments) -> ColorScheme? {
        guard let index = arguments.firstIndex(of: "-demoAppearance"), arguments.indices.contains(index + 1) else { return nil }
        return arguments[index + 1] == "dark" ? .dark : .light
    }

    let count: Int
    let access: LibraryAccess
    let pending: Int
    let hint: Bool
    let albums: Bool

    static func fromLaunchArguments(_ arguments: [String] = ProcessInfo.processInfo.arguments) -> DemoEnvironment? {
        guard arguments.contains("-demo") else { return nil }
        func value(_ name: String) -> String? {
            arguments.firstIndex(of: name).flatMap { arguments.indices.contains($0 + 1) ? arguments[$0 + 1] : nil }
        }
        let accessNames: [String: LibraryAccess] = ["limited": .limited, "denied": .denied, "notDetermined": .notDetermined]
        let access = value("-demoAccess").flatMap { accessNames[$0] } ?? .full
        return DemoEnvironment(
            count: value("-demoCount").flatMap(Int.init) ?? 24,
            access: access,
            pending: value("-demoPending").flatMap(Int.init) ?? 0,
            hint: arguments.contains("-demoHint"),
            albums: arguments.contains("-demoAlbums")
        )
    }

    @MainActor
    func makeContainer() -> AppContainer {
        let library = DemoLibrary(count: count, albums: albums)
        let decisions = (0..<min(pending, count)).map {
            Decision(assetId: DemoLibrary.id(at: $0), state: .pendingDelete, decidedAt: .now)
        }
        return AppContainer(
            permission: DemoPermission(access: access),
            navigator: DemoNavigator(),
            library: library,
            images: DemoImages(),
            deleter: DemoDeleter(library: library),
            videos: DemoVideos(),
            favorites: DemoFavorites(),
            preferences: DemoPreferences(hintShown: !hint),
            store: InMemoryDecisionStore(decisions)
        )
    }
}

/// Granting access is remembered, as the system does: the app reads it again on every return to foreground.
final class DemoPermission: LibraryPermissionProviding, @unchecked Sendable {
    private var access: LibraryAccess
    private let lock = NSLock()

    init(access: LibraryAccess) { self.access = access }

    func currentAccess() -> LibraryAccess { lock.withLock { access } }

    func requestAccess() async -> LibraryAccess {
        lock.withLock { access = .full }
        return .full
    }
}

@MainActor
struct DemoNavigator: SystemNavigating {
    func openAppSettings() {}
    func presentLimitedLibraryPicker() {}
}

struct DemoVideos: VideoProviding {
    func playerItem(for id: String) async -> AVPlayerItem? { nil }
}

struct DemoFavorites: FavoritesEditing {
    func setFavorite(_ id: String, _ isFavorite: Bool) async -> Bool { true }
}

@MainActor
final class DemoPreferences: PreferencesStoring {
    var hintShown: Bool
    init(hintShown: Bool) { self.hintShown = hintShown }
}

/// Deletes from the generated library, like the system would after confirmation.
struct DemoDeleter: MediaDeleting {
    let library: DemoLibrary
    func delete(_ ids: [String]) async -> DeletionResult {
        await library.remove(ids)
        return .deleted(ids)
    }
}
#endif
