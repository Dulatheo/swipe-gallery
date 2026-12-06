import Foundation

/// One card on the main screen.
struct CardModel: Equatable, Identifiable {
    let item: MediaItem
    let index: Int
    var details: MediaDetails?

    var id: String { item.id }
}

struct MainUiState: Equatable {
    enum Phase: Equatable { case loading, reviewing, finished, empty, failed }

    var phase: Phase = .loading
    var album: AlbumRef
    var freedBytes: Int64 = 0
    var decidedCount = 0
    var totalCount = 0
    var pendingCount = 0
    var current: CardModel?
    var next: CardModel?
    var canUndo = false
    /// Bumped when a swipe could not be saved, so the view rebuilds the card back in place.
    var cardGeneration = 0
    var reviewVisible = false
    /// Set after a deletion; shows the "Done" screen.
    var done: DeletionSummary?

    var progress: Double { totalCount == 0 ? 0 : Double(decidedCount) / Double(totalCount) }
}

enum SwipeDirection: Equatable {
    case left, right

    var decision: DecisionState { self == .left ? .pendingDelete : .keep }
}
