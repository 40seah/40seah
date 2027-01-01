package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.SemanticsActions
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.tour.TourCompass
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.CLOCK_TIME
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.drawingApp
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.startingALine
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import app.fortyseah.testing.emptyStore
import app.fortyseah.testing.freshDriver
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.allShitos
import app.fortyseah.zmanim.ui.place.BundledPlaces
import app.fortyseah.zmanim.ui.res.zmanim_from_height
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals
import kotlin.time.Duration
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** A phone that can find him, once he allows it, and whose language can be chosen. */
internal class TestPhone : LuachPhone {
    override var appVersion = "0.1.1"
    override var canChooseLanguage = true
    override val canRequestLocation get() = true
    override var locationAllowed = false
    override var timeZone: TimeZone? = null
    override var reduceMotion = false

    /** What he shared last. */
    var shared: String? = null
    override val share = { text: String -> shared = text }

    /** What the phone does once asked where he is. */
    var onRequest = {}

    override fun requestLocation() = onRequest()

    override var notificationsAllowed = true
    override var exactAlarmsAllowed = true

    /** How often the phone was asked to let notifications show, and opened the page of exact alarms. */
    var notificationRequests = 0
    var exactAlarmRequests = 0

    override fun requestNotifications() {
        notificationRequests++
    }

    override fun openExactAlarmSetting() {
        exactAlarmRequests++
    }

    override var compass: PhoneCompass? = null
    override var memoryDriver: (() -> SqlDriver)? = ::freshDriver
    override var widgetPictures = emptyList<@Composable () -> Painter>()
}

/** Whether anyone reads this compass. */
internal val TourCompass.isRead get() = headings(brooklyn).subscriptionCount.value > 0

/** The app on one phone, whose clock reads [now] in Brooklyn; [open] starts it, and again after it was closed. */
internal class TestApp(
    now: String = "2026-12-28T11:20",
) {
    val phone = TestPhone()
    val clock = TestClock(brooklyn.at(now))
    private val store = emptyStore(clock)

    fun open(onSaved: () -> Unit = {}) = LuachModel(store, clock, onSaved).also { it.phone = phone }

    /** The app past its first run, going by [place] and, if given, [by] an authority's preset. */
    fun openAt(
        place: Place = brooklyn,
        by: Authority? = null,
    ) = open().apply {
        pickPlace(place)
        by?.let { shitos.pick(ZmanimPreset.of(it.key)) }
        endQuestions()
        endTour()
    }

    /** He leaves the app, and comes back to [model] after having been [away] so long. */
    fun comesBack(
        model: LuachModel,
        away: Duration,
    ) {
        model.leaveApp()
        clock.advance(away)
        model.returnToApp()
    }
}

/** A day whose three perakim have as long a name as they ever do: the end of one part and the start of another. */
internal const val LONG_LEARNING = "2027-05-26T08:10"

/** Goes by the Magen Avraham for Shema and for eating chametz, which are over while the Gra's are still open. */
internal fun LuachModel.goesByMagenAvraham() =
    listOf(LuachZman.LATEST_SHEMA, LuachZman.LATEST_EATING_CHAMETZ).forEach { goBy("mga-72-minutes", it) }

/** Goes by the [shita] of this key in [zman]; null turns it off. */
internal fun LuachModel.goBy(
    shita: String?,
    zman: DayZman = Zman.NIGHTFALL,
) {
    shitos.choose(checkNotNull(shitos.choice(zman)), shita?.let { of -> zman.allShitos.first { it.key == of } })
}

/** Goes by [place], and by its height. */
internal fun LuachModel.goByHeightOf(place: Place) {
    pickPlace(place)
    runBlocking { learnHeight(place) }
    shitos.byHeight = true
}

/** Read once a process, off the screen's thread; from there on a page reads a height from it by itself. */
internal fun readTheCityList() = runBlocking { BundledPlaces.service() }

