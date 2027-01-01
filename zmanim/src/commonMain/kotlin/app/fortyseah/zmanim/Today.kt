package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Instant

/** What the user chose that Today goes by, beside the clock's own rules. */
data class TodayChoices(
    /** The shitos each luach time is by; none where it is off. */
    val shitos: Map<LuachZman, List<Shita>>,
    val chanukah: ChanukahLighting,
    /** The zmanim that may take the banner when they are next. */
    val mayLead: Set<DayZman>,
    val tiles: List<PlacedTile>,
    /** The [BannerCard.coming] of each card the user was shown. */
    val seen: Set<String>,
)

/** Everything the zmanim app's Today shows at one moment: [HalachicClock.today]'s answer. */
data class Today(
    /** The day it is, which turns at nightfall, or at chatzos halaylah where no nightfall comes. */
    val day: CalendarDay,
    /** From nightfall until alos. */
    val isNight: Boolean,
    /** Shabbos or Yom Tov, on a night that comes in before it ends, as the user's tzeis can; else null. */
    val stillOn: RestEnd?,
    val sun: SunKind,
    val sky: Sky,
    /** The day or the night on the banner's arc; null where the sun does not rise or set. */
    val arc: Arc?,
    /** In their fixed order, the next zman first. */
    val cards: List<BannerCard>,
    /** The user's tiles in their order, without one whose zman is off or that only repeats the banner. */
    val tiles: List<TodayTile>,
    /** Those with the one that only repeats the banner too, for while it is on another card than the one that leads. */
    val tilesUnderAnother: List<TodayTile>,
) {
    /** The zman of the first card. */
    val next: ZmanFact get() = (cards.first().matter as NextZman).zman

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
    /** The zmanim of the user's tiles that are on it. */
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

/** How much a card asks of the user. */
enum class CardLevel {
    /** The banner opens on it. */
    LEADS,

    /** Its name is shown beside the dots, as it was not seen since it came. */
    ANNOUNCED,

    QUIET,
}

/** A card of the banner. */
data class BannerCard(
    val matter: Matter,
    /** Names this coming of it, such as this month's Kiddush Levana, to remember that it was seen. */
    val coming: String,
    val level: CardLevel,
)

/** What a card tells. */
sealed interface Matter

/** The end of Shabbos or Yom Tov: of which [day], and when; null where the sun gives none. */
data class RestEnd(
    val day: CalendarDay,
    val at: Instant?,
)

/** What a tile tells. */
sealed interface TileFact {
    /** It is of a coming civil day. */
    val isOfAnotherDay: Boolean get() = false
}

/** Where a zman stands by the user's own shita. */
enum class ZmanState {
    AHEAD,

    /** It is over by that shita, and a later one among the common shitos is still open. */
    CAUTION,
    PASSED,
}

/** A last time that is still open by [shita], [until] then. */
data class OpenShita(
    val shita: Shita,
    val until: Instant,
)

/** A zman of one day by the user's shita. */
data class ZmanFact(
    val zman: DayZman,
    /** The civil date whose zman it is. */
    val date: LocalDate,
    /** Null where the zman has one way to work it out. */
    val shita: Shita?,
    /** To the minute; null where the sun gives none that day. */
    val at: Instant?,
    /** The sun reaches it; or chatzos halaylah, which no shita of the zman gives, stands in its place. */
    val isReached: Boolean,
    val state: ZmanState,
    /** Where it is [ZmanState.CAUTION], the first of the common shitos that are still open. */
    val openBy: OpenShita?,
    /** How long until it, or since it, by the minutes of the clock; null without a time. */
    val away: Duration?,
    /** But not for chatzos halaylah, which is tonight's. */
    override val isOfAnotherDay: Boolean,
    /** How much later by the clock than the day before, less than nothing when earlier; null when it is not daily. */
    val change: Duration?,
    /** What the sun does that day, which says why there is no time. */
    val sun: SunKind,
) : TileFact {
    /** It is by one of several shitos. */
    val hasChoice: Boolean get() = shita != null && zman.only == null

    /** Until when it can still be made; null once it is over, or without a time. */
    val openUntil: Instant? get() = if (state == ZmanState.AHEAD) at else openBy?.until
}

/** The zman to look at now: the soonest that may take the banner. */
data class NextZman(
    val zman: ZmanFact,
) : Matter,
    TileFact {
    override val isOfAnotherDay: Boolean get() = zman.isOfAnotherDay
}

/** The last times for chametz on Erev Pesach, each with how much of the day until it has passed. */
data class Chametz(
    val deadlines: List<Pair<ZmanFact, Stretch>>,
) : Matter {
    /** The one that is over first; null once none is open. */
    val soonest: ZmanFact? get() = deadlines.map { (zman, _) -> zman }.firstToEnd { it.openUntil }
}

/** A fast that is on, or that comes next. */
data class Fast(
    val day: CalendarDay,
    val span: ToldSpan,
    /** It has begun: how much has passed, null where the sun gives its beginning or its end no time. */
    val stretch: Stretch?,
    /** It has begun, or the sun gives no time for when it does. */
    val hasBegun: Boolean,
    /** Until it begins, or once it has, until it ends; null where the sun gives its end no time. */
    val left: Duration?,
    /** The dawn it begins at; null for Tisha B'Av, which begins at shkiah, and where the sun does not go so low. */
    val dawn: Shita?,
) : Matter {
    /** When it begins, or once it has, when it ends; null where the sun gives its end no time. */
    val at: Instant? get() = if (hasBegun) span.until else span.from
}

/** Candles for Shabbos or Yom Tov, lit before shkiah. */
data class Candles(
    val zman: ZmanFact,
    /** They are for Shabbos; else for Yom Tov. */
    val isForShabbos: Boolean,
    /** When weekday comes again. */
    val ends: RestEnd,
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

/** A month's Kiddush Levana by the user's shitos. */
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
    override val isOfAnotherDay: Boolean,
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
    override val isOfAnotherDay: Boolean,
) : TileFact

/** The parsha of the Shabbos it is, or of the one to come. */
data class ComingParsha(
    val parsha: JewishCalendar.Parsha,
) : TileFact

/** The molad of the coming month, as [ShabbosMevorchim] has it. */
data class ComingMolad(
    val month: HebrewLocalDate,
    val molad: Molad,
) : TileFact

/** The [day]'s piece of the [limud]. */
data class DailyReading(
    val day: CalendarDay,
    val limud: Limud,
    override val isOfAnotherDay: Boolean,
) : TileFact

/** A widget whose times the sun does not give that day, with what it does. */
data class NoTime(
    val sun: SunKind,
) : TileFact

/** A tile with what it shows now. */
data class TodayTile(
    val placed: PlacedTile,
    val fact: TileFact,
    /** It is the first zman to come of all the tiles, while the banner is on another matter. */
    val isNext: Boolean,
) {
    /** The zman it shows, if it is of one. */
    val zman: ZmanFact? get() = (fact as? NextZman)?.zman ?: fact as? ZmanFact
}
