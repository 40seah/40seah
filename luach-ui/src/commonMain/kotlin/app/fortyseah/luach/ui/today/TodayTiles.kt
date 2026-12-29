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
import app.fortyseah.design.parts.TileMarks
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.parts.TileText
import app.fortyseah.design.parts.TileTone
import app.fortyseah.design.res.day_number
import app.fortyseah.design.res.span_two
import app.fortyseah.design.text.countdownText
import app.fortyseah.design.text.exactTimeText
import app.fortyseah.design.text.hebrewMonthName
import app.fortyseah.design.text.nightDateText
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.readingText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.luach.ui.TileShows
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.compass_makom_hamikdash
import app.fortyseah.luach.ui.res.omer_begins
import app.fortyseah.luach.ui.res.tile_coming_day
import app.fortyseah.luach.ui.res.tile_molad_of
import app.fortyseah.luach.ui.res.tile_over
import app.fortyseah.luach.ui.res.tile_stays
import app.fortyseah.luach.ui.text.directionText
import app.fortyseah.luach.ui.text.fromText
import app.fortyseah.luach.ui.text.markName
import app.fortyseah.luach.ui.text.moladText
import app.fortyseah.luach.ui.text.nightsLeftText
import app.fortyseah.luach.ui.text.omerText
import app.fortyseah.luach.ui.text.tefillahName
import app.fortyseah.luach.ui.text.tileName
import app.fortyseah.luach.ui.text.untilText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.ComingMolad
import app.fortyseah.zmanim.ComingParsha
import app.fortyseah.zmanim.DailyReading
import app.fortyseah.zmanim.DayBar
import app.fortyseah.zmanim.DayTefillah
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.Facing
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.Limud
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
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.text.awayText
import app.fortyseah.zmanim.ui.text.noTimeText
import app.fortyseah.zmanim.ui.text.timeOrDash
import kotlinx.coroutines.delay
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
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

/** One of his tiles, as it stands at [place] by the [clock]. If it [isAlone], no other he has is of the same icon. */
@Composable
internal fun TodaysTile(
    tile: TodayTile,
    isAlone: Boolean,
    look: TileLook,
    place: Place,
    clock: () -> Instant,
    modifier: Modifier,
) {
    val fact = tile.fact
    val warns = tile.zman?.state == ZmanState.CAUTION
    val tone =
        when {
            warns -> TileTone.CAUTION
            look.fades && tile.zman?.state == ZmanState.PASSED -> TileTone.FADED
            look.lifts && tile.isNext -> TileTone.LIFTED
            else -> TileTone.PLAIN
        }
    val isWide = isWide(tile)
    // A wide tile has room for its name, and little else says what it is.
    val isNamed = isWide || look.shows != TileShows.ICON || !isAlone
    val isShort = !isWide && isNamed && (look.size == TileSize.SMALL || look.shows != TileShows.FULL_NAME)
    val name = tileName(tile.zman?.zman ?: tile.placed.tile, isShort)
    val marks =
        listOfNotNull(
            (LineIcon.COMING_DAY to Res.string.tile_coming_day).takeIf { fact.isOfAnotherDay },
            (LineIcon.TACK to Res.string.tile_stays).takeIf { tile.placed.isPinned },
            (LineIcon.WARNING to Res.string.tile_over).takeIf { warns },
        )
    Tile(
        textOf(fact, name, place, isShort = look.size != TileSize.LARGE, clock),
        TileMarks(tile.placed.tile.icon, marks.map { (icon, words) -> icon to stringResource(words) }),
        tone,
        look.size,
        isNamed,
        isWide,
        picture = (fact as? DayBar)?.let { { DayWindows(it, place) } },
        modifier,
    )
}

internal fun isWide(tile: TodayTile): Boolean =
    tile.placed.tile !is DayZman && tile.placed.tile != Widget.NEXT_ZMAN &&
        tile.placed.tile != Widget.SUNRISE_TO_THE_SECOND

@Composable
private fun textOf(
    fact: TileFact,
    name: String,
    place: Place,
    isShort: Boolean,
    clock: () -> Instant,
): TileText {
    val tz = place.timeZone
    return when (fact) {
        is ZmanFact -> {
            zmanText(fact, name, place, isShort)
        }

        is NextZman -> {
            zmanText(fact.zman, name, place, isShort)
        }

        is OmerCount -> {
            val day = stringResource(DesignRes.string.day_number, fact.count.day.toString())
            TileText(name, day, omerText(fact.count))
        }

        is OmerToCome -> {
            TileText(name, note = stringResource(Res.string.omer_begins, nightDateText(fact.evening)))
        }

        is KiddushLevana -> {
            val left = nightsLeftText(fact)
            TileText(name, left, if (left != null) untilText(fact, tz) else fromText(fact, tz))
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
                    stringResource(ZmanimRes.string.time_left_in, countdownText(it))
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

        is DailyReading -> {
            TileText(name, readingText(fact.day, fact.limud) ?: timeOrDash(null, tz), isUnderName = true)
        }

        is Facing -> {
            val shown = fact.marks.firstOrNull()
            TileText(
                name,
                shown?.let { markName(it) } ?: stringResource(Res.string.compass_makom_hamikdash),
                shown?.let { directionText(fact.degreesOf(it)) },
            )
        }

        is NoTime -> {
            TileText(name, timeOrDash(null, tz), noTimeText(fact.sun))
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
    val note =
        when {
            zman.at == null -> noTimeText(zman.sun)
            zman.zman.isOccasional && zman.away?.let { it >= 1.days } == true -> weekdayText(zman.date.dayOfWeek)
            else -> awayText(zman, isShort)
        }
    return TileText(name, timeOrDash(zman.at, place.timeZone), note)
}

/** How long until [at], read each second; null once it has come. */
@Composable
private fun secondsUntil(
    at: Instant,
    clock: () -> Instant,
) = produceState((at - clock()).takeIf { it.isPositive() }, at) {
    // Not only as it starts: the next day's netz takes the place of today's.
    do {
        value = (at - clock()).takeIf { it.isPositive() }
        delay(1.seconds)
    } while (value != null)
}

/** The times of the day's tefillos on one line, with a mark for now, and each named under it. */
@Composable
private fun DayWindows(
    day: DayBar,
    place: Place,
) {
    val p = LocalPalette.current
    val isRtl = layoutIsRtl()
    val inks = day.windows.associate { it.tefillah to color(inkOf(it.tefillah)) }
    Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.PassedBar)
                .drawBehind {
                    // Krias Shema last, over the tefillah it is a part of.
                    day.windows.sortedByDescending { it.until - it.from }.forEach {
                        drawWindow(it.from, it.until, inks.getValue(it.tefillah), isRtl)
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
                Box(Modifier.size(Sizes.Dot).clip(CircleShape).background(inks.getValue(it.tefillah)))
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
        DayTefillah.MINCHA -> LocalPalette.current.warning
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

            Widget.COMPASS -> LineIcon.COMPASS

            is Limud -> LineIcon.BOOK

            LuachZman.MIDNIGHT, LuachZman.EARLIEST_KIDDUSH_LEVANA, LuachZman.LATEST_KIDDUSH_LEVANA,
            Widget.MOLAD, Widget.KIDDUSH_LEVANA,
            -> LineIcon.MOON
        }
