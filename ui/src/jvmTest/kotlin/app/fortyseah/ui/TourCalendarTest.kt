package app.fortyseah.ui

import app.fortyseah.calendar.ui.model.monthAt
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.facts.WhyLine
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshDriver
import app.fortyseah.ui.tour.TourCalendar
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.TwilightRule.DegreesBelowHorizon
import kotlin.random.Random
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

    /** Every minhag as Custom's base, with every rule set by chance: rules together, not one at a time. */
    @Test
    fun rulesMixedAtRandomTellTheWholeStory() {
        val chance = Random(SEED)
        repeat(MIXES) { nth ->
            val mixed =
                SettingsCodec.rules
                    .filter {
                        it.options.isNotEmpty()
                    }.fold(Presets.custom(PresetId.bases.random(chance))) { rules, rule ->
                        SettingsCodec.change(rules, rule.key, rule.options.random(chance)) ?: rules
                    }
            tellsTheStory("mix $nth: $mixed", mixed)
        }
    }

    /** Custom takes any minutes up to three hours, or any degrees under thirty; under one, the sun is still up. */
    @Test
    fun nightfallsFromSunsetToThreeHoursAfterTellTheWholeStory() =
        (
            (listOf(1, 18) + (40..180 step 20)).map(TwilightRule::MinutesAfterSunset) +
                (1..29).map { DegreesBelowHorizon(it + 0.5) }
        ).forEach { nightfall ->
            val custom = Presets.custom()
            tellsTheStory("$nightfall", custom.copy(time = custom.time.copy(nightfall = nightfall)))
        }

    private fun tellsTheStory(
        name: String,
        rules: HalachicSettings,
    ) = TourCalendar(freshDriver(), rules, slides = false).run {
        fun lines() = today().view.lines
        toHefsekDay()
        assertEquals(Action.HEFSEK, today().view.action, name)
        model.entry.press(Action.HEFSEK)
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
        findOnah()
        val date = assertNotNull(onahDay, name)
        val onah = assertNotNull(model.calendar.day(date, now), name).onahs.filter { it.why.isNotEmpty() }[onahWhy]
        assertTrue(onah.onah == Onah.DAY && onah.why.any { it is WhyLine.OnahBeinonis }, name)
        val month = assertNotNull(model.calendar.month(monthAt(brooklyn.dateOf(now), 0, hebrew = false), now), name)
        assertTrue(month.weeks.flatten().any { it.date == date }, "$name: $date is on the month's page")
        close()
    }

    private fun TourCalendar.today() = checkNotNull(model.calendar.today(now))

    private companion object {
        const val SEED = 40
        const val MIXES = 200
    }
}
