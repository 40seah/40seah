package app.fortyseah.data

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Presets
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ExportFileTest {
    private val cipher = JcaExportCipher
    private val text = """{"sync_format_version":1,"records":[]}"""

    @Test
    fun pbkdf2MatchesThePublishedTestVectors() {
        // RFC 7914, section 11.
        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
                "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
            cipher.deriveKey("passwd", "salt".encodeToByteArray(), 1, 64).hex(),
        )
        assertEquals(
            "4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56" +
                "a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d",
            cipher.deriveKey("Password", "NaCl".encodeToByteArray(), 80_000, 64).hex(),
        )
    }

    @Test
    fun pbkdf2MatchesTheJvmsOwn() {
        val salt = cipher.random(16)
        val jvm =
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(PBEKeySpec("correct horse".toCharArray(), salt, 1000, 256))
                .encoded
        assertContentEquals(jvm, cipher.deriveKey("correct horse", salt, 1000, 32))
    }

    @Test
    fun theSamePassphraseOpensTheFile() {
        val file = ExportFile.seal(text, "correct horse", cipher, iterations = 1000)
        assertEquals(text, ExportFile.open(file, "correct horse", cipher))
        // A new salt and nonce every time.
        assertNotEquals(file.hex(), ExportFile.seal(text, "correct horse", cipher, iterations = 1000).hex())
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
        // A crafted iteration count cannot make the phone work for hours.
        val slow = file.copyOf().also { it[10] = 0x7f }
        assertReason(ExportFileException.Reason.NOT_AN_EXPORT) { ExportFile.open(slow, "correct horse", cipher) }
    }

    @Test
    fun anExportRestoresTheSameData() {
        val source = freshStore()
        source.entries.add(EntryType.SIGHTING, at("2026-11-01T16:00:00Z"), brooklyn)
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

    private fun ByteArray.hex(): String = joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
}
