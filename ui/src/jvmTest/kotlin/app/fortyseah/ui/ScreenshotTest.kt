package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.time.HebrewDate
import app.fortyseah.engine.time.HebrewMonth
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.OnahReason
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.Tone
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.today.RoundButton
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Renders every ring state of the Today screen, light and dark, with the entry screen, in English and Hebrew.
 * The images go to ui/build/screenshots (uploaded by CI) for a person to look at; the checks below read pixels
 * of the ring so a wrong color or direction fails the build without comparing whole images, which differ from
 * one machine's fonts to the next.
 */
@OptIn(ExperimentalComposeUiApi::class)
class ScreenshotTest {
    private val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
    private val out = File(System.getProperty("fortyseah.screenshots") ?: "build/screenshots").also { it.mkdirs() }
    private val savedLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(savedLocale)

    private val night = Instant.parse("2026-12-17T22:11:00Z")
    private val states: Map<String, TodayView> =
        mapOf(
            "1-permitted" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Countdown(3f / 14f),
                    listOf(StatusLine.Permitted, StatusLine.NextOnahIn(3, Onah.NIGHT, LocalDate(2026, 12, 24))),
                ),
            "2-onah" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Solid(Tone.ONAH),
                    listOf(
                        StatusLine.OnahNow(Onah.NIGHT),
                        StatusLine.OnahTimes(night, night + (14 * 3600).seconds, OnahReason.ONAH_BEINONIS),
                    ),
                ),
            "3-separated" to
                TodayView(
                    Action.HEFSEK,
                    Ring.Segments(Tone.NIDDAH, 5, 3),
                    listOf(StatusLine.Separated(3), StatusLine.EarliestHefsek(LocalDate(2026, 12, 10))),
                ),
            "4-hefsek-day" to
                TodayView(
                    Action.HEFSEK,
                    Ring.Segments(Tone.NIDDAH, 5, 5),
                    listOf(StatusLine.HefsekToday, StatusLine.HefsekBy(Instant.parse("2026-12-10T21:29:00Z"))),
                ),
            "5-seven-days" to
                TodayView(
                    Action.MIKVAH,
                    Ring.Segments(Tone.SEVEN_DAYS, 7, 3),
                    listOf(StatusLine.DayOfSeven(3), StatusLine.MikvahNight(night)),
                ),
            "6-mikvah-night" to
                TodayView(
                    Action.MIKVAH,
                    Ring.Segments(Tone.SEVEN_DAYS, 7, 7),
                    listOf(StatusLine.MikvahTonight, StatusLine.AfterNightfall(night)),
                ),
            "7-shailah" to
                TodayView(
                    Action.SHAILAH,
                    Ring.Segments(Tone.SEVEN_DAYS, 7, 2),
                    listOf(StatusLine.DayOfSeven(2), StatusLine.ShailahPending),
                ),
        )

    private fun render(
        name: String,
        width: Int = 390,
        height: Int = 844,
        rtl: Boolean = false,
        content: @Composable () -> Unit,
    ): Bitmap {
        val image: Image =
            ImageComposeScene(width * SCALE, height * SCALE, Density(SCALE.toFloat())) {
                val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides direction) { content() }
            }.use { it.render() }
        File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        return Bitmap.makeFromImage(image)
    }

    private fun today(view: TodayView) =
        TodayState(view, DayOfWeek.FRIDAY, HebrewDate(5787, HebrewMonth.TEVES, 1, isLeapYear = false), brooklyn)

    @Test
    fun everyRingStateInLightAndDark() {
        Locale.setDefault(Locale.ENGLISH)
        for ((name, view) in states) {
            for (dark in listOf(false, true)) {
                render("today-$name-${if (dark) "dark" else "light"}") {
                    FortySeahTheme(dark) {
                        TodayScreen(today(view), {}, false, {}, null, {})
                    }
                }
            }
        }
    }

    @Test
    fun hebrewTodayAndEntryLayOutRightToLeft() {
        Locale.setDefault(Locale.forLanguageTag("he"))
        render("today-he-seven-days", rtl = true) {
            FortySeahTheme(false) { TodayScreen(today(states.getValue("5-seven-days")), {}, false, {}, null, {}) }
        }
        render("entry-he", rtl = true) { FortySeahTheme(false) { Entry() } }
        Locale.setDefault(Locale.forLanguageTag("yi"))
        render("today-yi-permitted", rtl = true) {
            FortySeahTheme(true) { TodayScreen(today(states.getValue("1-permitted")), {}, false, {}, null, {}) }
        }
    }

    @Test
    fun entryScreenCountingDown() {
        Locale.setDefault(Locale.ENGLISH)
        render("entry-light") { FortySeahTheme(false) { Entry() } }
        render("entry-dark") { FortySeahTheme(true) { Entry() } }
    }

    @Composable
    private fun Entry() {
        val at = Instant.parse("2026-12-11T19:14:00Z")
        EntryScreen(
            draft = EntryDraft(EntryType.MIKVAH, at, brooklyn, AutoSave(10.seconds).advance(3.seconds)),
            now = at,
            currentPlace = brooklyn,
            recentPlaces = emptyList(),
            sunset = { _, _ -> Instant.parse("2026-12-11T21:29:00Z") },
            actions = NoActions,
        )
    }

    private object NoActions : EntryActions {
        override fun pause() {}

        override fun tick(step: Duration) {}

        override fun submit() {}

        override fun cancel() {}

        override fun pickType(type: EntryType) {}

        override fun showMore() {}

        override fun pickDate(date: LocalDate) {}

        override fun pickClock(time: LocalTime) {}

        override fun pickPlace(place: Place) {}

        override fun delete() {}
    }

    /** Ring pixels: the first segment is full color, the last is track, and right to left mirrors them. */
    @Test
    fun ringFillsInTheReadingDirection() {
        val p = Palette.LIGHT
        for (rtl in listOf(false, true)) {
            val bitmap =
                render("ring-seven-days-${if (rtl) "rtl" else "ltr"}", 280, 280, rtl) {
                    FortySeahTheme(false) {
                        RoundButton(Action.MIKVAH, "Mikvah", "Record Mikvah", Ring.Segments(Tone.SEVEN_DAYS, 7, 3), {})
                    }
                }
            val first = 360.0 / 14 // the middle of the first segment, clockwise from twelve o'clock
            val last = 360.0 - first

            fun at(deg: Double): Int {
                val signed = if (rtl) -deg else deg
                val a = (signed - 90) * PI / 180
                val r = RING_RADIUS_DP * SCALE
                val c = 140.0 * SCALE
                return bitmap.getColor((c + r * cos(a)).toInt(), (c + r * sin(a)).toInt())
            }
            assertClose(p.sevenDaysRing, at(first), "first segment, rtl=$rtl")
            assertClose(p.sevenDaysTrack, at(last), "last segment, rtl=$rtl")
        }
    }

    private fun assertClose(
        expected: Int,
        argb: Int,
        what: String,
    ) {
        val channels = listOf(16, 8, 0)
        val close = channels.all { abs((expected shr it and 0xFF) - (argb shr it and 0xFF)) <= TOLERANCE }
        assertTrue(close, "$what: expected #${expected.toString(16)}, got #${(argb and 0xFFFFFF).toString(16)}")
    }

    private companion object {
        const val SCALE = 2

        // 140 dp from the center to the edge, less 4 dp inset and half the 8 dp stroke.
        const val RING_RADIUS_DP = 132.0
        const val TOLERANCE = 12
    }
}
