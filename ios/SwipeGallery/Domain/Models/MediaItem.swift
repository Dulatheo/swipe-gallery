import Foundation

/// One photo or video in the library.
struct MediaItem: Identifiable, Equatable, Sendable {
    enum Kind: Sendable { case photo, video }

    let id: String
    let kind: Kind
    let createdAt: Date?
    /// Seconds; 0 for photos.
    let duration: TimeInterval
    var isFavorite = false
}

/// An album in the album menu with its number of photos and videos.
struct Album: Identifiable, Equatable, Sendable {
    let ref: AlbumRef
    let count: Int

    var id: String { ref.id ?? "" }
}

/// Details that are slower to read and are loaded only for the visible card.
struct MediaDetails: Equatable, Sendable {
    /// File format shown to the user, e.g. "HEIC", "MOV".
    let format: String
    let fileSize: Int64
}
