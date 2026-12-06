import Photos

/// Deletes through `PHPhotoLibrary.performChanges`; iOS shows its own confirmation and
/// keeps the items in "Recently Deleted" for 30 days.
struct PhotoDeleter: MediaDeleting {
    func delete(_ ids: [String]) async -> DeletionResult {
        let existing = Self.existingIds(ids)
        guard !existing.isEmpty else { return .deleted([]) }
        do {
            try await PHPhotoLibrary.shared().performChanges {
                PHAssetChangeRequest.deleteAssets(PHAsset.fetchAssets(withLocalIdentifiers: existing, options: nil))
            }
            return .deleted(existing)
        } catch let error as PHPhotosError where error.code == .userCancelled {
            return .cancelled
        } catch {
            return .failed
        }
    }

    private static func existingIds(_ ids: [String]) -> [String] {
        var existing: [String] = []
        PHAsset.fetchAssets(withLocalIdentifiers: ids, options: nil).enumerateObjects { asset, _, _ in
            existing.append(asset.localIdentifier)
        }
        return existing
    }
}
