import Foundation

struct ReviewUiState: Equatable {
    enum Phase: Equatable { case loading, ready, working }

    var phase: Phase = .loading
    /// Marked items that still exist, newest first.
    var items: [MediaItem] = []
    var selecting = false
    var selected: Set<String> = []
    /// Total size of all marked items; `nil` while it is being read.
    var totalBytes: Int64?
    var showKeepAlert = false
    var showError = false

    var photoCount: Int { items.lazy.filter { $0.kind == .photo }.count }
    var videoCount: Int { items.count - photoCount }
    /// Delete / Keep act on the selection in select mode, otherwise on everything.
    var actionsEnabled: Bool { phase == .ready && (!selecting || !selected.isEmpty) }
}

/// How the sheet ended, reported to the main screen.
enum ReviewOutcome: Equatable {
    case closed
    case deleted(DeletionSummary)
}
