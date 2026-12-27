package app.fortyseah.ui.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SearchTest {
    private val settings =
        mapOf(
            "Hide notification details" to "private",
            "Notifications" to "reminders",
            "Minhag" to "rules opinions",
            "App lock" to "PIN fingerprint",
            "יום החודש" to "",
            "ט׳ באב" to "תשעה באב",
        )

    private fun found(query: String) = find(query, settings.keys.toList(), { it }, { settings.getValue(it) })

    @Test
    fun aNameThatStartsWithItComesFirst() =
        assertEquals(listOf("Notifications", "Hide notification details"), found("notif"))

    @Test
    fun anyPartOfANameFindsIt() {
        assertEquals(listOf("App lock"), found("ock"))
        assertEquals(listOf("יום החודש"), found("חודש"))
    }

    @Test
    fun everyWordTypedHasToBeFoundInAnyOrder() {
        assertEquals(listOf("App lock"), found("lock app"))
        assertEquals(listOf("App lock"), found("app finger"))
        assertEquals(emptyList(), found("app calendar"))
    }

    @Test
    fun anotherWordIsFoundOnlyFromItsStart() = assertEquals(listOf("App lock"), found("pin"))

    @Test
    fun capitalsSpacesPointsAndGereshDoNotMatter() {
        assertEquals(listOf("App lock"), found("  APP  Lock "))
        assertEquals(listOf("ט׳ באב"), found("ט באב"))
        assertEquals(listOf("יום החודש"), found("יוֹם"))
    }

    @Test
    fun nothingToLookForIsNotTheSameAsNothingFound() {
        listOf("", "  ", "״").forEach { assertNull(found(it), "\"$it\"") }
        assertEquals(emptyList(), found("xyz"))
    }
}
