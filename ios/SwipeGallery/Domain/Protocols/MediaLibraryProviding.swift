import CoreGraphics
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
}

/// Loads card images and keeps a small window of upcoming ones warm.
@MainActor
protocol ImageProviding: AnyObject {
    func image(for id: String, targetSize: CGSize) async -> UIImage?
    /// Replaces the prefetched window: starts the new ids, stops the ones that left it.
    func updatePrefetch(ids: [String], targetSize: CGSize)
}
