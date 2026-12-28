package app.fortyseah.zmanim.ui.model

import app.fortyseah.design.text.named
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import kotlin.test.Test
import kotlin.test.assertEquals

class ZmanNamesTest {
    @Test
    fun everyLuachTimeHasItsNameAndEveryChoiceItsAboutNote() {
        LuachZman.entries.forEach { zman ->
            assertEquals("zman_${zman.key.replace('-', '_')}", zman.title.key)
            // A time with more than one shita opens a card that says what it is, and names each by its measure or its key.
            if (zman.only == null) {
                Res.allStringResources.named(ZmanimTable.key(zman) + ".about")
                zman.shitos.filter { it.measure == null }.forEach { Res.allStringResources.named("shita.${it.key}") }
            }
        }
    }
}
