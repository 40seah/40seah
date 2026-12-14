package app.fortyseah.location

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * No cookies, no identifiers, a generic user agent. `HttpsURLConnection` never follows a redirect off HTTPS, so one
 * comes back as [DownloadRefused].
 */
class HttpsDownloader : Downloader {
    override suspend fun download(
        url: String,
        maxBytes: Long,
    ): ByteArray =
        withContext(Dispatchers.IO) {
            val connection =
                URL(url).openConnection() as? HttpsURLConnection
                    ?: throw IOException("Refusing a download that is not HTTPS")
            try {
                connection.useCaches = false
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.setRequestProperty("User-Agent", USER_AGENT)
                val code = connection.responseCode
                if (code != HttpsURLConnection.HTTP_OK) throw DownloadRefused(code)
                val body =
                    if (connection.contentLengthLong > maxBytes) {
                        null
                    } else {
                        connection.inputStream.use { it.readAtMost(maxBytes) }
                    }
                body ?: throw IOException("Download is larger than expected")
            } finally {
                connection.disconnect()
            }
        }

    private companion object {
        const val TIMEOUT_MS = 30_000
        const val USER_AGENT = "40seah"
    }
}

/** The server answered, but not with the file: the phone is online, so this is not a connection problem. */
class DownloadRefused(
    val code: Int,
) : IOException("Download failed with HTTP $code")
