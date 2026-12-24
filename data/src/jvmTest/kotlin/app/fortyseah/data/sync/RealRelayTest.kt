package app.fortyseah.data.sync

import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.testing.Couple
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeNotNull
import kotlin.random.Random
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Two phones over the app's own HTTP and the relay itself, in its container: docker/README.md says how. */
class RealRelayTest {
    private val address: String? = System.getProperty("fortyseah.relay")
    private val relay by lazy { httpRelay(checkNotNull(address)) }
    private val couple by lazy { Couple(server = { relay }) }

    /** Skipped without a relay, but never by GitHub, which starts one for it. */
    @BeforeTest
    fun onlyWithARelay() {
        if (System.getenv("CI") == null) assumeNotNull(address) else assertNotNull(address, "no fortyseah.relay")
    }

    private fun paired(test: suspend () -> Unit) =
        runBlocking {
            couple.pair()
            assertBothMatch()
            test()
        }

    private fun assertBothMatch() {
        assertEquals(SharingLine.MATCHED, couple.herSharing.status().line)
        assertEquals(SharingLine.UPDATED, couple.hisSharing.status().line)
        assertEquals(couple.hers.currentCalendar(), couple.his.currentCalendar())
    }

    @Test
    fun aChangeReachesHisPhone() =
        paired {
            assertFalse(couple.hisSharing.sync(), "no change is no file")
            couple.sheAdds()
            couple.herSharing.sync()
            assertTrue(couple.hisSharing.sync())
            couple.herSharing.sync()
            assertBothMatch()
        }

    @Test
    fun herStoppingRemovesIt() =
        paired {
            couple.herSharing.stop()
            assertEquals(ShareState(), couple.hers.shareState)
            assertTrue(couple.hisSharing.sync())
            assertFalse(couple.his.viewing)
            assertTrue(couple.hisSharing.endedThere)
        }

    @Test
    fun hisStoppingTellsHerPhone() =
        paired {
            val box = couple.sending.link.calendarBox
            couple.hisSharing.stop()
            assertFalse(couple.his.viewing)
            couple.herSharing.sync()
            assertEquals(SharingLine.STOPPED_THERE, couple.herSharing.status().line)
            assertFalse(relay.has(box))
        }

    @Test
    fun aBoxThatWasAnsweredIsRefused() =
        runBlocking {
            val code = couple.hisSharing.newCode()
            val box = pairingBox(JcaPhoneCrypto, code.keys.publicKey)
            assertTrue(relay.putPairing(box, Random.nextBytes(65)))
            assertEquals(ShareResult.SOMEONE_ANSWERED, couple.herSharing.share(code.text))
            assertFalse(couple.herSharing.on)
        }

    @Test
    fun aFileThatIsGoneIsPutBack() =
        paired {
            relay.delete(couple.sending.link.calendarBox)
            couple.hisSharing.sync()
            assertEquals(SharingLine.MAY_BE_OLD, couple.hisSharing.status().line)
            couple.herSharing.sync(look = false)
            assertTrue(couple.hisSharing.sync())
            couple.herSharing.sync()
            assertBothMatch()
        }
}
