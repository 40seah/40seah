package app.fortyseah.location

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Plain HTTPS download with the platform's own TLS. Sends no cookies, no identifiers and a generic user agent;
 * follows only HTTPS redirects (GitHub serves release files from its download host).
 */
class HttpsDownloader : Downloader {
    override suspend fun download(
        url: String,
        maxBytes: Long,
    ): ByteArray =
        withContext(Dispatchers.IO) {
            var current = URL(url)
            for (hop in 0..MAX_REDIRECTS) {
                if (current.protocol != "https") throw IOException("Refusing a download that is not HTTPS")
                val connection = current.openConnection() as HttpsURLConnection
                try {
                    connection.instanceFollowRedirects = false
                    connection.useCaches = false
                    connection.connectTimeout = TIMEOUT_MS
                    connection.readTimeout = TIMEOUT_MS
                    connection.setRequestProperty("User-Agent", USER_AGENT)
                    val code = connection.responseCode
                    if (code in 300..399) {
                        val location =
                            connection.getHeaderField("Location") ?: throw IOException("Redirect without a location")
                        current = URL(current, location)
                        continue
                    }
                    if (code != HttpsURLConnection.HTTP_OK) throw DownloadRefused(code)
                    if (connection.contentLengthLong > maxBytes) throw IOException("Download is larger than expected")
                    return@withContext readAtMost(connection, maxBytes)
                } finally {
                    connection.disconnect()
                }
            }
            throw IOException("Too many redirects")
        }

    private fun readAtMost(
        connection: HttpsURLConnection,
        maxBytes: Long,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        connection.inputStream.use { input ->
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                if (out.size() + n > maxBytes) throw IOException("Download is larger than expected")
                out.write(buffer, 0, n)
            }
        }
        return out.toByteArray()
    }

    private companion object {
        const val MAX_REDIRECTS = 5
        const val TIMEOUT_MS = 30_000
        const val USER_AGENT = "40seah"
    }
}

/** The server answered, but not with the file: the phone is online, so this is not a connection problem. */
class DownloadRefused(
    val code: Int,
) : IOException("Download failed with HTTP $code")
