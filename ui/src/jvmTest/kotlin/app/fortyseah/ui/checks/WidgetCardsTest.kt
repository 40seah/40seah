package app.fortyseah.ui.checks

import app.fortyseah.zmanim.TileGroup
import kotlin.test.Test
import kotlin.test.assertEquals

/** The zmanim app's day widget has one card for no zman and one for each that can be next, listed in two files. */
class WidgetCardsTest {
    @Test
    fun eachZmanThatCanBeNextHasACardOfItsOwn() {
        val folder = "zmanimApp/src/main"
        val layouts = SourceScan.file("$folder/res/values/widget_layouts.xml").readText()
        val cards = SourceScan.file("$folder/kotlin/app/fortyseah/zmanim/android/widget/DayZmanimWidget.kt").readText()
        val names = Regex("""<item name="(\w+)" type="layout">""").findAll(layouts).map { it.groupValues[1] }.toList()
        val used = Regex("""R\.layout\.(widget_day(?:_\d+)?),""").findAll(cards).map { it.groupValues[1] }.toList()
        assertEquals(listOf("widget_day") + names, used)
        assertEquals(1 + TileGroup.DAY_ZMANIM.size, used.distinct().size)
    }
}
