package app.fortyseah.data.sync

import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The server that holds the sealed files. Every call throws [RelayUnreachable] when it did not get through. */
interface Relay {
    /** Whether the box [name] holds a file, without fetching it. */
    suspend fun has(name: String): Boolean

    /** Leaves her key in a pairing box; false when the box already has one. */
    suspend fun putPairing(
        name: String,
        body: ByteArray,
    ): Boolean

    /** The key in a pairing box, or null when there is none. */
    suspend fun pairing(name: String): ByteArray?

    suspend fun put(
        name: String,
        body: ByteArray,
    )

    /** The file in the box [name], unless it is still the one of [tag]. */
    suspend fun get(
        name: String,
        tag: String?,
    ): Fetched

    suspend fun delete(name: String)
}

sealed interface Fetched {
    data object Same : Fetched

    data object Missing : Fetched

    class File(
        val bytes: ByteArray,
        val tag: String,
    ) : Fetched
}

/**
 * No answer of the relay came, or it [refused]: 429 or 5xx, so the server is busy. A [cause] says only the kind of
 * failure, never an address or a name, since a problem report shows its message.
 */
class RelayUnreachable(
    val refused: Boolean,
    cause: Throwable? = null,
) : Exception(cause)

const val STANDARD_RELAY = "https://sync.42seah.org"

/** The relay at [address], over the phone's own HTTP. */
expect fun httpRelay(address: String): Relay

/** Frozen with the first release: the rule in front of the server lets only this through. It says nothing of the app. */
private const val USER_AGENT = "LdhUFrWBcyD5ziwHyNGf"
private const val BOX = "Sync-Box-Key"
private const val HELD = "If-None-Match"

/** What only the relay answers with, so that the page of an internet filter or a hotel's Wi-Fi is not taken for it. */
internal const val MARK = "Sync-Relay"

/** How long the phone waits for a connection, and for the next bytes. */
internal val PATIENCE = 15.seconds

/** For a whole request: one that trickles on would keep "Stop sharing" waiting. 256 KiB fit even at 5 KB a second. */
private val LONGEST_REQUEST = 1.minutes

/** What the phone sends with every request, in place of its own values, which name the app, the phone or its languages. */
internal val FIXED_HEADERS =
    mapOf("User-Agent" to USER_AGENT, "Accept" to "*/*", "Accept-Encoding" to "identity", "Accept-Language" to "en")

internal class HttpAnswer(
    val status: Int,
    /** Whether it has the relay's [MARK]. */
    val marked: Boolean,
    val tag: String?,
    /** Only of a 200: nothing else is read. */
    val body: ByteArray,
)

/** One request to [url]; null when no whole answer came, or more than [SealedFile.MAX_BYTES]. */
internal typealias HttpExchange =
    suspend (method: String, url: String, headers: Map<String, String>, body: ByteArray?) -> HttpAnswer?

/** What is asked and how an answer is read, the same on both phones; [exchange] is all that each does itself. */
internal class HttpRelay(
    private val address: String,
    private val exchange: HttpExchange,
) : Relay {
    override suspend fun has(name: String) =
        ask("GET", FILE, name, held = "*", expected = setOf(304, 404)).status == 304

    override suspend fun putPairing(
        name: String,
        body: ByteArray,
    ) = ask("PUT", PAIRING, name, body, expected = setOf(201, 412)).status == 201

    override suspend fun pairing(name: String) =
        ask("GET", PAIRING, name, expected = setOf(200, 404)).takeIf { it.status == 200 }?.body

    override suspend fun put(
        name: String,
        body: ByteArray,
    ) {
        require(body.size <= SealedFile.MAX_BYTES) { "Too big for the relay" }
        ask("PUT", FILE, name, body, expected = setOf(200))
    }

    override suspend fun get(
        name: String,
        tag: String?,
    ): Fetched {
        val held = tag?.ifEmpty { null }
        val answer = ask("GET", FILE, name, held = held, expected = setOfNotNull(200, 404, held?.let { 304 }))
        return when (answer.status) {
            200 -> Fetched.File(answer.body, answer.tag.orEmpty())
            304 -> Fetched.Same
            else -> Fetched.Missing
        }
    }

    override suspend fun delete(name: String) {
        ask("DELETE", FILE, name, expected = setOf(204))
    }

    private suspend fun ask(
        method: String,
        path: String,
        name: String,
        body: ByteArray? = null,
        held: String? = null,
        expected: Set<Int>,
    ): HttpAnswer {
        val headers =
            buildMap {
                putAll(FIXED_HEADERS)
                put(BOX, name)
                held?.let { put(HELD, it) }
                // Left out, Java names a web form's type.
                if (body != null) put("Content-Type", "application/octet-stream")
            }
        val answer =
            withTimeoutOrNull(LONGEST_REQUEST) { exchange(method, address + path, headers, body) }
                ?: throw RelayUnreachable(refused = false)
        // Marked or not, as Cloudflare refuses in front of the relay. 511 is a Wi-Fi's login page.
        val refused = answer.status == 429 || (answer.status in 500..599 && answer.status != 511)
        if (refused || !answer.marked || answer.status !in expected) {
            throw RelayUnreachable(refused, IllegalStateException("status ${answer.status}"))
        }
        return answer
    }

    private companion object {
        const val FILE = "/m"
        const val PAIRING = "/h"
    }
}
