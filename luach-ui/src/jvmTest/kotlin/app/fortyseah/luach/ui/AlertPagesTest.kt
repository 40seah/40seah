package app.fortyseah.luach.ui

import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.decrease
import app.fortyseah.design.res.delete
import app.fortyseah.design.res.increase
import app.fortyseah.design.res.save
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.res.value_off
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.Words
import app.fortyseah.design.text.read
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_allow
import app.fortyseah.luach.ui.res.alert_another_shita
import app.fortyseah.luach.ui.res.alert_at_the_time
import app.fortyseah.luach.ui.res.alert_edit
import app.fortyseah.luach.ui.res.alert_exact
import app.fortyseah.luach.ui.res.alert_is_off
import app.fortyseah.luach.ui.res.alert_new
import app.fortyseah.luach.ui.res.alert_none_coming
import app.fortyseah.luach.ui.res.alert_not_allowed
import app.fortyseah.luach.ui.res.alert_pick_shita
import app.fortyseah.luach.ui.res.alert_shita
import app.fortyseah.luach.ui.res.alert_will_ring
import app.fortyseah.luach.ui.res.alert_your_shita
import app.fortyseah.luach.ui.res.alert_zman
import app.fortyseah.luach.ui.res.alert_zman_off
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.alerts_silent
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.text.ownZmanNames
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.fortyseah.design.res.Res as DesignRes

/** Alerts and New alert, worked by taps. */
class AlertPagesTest : ScreenshotTests(::luachPalette) {
    private val app = TestApp()
    private val save = string(DesignRes.string.save)
    private val more = string(DesignRes.string.increase)
    private val less = string(DesignRes.string.decrease)
    private val shema = Alert("a", AlertOf.OfZman(LuachZman.LATEST_SHEMA), 20)

    private fun nameOf(zman: DayZman) = runBlocking { Words(zman.title).read(ownZmanNames(ENGLISH)) }

    /** The app on [page] over Settings, with [alerts] saved. */
    private fun on(
        page: LuachPage,
        vararg alerts: Alert,
        model: LuachModel = app.openAt(),
        act: AppScene.(LuachModel) -> Unit,
    ) {
        alerts.forEach(model.alerts::save)
        model.selectTab(LuachTab.SETTINGS)
        model.pages.push(page)
        onScreen(model) { act(model) }
    }

    private fun onNew(
        of: AlertOf,
        model: LuachModel = app.openAt(),
        act: AppScene.(LuachModel) -> Unit,
    ) = on(LuachPage.OfAlert(model.newAlert(of), isNew = true), model = model, act = act)

    /** Save is at the foot of the page. */
    private fun AppScene.saves() {
        scrollToFoot()
        tap(save)
    }

    @Test
    fun aNewAlertIsSavedAndListedWithWhenItRingsNext() =
        on(LuachPage.Card.ALERTS) { model ->
            tap(string(Res.string.alert_new))
            saves()
            assertEquals(listOf(shema.of to 20), model.alerts.alerts.map { it.of to it.minutes })
            val row = texts().single { it.startsWith("20 minutes before") }
            assertEquals("20 minutes before\nNext: Tuesday, 9:18\u00A0AM", row)

            // One by a shita of its own says which.
            tap(string(Res.string.alert_new))
            tap(string(Res.string.alert_another_shita))
            tap("Ba’al HaTanya")
            saves()
            assertTrue(texts().any { it.startsWith("20 minutes before · Ba’al HaTanya\nNext: ") }, "${texts()}")
        }

    @Test
    fun theFirstSaveAsksThePhoneAndTheNextDoesNot() {
        app.phone.notificationsAllowed = false
        on(LuachPage.Card.ALERTS) { model ->
            assertFalse(string(Res.string.alert_not_allowed) in texts(), "with none there is nothing to allow")
            repeat(2) {
                tap(string(Res.string.alert_new))
                repeat(it) { tapIcon(more) }
                saves()
                assertEquals(1, app.phone.notificationRequests)
            }
            assertEquals(listOf(20, 25), model.alerts.alerts.map { it.minutes }, "a no does not lose it")
            val says = string(Res.string.alert_not_allowed)
            assertTrue(down(says)!! < down(nameOf(LuachZman.LATEST_SHEMA))!!, "at the top: ${texts()}")
            tap(string(Res.string.alert_allow))
            assertEquals(2, app.phone.notificationRequests)
        }
    }

    @Test
    fun aPhoneThatAllowsThemIsNotAsked() =
        onNew(shema.of) {
            saves()
            assertEquals(0, app.phone.notificationRequests)
        }

