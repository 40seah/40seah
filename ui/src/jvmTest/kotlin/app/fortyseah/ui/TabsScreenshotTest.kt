package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.ui.calendar.CalendarScreen
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.zmanim.ZmanimScreen
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Renders the Calendar, Zmanim and Settings tabs, a setting card and a first-run step, in English and Hebrew, to
 * ui/build/screenshots for a person to look at. Rendering them at all also checks that every text they use
 * exists and every layout measures.
 */
@OptIn(ExperimentalComposeUiApi::class)
class TabsScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val clock = TestClock(now)
    private val store = testStore(clock)
    private val platform = NoPlatform

    private fun model(): AppModel {
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
        store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z"), brooklyn)
        return AppModel(store, platform, clock).also {
            it.currentPlace = brooklyn
            it.setHomePlace(brooklyn)
        }
    }

    private fun themed(
        name: String,
        rtl: Boolean = false,
        dark: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        render(name, rtl = rtl, fontScale = fontScale) { FortySeahTheme(dark) { content() } }
    }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = model()
        val today = LocalDate(2026, 12, 11)
        themed("calendar-$suffix", rtl) {
            CalendarScreen(today, null, 0, { model.month(it, now) }, {})
        }
        themed("calendar-dates-$suffix", rtl) {
            CalendarScreen(today, today, 0, { model.month(it, now) }, {}, otherDates = true)
        }
        themed("calendar-hebrew-$suffix", rtl, dark = true) {
            CalendarScreen(today, null, 0, {
                null
            }, {}, hebrew = true, otherDates = true, hebrewMonth = { model.hebrewMonth(it, now) })
        }
        themed("calendar-large-text-$suffix", rtl, fontScale = 2f) {
            CalendarScreen(today, null, 0, { model.month(it, now) }, {}, otherDates = true)
        }
        themed("zmanim-$suffix", rtl) {
            ZmanimScreen(model.zmanim(today, brooklyn, false), now, true, false, false, {}, {}, {}, {}, {})
        }
        themed("zmanim-full-$suffix", rtl, dark = true) {
            ZmanimScreen(model.zmanim(today, brooklyn, true), now, true, true, false, {}, {}, {}, {}, {})
        }
        themed("settings-$suffix", rtl) { SettingsScreen(model, platform) }
        model.choosePreset(PresetId.CUSTOM)
        model.open(Card(CardKind.CUSTOM))
        themed("settings-custom-$suffix", rtl) { SettingCard(Card(CardKind.CUSTOM), model, platform) }
        themed("settings-rule-group-$suffix", rtl) {
            SettingCard(Card(CardKind.RULE_GROUP, group = RuleGroup.ONAH_BEINONIS), model, platform)
        }
        themed("settings-rule-$suffix", rtl) { SettingCard(Card(CardKind.RULE, "time.nightfall"), model, platform) }
        themed("settings-past-periods-$suffix", rtl) { SettingCard(Card(CardKind.PAST_PERIODS), model, platform) }
        model.setNotificationPrefs(model.notificationPrefs().copy(bedikos = true, mikvah = true, restStatus = true))
        themed("settings-notifications-$suffix", rtl) { SettingCard(Card(CardKind.NOTIFICATIONS), model, platform) }
        themed("settings-about-$suffix", rtl) { SettingCard(Card(CardKind.ABOUT), model, platform) }
        themed("setup-places-$suffix", rtl) { FirstRun(SetupStep.PLACES, model, platform) }
        themed("setup-ready-$suffix", rtl, dark = true) { FirstRun(SetupStep.READY, model, platform) }
    }

    @Test
    fun englishScreens() {
        Locale.setDefault(Locale.ENGLISH)
        shots("en", rtl = false)
    }

    @Test
    fun hebrewScreens() {
        Locale.setDefault(Locale.forLanguageTag("he"))
        shots("he", rtl = true)
    }
}
