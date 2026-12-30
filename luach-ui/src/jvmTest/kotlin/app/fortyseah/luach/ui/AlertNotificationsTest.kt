package app.fortyseah.luach.ui

import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.luach.ui.text.alertNotifications
import app.fortyseah.luach.ui.text.alertText
import app.fortyseah.places.Place
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.shell.NotificationText
import app.fortyseah.shell.NotificationTime
import app.fortyseah.shell.NotificationTiming
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.library
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

/** What the phone is handed for his alerts. */
class AlertNotificationsTest : ScreenshotTests() {
    private val shema = AlertOf.OfZman(LuachZman.LATEST_SHEMA)
    private val sunset = AlertOf.OfZman(Zman.SUNSET)

    private fun handed(
        model: LuachModel,
        uses24HourClock: Boolean = false,
    ) = runBlocking { alertNotifications(model, Locale.getDefault().language, uses24HourClock) }

    /** The app in [place] with an alert for each of [alerts], of these minutes. */
    private fun with(
        vararg alerts: Pair<AlertOf, Int>,
        app: TestApp = TestApp(),
        place: Place = brooklyn,
    ) = app.openAt(place).apply {
        alerts.forEachIndexed { i, (of, minutes) -> this.alerts.save(Alert("synthetic-$i", of, minutes)) }
    }

    private fun firstText(
        model: LuachModel,
        uses24HourClock: Boolean = false,
    ): NotificationText = handed(model, uses24HourClock).first().text

    /** Shown whole on a locked phone. */
    private fun whole(text: String) = NotificationText(text, public = text)

    @Test
    fun itSaysTheZmanItsTimeAndTheCity() {
        val model = with(shema to 20)
        inLanguage("en") { _, _ ->
            val text = firstText(model)
            assertEquals(whole("Sof zman Krias Shema at 9:38\u00A0AM, Brooklyn, NY\n20 minutes before · Gra"), text)
            assertTrue("at 9:38, " in firstText(model, uses24HourClock = true).title)
        }
        inLanguage("he") { _, _ ->
            val expected = "סוף זמן קריאת שמע בשעה 9:38\u00A0לפנה״צ, Brooklyn, NY\n20 דקות לפני · גר״א"
            assertEquals(whole(expected), firstText(model))
        }
        inLanguage("yi") { _, _ ->
            val expected = "סוף זמן קריאת שמע \u20669:38\u00A0AM\u2069, Brooklyn, NY\n20 מינוט פריער · גר״א"
            assertEquals(whole(expected), firstText(model))
        }
    }

    @Test
    fun atTheTimeSaysOnlyTheShita() =
        inLanguage("en") { _, _ ->
            assertEquals("Gra", firstText(with(shema to 0)).body)
            assertEquals("", firstText(with(sunset to 0)).body)
            assertEquals("20 minutes before", firstText(with(sunset to 20)).body)
        }

    @Test
    fun theOmerSaysTheDayToCount() {
        // The Omer's first two nights this year are Yom Tov's and Shabbos's; the third is Motzei Shabbos.
        val model = with(AlertOf.OfOmer to 20, app = TestApp("2027-04-23T22:00"))
        inLanguage("en") { _, _ ->
            assertEquals(whole("Sefiras HaOmer, day 3\nTonight, Brooklyn, NY"), firstText(model))
        }
    }

    @Test
    fun aPlaceWithNoNameAddsNothing() =
        inLanguage("en") { _, _ ->
            val place = brooklyn.copy(label = null)
            val zman = firstText(with(shema to 20, place = place))
            assertEquals("Sof zman Krias Shema at 9:38\u00A0AM", zman.title)
            val omer = firstText(with(AlertOf.OfOmer to 20, app = TestApp("2027-05-02T12:00"), place = place))
            assertEquals("Tonight", omer.body)
        }

    @Test
    fun withNoPlaceNothingIsSet() {
        val model = TestApp().open()
        val alert = Alert("synthetic", sunset, 20)
        model.alerts.save(alert)
        assertEquals(emptyList(), handed(model))
        assertEquals(emptyList(), model.nextRings(alert, 5))
    }

