package app.fortyseah.location

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Reads the whole stream, or null once it turns out to hold more than [limit] bytes. */
fun InputStream.readAtMost(limit: Long): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (true) {
        val n = read(buffer)
        if (n < 0) return out.toByteArray()
        if (out.size() + n > limit) return null
        out.write(buffer, 0, n)
    }
}
