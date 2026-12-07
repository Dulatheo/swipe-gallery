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
            duration: asset.duration,
            isFavorite: asset.isFavorite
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
        guard let albumId = album.id else {
            return PhotoMediaCollection(fetchResult: PHAsset.fetchAssets(with: options))
        }
        guard let collection = PHAssetCollection.fetchAssetCollections(withLocalIdentifiers: [albumId], options: nil).firstObject else {
            // The album was deleted: show it as empty rather than silently switching to all photos.
            return PhotoMediaCollection(fetchResult: PHAsset.fetchAssets(withLocalIdentifiers: [], options: nil))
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

    func albums(allTitle: String) async -> [Album] {
        let options = Self.fetchOptions()
        var result = [Album(ref: .all(title: allTitle), count: PHAsset.fetchAssets(with: options).count)]
        // Non-empty system albums first, in the system's order, then all of the user's own albums by name.
        let hidden: Set<PHAssetCollectionSubtype> = [.smartAlbumAllHidden, .smartAlbumUserLibrary]
        PHAssetCollection.fetchAssetCollections(with: .smartAlbum, subtype: .any, options: nil).enumerateObjects { collection, _, _ in
            // "Recently Deleted" has no public constant; its raw value is stable since iOS 8.
            guard !hidden.contains(collection.assetCollectionSubtype), collection.assetCollectionSubtype.rawValue != Self.recentlyDeleted
            else { return }
            Self.append(collection, options: options, includeEmpty: false, to: &result)
        }
        var own: [Album] = []
        PHAssetCollection.fetchAssetCollections(with: .album, subtype: .any, options: nil).enumerateObjects { collection, _, _ in
            Self.append(collection, options: options, includeEmpty: true, to: &own)
        }
        own.sort { $0.ref.title.localizedStandardCompare($1.ref.title) == .orderedAscending }
        return result + own
    }

    private static let recentlyDeleted = 1_000_000_201

    private static func append(_ collection: PHAssetCollection, options: PHFetchOptions, includeEmpty: Bool, to albums: inout [Album]) {
        let assets = PHAsset.fetchAssets(in: collection, options: options)
        guard includeEmpty || assets.firstObject != nil else { return }
        albums.append(Album(ref: AlbumRef(id: collection.localIdentifier, title: collection.localizedTitle ?? ""), count: assets.count))
    }

    /// Photos has no public size API short of reading the whole file, so this reads the resource's `fileSize`
    /// key, as gallery cleaners commonly do. If a future iOS drops the key, sizes become 0 instead of crashing.
    private static let canReadFileSize = PHAssetResource.instancesRespond(to: NSSelectorFromString("fileSize"))

    /// Sum of the asset's resources (original photo/video plus paired Live Photo video).
    static func fileSize(of resources: [PHAssetResource]) -> Int64 {
        guard canReadFileSize else { return 0 }
        return resources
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
