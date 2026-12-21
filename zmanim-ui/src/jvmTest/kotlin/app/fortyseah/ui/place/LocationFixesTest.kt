package app.fortyseah.ui.place

import app.fortyseah.engine.place.Place
import app.fortyseah.testing.TestPlaces.brooklyn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LocationFixesTest {
    @Test
    fun theLatestFixWinsAndAKnownPlaceIsKept() =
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

            // A fix a few hundred meters away keeps that place, with no lookup.
            fixes.publish(40.651, -73.951)
            finishLookups()
            assertEquals(listOf(known, known), landed)
        }

    @Test
    fun aFixWithin3KmReportsTheKnownPlaceAgainSoThePhoneBecomesItsSource() =
        runBlocking {
            val landed = mutableListOf<Place>()
            LocationFixes(this, { brooklyn }) { landed += it }.publish(brooklyn.latitude, brooklyn.longitude)
            // Reported at once: there is no lookup to wait for.
            assertEquals(listOf(brooklyn), landed)
        }

    private suspend fun CoroutineScope.finishLookups() = coroutineContext.job.children.forEach { it.join() }
}
