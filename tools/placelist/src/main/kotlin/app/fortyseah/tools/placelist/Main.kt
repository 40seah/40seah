package app.fortyseah.tools.placelist

import app.fortyseah.engine.place.PlaceFile
import java.io.File
import kotlin.system.exitProcess

/** Writes the city list from GeoNames files and prints its counts and size. Usage is in tools/placelist/README.md. */
fun main(args: Array<String>) {
    val options = args.toList().chunked(2).associate { it[0].removePrefix("--") to it.getOrElse(1) { "" } }
    val required = listOf("cities", "countries", "admin1", "zips", "source", "out")
    val missing = required.filter { options[it].isNullOrEmpty() }
    if (missing.isNotEmpty()) {
        System.err.println("Missing: ${missing.joinToString { "--$it" }}")
        exitProcess(2)
    }

    // Files may be listed with commas, such as cities1000.txt with whole-country files.
    fun lines(key: String) =
        options
            .getValue(key)
            .split(',')
            .asSequence()
            .flatMap { File(it).readLines() }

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
}
