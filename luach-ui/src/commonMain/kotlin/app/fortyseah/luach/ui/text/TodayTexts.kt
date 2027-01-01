package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.named
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.shortWeekdayText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayDateText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.weekdayTimeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.allStringResources
import app.fortyseah.luach.ui.res.card_from_date
import app.fortyseah.luach.ui.res.card_until
import app.fortyseah.luach.ui.res.day_mincha
import app.fortyseah.luach.ui.res.day_shacharis
import app.fortyseah.luach.ui.res.day_shema
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.kiddush_levana_nights
import app.fortyseah.luach.ui.res.molad_at
import app.fortyseah.luach.ui.res.omer_and_days
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.res.omer_days
import app.fortyseah.luach.ui.res.omer_weeks
import app.fortyseah.luach.ui.res.shabbos_ends
import app.fortyseah.luach.ui.res.tile_day_bar
import app.fortyseah.luach.ui.res.tile_molad
import app.fortyseah.luach.ui.res.tile_next_zman
import app.fortyseah.luach.ui.res.tile_parsha
import app.fortyseah.luach.ui.res.tile_sunrise_second
import app.fortyseah.luach.ui.res.yom_tov_ends
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.DayTefillah
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.Limud
import app.fortyseah.zmanim.Molad
import app.fortyseah.zmanim.Omer
import app.fortyseah.zmanim.OpenShita
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.noTimeText
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.text.timeOrDash
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The day it is: "Monday, Dec 28"; at night "Monday night", or while a rest is still on, when it ends. */
@Composable
internal fun dayText(
    today: Today,
    tz: TimeZone,
): String =
    today.stillOn?.let { restEndText(it.day, timeText(checkNotNull(it.at), tz)) }
        ?: if (today.isNight) nightText(today.evening) else weekdayDateText(today.day.date)

/** "3 weeks and 4 days". */
@Composable
internal fun omerText(count: Omer): String {
    val weeks = pluralStringResource(Res.plurals.omer_weeks, count.weeks, count.weeks.toString())
    return when {
        count.weeks == 0 -> pluralStringResource(Res.plurals.omer_days, count.days, count.days.toString())
        count.days == 0 -> weeks
        else -> "$weeks ${pluralStringResource(Res.plurals.omer_and_days, count.days, count.days.toString())}"
    }
}

/** When Shabbos or Yom Tov, whichever [day] is, is over: "Shabbos ends: 8:42 PM". */
@Composable
internal fun restEndText(
    day: CalendarDay,
    at: String,
): String = stringResource(if (day.isShabbos) Res.string.shabbos_ends else Res.string.yom_tov_ends, at)

/** The day on which a Yom Tov begins or ends, "Wed"; null for a [plainShabbos]. */
@Composable
internal fun restDayText(
    at: Instant?,
    plainShabbos: Boolean,
    tz: TimeZone,
): String? = at?.takeIf { !plainShabbos }?.let { shortWeekdayText(it.toLocalDateTime(tz).dayOfWeek) }

/** When a Shabbos or Yom Tov begins or ends: "4:21 PM", and "Wed 4:21 PM" unless it is a [plainShabbos]. */
@Composable
internal fun restTimeText(
    at: Instant?,
    plainShabbos: Boolean,
    tz: TimeZone,
): String = if (at == null || plainShabbos) timeOrDash(at, tz) else weekdayTimeText(at, tz)

/** It is of some days only and comes a day from now or later, so its time needs its day. */
internal val ZmanFact.isDaysAway: Boolean get() = zman.isOccasional && away?.let { it >= 1.days } == true

/** What a time that is over by his shita alone is still open by: "Until 9:36 AM · Ba'al HaTanya". */
@Composable
internal fun openText(
    open: OpenShita,
    tz: TimeZone,
): String = dateLineText(stringResource(Res.string.card_until, timeText(open.until, tz)), shitaText(open.shita))

