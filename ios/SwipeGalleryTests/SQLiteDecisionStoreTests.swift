import XCTest
@testable import SwipeGallery

final class SQLiteDecisionStoreTests: XCTestCase {
    private var url: URL!

    override func setUp() {
        url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString).appendingPathComponent("d.sqlite")
    }

    override func tearDown() {
        try? FileManager.default.removeItem(at: url.deletingLastPathComponent())
    }

    func testSurvivesReopen() throws {
        do {
            let store = try SQLiteDecisionStore(url: url)
            try store.save(Decision(assetId: "x/L0/001", state: .keep, decidedAt: .now))
            try store.save(Decision(assetId: "y'quote", state: .pendingDelete, decidedAt: .now))
            try store.save(Decision(assetId: "gone", state: .pendingDelete, decidedAt: .now))
            try store.commitDeletion(["gone"], freedBytes: 10)
            try store.commitDeletion([], freedBytes: 32)
        }
        let reopened = try SQLiteDecisionStore(url: url)
        XCTAssertEqual(try reopened.loadAll(), ["x/L0/001": .keep, "y'quote": .pendingDelete])
        XCTAssertEqual(try reopened.totalFreedBytes(), 42)
    }

    func testReplaceAndRemove() throws {
        let store = try SQLiteDecisionStore(url: url)
        try store.save(Decision(assetId: "a", state: .pendingDelete, decidedAt: .now))
        try store.save(Decision(assetId: "a", state: .keep, decidedAt: .now))
        try store.save(Decision(assetId: "b", state: .keep, decidedAt: .now))
        try store.remove(["b", "missing"])
        XCTAssertEqual(try store.loadAll(), ["a": .keep])
    }

    func testFiftyThousandRowsLoadQuickly() throws {
        let store = try SQLiteDecisionStore(url: url)
        for i in 0..<50_000 {
            try store.save(Decision(assetId: "id\(i)", state: i % 3 == 0 ? .pendingDelete : .keep, decidedAt: .now))
        }
        measure { XCTAssertEqual((try? store.loadAll())?.count, 50_000) }
    }
}
