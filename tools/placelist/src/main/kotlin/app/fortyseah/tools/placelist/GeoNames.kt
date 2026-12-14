package app.fortyseah.tools.placelist

import app.fortyseah.engine.place.CityRecord
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.ZipRecord

/** Readers for GeoNames' tab-separated dumps (https://download.geonames.org/export/). */
object GeoNames {
    /** Feature codes left out: historical, abandoned and destroyed places. */
    private val SKIPPED_CODES = setOf("PPLH", "PPLQ", "PPLW")

    /** GeoNames gives Beitar Illit the name of the nearby village Battir, by id. */
    private val RENAMED = mapOf("284375" to "Beitar Illit")

    /**
     * Populated places from `cities1000.txt` and whole-country files in its layout, each once, largest first.
     * Hebrew names are extra search keys, and Latin ones for neighborhoods and Eretz Yisrael's many spellings.
     */
    fun cities(lines: Sequence<String>): List<CityRecord> =
        rows(lines)
            .filter { it.size >= 19 && it[6] == "P" && it[7] !in SKIPPED_CODES && it[17].isNotEmpty() }
            .distinctBy { it[0] }
            .map { f ->
                val latinToo = f[7] == "PPLX" || f[8] in Place.ERETZ_YISRAEL_COUNTRIES
                val renamed = RENAMED[f[0]]
                CityRecord(
                    name = renamed ?: f[1],
                    asciiName = renamed ?: f[2],
                    otherNames =
                        f[3]
                            .split(',')
                            .filter { it.isHebrew() || (latinToo && it.isLatin()) }
                            .distinct(),
                    latitude = f[4].toDouble(),
                    longitude = f[5].toDouble(),
                    // GeoNames' own elevation when given, otherwise the terrain model's; -9999 means none.
                    elevationMeters = (f[15].toIntOrNull() ?: f[16].toIntOrNull()?.takeIf { it > -9999 } ?: 0),
                    tzId = Place.ON_ISRAELS_CLOCK[f[17]] ?: f[17],
                    countryCode = f[8],
                    admin1Code = f[10].takeIf { it != "00" }.orEmpty(),
                    population = f[14].toLongOrNull() ?: 0,
                )
            }.sortedWith(compareByDescending<CityRecord> { it.population }.thenBy { it.name }.thenBy { it.latitude })
            .toList()

    /** Country names by ISO code, from `countryInfo.txt`. */
    fun countries(lines: Sequence<String>): Map<String, String> =
        rows(lines)
            .filter { it.size > 4 }
            .associate { it[0] to it[4] }

    /** First-level division names by (country, code), from `admin1CodesASCII.txt` ("US.NY", "New York", ...). */
    fun admin1(lines: Sequence<String>): Map<Pair<String, String>, String> =
        rows(lines)
            .filter { it.size >= 2 && it[0].contains('.') }
            .associate { (it[0].substringBefore('.') to it[0].substringAfter('.')) to it[1] }

    /** Postal codes from a GeoNames postal code file such as `US.txt`, skipping rows without coordinates. */
    fun zips(lines: Sequence<String>): List<ZipRecord> =
        rows(lines)
            .filter { it.size >= 11 && it[9].isNotEmpty() && it[10].isNotEmpty() }
            .map { f -> ZipRecord(f[1], f[2], f[0], f[4], f[9].toDouble(), f[10].toDouble()) }
            .toList()

    private fun Char.script() = Character.UnicodeScript.of(code)

    private fun String.isHebrew() = any { it.script() == Character.UnicodeScript.HEBREW }

    private fun String.isLatin() =
        any(Char::isLetter) && filter(Char::isLetter).all { it.script() == Character.UnicodeScript.LATIN }

    /** The tab-separated fields of each line, skipping blank and `#` comment lines. */
    private fun rows(lines: Sequence<String>) =
        lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split('\t') }
}
