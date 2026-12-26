package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class ShareKeysTest {
    private val crypto = JcaPhoneCrypto

    @Test
    fun bothPhonesDeriveTheSameKeys() {
        val his = crypto.newKeyPair()
        val hers = crypto.newKeyPair()

        fun keys(
            mine: ByteArray,
            theirs: ByteArray,
        ) = shareKeys(crypto, shareRoot(crypto, crypto.agree(mine, theirs)!!, his.publicKey, hers.publicKey))
        val a = keys(hers.privateKey, his.publicKey)
        val b = keys(his.privateKey, hers.publicKey)
        assertContentEquals(a.calendar.key, b.calendar.key)
        assertContentEquals(a.receipt.key, b.receipt.key)
        assertEquals(a.calendar.name, b.calendar.name)
        assertEquals(a.receipt.name, b.receipt.name)
        val four = setOf(a.calendar.name, a.receipt.name, a.calendar.key.toHexString(), a.receipt.key.toHexString())
        assertEquals(4, four.size)
        assertEquals(43, a.calendar.name.length)
    }

    @Test
    fun hkdfMatchesThePublishedVectors() {
        // RFC 5869, appendix A.1 to A.3: input, salt, info, PRK, and the first 32 bytes of the OKM.
        listOf(
            listOf(
                "0b".repeat(22),
                bytes(0x00..0x0c),
                bytes(0xf0..0xf9),
                "077709362c2e32df0ddc3f0dc47bba6390b6c73bb50f9c3122ec844ad7c2b3e5",
                "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf",
            ),
            listOf(
                bytes(0x00..0x4f),
                bytes(0x60..0xaf),
                bytes(0xb0..0xff),
                "06a6b88c5853361a06104c9ceb35b45cef760014904671014a193f40c15fc244",
                "b11e398dc80327a1c8e7f78c596a49344f012eda2d4efad8a050cc4c19afa97c",
            ),
            listOf(
                "0b".repeat(22),
                // No salt is 32 zeros (section 2.2).
                "00".repeat(32),
                "",
                "19ef24a32c717b167f33a91d6f648bdf96596776afdb6377ac434c1c293ccb04",
                "8da4e775a563c18f715f802a063c5a31b8a11f5c5ee1879ec3454e5f3c738d2d",
            ),
        ).map { vector -> vector.map(String::hexToByteArray) }.forEach { (input, salt, info, prk, okm) ->
            assertContentEquals(prk, hkdfExtract(crypto, salt, input))
            assertContentEquals(okm, hkdfExpand(crypto, prk, info))
        }
    }

    @Test
    fun keysAndNamesAreTheSameInEveryVersion() {
        // Worked out by Python's hmac from docs/FILE-FORMATS.md; the numbers stand for keys and need be on no curve.
        val hisPublicKey = ("04" + bytes(1..64)).hexToByteArray()
        val herPublicKey = ("04" + bytes(65..128)).hexToByteArray()
        val keys = shareKeys(crypto, shareRoot(crypto, bytes(0..31).hexToByteArray(), hisPublicKey, herPublicKey))
        assertEquals(
            "0d6c029dc608136318c13a64b78f4ee229b8e73b67504202e9c6bb8796db53bf",
            keys.calendar.key.toHexString(),
        )
        assertEquals("vxOGj4JbRsPHWMTC9NzelkVMpsYNdHITowva9Prf0gg", keys.calendar.name)
        assertEquals("9187a8b742fabc29c2b363dbcb02cfed4bd1c82b46b98fad81b4c46cf6639cf5", keys.receipt.key.toHexString())
        assertEquals("NzteSD2SqzaBIcsJMdKQt379HWJGr1WyttQacvMYW1M", keys.receipt.name)
        assertEquals("PPWFvS32I58MSmOzE2E3crR3ISIkbdBi_b_BH2Por6k", pairingBox(crypto, hisPublicKey))
    }

    private fun bytes(range: IntRange) = range.joinToString("") { it.toByte().toHexString() }
}
