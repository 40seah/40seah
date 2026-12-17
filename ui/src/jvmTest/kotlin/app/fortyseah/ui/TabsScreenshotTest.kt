package app.fortyseah.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.ui.calendar.CalendarScreen
import app.fortyseah.ui.parts.DateDialog
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.testing_notice_title
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.zmanim.ZmanimScreen
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Drawing the tabs also checks every text they use exists and every layout measures. */
@OptIn(ExperimentalComposeUiApi::class)
class TabsScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val clock = TestClock(now)
    private val store = freshStore(clock)
    private val platform = NoPlatform

    private fun model(): AppModel {
        store.add(sampleCycle())
        return AppModel(store, platform, clock).also {
            it.currentPlace = brooklyn
            it.setHomePlace(brooklyn)
        }
    }

    /** Where a pull-down's handle sits, near the top of the page, mid-width (360 dp and up). */
    private val handle = DpOffset(180.dp, 20.dp)

    private data class ZmanimShot(
        val name: String,
        val day: Int,
        val full: Boolean,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val tap: DpOffset? = null,
    )

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = model()
        val today = LocalDate(2026, 12, 11)
        val civil = { offset: Int -> model.month(offset, hebrew = false, now) }
        themed("calendar-$suffix", rtl) {
            CalendarScreen(today, null, 0, civil, {})
        }
        themed("calendar-dates-$suffix", rtl) {
            CalendarScreen(today, today, 0, civil, {}, otherDates = true)
        }
        themed("calendar-hebrew-$suffix", rtl, dark = true) {
            CalendarScreen(
                today,
                null,
                0,
                { model.month(it, hebrew = true, now) },
                {},
                hebrew = true,
                otherDates = true,
            )
        }
        themed("calendar-large-text-$suffix", rtl, fontScale = 2f) {
            CalendarScreen(today, null, 0, civil, {}, otherDates = true)
        }
        // Today's page, one three days on (with the Today chip), and the pull-down open at the largest text with All
        // times on and Another city off, in both themes.
        listOf(
            ZmanimShot("zmanim", 0, full = false),
            ZmanimShot("zmanim-full", 3, full = true, dark = true),
            ZmanimShot("zmanim-strip-large-text", 0, full = true, fontScale = 2f, tap = handle),
            ZmanimShot("zmanim-strip-large-text-dark", 0, full = true, dark = true, fontScale = 2f, tap = handle),
        ).forEach { shot ->
            themed("${shot.name}-$suffix", rtl, dark = shot.dark, fontScale = shot.fontScale, tap = shot.tap) {
                ZmanimScreen(
                    brooklyn,
                    today.plusDays(shot.day),
                    0,
                    { model.zmanim(it, brooklyn, shot.full) },
                    now,
                    shot.full,
                    false,
                    {},
                    {},
                    {},
                    {},
                    {},
                )
            }
        }
        themed("date-picker-$suffix", rtl) { DateDialog(today) {} }
        themed("settings-$suffix", rtl) { SettingsScreen(model, platform) }
        themed("settings-large-text-$suffix", rtl, fontScale = 1.5f) { SettingsScreen(model, platform) }
        themed("settings-minhag-$suffix", rtl) { SettingCard(Card(CardKind.MINHAG), model, platform) }
        themed("settings-minhag-dark-$suffix", rtl, dark = true) { SettingCard(Card(CardKind.MINHAG), model, platform) }
        val title = composed<String> { keep -> keep(stringResource(Res.string.testing_notice_title)) }
        assertTrue(title in textsDrawn { SettingCard(Card(CardKind.MINHAG), model, platform) }, "notice on Minhag card")
        model.choosePreset(PresetId.CUSTOM)
        model.open(Card(CardKind.CUSTOM))
        themed("settings-custom-$suffix", rtl) { SettingCard(Card(CardKind.CUSTOM), model, platform) }
        themed("settings-rule-$suffix", rtl) {
            SettingCard(Card(CardKind.RULE, "separation.mikvah-night-after-rest-day"), model, platform)
        }
        themed("settings-zmanim-$suffix", rtl) { SettingCard(Card(CardKind.ZMANIM), model, platform) }
        listOf(CalendarTime.NIGHTFALL.key, ZmanimTable.key(LuachZman.DAWN)).forEach { key ->
            themed(
                "settings-${key.replace('.', '-')}-$suffix",
                rtl,
            ) { SettingCard(Card(CardKind.ZMAN, key), model, platform) }
        }
        themed("settings-source-$suffix", rtl) {
            SettingCard(Card(CardKind.SOURCE, source = Source.MISSING_30TH), model, platform)
        }
        themed("settings-past-periods-$suffix", rtl) { SettingCard(Card(CardKind.PAST_PERIODS), model, platform) }
        model.setNotificationPrefs(model.notificationPrefs().copy(off = emptySet()))
        themed("settings-notifications-$suffix", rtl) { SettingCard(Card(CardKind.NOTIFICATIONS), model, platform) }
        themed("settings-about-$suffix", rtl) { SettingCard(Card(CardKind.ABOUT), model, platform) }
    }

    @Test
    fun theTestingNoticeDrawsNothingOnceARavHasReviewedThePresets() {
        assertEquals(emptyList(), textsDrawn { TestingNotice(reviewed = true) })
    }

    @Test
    fun englishScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewScreens() = inLanguage("he", ::shots)

    @Test
    fun yiddishScreens() = inLanguage("yi", ::shots)
}
