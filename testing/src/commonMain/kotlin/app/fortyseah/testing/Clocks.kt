package app.fortyseah.testing

import app.fortyseah.places.Place
import app.fortyseah.zmanim.Dawn
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A clock by the starting rules, for a test that works a time or a date out itself. */
val startingClock = HalachicClock()

/** A clock with the Baal HaTanya's times in degrees: nightfall at 6°, Shabbos ending at 8.5° and dawn at 16.9°. */
val chabadClock =
    HalachicClock(
        TimeRules(
            nightfall = TwilightRule.DegreesBelowHorizon(6.0),
            havdalah = TwilightRule.DegreesBelowHorizon(8.5),
            dawn = Dawn.DEGREES_16_9,
        ),
    )

/** A clock with nightfall at 8.5°. */
val degreesClock = HalachicClock(TimeRules(nightfall = TwilightRule.DegreesBelowHorizon(8.5)))

/** When the Shabbos or Yom Tov whose daytime is [date] ends at [place]. */
fun HalachicClock.restEnd(
    date: LocalDate,
    place: Place = TestPlaces.brooklyn,
): Instant = restWindows(date, date, place).single().end
