package app.fortyseah.luach.ui.model

import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.chanukah_after_shabbos
import app.fortyseah.luach.ui.res.chanukah_before_shabbos
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_nightfall
import app.fortyseah.luach.ui.res.chanukah_sunset
import app.fortyseah.luach.ui.res.chanukah_twenty_minutes
import app.fortyseah.places.Place
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.chanukahLitOn
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.ZmanRow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/** "At tzeis": when this has the candles lit. */
internal val ChanukahLighting.title: StringResource
    get() =
        when (this) {
            ChanukahLighting.NIGHTFALL -> Res.string.chanukah_nightfall
            ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET -> Res.string.chanukah_twenty_minutes
            ChanukahLighting.SUNSET -> Res.string.chanukah_sunset
        }

/** The row of the candles lit on the evening of [date], by [lighting] or as Shabbos has it; null on other days. */
internal fun chanukahRow(
    clock: HalachicClock,
    date: LocalDate,
    place: Place,
    lighting: ChanukahLighting,
): ZmanRow? {
    val at = clock.chanukahLitOn(date, place, lighting) ?: return null
    val how =
        when {
            clock.lightsCandlesBeforeSunsetOn(date, place) -> Res.string.chanukah_before_shabbos
            clock.restDayEndingOn(date, place) != null -> Res.string.chanukah_after_shabbos
            else -> lighting.title
        }
    return ZmanRow(Res.string.chanukah_candles, at, How.InWords(how))
}
