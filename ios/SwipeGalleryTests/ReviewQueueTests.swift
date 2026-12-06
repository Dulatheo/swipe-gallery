import XCTest
@testable import SwipeGallery

final class ReviewQueueTests: XCTestCase {
    private let ids = (0..<6).map { "a\($0)" }

    private func queue() -> ReviewQueue {
        let ids = ids
        return ReviewQueue(count: ids.count) { ids[$0] }
    }

    func testSkipsDecidedItems() {
        var queue = queue()
        XCTAssertEqual(queue.current(skipping: { ["a0", "a1"].contains($0) }), 2)
    }

    func testUpcomingSkipsDecidedAndRespectsLimit() {
        let queue = queue()
        XCTAssertEqual(queue.upcoming(after: 0, limit: 3) { $0 == "a2" }, [1, 3, 4])
    }

    func testEndOfQueue() {
        var queue = queue()
        XCTAssertNil(queue.current { _ in true })
    }

    func testRewindReturnsToEarlierItem() {
        var queue = queue()
        var decided: Set<String> = ["a0", "a1", "a2"]
        XCTAssertEqual(queue.current { decided.contains($0) }, 3)
        decided.remove("a2")
        queue.rewind(to: 2)
        XCTAssertEqual(queue.current { decided.contains($0) }, 2)
    }

    func testRewindNeverMovesForward() {
        var queue = queue()
        _ = queue.current { _ in false }
        queue.rewind(to: 5)
        XCTAssertEqual(queue.cursor, 0)
    }
}
