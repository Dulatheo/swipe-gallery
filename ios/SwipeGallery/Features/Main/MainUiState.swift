import Foundation

/// One card on the main screen.
struct CardModel: Equatable, Identifiable {
    var item: MediaItem
    let index: Int
    var details: MediaDetails?

    var id: String { item.id }
}

struct MainUiState: Equatable {
    enum Phase: Equatable { case loading, reviewing, finished, empty, failed }

    var phase: Phase = .loading
    var album: AlbumRef
    /// Albums for the menu; loaded when the menu opens.
    var albums: [Album] = []
    var menuOpen = false
    var freedBytes: Int64 = 0
    var decidedCount = 0
    var totalCount = 0
    var pendingCount = 0
    /// Kept items in all albums, for the "All sorted" screen.
    var keptCount = 0
    var current: CardModel?
    var next: CardModel?
    var canUndo = false
    /// The card brought back by undo slides in from the side it was swiped to.
    var returning: ReturningCard?
    /// Videos play with sound once the user turned it on; resets with the session.
    var soundOn = false
    /// The heart in the info panel (iOS only).
    var favoritesEnabled = false
    /// The swipe hint should play on the current card (first launch only).
    var hintPending = false
    /// Bumped when a swipe could not be saved, so the view rebuilds the card back in place.
    var cardGeneration = 0
    var reviewVisible = false
    /// Set after a deletion; shows the "Done" screen.
    var done: DeletionSummary?

    var progress: Double { totalCount == 0 ? 0 : Double(decidedCount) / Double(totalCount) }
}

struct ReturningCard: Equatable {
    let id: String
    let from: SwipeDirection
}

enum SwipeDirection: Equatable {
    case left, right

    var decision: DecisionState { self == .left ? .pendingDelete : .keep }
}
