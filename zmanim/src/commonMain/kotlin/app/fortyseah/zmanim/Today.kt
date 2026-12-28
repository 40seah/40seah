package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Instant

/** What he chose that Today goes by, beside the clock's own rules. */
data class TodayChoices(
    /** The shitos each luach time is by; none where it is off. */
    val shitos: Map<LuachZman, List<Shita>>,
    val chanukah: ChanukahLighting = ChanukahLighting.NIGHTFALL,
    /** The zmanim that may take the banner when they are next. */
    val mayLead: Set<DayZman> = StartingToday.MAY_LEAD,
    val tiles: List<PlacedTile> = StartingToday.TILES,
    /** The [BannerCard.coming] of each card he was shown. */
    val seen: Set<String> = emptySet(),
)

/** Everything the zmanim app's Today shows at one moment: [HalachicClock.today]'s answer (ADR 0139). */
data class Today(
    /** The day it is, which turns at nightfall, or at chatzos halaylah where no nightfall comes. */
    val day: CalendarDay,
    /** From nightfall until his alos. */
    val isNight: Boolean,
    val sun: SunKind,
    val sky: Sky,
    /** The day or the night on the banner's arc; null where the sun does not rise or set. */
    val arc: Arc?,
    /** In their fixed order, the next zman first. */
    val cards: List<BannerCard>,
    /** His tiles in the order he has them, without one whose zman is off or that only repeats the banner. */
    val tiles: List<TodayTile>,
) {
    /** The civil evening this day's night began on. */
    val evening: LocalDate get() = day.date.eveningBefore()

    /** Where in [cards] the one that leads is. */
    val leader: Int get() = cards.indexOfFirst { it.level == CardLevel.LEADS }
}

/** The part of the day, for the banner's sky. */
enum class Sky {
    NIGHT,

    /** From alos to netz. */
    DAWN,

    /** The hour after netz. */
    SUNRISE,
    DAY,

    /** The hour before shkiah. */
    SUNSET,

    /** From shkiah to tzeis. */
    DUSK,
}

/** A stretch from [from] to [until], each to the minute as it is told, and how much of it has [passed]: 0 to 1. */
data class Stretch(
    val from: Instant,
    val until: Instant,
    val passed: Float,
) {
    /** How much of it is over [at] a moment, which may be before it or after. */
    fun placeOf(at: Instant): Float = ((at - from) / (until - from)).toFloat()
}

/** The day from netz to shkiah, or the night from shkiah to netz. */
data class Arc(
    val isNight: Boolean,
    val stretch: Stretch,
    /** His tiles' zmanim that are on it. */
    val dots: List<ArcDot>,
    /** The moon's place in its month now, for the night's arc: 0 is the molad, a half is full. */
    val moon: Float,
)

/** A zman on the arc, [place] of the way along it. */
data class ArcDot(
    val place: Float,
    val hasPassed: Boolean,
    /** The next-zman card shows it. */
    val isNext: Boolean,
)

/** How much a card asks of him. */
enum class CardLevel {
    /** The banner opens on it. */
    LEADS,

    /** Its name is shown beside the dots, as he has not seen it since it came. */
    ANNOUNCED,

    QUIET,
}

/** A card of the banner. */
data class BannerCard(
    val matter: Matter,
    /** Names this coming of it, such as this month's Kiddush Levana, to remember that he saw it. */
    val coming: String,
    val level: CardLevel,
)

/** What a card tells. */
sealed interface Matter

/** What a tile tells. */
sealed interface TileFact

/** Where a zman stands by his own shita. */
enum class ZmanState {
    AHEAD,

    /** It is over by his shita, and a later one among the common shitos is still open. */
    CAUTION,
    PASSED,
}

/** A zman of one day by his shita. */
data class ZmanFact(
    val zman: DayZman,
    /** The civil date whose zman it is. */
    val date: LocalDate,
    /** Null where the zman has one way to work it out. */
    val shita: Shita?,
    /** To the minute; null where the sun gives none that day. */
    val at: Instant?,
    val state: ZmanState,
    /** How long until it, or since it, by the minutes of the clock; null without a time. */
    val away: Duration?,
    /** It is a time of a coming civil day, but for chatzos halaylah, which is tonight's. */
    val isOfAnotherDay: Boolean,
    /** How much later by the clock than the day before, less than nothing when earlier; null when it is not daily. */
    val change: Duration?,
    /** What the sun does that day, which says why there is no time. */
    val sun: SunKind,
) : TileFact

/** The zman he is to look at now: the soonest that may take the banner. */
data class NextZman(
    val zman: ZmanFact,
) : Matter,
    TileFact

/** The last times for chametz on Erev Pesach, each with how much of the day until it has passed. */
data class Chametz(
    val deadlines: List<Pair<ZmanFact, Stretch>>,
) : Matter

