import Foundation

/// One photo or video in the library.
struct MediaItem: Identifiable, Equatable, Sendable {
    enum Kind: Sendable { case photo, video }

    let id: String
    let kind: Kind
    let createdAt: Date?
    /// Seconds; 0 for photos.
    let duration: TimeInterval
}

/// Details that are slower to read and are loaded only for the visible card.
struct MediaDetails: Equatable, Sendable {
    /// File format shown to the user, e.g. "HEIC", "MOV".
    let format: String
    let fileSize: Int64
}
