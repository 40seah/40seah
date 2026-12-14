package app.fortyseah.ui.model

import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.ui.text.named
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ZmanNamesTest {
    @Test
    fun everyTimeHasItsNameAndEveryChoiceItsAboutNote() {
        CalendarTime.entries.forEach { assertEquals(it.key.replace('.', '_').replace('-', '_'), it.title.key) }
        LuachZman.entries.forEach { zman ->
            assertEquals("zman_${zman.key}", zman.title.key)
            // A time with more than one shita opens a card that says what it is, and names each by its measure.
            if (zman.shitos.size > 1) {
                Res.allStringResources.named(ZmanimTable.key(zman) + ".about")
                zman.shitos.forEach { assertNotNull(it.measure, it.key) }
            }
        }
    }
}
