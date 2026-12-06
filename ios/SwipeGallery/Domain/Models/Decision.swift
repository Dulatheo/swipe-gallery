import Foundation

/// What the user decided about a library item.
enum DecisionState: String, Sendable {
    /// Kept forever, never shown again.
    case keep
    /// Marked for deletion; waits for review and system confirmation.
    case pendingDelete
}

struct Decision: Equatable, Sendable {
    let assetId: String
    let state: DecisionState
    let decidedAt: Date
}