/** A fast that is on, or that comes next. */
data class Fast(
    val day: CalendarDay,
    val span: ToldSpan,
    /** It has begun: how much has passed, null where the sun gives one of its ends no time. */
    val stretch: Stretch?,
    val hasBegun: Boolean,
    /** Until it begins, or once it has, until it ends. */
    val left: Duration,
    /** The dawn it begins at; null for Tisha B'Av, which begins at shkiah. */
    val dawn: Shita?,
) : Matter {
    val at: Instant get() = checkNotNull(if (hasBegun) span.until else span.from)
}

/** Candles for Shabbos or Yom Tov, lit before shkiah. */
data class Candles(
    val zman: ZmanFact,
    /** The day of Shabbos or Yom Tov after which weekday comes again, and when that is. */
    val ends: CalendarDay,
    val endsAt: Instant?,
) : Matter

/** The candles of the next night of Chanukah, or of tonight. */
data class Chanukah(
    val night: Int,
    val candles: ChanukahCandles,
    val isTimeToLight: Boolean,
    /** Until they are lit, or since; null without a time. */
    val away: Duration?,
) : Matter

/** The Omer: the count of the day it is, and by day tonight's too. */
data class OmerCount(
    val count: Omer,
    val isNight: Boolean,
    /** Null at night, and on the last day. */
    val tonight: Omer?,
) : Matter,
    TileFact

/** The Omer when it is not counted: the evening it begins. */
data class OmerToCome(
    val evening: LocalDate,
) : TileFact

/** A month's Kiddush Levana by his shitos. */
data class KiddushLevana(
    val span: ToldSpan,
    /** The civil evenings of its nights, each with the moon's place in its month that night. */
    val nights: List<Pair<LocalDate, Float>>,
    /** Which of [nights] it is, or by day which comes; null before the first and after the last. */
    val tonight: Int?,
    /** It is the last night, or the day before it. */
    val isLast: Boolean,
    /** Until its time ends; null when it is not open now. */
    val left: Duration?,
) : Matter,
    TileFact {
    /** Tonight's among them. */
    val nightsLeft: Int? get() = tonight?.let { nights.size - it }
}

/** Vesein Tal Umatar, first said at Maariv of this civil [evening]. */
data class VeseinTalUmatar(
    val evening: LocalDate,
    val isTonight: Boolean,
) : Matter

/** A molad as it is announced, by Yerushalayim's mean time. */
data class Molad(
    /** The civil day it is on, or where it [isAtNight] the evening that night began on. */
    val date: LocalDate,
    /** From 6 PM to 6 AM, as the molad's day and night are counted. */
    val isAtNight: Boolean,
    val time: LocalTime,
    val chalakim: Int,
)

/** The month that is announced on Shabbos Mevorchim. */
data class ShabbosMevorchim(
    val shabbos: LocalDate,
    /** A date in the coming month, for its name. */
    val month: HebrewLocalDate,
    /** One day, or two. */
    val roshChodesh: List<LocalDate>,
    val molad: Molad,
    /** From that Shabbos to Rosh Chodesh, the moon's place in its month by day. */
    val moons: List<Pair<LocalDate, Float>>,
    /** Which of [moons] is the day of the molad, whose night begins at 6 PM as it is announced; null if none is. */
    val moladDay: Int?,
) : Matter

/** When each of a day's tefillos can be said, on one line. */
data class DayBar(
    val windows: List<DayWindow>,
    /** From the first window to the end of the last, with [Stretch.passed] at nothing before it and 1 after it. */
    val stretch: Stretch,
    val isOfAnotherDay: Boolean,
) : TileFact

/** What a [DayWindow] is for. */
enum class DayTefillah { SHEMA, SHACHARIS, MINCHA }

/** A stretch of the day for [tefillah], [from] and [until] parts of the way along the bar. */
data class DayWindow(
    val tefillah: DayTefillah,
    val start: Instant,
    val end: Instant,
    val from: Float,
    val until: Float,
)

/** Netz to the second, for who davens by it: the one time that is not rounded. */
data class SunriseToTheSecond(
    val at: Instant,
    val isOfAnotherDay: Boolean,
) : TileFact

/** The parsha of the Shabbos that comes. */
data class ComingParsha(
    val parsha: JewishCalendar.Parsha,
) : TileFact

/** The molad of the coming month, as [ShabbosMevorchim] has it. */
data class ComingMolad(
    val month: HebrewLocalDate,
    val molad: Molad,
) : TileFact

/** The daf of the [day], by its own names. */
data class DafYomi(
    val day: CalendarDay,
) : TileFact

/** A widget whose times the sun does not give that day, with what it does. */
data class NoTime(
    val sun: SunKind,
) : TileFact

/** A tile with what it shows now. */
data class TodayTile(
    val placed: PlacedTile,
    val fact: TileFact,
    /** It is the next zman, while another card leads the banner. */
    val isNext: Boolean,
)
