package app.fortyseah.data.sync

import app.fortyseah.data.AesGcm
import app.fortyseah.data.ApplePhoneCrypto
import platform.Foundation.NSData

class AppleKeyAgreementTest : KeyAgreementTest(ApplePhoneCrypto(NoAesGcm))

/** AES-GCM comes from the app's Swift, which a Kotlin test does not have. */
private object NoAesGcm : AesGcm {
    override fun seal(
        key: NSData,
        nonce: NSData,
        plaintext: NSData,
        associatedData: NSData,
    ): NSData = error("No AES-GCM in a Kotlin test")

    override fun open(
        key: NSData,
        nonce: NSData,
        ciphertext: NSData,
        associatedData: NSData,
    ): NSData = error("No AES-GCM in a Kotlin test")
}
