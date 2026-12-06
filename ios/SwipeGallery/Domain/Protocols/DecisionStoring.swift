/// Persistent storage for decisions and statistics. Survives app restarts.
protocol DecisionStoring: Sendable {
    func loadAll() throws -> [String: DecisionState]
    func save(_ decision: Decision) throws
    func remove(_ assetIds: [String]) throws
    func totalFreedBytes() throws -> Int64
    /// Removes deleted items and adds the freed bytes in one transaction.
    func commitDeletion(_ assetIds: [String], freedBytes: Int64) throws
}
