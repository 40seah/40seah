package app.fortyseah.engine.place

import app.fortyseah.engine.fastestCpuTime
import app.fortyseah.engine.scaledBudget
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * A city list the size of GeoNames' cities1000 (about 150,000 towns and 41,000 ZIP codes) must read, search
 * and find the nearest town quickly. Budgets are for a laptop JVM; a mid-range phone is a few times slower.
 */
class PlaceSpeedTest {
    private val random = Random(5)
    private val zones =
        listOf("America/New_York", "America/Chicago", "Europe/London", "Asia/Jerusalem", "Australia/Sydney")

    private fun word() = (1..random.nextInt(4, 12)).map { 'a' + random.nextInt(26) }.joinToString("")

    private val cities =
        List(150_000) {
            val name = word().replaceFirstChar { it.uppercase() } + if (random.nextInt(4) == 0) " " + word() else ""
            CityRecord(
                name,
                name,
                emptyList(),
                random.nextDouble(-60.0, 70.0),
                random.nextDouble(-180.0, 180.0),
                random.nextInt(0, 2000),
                zones[random.nextInt(zones.size)],
                "US",
                "NY",
                random.nextLong(1_000, 1_000_000),
            )
        }
    private val zips = List(41_000) { ZipRecord("%05d".format(it * 2), "Town", "US", "NY", 40.0, -74.0) }

    @Test
    fun readsSearchesAndFindsTheNearestTownQuickly() {
        val bytes =
            PlaceFile.write(
                "speed",
                cities,
                zips,
                mapOf("US" to "United States"),
                mapOf(("US" to "NY") to "New York"),
            )
        println("City list of ${cities.size} towns and ${zips.size} ZIP codes: ${bytes.size / 1024} KiB")
        // Warm up the JIT, then measure each with fastestCpuTime, so a busy CI machine measures the code and not
        // the JIT or other tasks.
        repeat(3) {
            PlaceFile.read(bytes).nearest(0.0, 0.0)
            Sha256.hex(bytes)
        }
        val warm = PlaceFile.read(bytes)
        repeat(300) { warm.search(word().take(random.nextInt(2, 5))) }
        lateinit var index: PlaceIndex
        val read =
            fastestCpuTime(scaledBudget(500.milliseconds), maxRuns = 10) {
                index = PlaceFile.read(bytes).also { it.nearest(0.0, 0.0) }
            }
        val hash = fastestCpuTime(scaledBudget(500.milliseconds), maxRuns = 10) { Sha256.hex(bytes) }
        val nearest =
            fastestCpuTime(scaledBudget(500.milliseconds), maxRuns = 10) {
                repeat(1_000) { index.nearest(random.nextDouble(-60.0, 70.0), random.nextDouble(-180.0, 180.0)) }
            }
        // Queries of two to four letters, as typed; a one-letter query scans up to 50,000 keys and is slower.
        val search =
            fastestCpuTime(scaledBudget(2.seconds), maxRuns = 10) {
                repeat(1_000) { index.search(word().take(random.nextInt(2, 5))) }
            }
        println("read $read, hash $hash, 1000 nearest $nearest, 1000 searches $search")
        assertTrue(read < scaledBudget(500.milliseconds), "read took $read")
        assertTrue(hash < scaledBudget(500.milliseconds), "hash took $hash")
        assertTrue(nearest < scaledBudget(500.milliseconds), "nearest took $nearest")
        assertTrue(search < scaledBudget(2.seconds), "search took $search")
    }
}
