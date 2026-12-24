package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.testing.Couple
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WipedKeysTest {
    @Test
    fun keysAreWipedAfterEachUse() =
        runTest {
            val crypto = KeysSeen()
            pairAndSync(crypto) { it() }
            assertTrue(crypto.seen.size > 20, "${crypto.seen.size}")
            crypto.assertWiped("all")
        }

    @Test
    fun keysAreWipedWhereverTheAppGivesUp() =
        runTest {
            val whole = KeysSeen()
            pairAndSync(whole) { it() }
            for (call in 1..whole.made) {
                val crypto = KeysSeen()
                pairAndSync(crypto) { step ->
                    // On its own, so that only the step during which the call comes is cancelled.
                    val job = launch(start = CoroutineStart.LAZY) { step() }
                    crypto.onMade = { if (it == call) job.cancel() }
                    job.join()
                }
                crypto.assertWiped("given up at $call")
            }
        }

    @Test
    fun leavingThePageWipesTheCodesKey() =
        runTest {
            val couple = Couple()
            val code = couple.hisSharing.newCode()
            code.forget()
            assertTrue(code.keys.privateKey.all { it == 0.toByte() })
            couple.herSharing.share(code.text)
            assertEquals(ShowResult.NOTHING_YET, couple.hisSharing.lookForCalendar(code))
        }

    /** Every step that uses a key, each through [run]. */
    private suspend fun pairAndSync(
        crypto: PhoneCrypto,
        run: suspend (suspend () -> Unit) -> Unit,
    ) {
        val couple = Couple(crypto = crypto)
        lateinit var code: ShownCode
        run { code = couple.hisSharing.newCode() }
        // Given up before there was a code: another is shown, as he would.
        if (runCatching { code }.isFailure) code = couple.hisSharing.newCode()
        run { couple.herSharing.share(code.text) }
        run { couple.hisSharing.lookForCalendar(code) }
        run { couple.herSharing.sync() }
        couple.sheAdds()
        run { couple.herSharing.sync() }
        run { couple.hisSharing.sync() }
        code.forget()
    }

    /** Keeps the very arrays that were made or used as secrets, to see what becomes of them. */
    private class KeysSeen : PhoneCrypto by JcaPhoneCrypto {
        val seen = mutableListOf<ByteArray>()

        /** How many secrets were made, and what to do as each is. */
        var made = 0
        var onMade: (Int) -> Unit = {}

        fun assertWiped(message: String) = assertTrue(seen.all { key -> key.all { it == 0.toByte() } }, message)

        private fun ByteArray.made() =
            also {
                seen += it
                onMade(++made)
            }

        override fun newKeyPair() = JcaPhoneCrypto.newKeyPair().also { it.privateKey.made() }

        override fun agree(
            privateKey: ByteArray,
            theirPublicKey: ByteArray,
        ): ByteArray? {
            seen += privateKey
            return JcaPhoneCrypto.agree(privateKey, theirPublicKey)?.made()
        }

        // The root, from the salt of two public keys, and the two keys made from it: a box's name is no secret.
        override fun hmacSha256(
            key: ByteArray,
            data: ByteArray,
        ) = JcaPhoneCrypto.hmacSha256(key, data).also {
            if (key.size == PhoneCrypto.KEY) seen += key
            if (key.size == 2 * PhoneCrypto.PUBLIC_KEY || " key " in data.decodeToString()) it.made()
        }
    }
}
