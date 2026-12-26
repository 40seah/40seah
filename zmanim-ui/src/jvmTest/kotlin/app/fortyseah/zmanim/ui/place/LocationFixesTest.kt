package app.fortyseah.zmanim.ui.place

import app.fortyseah.places.Place
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LocationFixesTest {
    @Test
    fun theLatestFixWinsAndAKnownPlaceIsReportedAgain() =
        runBlocking {
            val landed = mutableListOf<Place>()
            var known: Place? = null
            val fixes = LocationFixes(this, { known }) { landed += it }

            // A fix in Jerusalem, then one in Brooklyn before the first is looked up: only Brooklyn lands.
            fixes.publish(31.78, 35.22)
            fixes.publish(40.65, -73.95)
            finishLookups()
            assertEquals(listOf("America/New_York"), landed.map { it.tzId })
            known = landed.single()
            assertNotNull(known.label)

            // A fix a few hundred meters away reports that place again at once, with no lookup to wait for.
            fixes.publish(40.651, -73.951)
            assertEquals(listOf(known, known), landed)
        }

    private suspend fun CoroutineScope.finishLookups() = coroutineContext.job.children.forEach { it.join() }
}
