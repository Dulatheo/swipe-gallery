import Photos

/// Toggles the system "Favorite" flag of a photo or video.
struct PhotoFavorites: FavoritesEditing {
    func setFavorite(_ id: String, _ isFavorite: Bool) async -> Bool {
        guard let asset = PHAsset.fetchAssets(withLocalIdentifiers: [id], options: nil).firstObject else { return false }
        do {
            try await PHPhotoLibrary.shared().performChanges {
                PHAssetChangeRequest(for: asset).isFavorite = isFavorite
            }
            return true
        } catch {
            return false
        }
    }
}
