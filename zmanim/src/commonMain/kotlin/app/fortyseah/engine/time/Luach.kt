package app.fortyseah.engine.time

import io.github.kdroidfilter.kosherkotlin.Zman
import io.github.kdroidfilter.kosherkotlin.ZmanimCalendar
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanCalculationMethod
import kotlin.time.Instant

/** One way of working out a luach time, stored by [key]; KosherKotlin gives its time and how it is measured. */
class Shita internal constructor(
    val key: String,
    internal val time: (ZmanimCalendar) -> Zman.DateBased,
) {
    /** How it is measured, for its label; null for a shita measured neither way, such as midday. */
    val measure: Measure? by lazy { time(ZmanimCalendar()).measure() }
}

/** The luach's first dawn, which [Dawn.DEGREES_16_1] reads too. */
internal val FIRST_DAWN = Shita("16.1-degrees") { it.alos16Point1Degrees }

/**
 * The luach times: the times shown, which the calendar does not count by, in the order of the day, each with its
 * shitos. The only list (ADR 0042); the calendar's own times are in [TimeRules].
 */
enum class LuachZman(
    val key: String,
    vararg shitos: Shita,
) {
    DAWN("dawn", FIRST_DAWN, Shita("72-minutes") { it.alos72Minutes }),
    MIDDAY("midday", Shita("chatzos") { it.chatzosHayom }),
    ;

    val shitos: List<Shita> = shitos.toList()

    /** The shita of a time that has one alone: a switch among the settings, where more open a card; else null. */
    val only: Shita? get() = shitos.singleOrNull()

    /** The shitos on until she chooses: the first, which the Zmanim page always showed. */
    val starting: List<Shita> get() = shitos.take(1)
}

/** How a shita is measured, for its label: the sun's depression, or minutes from sunrise or sunset. */
sealed interface Measure {
    data class Degrees(
        val degrees: Double,
    ) : Measure

    data class Minutes(
        val minutes: Int,
    ) : Measure
}

/** A luach time on one day by one shita; [at] is null where the sun does not reach that position. */
data class LuachTime(
    val zman: LuachZman,
    val shita: Shita,
    val at: Instant?,
)

/** How KosherKotlin says this time is measured (it says so without working the time out), in the app's terms. */
private fun Zman.DateBased.measure(): Measure? = definition.calculationMethod.measure()

/** A time a fixed amount before or after another, such as 72 minutes before sunrise, is measured by that amount. */
private fun ZmanCalculationMethod.measure(): Measure? =
    when (this) {
        is ZmanCalculationMethod.Degrees -> Measure.Degrees(degrees.toDouble().roundToTenth())
        is ZmanCalculationMethod.FixedDuration -> Measure.Minutes(duration.absoluteValue.inWholeMinutes.toInt())
        is ZmanCalculationMethod.Relationship -> relationship.calculation.measure()
        else -> null
    }
