package app.fortyseah.luach.ui.widget

import androidx.compose.runtime.Composable
import app.fortyseah.design.res.value_passed
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.weekdayTimeText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.shabbos_ends_name
import app.fortyseah.luach.ui.res.tile_coming_day
import app.fortyseah.luach.ui.res.tile_over
import app.fortyseah.luach.ui.res.widget_no_place
import app.fortyseah.luach.ui.res.yom_tov_ends_name
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.text.chipText
import app.fortyseah.luach.ui.text.dayText
import app.fortyseah.luach.ui.text.isDaysAway
import app.fortyseah.luach.ui.text.matterWords
import app.fortyseah.luach.ui.text.restDayText
import app.fortyseah.luach.ui.text.restTimeText
import app.fortyseah.luach.ui.text.shortZmanName
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.SkyInk
import app.fortyseah.luach.ui.today.icon
import app.fortyseah.places.Place
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.Chametz
import app.fortyseah.zmanim.Chanukah
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.ComingRest
import app.fortyseah.zmanim.Fast
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.ShabbosMevorchim
import app.fortyseah.zmanim.Sky
import app.fortyseah.zmanim.VeseinTalUmatar
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.text.timeOrDash
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** A zman as a widget has it: by its short name, with its time, or a dash where the sun gives none. */
data class FaceLine(
    val icon: LineIcon,
    val name: String,
    val time: String,
)

/** What the widget of the next zman says: the card that leads Today's banner. */
data class NextFace(
    val words: String,
    val short: String,
    /** Null for a fast, which the app has no picture of. */
    val icon: LineIcon?,
    /** The one thing to read, a time or words; a dash where the sun gives no time. */
    val figure: String,
    val chip: String?,
    /** Over by his shita alone: [figure] is struck through, and [line] says until when it is still open. */
    val isOver: Boolean,
    val line: String?,
    /** The city, as Today has it under its date, and [line] with it on one line. */
    val place: String,
    val lineAndPlace: String,
    /** The zman before it: its time says that it has passed, as it could be read as the one still to come. */
    val passed: FaceLine?,
    val after: FaceLine?,
    /** [after] is over by his shita alone, so its time has passed. */
    val afterIsOver: Boolean,
    val ink: SkyInk,
)

data class DayRow(
    /** The zman's own, which stays the same from day to day. */
    val key: String,
    val line: FaceLine,
    /** It is the next of his list, which need not be the banner's, and [chip] says how far it is. */
    val isNext: Boolean,
    val isPassed: Boolean,
    /** Over by his shita alone. */
    val isOver: Boolean,
    val isOfAnotherDay: Boolean,
    val chip: String?,
)

/** What the widget of the day's zmanim says. */
data class DayFace(
    /** As over Today: at night it is the night's name, and while Shabbos is still on, when it ends. */
    val date: String,
    val hebrewDate: String,
    /** [hebrewDate] and the city on one line, as under Today's date. */
    val dateAndPlace: String,
    val rows: List<DayRow>,
    /** What a screen reader says for the mark of a row that is of another day. */
    val comingDay: String,
    val ink: SkyInk,
)

/** Candle lighting or the end: a [line] with the day of a Yom Tov in its time, and the [day] and the [time] apart. */
data class FaceRest(
    val line: FaceLine,
    val day: String?,
    val time: String,
)

/** What the widget of Shabbos and Yom Tov says, always on the sky of sunset. */
data class RestFace(
    val title: String,
    /** The city, as Today has it. */
    val place: String,
    val candles: FaceRest,
    val candlesAreOver: Boolean,
    val ends: FaceRest,
    val ink: SkyInk,
)

/** What each of the home screen widgets says at one moment. */
class Faces(
    val next: NextFace,
    val day: DayFace,
    val rest: RestFace,
    /** What a screen reader says of a time struck through, as over by his shita alone. */
    val over: String,
    /** What a screen reader says of a time that has passed. */
    val passed: String,
)

/** Every widget's words, with the app's own names of the zmanim; null before he chose a city. */
@Composable
fun faces(
    glance: AtAGlance?,
    place: Place?,
    chanukah: ChanukahLighting,
): Faces? {
    if (glance == null || place == null) return null
    return OwnZmanNames {
        Faces(
            nextFace(glance, place, chanukah),
            dayFace(glance, place),
            restFace(glance.rest, place),
            over = stringResource(Res.string.tile_over),
            passed = stringResource(DesignRes.string.value_passed),
        )
    }
}

/** What every widget says before he chose a city, on the sky of sunset. */
class NoPlaceFace(
    val text: String,
    val ink: SkyInk,
)

