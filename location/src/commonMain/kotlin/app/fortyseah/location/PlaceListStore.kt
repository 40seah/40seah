package app.fortyseah.location

import app.fortyseah.engine.place.PlaceFile
import app.fortyseah.engine.place.PlaceIndex
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The one city list file this app accepts: where it is published and its exact size and SHA-256. A file with
 * any other size or hash is refused, wherever it came from.
 */
data class PlaceListPin(
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
) {
    init {
        require(url.startsWith("https://")) { "The city list is only fetched over HTTPS" }
        val isLowercaseHex = sha256.all { it in '0'..'9' || it in 'a'..'f' }
        require(sha256.length == 64 && isLowercaseHex) { "SHA-256 must be 64 lowercase hex digits" }
        require(sizeBytes in 1..MAX_BYTES) { "Unexpected city list size: $sizeBytes" }
    }

    /** Whether [bytes] are exactly the pinned file; [digest] is the phone's own SHA-256. */
    fun matches(
        bytes: ByteArray,
        digest: (ByteArray) -> ByteArray,
    ): Boolean = bytes.size.toLong() == sizeBytes && digest(bytes).toHexString() == sha256

    companion object {
        /** No city list is larger than this; a bigger download stops early. */
        const val MAX_BYTES: Long = 64L * 1024 * 1024
    }
}

/** Fetches a file over HTTPS. One small implementation per phone. */
interface Downloader {
    /** The body at [url], or an exception. Stops and fails once more than [maxBytes] arrive. */
    suspend fun download(
        url: String,
        maxBytes: Long,
    ): ByteArray
}

/** The app's private files, by name. One small implementation per phone. */
interface FileStore {
    suspend fun read(name: String): ByteArray?

    /** Replaces the file in one step, so a crash never leaves half a file. */
    suspend fun write(
        name: String,
        bytes: ByteArray,
    )

    suspend fun delete(name: String)
}

/** The downloaded or saved file is not the pinned city list. Nothing was saved. */
class PlaceListRejected(
    message: String,
) : Exception(message)

/**
 * Downloads the offline city list once, checks it against [pin], keeps it in the app's private files, and
 * reads it back. The saved copy is checked again on every load, so a file changed on the phone is refused too.
 * [sha256] is the phone's own hash (`MessageDigest` on Android), handed in like the downloader and the files.
 */
class PlaceListStore(
    private val pin: PlaceListPin,
    private val files: FileStore,
    private val downloader: Downloader,
    private val work: CoroutineDispatcher = Dispatchers.Default,
    private val sha256: (ByteArray) -> ByteArray,
) {
    /** The saved city list, or null when there is none or it is not the pinned file (it is then deleted). */
    suspend fun load(): PlaceIndex? {
        val bytes = files.read(FILE_NAME) ?: return null
        val index = withContext(work) { if (pin.matches(bytes, sha256)) parse(bytes) else null }
        if (index == null) files.delete(FILE_NAME)
        return index
    }

    /**
     * Downloads the city list, refuses it unless it is exactly the pinned file, then saves and reads it.
     * Throws [PlaceListRejected] for a wrong file, or the downloader's exception when there is no network.
     */
    suspend fun download(): PlaceIndex {
        val bytes = downloader.download(pin.url, pin.sizeBytes)
        val index =
            withContext(work) {
                if (!pin.matches(bytes, sha256)) {
                    throw PlaceListRejected("The city list's size or SHA-256 is not the app's")
                }
                parse(bytes) ?: throw PlaceListRejected("The city list could not be read")
            }
        files.write(FILE_NAME, bytes)
        return index
    }

    /** Removes the saved city list. */
    suspend fun clear() = files.delete(FILE_NAME)

    private fun parse(bytes: ByteArray): PlaceIndex? =
        try {
            PlaceFile.read(bytes)
        } catch (_: IllegalArgumentException) {
            null
        }

    companion object {
        /** The saved file's name. It does not say what the app is for. */
        const val FILE_NAME: String = "places.bin"
    }
}
