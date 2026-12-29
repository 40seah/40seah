package app.fortyseah.luach.ui.model

import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.chanukah_after_shabbos
import app.fortyseah.luach.ui.res.chanukah_before_shabbos
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_nightfall
import app.fortyseah.luach.ui.res.chanukah_sunset
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CHAZON_ISH_MINUTES
import app.fortyseah.zmanim.ChanukahCandles
import app.fortyseah.zmanim.ChanukahEvening
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.TwilightRule.MinutesAfterSunset
import app.fortyseah.zmanim.chanukahLitOn
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.ZmanRow
import kotlinx.datetime.LocalDate

/** "At tzeis", "20 minutes after shkiah": when this has the candles lit. */
internal val ChanukahLighting.how: How
    get() =
        when (this) {
            ChanukahLighting.NIGHTFALL -> How.InWords(Res.string.chanukah_nightfall)
            ChanukahLighting.TWENTY_MINUTES_AFTER_SUNSET -> How.AfterSunset(MinutesAfterSunset(CHAZON_ISH_MINUTES))
            ChanukahLighting.SUNSET -> How.InWords(Res.string.chanukah_sunset)
        }

/** How the time of these candles is found, by [lighting] or as Shabbos has it. */
internal fun ChanukahCandles.how(lighting: ChanukahLighting): How =
    when (evening) {
        ChanukahEvening.BEFORE_SHABBOS -> How.InWords(Res.string.chanukah_before_shabbos)
        ChanukahEvening.AFTER_SHABBOS -> How.InWords(Res.string.chanukah_after_shabbos)
        ChanukahEvening.WEEKDAY -> lighting.how
    }

/** The row of the candles lit on the evening of [date], by [lighting] or as Shabbos has it; null on other days. */
internal fun chanukahRow(
    clock: HalachicClock,
    date: LocalDate,
    place: Place,
    lighting: ChanukahLighting,
): ZmanRow? {
    val candles = clock.chanukahLitOn(date, place, lighting) ?: return null
    return ZmanRow(Res.string.chanukah_candles, candles.at, candles.how(lighting))
}
