package app.fortyseah.ui.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewPassphraseTest {
    @Test
    fun aRepeatStillBeingTypedIsNoMismatch() {
        val typed = "Correct horse 7!"
        (0..typed.length).forEach { n -> assertFalse(NewPassphrase(typed, typed.take(n)).mismatch, typed.take(n)) }
        assertFalse(NewPassphrase(typed, typed.dropLast(1)).ready)
        assertTrue(NewPassphrase(typed, typed).ready)
    }

    @Test
    fun aWrongCharacterOrAnExtraOneIsAMismatchAtOnce() {
        assertTrue(NewPassphrase("abcdefgh", "abX").mismatch)
        assertTrue(NewPassphrase("abcdefgh", "abcdefghi").mismatch)
        assertTrue(NewPassphrase("abcdefgh", "Abcdefgh").mismatch)
        assertFalse(NewPassphrase("abcdefgh", "abcdefgX").ready)
    }

    @Test
    fun aShortPassphraseIsFlaggedOnlyOnceItsRepeatBegins() {
        assertFalse(NewPassphrase("abc", "").tooShort)
        assertTrue(NewPassphrase("abc", "a").tooShort)
        assertFalse(NewPassphrase("abc", "abc").ready)
        assertFalse(NewPassphrase("abcdefgh", "a").tooShort)
    }

    @Test
    fun aNewPassphraseAsTextNeverHoldsThePassphrase() {
        val typed = "synthetic passphrase"
        assertFalse(typed in NewPassphrase(typed, typed).toString())
    }
}
