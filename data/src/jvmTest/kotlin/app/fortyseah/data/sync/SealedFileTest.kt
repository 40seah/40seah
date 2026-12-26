package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.openWithNonce
import app.fortyseah.data.sealWithNonce
import app.fortyseah.engine.Engine
import app.fortyseah.store.recordJson
import app.fortyseah.testing.fiveYears
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SealedFileTest {
    private val crypto = JcaPhoneCrypto

    /** A key of 0 to 31, and a name of 32 to 63. */
    private val box = Box("ICEiIyQlJicoKSorLC0uLzAxMjM0NTY3ODk6Ozw9Pj8", ByteArray(32) { it.toByte() })

    /** What a file of format 1 in [box] is bound to. */
    private val formatAndName = byteArrayOf(1) + box.name.encodeToByteArray()

    private fun open(
        bytes: ByteArray,
        box: Box = this.box,
    ) = SealedFile.open(bytes, box, crypto)

    /** A file whose insides are [inside], as only the other phone can make. */
    private fun sealed(inside: ByteArray): ByteArray =
        byteArrayOf(1) + crypto.sealWithNonce(box.key, inside, formatAndName)

    @Test
    fun aFileOpensToWhatWasSealed() {
        listOf("", "שלום, a גוט יאר 🌙\u0000").forEach {
            assertEquals(it, assertIs<Opened.Content>(open(SealedFile.seal(it, box, crypto))).text)
        }
        val years = CalendarFile(number = 1, sentAt = 2, Engine.RULES_NUMBER, RecordsFile.write(fiveYears()))
        val text = recordJson.encodeToString(years)
        val file = SealedFile.seal(text, box, crypto)
        assertEquals(text, assertIs<Opened.Content>(open(file)).text)
        assertTrue(file.size < 200_000, "${text.length} characters are sealed as ${file.size} bytes")
    }

    @Test
    fun aChangedFileDoesNotOpen() {
        listOf(SealedFile.seal("Synthetic", box, crypto), SealedFile.seal(Note.ENDED, box, crypto)).forEach { file ->
            for (at in file.indices) {
                for (bit in 0 until Byte.SIZE_BITS) {
                    val changed = file.copyOf().also { it[at] = (it[at].toInt() xor (1 shl bit)).toByte() }
                    assertEquals(if (at == 0) Opened.Newer else Opened.Unreadable, open(changed), "byte $at, bit $bit")
                }
                assertEquals(Opened.Unreadable, open(file.copyOf(at)), "cut to $at")
            }
            assertEquals(Opened.Unreadable, open(file + 0))
        }
    }

    @Test
    fun aFileUnderAnotherNameDoesNotOpen() {
        val file = SealedFile.seal("Synthetic", box, crypto)
        assertEquals(Opened.Unreadable, open(file, Box(box.name.reversed(), box.key)))
        assertEquals(Opened.Unreadable, open(file, Box(box.name, box.key.reversedArray())))
        val keys = shareKeys(crypto, box.key)
        assertEquals(Opened.Unreadable, open(SealedFile.seal("Synthetic", keys.calendar, crypto), keys.receipt))
    }

    @Test
    fun noTwoFilesShareANonce() {
        val nonces =
            List(1000) {
                SealedFile.seal("Synthetic", box, crypto).copyOfRange(1, 1 + PhoneCrypto.NONCE).toHexString()
            }
        assertEquals(1000, nonces.toSet().size)
    }

    @Test
    fun aNoteOpensWhateverComesLater() {
        // Sealed by Python's cryptography from docs/FILE-FORMATS.md. Never change them: old phones wrote such notes.
        mapOf(
            Note.ENDED to "0101010101010101010101010177a68b510de169e9145c1a6c64d1e4fb8b18a6af6157",
            Note.STOPPED to "010202020202020202020202029b5b6dd4c9a9543f8a15b50a394f12611530dd7779b93905",
        ).forEach { (note, file) ->
            assertEquals(note, assertIs<Opened.Over>(open(file.hexToByteArray())).note)
            assertEquals(note, assertIs<Opened.Over>(open(SealedFile.seal(note, box, crypto))).note)
        }
    }

    @Test
    fun aNoteIsAlwaysWrittenInFormatOne() {
        mapOf(Note.ENDED to "ended", Note.STOPPED to "stopped").forEach { (note, word) ->
            val file = SealedFile.seal(note, box, crypto)
            assertEquals(1, file[0])
            val inside = crypto.openWithNonce(box.key, file.copyOfRange(1, file.size), formatAndName)
            assertContentEquals(byteArrayOf(0) + word.encodeToByteArray(), inside)
        }
    }

    @Test
    fun aFileThatOpensToTooMuchIsRefused() {
        val tooMuch = deflate(ByteArray(16 * 1024 * 1024 + 1))
        assertEquals(Opened.Unreadable, open(sealed(byteArrayOf(1) + tooMuch)))
    }

    @Test
    fun whatThisVersionDoesNotKnowIsNewerAndWhatIsBrokenIsUnreadable() {
        assertEquals(Opened.Newer, open(sealed(byteArrayOf(2) + "Synthetic".encodeToByteArray())))
        assertEquals(Opened.Newer, open(sealed(byteArrayOf(0) + "paused".encodeToByteArray())))
        assertEquals(Opened.Unreadable, open(sealed(byteArrayOf(1) + "Not compressed".encodeToByteArray())))
        assertEquals(Opened.Unreadable, open(sealed(ByteArray(0))))
    }

    @Test
    fun fieldsOfALaterVersionAreIgnored() {
        val file =
            recordJson.decodeFromString<CalendarFile>(
                """{"number":7,"sentAt":1790000000000,"rules":1,"records":"{}","later":{"a":[1]}}""",
            )
        assertEquals(
            listOf(7L, 1_790_000_000_000L, 1, "{}"),
            listOf(file.number, file.sentAt, file.rules, file.records),
        )
        assertEquals(
            Receipt(7, "ab", 1_790_000_000_000, 1, 60),
            recordJson.decodeFromString(
                """{"number":7,"checksum":"ab","takenAt":1790000000000,"rules":1,"everyMinutes":60,"later":true}""",
            ),
        )
    }
}
