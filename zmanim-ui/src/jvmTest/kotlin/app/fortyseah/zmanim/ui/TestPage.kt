package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.offeredShitos
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.ui.model.zmanimDay
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Noon on [friday] in Brooklyn, when the tests look at the page and at the cards of its settings. */
internal val fridayNoon = Instant.parse("2026-12-11T17:00:00Z")
internal val friday = LocalDate(2026, 12, 11)

/** The Zmanim page of [day] in Brooklyn by [clock], with every time 40seah has when [full]; no tap does anything. */
@Composable
internal fun Page(
    day: LocalDate,
    full: Boolean,
    clock: HalachicClock = startingClock,
    modifier: Modifier = Modifier,
) = ZmanimScreen(
    brooklyn,
    day,
    0,
    { zmanimDay(it, brooklyn, clock, if (full) offeredShitos else emptyMap()) },
    fridayNoon,
    full,
    false,
    {},
    {},
    {},
    {},
    modifier,
)
