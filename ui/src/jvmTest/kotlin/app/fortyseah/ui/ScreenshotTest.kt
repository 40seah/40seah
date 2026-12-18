package app.fortyseah.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.unit.Dp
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
import app.fortyseah.ui.model.status
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.offer_past_add
import app.fortyseah.ui.res.offer_past_body
import app.fortyseah.ui.res.offer_past_dismiss
import app.fortyseah.ui.res.offer_past_title
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.Sizes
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The checks read ring pixels rather than compare whole images, which differ with each machine's fonts. */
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
                    Action.MIKVAH,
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
    fun theOfferSitsUnderTheDateAndAboveTheStatusInEveryLanguage() {
        val offer =
            listOf(
                Res.string.offer_past_title,
                Res.string.offer_past_body,
                Res.string.offer_past_add,
                Res.string.offer_past_dismiss,
            )
        val state = today(states.getValue("1-permitted"))
        inEveryLanguage { tag, rtl ->
            lightAndDark("today-offer-$tag", rtl) { TodayShot(state, pastPeriodsOffer = true) }
            val texts = offer.map(::string)
            val tops =
                nodesDrawn(rtl, content = { TodayShot(state, pastPeriodsOffer = true) }) { node ->
                    textsOf(node).map { it to node.boundsInRoot }
                }.toMap()
            texts.forEach { assertTrue(it in tops, "$it on Today in $tag") }
            val others = tops.filterKeys { it !in texts }.values.sortedBy { it.top }
            val date = others.first()
            val title = tops.getValue(texts.first())
            val lowest = texts.maxOf { tops.getValue(it).bottom }
            assertTrue(date.bottom <= title.top, "the offer is under the date line in $tag")
            assertTrue(others.drop(1).all { it.top >= lowest }, "the offer is above the status in $tag")
            assertFalse(texts.first() in textsDrawn { TodayShot(state) }, "no offer unless asked for in $tag")
        }
    }

    /** Draws the day card's small button with each action's label, in each language at normal and largest text. */
    @Test
    fun theSmallButtonDrawsEachLabelInEveryLanguageAtTheLargestText() {
        inEveryLanguage { suffix, rtl ->
            for (scale in listOf(1f, 2f)) {
                themed(
                    "round-button-small-$suffix-x${scale.toInt()}",
                    rtl,
                    width = 360,
                    height = 90,
                    fontScale = scale,
                ) {
                    Row {
                        for (action in Action.entries) {
                            val label = typeName(action.type)
                            RoundButton(action, label, null, {}, diameter = Sizes.SmallRoundButton)
                        }
                    }
                }
            }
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
                    RoundButton(Action.MIKVAH, "Mikvah", Ring.Segments(Tone.SEVEN_DAYS, 7, 3), {})
                }
            val bitmap = Bitmap.makeFromImage(image)
            val first = 360.0 / 14 // the middle of the first segment, clockwise from twelve o'clock
            val last = 360.0 - first
            val at = { deg: Double -> bitmap.around(RING_RADIUS, if (rtl) -deg else deg) }
            assertClose(p.status.sevenDaysRing, at(first), "first segment, rtl=$rtl")
            assertClose(p.status.sevenDaysTrack, at(last), "last segment, rtl=$rtl")
        }
    }

    /** Every action's outline stays inside the ring: just past the face's circle, nothing opaque is drawn. */
    @Test
    fun everyOutlineFitsInsideTheRing() {
        val size = Sizes.RoundButton.value.toInt()
        for (action in Action.entries) {
            val image =
                themed("round-button-${action.name.lowercase()}", width = size, height = size) {
                    RoundButton(action, action.name, Ring.Segments(Tone.NIDDAH, 5, 0), {})
                }
            val bitmap = Bitmap.makeFromImage(image)
            val solid = (0 until 360 step 5).filter { bitmap.around(PAST_FACE, it.toDouble()) ushr 24 > SEE_THROUGH }
            assertTrue(solid.isEmpty(), "$action draws past its face at $solid degrees")
        }
    }

    /** The pixel [radius] from the button's center, [deg] degrees clockwise from twelve o'clock. */
    private fun Bitmap.around(
        radius: Dp,
        deg: Double,
    ): Int {
        val a = (deg - 90) * PI / 180
        val r = radius.value * SCALE
        val c = Sizes.RoundButton.value / 2.0 * SCALE
        return getColor((c + r * cos(a)).toInt(), (c + r * sin(a)).toInt())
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

        /** Just past the face's circle (0.39 of the button, 220 of 280), well short of the ring. */
        val PAST_FACE = Sizes.RoundButton * 0.4f

        /** Above this alpha a pixel is the face itself, not its soft shadow. */
        const val SEE_THROUGH = 200

        const val TOLERANCE = 12
    }
}
