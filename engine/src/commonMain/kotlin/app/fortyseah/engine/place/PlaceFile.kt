package app.fortyseah.engine.place

import kotlin.math.roundToInt

/** A town or city as the city list's build script reads it from GeoNames. */
data class CityRecord(
    val name: String,
    /** GeoNames' plain-ASCII spelling, searched as well as [name]. */
    val asciiName: String,
    /** More names to search by, such as the Hebrew name. Not displayed. */
    val otherNames: List<String>,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int,
    val tzId: String,
    /** ISO 3166 two-letter code, for example `US`. */
    val countryCode: String,
    /** GeoNames' first-level division code, for example `NY`; empty when unknown. */
    val admin1Code: String,
    val population: Long,
)

/** A postal code with its place name and centre, from GeoNames' postal code files. */
data class ZipRecord(
    val code: String,
    val placeName: String,
    val countryCode: String,
    val admin1Code: String,
    val latitude: Double,
    val longitude: Double,
)

/** The city list file is damaged or not a city list. */
class PlaceFileException(
    message: String,
) : IllegalArgumentException(message)

/**
 * The offline city list's file format, version 1: little-endian, column by column, so the app reads it straight
 * into arrays. Writing lives here too, so the build script and the tests use the same code as the reader.
 *
 * ```
 * magic "40SEAHPL", u16 version, str source
 * u16 count, str[]                      time zone IDs
 * u16 count, (str code, str name)[]     countries
 * u16 count, (u16 country, str code, str name)[]   first-level divisions (states, provinces)
 * u32 N; i32 lat[N], i32 lng[N] (1e-5 degrees); i16 elevation[N]; u16 tz[N], country[N], admin1[N]
 *        (0xFFFF for none); i32 population[N]; names column
 * u32 K; i32 place[K]; keys column (normalized search keys, sorted bytewise)
 * u32 Z; i32 lat[Z], lng[Z]; u16 country[Z], admin1[Z]; codes column (sorted); place names column
 * column: i32 end[n], u32 length, UTF-8 bytes. str: u16 length, UTF-8 bytes.
 * ```
 */
object PlaceFile {
    const val VERSION: Int = 1
    private val MAGIC = "40SEAHPL".encodeToByteArray()
    internal const val NONE: Int = 0xFFFF
    internal const val SCALE: Double = 100_000.0

    /** Writes a city list. Cities keep the given order; search keys and ZIP codes are sorted here. */
    fun write(
        source: String,
        cities: List<CityRecord>,
        zips: List<ZipRecord>,
        countryNames: Map<String, String>,
        admin1Names: Map<Pair<String, String>, String>,
    ): ByteArray {
        val timeZones = cities.map { it.tzId }.distinct().sorted()
        val countries = (cities.map { it.countryCode } + zips.map { it.countryCode }).distinct().sorted()
        val admin1 =
            (cities.map { it.countryCode to it.admin1Code } + zips.map { it.countryCode to it.admin1Code })
                .filter { it.second.isNotEmpty() }
                .distinct()
                .sortedWith(compareBy({ it.first }, { it.second }))
        require(timeZones.size < NONE && countries.size < NONE && admin1.size < NONE) { "Too many names" }
        val tzIndex = timeZones.withIndex().associate { it.value to it.index }
        val countryIndex = countries.withIndex().associate { it.value to it.index }
        val admin1Index = admin1.withIndex().associate { it.value to it.index }

        fun admin1Of(
            country: String,
            code: String,
        ) = if (code.isEmpty()) NONE else admin1Index.getValue(country to code)

        val out = Writer()
        out.bytes(MAGIC)
        out.u16(VERSION)
        out.str(source)
        out.u16(timeZones.size)
        timeZones.forEach(out::str)
        out.u16(countries.size)
        countries.forEach {
            out.str(it)
            out.str(countryNames[it] ?: it)
        }
        out.u16(admin1.size)
        admin1.forEach {
            out.u16(countryIndex.getValue(it.first))
            out.str(it.second)
            out.str(admin1Names[it] ?: it.second)
        }

        out.i32(cities.size)
        cities.forEach { out.i32(coordinate(it.latitude)) }
        cities.forEach { out.i32(coordinate(it.longitude)) }
        cities.forEach { out.i16(it.elevationMeters.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())) }
        cities.forEach { out.u16(tzIndex.getValue(it.tzId)) }
        cities.forEach { out.u16(countryIndex.getValue(it.countryCode)) }
        cities.forEach { out.u16(admin1Of(it.countryCode, it.admin1Code)) }
        cities.forEach { out.i32(it.population.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()) }
        out.column(cities.map { it.name })