    @Test
    fun itShowsTheNextFiveRingsAsHeChangesIt() =
        onNew(shema.of) {
            fun rings() = texts().dropWhile { it != string(Res.string.alert_will_ring) }.drop(1).take(10)
            val days = listOf("Tuesday", "Wednesday", "Thursday", "Friday", "Sunday")

            fun at(vararg times: String) = days.zip(times).flatMap { (day, time) -> listOf(day, "$time\u00A0AM") }
            assertEquals(at("9:18", "9:18", "9:19", "9:19", "9:20"), rings())
            tapIcon(more)
            assertEquals(at("9:13", "9:13", "9:14", "9:14", "9:15"), rings())
            tap(string(Res.string.alert_zman))
            tap(nameOf(Zman.SUNRISE))
            assertEquals(listOf("Tuesday", "6:55\u00A0AM"), rings().take(2), "its minutes stay")
        }

    @Test
    fun oneThatStillRingsTodaySaysToday() =
        onNew(AlertOf.OfZman(Zman.SUNSET)) {
            val today = texts().dropWhile { it != string(Res.string.alert_will_ring) }.drop(1)
            assertEquals(listOf(string(DesignRes.string.tab_today), "4:16\u00A0PM", "Tuesday"), today.take(3))
        }

    @Test
    fun havdalahStartsAtItsTimeAndBeforeItSaysWhyItNeverRings() {
        val never = listOf(string(Res.string.alert_none_coming), string(Res.string.alerts_silent))
        onNew(AlertOf.OfZman(Zman.HAVDALAH)) {
            assertTrue("Motzei Shabbos" in texts(), "${texts()}")
            tapIcon(more)
            assertTrue(texts().containsAll(never), "${texts()}")
        }
        onNew(AlertOf.OfZman(Zman.HAVDALAH)) {
            assertTrue(string(Res.string.alert_at_the_time) in texts(), "${texts()}")
            tap(string(Res.string.alert_zman))
            tap(nameOf(Zman.SUNRISE))
            assertTrue("20 minutes" in texts(), "minutes he did not change start again: ${texts()}")
        }
        val saved = Alert("a", AlertOf.OfZman(Zman.HAVDALAH), 0)
        on(LuachPage.OfAlert(saved, isNew = false), saved) {
            tap(string(Res.string.alert_zman))
            tap(nameOf(Zman.SUNRISE))
            assertTrue(string(Res.string.alert_at_the_time) in texts(), "those he saved stay: ${texts()}")
        }
    }

    @Test
    fun theStepperGoesFromAtTheTimeToTwoHoursByFives() =
        onNew(shema.of) { model ->
            repeat(3) { tapIcon(less) }
            assertTrue("5 minutes" in texts(), "${texts()}")
            repeat(2) { tapIcon(less) }
            assertTrue(string(Res.string.alert_at_the_time) in texts(), "${texts()}")
            repeat(25) { tapIcon(more) }
            assertTrue("120 minutes" in texts(), "${texts()}")
            saves()
            assertEquals(
                120,
                model.alerts.alerts
                    .single()
                    .minutes,
            )
        }

    @Test
    fun aZmanWithOneCalculationHasNoShita() {
        for (zman in listOf(Zman.SUNSET, Zman.CANDLE_LIGHTING, Zman.HAVDALAH, LuachZman.LATEST_SHEMA)) {
            onNew(AlertOf.OfZman(zman)) {
                assertEquals(zman == LuachZman.LATEST_SHEMA, string(Res.string.alert_shita) in texts(), "$zman")
            }
        }
        onNew(AlertOf.OfOmer) { assertFalse(string(Res.string.alert_shita) in texts()) }
    }

    @Test
    fun aZmanThatIsOffAsksForAShitaBeforeItSaves() {
        val misheyakir = AlertOf.OfZman(LuachZman.MISHEYAKIR)
        onNew(misheyakir) { model ->
            assertFalse(string(Res.string.alert_your_shita) in texts(), "${texts()}")
            assertTrue(isOff(save))
            tap("11°")
            assertFalse(isOff(save))
            saves()
            assertEquals(
                "11-degrees",
                (
                    model.alerts.alerts
                        .single()
                        .of as AlertOf.OfZman
                ).shita?.key,
            )
        }
        val off = string(Res.string.alert_zman_off)
        val pick = string(Res.string.alert_pick_shita)
        onNew(misheyakir) {
            assertTrue(pick in texts(), "${texts()}")
            tap("11°")
            assertFalse(pick in texts(), "${texts()}")
        }
        on(LuachPage.Card.ALERTS, shema.copy(of = misheyakir)) {
            assertTrue(texts().any { it.endsWith("\n$off") }, "${texts()}")
            tap(nameOf(LuachZman.MISHEYAKIR))
            assertTrue(pick in texts(), "${texts()}")
        }
        // Chatzos has one shita alone, so there is none to pick.
        val noChatzos = app.openAt().apply { goBy(null, LuachZman.MIDDAY) }
        onNew(AlertOf.OfZman(LuachZman.MIDDAY), noChatzos) {
            assertTrue(off in texts(), "${texts()}")
            assertFalse(string(Res.string.alerts_silent) in texts(), "${texts()}")
        }
    }

