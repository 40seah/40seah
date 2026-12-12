package app.fortyseah.tools.placelist

import app.fortyseah.engine.place.CityRecord
import app.fortyseah.engine.place.ZipRecord

/** Readers for GeoNames' tab-separated dumps (https://download.geonames.org/export/). */
object GeoNames {
    /** Feature codes left out: historical, abandoned and destroyed places. */
    private val SKIPPED_CODES = setOf("PPLH", "PPLQ", "PPLW")

    /**
     * Towns and cities from `cities1000.txt` (or any `cities*.txt`): populated places only, with Hebrew names
     * from the alternate names kept as extra search keys. Ordered by population, largest first.
     */
    fun cities(lines: Sequence<String>): List<CityRecord> =
        lines
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }
            .filter { it.size >= 19 && it[6] == "P" && it[7] !in SKIPPED_CODES && it[17].isNotEmpty() }
            .map { f ->
                CityRecord(
                    name = f[1],
                    asciiName = f[2],
                    otherNames = f[3].split(',').filter { name -> name.any { it in 'א'..'ת' } }.distinct(),
                    latitude = f[4].toDouble(),
                    longitude = f[5].toDouble(),
                    // GeoNames' own elevation when given, otherwise the terrain model's; -9999 means none.
                    elevationMeters = (f[15].toIntOrNull() ?: f[16].toIntOrNull()?.takeIf { it > -9999 } ?: 0),
                    tzId = f[17],
                    countryCode = f[8],
                    admin1Code = f[10].takeIf { it != "00" }.orEmpty(),
                    population = f[14].toLongOrNull() ?: 0,
                )
            }.sortedWith(compareByDescending<CityRecord> { it.population }.thenBy { it.name }.thenBy { it.latitude })
            .toList()

    /** Country names by ISO code, from `countryInfo.txt`. */
    fun countries(lines: Sequence<String>): Map<String, String> =
        lines
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }
            .filter { it.size > 4 }
            .associate { it[0] to it[4] }

    /** First-level division names by (country, code), from `admin1CodesASCII.txt` ("US.NY", "New York", ...). */
    fun admin1(lines: Sequence<String>): Map<Pair<String, String>, String> =
        lines
            .filter { it.isNotBlank() }
            .map { it.split('\t') }
            .filter { it.size >= 2 && it[0].contains('.') }
            .associate { (it[0].substringBefore('.') to it[0].substringAfter('.')) to it[1] }

    /** Postal codes from a GeoNames postal code file such as `US.txt`, skipping rows without coordinates. */
    fun zips(lines: Sequence<String>): List<ZipRecord> =
        lines
            .filter { it.isNotBlank() }
            .map { it.split('\t') }
            .filter { it.size >= 11 && it[9].isNotEmpty() && it[10].isNotEmpty() }
            .map { f -> ZipRecord(f[1], f[2], f[0], f[4], f[9].toDouble(), f[10].toDouble()) }
            .toList()
}
