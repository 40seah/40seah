package app.fortyseah.engine.rules

import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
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
            rule.key to rule.options.first { it != rule.value(Presets.chassidish) }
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
                "time" to { it.onahTimes },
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
        // Every value of the Chassidish preset, as docs/presets/chassidish.md lists it with its source (ADR 0041). A
        // change here is a change of the preset: say so in the pull request, with its source.
        val expected =
            mapOf(
                "preset" to "chassidish",
                "custom-base" to "chassidish",
                "separation.mikvah-night-after-rest-day" to "prepare-before",
                "separation.vest-onah-on-mikvah-night" to "moves",
                "separation.day-31-on-mikvah-night" to "ask-rav",
                "time.onah-edges" to "sunrise-and-sunset",
                "time.twelve-hours" to "not-kept",
                "vestos.bein-hashmashos-onset" to "night-only",
                "vestos.during-the-onah" to "affection-a-stringency",
                "vestos.onah-beinonis-days" to "days-30-and-31",
                "vestos.onah-beinonis-length" to "night-and-day",
                "vestos.long-cycles" to "always-kept",
                "vestos.beinonis-bedikah-days" to "days-30-and-31",
                "vestos.beinonis-bedikah" to "once-in-day-onah",
                "vestos.or-zarua-vestos" to "every-vest",
                "vestos.or-zarua-before-beinonis" to "never",
                "vestos.or-zarua-carried-over" to "kept",
                "vestos.or-zarua-on-mikvah-night" to "ask-rav",
                "vestos.haflagah-counted" to "days-onset-to-onset",
                "vestos.longer-interval" to "until-passed",
                "vestos.yom-hachodesh-carried" to "kept",
                "vestos.yom-hachodesh-missing-day" to "both-and-next-30th",
                "vestos.kavua-activation" to "automatic-simple",
                "vestos.pregnancy-stops" to "at-three-months",
                "vestos.kavua-after-birth" to "exempt-24-months",
            )
        assertEquals(expected, SettingsCodec.encode(Presets.chassidish))
        // Its times are kept in the zmanim table (ADR 0042), where ZmanimTableTest pins their starting values.
        assertEquals(TimeRules(TwilightRule.MinutesAfterSunset(72), 18), Presets.chassidish.time)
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
        assertNull(SettingsCodec.change(Presets.chassidish, key, "next-night"))
        val custom = Presets.custom()
        assertNull(SettingsCodec.change(custom, key, "maybe"))
        val changed = assertNotNull(SettingsCodec.change(custom, key, "next-night"))
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, changed.separation.mikvahNightAfterRestDay)
    }

    @Test
    fun customStoresOnlyTheRulesSheEdited() {
        val rows = { settings: HalachicSettings -> SettingsCodec.rows(settings).filterValues { it != null } }
        assertEquals(mapOf(SettingsCodec.PRESET to "chassidish"), rows(Presets.chassidish))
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
        assertFailsWith<IllegalArgumentException> { SettingsCodec.decode(mapOf("preset" to "nusach-x")) }
    }
}
