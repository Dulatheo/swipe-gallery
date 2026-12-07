import AVFoundation
import UIKit
@testable import SwipeGallery

struct FakeCollection: MediaCollection {
    let items: [MediaItem]
    var count: Int { items.count }
    func id(at index: Int) -> String { items[index].id }
    func item(at index: Int) -> MediaItem { items[index] }

    static func photos(_ count: Int) -> FakeCollection {
        FakeCollection(items: (0..<count).map {
            MediaItem(id: "a\($0)", kind: $0 % 5 == 4 ? .video : .photo, createdAt: Date(timeIntervalSince1970: Double(1_000_000 - $0)), duration: 0)
        })
    }
}

/// Every item is 1 000 bytes. `collection` can be swapped to simulate outside changes;
/// `albumCollections` holds the other albums by id.
final class FakeLibrary: MediaLibraryProviding, @unchecked Sendable {
    var collection: FakeCollection
    var albumCollections: [String: FakeCollection] = [:]
    init(collection: FakeCollection) { self.collection = collection }

    func collection(for album: AlbumRef) async -> MediaCollection {
        guard let id = album.id else { return collection }
        return albumCollections[id] ?? FakeCollection(items: [])
    }
    func albums(allTitle: String) async -> [Album] {
        [Album(ref: .all(title: allTitle), count: collection.count)]
            + albumCollections.keys.sorted().map { Album(ref: AlbumRef(id: $0, title: $0), count: albumCollections[$0]?.count ?? 0) }
    }
    func details(for id: String) async -> MediaDetails? { MediaDetails(format: "HEIC", fileSize: 3_200_000) }
    func items(for ids: [String]) async -> [MediaItem] {
        let wanted = Set(ids)
        return collection.items.filter { wanted.contains($0.id) }
    }
    func sizes(of ids: [String]) async -> [String: Int64] {
        let existing = Set(collection.items.map(\.id))
        return Dictionary(uniqueKeysWithValues: ids.filter(existing.contains).map { ($0, 1_000) })
    }
    func changes() -> AsyncStream<Void> { AsyncStream { $0.finish() } }
}

/// Answers with `result`, or deletes everything requested when `result` is nil.
final class FakeDeleter: MediaDeleting, @unchecked Sendable {
    var result: DeletionResult?
    private(set) var requests: [[String]] = []
    init(result: DeletionResult? = nil) { self.result = result }

    func delete(_ ids: [String]) async -> DeletionResult {
        requests.append(ids)
        return result ?? .deleted(ids)
    }
}

@MainActor
final class FakeImages: ImageProviding {
    private(set) var prefetched: [String] = []
    func image(for id: String, targetSize: CGSize) async -> UIImage? { nil }
    func updatePrefetch(ids: [String], targetSize: CGSize) { prefetched = ids }
}

/// Reads work, every write fails.
struct FailingStore: DecisionStoring {
    struct Failure: Error {}
    func loadAll() throws -> [String: DecisionState] { [:] }
    func save(_ decision: Decision) throws { throw Failure() }
    func remove(_ assetIds: [String]) throws { throw Failure() }
    func totalFreedBytes() throws -> Int64 { 0 }
    func commitDeletion(_ assetIds: [String], freedBytes: Int64) throws { throw Failure() }
}

struct FakeVideos: VideoProviding {
    func playerItem(for id: String) async -> AVPlayerItem? { nil }
}

/// Records changes; answers with `succeeds`.
final class FakeFavorites: FavoritesEditing, @unchecked Sendable {
    var succeeds = true
    private(set) var changes: [(String, Bool)] = []
    func setFavorite(_ id: String, _ isFavorite: Bool) async -> Bool {
        changes.append((id, isFavorite))
        return succeeds
    }
}

@MainActor
final class InMemoryPreferences: PreferencesStoring {
    var hintShown: Bool
    init(hintShown: Bool = true) { self.hintShown = hintShown }
}

/// Holds every favorite request until the test answers it, to reproduce overlapping requests.
@MainActor
final class GatedFavorites: FavoritesEditing {
    private var pending: [(value: Bool, continuation: CheckedContinuation<Bool, Never>)] = []
    var waiting: Int { pending.count }

    /// Registered synchronously on the main actor, so requests are recorded in the order they were made.
    func setFavorite(_ id: String, _ isFavorite: Bool) async -> Bool {
        await withCheckedContinuation { pending.append((isFavorite, $0)) }
    }

    /// Answers the waiting request that asked for `value`.
    func answer(request value: Bool, saved: Bool) {
        guard let index = pending.firstIndex(where: { $0.value == value }) else { return }
        pending.remove(at: index).continuation.resume(returning: saved)
    }
}
