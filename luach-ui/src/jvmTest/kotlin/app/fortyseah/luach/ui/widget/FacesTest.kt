package app.fortyseah.luach.ui.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayTimeText
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.TestApp
import app.fortyseah.luach.ui.goesByMagenAvraham
import app.fortyseah.luach.ui.named
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.card_over
import app.fortyseah.luach.ui.res.shabbos_ends_name
import app.fortyseah.luach.ui.res.widget_no_place
import app.fortyseah.luach.ui.res.yom_tov_ends_name
import app.fortyseah.luach.ui.theme.CAUTION_CHIP
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.today.TodayBanner
import app.fortyseah.luach.ui.today.TodayTab
import app.fortyseah.places.Place
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.Chametz
import app.fortyseah.zmanim.Chanukah
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.ComingRest
import app.fortyseah.zmanim.Fast
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.Sky
import app.fortyseah.zmanim.ui.res.zman_none
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** What the home screen widgets say, beside what Today says at the same moment. */
class FacesTest : ScreenshotTests(::luachPalette) {
    private fun model(
        now: String,
        place: Place = brooklyn,
    ) = TestApp(now).openAt(place)

    private fun LuachModel.glance(place: Place = brooklyn): AtAGlance = atAGlance(now(), place)

    private fun LuachModel.faces(place: Place = brooklyn): Faces =
        checkNotNull(read { faces(glance(place), place, shitos.chanukah) })

    private fun <T> read(text: @Composable () -> T): T = composed { keep -> keep(text()) }

    /** The texts of the card that leads the banner, drawn alone. */
    private fun LuachModel.leadingCard(): List<String> {
        val today = glance().today
        return textsDrawn(
            content =
                named(this) {
                    TodayBanner(
                        today.copy(cards = listOf(today.cards[today.leader])),
                        brooklyn,
                        shitos.chanukah,
                        now(),
                        {},
                    ) { null }
                },
        )
    }

    private fun rest(now: String) = model(now).run { glance().rest to faces().rest }

    @Test
    fun theNextFaceSaysWhatTheBannerSays() =
        inEveryLanguage { language, _ ->
            for ((now, matter) in LEADS) {
                val model = model(now)
                val at = "$now in $language"
                val today = model.glance().today
                assertEquals(matter, today.cards[today.leader].matter::class, at)
                val card = model.leadingCard()
                val face = model.faces().next
                val said = listOfNotNull(face.words, face.figure, face.chip, face.line)
                assertEquals(emptyList(), said - card.toSet(), "not on the card at $at: $card")
                assertEquals(matter != OmerCount::class, face.chip != null, at)
            }
        }

    @Test
    fun overByHisShitaItSaysUntilWhenAnotherIsOpen() {
        val model = model(OVER).apply { goesByMagenAvraham() }
        val row =
            model
                .faces()
                .day.rows
                .single { it.isNext }
        assertTrue(row.isOver && !row.isPassed, "$row")
        assertEquals("Until 9:36\u00A0AM · Ba’al HaTanya", model.faces().next.line)
        inEveryLanguage { language, _ ->
            val face = model.faces().next
            val card = model.leadingCard()
            assertEquals(string(Res.string.card_over), card.first(), language)
            assertTrue(face.isOver, language)
            assertTrue(face.line in card, "${face.line} in $card in $language")
            assertEquals(CAUTION_CHIP, face.ink.chip and RGB, language)
        }
    }

    @Test
    fun onErevPesachItIsTheSoonerDeadline() {
        val names =
            listOf("09:20", "10:35", "11:00").map { time ->
                val model = model("2027-04-21T$time").apply { goesByMagenAvraham() }
                assertIs<Chametz>(model.glance().today.run { cards[leader].matter })
                model.faces().next.run { Triple(words, short, isOver) }
            }
        val (eating, burning) = "Sof zman achilas chametz" to "Sof zman biur chametz"
        val expected = listOf(eating to false, eating to true, burning to false)
        assertEquals(expected.map { (name, isOver) -> Triple(name, name, isOver) }, names)
    }

    @Test
    fun theZmanAfterTheCandlesSaysWhenItIsOverByHisShita() {
        val model = model("2027-01-01T09:20")
        assertIs<Candles>(model.glance().today.run { cards[leader].matter })
        val open = model.faces().next
        assertFalse(open.afterIsOver, "$open")
        model.goesByMagenAvraham()
        val over = model.faces().next
        assertEquals(assertNotNull(open.after).name, over.after?.name)
        assertTrue(over.afterIsOver, "$over")
    }

    @Test
    fun aPlainShabbosHasNoWeekdayAndAYomTovHas() {
        val (shabbos, plain) = rest("2026-12-29T12:00")
        assertEquals(listOf("Shemos", "4:21\u00A0PM"), listOf(plain.title, plain.candles.time))
        // The last days of Pesach 5787 are Wednesday and Thursday.
        val (yomTov, face) = rest(LAST_DAYS)
        assertEquals(listOf("Tue", "Thu"), listOf(face.candles, face.ends).map { it.time.substringBefore(' ') })
        inEveryLanguage { language, _ ->
            assertTimes(shabbos, rest("2026-12-29T12:00").second, Res.string.shabbos_ends_name, language) { at, tz ->
                timeText(at, tz)
            }
            assertTimes(yomTov, rest(LAST_DAYS).second, Res.string.yom_tov_ends_name, language) { at, tz ->
                weekdayTimeText(at, tz)
            }
        }
    }

