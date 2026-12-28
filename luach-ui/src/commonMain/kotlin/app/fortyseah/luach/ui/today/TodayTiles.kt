package app.fortyseah.luach.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.parts.Tile
import app.fortyseah.design.parts.TileColors
import app.fortyseah.design.parts.TileMarks
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.parts.TileText
import app.fortyseah.design.res.span_two
import app.fortyseah.design.text.dafYomiBavliText
import app.fortyseah.design.text.dafYomiYerushalmiText
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.exactTimeText
import app.fortyseah.design.text.hebrewMonthName
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.luach.ui.TileShows
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.card_from
import app.fortyseah.luach.ui.res.card_until
import app.fortyseah.luach.ui.res.kiddush_levana_nights
import app.fortyseah.luach.ui.res.omer_begins
import app.fortyseah.luach.ui.res.omer_day
import app.fortyseah.luach.ui.res.tile_molad_of
import app.fortyseah.luach.ui.text.moladText
import app.fortyseah.luach.ui.text.omerText
import app.fortyseah.luach.ui.text.shortZmanName
import app.fortyseah.luach.ui.text.tefillahName
import app.fortyseah.luach.ui.text.tileName
import app.fortyseah.luach.ui.theme.SkyLight
import app.fortyseah.luach.ui.theme.cautionTile
import app.fortyseah.places.Place
import app.fortyseah.zmanim.ComingMolad
import app.fortyseah.zmanim.ComingParsha
import app.fortyseah.zmanim.DafYomi
import app.fortyseah.zmanim.DayBar
import app.fortyseah.zmanim.DayTefillah
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.NoTime
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.OmerToCome
import app.fortyseah.zmanim.SunriseToTheSecond
import app.fortyseah.zmanim.TileFact
import app.fortyseah.zmanim.TodayTile
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.isOccasional
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.res.zman_none
import app.fortyseah.zmanim.ui.text.awayText
import app.fortyseah.zmanim.ui.text.noTimeText
import app.fortyseah.zmanim.ui.text.timeNote
import kotlinx.coroutines.delay
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.Tile as TileKind
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** How his tiles look, as he set them. */
internal class TileLook(
    val size: TileSize,
    val shows: TileShows,
    val fades: Boolean,
    val lifts: Boolean,
)

/** One of his tiles, as it stands at [place] by the [clock]. */
@Composable
internal fun TodaysTile(
    tile: TodayTile,
    look: TileLook,
    place: Place,
    clock: () -> Instant,
    modifier: Modifier,
) {
    val fact = tile.fact
    val state = (fact as? ZmanFact)?.state
    val hasPassed = look.fades && state == ZmanState.PASSED
    val p = LocalPalette.current
    val colors =
        when {
            state == ZmanState.CAUTION -> cautionTile(dark = !p.tintedShadows)
            hasPassed -> TileColors(p.background, p.border, p.textMuted)
            look.lifts && tile.isNext -> TileColors(p.surface, p.accent, p.text, p.textMuted)
            else -> TileColors(p.surface, p.surfaceMuted, p.text, p.textMuted)
        }
    val icon = tile.placed.tile.icon
    val isWide = isWide(tile)
    val name = nameOf(tile, short = !isWide && (look.size == TileSize.SMALL || look.shows == TileShows.WORD))
    Tile(
        textOf(tile.placed.tile, fact, name, place, isShort = look.size != TileSize.LARGE, clock),
        TileMarks(icon, state == ZmanState.CAUTION, isOfAnotherDay(fact), tile.placed.isPinned),
        colors,
        look.size,
        modifier,
        // A wide tile has room for its name, and little else says what it is.
        isNamed = isWide || look.shows != TileShows.ICON,
        isSmaller = hasPassed,
        isWide = isWide,
        picture = (fact as? DayBar)?.let { { DayWindows(it, place) } },
    )
}

@Composable
private fun nameOf(
    tile: TodayTile,
    short: Boolean,
): String {
    val next = (tile.fact as? NextZman)?.zman?.zman ?: return tileName(tile.placed.tile, short)
    return if (short) shortZmanName(next.title) else zmanName(next.title)
}

