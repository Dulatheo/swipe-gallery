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

struct FakeLibrary: MediaLibraryProviding {
    let collection: FakeCollection
    func collection(for album: AlbumRef) async -> MediaCollection { collection }
    func details(for id: String) async -> MediaDetails? { MediaDetails(format: "HEIC", fileSize: 3_200_000) }
}

@MainActor
final class FakeImages: ImageProviding {
    private(set) var prefetched: [String] = []
    func image(for id: String, targetSize: CGSize) async -> UIImage? { nil }
    func updatePrefetch(ids: [String], targetSize: CGSize) { prefetched = ids }
}
