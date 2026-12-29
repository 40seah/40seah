package app.fortyseah.zmanim

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The minute this moment is in: the strict side of a time that ends something (ADR 0126). No built-in gives it. */
fun Instant.roundedEarlier(): Instant =
    Instant.fromEpochSeconds(epochSeconds - epochSeconds.mod(1.minutes.inWholeSeconds))

/** The first whole minute from this moment on: the strict side of a time that begins or permits something (ADR 0126). */
fun Instant.roundedLater(): Instant = upFrom(roundedEarlier(), 1.minutes)

/** A span as it is told: what starts goes to the minute before, and what is permitted after it to the minute after. */
fun OpenEndRange<Instant>.rounded(): OpenEndRange<Instant> = start.roundedEarlier()..<endExclusive.roundedLater()

/** Rounds up: [cut], this moment cut down to a whole [unit], or one [unit] later when anything was cut off. */
fun Instant.upFrom(
    cut: Instant,
    unit: Duration,
): Instant = if (cut < this) cut + unit else cut

/**
 * The times every list of a day shows, each with where a day has it and the side it is [rounded] to. Which of them can
 * be set is [CalendarTime]'s list; the luach's times are [LuachZman]s.
 */
enum class Zman(
    override val key: String,
    private val exact: (DayZmanim) -> Instant?,
    val rounded: (Instant) -> Instant,
) : DayZman {
    SUNRISE("sunrise", DayZmanim::seenSunrise, Instant::roundedLater),
    CANDLE_LIGHTING("candle-lighting", DayZmanim::candleLighting, Instant::roundedEarlier),
    SUNSET("sunset", DayZmanim::seenSunset, Instant::roundedEarlier),
    NIGHTFALL("nightfall", DayZmanim::nightfall, Instant::roundedLater),
    HAVDALAH("havdalah", DayZmanim::havdalah, Instant::roundedLater),
    ;

    override val isOccasional: Boolean get() = this == CANDLE_LIGHTING || this == HAVDALAH

    /** This time on [day], to the minute; null where the sun gives none. */
    fun on(day: DayZmanim): Instant? = exact(day)?.let(rounded)
}
