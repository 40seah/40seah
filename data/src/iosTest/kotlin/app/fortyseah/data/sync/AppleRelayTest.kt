package app.fortyseah.data.sync

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

/** What HttpRelayTest checks of the JVM's requests, of the iPhone's. */
class AppleRelayTest {
    private val configuration = relayConfiguration()
    private var respond: LocalServer.Connection.() -> Unit = {}
    private val server = LocalServer { respond() }
    private val relay = httpRelay(server.address)
    private val name = "n".repeat(43)

    @AfterTest
    fun stop() = server.stop()

    /** The relay's answer with a file, of which [size] bytes are promised. */
    private fun LocalServer.Connection.sendFile(
        size: Int,
        bytes: ByteArray = ByteArray(size),
    ): Boolean =
        send(
            """
            HTTP/1.1 200 OK
            Sync-Relay: 1
            ETag: "new"
            Content-Length: $size
            Connection: close
            """,
        ) && send(bytes)

    private suspend fun assertNoFile() =
        assertFalse(assertFailsWith<RelayUnreachable> { relay.get(name, null) }.refused)

    @Test
    fun nothingIsKept() {
        assertFalse(configuration.HTTPShouldSetCookies)
        assertNull(configuration.HTTPCookieStorage)
        assertNull(configuration.URLCredentialStorage)
        assertNull(configuration.URLCache)
        assertEquals(NSURLRequestReloadIgnoringLocalCacheData, configuration.requestCachePolicy)
    }

    @Test
    fun itWaitsFifteenSeconds() = assertEquals(15.0, configuration.timeoutIntervalForRequest)

    @Test
    fun aRedirectIsNotFollowed() =
        runBlocking {
            respond = {
                send(
                    """
                    HTTP/1.1 302 Found
                    Sync-Relay: 1
                    Location: /elsewhere
                    Content-Length: 0
                    Connection: close
                    """,
                )
            }
            assertNoFile()
            assertEquals(listOf("GET /m HTTP/1.1"), server.heads.map { it.first() })
        }

    @Test
    fun aBodyOverTheLimitIsCutOff() =
        runBlocking {
            respond = { sendFile(SealedFile.MAX_BYTES) }
            assertEquals(SealedFile.MAX_BYTES, assertIs<Fetched.File>(relay.get(name, null)).bytes.size)
            respond = { sendFile(SealedFile.MAX_BYTES + 1) }
            assertNoFile()
            val stopped = CompletableDeferred<Unit>()
            respond = {
                if (sendFile(Int.MAX_VALUE, ByteArray(0))) while (send(ByteArray(64 * 1024))) continue
                stopped.complete(Unit)
            }
            assertNoFile()
            // Its writing only fails once the phone closed the connection; the time is for a failure alone.
            withTimeout(PATIENCE / 2) { stopped.await() }
        }

    @Test
    fun aBodyThatEndsEarlyIsNoFile() =
        runBlocking {
            val file = byteArrayOf(1, 2, 3)
            respond = { sendFile(file.size, file) }
            val fetched = assertIs<Fetched.File>(relay.get(name, null))
            assertContentEquals(file, fetched.bytes)
            assertEquals("\"new\"", fetched.tag)
            respond = { sendFile(10, file) }
            assertNoFile()
        }

    @Test
    fun aRequestGivenUpClosesItsConnection() =
        runBlocking {
            val asked = CompletableDeferred<Unit>()
            val closed = CompletableDeferred<Unit>()
            respond = {
                asked.complete(Unit)
                while (receive() != null) continue
                closed.complete(Unit)
            }
            val answer = async { relay.get(name, null) }
            asked.await()
            answer.cancel()
            // Only for a failure: a phone that keeps its connection holds it for all of its patience.
            withTimeout(PATIENCE / 2) { closed.await() }
        }

    @Test
    fun theHeadersSayNothing() =
        runBlocking {
            respond = {
                send(
                    """
                    HTTP/1.1 404 Not Found
                    Sync-Relay: 1
                    Set-Cookie: a=b
                    Content-Length: 0
                    Connection: close
                    """,
                )
            }
            repeat(2) { assertFalse(relay.get(name, "\"tag\"") is Fetched.File) }
            val allowed =
                setOf(
                    "user-agent",
                    "sync-box-key",
                    "accept-language",
                    "host",
                    "connection",
                    "accept",
                    "accept-encoding",
                    "if-none-match",
                    // iOS's own, the same for everyone: how urgent the request is (RFC 9218).
                    "priority",
                )
            assertEquals(2, server.heads.size)
            for (head in server.heads) {
                val headers = head.drop(1).associate { it.substringBefore(": ").lowercase() to it.substringAfter(": ") }
                assertEquals(emptySet(), headers.keys - allowed)
                assertEquals("LdhUFrWBcyD5ziwHyNGf", headers["user-agent"])
                assertEquals("en", headers["accept-language"])
                assertEquals("identity", headers["accept-encoding"])
                assertEquals(name, headers["sync-box-key"])
                assertEquals("\"tag\"", headers["if-none-match"])
            }
        }
}
