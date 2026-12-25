package app.fortyseah.ui

import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.facts.WhyLine
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.TwilightRule.DegreesBelowHorizon
import app.fortyseah.ui.tour.TourCalendar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The tour's made-up calendar, which has to tell its whole story whatever minhag she keeps. */
class TourCalendarTest {
    @Test
    fun everyMinhagTellsTheWholeStory() = PresetId.bases.forEach { tellsTheStory(it.key, Presets.of(it)) }

    @Test
    fun everyRuleOfCustomTellsTheWholeStory() =
        SettingsCodec.rules.forEach { rule ->
            rule.options.forEach { option ->
                val rules = assertNotNull(SettingsCodec.change(Presets.custom(), rule.key, option))
                tellsTheStory("${rule.key} = $option", rules)
            }
        }

    /** Custom takes any minutes up to three hours, or any degrees under thirty. */
    @Test
    fun everyNightfallTellsTheWholeStory() =
        ((60..180 step 20).map(TwilightRule::MinutesAfterSunset) + (5..29 step 4).map { DegreesBelowHorizon(it + 0.5) })
            .forEach { nightfall ->
                val custom = Presets.custom()
                tellsTheStory("$nightfall", custom.copy(time = custom.time.copy(nightfall = nightfall)))
            }

    private fun tellsTheStory(
        name: String,
        rules: HalachicSettings,
    ) = TourCalendar(tourDriver(), rules).run {
        fun lines() = today().view.lines
        toHefsekDay()
        assertEquals(Action.HEFSEK, today().view.action, name)
        model.press(Action.HEFSEK)
        assertEquals(
            3.seconds,
            model.entry.draft
                ?.autoSave
                ?.total,
            name,
        )
        model.entry.submit()
        assertTrue(StatusLine.SevenDaysBegin in lines() && lines().any { it is StatusLine.MikvahNight }, name)
        repeat(3) { nextDay() }
        assertTrue(StatusLine.DayOfSeven(3) in lines(), name)
        assertEquals(7, (today().view.ring as Ring.Segments).count, name)
        assertEquals(emptyList(), today().ticks, name)
        repeat(4) { nextDay() }
        assertTrue(StatusLine.MikvahTonight in lines(), "$name: ${lines()}")
        toMikvahNight()
        assertTrue(StatusLine.MikvahTonight in lines(), "$name: ${lines()}")
        record(Action.MIKVAH)
        nextDay()
        assertEquals(Tone.PERMITTED, today().view.tone, name)
        assertTrue(lines().any { it is StatusLine.NextOnah }, name)
        assertFalse(today().view.askRav, name)
        val (date, which) = nextOnahBeinonis()
        val onahs = assertNotNull(model.day(date, now), name).onahs
        assertTrue(onahs[which].onah == Onah.DAY && onahs[which].why.any { it is WhyLine.OnahBeinonis }, name)
        val month = assertNotNull(model.month(0, hebrew = false, now), name)
        assertTrue(month.weeks.flatten().any { it.date == date }, "$name: $date is on the month's page")
        close()
    }

    private fun TourCalendar.today() = checkNotNull(model.today(now))
}
