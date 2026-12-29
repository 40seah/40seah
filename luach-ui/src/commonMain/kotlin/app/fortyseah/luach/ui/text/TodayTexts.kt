package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayDateText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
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
import app.fortyseah.luach.ui.res.tile_amud_yomi
import app.fortyseah.luach.ui.res.tile_daf_bavli
import app.fortyseah.luach.ui.res.tile_daf_yerushalmi
import app.fortyseah.luach.ui.res.tile_day_bar
import app.fortyseah.luach.ui.res.tile_mishna_yomis
import app.fortyseah.luach.ui.res.tile_molad
import app.fortyseah.luach.ui.res.tile_next_zman
import app.fortyseah.luach.ui.res.tile_parsha
import app.fortyseah.luach.ui.res.tile_rambam_one
import app.fortyseah.luach.ui.res.tile_rambam_three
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
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.noTimeText
import app.fortyseah.zmanim.ui.text.shitaText
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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

/** A molad as it is announced: "Thursday night, 11:55 PM and 5 chalakim". */
@Composable
internal fun moladText(molad: Molad): String =
    stringResource(
        Res.string.molad_at,
        if (molad.isAtNight) nightText(molad.date) else weekdayText(molad.date.dayOfWeek),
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
        Limud.DAF_YOMI_BAVLI -> stringResource(Res.string.tile_daf_bavli)
        Limud.DAF_YOMI_YERUSHALMI -> stringResource(Res.string.tile_daf_yerushalmi)
        Limud.AMUD_YOMI -> stringResource(Res.string.tile_amud_yomi)
        Limud.MISHNA_YOMIS -> stringResource(Res.string.tile_mishna_yomis)
        Limud.RAMBAM_ONE_PEREK -> stringResource(Res.string.tile_rambam_one)
        Limud.RAMBAM_THREE_PERAKIM -> stringResource(Res.string.tile_rambam_three)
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
                listOfNotNull("${zmanName(row.title)}: $time", row.how?.takeIf { at != null }?.let { howText(it) }),
            )
        }
    return (listOfNotNull(dateLineText(head), sunLine(day)) + lines).joinToString("\n")
}
