package app.fortyseah.data.sync

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** The app's own HTTP against a server on this machine that answers as each test says. */
class HttpRelayTest {
    private class Request(
        val method: String,
        val address: String,
        val headers: Map<String, List<String>>,
        val body: ByteArray,
    )

    private val requests = mutableListOf<Request>()
    private var respond: (HttpExchange) -> Unit = { it.answer(404) }
    private val threads = Executors.newCachedThreadPool()
    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
            executor = threads
            createContext("/") { exchange ->
                val body = exchange.requestBody.readBytes()
                exchange.run { requests += Request(requestMethod, "$requestURI", requestHeaders.toMap(), body) }
                exchange.use { respond(it) }
            }
            start()
        }
    private val relay = httpRelay("http://127.0.0.1:${server.address.port}")

    @AfterTest
    fun stop() {
        server.stop(0)
        threads.shutdownNow()
    }

    private fun HttpExchange.answer(
        status: Int,
        body: ByteArray = ByteArray(0),
        marked: Boolean = true,
        tag: String? = null,
    ) {
        // Written another way than the app asks for it, as a server in between may.
        if (marked) responseHeaders["sync-relay"] = "1"
        tag?.let { responseHeaders["etag"] = it }
        sendResponseHeaders(status, if (body.isEmpty()) -1 else body.size.toLong())
        responseBody.write(body)
    }

    private val name = "n".repeat(43)
    private val file = byteArrayOf(1, 2, 3)

    /** Each of the relay's six calls, by name. */
    private val calls =
        mapOf<String, suspend () -> Any?>(
            "has" to { relay.has(name) },
            "putPairing" to { relay.putPairing(name, file) },
            "pairing" to { relay.pairing(name) },
            "put" to { relay.put(name, file) },
            "get" to { relay.get(name, "\"tag\"") },
            "delete" to { relay.delete(name) },
        )

    private suspend fun askEach() =
        calls.values.forEach { ask ->
            try {
                ask().let {}
            } catch (e: RelayUnreachable) {
                // Only what was asked is looked at.
            }
        }

    private suspend fun assertFails(
        refused: Boolean,
        message: String? = null,
        call: suspend () -> Any?,
    ) = assertEquals(refused, assertFailsWith<RelayUnreachable>(message) { call() }.refused, message)

    @Test
    fun eachAnswerIsReadAsTheRelayMeansIt() =
        runBlocking {
            respond = { it.answer(304) }
            assertTrue(relay.has(name))
            assertIs<Fetched.Same>(relay.get(name, "\"tag\""))
            respond = { it.answer(404) }
            assertFalse(relay.has(name))
            assertNull(relay.pairing(name))
            assertIs<Fetched.Missing>(relay.get(name, null))
            respond = { it.answer(201) }
            assertTrue(relay.putPairing(name, file))
            respond = { it.answer(412) }
            assertFalse(relay.putPairing(name, file))
            respond = { it.answer(200, file, tag = "\"new\"") }
            assertContentEquals(file, relay.pairing(name))
            val fetched = assertIs<Fetched.File>(relay.get(name, "\"old\""))
            assertContentEquals(file, fetched.bytes)
            assertEquals("\"new\"", fetched.tag)
            respond = { it.answer(200) }
            relay.put(name, file)
            respond = { it.answer(204) }
            relay.delete(name)
            val asked = requests.map { listOf(it.method, it.address, it.headers["If-none-match"]?.single()) }
            assertEquals(
                listOf(
                    listOf("GET", "/m", "*"),
                    listOf("GET", "/m", "\"tag\""),
                    listOf("GET", "/m", "*"),
                    listOf("GET", "/h", null),
                    listOf("GET", "/m", null),
                    listOf("PUT", "/h", null),
                    listOf("PUT", "/h", null),
                    listOf("GET", "/h", null),
                    listOf("GET", "/m", "\"old\""),
                    listOf("PUT", "/m", null),
                    listOf("DELETE", "/m", null),
                ),
                asked,
            )
            requests.filter { it.method == "PUT" }.forEach { assertContentEquals(file, it.body) }
        }

    @Test
    fun aBlockPageCountsAsNoConnection() =
        runBlocking {
            for (status in listOf(200, 201, 204, 304, 404, 412)) {
                val page = if (status in listOf(204, 304)) ByteArray(0) else "<html>Blocked</html>".encodeToByteArray()
                respond = { it.answer(status, page, marked = false) }
                calls.forEach { (call, ask) -> assertFails(refused = false, "$call, $status", ask) }
            }
        }

    @Test
    fun aRedirectIsNotFollowed() =
        runBlocking {
            for (status in listOf(301, 302, 303, 307, 308)) {
                respond = {
                    it.responseHeaders["Location"] = "/elsewhere"
                    it.answer(status)
                }
                calls.forEach { (call, ask) -> assertFails(refused = false, "$call, $status", ask) }
            }
            assertTrue(requests.none { it.address == "/elsewhere" })
        }

    @Test
    fun theHeadersSayNothing() =
        runBlocking {
            respond = {
                it.responseHeaders["Set-Cookie"] = "a=b"
                it.answer(404)
            }
            repeat(2) { askEach() }
            val allowed =
                setOf(
                    "User-agent",
                    "Sync-box-key",
                    "Accept-language",
                    "Host",
                    "Connection",
                    "Accept",
                    "Accept-encoding",
                    "If-none-match",
                    "Content-length",
                    "Content-type",
                )
            assertEquals(2 * calls.size, requests.size)
            for (request in requests) {
                assertEquals(emptySet(), request.headers.keys - allowed)
                assertEquals(listOf("LdhUFrWBcyD5ziwHyNGf"), request.headers["User-agent"])
                assertEquals(listOf("en"), request.headers["Accept-language"])
                assertEquals(listOf("identity"), request.headers["Accept-encoding"])
                assertEquals(listOf(name), request.headers["Sync-box-key"])
                val type = if (request.method == "PUT") listOf("application/octet-stream") else null
                assertEquals(type, request.headers["Content-type"])
            }
        }

    @Test
    fun theNameIsNeverInTheAddress() =
        runBlocking {
            askEach()
            assertEquals(listOf("/m", "/h", "/h", "/m", "/m", "/m"), requests.map { it.address })
        }

    @Test
    fun aBodyWithoutEndIsCutOff() =
        runBlocking {
            // A file, and the page of someone in between, which is not read at all.
            for (status in listOf(200, 404)) {
                val stopped = CountDownLatch(1)
                respond = { exchange ->
                    if (status == 200) exchange.responseHeaders["Sync-Relay"] = "1"
                    exchange.sendResponseHeaders(status, 0)
                    try {
                        while (true) exchange.responseBody.write(ByteArray(64 * 1024))
                    } finally {
                        stopped.countDown()
                    }
                }
                assertFails(refused = false) { relay.get(name, null) }
                // Its writing only fails once the phone closed the connection; the time is for a failure alone.
                assertTrue(withContext(Dispatchers.IO) { stopped.await(5, TimeUnit.SECONDS) }, "$status")
            }
            respond = { it.answer(200, ByteArray(SealedFile.MAX_BYTES + 1)) }
            assertFails(refused = false) { relay.get(name, null) }
            respond = { it.answer(200, ByteArray(SealedFile.MAX_BYTES)) }
            assertEquals(SealedFile.MAX_BYTES, assertIs<Fetched.File>(relay.get(name, null)).bytes.size)
        }

    @Test
    fun itWaitsFifteenSeconds() {
        val connection = relayConnection("http://127.0.0.1", "GET", emptyMap())
        assertEquals(15_000 to 15_000, connection.connectTimeout to connection.readTimeout)
    }

    @Test
    fun aBodyThatEndsEarlyIsNoFile() =
        runBlocking {
            respond = { exchange ->
                exchange.responseHeaders["Sync-Relay"] = "1"
                exchange.sendResponseHeaders(200, 10)
                exchange.responseBody.write(file)
                exchange.responseBody.flush()
            }
            assertFails(refused = false) { relay.get(name, null) }
        }

    @Test
    fun aRefusalIsToldFromNoConnection() =
        runBlocking {
            for (marked in listOf(true, false)) {
                for (status in listOf(429, 500, 503, 599)) {
                    respond = { it.answer(status, marked = marked) }
                    calls.forEach { (call, ask) -> assertFails(refused = true, "$call, $status, $marked", ask) }
                }
                respond = { it.answer(511, marked = marked) }
                calls.forEach { (call, ask) -> assertFails(refused = false, "$call, 511, $marked", ask) }
            }
            respond = { it.answer(404, marked = false) }
            assertFails(refused = false) { relay.get(name, null) }
            respond = { it.answer(413) }
            assertEquals("status 413", assertFailsWith<RelayUnreachable> { relay.put(name, file) }.cause?.message)
            server.stop(0)
            calls.forEach { (call, ask) -> assertFails(refused = false, "$call, no answer", ask) }
        }

    /** The test's own time jumps ahead while nothing else is to be done, so the whole request's limit passes at once. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aServerThatNeverAnswersIsGivenUp() =
        runTest {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { silent ->
                val relay = httpRelay("http://127.0.0.1:${silent.localPort}")
                assertFails(refused = false) { relay.get(name, null) }
                assertEquals(1.minutes, testScheduler.currentTime.milliseconds)
            }
        }

    @Test
    fun aRequestGivenUpWhileItConnectsEndsAtOnce() =
        runBlocking {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { full ->
                // Nobody accepts, so once these have filled its queue, the next waits to connect.
                val queue = List(2) { Socket(full.inetAddress, full.localPort) }
                val asked =
                    async(Dispatchers.Default) { httpRelay("http://127.0.0.1:${full.localPort}").get(name, null) }
                val connects = { calls: Array<StackTraceElement> ->
                    calls.any { it.methodName == "timedFinishConnect" }
                }
                // Both limits are only for a failure: the connection itself is given up after all of its patience.
                withTimeout(PATIENCE / 2) { while (Thread.getAllStackTraces().values.none(connects)) yield() }
                assertNotNull(withTimeoutOrNull(PATIENCE / 2) { asked.cancelAndJoin() })
                queue.forEach { it.close() }
            }
        }

    @Test
    fun aRequestGivenUpClosesItsConnection() =
        runBlocking {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { silent ->
                val relay = httpRelay("http://127.0.0.1:${silent.localPort}")
                val accepted = CompletableDeferred<Unit>()
                val closed =
                    async(Dispatchers.IO) {
                        silent.accept().use {
                            // Only for a failure: a phone that keeps its connection holds it for all of its patience.
                            it.soTimeout = PATIENCE.inWholeMilliseconds.toInt() / 2
                            it.getInputStream().read()
                            accepted.complete(Unit)
                            it.getInputStream().readBytes()
                        }
                    }
                val asked = async { relay.get(name, null) }
                accepted.await()
                asked.cancel()
                // Its end is only reached once the phone closed it.
                assertTrue(closed.await().isNotEmpty())
            }
        }
}
