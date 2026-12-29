package app.fortyseah.places

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The offline city list in memory, read by [PlaceFile.read]: search by name or ZIP code, the nearest town to
 * some coordinates, and the time zone there. Pure lookups with no I/O; safe to share between threads.
 */
class PlaceIndex internal constructor(
    /** Where the data came from and when, for the about screen's attribution. */
    val source: String,
    private val timeZones: List<String>,
    private val countryCodes: List<String>,
    private val countryNames: List<String>,
    private val admin1Codes: List<String>,
    private val admin1Names: List<String>,
    private val lat: IntArray,
    private val lng: IntArray,
    private val height: IntArray,
    private val tz: IntArray,
    private val country: IntArray,
    private val admin1: IntArray,
    private val population: IntArray,
    private val names: Column,
    private val keyPlace: IntArray,
    private val keys: Column,
    private val zipLat: IntArray,
    private val zipLng: IntArray,
    private val zipCountry: IntArray,
    private val zipAdmin1: IntArray,
    private val zipCodes: Column,
    private val zipNames: Column,
) {
    val placeCount: Int get() = lat.size

    val zipCount: Int get() = zipLat.size

    /** Time zone IDs this phone's time zone database knows; others are treated as unknown. */
    private val knownZone: BooleanArray by lazy {
        BooleanArray(
            timeZones.size,
        ) { Place.isValidTimeZoneId(timeZones[it]) }
    }

    /** Towns bucketed by one-degree cell, for nearest-town lookups. Built on first use. */
    private val grid: Grid by lazy { Grid.build(lat, lng) }

    /** The nearest town to the coordinates, as an index, or -1 when the list is empty. */
    fun nearest(
        latitude: Double,
        longitude: Double,
    ): Int = grid.nearest(latitude, longitude, lat, lng)

    /** The time zone of the nearest town whose zone this phone knows, or null with no towns. */
    fun timeZoneAt(
        latitude: Double,
        longitude: Double,
    ): String? {
        val i = nearest(latitude, longitude)
        if (i < 0) return null
        return if (knownZone[tz[i]]) timeZones[tz[i]] else null
    }

    /**
     * The given coordinates named after the nearest town, with that town's time zone. The label
     * is left out when the nearest town is farther than [NAMED_WITHIN_KM].
     */
    fun placeAt(
        latitude: Double,
        longitude: Double,
    ): Place? {
        val i = nearest(latitude, longitude)
        if (i < 0 || !knownZone[tz[i]]) return null
        return Place(
            latitude,
            longitude,
            timeZones[tz[i]],
            if (isNamedAfter(i, latitude, longitude)) label(i) else null,
        )
    }

    /** The meters above the sea, or below it, of the town that [placeAt] names the coordinates after; null for none. */
    fun heightAt(
        latitude: Double,
        longitude: Double,
    ): Int? = nearest(latitude, longitude).takeIf { it >= 0 && isNamedAfter(it, latitude, longitude) }?.let(height::get)

    private fun isNamedAfter(
        town: Int,
        latitude: Double,
        longitude: Double,
    ): Boolean =
        distanceKm(latitude, longitude, lat[town] / PlaceFile.SCALE, lng[town] / PlaceFile.SCALE) <= NAMED_WITHIN_KM

    /**
     * Names match from their start. Text after a comma, or a last word naming a state or country, narrows ("springfield
     * il"). Exact names first, then larger places.
     */
    fun search(
        query: String,
        limit: Int = LocationService.DEFAULT_LIMIT,
    ): List<PlaceMatch> {
        if (limit <= 0) return emptyList()
        val trimmed = query.trim()
        if (trimmed.length >= 3 && trimmed.all { it.isDigit() }) return searchZip(trimmed, limit)

        val comma = trimmed.indexOf(',')
        if (comma >= 0) {
            return searchNames(
                SearchKey.normalize(trimmed.substring(0, comma)),
                SearchKey.normalize(
                    trimmed.substring(comma + 1),
                ),
                limit,
            )
        }
        val key = SearchKey.normalize(trimmed)
        val plain = searchNames(key, "", limit)
        val space = key.lastIndexOf(' ')
        if (plain.size >= limit || space < 0) return plain
        val qualified = searchNames(key.substring(0, space), key.substring(space + 1), limit)
        return (qualified + plain).distinctBy { it.place }.take(limit)
    }

    private fun searchNames(
        key: String,
        qualifier: String,
        limit: Int,
    ): List<PlaceMatch> {
        if (key.isEmpty()) return emptyList()
        val prefix = key.encodeToByteArray()
        val from = lowerBound(keys, prefix)
        val seen = HashSet<Int>()
        val exact = ArrayList<Int>()
        val partial = ArrayList<Int>()
        var i = from
        while (i < keys.size && i - from < MAX_SCAN && hasPrefix(keys, i, prefix)) {
            val place = keyPlace[i]
            if (knownZone[tz[place]] && (qualifier.isEmpty() || qualifies(place, qualifier)) && seen.add(place)) {
                if (keys.end(i) - keys.start(i) == prefix.size) exact += place else partial += place
            }
            i++
        }
        val byPopulation = compareByDescending<Int> { population[it] }
        partial.removeAll(exact.toSet())
        return (exact.sortedWith(byPopulation) + partial.sortedWith(byPopulation)).take(limit).map { match(it) }
    }

    private fun qualifies(
        place: Int,
        qualifier: String,
    ): Boolean {
        val c = country[place]
        if (SearchKey.normalize(countryCodes[c]) == qualifier ||
            SearchKey.normalize(countryNames[c]).startsWith(qualifier)
        ) {
            return true
        }
        val a = admin1[place]
        if (a == PlaceFile.NONE) return false
        return SearchKey.normalize(admin1Codes[a]) == qualifier ||
            SearchKey.normalize(admin1Names[a]).startsWith(qualifier)
    }

    private fun searchZip(
        digits: String,
        limit: Int,
    ): List<PlaceMatch> {
        val prefix = digits.encodeToByteArray()
        val result = ArrayList<PlaceMatch>()
        var i = lowerBound(zipCodes, prefix)
        while (i < zipCodes.size && result.size < limit && hasPrefix(zipCodes, i, prefix)) {
            zipMatch(i)?.let(result::add)
            i++
        }
        return result
    }

    private fun zipMatch(i: Int): PlaceMatch? {
        val la = zipLat[i] / PlaceFile.SCALE
        val lo = zipLng[i] / PlaceFile.SCALE
        val town = nearest(la, lo)
        if (town < 0 || !knownZone[tz[town]]) return null
        val label = labelFor(zipNames[i], zipCountry[i], zipAdmin1[i])
        return PlaceMatch(Place(la, lo, timeZones[tz[town]], label), "ZIP ${zipCodes[i]}")
    }

    private fun match(i: Int): PlaceMatch {
        val place =
            Place(lat[i] / PlaceFile.SCALE, lng[i] / PlaceFile.SCALE, timeZones[tz[i]], label(i))
        val a = admin1[i]
        val countryName = countryNames[country[i]]
        val detail = if (a == PlaceFile.NONE) countryName else "${admin1Names[a]}, $countryName"
        return PlaceMatch(place, detail)
    }

    private fun label(i: Int): String = labelFor(names[i], country[i], admin1[i])

    /**
     * "Brooklyn, NY" in the US and Canada, where people write the state code; the town alone in Israel and the West
     * Bank, where GeoNames' country for Jerusalem's neighborhoods is often wrong (ADR 0033); "Paris, France" elsewhere.
     */
    private fun labelFor(
        name: String,
        countryIndex: Int,
        admin1Index: Int,
    ): String {
        val code = countryCodes[countryIndex]
        if (code in Place.ERETZ_YISRAEL_COUNTRIES) return name
        if ((code == "US" || code == "CA") && admin1Index != PlaceFile.NONE &&
            admin1Codes[admin1Index].all { it.isLetter() }
        ) {
            return "$name, ${admin1Codes[admin1Index]}"
        }
        return "$name, ${countryNames[countryIndex]}"
    }

    private fun lowerBound(
        column: Column,
        prefix: ByteArray,
    ): Int {
        var lo = 0
        var hi = column.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            val order = PlaceFile.compareBytes(column.blob, column.start(mid), column.end(mid), prefix, 0, prefix.size)
            if (order < 0) lo = mid + 1 else hi = mid
        }
        return lo
    }

    private fun hasPrefix(
        column: Column,
        i: Int,
        prefix: ByteArray,
    ): Boolean {
        val start = column.start(i)
        if (column.end(i) - start < prefix.size) return false
        for (j in prefix.indices) if (column.blob[start + j] != prefix[j]) return false
        return true
    }

    private companion object {
        /** Most search keys looked at for one query; a one-letter query stops here. */
        const val MAX_SCAN = 50_000

        /** How far a place can be from a town and still be named after it. */
        const val NAMED_WITHIN_KM = 50.0
    }
}

