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

    var progress: Double { totalCount == 0 ? 0 : Double(decidedCount) / Double(totalCount) }
}

enum SwipeDirection: Equatable {
    case left, right

    var decision: DecisionState { self == .left ? .pendingDelete : .keep }
}
