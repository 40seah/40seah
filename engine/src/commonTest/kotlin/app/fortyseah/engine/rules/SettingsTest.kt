package app.fortyseah.engine.rules

import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.testing.sampleValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsTest {
    /** A value other than the Chassidish one for every rule, taken from the rule's own kind. */
    private val changed: Map<String, String> =
        SettingsCodec.rules.associate { rule ->
            rule.key to sampleValues(rule.kind).first { it != rule.value(Presets.chassidish) }
        }

    @Test
    fun everyRuleHasItsOwnKeyAndEveryChoiceAtLeastTwoOptions() {
        assertEquals(SettingsCodec.names.size, SettingsCodec.names.toSet().size)
        assertEquals(SettingsCodec.names.drop(2).toSet(), changed.keys)
        SettingsCodec.rules.forEach { (it.kind as? RuleKind.Choice)?.let { c -> assertTrue(c.options.size >= 2) } }
    }

    @Test
    fun everyTopicOfTheCustomPageHasRulesAndKeysKeepTheirPart() {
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
                "custom-base" to "chassidish",
                "time.nightfall" to "minutes:72",
                "time.candle-lighting-minutes" to "18",
                "separation.mikvah-night-after-rest-day" to "prepare-before",
                "vestos.yom-hachodesh-missing-day" to "both-and-next-30th",
                "vestos.kavua-activation" to "automatic-simple",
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
        assertEquals(
            changed + (SettingsCodec.PRESET to "custom") + (SettingsCodec.BASE to "chassidish"),
            SettingsCodec.encode(all),
        )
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
            assertEquals(Presets.custom(PresetId.DEFAULT), decoded, key)
        }
    }

    @Test
    fun everySampleValueCanBeSetOnCustom() {
        SettingsCodec.rules.forEach { rule ->
            sampleValues(rule.kind).forEach { value ->
                val changed =
                    assertNotNull(SettingsCodec.change(Presets.custom(), rule.key, value), "${rule.key} = $value")
                assertEquals(value, rule.value(changed))
            }
        }
    }

    @Test
    fun aNamedPresetAndBadValuesAreRefused() {
        assertNull(SettingsCodec.change(Presets.chassidish, "time.candle-lighting-minutes", "20"))
        val custom = Presets.custom()
        assertNull(SettingsCodec.change(custom, "time.candle-lighting-minutes", "91"))
        assertNull(SettingsCodec.change(custom, "time.nightfall", "minutes:abc"))
        val changed =
            assertNotNull(SettingsCodec.change(custom, "separation.mikvah-night-after-rest-day", "next-night"))
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, changed.separation.mikvahNightAfterRestDay)
        val degrees = assertNotNull(SettingsCodec.change(custom, "time.nightfall", "degrees:8.5"))
        assertEquals(TwilightRule.DegreesBelowHorizon(8.5), degrees.time.nightfall)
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
                    "vestos.kavua-activation" to "maybe",
                ),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SettingsCodec.decode(mapOf("preset" to "custom", "time.candle-lighting-minutes" to "91"))
        }
        assertFailsWith<IllegalArgumentException> { SettingsCodec.decode(mapOf("preset" to "nusach-x")) }
    }
}
