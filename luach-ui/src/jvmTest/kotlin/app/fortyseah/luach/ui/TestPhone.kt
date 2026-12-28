package app.fortyseah.luach.ui

import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.drawingApp
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import app.fortyseah.testing.freshStore
import kotlinx.datetime.TimeZone

/** A phone with [appVersion] of the app on it, whose language can be chosen; it cannot be asked for its place. */
internal class TestPhone(
    override var appVersion: String = "0.1.1",
) : LuachPhone {
    override var locationAllowed = false
    override var timeZone: TimeZone? = null
    override val canChooseLanguage get() = true
}

/** The app on one phone, whose clock reads [now] in Brooklyn; [open] starts it, and again after it was closed. */
internal class TestApp(
    now: String = "2026-12-28T11:20",
    val phone: TestPhone = TestPhone(),
) {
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

/** The app for [model] on screen in [window] while [act] works it. */
internal fun <T> onScreen(
    model: LuachModel,
    window: TestWindow = TestWindow.PHONE,
    act: AppScene.() -> T,
): T =
    drawingApp(window = window, content = { LuachApp(model) }) {
        render()
        act()
    }
