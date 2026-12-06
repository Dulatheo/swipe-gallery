import CoreGraphics
import AVFoundation
import UIKit

/// An album as shown in the album menu.
struct AlbumRef: Hashable, Sendable {
    /// `nil` means the whole library ("All photos").
    let id: String?
    let title: String

    static func all(title: String) -> AlbumRef { AlbumRef(id: nil, title: title) }
}

/// An ordered (newest first), lazily loaded list of library items.
/// Implementations must not load the whole library into memory.
protocol MediaCollection: Sendable {
    var count: Int { get }
    func id(at index: Int) -> String
    func item(at index: Int) -> MediaItem
}

protocol MediaLibraryProviding: Sendable {
    func collection(for album: AlbumRef) async -> MediaCollection
    func details(for id: String) async -> MediaDetails?
    /// The items that still exist, newest first. Missing ids are left out.
    func items(for ids: [String]) async -> [MediaItem]
    /// File size of each existing item, in bytes.
    func sizes(of ids: [String]) async -> [String: Int64]
    /// Fires whenever the library changes (added, edited or deleted items, or access changes).
    /// Each call returns a new stream; it stops observing when the consumer cancels.
    func changes() -> AsyncStream<Void>
    /// "All photos" first (titled `allTitle`), then non-empty system albums, then all of the user's own albums.
    func albums(allTitle: String) async -> [Album]
}

/// Marks items as favorites in the system library (iOS only; Android has no favorites).
protocol FavoritesEditing: Sendable {
    /// Returns false if the system refused the change.
    func setFavorite(_ id: String, _ isFavorite: Bool) async -> Bool
}

/// Loads card images and keeps a small window of upcoming ones warm.
@MainActor
protocol ImageProviding: AnyObject {
    func image(for id: String, targetSize: CGSize) async -> UIImage?
    /// Replaces the prefetched window: starts the new ids, stops the ones that left it.
    func updatePrefetch(ids: [String], targetSize: CGSize)
}

/// Streams videos for the visible card.
protocol VideoProviding: Sendable {
    func playerItem(for id: String) async -> AVPlayerItem?
}