internal fun isWide(tile: TodayTile): Boolean =
    tile.placed.tile is Widget && tile.placed.tile != Widget.NEXT_ZMAN &&
        tile.placed.tile != Widget.SUNRISE_TO_THE_SECOND

private fun isOfAnotherDay(fact: TileFact) =
    when (fact) {
        is ZmanFact -> fact.isOfAnotherDay
        is NextZman -> fact.zman.isOfAnotherDay
        is DayBar -> fact.isOfAnotherDay
        is SunriseToTheSecond -> fact.isOfAnotherDay
        else -> false
    }

@Composable
private fun textOf(
    tile: TileKind,
    fact: TileFact,
    name: String,
    place: Place,
    isShort: Boolean,
    clock: () -> Instant,
): TileText {
    val tz = place.timeZone
    val none = stringResource(ZmanimRes.string.zman_none)
    return when (fact) {
        is ZmanFact -> {
            zmanText(fact, name, place, isShort)
        }

        is NextZman -> {
            zmanText(fact.zman, name, place, isShort)
        }

        is OmerCount -> {
            val day = stringResource(Res.string.omer_day, fact.count.day.toString())
            TileText(name, day, omerText(fact.count))
        }

        is OmerToCome -> {
            TileText(name, note = stringResource(Res.string.omer_begins, shortDateText(fact.evening)))
        }

        is KiddushLevana -> {
            val (from, until) = fact.span
            val nights = fact.nightsLeft
            if (fact.tonight != null && nights != null) {
                val left = pluralStringResource(Res.plurals.kiddush_levana_nights, nights, nights.toString())
                TileText(name, left, until?.let { stringResource(Res.string.card_until, dateTimeText(it, tz)) })
            } else {
                TileText(name, note = from?.let { stringResource(Res.string.card_from, dateTimeText(it, tz)) })
            }
        }

        is DayBar -> {
            TileText(name)
        }

        is SunriseToTheSecond -> {
            val left by secondsUntil(fact.at, clock)
            TileText(
                name,
                exactTimeText(fact.at.toLocalDateTime(tz).time),
                left?.let {
                    stringResource(ZmanimRes.string.time_left_in, countdown(it))
                },
            )
        }

        is ComingParsha -> {
            TileText(name, parshaText(fact.parsha))
        }

        is ComingMolad -> {
            TileText(
                stringResource(Res.string.tile_molad_of, hebrewMonthName(fact.month)),
                note = moladText(fact.molad),
            )
        }

        is DafYomi -> {
            val isBavli = tile == Widget.DAF_YOMI_BAVLI
            TileText(name, (if (isBavli) dafYomiBavliText(fact.day) else dafYomiYerushalmiText(fact.day)) ?: none)
        }

        is NoTime -> {
            TileText(name, none, noTimeText(fact.sun))
        }
    }
}

@Composable
private fun zmanText(
    zman: ZmanFact,
    name: String,
    place: Place,
    isShort: Boolean,
): TileText {
    val at = zman.at
    val note =
        when {
            at == null -> timeNote(null, zman.date, place, zman.sun)
            zman.zman.isOccasional && zman.away?.let { it >= 1.days } == true -> weekdayText(zman.date.dayOfWeek)
            else -> awayText(zman, isShort)
        }
    return TileText(name, at?.let { timeText(it, place.timeZone) } ?: stringResource(ZmanimRes.string.zman_none), note)
}

/** How long until [at], read each second; null once it has come. */
@Composable
private fun secondsUntil(
    at: Instant,
    clock: () -> Instant,
) = produceState((at - clock()).takeIf { it.isPositive() }, at) {
    while (value != null) {
        delay(1.seconds)
        value = (at - clock()).takeIf { it.isPositive() }
    }
}

/** "5:32:10". */
private fun countdown(left: Duration): String =
    left.toComponents { hours, minutes, seconds, _ ->
        listOf(hours.toString(), minutes.toString().padStart(2, '0'), seconds.toString().padStart(2, '0'))
            .joinToString(":")
    }

