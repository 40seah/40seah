package app.fortyseah.luach.ui

import app.fortyseah.luach.ui.text.ENGLISH_ZMAN_NAMES
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import kotlin.test.Test
import kotlin.test.assertEquals

class ZmanNamesTest {
    @Test
    fun everyZmanHasAnEnglishNameOfThisAppsOwn() =
        assertEquals(
            (LuachZman.entries.map { it.title } + Zman.entries.map { it.title }).toSet(),
            ENGLISH_ZMAN_NAMES.keys,
        )
}
