package app.fortyseah.engine.time

/**
 * A month of the Hebrew calendar, numbered from Nisan as in the Torah (Nisan = 1, Tishrei = 7).
 * In a leap year [ADAR] is Adar I and [ADAR_II] follows it; in other years [ADAR_II] never occurs.
 */
enum class HebrewMonth(
    val number: Int,
) {
    NISAN(1),
    IYAR(2),
    SIVAN(3),
    TAMMUZ(4),
    AV(5),
    ELUL(6),
    TISHREI(7),
    CHESHVAN(8),
    KISLEV(9),
    TEVES(10),
    SHEVAT(11),
    ADAR(12),
    ADAR_II(13),
    ;

    companion object {
        fun of(number: Int): HebrewMonth =
            entries.firstOrNull { it.number == number } ?: throw IllegalArgumentException("No Hebrew month $number")
    }
}

/** A day of the Hebrew calendar. The day runs from night to night; see [HalachicClock] for when it starts. */
data class HebrewDate(
    val year: Int,
    val month: HebrewMonth,
    val day: Int,
    /** Whether [year] has thirteen months, so that [HebrewMonth.ADAR] is Adar I. */
    val isLeapYear: Boolean,
    /** The days in [month] this year, 29 or 30: Cheshvan and Kislev vary, and so does Adar with the leap year. */
    val monthLength: Int,
) {
    init {
        require(monthLength in 29..30) { "A Hebrew month has 29 or 30 days, was $monthLength" }
        require(day in 1..monthLength) { "Hebrew day of month must be 1 to $monthLength, was $day" }
        require(month != HebrewMonth.ADAR_II || isLeapYear) { "Adar II only exists in a leap year" }
    }

    override fun toString(): String = "$day ${month.name} $year"
}
