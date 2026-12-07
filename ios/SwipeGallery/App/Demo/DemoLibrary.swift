#if DEBUG
import UIKit

/// Generated items `demo-0`, `demo-1`, … newest first; every fifth is a 0:12 video, each is 2.5 MB.
/// Nothing is kept per item, so it scales to 50 000 items and more.
final class DemoLibrary: MediaLibraryProviding, @unchecked Sendable {
    static let itemSize: Int64 = 2_500_000
    static let tripsId = "demo-album-trips"
    static let emptyId = "demo-album-empty"

    private let lock = NSLock()
    private let count: Int
    private let albums: Bool
    private var removed: Set<Int> = []

    init(count: Int, albums: Bool) {
        self.count = count
        self.albums = albums
    }

    static func id(at index: Int) -> String { "demo-\(index)" }
    static func index(of id: String) -> Int? { id.hasPrefix("demo-") ? Int(id.dropFirst(5)) : nil }

    static func item(at index: Int) -> MediaItem {
        let video = index % 5 == 4
        return MediaItem(
            id: id(at: index),
            kind: video ? .video : .photo,
            createdAt: Date(timeIntervalSince1970: 1_780_000_000 - Double(index) * 3_600),
            duration: video ? 12 : 0
        )
    }

    func remove(_ ids: [String]) async {
        lock.withLock { removed.formUnion(ids.compactMap(Self.index(of:))) }
    }

    private func exists(_ index: Int) -> Bool {
        index >= 0 && index < count && lock.withLock { !removed.contains(index) }
    }

    func collection(for album: AlbumRef) async -> MediaCollection {
        let removed = lock.withLock { self.removed }
        switch album.id {
        case nil:
            return DemoCollection(indices: removed.isEmpty ? nil : (0..<count).filter { !removed.contains($0) }, count: count)
        case Self.tripsId:
            let indices = tripsIndices.filter { !removed.contains($0) }
            return DemoCollection(indices: indices, count: indices.count)
        default:
            return DemoCollection(indices: [], count: 0)
        }
    }

    private var tripsIndices: [Int] { Array(stride(from: 1, to: min(count, 19), by: 3)) }

    func albums(allTitle: String) async -> [Album] {
        let all = Album(ref: .all(title: allTitle), count: await collection(for: .all(title: allTitle)).count)
        guard albums else { return [all] }
        let trips = AlbumRef(id: Self.tripsId, title: "Trips")
        return [
            all,
            Album(ref: trips, count: await collection(for: trips).count),
            Album(ref: AlbumRef(id: Self.emptyId, title: "Empty"), count: 0)
        ]
    }

    func details(for id: String) async -> MediaDetails? {
        guard let index = Self.index(of: id), exists(index) else { return nil }
        return MediaDetails(format: index % 5 == 4 ? "MOV" : "HEIC", fileSize: Self.itemSize)
    }

    func items(for ids: [String]) async -> [MediaItem] {
        ids.compactMap(Self.index(of:)).filter(exists).sorted().map(Self.item(at:))
    }

    func sizes(of ids: [String]) async -> [String: Int64] {
        Dictionary(ids.filter { Self.index(of: $0).map(exists) ?? false }.map { ($0, Self.itemSize) }) { first, _ in first }
    }

    func changes() -> AsyncStream<Void> { AsyncStream { _ in } }
}

/// Either every index below `count`, or the given ones.
struct DemoCollection: MediaCollection {
    let indices: [Int]?
    let count: Int

    init(indices: [Int]?, count: Int) {
        self.indices = indices
        self.count = indices?.count ?? count
    }

    func id(at index: Int) -> String { DemoLibrary.id(at: indices?[index] ?? index) }
    func item(at index: Int) -> MediaItem { DemoLibrary.item(at: indices?[index] ?? index) }
}

/// Draws a colored card with its number, so screenshots and tests can tell cards apart.
@MainActor
final class DemoImages: ImageProviding {
    private static let maxSide: CGFloat = 600

    func image(for id: String, targetSize: CGSize) async -> UIImage? {
        let index = DemoLibrary.index(of: id) ?? 0
        let scale = min(1, Self.maxSide / max(targetSize.width, targetSize.height, 1))
        let size = CGSize(width: max(targetSize.width * scale, 60), height: max(targetSize.height * scale, 60))
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        return UIGraphicsImageRenderer(size: size, format: format).image { context in
            let hue = CGFloat((index * 47) % 360) / 360
            UIColor(hue: hue, saturation: 0.45, brightness: 0.85, alpha: 1).setFill()
            context.fill(CGRect(origin: .zero, size: size))
            UIColor(hue: hue, saturation: 0.6, brightness: 0.6, alpha: 1).setFill()
            let side = size.width * 0.35
            context.cgContext.fillEllipse(in: CGRect(x: size.width * 0.55, y: size.height * 0.1, width: side, height: side))
            let text = "\(index + 1)" as NSString
            let attributes: [NSAttributedString.Key: Any] = [
                .font: UIFont.systemFont(ofSize: size.width * 0.22, weight: .heavy),
                .foregroundColor: UIColor.white.withAlphaComponent(0.9)
            ]
            let textSize = text.size(withAttributes: attributes)
            text.draw(at: CGPoint(x: (size.width - textSize.width) / 2, y: (size.height - textSize.height) / 2), withAttributes: attributes)
        }
    }

    func updatePrefetch(ids: [String], targetSize: CGSize) {}
}
#endif
