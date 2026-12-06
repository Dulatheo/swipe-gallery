import Photos

/// Thread-safe bookkeeping for one Photos request (image or video): cancellation can arrive on any thread,
/// before or after the request is registered, and the continuation must resume exactly once.
final class PhotoRequest: @unchecked Sendable {
    private let lock = NSLock()
    private var requestId: PHImageRequestID?
    private var cancelled = false
    private var finished = false

    /// Returns false when the task was already cancelled.
    func register(_ id: PHImageRequestID) -> Bool {
        lock.withLock {
            requestId = id
            return !cancelled
        }
    }

    /// Marks the task cancelled; returns the request to cancel if it is already registered.
    func cancel() -> PHImageRequestID? {
        lock.withLock {
            cancelled = true
            return requestId
        }
    }

    /// True only the first time, so the continuation is resumed once.
    func finish() -> Bool {
        lock.withLock {
            defer { finished = true }
            return !finished
        }
    }
}
