package app.fortyseah.engine.rules

import app.fortyseah.testing.chabadClock
import app.fortyseah.zmanim.Dawn
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsTest {
    /** A value other than the Chassidish one for every rule, taken from the rule's own options. */
    private val changed: Map<String, String> =
        SettingsCodec.rules.associate { rule ->
            rule.key to rule.options.first { it != rule.value(Presets.of(PresetId.CHASSIDISH)) }
        }

    @Test
    fun everyRuleHasItsOwnKeyAndEveryChoiceAtLeastTwoOptions() {
        assertEquals(SettingsCodec.names.size, SettingsCodec.names.toSet().size)
        assertEquals(SettingsCodec.names.drop(2).toSet(), changed.keys)
        SettingsCodec.rules.forEach { assertTrue(it.options.size >= 2, it.key) }
    }

    @Test
    fun everyTopicOfTheCustomPageHasRulesAndKeysKeepTheirPart() {
        RuleGroup.entries.forEach { group -> assertTrue(SettingsCodec.rules.any { it.group == group }, "$group") }
        // A key's first word names the part of the settings it changes, whatever topic lists it.
        val parts =
            mapOf<String, (HalachicSettings) -> Any>(
                "separation" to { it.separation },
                "vestos" to { it.vestos },
                "time" to { it.onahTimes to it.time },
            )
        for ((key, value) in changed) {
            val edited = SettingsCodec.decode(mapOf(SettingsCodec.PRESET to "custom", key to value))
            val part = key.substringBefore('.')
            assertTrue(part in parts, key)
            parts.forEach { (name, get) -> assertEquals(name == part, get(edited) != get(Presets.custom()), key) }
        }
    }

    @Test
    fun theChassidishDefaultsAreUnchangedByThisRelease() {
        // Every value of the Chassidish preset, as docs/presets/presets.md lists it with its source (ADR 0083). A
        // change here is a change of the preset: say so in the pull request, with its source.
        val expected =
            mapOf(
                "preset" to "chassidish",
                "custom-base" to "chassidish",
                "separation.hefsek-earliest-day" to "day-5",
                "separation.hefsek-after-sunset" to "later-day",
                "separation.sighting-after-sunset" to "earlier-day",
                "separation.bedikah-from" to "dawn",
                "separation.bedikah-after-sunset" to "too-late",
                "separation.missed-bedikah-day" to "add-a-day-at-most-5-days-between",
                "separation.mikvah-night-after-rest-day" to "prepare-before",
                "separation.yom-tov-for-a-visitor" to "where-she-is",
                "separation.vest-onah-on-mikvah-night" to "moves",
                "separation.day-31-on-mikvah-night" to "kept",
                "separation.moved-onto-yom-tov" to "stays",
                "separation.tisha-bav-put-off" to "moves",
                "time.onah-edges" to "sunrise-and-sunset",
                "time.twelve-hours" to "not-kept",
                "vestos.onah-after-travel" to "ended-in-both-places",
                "time.dawn" to "degrees-19-8",
                "vestos.bein-hashmashos-onset" to "night-only",
                "vestos.bedikah-blood" to "no-vest",
                "vestos.findings-set-a-vest" to "full",
                "vestos.during-the-onah" to "affection-a-stringency",
                "vestos.onah-beinonis-days" to "days-30-and-31",
                "vestos.day-31-alone" to "full-rules",
                "vestos.onah-beinonis-length" to "night-and-day",
                "vestos.long-cycles" to "always-kept",
                "vestos.long-cycles-after-a-pause" to "kept-again",
                "vestos.beinonis-bedikah-days" to "days-30-and-31",
                "vestos.beinonis-bedikah" to "once-in-day-onah",
                "vestos.reminder-bedikah-until" to "second-onah-or-a-day",
                "vestos.or-zarua-vestos" to "every-vest",
                "vestos.onah-before-beinonis" to "never",
                "vestos.or-zarua-carried-over" to "kept",
                "vestos.or-zarua-on-mikvah-night" to "kept",
                "vestos.haflagah-counted" to "days-onset-to-onset",
                "vestos.longer-interval" to "until-passed",
                "vestos.yom-hachodesh-after-new-flow" to "kept-once",
                "vestos.yom-hachodesh-carried" to "kept",
                "vestos.outside-her-cycles" to "kept",
                "vestos.missing-30th" to "both-and-next-30th",
                "vestos.kavua-past-a-short-month" to "full",
                "vestos.vest-kavua" to "kavua-kept",
                "vestos.beside-kavua" to "stray-kept",
                "vestos.kavua-uprooting" to "needs-bedikah",
                "vestos.kavua-after-changes" to "comes-back",
                "vestos.kavua-with-no-period" to "uprooted-after-three-intervals",
                "vestos.weekday-vest" to "three-periods-in-full",
                "vestos.sirug-vest" to "three-periods-in-full",
                "vestos.step-past-the-month" to "lechumra",
                "vestos.in-pregnancy" to "at-three-months",
                "vestos.kavua-missed-in-pregnancy" to "counts",
                "vestos.beinonis-in-early-pregnancy" to "day-30",
                "vestos.kavua-after-birth" to "exempt-24-months",
                "vestos.months-after-a-birth" to "leap-month-counted",
                "vestos.equal-onahs" to "not-kept",
                "vestos.rosh-chodesh" to "between-two-firsts",
                "vestos.after-a-miscarriage" to "like-a-birth-after-40-days",
                "vestos.kavua-within-24-months" to "lechumra",
            )
        assertEquals(expected, SettingsCodec.encode(Presets.of(PresetId.CHASSIDISH)))
        // Nightfall and candle lighting are kept in the zmanim table (ADR 0042); dawn is the preset's (ADR 0086).
        assertEquals(
            TimeRules(TwilightRule.MinutesAfterSunset(72), 18, Dawn.DEGREES_19_8),
            Presets.of(PresetId.CHASSIDISH).time,
        )
    }

    private val sephardi = PresetId.under(MinhagGroup.SEPHARDI)

    @Test
    fun theChabadPresetHasTheBaalHaTanyasTimes() {
        assertEquals(chabadClock.rules, Presets.of(PresetId.CHABAD).time)
        // Every other minhag counts by Chassidish's, but for the Sephardi dawn.
        val chassidish = Presets.of(PresetId.CHASSIDISH).time
        (PresetId.bases - PresetId.CHABAD - sephardi.toSet()).forEach {
            assertEquals(
                chassidish,
                Presets.of(it).time,
                it.key,
            )
        }
    }

    @Test
    fun theSephardiPresetsHaveDawnATenthOfTheDayBeforeSunrise() {
        // 72 seasonal minutes: Chazon Ovadia, Yom Tov, p. שיב; Or LeTzion 2, 6:1, p. נ.
        val times = Presets.of(PresetId.CHASSIDISH).time.copy(dawn = Dawn.SEASONAL_MINUTES_72)
        sephardi.forEach { assertEquals(times, Presets.of(it).time, it.key) }
    }

    @Test
    fun theChassidishPresetRoundTrips() {
        val encoded = SettingsCodec.encode(Presets.of(PresetId.CHASSIDISH))
        assertEquals("chassidish", encoded[SettingsCodec.PRESET])
        assertEquals(Presets.of(PresetId.CHASSIDISH), SettingsCodec.decode(encoded))
        assertEquals(Presets.of(PresetId.CHASSIDISH), SettingsCodec.decode(emptyMap()))
    }

    @Test
    fun theStandardAshkenaziKeyIsReadAsChassidish() {
        // The preset it replaced: phones, backups and exports may still hold its key (ADR 0028).
        assertEquals(PresetId.CHASSIDISH, PresetId.of("standard-ashkenazi"))
        assertEquals(
            Presets.of(PresetId.CHASSIDISH),
            SettingsCodec.decode(
                mapOf(SettingsCodec.PRESET to "standard-ashkenazi"),
            ),
        )
    }

    @Test
    fun everyValueCanBeChangedInCustom() {
        for ((key, value) in changed) {
            val decoded = SettingsCodec.decode(mapOf(SettingsCodec.PRESET to "custom", key to value))
            assertNotEquals(Presets.custom(), decoded, key)
            assertEquals(value, SettingsCodec.encode(decoded)[key], key)
            // Only that one value changed.
            val others = SettingsCodec.encode(decoded) - key
            assertEquals(SettingsCodec.encode(Presets.custom()) - key, others, key)
        }
        val all = SettingsCodec.decode(changed + (SettingsCodec.PRESET to "custom"))
        assertEquals(
            changed + (SettingsCodec.PRESET to "custom") + (SettingsCodec.BASE to "chassidish"),
            SettingsCodec.encode(all),
        )
    }

    @Test
    fun aGroupOpensWithItsGeneralPresetAndAChildIsInItsRootsGroup() {
        assertEquals<Map<MinhagGroup?, List<PresetId>>>(
            mapOf(
                MinhagGroup.ASHKENAZI to listOf(PresetId.GENERAL_ASHKENAZI, PresetId.MORDECHAI_WILLIG),
                MinhagGroup.CHASSIDISH to listOf(PresetId.CHASSIDISH, PresetId.CHABAD),
                MinhagGroup.SEPHARDI to
                    listOf(PresetId.SHULCHAN_ARUCH, PresetId.OVADIA_YOSEF, PresetId.MORDECHAI_ELIYAHU),
            ),
            PresetId.bases.groupBy { it.group },
        )
        PresetId.bases.forEach { preset -> preset.root?.let { assertEquals(it.group, preset.group, preset.key) } }
        assertNull(PresetId.CUSTOM.group)
    }

    @Test
    fun customStartsFromEveryNamedPresetAndKeepsItsBase() {
        assertEquals(PresetId.entries - PresetId.CUSTOM, PresetId.bases)
        PresetId.bases.forEach { base ->
            val custom = Presets.custom(base)
            assertEquals(base, custom.base)
            assertEquals(
                SettingsCodec.encode(Presets.of(base)) - SettingsCodec.PRESET,
                SettingsCodec.encode(custom) - SettingsCodec.PRESET,
            )
            val stored = mapOf(SettingsCodec.PRESET to "custom", SettingsCodec.BASE to base.key)
            assertEquals(custom, SettingsCodec.decode(stored))
        }
    }

    @Test
    fun aBaseThisVersionCannotReadFallsBackToTheDefault() {
        // The base is only shown, so an older app still reads a newer phone's Custom; Custom is never its own base.
        listOf("nusach-x", "custom").forEach { key ->
            val decoded = SettingsCodec.decode(mapOf(SettingsCodec.PRESET to "custom", SettingsCodec.BASE to key))
            assertEquals(Presets.custom(PresetId.UNSTORED), decoded, key)
        }
    }

    @Test
    fun everyOptionCanBeSetOnCustom() {
        SettingsCodec.rules.forEach { rule ->
            rule.options.forEach { value ->
                val changed =
                    assertNotNull(SettingsCodec.change(Presets.custom(), rule.key, value), "${rule.key} = $value")
                assertEquals(value, rule.value(changed))
            }
        }
    }

    @Test
    fun aNamedPresetAndBadValuesAreRefused() {
        val key = "separation.mikvah-night-after-rest-day"
        assertNull(SettingsCodec.change(Presets.of(PresetId.CHASSIDISH), key, "next-night"))
        val custom = Presets.custom()
        assertNull(SettingsCodec.change(custom, key, "maybe"))
        val changed = assertNotNull(SettingsCodec.change(custom, key, "next-night"))
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, changed.separation.mikvahNightAfterRestDay)
    }

    @Test
    fun customStoresOnlyTheRulesSheEdited() {
        val rows = { settings: HalachicSettings -> SettingsCodec.rows(settings).filterValues { it != null } }
        assertEquals(mapOf(SettingsCodec.PRESET to "chassidish"), rows(Presets.of(PresetId.CHASSIDISH)))
        assertEquals(
            mapOf(SettingsCodec.PRESET to "custom", SettingsCodec.BASE to "chassidish"),
            rows(Presets.custom()),
        )
        val (key, value) = changed.entries.first()
        val edited = assertNotNull(SettingsCodec.change(Presets.custom(), key, value))
        assertEquals(value, rows(edited)[key])
        assertEquals(3, rows(edited).size)
        // Every rule has a row, so a rule set back to its base's value has its old row removed.
        assertEquals(SettingsCodec.names.toSet(), SettingsCodec.rows(Presets.custom()).keys)
    }

    @Test
    fun aNamedPresetIgnoresStoredValues() {
        val decoded = SettingsCodec.decode(changed + (SettingsCodec.PRESET to "chassidish"))
        assertEquals(Presets.of(PresetId.CHASSIDISH), decoded)
        assertFalse(decoded.isEditable)
        assertTrue(Presets.custom().isEditable)
    }

    @Test
    fun rowsABuildFromBefore0031WroteAreNotReadAsCustom() {
        // Every row a 13 December build stored under Chassidish (synthetic: no history), with Custom then chosen.
        val old =
            """
            time.nightfall=minutes:72
            time.havdalah=minutes:72
            time.candle-lighting-minutes=18
            time.night-begins=sunset
            time.day-onah-starts=sunrise
            time.day-onah-ends=night-start
            time.night-onah-ends=sunrise
            time.twelve-hour-onah=false
            time.yom-tov-days=by-place
            time.use-elevation=false
            separation.minimum-days=5
            separation.minimum-days-after-restart=1
            separation.minimum-days-after-shailah=5
            separation.hefsek-deadline=sunset-or-candle-lighting
            separation.bedikos-per-day=2
            separation.mikvah-night-on-fast=next-night
            separation.mikvah-night-after-rest-day=prepare-before
            separation.separated-while-shailah-pending=true
            separation.warn-missing-bedikah=true
            separation.missing-entries-after-days=14
            separation.shailah-niddah-sets-vestos=false
            vestos.onah-beinonis=true
            vestos.onah-beinonis-day-30=true
            vestos.onah-beinonis-day-31=true
            vestos.onah-beinonis-on-date=false
            vestos.onah-beinonis-span=onah
            vestos.onah-beinonis-day-31-span=onah
            vestos.onah-beinonis-long-cycles=never
            vestos.haflagah=true
            vestos.haflagah-count=days-onset-to-onset
            vestos.haflagah-kept=until-passed
            vestos.yom-hachodesh=true
            vestos.yom-hachodesh-span=onah
            vestos.yom-hachodesh-missing-day=first-of-following-month
            vestos.yom-hachodesh-during-flow=carried
            vestos.or-zarua=true
            vestos.or-zarua-for=every-veses
            vestos.or-zarua-before-beinonis=true
            vestos.or-zarua-on-day-31=true
            vestos.or-zarua-waived-on-mikvah-night=false
            vestos.veses-kavua=true
            vestos.kavua-activation=automatic-simple
            vestos.suggest-kavua=true
            vestos.kavua-matches=3
            vestos.kavua-uproot-misses=3
            vestos.kavua-same-onah=true
            vestos.kavua-first-sighting-same-onah=false
            vestos.dilug-crosses-month=true
            vestos.kavua-early-period-is-miss=false
            vestos.kavua-returns-after-one=true
            vestos.other-vestos-with-kavua=false
            vestos.onah-beinonis-with-kavua=false
            vestos.bein-hashmashos-sighting=both-onahs
            vestos.sighting-in-seven-days-sets-vestos=true
            vestos.skip-days-after-sighting=0
            vestos.bedikah-on-onah=required
            vestos.bedikah-on-irregular=reminder-only
            vestos.bedikah-on-day-31=false
            vestos.pregnancy-stops=at-three-months
            vestos.after-birth=exempt-24-months
            vestos.no-kavua-within-24-months-of-birth=true
            vestos.sighting-while-stopped=irregular-vestos
            vestos.onah-restriction=relations-and-affection
            """.trimIndent().lines().associate {
                it.substringBefore('=') to it.substringAfter('=')
            }
        assertEquals(Presets.custom(), SettingsCodec.decode(old + (SettingsCodec.PRESET to "custom")))
    }

    @Test
    fun unknownKeysAreIgnoredAndBadValuesRefused() {
        assertEquals(Presets.custom(), SettingsCodec.decode(mapOf("preset" to "custom", "future.rule" to "x")))
        assertFailsWith<IllegalArgumentException> {
            SettingsCodec.decode(
                mapOf(
                    "preset" to "custom",
                    "vestos.kavua-uprooting" to "maybe",
                ),
            )
        }
        assertFailsWith<IllegalArgumentException> { SettingsCodec.decode(mapOf("preset" to "nusach-x")) }
    }
}
