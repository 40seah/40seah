package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class JcaKeyAgreementTest : KeyAgreementTest(JcaPhoneCrypto) {
    @Test
    fun aCoordinatePastThePrimeIsRefused() {
        // The point whose x is 5, and the same point with the curve's prime added to x, which still fits in 32 bytes.
        val y = "459243b9aa581806fe913bce99817ade11ca503c64d9a3c533415c083248fbcc"
        assertNotNull(JcaPhoneCrypto.agree(PRIVATE, ("04" + "5".padStart(64, '0') + y).hexToByteArray()))
        val pastThePrime = "ffffffff00000001000000000000000000000001000000000000000000000004"
        assertNull(JcaPhoneCrypto.agree(PRIVATE, ("04" + pastThePrime + y).hexToByteArray()))
    }
}
