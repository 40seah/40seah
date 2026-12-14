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
        // Every value of the Chassidish preset, as the spec lists it (ADRs 0028 and 0031, after the Code of Jewish
        // Family Purity). A change here is a change of the preset: say so in the pull request, with its source.
        val expected =
            mapOf(
                "preset" to "chassidish",
                "time.nightfall" to "minutes:72",
                "time.havdalah" to "minutes:72",
                "time.candle-lighting-minutes" to "18",
                "time.yom-tov-days" to "by-place",
                "separation.bedikos-per-day" to "2",
                "separation.mikvah-night-after-rest-day" to "prepare-before",
                "separation.shailah-niddah-sets-vestos" to "false",
                "vestos.yom-hachodesh-missing-day" to "both-and-next-30th",
                "vestos.kavua-activation" to "automatic-simple",
                "vestos.suggest-kavua" to "true",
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
                    "vestos.suggest-kavua" to "maybe",
                ),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SettingsCodec.decode(mapOf("preset" to "custom", "separation.bedikos-per-day" to "3"))
        }
        assertFailsWith<IllegalArgumentException> { SettingsCodec.decode(mapOf("preset" to "nusach-x")) }
    }
}
