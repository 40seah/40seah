package app.fortyseah.data.sync

import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.openWithNonce
import app.fortyseah.data.sealWithNonce
import kotlinx.serialization.Serializable

/**
 * That sharing is over: she ended it, or he stopped. A note's form is frozen, always format 1 and these [word]s, so a
 * phone with an old version understands it whatever comes later.
 */
enum class Note(
    internal val word: String,
) {
    ENDED("ended"),
    STOPPED("stopped"),
}

/** What a sealed file held. */
sealed interface Opened {
    class Content(
        val text: String,
    ) : Opened

    class Over(
        val note: Note,
    ) : Opened

    /** Written by a newer version of the app. */
    data object Newer : Opened

    data object Unreadable : Opened
}

/** The file the relay holds; its form is in docs/FILE-FORMATS.md. */
object SealedFile {
    /** The relay takes no bigger file. Whoever sends or fetches one checks this: [seal] and [open] do not. */
    const val MAX_BYTES: Int = 256 * 1024

    /** One that opens to more is refused, or it could fill the phone's memory. A full calendar opens to about 4 MiB. */
    private const val MAX_TEXT_BYTES = 16L * 1024 * 1024

    /** A later format is for texts only: a [Note] is always written in format 1, or old phones could not read it. */
    private const val FORMAT: Byte = 1
    private const val NOTE: Byte = 0
    private const val TEXT: Byte = 1

    fun seal(
        text: String,
        box: Box,
        crypto: PhoneCrypto,
    ): ByteArray = seal(TEXT, deflate(text.encodeToByteArray()), box, crypto)

    fun seal(
        note: Note,
        box: Box,
        crypto: PhoneCrypto,
    ): ByteArray = seal(NOTE, note.word.encodeToByteArray(), box, crypto)

    private fun seal(
        kind: Byte,
        content: ByteArray,
        box: Box,
        crypto: PhoneCrypto,
    ): ByteArray = byteArrayOf(FORMAT) + crypto.sealWithNonce(box.key, byteArrayOf(kind) + content, boundTo(box))

    /** Never throws, whatever [bytes] are. */
    fun open(
        bytes: ByteArray,
        box: Box,
        crypto: PhoneCrypto,
    ): Opened {
        if (bytes.isEmpty()) return Opened.Unreadable
        if (bytes[0] != FORMAT) return Opened.Newer
        val inside = crypto.openWithNonce(box.key, bytes.copyOfRange(1, bytes.size), boundTo(box))
        if (inside == null || inside.isEmpty()) return Opened.Unreadable
        val content = inside.copyOfRange(1, inside.size)
        return when (inside[0]) {
            NOTE -> {
                val word = content.decodeToString()
                Note.entries.firstOrNull { it.word == word }?.let(Opened::Over) ?: Opened.Newer
            }

            TEXT -> {
                inflate(content, MAX_TEXT_BYTES)?.let { Opened.Content(it.decodeToString()) } ?: Opened.Unreadable
            }

            else -> {
                Opened.Newer
            }
        }
    }

    /** Authenticated with the file, so it opens only as this format and under this box's name. */
    private fun boundTo(box: Box): ByteArray = byteArrayOf(FORMAT) + box.name.encodeToByteArray()
}

/** Her calendar as sent: [records] are a [app.fortyseah.data.RecordsFile], and [number] goes up with each file. */
@Serializable
class CalendarFile(
    val number: Long,
    val sentAt: Long,
    val rules: Int,
    val records: String,
)

/** What his phone last took: the calendar's [number] and [checksum], and how often it checks for a new one. */
@Serializable
data class Receipt(
    val number: Long,
    val checksum: String,
    val takenAt: Long,
    val rules: Int,
    val everyMinutes: Int,
)