/** The times of the day's tefillos on one line, with a mark for now, and each named under it. */
@Composable
private fun DayWindows(
    day: DayBar,
    place: Place,
) {
    val p = LocalPalette.current
    val isRtl = layoutIsRtl()
    val inks = day.windows.map { it.tefillah to color(inkOf(it.tefillah)) }.toMap()
    Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.PassedBar)
                .drawBehind {
                    // Krias Shema last, over the tefillah it is a part of.
                    day.windows.sortedByDescending { it.until - it.from }.forEach {
                        drawWindow(it.from, it.until, checkNotNull(inks[it.tefillah]), isRtl)
                    }
                    val now = if (isRtl) 1 - day.stretch.passed else day.stretch.passed
                    if (day.stretch.passed in NOW_SHOWS) drawNow(size.width * now, color(p.text))
                },
        )
        day.windows.forEach {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(Sizes.Dot).clip(CircleShape).background(checkNotNull(inks[it.tefillah])))
                val name = MaterialTheme.typography.labelMedium
                WholeWords(tefillahName(it.tefillah), name, color(p.text), Modifier.weight(1f), TextAlign.Start)
                val from = timeText(it.start, place.timeZone)
                val until = timeText(it.end, place.timeZone)
                val times = stringResource(DesignRes.string.span_two, from, until)
                Text(times, color = color(p.textMuted), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun inkOf(tefillah: DayTefillah): Int =
    when (tefillah) {
        DayTefillah.SHEMA -> LocalPalette.current.accent
        DayTefillah.SHACHARIS -> LocalPalette.current.textDisabled
        DayTefillah.MINCHA -> SkyLight.SUN
    }

private fun DrawScope.drawWindow(
    from: Float,
    until: Float,
    ink: Color,
    isRtl: Boolean,
) {
    val start = if (isRtl) 1 - until else from
    drawRect(ink, Offset(size.width * start, 0f), Size(size.width * (until - from), size.height))
}

private fun DrawScope.drawNow(
    x: Float,
    ink: Color,
) = drawLine(ink, Offset(x, -size.height / 2), Offset(x, size.height * 1.5f), Sizes.Mark.toPx())

/** Before its first window and after its last, now is not on the line. */
private val NOW_SHOWS = 0.001f..0.999f

/** What a tile is of, as a picture; the sun's own zmanim have one people know. */
internal val TileKind.icon: LineIcon
    get() =
        when (this) {
            Zman.SUNRISE, Widget.SUNRISE_TO_THE_SECOND -> LineIcon.SUNRISE

            Zman.CANDLE_LIGHTING -> LineIcon.CANDLES

            Zman.SUNSET -> LineIcon.SUNSET

            Zman.NIGHTFALL -> LineIcon.STARS

            Zman.HAVDALAH -> LineIcon.CANDLE

            LuachZman.DAWN -> LineIcon.DAWN

            LuachZman.MISHEYAKIR -> LineIcon.EYE

            LuachZman.LATEST_SHEMA -> LineIcon.SCROLL

            LuachZman.LATEST_SHACHARIS -> LineIcon.GLOSSARY

            LuachZman.MIDDAY -> LineIcon.NOON

            LuachZman.MINCHA_GEDOLAH -> LineIcon.AFTERNOON

            LuachZman.MINCHA_KETANAH -> LineIcon.LATE_AFTERNOON

            LuachZman.PLAG_HAMINCHA -> LineIcon.EVENING

            LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS -> LineIcon.STARS

            LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ -> LineIcon.MATZAH

            Widget.NEXT_ZMAN -> LineIcon.TIMER

            Widget.DAY_BAR -> LineIcon.CLOCK

            Widget.PARSHA -> LineIcon.TORAH

            Widget.OMER -> LineIcon.CALENDAR

            Widget.DAF_YOMI_BAVLI, Widget.DAF_YOMI_YERUSHALMI -> LineIcon.BOOK

            LuachZman.MIDNIGHT, LuachZman.EARLIEST_KIDDUSH_LEVANA, LuachZman.LATEST_KIDDUSH_LEVANA,
            Widget.MOLAD, Widget.KIDDUSH_LEVANA,
            -> LineIcon.MOON
        }