/** The two that netz and shkiah can go by in Tzfat, as he reads them. */
internal val bySeaLevel: String get() = string(ZmanimRes.string.zmanim_sea_level)
internal val byHeightOfTzfat: String get() = string(ZmanimRes.string.zmanim_from_height, "779")

/** No page is open over Today. */
internal fun LuachModel.assertNoPageOpen(message: String? = null) =
    assertEquals<LuachPage>(LuachPage.Home(LuachTab.TODAY), pages.pages.last(), message)

/** The app for [model] on screen while [act] works it, its delays on [waits]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> onScreen(
    model: LuachModel,
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    act: AppScene.() -> T,
): T =
    drawingApp(waits = waits, content = { LuachApp(model) }) {
        render()
        act()
    }

/** As [onScreen], with the sheet of [zman] on [date] open, today's if none is given. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> onSheet(
    model: LuachModel,
    zman: DayZman,
    date: LocalDate = brooklyn.dateOf(model.now()),
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    act: AppScene.() -> T,
): T = onScreen(model.apply { openZman = zman to date }, waits, act)

/** As [onScreen], with the page of [zman] open, as Settings opens it. */
internal fun onPageOf(
    model: LuachModel,
    zman: DayZman,
    act: AppScene.() -> Unit,
) = onScreen(model.apply { pages.push(zman.setting!!) }, act = act)

/** Tests that draw this app. */
abstract class LuachScreenshots : ScreenshotTests(::luachPalette) {
    /** The app for [model], light and dark, as it is once whatever opens in it has come up, with nothing moving. */
    internal fun app(
        name: String,
        rtl: Boolean,
        model: LuachModel,
        height: Int = TestWindow.PHONE.height,
    ) {
        (model.phone as TestPhone).reduceMotion = true
        lightAndDark(name, rtl, height = height, frames = SETTLING_FRAMES) {
            LuachApp(model, dark = LocalPalette.current == luachPalette(dark = true))
        }
    }

    /** The sheet that came up on [scene], raised whole from [time] on; hands back the time once it is. */
    protected fun risen(
        scene: ImageComposeScene,
        time: Long,
    ): Long {
        // Only a sheet's handle can also send it away. A short sheet is whole as it is.
        val handle = scene.nodesThatCan(SemanticsActions.Dismiss).single()
        if (SemanticsActions.Expand in handle.config) handle.perform(SemanticsActions.Expand)
        return scene.settle(time)
    }

    /** Fails on a time that is not at the end of its row, beside its name, on the drawing called [name]. */
    protected fun timesAtTheEnd(
        name: String,
        scene: ImageComposeScene,
    ) = assertEquals(emptyList(), scene.startingALine { TIME_ALONE.matches(it) }, "times under their names in $name")

    protected companion object {
        /** A text that is a time and nothing else, as in a row's value. */
        private val TIME_ALONE = Regex(CLOCK_TIME.pattern + """\D{0,8}""")

        /** Tall enough, in dp, for all the tiles, and for the card of a day with every zman. */
        const val WHOLE_PAGE = 1400
    }
}

/**
 * [page] of [model] in this app's colors and with its names of the zmanim, as [LuachApp] draws it, nothing moving unless
 * it [moves]. Not in `AppTheme`, whose clock is the phone's: a sweep has Hebrew on the 24 hour clock.
 */
internal fun named(
    model: LuachModel,
    moves: Boolean = false,
    page: @Composable (LuachModel) -> Unit,
): @Composable () -> Unit =
    {
        FortySeahTheme(dark = false, ::luachPalette) {
            CompositionLocalProvider(LocalReduceMotion provides !moves) { OwnZmanNames { page(model) } }
        }
    }

/** What [page] shows at [place], for [named]. */
internal fun showing(
    page: LuachPage,
    place: Place = brooklyn,
): @Composable (LuachModel) -> Unit = { PageOf(page, it, place, it.now()) }