    @Test
    fun twoAtOneMinuteAreTwoNotifications() {
        val model = with(shema to 20, AlertOf.OfZman(LuachZman.LATEST_SHACHARIS) to 20, shema to 25)
        val handed = handed(model)
        assertEquals(handed.size, handed.map { it.key }.toSet().size)
        val gra = LuachZman.LATEST_SHEMA.library.of("gra")
        model.alerts.save(Alert("synthetic-3", AlertOf.OfZman(LuachZman.LATEST_SHEMA, gra), 20))
        val first = handed(model).groupBy { it.at }.values.first { it.size > 1 }
        assertEquals(2, first.map { it.key }.toSet().size)
    }

    @Test
    fun thePhoneIsGivenWhatThePageSays() {
        val model = with(shema to 20, sunset to 0, AlertOf.OfZman(Zman.NIGHTFALL) to 5)
        val handed = handed(model)
        for (alert in model.alerts.alerts) {
            val next = model.nextRings(alert, 1).single()
            val first = handed.first { it.key.startsWith(alert.id) }
            assertEquals(NotificationTime.At(next.at), first.at)
            assertEquals(next.until, first.until)
            assertEquals(next.notBefore, first.notBefore)
            assertEquals(NotificationTiming.EXACT_OR_EARLIER, first.timing)
        }
        model.alerts.alerts.forEach { model.alerts.save(it.copy(isOn = false)) }
        assertEquals(emptyList(), handed(model))
    }

    @Test
    fun thePhoneIsGivenAtMostFourHundred() {
        val alerts = (0..120 step 2).map { shema to it }.toTypedArray()
        val model = with(*alerts)
        val handed = handed(model).map { (it.at as NotificationTime.At).instant }
        assertEquals(400, handed.size)
        assertEquals(handed.sorted(), handed)
        val all =
            model.alerts.alerts
                .flatMap { model.nextRings(it, 8) }
                .map { it.at }
                .sorted()
        assertEquals(all.take(400), handed, "the earliest")
        assertTrue(handed.last() < model.now() + 8.days)
    }

    @Test
    fun anotherShitaPlaceOrLanguageGivesNewOnes() {
        val model = with(shema to 20)
        inLanguage("en") { _, _ ->
            val before = handed(model)
            model.goBy("mga-72-minutes", LuachZman.LATEST_SHEMA)
            val stricter = handed(model)
            assertNotEquals(before.first().at, stricter.first().at)
            assertEquals("20 minutes before · Magen Avraham, 72 minutes", stricter.first().text.body)
            model.pickPlace(london)
            val abroad = handed(model)
            assertNotEquals(stricter.first().at, abroad.first().at)
            assertTrue(
                abroad
                    .first()
                    .text.title
                    .endsWith(", London"),
                abroad.first().text.title,
            )
            inLanguage("yi") { _, _ -> assertNotEquals(abroad.first().text, firstText(model)) }
        }
    }

    @Test
    fun everyZmanAndTheOmerHaveWordsInEachLanguage() {
        // A few days before Pesach, when even the last times for chametz are ahead.
        val app = TestApp("2027-04-19T12:00")
        for (of in AlertOf.ZMANIM.map { AlertOf.OfZman(it) } + AlertOf.OfOmer) {
            val model = with(of to 0, app = app)
            model.goBy(
                LuachZman.MISHEYAKIR.shitos
                    .first()
                    .key,
                LuachZman.MISHEYAKIR,
            )
            model.goBy(
                LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS.shitos
                    .first()
                    .key,
                LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS,
            )
            // Of the moon's, whichever comes sooner is within days or a month away.
            val rings = model.nextRings(model.alerts.alerts.single(), 1)
            for (language in APP_LANGUAGES) {
                inLanguage(language) { _, _ ->
                    val text = runBlocking { alertText(rings.single(), brooklyn, language, uses24HourClock = false) }
                    assertTrue(text.title.isNotBlank(), "$of $language")
                }
            }
        }
    }
}