@Composable
fun noPlaceFace() = NoPlaceFace(stringResource(Res.string.widget_no_place), SKY.getValue(Sky.SUNSET).inks())

@Composable
private fun nextFace(
    glance: AtAGlance,
    place: Place,
    chanukah: ChanukahLighting,
): NextFace {
    val today = glance.today
    val matter = today.cards[today.leader].matter
    val words = matterWords(matter, today, place, chanukah)
    val city = placeName(place)
    val line = words.stillOpen ?: words.lines.firstOrNull()
    val passed = glance.passed?.let { zmanLine(it, place.timeZone) }
    val hasPassed = stringResource(DesignRes.string.value_passed)
    return NextFace(
        words = words.title,
        short = words.short,
        icon = matter.icon,
        figure = words.figure ?: timeOrDash(words.at, place.timeZone),
        chip = words.chip,
        isOver = words.isOver,
        line = line,
        place = city,
        lineAndPlace = dateLineText(listOfNotNull(line, city)),
        passed = passed?.copy(time = dateLineText(passed.time, hasPassed)),
        after = glance.after?.let { zmanLine(it, place.timeZone) },
        afterIsOver = glance.after?.state == ZmanState.CAUTION,
        ink = SKY.getValue(today.sky).inks(words.isOver),
    )
}

@Composable
private fun dayFace(
    glance: AtAGlance,
    place: Place,
): DayFace {
    val today = glance.today
    val tz = place.timeZone
    val hebrewDate = hebrewDateText(today.day.hebrewDate)
    return DayFace(
        date = dayText(today, tz),
        hebrewDate = hebrewDate,
        dateAndPlace = dateLineText(hebrewDate, placeName(place)),
        rows =
            glance.zmanim.map {
                DayRow(
                    it.zman.key,
                    zmanLine(it, tz),
                    isNext = it == glance.next,
                    isPassed = it.state == ZmanState.PASSED,
                    isOver = it.state == ZmanState.CAUTION,
                    isOfAnotherDay = it.isOfAnotherDay,
                    chip = if (it == glance.next) chipText(it) else null,
                )
            },
        comingDay = stringResource(Res.string.tile_coming_day),
        ink = SKY.getValue(today.sky).inks(),
    )
}

@Composable
private fun restTime(
    at: Instant?,
    plainShabbos: Boolean,
    tz: TimeZone,
    line: @Composable (time: String) -> FaceLine,
) = FaceRest(line(restTimeText(at, plainShabbos, tz)), restDayText(at, plainShabbos, tz), timeOrDash(at, tz))

@Composable
private fun restFace(
    rest: ComingRest,
    place: Place,
): RestFace {
    val tz = place.timeZone
    val first = rest.days.first()
    val plainShabbos = rest.days.all { it.isShabbos }
    val candles = rest.candles
    val (last, end) = rest.ends
    val ends = stringResource(if (last.isShabbos) Res.string.shabbos_ends_name else Res.string.yom_tov_ends_name)
    // Before Yom Tov it is of the Yom Tov, though the Shabbos after it has a parsha.
    val parsha = rest.parsha.takeIf { first.isShabbos }
    return RestFace(
        title = parsha?.let { parshaText(it) } ?: holidayText(first).orEmpty(),
        place = placeName(place),
        candles = restTime(candles.at, plainShabbos, tz) { zmanLine(candles, it) },
        candlesAreOver = candles.state == ZmanState.PASSED,
        // The name of a Shabbos's end says its day already.
        ends = restTime(end, plainShabbos = last.isShabbos, tz) { FaceLine(LineIcon.STARS, ends, it) },
        ink = SKY.getValue(Sky.SUNSET).inks(),
    )
}

@Composable
private fun zmanLine(
    zman: ZmanFact,
    tz: TimeZone,
): FaceLine {
    val at = zman.at
    return zmanLine(zman, if (at != null && zman.isDaysAway) weekdayTimeText(at, tz) else timeOrDash(at, tz))
}

@Composable
private fun zmanLine(
    zman: ZmanFact,
    time: String,
) = FaceLine(zman.zman.icon, shortZmanName(zman.zman.title), time)

/** The picture the app has of it elsewhere, on a tile or on the calendar. */
private val Matter.icon: LineIcon?
    get() =
        when (this) {
            is NextZman -> zman.zman.icon
            is Candles -> zman.zman.icon
            is Chametz -> LineIcon.MATZAH
            is Chanukah -> LineIcon.MENORAH
            is OmerCount -> Widget.OMER.icon
            is KiddushLevana -> Widget.KIDDUSH_LEVANA.icon
            is Fast, is VeseinTalUmatar, is ShabbosMevorchim -> null
        }
