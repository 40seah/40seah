package app.fortyseah.ui

import app.fortyseah.data.slot
import app.fortyseah.design.res.day_number
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.text.timeText
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MissedBedikahDay
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.days147
import app.fortyseah.testing.sevenDaysCheckedOn
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikos_keep
import app.fortyseah.ui.res.bedikos_leave_out
import app.fortyseah.ui.res.bedikos_required
import app.fortyseah.ui.res.missing_bedikah_from_dawn
import app.fortyseah.ui.res.missing_bedikah_from_dawn_until
import app.fortyseah.ui.res.missing_bedikah_moves
import app.fortyseah.ui.res.missing_bedikah_recount
import app.fortyseah.ui.res.missing_bedikah_recount_by_other_days
import app.fortyseah.ui.res.morning_bedikah
import app.fortyseah.ui.res.notif_allow
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.today.MissingBedikahDialog
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The Bedikos card: its two switches, and what it says as day 1 or day 7 is left out (ADR 0103). */
class BedikosCardTest {
    private val now = Instant.parse("2026-12-06T15:00:00Z")
    private val reminders = string(Res.string.section_reminders)
    private val notifications = string(ReminderKind.BEDIKAH.title)
    private val required = string(Res.string.bedikos_required)

    /** The [card] of [model] on screen while [act] works it. */
    private fun onCard(
        model: AppModel,
        card: CardKind = CardKind.BEDIKOS,
        act: AppScene.() -> Unit,
    ) {
        model.pages.open(card)
        drawnStill(model, act = act)
    }

    /** Taps the box of [time] on [day]. */
    private fun AppScene.tick(
        day: Int,
        time: BedikahTime,
    ) {
        val slot = composed { keep -> keep(slotName(time.slot)) }
        tapIcon(string(DesignRes.string.two_parts, string(DesignRes.string.day_number, "$day"), slot))
    }

    @Test
    fun remindersStartOffAndTurnOnWithDaysOneAndSeven() {
        val model = sampleModel(now)
        onCard(model) {
            assertFalse(notifications in texts())
            tap(reminders)
            assertEquals(BedikahPlan.START, model.settings.halachic().bedikos)
            assertEquals(setOf(1, 7), BedikahPlan.START.times.keys)
            // The phone's own reminders are a second switch, still off.
            assertFalse(model.settings.notificationPrefs().on(ReminderKind.BEDIKAH))
            tap(notifications)
            assertTrue(model.settings.notificationPrefs().on(ReminderKind.BEDIKAH))
            tap(reminders)
            assertEquals(BedikahPlan.NONE, model.settings.halachic().bedikos)
            assertFalse(notifications in texts())
            // Turned on again, the phone's start off again.
            tap(reminders)
            assertFalse(model.settings.notificationPrefs().on(ReminderKind.BEDIKAH))
        }
    }

    @Test
    fun remindersTurnedOffByASlipComeBackWithHerOwnTicks() {
        val model = sampleModel(now, days147())
        onCard(model) {
            repeat(2) { tap(reminders) }
            assertEquals(days147(), model.settings.halachic().bedikos)
        }
    }

    @Test
    fun aPhoneThatAllowsNoRemindersIsAskedToOnceTheyAreOn() =
        listOf(true, false).forEach { allowed ->
            onCard(sampleModel(now, days147(), ReminderPhone(notificationsAllowed = allowed))) {
                assertFalse(string(Res.string.notif_allow) in texts())
                tap(notifications)
                assertEquals(!allowed, string(Res.string.notif_allow) in texts())
            }
        }

    @Test
    fun theNotificationsPageHasTheMorningTimeWhereABedikahIsBestThen() =
        listOf(PresetId.CHASSIDISH to false, PresetId.MORDECHAI_WILLIG to true).forEach { (preset, shown) ->
            val model = sampleModel(now)
            model.settings.choosePreset(preset)
            onCard(model, CardKind.NOTIFICATIONS) {
                assertEquals(shown, string(Res.string.morning_bedikah) in texts(), "$preset")
            }
        }

    @Test
    fun aSwitchNotShownDoesNotCountAsAReminderOn() {
        val model = sampleModel(now)
        model.settings.setNotificationPrefs(everyReminderOff.turned(ReminderKind.BEDIKAH, true))
        assertTrue(model.settings.notificationPrefs().allOff)
        model.settings.remindOfBedikos(BedikahPlan.START)
        assertFalse(model.settings.notificationPrefs().allOff)
    }

