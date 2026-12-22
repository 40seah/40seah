package app.fortyseah.data.sync

import app.fortyseah.data.PhoneCrypto
import app.fortyseah.testing.thorough
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Each phone's key agreement and hashes must give the published answers, so both phones derive the same keys. */
abstract class KeyAgreementTest(
    private val crypto: PhoneCrypto,
) {
    @Test
    fun theAgreedSecretIsNistsPublishedOne() =
        assertEquals(
            "46fc62106420ff012e54a434fbdd2d25ccc5852060561e68040dd7778997bd7b",
            crypto.agree(PRIVATE, THEIR_PUBLIC)?.toHexString(),
        )

    @Test
    fun aPointOffTheCurveIsRefused() =
        assertNull(crypto.agree(PRIVATE, THEIR_PUBLIC.copyOf().also { it[64] = (it[64] + 1).toByte() }))

    @Test
    fun bytesThatAreNoPublicKeyAreRefused() {
        assertNull(crypto.agree(PRIVATE, ByteArray(0)))
        assertNull(crypto.agree(PRIVATE, ByteArray(65)))
        assertNull(crypto.agree(PRIVATE, THEIR_PUBLIC.copyOf(64)))
        assertNull(crypto.agree(PRIVATE, THEIR_PUBLIC + 0))
        // The same point written the short way (X9.62), which the code never holds.
        assertNull(crypto.agree(PRIVATE, byteArrayOf(2) + THEIR_PUBLIC.copyOfRange(1, 33)))
    }

    @Test
    fun newKeyPairsAreWholeAndAgree() {
        // One number in 256 starts with a zero byte, which must be kept.
        repeat(if (thorough) 1000 else 10) {
            val his = crypto.newKeyPair()
            val hers = crypto.newKeyPair()
            assertEquals(65, his.publicKey.size)
            assertEquals(97, his.privateKey.size)
            assertContentEquals(his.publicKey, his.privateKey.copyOf(65))
            val agreed = crypto.agree(his.privateKey, hers.publicKey)
            assertEquals(32, agreed?.size)
            assertContentEquals(agreed, crypto.agree(hers.privateKey, his.publicKey))
        }
    }

    @Test
    fun hmacMatchesThePublishedVector() =
        // RFC 4231, section 4.3, test case 2.
        assertEquals(
            "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843",
            crypto
                .hmacSha256("Jefe".encodeToByteArray(), "what do ya want for nothing?".encodeToByteArray())
                .toHexString(),
        )

    @Test
    fun sha256MatchesThePublishedVectors() =
        // NIST CAVP, SHA256ShortMsg.rsp, Len = 0 and 24.
        mapOf(
            "" to "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            "b4190e" to "dff2e73091f6c05e528896c4c831b9448653dc2ff043528f6769437bc7b975c2",
        ).forEach { (message, hash) -> assertEquals(hash, crypto.sha256(message.hexToByteArray()).toHexString()) }

    protected companion object {
        // NIST CAVP, KAS_ECC_CDH_PrimitiveTest.txt, P-256, COUNT = 0.
        val THEIR_PUBLIC =
            (
                "04700c48f77f56584c5cc632ca65640db91b6bacce3a4df6b42ce7cc838833d287" +
                    "db71e509e3fd9b060ddb20ba5c51dcc5948d46fbf640dfe0441782cab85fa4ac"
            ).hexToByteArray()

        /** The public key, then the scalar. */
        val PRIVATE =
            (
                "04ead218590119e8876b29146ff89ca61770c4edbbf97d38ce385ed281d8a6b230" +
                    "28af61281fd35e2fa7002523acc85a429cb06ee6648325389f59edfce1405141" +
                    "7d7dc5f71eb29ddaf80d6214632eeae03d9058af1fb6d22ed80badb62bc1a534"
            ).hexToByteArray()
    }
}