    private fun assertTimes(
        rest: ComingRest,
        face: RestFace,
        ends: StringResource,
        language: String,
        timeOf: @Composable (Instant, TimeZone) -> String,
    ) {
        val times = read { listOf(rest.candles.at, rest.ends.at).map { timeOf(checkNotNull(it), brooklyn.timeZone) } }
        assertEquals(times, listOf(face.candles, face.ends).map { it.time }, language)
        assertEquals(string(ends), face.ends.name, language)
    }

    @Test
    fun aShabbosWithNoParshaHasItsHolidaysName() =
        inEveryLanguage { language, _ ->
            val (rest, face) = rest("2028-04-13T12:00")
            val day = rest.days.single()
            assertEquals(LocalDate(2028, 4, 15) to null, day.date to rest.parsha)
            assertEquals(read { assertNotNull(holidayText(day)) }, face.title, language)
        }

    @Test
    fun onceShabbosIsOnTheCandlesHavePassed() {
        val (_, friday) = rest("2027-01-01T16:20")
        val (_, shabbos) = rest("2027-01-02T12:00")
        assertEquals(listOf(false, true), listOf(friday, shabbos).map { it.candlesAreOver })
        assertEquals(friday.ends, shabbos.ends)
        assertEquals(SKY.getValue(Sky.SUNSET).inks(), shabbos.ink)
    }

    @Test
    fun theDaysRowsSayWhatItsTilesSay() =
        inEveryLanguage { language, _ ->
            val model = model("2026-12-29T13:00")
            val face = model.faces().day
            val page = textsDrawn(content = named(model) { TodayTab(it, brooklyn, it.now(), Modifier) })
            assertTrue(face.date in page, "${face.date} in $page")
            val said = face.rows.flatMap { listOf(it.line.name, it.line.time) }
            assertEquals(emptyList(), said - page.toSet(), "$page in $language")
        }

    @Test
    fun theRowMarkedIsTheNextOfHisListThoughTheBannerPassesItBy() {
        val afternoon = model("2026-12-29T13:00").faces()
        assertEquals("Shkiah", afternoon.next.words)
        val (next, others) = afternoon.day.rows.partition { it.isNext }
        assertEquals(listOf("Plag" to "in 2h 39m"), next.map { it.line.name to it.chip })
        assertTrue(others.all { it.chip == null }, "$others")
        // Where the two agree, so do their words.
        val morning = model("2026-12-29T08:40").faces()
        val marked = morning.day.rows.filter { it.isNext }
        assertEquals(listOf(morning.next.chip), marked.map { it.chip })
    }

    @Test
    fun atNightTheRowsAreOfTheComingDay() {
        val face = model("2026-12-29T21:00").faces().day
        assertEquals("Tuesday night", face.date)
        // Chatzos halaylah is still tonight's.
        assertEquals(face.rows.size - 1, face.rows.count { it.isOfAnotherDay })
        assertFalse(face.rows.any { it.isPassed })
    }

    @Test
    fun aZmanWithNoTimeHasADash() =
        inEveryLanguage { language, _ ->
            val model = model("2026-06-21T12:00", tromso)
            val without = model.glance(tromso).zmanim.count { it.at == null }
            val dash = string(ZmanimRes.string.zman_none)
            assertTrue(without > 0)
            val rows = model.faces(tromso).day.rows
            assertEquals(without, rows.count { it.line.time == dash }, language)
        }

    @Test
    fun beforeHeChoseACityThereIsOnlyWhatToDo() =
        inEveryLanguage { language, _ ->
            assertNull(read { faces(null, null, ChanukahLighting.NIGHTFALL) }, language)
            assertEquals(string(Res.string.widget_no_place), read { noPlaceText() }, language)
        }

    private companion object {
        const val RGB = 0xFFFFFF

        const val OVER = "2026-12-29T09:20"
        const val LAST_DAYS = "2027-04-26T12:00"

        val LEADS =
            mapOf(
                "2026-12-29T08:40" to NextZman::class,
                "2026-12-29T13:00" to NextZman::class,
                "2026-12-29T17:30" to NextZman::class,
                "2026-12-29T23:00" to NextZman::class,
                "2027-01-01T13:09" to Candles::class,
                "2027-04-21T09:20" to Chametz::class,
                "2027-05-16T21:40" to OmerCount::class,
                "2027-03-21T21:15" to Fast::class,
                "2027-03-22T11:00" to Fast::class,
                "2026-12-07T18:30" to Chanukah::class,
                "2027-01-21T18:40" to KiddushLevana::class,
            )
    }
}
