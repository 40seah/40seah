package app.fortyseah.data.sync

import app.fortyseah.data.readAtMost
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

internal actual fun deflate(data: ByteArray): ByteArray =
    ByteArrayOutputStream().also { out -> DeflaterOutputStream(out).use { it.write(data) } }.toByteArray()

internal actual fun inflate(
    data: ByteArray,
    limit: Long,
): ByteArray? =
    try {
        InflaterInputStream(data.inputStream()).use { it.readAtMost(limit) }
    } catch (e: IOException) {
        null
    }
