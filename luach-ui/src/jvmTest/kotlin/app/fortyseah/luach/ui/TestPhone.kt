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

    /** The app past its first run, going by [place]. */
    fun openAt(place: Place = brooklyn) =
        open().apply {
            pickPlace(place)
            endSetup()
        }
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
