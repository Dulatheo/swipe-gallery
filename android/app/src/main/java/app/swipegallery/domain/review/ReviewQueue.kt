package app.swipegallery.domain.review

/**
 * Walks an ordered collection and finds the next item that still needs a decision.
 * No I/O, cheap to test.
 */
class ReviewQueue(
    val count: Int,
    private val idAt: (Int) -> Long
) {
    /** Every index before the cursor has been decided. */
    var cursor = 0
        private set

    /** Index of the first undecided item at or after the cursor; moves the cursor to it. */
    fun current(isDecided: (Long) -> Boolean): Int? {
        while (cursor < count && isDecided(idAt(cursor))) cursor++
        return if (cursor < count) cursor else null
    }

    /** The next `limit` undecided indices after `index`. */
    fun upcoming(after: Int, limit: Int, isDecided: (Long) -> Boolean): List<Int> {
        val result = ArrayList<Int>(limit)
        var next = after + 1
        while (next < count && result.size < limit) {
            if (!isDecided(idAt(next))) result += next
            next++
        }
        return result
    }

    /** Goes back to an earlier index (used by undo). Never moves forward. */
    fun rewind(index: Int) {
        cursor = minOf(cursor, maxOf(0, index))
    }
}
