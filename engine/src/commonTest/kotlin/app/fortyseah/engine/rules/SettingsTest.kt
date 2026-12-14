package app.fortyseah.engine.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SettingsTest {
    /** A value other than the Chassidish one for every rule, taken from the rule's own kind. */
    private val changed: Map<String, String> =
        SettingsCodec.rules.associate { rule ->
            val current = rule.value(Presets.chassidish)
            val candidates =
                when (val kind = rule.kind) {
                    RuleKind.Toggle -> listOf("true", "false")
                    is RuleKind.Choice -> kind.options
                    is RuleKind.Number -> kind.range.map { "$it" }
                    RuleKind.Twilight -> listOf("minutes:50", "degrees:8.5")
                }
            rule.key to candidates.first { it != current }
        }

    @Test
    fun everyRuleHasItsOwnKeyAndEveryChoiceAtLeastTwoOptions() {
        assertEquals(SettingsCodec.names.size, SettingsCodec.names.toSet().size)
        assertEquals(SettingsCodec.names.drop(1).toSet(), changed.keys)
        SettingsCodec.rules.forEach { (it.kind as? RuleKind.Choice)?.let { c -> assertTrue(c.options.size >= 2) } }
    }

    @Test
    fun everyTopicOfTheCustomCardHasRulesAndKeysKeepTheirPart() {
        RuleGroup.entries.forEach { group -> assertTrue(SettingsCodec.rules.any { it.group == group }, "$group") }
        SettingsCodec.rules.filter { it.group !in setOf(RuleGroup.TIMES, RuleGroup.SEPARATION) }.forEach {
            assertTrue(it.key.startsWith("vestos."), it.key)
        }
    }

    @Test
    fun theChassidishDefaultsAreUnchangedByThisRelease() {
        // Every value of the Chassidish preset, as the spec lists it (ADR 0028, after the Code of Jewish Family
        // Purity). A change here is a change of the preset: say so in the pull request, with its source.
        val expected =
            mapOf(
                "preset" to "chassidish",
                "time.nightfall" to "minutes:72",
                "time.havdalah" to "minutes:72",
                "time.candle-lighting-minutes" to "18",
                "time.night-begins" to "sunset",
                "time.day-onah-starts" to "sunrise",
                "time.day-onah-ends" to "night-start",
                "time.night-onah-ends" to "sunrise",
                "time.twelve-hour-onah" to "false",
                "time.yom-tov-days" to "by-place",
                "time.use-elevation" to "false",
                "separation.minimum-days" to "5",
                "separation.minimum-days-after-restart" to "1",
                "separation.minimum-days-after-shailah" to "5",
                "separation.hefsek-deadline" to "sunset-or-candle-lighting",
                "separation.bedikos-per-day" to "2",
                "separation.mikvah-night-on-fast" to "next-night",
                "separation.mikvah-night-after-rest-day" to "prepare-before",
                "separation.separated-while-shailah-pending" to "true",
                "separation.warn-missing-bedikah" to "true",
                "separation.missing-entries-after-days" to "14",
                "separation.shailah-niddah-sets-vestos" to "false",
                "vestos.onah-beinonis" to "true",
                "vestos.onah-beinonis-day-30" to "true",
                "vestos.onah-beinonis-day-31" to "true",
                "vestos.onah-beinonis-on-date" to "false",
                "vestos.onah-beinonis-span" to "onah",
                "vestos.onah-beinonis-day-31-span" to "onah",
                "vestos.onah-beinonis-long-cycles" to "never",
                "vestos.haflagah" to "true",
                "vestos.haflagah-count" to "days-onset-to-onset",
                "vestos.haflagah-kept" to "until-passed",
                "vestos.yom-hachodesh" to "true",
                "vestos.yom-hachodesh-span" to "onah",
                "vestos.yom-hachodesh-missing-day" to "first-of-following-month",
                "vestos.yom-hachodesh-during-flow" to "carried",
                "vestos.or-zarua" to "true",
                "vestos.or-zarua-for" to "every-veses",
                "vestos.or-zarua-before-beinonis" to "true",
                "vestos.or-zarua-on-day-31" to "true",
                "vestos.or-zarua-waived-on-mikvah-night" to "false",
                "vestos.veses-kavua" to "true",
                "vestos.kavua-activation" to "automatic-simple",
                "vestos.suggest-kavua" to "true",
                "vestos.kavua-matches" to "3",
                "vestos.kavua-uproot-misses" to "3",
                "vestos.kavua-same-onah" to "true",
                "vestos.kavua-first-sighting-same-onah" to "false",
                "vestos.dilug-crosses-month" to "true",
                "vestos.kavua-early-period-is-miss" to "false",
                "vestos.kavua-returns-after-one" to "true",
                "vestos.other-vestos-with-kavua" to "false",
                "vestos.onah-beinonis-with-kavua" to "false",
                "vestos.bein-hashmashos-sighting" to "both-onahs",
                "vestos.sighting-in-seven-days-sets-vestos" to "true",
                "vestos.skip-days-after-sighting" to "0",
                "vestos.bedikah-on-onah" to "required",
                "vestos.bedikah-on-irregular" to "reminder-only",
                "vestos.bedikah-on-day-31" to "false",
                "vestos.pregnancy-stops" to "at-three-months",
                "vestos.after-birth" to "exempt-24-months",
                "vestos.no-kavua-within-24-months-of-birth" to "true",
                "vestos.sighting-while-stopped" to "irregular-vestos",
                "vestos.onah-restriction" to "relations-and-affection",
            )
        assertEquals(expected, SettingsCodec.encode(Presets.chassidish))
    }

    @Test
    fun theChassidishPresetRoundTrips() {
        val encoded = SettingsCodec.encode(Presets.chassidish)
        assertEquals("chassidish", encoded[SettingsCodec.PRESET])
        assertEquals(Presets.chassidish, SettingsCodec.decode(encoded))
        assertEquals(Presets.chassidish, SettingsCodec.decode(emptyMap()))
    }

    @Test
    fun theStandardAshkenaziKeyIsReadAsChassidish() {
        // The preset it replaced: phones, backups and exports may still hold its key (ADR 0028).
        assertEquals(PresetId.CHASSIDISH, PresetId.of("standard-ashkenazi"))
        assertEquals(Presets.chassidish, SettingsCodec.decode(mapOf(SettingsCodec.PRESET to "standard-ashkenazi")))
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
        assertEquals(changed + (SettingsCodec.PRESET to "custom"), SettingsCodec.encode(all))
    }

    @Test
    fun aNamedPresetIgnoresStoredValues() {
        val decoded = SettingsCodec.decode(changed + (SettingsCodec.PRESET to "chassidish"))
        assertEquals(Presets.chassidish, decoded)
        assertFalse(decoded.isEditable)
        assertTrue(Presets.custom().isEditable)
    }

    @Test
    fun unknownKeysAreIgnoredAndBadValuesRefused() {
        assertEquals(Presets.custom(), SettingsCodec.decode(mapOf("preset" to "custom", "future.rule" to "x")))
        assertFailsWith<IllegalArgumentException> {
            SettingsCodec.decode(
                mapOf(
                    "preset" to "custom",
                    "vestos.haflagah" to "maybe",
                ),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SettingsCodec.decode(mapOf("preset" to "custom", "separation.minimum-days" to "40"))
        }
        assertFailsWith<IllegalArgumentException> {
            SettingsCodec.decode(mapOf("preset" to "custom", "separation.bedikos-per-day" to "3"))
        }
        assertFailsWith<IllegalArgumentException> { SettingsCodec.decode(mapOf("preset" to "nusach-x")) }
    }

    @Test
    fun theMissingEntriesDaysAllowForTheLongestWaitBeforeTheHefsek() {
        // 14 days is enough after a 5-day wait (5 + 7), but not after a 10-day wait.
        val custom = Presets.custom()
        for (key in listOf("separation.minimum-days-after-shailah", "separation.minimum-days-after-restart")) {
            assertFailsWith<IllegalArgumentException> { SettingsCodec.rule(key).with(custom, "10") }
            val stored = mapOf("preset" to "custom", key to "10", "separation.missing-entries-after-days" to "17")
            // Decoding sets one rule at a time; they only have to fit together at the end.
            assertEquals(17, SettingsCodec.decode(stored).separation.missingEntriesAfterDays)
            val tooShort = stored - "separation.missing-entries-after-days"
            assertFailsWith<IllegalArgumentException> { SettingsCodec.decode(tooShort) }
        }
    }
}
