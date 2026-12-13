package app.fortyseah.tools.placelist

import app.fortyseah.engine.place.PlaceFile
import java.io.File
import java.security.MessageDigest
import kotlin.system.exitProcess

/**
 * Writes the offline city list from GeoNames files and prints its size and SHA-256, which the app pins.
 *
 * ```
 * --cities cities1000.txt --countries countryInfo.txt --admin1 admin1CodesASCII.txt --zips US.txt
 * --source "GeoNames 2026-12-12, CC BY 4.0" --out places.bin
 * ```
 */
fun main(args: Array<String>) {
    val options = args.toList().chunked(2).associate { it[0].removePrefix("--") to it.getOrElse(1) { "" } }
    val required = listOf("cities", "countries", "admin1", "zips", "source", "out")
    val missing = required.filter { options[it].isNullOrEmpty() }
    if (missing.isNotEmpty()) {
        System.err.println("Missing: ${missing.joinToString { "--$it" }}")
        exitProcess(2)
    }

    fun lines(key: String) = File(options.getValue(key)).readLines().asSequence()

    val cities = GeoNames.cities(lines("cities"))
    val zips = GeoNames.zips(lines("zips"))
    val bytes =
        PlaceFile.write(
            source = options.getValue("source"),
            cities = cities,
            zips = zips,
            countryNames = GeoNames.countries(lines("countries")),
            admin1Names = GeoNames.admin1(lines("admin1")),
        )
    // Read it back, as the app will, so a file the app would refuse is never published.
    val index = PlaceFile.read(bytes)
    check(index.placeCount == cities.size) { "Read back ${index.placeCount} places, wrote ${cities.size}" }
    File(options.getValue("out")).writeBytes(bytes)
    println("places=${index.placeCount}")
    println("zips=${index.zipCount}")
    println("bytes=${bytes.size}")
    println("sha256=${MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()}")
}
