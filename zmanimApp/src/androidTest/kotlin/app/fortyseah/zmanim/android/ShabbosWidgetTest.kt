package app.fortyseah.zmanim.android

import android.content.Context
import android.util.SizeF
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.drawable.toBitmap
import app.fortyseah.luach.ui.widget.RestFace
import app.fortyseah.luach.ui.widget.skyPicture
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.android.widget.Drawing
import app.fortyseah.zmanim.android.widget.ShabbosWidget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The widget of Shabbos and Yom Tov, as a home screen draws it. */
class ShabbosWidgetTest : WidgetPhoneTest("ShabbosWidget", ShabbosWidget(), "2x2", "4x1", "4x2", SMALLEST) {
    override val textIds = listOf(R.string.widget_shabbos, R.string.widget_shabbos_about)
    override val textsIn =
        mapOf(
            "en" to listOf("Shabbos and Yom Tov", "The parsha, candle lighting, and when it ends"),
            "he" to listOf("שבת ויום טוב", "הפרשה, הדלקת הנרות וזמן היציאה"),
            "yi" to listOf("שבת און יום טוב", "די פרשה, ליכט צינדן, און ווען עס ענדיגט זיך"),
        )

    override val firstText = R.id.widget_title

    private val Told.face: RestFace get() = checkNotNull(faces).rest

    private fun View.has(id: Int) = all.any { it.id == id }

    /** Also with the longest names there are, with days beside the times, once the candles are over, and with no times. */
    override fun moments(
        isRtl: Boolean,
        context: Context,
    ): List<Told> =
        super.moments(isRtl, context) +
            listOf(ACHAREI_KEDOSHIM, CHOL_HAMOED_SUKKOS, YOM_TOV, SHABBOS).map { told(it, isRtl, context = context) } +
            told(SHAVUOS, isRtl, place = london, context = context) +
            told("2026-06-19T12:00", isRtl, place = tromso, context = context)

    /** Also the candles before the end, and a picture before its text. */
    override fun assertRunsFromTheStart(
        room: View,
        isRtl: Boolean,
        at: String,
    ) {
        if (room.has(firstText)) super.assertRunsFromTheStart(room, isRtl, at)
        val (candles, ends) =
            listOf(R.id.widget_candles, R.id.widget_ends).map { room.findViewById<ViewGroup>(it).getChildAt(0) }
        if (candles.has(R.id.widget_icon)) {
            val icon = candles.findViewById<View>(R.id.widget_icon)
            assertEquals(isRtl, icon.left > candles.width / 2, at)
        }
        val (from, to) = listOf(candles, ends).map { it.leftIn(room) }
        if (from != to) assertEquals(isRtl, from > to, at)
    }

    @Test
    fun itHasTheParshaTheCandlesAndTheEnd() =
        inEveryLanguage { language ->
            for (now in listOf(MORNING, FRIDAY_NIGHT, YOM_TOV, YOM_TOV_NEXT_TO_SHABBOS, CHOL_HAMOED_SUKKOS)) {
                val told = told(now)
                val face = told.face
                val times = listOf(face.candles, face.ends).map { it.line }.flatMap { listOf(it.name, it.time) }
                for ((cells, sizes) in rooms) {
                    for (size in sizes) {
                        val expected = if (cells == SMALLEST) times else listOf(face.title) + times
                        val at = "$now, $cells, $size in $language"
                        // The day of a time is before it, or after the name over it.
                        assertEquals(oneLine(expected), oneLine(told.shown(size).said), at)
                    }
                }
            }
        }

    /** The place of candle lighting, lit or not, and that of the end. */
    private fun View.holders(): List<ViewGroup> =
        listOf(R.id.widget_candles, R.id.widget_candles_passed, R.id.widget_ends)
            .map { findViewById<ViewGroup>(it) }
            .filter { it.childCount > 0 }

    @Test
    fun theTwoTimesAreOfOneSizeAndLevelBesideEachOther() {
        val lines = mutableSetOf<List<Int>>()
        inEveryLanguage { language ->
            atEveryTextSize { scale, scaled ->
                for (told in moments(isRtl = language != "en", scaled).filter { it.faces != null }) {
                    for (size in sizes) {
                        val at = "${told.face.ends.line.time} in $size in $language at $scale"
                        val holders = told.shown(size, scaled).holders()
                        val times = holders.map { it.findViewById<TextView>(R.id.widget_time) }
                        assertEquals(1, times.map { it.textSize }.distinct().size, at)
                        if (size.width < Drawing.NARROW) continue
                        lines += holders.map { it.findViewById<TextView>(R.id.widget_name).lineCount }
                        val tops = holders.zip(times) { holder, time -> holder.paddingTop + time.paddingTop }
                        assertEquals(1, tops.distinct().size, at)
                    }
                }
            }
        }
        assertTrue(lines.any { it.distinct().size > 1 }, "no name takes more lines than the one beside it: $lines")
    }

