package app.fortyseah.data.sync

import app.fortyseah.data.phoneCrypto
import java.security.KeyStore
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Run by `docker/dev.sh devicetest`: only a phone has Android's key store and its crypto, which is not the JVM's. */
class PhoneKeyLockTest {
    private val root = ByteArray(32) { it.toByte() }

    @AfterTest
    fun forget() = AndroidKeyLock().forget()

    @Test
    fun theRootKeyOpensAfterAReopen() {
        val locked = AndroidKeyLock().lock(root)
        assertContentEquals(root, AndroidKeyLock().unlock(locked))
    }

    @Test
    fun aDeletedKeyIsLostAndNotBusy() {
        val locked = AndroidKeyLock().lock(root)
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("sharing")
        assertNull(AndroidKeyLock().unlock(locked))
    }

    @Test
    fun aForgottenKeyOpensNothing() {
        val lock = AndroidKeyLock()
        val locked = lock.lock(root)
        lock.forget()
        assertNull(lock.unlock(locked))
        lock.lock(root)
        assertNull(lock.unlock(locked), "a new key does not open it either")
    }

    @Test
    fun androidsCryptoReadsWhatTheJvmSealed() {
        val crypto = assertNotNull(phoneCrypto())
        // The box and the note of SealedFileTest, and the text of DeflateTest sealed in the same way.
        val box = Box("ICEiIyQlJicoKSorLC0uLzAxMjM0NTY3ODk6Ozw9Pj8", root)
        val note = "0101010101010101010101010177a68b510de169e9145c1a6c64d1e4fb8b18a6af6157"
        assertEquals(Note.ENDED, assertIs<Opened.Over>(SealedFile.open(note.hexToByteArray(), box, crypto)).note)
        val text =
            "01030303030303030303030303ef33a0dda55e79df9670cf327bf8ecb9e8ac6a1b8957f364d305785ce5d88d72e8c5c927" +
                "afc71527bde23e04aa0f171ef30020808ee880abc4a04e0f3155d6c6bf700b79f4"
        assertEquals(
            "Synthetic: שלום, א גוטן טאג. Synthetic: שלום, א גוטן טאג.",
            assertIs<Opened.Content>(SealedFile.open(text.hexToByteArray(), box, crypto)).text,
        )
    }
}
