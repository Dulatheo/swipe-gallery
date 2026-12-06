import Photos

/// `PHFetchResult`-backed collection: lazy, indexable, never loads the whole library.
final class PhotoMediaCollection: MediaCollection, @unchecked Sendable {
    let fetchResult: PHFetchResult<PHAsset>

    init(fetchResult: PHFetchResult<PHAsset>) {
        self.fetchResult = fetchResult
    }

    var count: Int { fetchResult.count }

    func id(at index: Int) -> String { fetchResult.object(at: index).localIdentifier }

    func item(at index: Int) -> MediaItem { MediaItem(asset: fetchResult.object(at: index)) }
}

extension MediaItem {
    init(asset: PHAsset) {
        self.init(
            id: asset.localIdentifier,
            kind: asset.mediaType == .video ? .video : .photo,
            createdAt: asset.creationDate,
            duration: asset.duration
        )
    }
}

/// Photos framework implementation of `MediaLibraryProviding`.
struct PhotoMediaLibrary: MediaLibraryProviding {
    static func fetchOptions() -> PHFetchOptions {
        let options = PHFetchOptions()
        options.sortDescriptors = [NSSortDescriptor(key: "creationDate", ascending: false)]
        options.predicate = NSPredicate(
            format: "mediaType == %d OR mediaType == %d",
            PHAssetMediaType.image.rawValue,
            PHAssetMediaType.video.rawValue
        )
        return options
    }

    func collection(for album: AlbumRef) async -> MediaCollection {
        let options = Self.fetchOptions()
        guard let albumId = album.id,
              let collection = PHAssetCollection.fetchAssetCollections(withLocalIdentifiers: [albumId], options: nil).firstObject
        else {
            return PhotoMediaCollection(fetchResult: PHAsset.fetchAssets(with: options))
        }
        return PhotoMediaCollection(fetchResult: PHAsset.fetchAssets(in: collection, options: options))
    }

    func details(for id: String) async -> MediaDetails? {
        guard let asset = PHAsset.fetchAssets(withLocalIdentifiers: [id], options: nil).firstObject else { return nil }
        let resources = PHAssetResource.assetResources(for: asset)
        let primary = resources.first { $0.type == .photo || $0.type == .video } ?? resources.first
        let format = primary.map { ($0.originalFilename as NSString).pathExtension.uppercased() } ?? ""
        return MediaDetails(format: format, fileSize: Self.fileSize(of: resources))
    }

    func items(for ids: [String]) async -> [MediaItem] {
        guard !ids.isEmpty else { return [] }
        let fetched = PHAsset.fetchAssets(withLocalIdentifiers: ids, options: Self.fetchOptions())
        var items: [MediaItem] = []
        items.reserveCapacity(fetched.count)
        fetched.enumerateObjects { asset, _, _ in items.append(MediaItem(asset: asset)) }
        return items
    }

    func sizes(of ids: [String]) async -> [String: Int64] {
        guard !ids.isEmpty else { return [:] }
        let fetched = PHAsset.fetchAssets(withLocalIdentifiers: ids, options: nil)
        var sizes: [String: Int64] = [:]
        fetched.enumerateObjects { asset, _, _ in
            sizes[asset.localIdentifier] = Self.fileSize(of: PHAssetResource.assetResources(for: asset))
        }
        return sizes
    }

    func changes() -> AsyncStream<Void> {
        AsyncStream(bufferingPolicy: .bufferingNewest(1)) { continuation in
            let observer = LibraryChangeObserver { continuation.yield() }
            PHPhotoLibrary.shared().register(observer)
            continuation.onTermination = { _ in PHPhotoLibrary.shared().unregisterChangeObserver(observer) }
        }
    }

    /// Sum of the asset's resources (original photo/video plus paired Live Photo video).
    static func fileSize(of resources: [PHAssetResource]) -> Int64 {
        resources
            .filter { [.photo, .video, .pairedVideo, .fullSizePhoto, .fullSizeVideo].contains($0.type) }
            .compactMap { ($0.value(forKey: "fileSize") as? NSNumber)?.int64Value }
            .reduce(0, +)
    }
}

/// Bridges `PHPhotoLibraryChangeObserver` (called on a background queue) to a closure.
private final class LibraryChangeObserver: NSObject, PHPhotoLibraryChangeObserver, Sendable {
    private let onChange: @Sendable () -> Void

    init(onChange: @escaping @Sendable () -> Void) {
        self.onChange = onChange
    }

    func photoLibraryDidChange(_ changeInstance: PHChange) { onChange() }
}
