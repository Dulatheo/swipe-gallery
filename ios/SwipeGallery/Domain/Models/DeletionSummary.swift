/// What the "Done" screen shows after a deletion.
struct DeletionSummary: Equatable, Sendable {
    let freedBytes: Int64
    let photos: Int
    let videos: Int
    let totalFreedBytes: Int64

    var deletedCount: Int { photos + videos }
}
