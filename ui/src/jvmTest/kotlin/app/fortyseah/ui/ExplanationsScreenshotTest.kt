package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.parts.Explained
import app.fortyseah.ui.parts.plainTerms
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.status_separated
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.text.Term
import app.fortyseah.ui.text.onahText
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Underlined terms, the Why from Today's status word, the day card's reasons and the Terms list (ADR 0068). */
class ExplanationsScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val model = sampleModel(now)

    /** Today in the app's explanations, its hint showing, telling [onOpen] when a card opens. */
    @Composable
    private fun Today(onOpen: () -> Unit = {}) {
        val state = assertNotNull(model.today(now))
        Explained(Term.glossary, onOpen) {
            TodayScreen(
                state,
                {},
                false,
                {},
                null,
                {},
                termsHint = true,
                today = { model.day(LocalDate(2026, 12, 11)) },
            )
        }
    }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val texts = textsDrawn { Today() }
        assertTrue(texts.none { '[' in it || "](" in it }, "a mark shows on Today: $texts")
        lightAndDark("explanations-today-$suffix", rtl) { Today() }

        // Tapping the status word opens the Why card.
        val words = listOf(string(Res.string.status_permitted), string(Res.string.status_separated))
        val center =
            nodesDrawn(rtl, content = { Today() }) { node ->
                listOfNotNull(node.boundsInRoot.center.takeIf { textsOf(node).firstOrNull() in words })
            }.first()
        var opened = 0
        themed("explanations-why-$suffix", rtl, tap = DpOffset(center.x.dp, center.y.dp)) { Today { opened++ } }
        assertEquals(1, opened, "the status word opens its Why")

        // The day card of a day with onahs shows each one's times and reasons.
        val day =
            (0..60)
                .map { LocalDate(2026, 12, 11).plusDays(it) }
                .firstNotNullOf { date -> model.day(date, now)?.takeIf { it.onahs.isNotEmpty() } }
        val dayCard = @Composable { Explained(Term.glossary, {}) { DayCardContent(day, {}, {}, {}, {}) } }
        lightAndDark("explanations-day-card-$suffix", rtl) { dayCard() }
        val drawn = textsDrawn(dayCard)
        day.onahs.forEach { onah ->
            val lines = composed { keep -> keep(onahText(onah, day.place.timeZone).lines()) }
            assertEquals(1 + onah.why.size, lines.size, "the times, then one line for each reason")
            assertTrue(lines.joinToString("\n") { plainTerms(it) } in drawn, "the onah's row shows its lines: $drawn")
        }
        themed("explanations-terms-$suffix", rtl) {
            Explained(Term.glossary, {}) { SettingCard(Card(CardKind.TERMS), model, NoPlatform) }
        }
    }

    @Test
    fun englishScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewScreens() = inLanguage("he", ::shots)

    @Test
    fun yiddishScreens() = inLanguage("yi", ::shots)
}
