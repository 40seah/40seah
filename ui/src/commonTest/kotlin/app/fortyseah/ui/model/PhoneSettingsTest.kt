package app.fortyseah.ui.model

import app.fortyseah.data.SettingsRepository
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ZmanimTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhoneSettingsTest {
    private val keys = (Flag.entries + PhoneValue.entries).map { it.key }

    /** A key that changes loses what she chose: add new ones here, and never change one. */
    @Test
    fun theReleasedKeysStayAsTheyAre() {
        val released =
            (
                "app-lock calendar-hebrew calendar-other-dates calendar-strip-hinted zmanim-strip-hinted " +
                    "terms-hinted zmanim-all-times past-periods-offer location-asked notifications-asked " +
                    "reminders-came never-sleeping setup-done asked last-opened notifications whats-new-seen " +
                    "to-confirm stayed-in-zone home-place last-place auto-save-seconds calendar-holidays place-lookup"
            ).split(' ')
        assertEquals(released, keys)
    }

    /** All settings are rows of one table, so a key that two of them had would mix them up. */
    @Test
    fun noKeyIsAnotherSettingsToo() {
        val others =
            SettingsCodec.names + SettingsRepository.BEDIKOS + CalendarTime.entries.map { it.key } +
                LuachZman.entries.map(ZmanimTable::key)
        assertEquals(emptySet(), keys.intersect(others.toSet()))
        assertEquals(keys.distinct(), keys)
        val prefixes = listOf(SettingsRepository.KAVUA_PREFIX, SettingsRepository.RAV_PREFIX)
        assertTrue(keys.none { key -> prefixes.any(key::startsWith) })
    }
}
