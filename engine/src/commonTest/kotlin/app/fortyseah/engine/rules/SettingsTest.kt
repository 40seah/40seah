package app.fortyseah.engine.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SettingsTest {
    /** A value other than the Standard Ashkenazi one for every rule, taken from the rule's own kind. */
    private val changed: Map<String, String> =
        SettingsCodec.rules.associate { rule ->
            val current = rule.value(Presets.standardAshkenazi)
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
    fun theStandardDefaultsAreUnchangedByThisRelease() {
        // Rules added with the onah research keep the behaviour of the spec of 11 December 2026.
        val v = Presets.standardAshkenazi.vestos
        assertTrue(v.onahBeinonisDay30 && v.onahBeinonisDay31 && !v.onahBeinonisOnDate)
        assertEquals(OnahBeinonisSpan.ONAH, v.onahBeinonisSpan)
        assertEquals(KavuaActivation.AUTOMATIC_SIMPLE, v.kavuaActivation)
        // Changed on purpose on 13 December 2026 (spec): the cautious bedikah after an onah, and mikvah night moves
        // off Yom Kippur and Tisha B'Av. A shailah answered niddah while permitted waits the full five days.
        assertEquals(BedikahOnOnah.REQUIRED, v.bedikahOnOnah)
        val sep = Presets.standardAshkenazi.separation
        assertEquals(MikvahNightOnFast.NEXT_NIGHT, sep.mikvahNightOnFast)
        assertEquals(sep.minimumDaysBeforeHefsek, sep.minimumDaysAfterShailah)
        // Changed on purpose on 13 December 2026 to follow the Code of Jewish Family Purity: no bedikah after day 31,
        // a reminder after an irregular vest, prepare before a mikvah night after Shabbos or Yom Tov, separated while
        // a shailah waits, and a warning for day 1 or day 7 with no bedikah.
        assertFalse(v.bedikahOnDay31)
        assertEquals(BedikahOnOnah.REMINDER_ONLY, v.bedikahOnIrregular)
        assertEquals(MikvahNightAfterRestDay.PREPARE_BEFORE, sep.mikvahNightAfterRestDay)
        assertTrue(sep.separatedWhileShailahPending && sep.warnMissingBedikah)
    }

    @Test
    fun theStandardPresetRoundTrips() {
        val encoded = SettingsCodec.encode(Presets.standardAshkenazi)
        assertEquals("standard-ashkenazi", encoded[SettingsCodec.PRESET])
        assertEquals(Presets.standardAshkenazi, SettingsCodec.decode(encoded))
        assertEquals(Presets.standardAshkenazi, SettingsCodec.decode(emptyMap()))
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
        val decoded = SettingsCodec.decode(changed + (SettingsCodec.PRESET to "standard-ashkenazi"))
        assertEquals(Presets.standardAshkenazi, decoded)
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
