package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class ZmanimPresetTest {
    private fun preset(authority: Authority) = ZmanimPreset.ALL.single { it.authority == authority }

    /** What [preset] has for the zmanim of the settings page, by key, as the design's table lists them. */
    private fun table(preset: ZmanimPreset): List<String?> =
        listOf(
            LuachZman.DAWN,
            LuachZman.MISHEYAKIR,
            LuachZman.LATEST_SHEMA,
            LuachZman.LATEST_SHACHARIS,
            LuachZman.LATEST_EATING_CHAMETZ,
            LuachZman.LATEST_BURNING_CHAMETZ,
            LuachZman.MINCHA_GEDOLAH,
            LuachZman.MINCHA_KETANAH,
            LuachZman.PLAG_HAMINCHA,
        ).map { preset.shitos[it]?.key } +
            listOf(CalendarTime.NIGHTFALL, CalendarTime.CANDLE_LIGHTING).map { it.stored(preset.rules) }

    @Test
    fun thePresetsAreUnchangedByThisRelease() {
        // A change here changes everyone who goes by the preset: say so in the pull request, with its source.
        val gra = "gra"
        assertEquals(
            listOf("16.1-degrees", null, gra, gra, gra, gra, gra, gra, gra, "shita:8.5-degrees", "18"),
            table(preset(Authority.GRA)),
        )
        val tanya = "baal-hatanya"
        assertEquals(
            listOf("16.9-degrees", null, tanya, tanya, tanya, tanya, tanya, tanya, tanya, "shita:6-degrees", "18"),
            table(preset(Authority.BAAL_HATANYA)),
        )
        // The library has no alos and no chametz times of Ateret Torah's.
        val ateret = "ateret-torah"
        assertEquals(
            listOf("16.1-degrees", null, ateret, ateret, gra, gra, ateret, ateret, ateret, "shita:ateret-torah", "18"),
            table(preset(Authority.ATERET_TORAH)),
        )
        assertEquals(ZmanimPreset.GRA, ZmanimPreset.ALL.first())
    }

    @Test
    fun ateretTorahsTzeisIsFortyMinutesAfterShkiahAndTwentyFiveInIsrael() {
        val clock = HalachicClock(preset(Authority.ATERET_TORAH).rules)

        fun minutesAt(place: Place) =
            with(clock.sunDay(LocalDate(2026, 12, 28), place).times) { nightfall!! - sunset!! }
        assertEquals(40.minutes, minutesAt(brooklyn))
        assertEquals(25.minutes, minutesAt(jerusalem))
    }

    /** Shabbos ends by the Baal HaTanya's 8.5 degrees also where tzeis is earlier, and after a later tzeis. */
    @Test
    fun noPresetEndsShabbosBeforeEightAndAHalfDegrees() {
        val shabbos = LocalDate(2026, 12, 26)
        val end = checkNotNull(tzeisBySun(checkNotNull(TZEIS_SHITOS.of("8.5-degrees")), shabbos, brooklyn))

        fun endBy(rules: TimeRules) = Zman.HAVDALAH.on(HalachicClock(rules).sunDay(shabbos, brooklyn).times)
        ZmanimPreset.ALL.forEach { assertEquals(end, endBy(it.rules), it.authority.key) }
        TZEIS_SHITOS.all.forEach { shita ->
            val tzeis = checkNotNull(tzeisBySun(shita, shabbos, brooklyn))
            val rules = ZmanimPreset.GRA.rules.copy(nightfall = TwilightRule.ByShita(shita))
            assertEquals(maxOf(end, tzeis), endBy(rules), shita.key)
        }
    }

    @Test
    fun aPresetInAGroupSaysOnlyWhatDiffersFromIt() {
        val group = ZmanimPreset(Authority.OHR_HACHAIM, tzeis = "72-minutes", shitos = mapOf(SHEMA to "mga-72-minutes"))
        val inside =
            ZmanimPreset(Authority.AHAVAT_SHALOM, group, shitos = mapOf(LuachZman.DAWN to "90-minutes"))
        assertEquals("90-minutes", inside.shitos[LuachZman.DAWN]?.key)
        assertEquals("mga-72-minutes", inside.shitos[SHEMA]?.key)
        assertEquals(group.rules, inside.rules)
        // What neither names is the Gra's, whose own list stays as it is.
        assertEquals("gra", inside.shitos[LuachZman.PLAG_HAMINCHA]?.key)
        assertEquals("gra", ZmanimPreset.GRA.shitos[SHEMA]?.key)
        assertNull(inside.shitos[LuachZman.MISHEYAKIR])
    }

    private companion object {
        val SHEMA = LuachZman.LATEST_SHEMA
    }
}
