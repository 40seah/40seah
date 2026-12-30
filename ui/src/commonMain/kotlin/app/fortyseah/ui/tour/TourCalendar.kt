package app.fortyseah.ui.tour

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.LocalStore
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.shell.MadeUp
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.Flag
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

/** When what is made up happens, where the hour does not matter. */
internal val AFTERNOON = LocalTime(15, 0)

/**
 * The tour's made-up calendar: the app's own model over [driver], a database of its own, by [rules], at a moment the
 * tour moves; its pages move as [slides], her phone's [Platform.pagesSlide], says. The engine names all days but one.
 */
@Stable
internal class TourCalendar(
    private val driver: SqlDriver,
    rules: HalachicSettings,
    slides: Boolean,
) : AutoCloseable {
    /** The moment the pages are drawn at, and the model's clock. */
    var now: Instant by mutableStateOf(MadeUp.at(SIGHTING, MORNING))
        private set

    /** The day [findOnah] found, and which Why on its card is that onah's. */
    var onahDay: LocalDate? = null
        private set
    var onahWhy: Int = 0
        private set

    private val clock = MadeUp.clock { now }

    private val store =
        LocalStore(driver, clock).apply {
            settings.saveHalachic(rules)
        }

    val model =
        AppModel(
            store,
            object : Platform {
                override val pagesSlide = slides
            },
            clock,
            // Not the phone's own, which a made-up calendar never reaches.
            phone = null,
        ).apply {
            locations.chooseDefaultPlace(MadeUp.CITY)
            settings.setAutoSaveSeconds(COUNTDOWN_SECONDS)
            // Hints for a first look at the app, not at the tour.
            setFlag(Flag.TERMS_HINTED, true)
            setFlag(Flag.CALENDAR_STRIP_HINTED, true)
        }

    init {
        record(Action.SIGHTING)
    }

    /** Records [action] now, with no page in between. */
    fun record(action: Action) {
        model.entry.press(action)
        model.entry.saveNow()
    }

    /** To the afternoon of the first day her minhag allows a hefsek. */
    fun toHefsekDay() = moveTo(line<StatusLine.EarliestHefsek>()!!.date, AFTERNOON)

    fun nextDay() = moveTo(today().date.plusDays(1), AFTERNOON)

    /** To nightfall of mikvah night, from any of the seven days, its own day too. */
    fun toMikvahNight() {
        line<StatusLine.MikvahNight>()?.let { moveTo(it.date, AFTERNOON) }
        now = line<StatusLine.AfterNightfall>()!!.at
    }

    /** Finds the next onah beinonis, by day, which the calendar shades across its square. */
    fun findOnah() {
        onahDay = model.calendar.nextOnahBeinonis(now)
        val reasons =
            onahDay
                ?.let { model.calendar.day(it, now) }
                ?.onahs
                .orEmpty()
                .filter { it.why.isNotEmpty() }
        onahWhy = reasons.indexOfFirst { it.onah == Onah.DAY }
    }

    override fun close() = driver.close()

    private fun today() = model.calendar.today(now)!!

    private inline fun <reified T : StatusLine> line(): T? = today().view.lines.firstNotNullOfOrNull { it as? T }

    private fun moveTo(
        date: LocalDate,
        time: LocalTime,
    ) {
        now = MadeUp.at(date, time)
    }

    private companion object {
        /** A Sunday from which, by every minhag, no Shabbos or Yom Tov falls on the hefsek or on mikvah night. */
        val SIGHTING = LocalDate(2027, 5, 2)

        val MORNING = LocalTime(10, 0)

        /** A short countdown, whatever hers is. */
        const val COUNTDOWN_SECONDS = 3
    }
}
