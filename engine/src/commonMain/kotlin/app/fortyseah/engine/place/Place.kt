package app.fortyseah.engine.place

import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.TimeZone

/**
 * Where something happened or where times are wanted.
 *
 * Coordinates are the source of truth. [tzId] is an IANA time zone ID such as `America/New_York`, never a
 * fixed offset, so the time zone database works out daylight saving for any date. [label] is for display only
 * and is never used in a calculation.
 */
data class Place(
    val latitude: Double,
    val longitude: Double,
    val tzId: String,
    val elevationMeters: Double = 0.0,
    val label: String? = null,
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90, was $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180, was $longitude" }
        require(elevationMeters.isFinite() && elevationMeters >= 0.0) {
            "Elevation must be a finite number of meters at or above sea level, was $elevationMeters"
        }
        require(isValidTimeZoneId(tzId)) { "Not a known IANA time zone ID: $tzId" }
    }

    /** The time zone of this place. */
    val timeZone: TimeZone get() = TimeZone.of(tzId)

    companion object {
        /** Time zone IDs used in Israel, for deciding between one-day and two-day Yom Tov. */
        val ISRAEL_TIME_ZONE_IDS: Set<String> = setOf("Asia/Jerusalem", "Asia/Tel_Aviv", "Israel")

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
