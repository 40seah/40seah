package app.fortyseah.luach.ui.tour

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.luach.ui.Heading
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPhone
import app.fortyseah.luach.ui.LuachSetting
import app.fortyseah.luach.ui.PhoneCompass
import app.fortyseah.places.Place
import app.fortyseah.shell.MadeUp
import app.fortyseah.store.Store
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

/** The tour's made-up day: the app's own model over [driver], a database of its own, which stands still at [now]. */
internal class TourDay(
    private val driver: SqlDriver,
    val now: Instant,
) : AutoCloseable {
    val compass = TourCompass()

    private val clock = MadeUp.clock { now }

    val model =
        LuachModel(Store(driver, clock), clock).apply {
            phone = TourPhone(compass)
            locations.chooseDefaultPlace(MadeUp.CITY)
            // For a first look at the app, not at the tour.
            hint(LuachSetting.TODAY_STRIP_HINTED)?.invoke()
            // The banner names what is new by itself, which no Pause would hold.
            today(now, MadeUp.CITY, todays.seen).cards.forEach { todays.saw(it.coming) }
        }

    override fun close() = driver.close()
}

/** A phone with a compass and a way to share, neither of them his own, so that Today's pull-down is whole. */
private class TourPhone(
    override val compass: PhoneCompass,
) : LuachPhone {
    override val share: (String) -> Unit = {}
}

/** A compass that points where the tour turns it. */
internal class TourCompass : PhoneCompass {
    private val heading = MutableStateFlow(Heading(0f, isRough = false))

    fun turnTo(
        degrees: Float,
        isRough: Boolean = false,
    ) {
        heading.value = Heading(degrees, isRough)
    }

    override fun headings(place: Place) = heading
}