    @Test
    fun leavingOutDayOneSaysItIsRequiredAndAsks() {
        val model = sampleModel(now, EVERY_BEDIKAH)
        onCard(model) {
            // One of the day's two is no matter.
            tick(1, BedikahTime.MORNING)
            assertFalse(required in texts())
            tick(1, BedikahTime.BEFORE_SUNSET)
            assertTrue(required in texts())
            tap(string(Res.string.bedikos_keep))
            assertEquals(
                listOf(BedikahTime.BEFORE_SUNSET),
                model.settings
                    .halachic()
                    .bedikos
                    .on(1),
            )
            tick(1, BedikahTime.BEFORE_SUNSET)
            tap(string(Res.string.bedikos_leave_out))
            assertFalse(
                1 in
                    model.settings
                        .halachic()
                        .bedikos.times,
            )
            // A day between is left out with no word, and so is day 1 once it is out.
            BedikahTime.entries.forEach { tick(4, it) }
            assertFalse(required in texts())
        }
    }

    @Test
    fun untickingTheLastBoxTurnsRemindersOff() {
        val model = sampleModel(now, BedikahPlan.NONE.keeping(7, BedikahTime.MORNING, true))
        onCard(model) {
            tick(7, BedikahTime.MORNING)
            assertFalse(required in texts())
            assertFalse(notifications in texts())
        }
        assertEquals(BedikahPlan.NONE, model.settings.halachic().bedikos)
    }

    @Test
    fun theMissedBedikahQuestionSaysWhatFollowsForThatDay() {
        // Synthetic: under General Ashkenazi, day 1 missed only moves mikvah night, and day 7 starts the count again but
        // for a bedikah on a day between, as under Chabad; by Custom's stricter option whatever she did between.
        val general = Presets.of(PresetId.GENERAL_ASHKENAZI).copy(bedikos = EVERY_BEDIKAH)
        val moves = string(Res.string.missing_bedikah_moves)
        val again = string(Res.string.missing_bedikah_recount)
        val byOtherDays = string(Res.string.missing_bedikah_recount_by_other_days)
        val h =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
            }

        fun checkSays(
            says: String,
            now: String,
            settings: HalachicSettings = general,
        ) = assertEquals(listOf(says), said(h, h.at(now), settings, listOf(moves, again, byOtherDays)), now)
        checkSays(moves, "2027-01-09T12:00")
        h.bedikah("2027-01-08T09:00")
        checkSays(byOtherDays, "2027-01-15T12:00")
        checkSays(byOtherDays, "2027-01-15T12:00", Presets.of(PresetId.CHABAD).copy(bedikos = EVERY_BEDIKAH))
        val recount = customSeparation { it.copy(missedBedikahDay = MissedBedikahDay.RECOUNT) }
        checkSays(again, "2027-01-15T12:00", recount.copy(bedikos = EVERY_BEDIKAH))
    }

    @Test
    fun theMissedBedikahQuestionSaysHowLongAfterSunsetOneCounts() {
        // Synthetic: day 7 is 15 January 2027 in Brooklyn, whose sun sets at 4:53 PM.
        val h = sevenDaysCheckedOn("2027-01-09")
        val sunset = string(Res.string.missing_bedikah_from_dawn)
        val (beinHashmashos, anHour) =
            listOf(LocalTime(17, 3), LocalTime(17, 41)).map { until ->
                string(Res.string.missing_bedikah_from_dawn_until, composed { it(timeText(until)) })
            }
        val lines = listOf(sunset, beinHashmashos, anHour)
        val until = mapOf(PresetId.SHULCHAN_ARUCH to beinHashmashos, PresetId.OVADIA_YOSEF to anHour)
        for (preset in PresetId.bases - PresetId.MORDECHAI_ELIYAHU) {
            val settings = Presets.of(preset).copy(bedikos = EVERY_BEDIKAH)
            val told = said(h, h.at("2027-01-16T12:00"), settings, lines)
            assertEquals(listOf(until[preset] ?: sunset), told, preset.key)
        }
    }

    /** Which of [lines] the question about the missed day of [history] has at [now]. */
    private fun said(
        history: History,
        now: Instant,
        settings: HalachicSettings,
        lines: List<String>,
    ): List<String> {
        val asked = checkNotNull(history.status(now, settings).missingBedikah)
        val said = textsDrawn { MissingBedikahDialog(asked, settings.separation, history.place.timeZone) {} }
        return lines.filter { line -> said.any { line in it } }
    }
}
