package app.fortyseah.ui.model

import app.fortyseah.calendar.ui.model.CalendarViewSetting
import app.fortyseah.data.SettingsRepository
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.place.PlaceSetting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The key of everything 40seah keeps on the phone. */
internal val PHONE_KEYS =
    listOf(Flag.entries, PhoneValue.entries, CalendarViewSetting.entries, PlaceSetting.entries)
        .flatMap { settings -> settings.map { it.key } }

class PhoneSettingsTest {
    /** A key that changes loses what she chose: add new ones here, and never change one. */
    @Test
    fun theReleasedKeysStayAsTheyAre() {
        val released =
            (
                "app-lock calendar-strip-hinted zmanim-strip-hinted " +
                    "terms-hinted zmanim-all-times past-periods-offer notifications-asked reminders-came " +
                    "never-sleeping setup-done asked last-opened old-shailahs-before notifications " +
                    "whats-new-seen to-confirm auto-save-seconds entry-days calendar-hebrew " +
                    "calendar-other-dates calendar-holidays location-asked stayed-in-zone home-place last-place place-lookup"
            ).split(' ')
        assertEquals(released, PHONE_KEYS)
    }

    /** All settings are rows of one table, so a key that two of them had would mix them up. */
    @Test
    fun noKeyIsAnotherSettingsToo() {
        val others =
            SettingsCodec.names + SettingsRepository.BEDIKOS + CalendarTime.entries.map { it.key } +
                LuachZman.entries.map(ZmanimTable::key)
        assertEquals(emptySet(), PHONE_KEYS.intersect(others.toSet()))
        assertEquals(PHONE_KEYS.distinct(), PHONE_KEYS)
        val prefixes = listOf(SettingsRepository.KAVUA_PREFIX, SettingsRepository.RAV_PREFIX)
        assertTrue(PHONE_KEYS.none { key -> prefixes.any(key::startsWith) })
    }
}
