package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class TabTest {
    @Test
    fun fourTabsInSpecOrder() {
        assertEquals(listOf("Today", "Calendar", "Zmanim", "Settings"), Tab.entries.map { it.name })
        assertEquals(
            listOf("tab_today", "tab_calendar", "tab_zmanim", "tab_settings"),
            Tab.entries.map { it.label.key },
        )
    }
}
