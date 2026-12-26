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
    private val crypto = JcaPhoneCrypto
    private val text = """{"sync_format_version":1,"records":[]}"""

    @Test
    fun aFileSealedByTheHandWrittenLoopStillOpens() {
        // A synthetic export, sealed with a precomposed Yiddish passphrase before the change; opened as letter by mark.
        val file =
            (
                "343073656168580a0101000003e89aaa3fec369a56a8945f6cf94a727a335a94fcfa28f60be35eda19eb2cdb9291c5" +
                    "d9be63b82d917fe0c0c495a814056b1bc92aa10a3ef131ab7fa345fc46d7befc642c3a15e6b2a97c6a438463095ac884f5"
            ).hexToByteArray()
        assertEquals(text, ExportFile.open(file, "אַ לאַנגער פּאַראָל", crypto))
    }

    @Test
    fun theSamePassphraseOpensTheFile() {
        val file = ExportFile.seal(text, "correct horse", crypto, iterations = 1000)
        assertEquals(text, ExportFile.open(file, "correct horse", crypto))
        // A new salt and nonce every time.
        assertFalse(file.contentEquals(ExportFile.seal(text, "correct horse", crypto, iterations = 1000)))
    }

    @Test
    fun hebrewPassphrasesMatchInEitherUnicodeForm() {
        // Shin with its dot, written precomposed and as letter plus mark.
        val file = ExportFile.seal(text, "סיסמה שׁ", crypto, iterations = 1000)
        assertEquals(text, ExportFile.open(file, "סיסמה שׁ", crypto))
        val french = ExportFile.seal(text, "café crème", crypto, iterations = 1000)
        assertEquals(text, ExportFile.open(french, "café crème", crypto))
    }

    @Test
    fun aWrongPassphraseOrAChangedFileFailsCleanly() {
        val file = ExportFile.seal(text, "correct horse", crypto, iterations = 1000)
        assertReason(ExportFileException.Reason.WRONG_PASSPHRASE) { ExportFile.open(file, "correct house", crypto) }
        val changed = file.copyOf().also { it[it.size - 20] = (it[it.size - 20].toInt() xor 1).toByte() }
        assertReason(ExportFileException.Reason.WRONG_PASSPHRASE) { ExportFile.open(changed, "correct horse", crypto) }
        // The header is covered too: a different salt byte fails the tag.
        val salt = file.copyOf().also { it[16] = (it[16].toInt() xor 1).toByte() }
        assertReason(ExportFileException.Reason.WRONG_PASSPHRASE) { ExportFile.open(salt, "correct horse", crypto) }
    }

    @Test
    fun otherFilesAreRefused() {
        assertReason(ExportFileException.Reason.NOT_AN_EXPORT) {
            ExportFile.open(text.encodeToByteArray(), "x", crypto)
        }
        val file = ExportFile.seal(text, "correct horse", crypto, iterations = 1000)
        val newer = file.copyOf().also { it[8] = 2 }
        assertReason(ExportFileException.Reason.TOO_NEW) { ExportFile.open(newer, "correct horse", crypto) }
        // A version byte read as signed would make 200 negative, so "not an export".
        val muchNewer = file.copyOf().also { it[8] = 200.toByte() }
        assertReason(ExportFileException.Reason.TOO_NEW) { ExportFile.open(muchNewer, "correct horse", crypto) }
        // A crafted iteration count cannot make the phone work for hours.
        val slow = file.copyOf().also { it[10] = 0x7f }
        assertReason(ExportFileException.Reason.NOT_AN_EXPORT) { ExportFile.open(slow, "correct horse", crypto) }
    }

    @Test
    fun anExportRestoresTheSameData() {
        val source = freshStore()
        source.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
        source.settings.saveHalachic(Presets.custom())
        val file = ExportFile.seal(RecordsFile.write(source), "correct horse", crypto)
        val target = freshStore()
        RecordsFile.apply(target, ExportFile.open(file, "correct horse", crypto))
        assertTrue(target.changeLog.all().isNotEmpty())
        assertEquals(source.changeLog.all(), target.changeLog.all())
    }

    private fun assertReason(
        reason: ExportFileException.Reason,
        block: () -> Unit,
    ) {
        assertEquals(reason, assertFailsWith<ExportFileException> { block() }.reason)
    }
}
