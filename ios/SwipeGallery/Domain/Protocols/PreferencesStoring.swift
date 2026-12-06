import Foundation

/// Small flags that outlive the session.
@MainActor
protocol PreferencesStoring: AnyObject {
    /// The swipe hint on the first card has been shown (or skipped).
    var hintShown: Bool { get set }
}
