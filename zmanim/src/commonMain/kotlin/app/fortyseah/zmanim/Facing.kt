package app.fortyseah.zmanim

import app.fortyseah.places.Place
import io.github.kdroidfilter.kosherkotlin.util.GeoLocation
import kotlin.math.roundToInt

/** How the direction of Yerushalayim is worked out from far away (ADR 0157). Phones store its [key]. */
enum class Line(
    val key: String,
) {
    /** One direction the whole way, as on a map. */
    BY_THE_MAP("map"),

    /** Straight over the globe. */
    SHORTEST("shortest"),
}

/** What the compass points out. Phones store its [key]. */
enum class Mark(
    val key: String,
) {
    MIZRACH("mizrach"),
    YERUSHALAYIM("yerushalayim"),
}

/** What the user chose for the compass: the [line], and the [large] mark, null for the one that goes by his place. */
data class FacingChoice(
    val line: Line = Line.BY_THE_MAP,
    val large: Mark? = null,
)

/** Where a place is, for which way one faces there; [YERUSHALAYIM] is the city and what is right beside it. */
enum class Whereabouts { ABROAD, ERETZ_YISROEL, YERUSHALAYIM }

/** Which way one faces for davening from a place, in degrees from true north, clockwise. */
data class Facing(
    val whereabouts: Whereabouts,
    /** Null in Yerushalayim, and where the line has no answer: nearly opposite it on the globe. */
    val yerushalayim: Double?,
    /** The mark to show large; in Eretz Yisroel there is only Yerushalayim. */
    val large: Mark,
) : TileFact {
    /** What there is to point out here, the [large] mark first. */
    val marks: List<Mark>
        get() =
            when (whereabouts) {
                Whereabouts.ABROAD -> listOf(large) + (Mark.entries - large)
                Whereabouts.ERETZ_YISROEL -> listOf(large)
                Whereabouts.YERUSHALAYIM -> emptyList()
            }

    /** The direction of the [mark]. */
    fun degreesOf(mark: Mark): Double? = if (mark == Mark.MIZRACH) CompassPoint.EAST.degrees else yerushalayim
}

/** The eight directions a compass names, clockwise. */
enum class CompassPoint {
    NORTH,
    NORTHEAST,
    EAST,
    SOUTHEAST,
    SOUTH,
    SOUTHWEST,
    WEST,
    NORTHWEST,
    ;

    val degrees: Double get() = ordinal * DEGREES_OF_A_POINT
}

/** The direction nearest to that many [degrees] clockwise from north, however often around. */
fun compassPoint(degrees: Double): CompassPoint =
    CompassPoint.entries[(degrees / DEGREES_OF_A_POINT).roundToInt().mod(CompassPoint.entries.size)]

/** The degrees of a full turn. */
const val FULL_CIRCLE: Double = 360.0

/** Which way one faces here, by the user's [choice]. */
fun Place.facing(choice: FacingChoice): Facing {
    val here = geoLocation()
    if (inIsrael) {
        if (here.getGeodesicDistance(MIDDLE_OF_THE_CITY) < CITY_METERS) {
            return Facing(Whereabouts.YERUSHALAYIM, yerushalayim = null, large = Mark.YERUSHALAYIM)
        }
        return Facing(Whereabouts.ERETZ_YISROEL, here.toYerushalayim(Line.BY_THE_MAP), Mark.YERUSHALAYIM)
    }
    // By the map whatever the line is, so that picking a line never turns the marks around.
    val isWest = here.toYerushalayim(Line.BY_THE_MAP)?.let { it in WEST_OF_ERETZ_YISROEL } == true
    val starts = if (isWest) Mark.MIZRACH else Mark.YERUSHALAYIM
    return Facing(Whereabouts.ABROAD, here.toYerushalayim(choice.line), choice.large ?: starts)
}

/** Null where the library finds no answer. */
private fun GeoLocation.toYerushalayim(line: Line): Double? =
    when (line) {
        Line.BY_THE_MAP -> getRhumbLineBearing(MAKOM_HAMIKDASH)
        Line.SHORTEST -> getGeodesicInitialBearing(MAKOM_HAMIKDASH)
    }.takeUnless { it.isNaN() }?.mod(FULL_CIRCLE)

private const val DEGREES_OF_A_POINT = 45.0

/** The directions Yerushalayim has from a place west of it, but for where it is almost straight north (ADR 0157). */
private val WEST_OF_ERETZ_YISROEL = 22.5..180.0

/** Yerushalayim, where no direction would be right, since a phone's place is known to about two kilometers (ADR 0157). */
private val MIDDLE_OF_THE_CITY = Place(31.7820, 35.2220, "Asia/Jerusalem").geoLocation()
private const val CITY_METERS = 7_000.0

/** The Dome of the Rock on the map, where the Even HaShesiyah is held to be; no sefer is cited for the point. */
private val MAKOM_HAMIKDASH = Place(31.7780, 35.2354, "Asia/Jerusalem").geoLocation()
