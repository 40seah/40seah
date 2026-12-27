package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.Hlc
import app.fortyseah.testing.freshStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ChecksumTest {
    private fun record(
        table: String,
        id: String,
        contents: String,
    ) = ChangeRecord(table, id, Hlc.ZERO, "synthetic-phone", contents)

    private val entry = record(ChangeRecord.ENTRIES, "a", "{\"note\":\"שלום\"}")
    private val other = record(ChangeRecord.ENTRIES, "b", "{}")
    private val setting = record(ChangeRecord.SETTINGS, "a", "{\"value\":1}")

    private fun sum(vararg records: ChangeRecord) = checksum(records.toList(), JcaPhoneCrypto)

    @Test
    fun theChecksumFollowsTheStoredText() {
        val sum = sum(entry, other, setting)
        assertEquals(sum, sum(setting, other, entry), "in any order")
        val changed =
            listOf(
                listOf(entry.copy(contents = "{\"note\":\"שלוש\"}"), other, setting),
                listOf(entry.copy(contents = entry.contents + "{"), other.copy(contents = "}"), setting),
                listOf(entry, other.copy(rowId = "b{", contents = "}"), setting),
                listOf(entry, other.copy(rowId = "c"), setting),
                listOf(entry, other.copy(table = ChangeRecord.SETTINGS), setting),
                listOf(entry, setting),
            )
        changed.forEach { assertNotEquals(sum, sum(*it.toTypedArray()), "$it") }
    }

    /** Worked out apart from the app: the two phones may have different versions, so the form never changes. */
    @Test
    fun theFormOfTheChecksumIsFrozen() {
        assertEquals("Fw2x6hw2PQXahZfyyEzj86KEWSE4b90sEacokpnIkyk", sum(entry, other, setting))
        assertEquals(
            "47DEQpj8HBSa-_TImW-5JCeuQeRkm5NMpJWZG3hSuFU",
            checksum(freshStore().changeLog.current(), JcaPhoneCrypto),
        )
    }
}
