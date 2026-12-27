package app.fortyseah.store

/**
 * Hybrid logical clock: orders changes even when a phone's clock is wrong. The text has a fixed width
 * (`001733000000000:00000`), so sorting the text sorts the clocks.
 */
data class Hlc(
    val wallMillis: Long,
    val counter: Int,
) : Comparable<Hlc> {
    init {
        require(wallMillis in 0..MAX_WALL_MILLIS) { "Wall time out of range: $wallMillis" }
        require(counter in 0..MAX_COUNTER) { "Counter out of range: $counter" }
    }

    override fun compareTo(other: Hlc): Int = compareValuesBy(this, other, Hlc::wallMillis, Hlc::counter)

    fun encode(): String =
        wallMillis.toString().padStart(WALL_DIGITS, '0') + ":" + counter.toString().padStart(COUNTER_DIGITS, '0')

    override fun toString(): String = encode()

    companion object {
        private const val WALL_DIGITS = 15
        private const val COUNTER_DIGITS = 5
        const val MAX_WALL_MILLIS: Long = 999_999_999_999_999L
        const val MAX_COUNTER: Int = 99_999

        val ZERO = Hlc(0, 0)

        fun parse(text: String): Hlc {
            val parts = text.split(':')
            require(parts.size == 2 && parts[0].length == WALL_DIGITS && parts[1].length == COUNTER_DIGITS) {
                "Not a clock value: $text"
            }
            val wall = requireNotNull(parts[0].toLongOrNull()) { "Not a clock value: $text" }
            val counter = requireNotNull(parts[1].toIntOrNull()) { "Not a clock value: $text" }
            return Hlc(wall, counter)
        }
    }
}

/**
 * Which of two versions of one row wins when they meet: the higher [hlc], and on a tie the higher [deviceId].
 * Every phone applies the same rule, so all copies end up the same whatever order changes arrive in.
 */
data class Version(
    val hlc: Hlc,
    val deviceId: String,
) : Comparable<Version> {
    override fun compareTo(other: Version): Int = compareValuesBy(this, other, Version::hlc, Version::deviceId)

    companion object {
        /** A row's version, from its two columns. */
        fun parse(
            hlc: String,
            deviceId: String,
        ) = Version(Hlc.parse(hlc), deviceId)
    }
}

/**
 * Hands out [Hlc] values that always increase on this phone, even if the wall clock steps back, and stay ahead
 * of any value seen from another phone.
 */
class HybridLogicalClock(
    private val wallMillis: () -> Long,
    last: Hlc = Hlc.ZERO,
) {
    /** The latest value handed out or seen. */
    var last: Hlc = last
        private set

    /** A new value for a change made on this phone. */
    fun next(): Hlc {
        val wall = wallMillis()
        last = if (wall > last.wallMillis) Hlc(wall, 0) else bump(last.wallMillis, last.counter)
        return last
    }

    /** Moves the clock past [remote], a value from another phone or a backup, so later changes order after it. */
    fun observe(remote: Hlc) {
        val wall = wallMillis()
        val top = maxOf(wall, last.wallMillis, remote.wallMillis)
        last =
            when {
                top == last.wallMillis && top == remote.wallMillis -> bump(top, maxOf(last.counter, remote.counter))
                top == last.wallMillis -> bump(top, last.counter)
                top == remote.wallMillis -> bump(top, remote.counter)
                else -> Hlc(top, 0)
            }
    }

    // Past the counter's room, borrow a millisecond: still increasing, and only possible in a burst of writes.
    private fun bump(
        wall: Long,
        counter: Int,
    ): Hlc = if (counter < Hlc.MAX_COUNTER) Hlc(wall, counter + 1) else Hlc(wall + 1, 0)
}
