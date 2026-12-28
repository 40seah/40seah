package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.drawingApp
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import app.fortyseah.testing.freshStore
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.library
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext

/** A phone that can find him, once he allows it, and whose language can be chosen. */
internal class TestPhone : LuachPhone {
    override var appVersion = "0.1.1"
    override var canChooseLanguage = true
    override val canRequestLocation get() = true
    override var locationAllowed = false
    override var timeZone: TimeZone? = null

    /** What he shared last. */
    var shared: String? = null
    override val share = { text: String -> shared = text }

    /** What the phone does once asked where he is. */
    var onRequest = {}

    override fun requestLocation() = onRequest()
}

/** The app on one phone, whose clock reads [now] in Brooklyn; [open] starts it, and again after it was closed. */
internal class TestApp(
    now: String = "2026-12-28T11:20",
) {
    val phone = TestPhone()
    val clock = TestClock(brooklyn.at(now))
    private val store = freshStore(clock)

    fun open() = LuachModel(store, clock).also { it.phone = phone }

    /** The app past its first run, going by [place] and, if given, [by] an authority's preset. */
    fun openAt(
        place: Place = brooklyn,
        by: Authority? = null,
    ) = open().apply {
        pickPlace(place)
        by?.let { shitos.pick(ZmanimPreset.of(it.key)) }
        endSetup()
    }
}

/** On a Shabbos in Brooklyn after the Baal HaTanya's tzeis, before Shabbos is out. */
internal const val EARLY_TZEIS = "2027-01-02T17:15"

/** Goes by the Magen Avraham for Shema and for eating chametz, which are over while the Gra's are still open. */
internal fun LuachModel.goesByMagenAvraham() =
    listOf(LuachZman.LATEST_SHEMA, LuachZman.LATEST_EATING_CHAMETZ).forEach {
        shitos.choose(shitos.choice(ZmanimTable.key(it)), it.library.of("mga-72-minutes"))
    }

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

/** [page] of [model] in this app's colors and with its names of the zmanim, as [LuachApp] draws it. */
internal fun named(
    model: LuachModel,
    page: @Composable (LuachModel) -> Unit,
): @Composable () -> Unit = { FortySeahTheme(dark = false, ::luachPalette) { OwnZmanNames { page(model) } } }