/** "From Thursday, May 13, 9:12 PM": when the time of [month] begins; null without one. */
@Composable
internal fun fromText(
    month: KiddushLevana,
    tz: TimeZone,
): String? = month.span.from?.let { stringResource(Res.string.card_from_date, dateTimeText(it, tz)) }

/** "Until Friday, May 21, 1:32 AM": when it ends; null without one. */
@Composable
internal fun untilText(
    month: KiddushLevana,
    tz: TimeZone,
): String? = month.span.until?.let { stringResource(Res.string.card_until, dateTimeText(it, tz)) }

/** "3 nights left"; null before the first and after the last. */
@Composable
internal fun nightsLeftText(month: KiddushLevana): String? =
    month.nightsLeft?.let { pluralStringResource(Res.plurals.kiddush_levana_nights, it, it.toString()) }

/** The weekday of a civil [date], or what people call its evening where it [isMotzeiShabbos]. */
@Composable
internal fun civilDayText(
    date: LocalDate,
    isMotzeiShabbos: Boolean,
): String = if (isMotzeiShabbos) nightText(date) else weekdayText(date.dayOfWeek)

/** A molad by its civil date: "Thursday, 11:55 PM + 5 chalakim". */
@Composable
internal fun moladText(molad: Molad): String =
    stringResource(
        Res.string.molad_at,
        civilDayText(molad.date, molad.isMotzeiShabbos),
        timeText(molad.time),
        molad.chalakim.toString(),
    )

/** What this tile is of; a zman by its short name when [short]. */
@Composable
internal fun tileName(
    tile: Tile,
    short: Boolean = false,
): String =
    when (tile) {
        is DayZman -> if (short) shortZmanName(tile.title) else zmanName(tile.title)
        Widget.NEXT_ZMAN -> stringResource(Res.string.tile_next_zman)
        Widget.DAY_BAR -> stringResource(Res.string.tile_day_bar)
        Widget.SUNRISE_TO_THE_SECOND -> stringResource(Res.string.tile_sunrise_second)
        Widget.PARSHA -> stringResource(Res.string.tile_parsha)
        Widget.MOLAD -> stringResource(Res.string.tile_molad)
        Widget.KIDDUSH_LEVANA -> stringResource(Res.string.kiddush_levana)
        Widget.OMER -> stringResource(Res.string.omer_count)
        is Limud -> stringResource(Res.allStringResources.named("tile_${tile.key}"))
    }

@Composable
internal fun tefillahName(tefillah: DayTefillah): String =
    stringResource(
        when (tefillah) {
            DayTefillah.SHEMA -> Res.string.day_shema
            DayTefillah.SHACHARIS -> Res.string.day_shacharis
            DayTefillah.MINCHA -> Res.string.day_mincha
        },
    )

/** "Shkiah: 4:36 PM". */
@Composable
internal fun namedTimeText(
    zman: StringResource,
    time: String,
): String = namedText(zmanName(zman), time)

/** "Molad: Thursday, 11:55 PM + 5 chalakim": what something is called, then what it is. */
internal fun namedText(
    name: String,
    text: String,
): String = "$name: $text"

/**
 * The times of [day] as a text to send: its date and place, what the sun does where that is out of the ordinary, then a
 * line for each with how it is found, or with why it has no time.
 */
@Composable
internal fun shareText(day: ZmanimDay): String {
    val head = listOf(weekdayDateText(day.date), hebrewDateText(day.hebrewDate), placeName(day.place))
    val lines =
        day.rows.map { row ->
            val at = row.at
            val time =
                when {
                    at == null -> noTimeText(day.sun)

                    day.place.dateOf(at) == day.date -> timeText(at, day.place.timeZone)

                    // A time after 12 AM names its own date.
                    else -> dateTimeText(at, day.place.timeZone)
                }
            dateLineText(
                listOfNotNull(namedTimeText(row.title, time), row.how?.takeIf { at != null }?.let { howText(it) }),
            )
        }
    return (listOfNotNull(dateLineText(head), sunLine(day)) + lines).joinToString("\n")
}
