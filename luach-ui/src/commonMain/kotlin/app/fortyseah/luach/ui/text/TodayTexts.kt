package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayDateText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.day_mincha
import app.fortyseah.luach.ui.res.day_shacharis
import app.fortyseah.luach.ui.res.day_shema
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.molad_at
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.res.omer_days
import app.fortyseah.luach.ui.res.omer_weeks
import app.fortyseah.luach.ui.res.this_and_that
import app.fortyseah.luach.ui.res.tile_daf_bavli
import app.fortyseah.luach.ui.res.tile_daf_yerushalmi
import app.fortyseah.luach.ui.res.tile_day_bar
import app.fortyseah.luach.ui.res.tile_molad
import app.fortyseah.luach.ui.res.tile_next_zman
import app.fortyseah.luach.ui.res.tile_parsha
import app.fortyseah.luach.ui.res.tile_sunrise_second
import app.fortyseah.zmanim.DayTefillah
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.Molad
import app.fortyseah.zmanim.Omer
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.text.howText
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "3 weeks and 4 days". */
@Composable
internal fun omerText(count: Omer): String {
    val weeks = pluralStringResource(Res.plurals.omer_weeks, count.weeks, count.weeks.toString())
    val days = pluralStringResource(Res.plurals.omer_days, count.days, count.days.toString())
    return when {
        count.weeks == 0 -> days
        count.days == 0 -> weeks
        else -> stringResource(Res.string.this_and_that, weeks, days)
    }
}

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
        Widget.DAF_YOMI_BAVLI -> stringResource(Res.string.tile_daf_bavli)
        Widget.DAF_YOMI_YERUSHALMI -> stringResource(Res.string.tile_daf_yerushalmi)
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

/** The times of [day] as a text to send: its date and place, then a line for each with how it is found. */
@Composable
internal fun shareText(day: ZmanimDay): String {
    val head = listOf(weekdayDateText(day.date), hebrewDateText(day.hebrewDate), placeName(day.place))
    val lines =
        day.rows.mapNotNull { row ->
            val at = row.at ?: return@mapNotNull null
            // A time after 12 AM names its own date.
            val time =
                if (day.place.dateOf(at) == day.date) {
                    timeText(at, day.place.timeZone)
                } else {
                    dateTimeText(at, day.place.timeZone)
                }
            dateLineOrNull(listOfNotNull("${zmanName(row.title)}: $time", row.how?.let { howText(it) }))
        }
    return (listOf(dateLineText(head)) + lines).joinToString("\n")
}
