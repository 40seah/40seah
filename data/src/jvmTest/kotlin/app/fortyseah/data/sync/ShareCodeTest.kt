package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.NewerDataException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShareCodeTest {
    private val key = JcaPhoneCrypto.newKeyPair().publicKey

    /** A code as docs/FILE-FORMATS.md gives it, whatever is in it. */
    private fun code(
        relay: String,
        format: Byte = 1,
        length: Int = relay.length,
    ) = base64Url.encode(byteArrayOf(format) + key + length.toByte() + relay.encodeToByteArray())

    @Test
    fun aCodeReadsBack() {
        listOf("", "https://sync.example.org").forEach { relay ->
            val text = ShareCode(key, relay).encode()
            assertEquals(code(relay), text)
            assertTrue(Regex("[A-Za-z0-9_-]+").matches(text), text)
            val read = assertNotNull(ShareCode.decode(text))
            assertContentEquals(key, read.publicKey)
            assertEquals(relay, read.relay)
        }
    }

    @Test
    fun textThatIsNoCodeIsRefused() {
        listOf("", "https://sync.example.org", "https://a.org/a").forEach { relay ->
            val whole = code(relay)
            listOf(
                whole.dropLast(1),
                whole.dropLast(4),
                base64Url.encode(base64Url.decode(whole) + 0),
                code(relay, length = relay.length + 1),
                "$whole=",
                "$whole ",
            ).forEach { assertNull(ShareCode.decode(it), it) }
        }
        listOf("", "A", "AQ", "https://example.org", "שלום", code("", format = 0)).forEach {
            assertNull(ShareCode.decode(it), it)
        }
    }

    @Test
    fun aCodeWithAnAddressTheAppWouldNotCallIsRefused() {
        listOf("http://sync.example.org", "sync.example.org", "https://a.org/\r\nX: y", "https://\u0000").forEach {
            assertNull(ShareCode.decode(code(it)), it)
        }
    }

    @Test
    fun aCodeOfANewerFormatSaysSo() {
        assertFailsWith<NewerDataException> { ShareCode.decode(code("", format = 2)) }
        assertFailsWith<NewerDataException> { ShareCode.decode(code("", format = -1)) }
    }

    @Test
    fun onlyAnHttpsAddressIsTaken() {
        assertEquals("https://a.org", serverAddress("https://a.org"))
        assertEquals("https://a.org", serverAddress("https://a.org/"))
        assertEquals("https://a.org:8443/sync", serverAddress("https://a.org:8443/sync/"))
        assertEquals("https://a.org:65535", serverAddress("https://a.org:65535"))
        listOf(
            "",
            "http://a.org",
            "a.org",
            "https://",
            "https:///a",
            "https://a.org/a b",
            "https://a.org?a",
            "https://a.org#a",
            "https://user:password@a.org",
            "https://a.org\n",
            "https://a.org:65536",
            // The code gives its length in one byte.
            "https://a.org/" + "a".repeat(255),
        ).forEach { assertNull(serverAddress(it), it) }
    }
}
