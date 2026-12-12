package app.fortyseah.engine.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SettingsTest {
    /** A value other than the Standard Ashkenazi one for every key; a new setting must add one here. */
    private val changed =
        mapOf(
            "time.nightfall" to "minutes:50",
            "time.havdalah" to "degrees:8.5",
            "time.candle-lighting-minutes" to "40",
            "time.night-begins" to "nightfall",
            "time.yom-tov-days" to "two-days-diaspora",
            "time.use-elevation" to "true",
            "separation.minimum-days" to "4",
            "separation.minimum-days-after-restart" to "2",
            "separation.hefsek-deadline" to "sunset",
            "separation.bedikos-per-day" to "1",
            "separation.missing-entries-after-days" to "0",
            "separation.shailah-niddah-sets-vestos" to "true",
            "vestos.onah-beinonis" to "false",
            "vestos.onah-beinonis-day-31" to "false",
            "vestos.onah-beinonis-span" to "full-day",
            "vestos.haflagah" to "false",
            "vestos.haflagah-kept" to "last-interval",
            "vestos.yom-hachodesh" to "false",
            "vestos.yom-hachodesh-missing-day" to "skip",
            "vestos.or-zarua" to "false",
            "vestos.or-zarua-on-day-31" to "true",
            "vestos.veses-kavua" to "false",
            "vestos.kavua-matches" to "4",
            "vestos.kavua-uproot-misses" to "2",
            "vestos.kavua-same-onah" to "false",
            "vestos.onah-beinonis-with-kavua" to "true",
            "vestos.bein-hashmashos-sighting" to "as-classified",
            "vestos.sighting-in-seven-days-sets-vestos" to "false",
            "vestos.onah-restriction" to "relations-and-affection",
        )

    @Test
    fun everySettingHasAKeyAndATestValue() {
        assertEquals(SettingsCodec.names.drop(1).toSet(), changed.keys)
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
}
