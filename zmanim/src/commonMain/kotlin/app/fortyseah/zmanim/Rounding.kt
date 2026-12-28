package app.fortyseah.zmanim

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The minute this moment is in: the strict side of a time that ends something (ADR 0126). No built-in gives it. */
fun Instant.roundedEarlier(): Instant =
    Instant.fromEpochSeconds(epochSeconds - epochSeconds.mod(1.minutes.inWholeSeconds))

/** The first whole minute from this moment on: the strict side of a time that begins or permits something (ADR 0126). */
fun Instant.roundedLater(): Instant = upFrom(roundedEarlier(), 1.minutes)

/** [whole], this moment without what is over a whole [unit], or the next one when something was. */
fun Instant.upFrom(
    whole: Instant,
    unit: Duration,
): Instant = if (whole < this) whole + unit else whole

/** The times the calendar counts by, each with the side it is [rounded] to for the screen; the others are [LuachZman]s. */
enum class Zman(
    val rounded: (Instant) -> Instant,
) {
    SUNRISE(Instant::roundedLater),
    CANDLE_LIGHTING(Instant::roundedEarlier),
    SUNSET(Instant::roundedEarlier),
    NIGHTFALL(Instant::roundedLater),
    HAVDALAH(Instant::roundedLater),
}