/** Great-circle distance in kilometres. */
internal fun distanceKm(
    lat1: Double,
    lng1: Double,
    lat2: Double,
    lng2: Double,
): Double {
    val p1 = radians(lat1)
    val p2 = radians(lat2)
    val dp = p2 - p1
    val dl = radians(lng2 - lng1)
    val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
    return 2 * EARTH_RADIUS_KM * asin(min(1.0, sqrt(a)))
}

/** The common standard library has no `toRadians`. */
private fun radians(degrees: Double): Double = degrees * PI / HALF_TURN_DEGREES

private const val HALF_TURN_DEGREES = 180

private const val EARTH_RADIUS_KM = 6371.0
private const val KM_PER_DEGREE = 111.19

/** Points bucketed into one-degree cells: cell `c` holds `items[start[c] until start[c + 1]]`. */
private class Grid(
    private val start: IntArray,
    private val items: IntArray,
) {
    fun nearest(
        latitude: Double,
        longitude: Double,
        lat: IntArray,
        lng: IntArray,
    ): Int {
        if (items.isEmpty()) return -1
        val row = rowOf(latitude)
        val col = colOf(longitude)
        var best = -1
        var bestKm = Double.MAX_VALUE

        fun scan(
            r: Int,
            c: Int,
        ) {
            if (r !in 0 until ROWS) return
            val cell = r * COLS + c.mod(COLS)
            for (k in start[cell] until start[cell + 1]) {
                val i = items[k]
                val d = distanceKm(latitude, longitude, lat[i] / PlaceFile.SCALE, lng[i] / PlaceFile.SCALE)
                if (d < bestKm) {
                    bestKm = d
                    best = i
                }
            }
        }

        // Grow a square of cells until something is found; then make sure nothing closer lies outside it.
        var ring = 0
        while (best < 0) {
            ringCells(row, col, ring, ::scan)
            ring++
        }
        val latSpan = (bestKm / KM_PER_DEGREE).toInt() + 1
        val coldest = abs(latitude) + latSpan
        val lngSpan =
            if (coldest >= LATITUDES.endInclusive - 1) {
                COLS / 2
            } else {
                min(COLS / 2, (bestKm / (KM_PER_DEGREE * cos(radians(coldest)))).toInt() + 1)
            }
        for (r in row - latSpan..row + latSpan) {
            for (c in col - lngSpan..col + lngSpan) {
                if (max(abs(r - row), abs(c - col)) >= ring) scan(r, c)
            }
        }
        return best
    }

    private inline fun ringCells(
        row: Int,
        col: Int,
        ring: Int,
        visit: (Int, Int) -> Unit,
    ) {
        if (ring == 0) {
            visit(row, col)
            return
        }
        for (c in col - ring..col + ring) {
            visit(row - ring, c)
            visit(row + ring, c)
        }
        for (r in row - ring + 1..row + ring - 1) {
            visit(r, col - ring)
            visit(r, col + ring)
        }
    }

    companion object {
        /** One row or column per whole degree. */
        val ROWS = (LATITUDES.endInclusive - LATITUDES.start).toInt()
        val COLS = (LONGITUDES.endInclusive - LONGITUDES.start).toInt()

        fun rowOf(latitude: Double): Int = (floor(latitude) - LATITUDES.start).toInt().coerceIn(0, ROWS - 1)

        fun colOf(longitude: Double): Int = (floor(longitude) - LONGITUDES.start).toInt().mod(COLS)

        fun build(
            lat: IntArray,
            lng: IntArray,
        ): Grid {
            val cellOf =
                IntArray(lat.size) { rowOf(lat[it] / PlaceFile.SCALE) * COLS + colOf(lng[it] / PlaceFile.SCALE) }
            val start = IntArray(ROWS * COLS + 1)
            for (c in cellOf) start[c + 1]++
            for (c in 0 until ROWS * COLS) start[c + 1] += start[c]
            val fill = start.copyOf()
            val items = IntArray(lat.size)
            for (i in lat.indices) items[fill[cellOf[i]]++] = i
            return Grid(start, items)
        }
    }
}
