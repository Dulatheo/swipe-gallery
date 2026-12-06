/// Walks an ordered collection and finds the next item that still needs a decision.
/// Pure value type: no I/O, cheap to test.
struct ReviewQueue {
    let count: Int
    private let idAt: (Int) -> String
    /// Every index before the cursor has been decided.
    private(set) var cursor = 0

    init(count: Int, idAt: @escaping (Int) -> String) {
        self.count = count
        self.idAt = idAt
    }

    /// Index of the first undecided item at or after the cursor; moves the cursor to it.
    mutating func current(skipping decided: (String) -> Bool) -> Int? {
        while cursor < count, decided(idAt(cursor)) { cursor += 1 }
        return cursor < count ? cursor : nil
    }

    /// The next `limit` undecided indices after `index`.
    func upcoming(after index: Int, limit: Int, skipping decided: (String) -> Bool) -> [Int] {
        var result: [Int] = []
        var next = index + 1
        while next < count, result.count < limit {
            if !decided(idAt(next)) { result.append(next) }
            next += 1
        }
        return result
    }

    /// Goes back to an earlier index (used by undo).
    mutating func rewind(to index: Int) {
        cursor = min(cursor, max(0, index))
    }
}
