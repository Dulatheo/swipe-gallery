import AVFoundation
import Photos

/// Player items for videos in the library (downloaded from iCloud when needed).
struct PhotoVideoProvider: VideoProviding {
    func playerItem(for id: String) async -> AVPlayerItem? {
        guard let asset = PHAsset.fetchAssets(withLocalIdentifiers: [id], options: nil).firstObject else { return nil }
        let options = PHVideoRequestOptions()
        options.isNetworkAccessAllowed = true
        options.deliveryMode = .automatic
        let request = PhotoRequest()
        return await withTaskCancellationHandler {
            await withCheckedContinuation { continuation in
                let requestId = PHImageManager.default().requestPlayerItem(forVideo: asset, options: options) { item, _ in
                    if request.finish() { continuation.resume(returning: item) }
                }
                if !request.register(requestId) { PHImageManager.default().cancelImageRequest(requestId) }
            }
        } onCancel: {
            if let requestId = request.cancel() { PHImageManager.default().cancelImageRequest(requestId) }
        }
    }
}
