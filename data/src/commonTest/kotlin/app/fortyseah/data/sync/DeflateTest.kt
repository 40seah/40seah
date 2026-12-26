package app.fortyseah.data.sync

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Each phone compresses with its own zlib, so each must read what the other wrote (RFC 1950). */
class DeflateTest {
    private val text = "Synthetic: שלום, א גוטן טאג. Synthetic: שלום, א גוטן טאג."

    /** [text], compressed by neither phone but by Python's zlib. */
    private val compressed =
        (
            "789c0baecc2bc9482dc94cb652b8bef2fa9ceb53afcfd551b83e41e1fa242073c6f5f90a4062c2f5497a0ac1442a04" +
                "00d6572c25"
        ).hexToByteArray()

    @Test
    fun eachPhoneInflatesTheOthersBytes() {
        assertEquals(text, inflate(compressed, LIMIT)?.decodeToString())
        listOf(text.encodeToByteArray(), ByteArray(0), Random(1).nextBytes(300_000), ByteArray(300_000)).forEach {
            assertContentEquals(it, inflate(deflate(it), LIMIT))
        }
    }

    @Test
    fun nothingOverTheLimitIsInflated() {
        val size = 200_000
        val bytes = deflate(ByteArray(size))
        assertEquals(size, inflate(bytes, size.toLong())?.size)
        assertNull(inflate(bytes, size - 1L))
    }

    @Test
    fun cutOrChangedBytesAreRefused() {
        assertNull(inflate(ByteArray(0), LIMIT))
        assertNull(inflate(text.encodeToByteArray(), LIMIT))
        assertNull(inflate(compressed.copyOf(compressed.size - 1), LIMIT))
        assertNull(inflate(compressed.copyOf().also { it[it.lastIndex] = 0 }, LIMIT))
    }

    private companion object {
        const val LIMIT = 1_000_000L
    }
}
