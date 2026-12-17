package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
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
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_later
import app.fortyseah.ui.res.testing_notice_body
import app.fortyseah.ui.res.testing_notice_title
import app.fortyseah.ui.res.welcome_line
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.theme.breaksInsideAWord
import app.fortyseah.ui.zmanim.ZmanimScreen
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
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

    /** The font size, as the phone's setting, at which no word on Welcome may break. */
    private val largeFont = 1.5f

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
        val title = string(Res.string.testing_notice_title)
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
        firstRunShots(suffix, rtl)
    }

    /** Welcome, at a large font too, then Language and Home, on a phone that has not been set up. */
    private fun firstRunShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = AppModel(freshStore(clock), platform, clock)
        val welcome = @Composable { FirstRun(SetupStep.WELCOME, model, platform) }
        lightAndDark("setup-welcome-$suffix", rtl, content = welcome)
        themed("setup-welcome-$suffix-large", rtl, fontScale = largeFont, content = welcome)
        val shown = textsDrawn(welcome)
        listOf(Res.string.welcome_line, Res.string.welcome_start, Res.string.testing_notice_title).forEach {
            assertTrue(string(it) in shown, "${string(it)} on Welcome")
        }
        // Each text Welcome lays out at the large font, with whether a line of it breaks inside a word.
        val wrapped =
            nodesDrawn(rtl, largeFont, welcome) { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                val _ =
                    node.config
                        .getOrNull(SemanticsActions.GetTextLayoutResult)
                        ?.action
                        ?.invoke(layouts)
                layouts.map { it.layoutInput.text.text to breaksInsideAWord(it) }
            }
        assertTrue(wrapped.any { (text, _) -> text == string(Res.string.testing_notice_body) }, "the notice laid out")
        assertEquals(emptyList(), wrapped.filter { (_, broken) -> broken }.map { (text, _) -> text })
        // Past Welcome, so Language and Home show their Back as they do on a phone.
        model.nextStep()
        themed("setup-language-$suffix", rtl) { FirstRun(SetupStep.LANGUAGE, model, platform) }
        val home = @Composable { FirstRun(SetupStep.HOME, model, platform) }
        themed("setup-home-$suffix", rtl, content = home)
        themed("setup-home-keyboard-$suffix", rtl) { WithKeyboard(home) }
        assertTrue(string(Res.string.setup_later) in textsDrawn(home), "Later on Home")
    }

    @Test
    fun whileTheKeyboardIsOpenTheButtonsScrollAfterTheContent() {
        val model = AppModel(freshStore(clock), platform, clock)
        val proceed = string(Res.string.setup_continue)
        val home = @Composable { FirstRun(SetupStep.HOME, model, platform) }

        fun scrolls(content: @Composable () -> Unit) =
            nodesDrawn(content = content) { node ->
                if (proceed in textsOf(node)) listOf(node.scrolls()) else emptyList()
            }
        assertEquals(listOf(false), scrolls(home), "pinned at the foot")
        assertEquals(listOf(true), scrolls { WithKeyboard(home) }, "scrolling after the content")
    }

    @Test
    fun theTestingNoticeDrawsNothingOnceARavHasReviewedThePresets() {
        assertEquals(emptyList(), textsDrawn { TestingNotice(reviewed = true) })
    }

    private fun string(key: StringResource): String = composed { keep -> keep(stringResource(key)) }

    private fun SemanticsNode.scrolls() =
        generateSequence(this) { it.parent }.any { SemanticsProperties.VerticalScrollAxisRange in it.config }

    /**
     * [content] with a phone's keyboard open over the foot of the page. The desktop scene has no keyboard, and
     * Compose sets its insets only through this internal local.
     */
    @OptIn(InternalComposeUiApi::class)
    @Composable
    private fun WithKeyboard(content: @Composable () -> Unit) {
        val keys = PlatformInsets(bottom = with(LocalDensity.current) { 300.dp.roundToPx() })
        CompositionLocalProvider(
            LocalPlatformWindowInsets provides
                object : PlatformWindowInsets {
                    override val ime = keys
                },
            content = content,
        )
    }

    @Test
    fun englishScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewScreens() = inLanguage("he", ::shots)

    @Test
    fun yiddishScreens() = inLanguage("yi", ::shots)
}
