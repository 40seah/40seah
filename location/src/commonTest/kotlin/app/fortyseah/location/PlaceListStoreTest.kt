package app.fortyseah.location

import app.fortyseah.engine.place.CityRecord
import app.fortyseah.engine.place.PlaceFile
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaceListStoreTest {
    private val list =
        PlaceFile.write(
            "test",
            listOf(
                CityRecord(
                    "Brooklyn",
                    "Brooklyn",
                    emptyList(),
                    40.6501,
                    -73.94958,
                    9,
                    "America/New_York",
                    "US",
                    "NY",
                    2_736_074,
                ),
                CityRecord(
                    "Jerusalem",
                    "Jerusalem",
                    listOf("ירושלים"),
                    31.76904,
                    35.21633,
                    786,
                    "Asia/Jerusalem",
                    "IL",
                    "06",
                    801_000,
                ),
            ),
            emptyList(),
            mapOf("US" to "United States", "IL" to "Israel"),
            emptyMap(),
        )
    private val listHash = ByteArray(32) { it.toByte() }
    private val pin = PlaceListPin("https://example.org/places-v1.bin", listHash.toHexString(), list.size.toLong())

    /** Stands in for the phone's SHA-256: only the untouched list gives the pinned hash. */
    private fun sha256(bytes: ByteArray) = if (bytes.contentEquals(list)) listHash else ByteArray(32)

    private class MemoryFiles : FileStore {
        val files = mutableMapOf<String, ByteArray>()

        override suspend fun read(name: String) = files[name]

        override suspend fun write(
            name: String,
            bytes: ByteArray,
        ) {
            files[name] = bytes.copyOf()
        }

        override suspend fun delete(name: String) {
            files.remove(name)
        }
    }

    /** Serves [body]; counts downloads; fails like a phone with no network when [online] is false. */
    private class FakeDownloader(
        var body: ByteArray,
    ) : Downloader {
        var online = true
        var count = 0

        override suspend fun download(
            url: String,
            maxBytes: Long,
        ): ByteArray {
            if (!online) throw IllegalStateException("No network")
            count++
            return if (body.size > maxBytes) body.copyOf(maxBytes.toInt() + 1) else body
        }
    }

    private fun TestScope.store(
        files: FileStore,
        downloader: Downloader,
    ) = PlaceListStore(pin, files, downloader, StandardTestDispatcher(testScheduler), ::sha256)

    @Test
    fun downloadsOnceThenWorksWithNoNetwork() =
        runTest {
            val files = MemoryFiles()
            val downloader = FakeDownloader(list)
            assertNull(store(files, downloader).load())

            val first = store(files, downloader).run { load() ?: download() }
            assertEquals(
                "Brooklyn, NY",
                first
                    .search("brook")
                    .single()
                    .place.label,
            )
            assertEquals(1, downloader.count)

            downloader.online = false
            val later = store(files, downloader).run { load() ?: download() }
            assertEquals(
                "Jerusalem, Israel",
                later
                    .search("ירושלים")
                    .single()
                    .place.label,
            )
            assertEquals("America/New_York", later.timeZoneAt(40.7, -74.0))
            assertNotNull(later.placeAt(40.7, -74.0))
            assertEquals(1, downloader.count)
        }

    @Test
    fun aTamperedDownloadIsRefusedAndNotSaved() =
        runTest {
            val tampered = list.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }
            val files = MemoryFiles()
            assertFailsWith<PlaceListRejected> { store(files, FakeDownloader(tampered)).download() }
            assertTrue(files.files.isEmpty())
        }

    @Test
    fun aDownloadOfAnotherSizeIsRefused() =
        runTest {
            val files = MemoryFiles()
            assertFailsWith<PlaceListRejected> { store(files, FakeDownloader(list + byteArrayOf(0))).download() }
            assertFailsWith<PlaceListRejected> { store(files, FakeDownloader(list.copyOf(list.size - 1))).download() }
            assertTrue(files.files.isEmpty())
        }

    @Test
    fun aSavedFileChangedOnThePhoneIsRefusedAndDeleted() =
        runTest {
            val files = MemoryFiles()
            val downloader = FakeDownloader(list)
            store(files, downloader).download()
            files.files[PlaceListStore.FILE_NAME]!![20] = 0x7f
            assertNull(store(files, downloader).load())
            assertFalse(PlaceListStore.FILE_NAME in files.files)
            // The next start downloads a good copy again.
            assertNotNull(store(files, downloader).run { load() ?: download() })
            assertEquals(2, downloader.count)
        }

    @Test
    fun aPinMustBeHttpsAndAFullHash() {
        assertFailsWith<IllegalArgumentException> { PlaceListPin("http://example.org/x", pin.sha256, 10) }
        assertFailsWith<IllegalArgumentException> { PlaceListPin(pin.url, "abc", 10) }
        assertFailsWith<IllegalArgumentException> { PlaceListPin(pin.url, pin.sha256.uppercase(), 10) }
        assertFailsWith<IllegalArgumentException> { PlaceListPin(pin.url, pin.sha256, 0) }
    }
}
