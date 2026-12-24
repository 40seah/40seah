package app.fortyseah.data.sync

import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** What HttpRelayTest checks of a request, as far as the iPhone's settings for one show it. Its headers are HttpRelay's. */
class AppleRelayTest {
    private val configuration = relayConfiguration()

    @Test
    fun nothingIsKept() {
        assertFalse(configuration.HTTPShouldSetCookies)
        assertNull(configuration.HTTPCookieStorage)
        assertNull(configuration.URLCredentialStorage)
        assertNull(configuration.URLCache)
        assertEquals(NSURLRequestReloadIgnoringLocalCacheData, configuration.requestCachePolicy)
    }

    @Test
    fun itWaitsFifteenSeconds() = assertEquals(15.0, configuration.timeoutIntervalForRequest)
}
