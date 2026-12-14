package app.fortyseah.data

class JcaKeyDerivationTest : KeyDerivationTest(JcaExportCipher::deriveKey)
