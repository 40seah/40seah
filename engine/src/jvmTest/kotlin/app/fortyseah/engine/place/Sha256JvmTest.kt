package app.fortyseah.engine.place

import java.security.MessageDigest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals

/** Checks the plain-Kotlin SHA-256 against the JDK's on random inputs of every size up to a few blocks. */
class Sha256JvmTest {
    @Test
    fun agreesWithTheJdk() {
        val random = Random(1)
        for (size in (0..300) + listOf(4_096, 65_537, 1_000_003)) {
            val data = random.nextBytes(size)
            assertContentEquals(MessageDigest.getInstance("SHA-256").digest(data), Sha256.digest(data), "size $size")
        }
    }
}
