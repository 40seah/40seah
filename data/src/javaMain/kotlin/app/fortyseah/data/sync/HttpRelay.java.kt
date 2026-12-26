package app.fortyseah.data.sync

import app.fortyseah.data.readAtMost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

actual fun httpRelay(address: String): Relay =
    HttpRelay(address) { method, url, headers, body ->
        suspendCancellableCoroutine { waiting ->
            val connection = relayConnection(url, method, headers)
            val io = Dispatchers.IO.asExecutor()
            // A blocked call fails once its connection is closed. Not on this thread: Android's main one may not do it.
            waiting.invokeOnCancellation { io.execute(connection::disconnect) }
            // Not waited for once cancelled, as nothing ends a call that is still connecting.
            io.execute {
                waiting.resumeWith(runCatching { connection.exchange(body) { waiting.isActive } })
            }
        }
    }

/** Java keeps no cookies and no cache unless an app sets one up; asking for no cache would add headers. */
internal fun relayConnection(
    url: String,
    method: String,
    headers: Map<String, String>,
): HttpURLConnection =
    (URI(url).toURL().openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = PATIENCE.inWholeMilliseconds.toInt()
        readTimeout = PATIENCE.inWholeMilliseconds.toInt()
        instanceFollowRedirects = false
        headers.forEach(::setRequestProperty)
    }

private fun HttpURLConnection.exchange(
    body: ByteArray?,
    wanted: () -> Boolean,
): HttpAnswer? =
    try {
        if (body != null) {
            doOutput = true
            setFixedLengthStreamingMode(body.size)
        }
        connect()
        // Given up before there was a connection to close.
        if (!wanted()) throw IOException()
        if (body != null) outputStream.use { it.write(body) }
        // A connection to the relay is kept for the next request, but no other page is read to its end.
        answer().also { if (it?.marked != true) disconnect() }
    } catch (e: IOException) {
        disconnect()
        null
    }

private fun HttpURLConnection.answer(): HttpAnswer? {
    val status = responseCode
    val read =
        when (status) {
            // Java itself takes a body that ends early for a whole one.
            HttpURLConnection.HTTP_OK -> {
                inputStream.use { it.readAtMost(SealedFile.MAX_BYTES.toLong()) }?.takeIf {
                    contentLengthLong == -1L || contentLengthLong == it.size.toLong()
                }
            }

            else -> {
                ByteArray(0)
            }
        }
    return read?.let { HttpAnswer(status, getHeaderField(MARK) == "1", getHeaderField("ETag"), it) }
}
