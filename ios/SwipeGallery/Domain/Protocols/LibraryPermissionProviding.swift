/// Reads and requests photo library access. Implemented by the Data layer.
protocol LibraryPermissionProviding: Sendable {
    func currentAccess() -> LibraryAccess
    func requestAccess() async -> LibraryAccess
}

/// Platform navigation that leaves the app's own screens.
@MainActor
protocol SystemNavigating {
    func openAppSettings()
    /// Shows the system picker to extend a limited selection.
    func presentLimitedLibraryPicker()
}
