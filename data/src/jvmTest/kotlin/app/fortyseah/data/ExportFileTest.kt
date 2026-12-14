package app.fortyseah.data

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Presets
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class ExportFileTest {
    private val cipher = JcaExportCipher
    private val text = """{"sync_format_version":1,"records":[]}"""

    @Test
    fun pbkdf2MatchesThePublishedTestVectors() {
        // RFC 7914, section 11.
        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
                "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
            cipher.deriveKey("passwd", "salt".encodeToByteArray(), 1, 64).toHexString(),
        )
        assertEquals(
            "4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56" +
                "a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d",
            cipher.deriveKey("Password", "NaCl".encodeToByteArray(), 80_000, 64).toHexString(),
        )
    }

    @Test
    fun keysAreTheOnesTheHandWrittenLoopDerived() {
        // Made by the PBKDF2 loop the phone's own replaced (ADR 0025), so a file sealed before the change still opens.
        val salt = ByteArray(16) { it.toByte() }
        mapOf(
            "סיסמה ארוכה" to "90604a006a88e5f6f8f1ec326fcf05590a4860045b4c41441125eed6d6dc5884",
            PRECOMPOSED_YIDDISH to "2f90737edc7a380177eca3d8e657507076fbdab989b7345d6306db7fc9bfd745",
            "cafe\u0301 cre\u0300me" to "b11836398cb4097fb3094f6857857bd8446000a1c7a184b9b8a6a87881d2f025",
            "emoji \uD83D\uDD10 key" to "8363dc6f1106c46e3225e2ad54facdf7e8b5d6ee1661cf6dcf8e3c4f06d5cf95",
            // Half of a surrogate pair, as a paste cut in the middle of an emoji leaves.
            "half \uD83D pair" to "e7efbed4704fafe2d0aabc533ddd5184ce8945542853887386883608ee07f5d1",
        ).forEach { (passphrase, key) ->
            assertEquals(key, cipher.deriveKey(passphrase, salt, 1000, 32).toHexString(), passphrase)
        }
        assertFailsWith<IllegalArgumentException> { cipher.deriveKey("", salt, 1000, 32) }
    }

    @Test
    fun aFileSealedByTheHandWrittenLoopStillOpens() {
        // A synthetic export, sealed with [PRECOMPOSED_YIDDISH] before the change; opened as typed letter by mark.
        val file =
            (
                "343073656168580a0101000003e89aaa3fec369a56a8945f6cf94a727a335a94fcfa28f60be35eda19eb2cdb9291c5" +
                    "d9be63b82d917fe0c0c495a814056b1bc92aa10a3ef131ab7fa345fc46d7befc642c3a15e6b2a97c6a438463095ac884f5"
            ).hexToByteArray()
        assertEquals(text, ExportFile.open(file, "אַ לאַנגער פּאַראָל", cipher))
    }

    @Test
    fun theSamePassphraseOpensTheFile() {
        val file = ExportFile.seal(text, "correct horse", cipher, iterations = 1000)
        assertEquals(text, ExportFile.open(file, "correct horse", cipher))
        // A new salt and nonce every time.
        assertFalse(file.contentEquals(ExportFile.seal(text, "correct horse", cipher, iterations = 1000)))
    }

    @Test
    fun hebrewPassphrasesMatchInEitherUnicodeForm() {
        // Shin with its dot, written precomposed and as letter plus mark.
        val file = ExportFile.seal(text, "סיסמה שׁ", cipher, iterations = 1000)
        assertEquals(text, ExportFile.open(file, "סיסמה שׁ", cipher))
        val french = ExportFile.seal(text, "café crème", cipher, iterations = 1000)
        assertEquals(text, ExportFile.open(french, "café crème", cipher))
    }

    @Test
    fun aWrongPassphraseOrAChangedFileFailsCleanly() {
        val file = ExportFile.seal(text, "correct horse", cipher, iterations = 1000)
        assertReason(ExportFileException.Reason.WRONG_PASSPHRASE) { ExportFile.open(file, "correct house", cipher) }
        val changed = file.copyOf().also { it[it.size - 20] = (it[it.size - 20].toInt() xor 1).toByte() }
        assertReason(ExportFileException.Reason.WRONG_PASSPHRASE) { ExportFile.open(changed, "correct horse", cipher) }
        // The header is covered too: a different salt byte fails the tag.
        val salt = file.copyOf().also { it[16] = (it[16].toInt() xor 1).toByte() }
        assertReason(ExportFileException.Reason.WRONG_PASSPHRASE) { ExportFile.open(salt, "correct horse", cipher) }
    }

    @Test
    fun otherFilesAreRefused() {
        assertReason(ExportFileException.Reason.NOT_AN_EXPORT) {
            ExportFile.open(text.encodeToByteArray(), "x", cipher)
        }
        val file = ExportFile.seal(text, "correct horse", cipher, iterations = 1000)
        val newer = file.copyOf().also { it[8] = 2 }
        assertReason(ExportFileException.Reason.TOO_NEW) { ExportFile.open(newer, "correct horse", cipher) }
        // A version byte read as signed would make 200 negative, so "not an export".
        val muchNewer = file.copyOf().also { it[8] = 200.toByte() }
        assertReason(ExportFileException.Reason.TOO_NEW) { ExportFile.open(muchNewer, "correct horse", cipher) }
        // A crafted iteration count cannot make the phone work for hours.
        val slow = file.copyOf().also { it[10] = 0x7f }
        assertReason(ExportFileException.Reason.NOT_AN_EXPORT) { ExportFile.open(slow, "correct horse", cipher) }
    }

    @Test
    fun anExportRestoresTheSameData() {
        val source = freshStore()
        source.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
        source.settings.saveHalachic(Presets.custom())
        val file = ExportFile.seal(RecordsFile.write(source), "correct horse", cipher)
        val target = freshStore()
        RecordsFile.apply(target, ExportFile.open(file, "correct horse", cipher))
        assertTrue(target.changeLog.all().isNotEmpty())
        assertEquals(source.changeLog.all(), target.changeLog.all())
    }

    private fun assertReason(
        reason: ExportFileException.Reason,
        block: () -> Unit,
    ) {
        assertEquals(reason, assertFailsWith<ExportFileException> { block() }.reason)
    }

    private companion object {
        /** A Yiddish passphrase typed with single-character pointed letters, which NFC splits into letter and mark. */
        const val PRECOMPOSED_YIDDISH = "\uFB2E \u05DC\uFB2E\u05E0\u05D2\u05E2\u05E8 \uFB44\uFB2E\u05E8\uFB2F\u05DC"
    }
}