        val keys =
            cities
                .flatMapIndexed { i, city ->
                    (listOf(city.name, city.asciiName) + city.otherNames)
                        .map(SearchKey::normalize)
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .map { it.encodeToByteArray() to i }
                }.sortedWith {
                    a,
                    b,
                    ->
                    compareBytes(a.first, b.first).takeIf { it != 0 } ?: a.second.compareTo(b.second)
                }
        out.i32(keys.size)
        keys.forEach { out.i32(it.second) }
        out.byteColumn(keys.map { it.first })

        val sortedZips = zips.distinctBy { it.countryCode to it.code }.sortedBy { it.code }
        out.i32(sortedZips.size)
        sortedZips.forEach { out.i32(coordinate(it.latitude)) }
        sortedZips.forEach { out.i32(coordinate(it.longitude)) }
        sortedZips.forEach { out.u16(countryIndex.getValue(it.countryCode)) }
        sortedZips.forEach { out.u16(admin1Of(it.countryCode, it.admin1Code)) }
        out.column(sortedZips.map { it.code })
        out.column(sortedZips.map { it.placeName })
        return out.toByteArray()
    }

    /** Reads a city list, checking every count, offset and index, so a damaged file fails here and not later. */
    fun read(bytes: ByteArray): PlaceIndex {
        val r = Reader(bytes)
        if (!r.bytes(MAGIC.size).contentEquals(MAGIC)) throw PlaceFileException("Not a city list")
        val version = r.u16()
        if (version != VERSION) throw PlaceFileException("City list format $version is not supported")
        val source = r.str()
        val timeZones = List(r.u16()) { r.str() }
        val countryCount = r.u16()
        val countryCodes = ArrayList<String>(countryCount)
        val countryNames = ArrayList<String>(countryCount)
        repeat(countryCount) {
            countryCodes += r.str()
            countryNames += r.str()
        }
        val admin1Count = r.u16()
        val admin1Country = IntArray(admin1Count)
        val admin1Codes = ArrayList<String>(admin1Count)
        val admin1Names = ArrayList<String>(admin1Count)
        for (i in 0 until admin1Count) {
            admin1Country[i] = r.index(countryCount)
            admin1Codes += r.str()
            admin1Names += r.str()
        }

        val n = r.count()
        val lat = r.coordinates(n, 90.0)
        val lng = r.coordinates(n, 180.0)
        // Each town's elevation stays in the file for zmanim opinions that will use it; nothing reads it yet.
        repeat(n) { r.i16() }
        val tz = IntArray(n) { r.index(timeZones.size) }
        val country = IntArray(n) { r.index(countryCount) }
        val admin1 = IntArray(n) { r.optionalIndex(admin1Count) }
        val population = IntArray(n) { r.i32().also { if (it < 0) throw PlaceFileException("Bad population") } }
        val names = r.column(n)

        val k = r.count()
        val keyPlace =
            IntArray(k) {
                r.i32().also {
                    if (it !in
                        0 until n
                    ) {
                        throw PlaceFileException("Bad place index")
                    }
                }
            }
        val keys = r.column(k)
        for (i in 1 until k) {
            val order =
                compareBytes(keys.blob, keys.start(i - 1), keys.end(i - 1), keys.blob, keys.start(i), keys.end(i))
            if (order > 0) throw PlaceFileException("Search keys are out of order")
        }

        val z = r.count()
        val zipLat = r.coordinates(z, 90.0)
        val zipLng = r.coordinates(z, 180.0)
        val zipCountry = IntArray(z) { r.index(countryCount) }
        val zipAdmin1 = IntArray(z) { r.optionalIndex(admin1Count) }
        val zipCodes = r.column(z)
        val zipNames = r.column(z)
        for (i in 1 until z) {
            if (compareBytes(
                    zipCodes.blob,
                    zipCodes.start(i - 1),
                    zipCodes.end(i - 1),
                    zipCodes.blob,
                    zipCodes.start(i),
                    zipCodes.end(i),
                ) >
                0
            ) {
                throw PlaceFileException("ZIP codes are out of order")
            }
        }
        if (!r.atEnd) throw PlaceFileException("Unexpected bytes at the end of the city list")

        return PlaceIndex(
            source = source,
            timeZones = timeZones,
            countryCodes = countryCodes,
            countryNames = countryNames,
            admin1Country = admin1Country,
            admin1Codes = admin1Codes,
            admin1Names = admin1Names,
            lat = lat,
            lng = lng,
            tz = tz,
            country = country,
            admin1 = admin1,
            population = population,
            names = names,
            keyPlace = keyPlace,
            keys = keys,
            zipLat = zipLat,
            zipLng = zipLng,
            zipCountry = zipCountry,
            zipAdmin1 = zipAdmin1,
            zipCodes = zipCodes,
            zipNames = zipNames,
        )
    }

    private fun coordinate(degrees: Double): Int = (degrees * SCALE).roundToInt()

    private fun compareBytes(
        a: ByteArray,
        b: ByteArray,
    ): Int = compareBytes(a, 0, a.size, b, 0, b.size)

    /** Unsigned bytewise order, which for UTF-8 is code point order. */
    internal fun compareBytes(
        a: ByteArray,
        aStart: Int,
        aEnd: Int,
        b: ByteArray,
        bStart: Int,
        bEnd: Int,
    ): Int {
        val len = minOf(aEnd - aStart, bEnd - bStart)
        for (i in 0 until len) {
            val d = (a[aStart + i].toInt() and 0xff) - (b[bStart + i].toInt() and 0xff)
            if (d != 0) return d
        }
        return (aEnd - aStart) - (bEnd - bStart)
    }

    private class Writer {
        private var buf = ByteArray(1 shl 16)
        private var size = 0

        private fun ensure(extra: Int) {
            if (size + extra > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, size + extra))
        }

        fun bytes(b: ByteArray) {
            ensure(b.size)
            b.copyInto(buf, size)
            size += b.size
        }

        fun u16(v: Int) {
            require(v in 0..0xFFFF) { "Out of range for u16: $v" }
            i16(v)
        }

        fun i16(v: Int) {
            ensure(2)
            buf[size++] = v.toByte()
            buf[size++] = (v shr 8).toByte()
        }

        fun i32(v: Int) {
            ensure(4)
            for (s in 0 until 4) buf[size++] = (v shr (8 * s)).toByte()
        }

        fun str(s: String) {
            val b = s.encodeToByteArray()
            u16(b.size)
            bytes(b)
        }

        fun column(values: List<String>) = byteColumn(values.map { it.encodeToByteArray() })

        fun byteColumn(values: List<ByteArray>) {
            var end = 0
            values.forEach {
                end += it.size
                i32(end)
            }
            i32(end)
            values.forEach(::bytes)
        }

        fun toByteArray(): ByteArray = buf.copyOf(size)
    }

    private class Reader(
        private val b: ByteArray,
    ) {
        private var pos = 0
        val atEnd get() = pos == b.size

        private fun need(n: Int) {
            if (n < 0 || n > b.size - pos) throw PlaceFileException("The city list ends too soon")
        }

        fun bytes(n: Int): ByteArray {
            need(n)
            return b.copyOfRange(pos, pos + n).also { pos += n }
        }

        fun u16(): Int {
            need(2)
            return (b[pos++].toInt() and 0xff) or (b[pos++].toInt() and 0xff shl 8)
        }

        fun i16(): Int = u16().toShort().toInt()

        fun i32(): Int {
            need(4)
            var v = 0
            for (s in 0 until 4) v = v or (b[pos++].toInt() and 0xff shl (8 * s))
            return v
        }

        fun count(): Int = i32().also { if (it < 0 || it > b.size) throw PlaceFileException("Bad count") }

        fun index(size: Int): Int = u16().also { if (it >= size) throw PlaceFileException("Bad index") }

        fun optionalIndex(size: Int): Int =
            u16().also {
                if (it != NONE &&
                    it >= size
                ) {
                    throw PlaceFileException("Bad index")
                }
            }

        fun str(): String = bytes(u16()).decodeToString()

        fun coordinates(
            n: Int,
            limit: Double,
        ): IntArray {
            val max = (limit * SCALE).toInt()
            return IntArray(n) { i32().also { if (it < -max || it > max) throw PlaceFileException("Bad coordinate") } }
        }

        fun column(n: Int): Column {
            val ends = IntArray(n) { i32() }
            val length = count()
            var previous = 0
            for (e in ends) {
                if (e < previous || e > length) throw PlaceFileException("Bad text offsets")
                previous = e
            }
            if (n > 0 && ends[n - 1] != length) throw PlaceFileException("Bad text length")
            return Column(ends, bytes(length))
        }
    }
}

/** Strings stored back to back: string `i` is `blob[start(i) until end(i)]`. */
internal class Column(
    private val ends: IntArray,
    val blob: ByteArray,
) {
    val size: Int get() = ends.size

    fun start(i: Int): Int = if (i == 0) 0 else ends[i - 1]

    fun end(i: Int): Int = ends[i]

    operator fun get(i: Int): String = blob.decodeToString(start(i), end(i))
}
