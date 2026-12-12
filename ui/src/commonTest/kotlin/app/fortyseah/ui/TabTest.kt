package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class TabTest {
    @Test
    fun fourTabsInSpecOrder() {
        assertEquals(listOf("Today", "Calendar", "Zmanim", "Settings"), Tab.entries.map { it.label })
    }
}
