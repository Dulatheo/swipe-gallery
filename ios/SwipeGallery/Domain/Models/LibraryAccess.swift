/// What the app may read from the photo library.
enum LibraryAccess: Equatable, Sendable {
    /// The user has not been asked yet.
    case notDetermined
    /// Full access to the library.
    case full
    /// Access to the items the user picked (iOS limited library, Android 14 partial access).
    case limited
    /// Denied by the user or restricted by the device.
    case denied
}
