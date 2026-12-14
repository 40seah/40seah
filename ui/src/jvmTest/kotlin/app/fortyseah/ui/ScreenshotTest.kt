package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.time.Onah
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.OnahReason
import app.fortyseah.ui.model.Palette
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.Tone
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.today.RoundButton
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Renders every ring state of the Today screen, light and dark, with the entry screen, in English and Hebrew.
 * The images go to ui/build/screenshots (uploaded by CI) for a person to look at; the checks below read pixels
 * of the ring so a wrong color or direction fails the build without comparing whole images, which differ from
 * one machine's fonts to the next.
 */
@OptIn(ExperimentalComposeUiApi::class)
class ScreenshotTest : ScreenshotTests() {
    private val night = Instant.parse("2026-12-17T22:11:00Z")
    private val states: Map<String, TodayView> =
        mapOf(
            "1-permitted" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Countdown(3f / 14f),
                    listOf(StatusLine.NextOnah(Onah.NIGHT, LocalDate(2026, 12, 24))),
                    permittedDays = 3,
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

    private fun today(view: TodayView) =
        TodayState(
            view,
            DayOfWeek.FRIDAY,
            HebrewLocalDate(5787, HebrewMonth.TEVES, 1),
            brooklyn,
        )

    @Test
    fun everyRingStateInLightAndDark() {
        for ((name, view) in states) lightAndDark("today-$name") { TodayShot(today(view)) }
    }

    @Test
    fun hebrewTodayAndEntryLayOutRightToLeft() {
        inLanguage("he") { tag, rtl ->
            themed("today-$tag-seven-days", rtl) { TodayShot(today(states.getValue("5-seven-days"))) }
            themed("entry-$tag", rtl) { Entry() }
        }
        inLanguage("yi") { tag, rtl ->
            themed("today-$tag-permitted", rtl, dark = true) { TodayShot(today(states.getValue("1-permitted"))) }
        }
    }

    @Test
    fun entryScreenCountingDown() {
        lightAndDark("entry") { Entry() }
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
            entryDay = { _, _, _ -> LocalDate(2026, 12, 11) },
            actions = NoEntryActions,
            countdown = NoCountdownActions,
        )
    }

    /** Ring pixels: the first segment is full color, the last is track, and right to left mirrors them. */
    @Test
    fun ringFillsInTheReadingDirection() {
        val p = Palette.LIGHT
        for (rtl in listOf(false, true)) {
            val size = Sizes.RoundButton.value.toInt()
            val image =
                themed("ring-seven-days-${if (rtl) "rtl" else "ltr"}", rtl, width = size, height = size) {
                    RoundButton(Action.MIKVAH, "Mikvah", "Record Mikvah", Ring.Segments(Tone.SEVEN_DAYS, 7, 3), {})
                }
            val bitmap = Bitmap.makeFromImage(image)
            val first = 360.0 / 14 // the middle of the first segment, clockwise from twelve o'clock
            val last = 360.0 - first

            fun at(deg: Double): Int {
                val signed = if (rtl) -deg else deg
                val a = (signed - 90) * PI / 180
                val r = RING_RADIUS.value * SCALE
                val c = size / 2.0 * SCALE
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
        /** From the button's center to the middle of its ring. */
        val RING_RADIUS = Sizes.RoundButton / 2 - Sizes.RingInset - Sizes.RingWidth / 2

        const val TOLERANCE = 12
    }
}
