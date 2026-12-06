import UIKit

/// Haptic feedback for swipes. The system silences it when the user turned off
/// System Haptics, and devices without a Taptic Engine ignore it.
@MainActor
enum SGHaptics {
    private static let tick = UISelectionFeedbackGenerator()
    private static let deleteImpact = UIImpactFeedbackGenerator(style: .medium)
    private static let keepImpact = UIImpactFeedbackGenerator(style: .light)

    /// Call when a drag starts so the first feedback has no latency.
    static func prepare() {
        tick.prepare()
        deleteImpact.prepare()
        keepImpact.prepare()
    }

    /// The drag crossed the decision threshold (either way).
    static func thresholdCrossed() {
        tick.selectionChanged()
    }

    /// A swipe was committed: a firmer bump for delete, a lighter one for keep.
    static func committed(delete: Bool) {
        if delete {
            deleteImpact.impactOccurred()
        } else {
            keepImpact.impactOccurred()
        }
    }
}
