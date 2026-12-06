package app.swipegallery.feature.common

import kotlin.coroutines.cancellation.CancellationException

/** Like [runCatching], but lets coroutine cancellation through instead of treating it as a failure. */
inline fun <T> catchingFailures(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Result.failure(failure)
}
