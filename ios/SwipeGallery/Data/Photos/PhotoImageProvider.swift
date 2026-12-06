import Photos
import UIKit

/// Loads card images through `PHCachingImageManager` and keeps the next few cards cached.
@MainActor
final class PhotoImageProvider: ImageProviding {
    private let manager = PHCachingImageManager()
    private var cachedAssets: [String: PHAsset] = [:]
    private var cachedSize: CGSize = .zero

    private static let options: PHImageRequestOptions = {
        let options = PHImageRequestOptions()
        options.deliveryMode = .highQualityFormat
        options.resizeMode = .fast
        options.isNetworkAccessAllowed = true
        return options
    }()

    func image(for id: String, targetSize: CGSize) async -> UIImage? {
        guard let asset = cachedAssets[id] ?? Self.fetchAsset(id) else { return nil }
        let manager = manager
        let request = PhotoRequest()
        return await withTaskCancellationHandler {
            await withCheckedContinuation { continuation in
                let requestId = manager.requestImage(
                    for: asset,
                    targetSize: targetSize,
                    contentMode: .aspectFill,
                    options: Self.options
                ) { image, _ in
                    if request.finish() { continuation.resume(returning: image) }
                }
                // Cancelled before the request existed: cancel it now (the handler still resumes once).
                if !request.register(requestId) { manager.cancelImageRequest(requestId) }
            }
        } onCancel: {
            // Cards that left the screen stop loading.
            if let requestId = request.cancel() { manager.cancelImageRequest(requestId) }
        }
    }

    func updatePrefetch(ids: [String], targetSize: CGSize) {
        let wanted = Set(ids)
        let gone = cachedAssets.filter { !wanted.contains($0.key) || targetSize != cachedSize }
        if !gone.isEmpty {
            manager.stopCachingImages(for: Array(gone.values), targetSize: cachedSize, contentMode: .aspectFill, options: Self.options)
            gone.keys.forEach { cachedAssets[$0] = nil }
        }
        let missing = ids.filter { cachedAssets[$0] == nil }
        guard !missing.isEmpty else { return }
        let fetched = PHAsset.fetchAssets(withLocalIdentifiers: missing, options: nil)
        var newAssets: [PHAsset] = []
        fetched.enumerateObjects { asset, _, _ in newAssets.append(asset) }
        newAssets.forEach { cachedAssets[$0.localIdentifier] = $0 }
        cachedSize = targetSize
        manager.startCachingImages(for: newAssets, targetSize: targetSize, contentMode: .aspectFill, options: Self.options)
    }

    private static func fetchAsset(_ id: String) -> PHAsset? {
        PHAsset.fetchAssets(withLocalIdentifiers: [id], options: nil).firstObject
    }
}
