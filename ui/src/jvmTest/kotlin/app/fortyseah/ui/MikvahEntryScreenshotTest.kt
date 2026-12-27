package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions.OnClick
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.engine.facts.Action
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.startingClock
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_from
import app.fortyseah.ui.res.entry_last_night
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.entry_tonight
import app.fortyseah.ui.res.entry_tonight_counts_from
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_submit
import app.fortyseah.ui.res.hint_which_night
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.submit_seconds
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The entry screen as the mikvah button opens it, by the time of day. Synthetic: mikvah night is Thursday Dec 10. */
class MikvahEntryScreenshotTest : ScreenshotTests() {
    private val thursday = LocalDate(2026, 12, 10)
    private val friday = LocalDate(2026, 12, 11)

    /** The mikvah button pressed at [now], with none entered yet. */
    private fun pressedAt(now: String) =
        sampleModel(Instant.parse(now), history = sampleSeparation()).apply { entry.press(Action.MIKVAH) }

    private val beforeNightfall get() = pressedAt("2026-12-10T19:00:00Z")
    private val aDayLater get() = pressedAt("2026-12-11T19:00:00Z")
    private val atNight get() = pressedAt("2026-12-11T00:14:00Z")

    /** [night] as [name] has it: Tonight or Last night, with its date. */
    private fun named(
        name: StringResource,
        night: LocalDate,
    ) = string(name, composed { keep -> keep(shortDateText(night)) })

    /** [line] with nightfall of [night] and its city. */
    private fun fromNightfall(
        line: StringResource,
        night: LocalDate,
    ): String {
        val nightfall = startingClock.boundaries(night, brooklyn).nightfall
        return string(line, composed { keep -> keep(timeText(nightfall, brooklyn.timeZone)) }, brooklyn.label!!)
    }

    private fun assertSays(
        model: AppModel,
        vararg expected: String,
    ) {
        val texts = textsDrawn { EntryShot(model) }
        assertEquals(emptyList(), expected.filter { it !in texts }, "$texts")
    }

    @Test
    fun beforeNightfallItSaysTonightAndWaitsForSubmit() =
        assertSays(
            beforeNightfall,
            named(Res.string.entry_tonight, thursday),
            fromNightfall(Res.string.entry_counts_from, thursday),
            string(Res.string.hint_submit),
            string(Res.string.submit),
        )

    @Test
    fun aDayLaterItAsksWhichNightWithAButtonForEach() =
        assertSays(
            aDayLater,
            string(Res.string.entry_choose_time),
            fromNightfall(Res.string.entry_tonight_counts_from, friday),
            string(Res.string.hint_which_night),
            named(Res.string.entry_last_night, thursday),
            named(Res.string.entry_tonight, friday),
        )

    @Test
    fun atNightItSaysTonightAndCountsDown() =
        assertSays(
            atNight,
            named(Res.string.entry_tonight, thursday),
            string(Res.string.hint_counting),
            string(Res.string.submit_seconds, "10"),
        )

    @Test
    fun theButtonSaysAloudWhatItShows() {
        val saving = atNight
        saving.entry.submit()
        saving.entry.editConfirming()
        listOf(atNight to Res.string.submit, saving to Res.string.entry_save).forEach { (model, word) ->
            val said = nodesDrawn(content = { EntryShot(model) }) { listOfNotNull(it.config.getOrNull(OnClick)?.label) }
            assertTrue(string(word) in said, "$said")
        }
    }

    private val screens: Map<String, @Composable () -> Unit>
        get() {
            val counting = atNight.apply { entry.tick(3.seconds) }
            return mapOf("tonight" to beforeNightfall, "which-night" to aDayLater, "counting" to counting)
                .mapValues { (_, model) -> { EntryShot(model) } }
        }

    @Test
    fun theMikvahScreensDrawInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            screens.forEach { (name, screen) -> lightAndDark("mikvah-$name-$suffix", rtl, content = screen) }
        }

    @Test
    fun theNightsAreWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow("mikvah", screens.filterKeys { it == "which-night" })
}
