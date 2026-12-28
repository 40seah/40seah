package app.fortyseah.zmanim.ui.place

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FindingLocatorTest {
    private val locations = TestLocations().keeper()
    private val calls = mutableListOf<String>()

    private inner class Phone(
        scope: CoroutineScope,
    ) : FindingLocator(scope, locations) {
        override var locationAllowed = false

        override fun find() {
            calls += "find"
        }

        override fun ask() {
            calls += "ask"
        }
    }

    @Test
    fun theLatestFixWinsAndAKnownPlaceIsReportedAgain() =
        runBlocking {
            val phone = Phone(this)

            // A fix in Jerusalem, then one in Brooklyn before the first is looked up: only Brooklyn lands.
            phone.publish(31.78, 35.22)
            phone.publish(40.65, -73.95)
            finishLookups()
            val found = assertNotNull(locations.place)
            assertEquals("America/New_York", found.tzId)
            assertNotNull(found.label)
            assertEquals(1, locations.timesFound)

            // A fix a few hundred meters away reports that place again at once, with no lookup to wait for.
            phone.publish(40.651, -73.951)
            assertEquals(2, locations.timesFound)
            assertEquals(found, locations.lastFound)
        }

    @Test
    fun thePhoneLooksForHerOnlyOnceItIsAllowed() =
        runBlocking {
            val phone = Phone(this)
            phone.onReturn()
            phone.requestLocation()
            assertEquals(listOf("ask"), calls)
            phone.locationAllowed = true
            phone.onReturn()
            phone.requestLocation()
            assertEquals(listOf("ask", "find", "find"), calls)
        }

    private suspend fun CoroutineScope.finishLookups() = coroutineContext.job.children.forEach { it.join() }
}
