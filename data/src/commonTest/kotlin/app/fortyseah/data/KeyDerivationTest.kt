package app.fortyseah.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Each phone's PBKDF2 must give the same key from the same passphrase, so an export opens on either phone. */
abstract class KeyDerivationTest(
    /** The phone's [ExportCipher.deriveKey]: passphrase, salt, iterations and size in bytes. */
    private val deriveKey: (String, ByteArray, Int, Int) -> ByteArray,
) {
    @Test
    fun pbkdf2MatchesThePublishedTestVectors() {
        // RFC 7914, section 11.
        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
                "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
            deriveKey("passwd", "salt".encodeToByteArray(), 1, 64).toHexString(),
        )
        assertEquals(
            "4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56" +
                "a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d",
            deriveKey("Password", "NaCl".encodeToByteArray(), 80_000, 64).toHexString(),
        )
    }

    @Test
    fun keysAreTheOnesTheHandWrittenLoopDerived() {
        // Made by the PBKDF2 loop the phone's own replaced (ADR 0025), so a file sealed before the change still opens.
        val salt = ByteArray(16) { it.toByte() }
        mapOf(
            "סיסמה ארוכה" to "90604a006a88e5f6f8f1ec326fcf05590a4860045b4c41441125eed6d6dc5884",
            PRECOMPOSED_YIDDISH to "2f90737edc7a380177eca3d8e657507076fbdab989b7345d6306db7fc9bfd745",
            "café crème" to "b11836398cb4097fb3094f6857857bd8446000a1c7a184b9b8a6a87881d2f025",
            "emoji 🔐 key" to "8363dc6f1106c46e3225e2ad54facdf7e8b5d6ee1661cf6dcf8e3c4f06d5cf95",
            // Half of a surrogate pair, as a paste cut in the middle of an emoji leaves.
            "half \uD83D pair" to "e7efbed4704fafe2d0aabc533ddd5184ce8945542853887386883608ee07f5d1",
        ).forEach { (passphrase, key) ->
            assertEquals(key, deriveKey(passphrase, salt, 1000, 32).toHexString(), passphrase)
        }
        assertFailsWith<IllegalArgumentException> { deriveKey("", salt, 1000, 32) }
    }

    private companion object {
        /** A Yiddish passphrase typed with single-character pointed letters, which NFC splits into letter and mark. */
        const val PRECOMPOSED_YIDDISH = "אַ לאַנגער פּאַראָל"
    }
}
