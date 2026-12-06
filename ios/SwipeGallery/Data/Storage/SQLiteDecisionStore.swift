import Foundation
import SQLite3

enum StoreError: Error, Equatable {
    case sqlite(code: Int32, message: String)
}

/// SQLite implementation of `DecisionStoring` (no third-party dependencies; SwiftData needs iOS 17).
/// Table: decision(assetId TEXT PRIMARY KEY, state TEXT, decidedAt REAL).
final class SQLiteDecisionStore: DecisionStoring, @unchecked Sendable {
    private var handle: OpaquePointer?
    private let lock = NSLock()
    private static let transient = unsafeBitCast(-1, to: sqlite3_destructor_type.self)

    init(url: URL) throws {
        try FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
        let flags = SQLITE_OPEN_CREATE | SQLITE_OPEN_READWRITE | SQLITE_OPEN_FULLMUTEX
        guard sqlite3_open_v2(url.path, &handle, flags, nil) == SQLITE_OK else { throw error() }
        try exec("PRAGMA journal_mode=WAL;")
        try exec("""
            CREATE TABLE IF NOT EXISTS decision(
                assetId TEXT PRIMARY KEY NOT NULL,
                state TEXT NOT NULL,
                decidedAt REAL NOT NULL);
            CREATE INDEX IF NOT EXISTS decision_state ON decision(state);
            CREATE TABLE IF NOT EXISTS stats(key TEXT PRIMARY KEY NOT NULL, value INTEGER NOT NULL);
            """)
    }

    deinit { sqlite3_close(handle) }

    /// Default location: Application Support, excluded from iCloud backup (data stays on the device).
    static func defaultURL() throws -> URL {
        var url = try FileManager.default.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true)
            .appendingPathComponent("decisions.sqlite")
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        try? url.setResourceValues(values)
        return url
    }

    func loadAll() throws -> [String: DecisionState] {
        try locked {
            var result: [String: DecisionState] = [:]
            try query("SELECT assetId, state FROM decision;") { row in
                guard let id = text(row, 0), let state = text(row, 1).flatMap(DecisionState.init(rawValue:)) else { return }
                result[id] = state
            }
            return result
        }
    }

    func save(_ decision: Decision) throws {
        try locked {
            try run("INSERT OR REPLACE INTO decision(assetId, state, decidedAt) VALUES (?, ?, ?);") { stmt in
                sqlite3_bind_text(stmt, 1, decision.assetId, -1, Self.transient)
                sqlite3_bind_text(stmt, 2, decision.state.rawValue, -1, Self.transient)
                sqlite3_bind_double(stmt, 3, decision.decidedAt.timeIntervalSince1970)
            }
        }
    }

    func remove(_ assetIds: [String]) throws {
        guard !assetIds.isEmpty else { return }
        try locked { try transaction { try deleteRows(assetIds) } }
    }

    func totalFreedBytes() throws -> Int64 {
        try locked {
            var total: Int64 = 0
            try query("SELECT value FROM stats WHERE key = 'freedBytes';") { total = sqlite3_column_int64($0, 0) }
            return total
        }
    }

    func commitDeletion(_ assetIds: [String], freedBytes: Int64) throws {
        try locked {
            try transaction {
                try deleteRows(assetIds)
                try run("""
                    INSERT INTO stats(key, value) VALUES ('freedBytes', ?)
                    ON CONFLICT(key) DO UPDATE SET value = value + excluded.value;
                    """) { sqlite3_bind_int64($0, 1, max(0, freedBytes)) }
            }
        }
    }

    // MARK: - SQLite helpers

    /// One prepared statement reused for every id (50 000 rows in well under a second).
    private func deleteRows(_ assetIds: [String]) throws {
        let stmt = try prepare("DELETE FROM decision WHERE assetId = ?;")
        defer { sqlite3_finalize(stmt) }
        for id in assetIds {
            sqlite3_bind_text(stmt, 1, id, -1, Self.transient)
            guard sqlite3_step(stmt) == SQLITE_DONE else { throw error() }
            sqlite3_reset(stmt)
        }
    }

    private func transaction(_ body: () throws -> Void) throws {
        try exec("BEGIN;")
        do {
            try body()
            try exec("COMMIT;")
        } catch {
            try? exec("ROLLBACK;")
            throw error
        }
    }

    private func locked<T>(_ body: () throws -> T) rethrows -> T {
        lock.lock()
        defer { lock.unlock() }
        return try body()
    }

    private func exec(_ sql: String) throws {
        guard sqlite3_exec(handle, sql, nil, nil, nil) == SQLITE_OK else { throw error() }
    }

    private func run(_ sql: String, bind: (OpaquePointer?) -> Void) throws {
        let stmt = try prepare(sql)
        defer { sqlite3_finalize(stmt) }
        bind(stmt)
        guard sqlite3_step(stmt) == SQLITE_DONE else { throw error() }
    }

    private func query(_ sql: String, row: (OpaquePointer?) -> Void) throws {
        let stmt = try prepare(sql)
        defer { sqlite3_finalize(stmt) }
        var code = sqlite3_step(stmt)
        while code == SQLITE_ROW {
            row(stmt)
            code = sqlite3_step(stmt)
        }
        guard code == SQLITE_DONE else { throw error() }
    }

    private func prepare(_ sql: String) throws -> OpaquePointer? {
        var stmt: OpaquePointer?
        guard sqlite3_prepare_v2(handle, sql, -1, &stmt, nil) == SQLITE_OK else { throw error() }
        return stmt
    }

    private func text(_ stmt: OpaquePointer?, _ column: Int32) -> String? {
        sqlite3_column_text(stmt, column).map { String(cString: $0) }
    }

    private func error() -> StoreError {
        StoreError.sqlite(code: sqlite3_errcode(handle), message: String(cString: sqlite3_errmsg(handle)))
    }
}
