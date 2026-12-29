package app.fortyseah.places

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** [tzId] is an IANA zone, never a fixed offset, so daylight saving works for any date. [label] is display only. */
data class Place(
    val latitude: Double,
    val longitude: Double,
    val tzId: String,
    val label: String? = null,
) {
    init {
        require(latitude in LATITUDES) { "Latitude must be in $LATITUDES, was $latitude" }
        require(longitude in LONGITUDES) { "Longitude must be in $LONGITUDES, was $longitude" }
        require(isValidTimeZoneId(tzId)) { "Not a known IANA time zone ID: $tzId" }
    }

    val timeZone: TimeZone get() = TimeZoneContext.System.get(ON_ISRAELS_CLOCK[tzId] ?: tzId)

    /** Whether it is in Eretz Yisrael, by its time zone: one-day Yom Tov, and Ateret Torah's zmanim there. */
    val inIsrael: Boolean get() = tzId in ISRAEL_TIME_ZONE_IDS

    /** The calendar date [instant] falls on here. */
    fun dateOf(instant: Instant): LocalDate = instant.toLocalDateTime(timeZone).date

    companion object {
        /** Time zone IDs in Eretz Yisrael; Asia/Hebron is the West Bank's (ADR 0033). */
        private val ISRAEL_TIME_ZONE_IDS: Set<String> =
            setOf("Asia/Jerusalem", "Asia/Tel_Aviv", "Israel", "Asia/Hebron")

        /** GeoNames puts East Jerusalem and towns near it in the West Bank's zone; they keep Israel's (ADR 0033). */
        val ON_ISRAELS_CLOCK: Map<String, String> = mapOf("Asia/Hebron" to "Asia/Jerusalem")

        /** GeoNames' country codes for Eretz Yisrael: Israel and the West Bank. */
        val ERETZ_YISRAEL_COUNTRIES: Set<String> = setOf("IL", "PS")

        /** Whether [id] names a region time zone the time zone database knows; fixed offsets are refused. */
        fun isValidTimeZoneId(id: String): Boolean {
            if (id.isBlank() || id.startsWith("+") || id.startsWith("-")) return false
            if (id.startsWith("UTC+") || id.startsWith("UTC-") || id.startsWith("GMT+") || id.startsWith("GMT-")) {
                return false
            }
            return TimeZoneContext.System.getOrNull(id) != null
        }
    }
}

internal val LATITUDES = -90.0..90.0

internal val LONGITUDES = -180.0..180.0

/** Whether clocks in [zone] show another time at [now] than clocks at [place] do. */
fun onAnotherClock(
    zone: TimeZone,
    place: Place,
    now: Instant,
): Boolean = zone.offsetAt(now) != place.timeZone.offsetAt(now)