    @Test
    fun oneThatIsOffSaysSoAndThatSavingTurnsItOn() {
        val says = string(Res.string.alert_is_off)
        on(LuachPage.OfAlert(shema, isNew = false)) { assertFalse(says in texts()) }
        on(LuachPage.OfAlert(shema.copy(isOn = false), isNew = false)) {
            assertTrue(string(Res.string.alert_edit) in texts(), "${texts()}")
            assertTrue(says in texts(), "${texts()}")
        }
    }

    @Test
    fun anotherShitaIsForThisAlertAlone() =
        onNew(shema.of) { model ->
            assertTrue(isChosen(string(Res.string.alert_your_shita)))
            assertFalse("Ba’al HaTanya" in texts())
            tap(string(Res.string.alert_another_shita))
            assertTrue(isOff(save), "until he picks which")
            tap("Ba’al HaTanya")
            tap(string(Res.string.alert_your_shita))
            assertFalse(isOff(save))
            saves()
            assertEquals(
                shema.of,
                model.alerts.alerts
                    .single()
                    .of,
            )
            assertEquals(emptyList(), model.shitos.changed())
        }

    @Test
    fun everyZmanAndTheOmerAreOffered() =
        onNew(shema.of) { model ->
            tap(string(Res.string.alert_zman))
            val all = (Zman.entries + LuachZman.entries).map(::nameOf) + string(Res.string.omer_count)
            assertEquals(all.toSet(), texts().filter { it in all }.toSet(), "${texts()}")
            tap(nameOf(Zman.SUNRISE))
            assertFalse(nameOf(LuachZman.DAWN) in texts(), "it closes")
            saves()
            assertEquals(listOf(AlertOf.OfZman(Zman.SUNRISE)), model.alerts.alerts.map { it.of })
        }

    @Test
    fun aTapOpensItToChangeOrDelete() =
        on(LuachPage.Card.ALERTS, shema.copy(isOn = false), shema.copy(id = "b", of = AlertOf.OfOmer)) { model ->
            assertTrue(
                "20 minutes after tzeis\nNext: Motzei Shabbos, Apr\u00A024, 8:48\u00A0PM" in texts(),
                "${texts()}",
            )
            tap(nameOf(LuachZman.LATEST_SHEMA))
            tapIcon(more)
            saves()
            assertEquals(shema.copy(minutes = 25), model.alerts.alerts.first(), "what he saves is on")
            tap(string(Res.string.omer_count))
            scrollToFoot()
            tap(string(DesignRes.string.delete))
            assertTrue("20 minutes after tzeis" in texts(), "it asks, and names it: ${texts()}")
            tap(string(DesignRes.string.cancel))
            assertEquals(2, model.alerts.alerts.size)
            tap(string(DesignRes.string.delete))
            tap(string(DesignRes.string.delete))
            assertEquals(listOf("a"), model.alerts.alerts.map { it.id })
            assertTrue(string(Res.string.alert_new) in texts(), "back on Alerts: ${texts()}")
        }

    @Test
    fun settingsSaysHowManyAreOn() {
        val model = app.openAt().apply { selectTab(LuachTab.SETTINGS) }
        val alerts = string(Res.string.alerts)
        onScreen(model) {
            assertTrue(string(DesignRes.string.value_off) in texts(), "${texts()}")
            model.alerts.save(shema)
            model.alerts.save(shema.copy(id = "b", minutes = 5))
            model.alerts.save(shema.copy(id = "c", minutes = 0, isOn = false))
            render()
            assertTrue("2 on" in texts(), "${texts()}")
            tap(alerts)
            assertTrue(string(Res.string.alert_new) in texts())
        }
    }

    @Test
    fun withoutExactAlarmsItSaysTheyMayComeEarly() {
        val exact = string(Res.string.alert_exact)
        on(LuachPage.Card.ALERTS, shema) { assertFalse(exact in texts()) }
        app.phone.exactAlarmsAllowed = false
        on(LuachPage.Card.ALERTS, shema) {
            assertTrue(down(exact)!! < down(nameOf(LuachZman.LATEST_SHEMA))!!, "${texts()}")
            tap(exact)
            assertEquals(1, app.phone.exactAlarmRequests)
        }
    }

    @Test
    fun aScreenReaderHearsWhichAlertASwitchTurnsOff() =
        on(LuachPage.Card.ALERTS, shema, shema.copy(id = "b", of = AlertOf.OfZman(Zman.SUNSET), minutes = 0)) { model ->
            val name = "Sof zman Krias Shema, 20 minutes before"
            assertTrue(isOn(name))
            assertTrue(isOn("Shkiah, At the time"))
            tapIcon(name)
            assertFalse(isOn(name))
            assertEquals(listOf(false, true), model.alerts.alerts.map { it.isOn })
            assertTrue("20 minutes before\nOff" in texts(), "${texts()}")
        }
}
