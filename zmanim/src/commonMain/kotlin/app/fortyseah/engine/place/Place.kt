package app.fortyseah.engine.place

import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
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

    // Kept, not looked up per call: on iOS each TimeZone.of reads and parses the zone's file again.
    val timeZone: TimeZone by lazy { TimeZone.of(ON_ISRAELS_CLOCK[tzId] ?: tzId) }

    /** The calendar date [instant] falls on here. */
    fun dateOf(instant: Instant): LocalDate = instant.toLocalDateTime(timeZone).date

    companion object {
        /** Time zone IDs in Eretz Yisrael, for one-day Yom Tov; Asia/Hebron is the West Bank's (ADR 0033). */
        val ISRAEL_TIME_ZONE_IDS: Set<String> = setOf("Asia/Jerusalem", "Asia/Tel_Aviv", "Israel", "Asia/Hebron")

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
            return try {
                TimeZone.of(id)
                true
            } catch (_: IllegalTimeZoneException) {
                false
            }
        }
    }
}

internal val LATITUDES = -90.0..90.0

internal val LONGITUDES = -180.0..180.0
