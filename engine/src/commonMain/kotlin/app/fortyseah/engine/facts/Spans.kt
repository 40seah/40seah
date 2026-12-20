package app.fortyseah.engine.facts

/**
 * These spans in order of [start], with each run that meets or overlaps joined into one by [extend], which gives the
 * first of the run a later [end]. The standard library has no interval merge.
 */
fun <T, C : Comparable<C>> List<T>.joinTouching(
    start: (T) -> C,
    end: (T) -> C,
    extend: (T, C) -> T,
): List<T> =
    sortedBy(start).fold(mutableListOf()) { joined, span ->
        val last = joined.lastOrNull()
        if (last != null && start(span) <= end(last)) {
            joined[joined.lastIndex] = extend(last, maxOf(end(last), end(span)))
        } else {
            joined += span
        }
        joined
    }
