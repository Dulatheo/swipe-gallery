/// Result of asking the system to delete items. The system shows its own confirmation.
enum DeletionResult: Equatable, Sendable {
    /// The given ids were deleted (moved to "Recently Deleted" / the trash where the platform has one).
    case deleted([String])
    /// The user declined the system confirmation; nothing changed.
    case cancelled
    case failed
}

protocol MediaDeleting: Sendable {
    func delete(_ ids: [String]) async -> DeletionResult
}