    @Test
    fun theDayOfATimeIsNeverTooSmallToRead() =
        inEveryLanguage { language ->
            atEveryTextSize { scale, scaled ->
                val least = scaled.resources.getDimensionPixelSize(R.dimen.widget_text_least)
                for ((now, place) in listOf(YOM_TOV to brooklyn, SHAVUOS to london)) {
                    val told = told(now, isRtl = language != "en", place = place, context = scaled)
                    val days = listOf(told.face.candles, told.face.ends).map { checkNotNull(it.day) }
                    for (size in sizes + NARROWEST) {
                        for ((day, holder) in days.zip(told.shown(size, scaled).holders())) {
                            val read = holder.sizeOf(day)
                            assertTrue(read >= least, "$day in $size in $language at $scale: $read under $least")
                        }
                    }
                }
            }
        }

    /** The size of the smallest letter of [day], which one text of this has. */
    private fun View.sizeOf(day: String): Float {
        val text = texts.single { day in it.plain }
        val from = text.plain.indexOf(day)
        return day.indices.minOf { text.sizeAt(from + it) }
    }

    @Test
    fun theTitleGivesWayBeforeTheDayOfATimeDoes() =
        inEveryLanguage { language ->
            atEveryTextSize { scale, scaled ->
                val told = told(YOM_TOV, isRtl = language != "en", context = scaled)
                for (size in listOf(NARROWEST, THREE_CELLS_ON_ITS_SIDE)) {
                    val shown = told.shown(size, scaled)
                    val at = "$size in $language at $scale"
                    if (language == "yi" && scale == 1f) assertFalse(shown.has(R.id.widget_title), at)
                    assertEquals(emptyList(), shown.cuts(), at)
                }
            }
        }

    private val TextView.plain: String get() = "$text".replace('\u00A0', ' ')

    @Test
    fun thePicturesAreThereWhereTheyHaveRoom() {
        val without = listOf(SizeF(130f, 102f), SizeF(130f, 220f), SizeF(269f, 51f))
        for (size in sizes) {
            val pictures = told(MORNING).shown(size).all.count { it.id == R.id.widget_icon }
            assertEquals(if (size in without) 0 else 2, pictures, "$size")
        }
    }

    @Test
    fun onShabbosItselfTheCandlesAreFaded() {
        for (now in listOf(MORNING, FRIDAY_NIGHT, SHABBOS)) {
            val told = told(now)
            val isOver = now != MORNING
            assertEquals(isOver, told.face.candlesAreOver)
            for (size in sizes) {
                val shown = told.shown(size)
                val faded = shown.texts.filter { text -> text.upTo(shown).any { it.alpha < 1f } }.map { "${it.text}" }
                val candles =
                    told.face.candles.line
                        .run { listOf(name, time) }
                assertEquals(if (isOver) candles else emptyList(), faded, "$now, $size")
                val said = shown.texts.mapNotNull { it.contentDescription }
                assertEquals(listOfNotNull("${candles.last()}, Passed".takeIf { isOver }), said, "$now, $size")
            }
        }
    }

    @Test
    fun itIsAlwaysInTheColorsOfSunset() {
        for (now in listOf("2026-12-29T12:00", "2026-12-29T23:00")) {
            val told = told(now)
            for (size in sizes) {
                val shown = told.shown(size)
                val sky = shown.findViewById<ImageView>(R.id.widget_sky).drawable.toBitmap()
                val sunset = skyPicture(null, IntSize(sky.width, sky.height), null, Density(context), isRtl = false)
                assertTrue(sky.sameAs(sunset.asAndroidBitmap()), "$now, $size")
                assertEquals(setOf(told.face.ink.text), shown.texts.map { it.currentTextColor }.toSet(), "$now, $size")
            }
        }
    }

    private companion object {
        /** Not a size of its design, but one that he can make it. */
        const val SMALLEST = "2x1"

        const val FRIDAY_NIGHT = "2027-01-01T20:00"
        const val SHABBOS = "2027-01-02T12:00"
        const val ACHAREI_KEDOSHIM = "2028-05-05T12:00"
        const val CHOL_HAMOED_SUKKOS = "2029-09-28T12:00"

        /** Before the last days of Pesach, a Wednesday and a Thursday, and before a Thursday and a Friday. */
        const val YOM_TOV = "2027-04-26T12:00"
        const val YOM_TOV_NEXT_TO_SHABBOS = "2028-10-04T12:00"

        /** Before a Wednesday and a Thursday whose nights begin after ten in London. */
        const val SHAVUOS = "2028-05-30T12:00"

        /** The narrowest that he can make it, and too low for all of it. */
        val NARROWEST = SizeF(110f, 118f)

        /** One row of three cells on a phone held on its side: wide enough for a title before the times, but low. */
        val THREE_CELLS_ON_ITS_SIDE = SizeF(411f, 51f)

        /** All that is said, as one text. */
        fun oneLine(texts: List<String>) = texts.joinToString(" ").replace(marks, "").replace('\u00A0', ' ')
    }
}
