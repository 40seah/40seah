package app.fortyseah.ui.tour

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.LocalStore
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.WhyLine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Flag
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The tour's made-up calendar: the app's own model over [driver], a database of its own, by [rules], at a moment the
 * tour moves. It begins with one sighting; every other day in it is one the engine names.
 */
@Stable
internal class TourCalendar(
    private val driver: SqlDriver,
    rules: HalachicSettings,
) {
    /** The moment the pages are drawn at, and the model's clock. */
    var now: Instant by mutableStateOf(at(SIGHTING, MORNING))
        private set

    private val clock =
        object : Clock {
            override fun now(): Instant = this@TourCalendar.now
        }

    private val store =
        LocalStore(driver, clock).apply {
            settings.saveHalachic(rules)
            settings.startsWithNone(true)
        }

    val model =
        AppModel(store, clock = clock).apply {
            chooseDefaultPlace(CITY)
            setAutoSaveSeconds(COUNTDOWN_SECONDS)
            // Hints for a first look at the app, not at the tour.
            setFlag(Flag.TERMS_HINTED, true)
            setFlag(Flag.CALENDAR_STRIP_HINTED, true)
        }

    init {
        record(Action.SIGHTING)
    }

    /** Records [action] now, with no page in between. */
    fun record(action: Action) {
        model.press(action)
        model.entry.submit()
    }

    /** To the afternoon of the first day her minhag allows a hefsek. */
    fun toHefsekDay() = moveTo(line<StatusLine.EarliestHefsek>()!!.date, AFTERNOON)

    fun nextDay() = moveTo(today().date.plusDays(1), AFTERNOON)

    /** To nightfall of mikvah night, from any of the seven days, its own day too. */
    fun toMikvahNight() {
        line<StatusLine.MikvahNight>()?.let { moveTo(it.date, AFTERNOON) }
        now = line<StatusLine.AfterNightfall>()!!.at
    }

    /**
     * The first day from now with an onah beinonis by day, the one the calendar shades across its square, and which of
     * its onahs that is, as its card lists them.
     */
    fun nextOnahBeinonis(): Pair<LocalDate, Int> =
        generateSequence(today().date) { it.plusDays(1) }.firstNotNullOf { date ->
            val which =
                model.day(date, now)!!.onahs.indexOfFirst { onah ->
                    onah.onah == Onah.DAY && onah.why.any { it is WhyLine.OnahBeinonis }
                }
            (date to which).takeIf { which >= 0 }
        }

    fun close() = driver.close()

    private fun today() = model.today(now)!!

    private inline fun <reified T : StatusLine> line(): T? = today().view.lines.firstNotNullOfOrNull { it as? T }

    private fun moveTo(
        date: LocalDate,
        time: LocalTime,
    ) {
        now = at(date, time)
    }

    companion object {
        val CITY = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")

        /** A Sunday from which, by every minhag, no Shabbat or Yom Tov falls on the hefsek or on mikvah night. */
        private val SIGHTING = LocalDate(2027, 5, 2)

        private val MORNING = LocalTime(10, 0)
        val AFTERNOON = LocalTime(15, 0)

        /** A short countdown, whatever hers is. */
        private const val COUNTDOWN_SECONDS = 3

        fun at(
            date: LocalDate,
            time: LocalTime,
        ): Instant = date.atTime(time).toInstant(CITY.timeZone)
    }
}
