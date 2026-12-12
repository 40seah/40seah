package app.fortyseah.engine.place

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlaceFileTest {
    @Test
    fun readsWhatItWrites() {
        val index = SamplePlaces.index()
        assertEquals(SamplePlaces.cities.size, index.placeCount)
        assertEquals(SamplePlaces.zips.size, index.zipCount)
        assertEquals("Sample from GeoNames, CC BY 4.0", index.source)
    }

    @Test
    fun writingIsDeterministic() {
        assertContentEquals(SamplePlaces.bytes(), SamplePlaces.bytes())
    }

    @Test
    fun refusesAnotherFormatOrVersion() {
        val bytes = SamplePlaces.bytes()
        assertFailsWith<PlaceFileException> { PlaceFile.read("not a city list at all".encodeToByteArray()) }
        val newer = bytes.copyOf().also { it[8] = 2 }
        assertFailsWith<PlaceFileException> { PlaceFile.read(newer) }
    }

    @Test
    fun refusesEveryTruncationAndExtraBytes() {
        val bytes = SamplePlaces.bytes()
        for (cut in listOf(0, 9, 20, bytes.size / 3, bytes.size / 2, bytes.size - 1)) {
            assertFailsWith<PlaceFileException>("cut at $cut") { PlaceFile.read(bytes.copyOf(cut)) }
        }
        assertFailsWith<PlaceFileException> { PlaceFile.read(bytes + byteArrayOf(0)) }
    }

    @Test
    fun damagedBytesNeverCrashTheReader() {
        // A pinned hash keeps damaged files out; the reader still fails cleanly, never with an index error.
        val bytes = SamplePlaces.bytes()
        val random = kotlin.random.Random(7)
        repeat(2_000) {
            val damaged = bytes.copyOf()
            damaged[random.nextInt(damaged.size)] = random.nextInt(256).toByte()
            try {
                PlaceFile.read(damaged)
            } catch (_: PlaceFileException) {
            } catch (_: IllegalArgumentException) {
                // A damaged time zone or coordinate can fail Place's own checks; that is a clean failure too.
            }
        }
    }
}
