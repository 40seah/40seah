package app.fortyseah.zmanim.android

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.os.Parcel
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import app.fortyseah.design.theme.Corner
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.widget.DayFace
import app.fortyseah.luach.ui.widget.DayRow
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TileGroup
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.android.widget.DayZmanimWidget
import app.fortyseah.zmanim.android.widget.cutCorners
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The widget of the day's zmanim, as a home screen draws it, and his scrolling. */
class DayWidgetTest : WidgetPhoneTest("DayZmanimWidget", DayZmanimWidget(), "4x2", "2x2", "2x3", "4x3", "4x5") {
    override val textIds = listOf(R.string.widget_day, R.string.widget_day_about)
    override val textsIn =
        mapOf(
            "en" to listOf("The day's zmanim", "The zmanim you picked for Today"),
            "he" to listOf("זמני היום", "הזמנים שבחרתם לדף היום"),
            "yi" to listOf("די זמנים פון טאג", "די זמנים וואס איר האט אויסגעקליבן פאר היינט"),
        )

    override val firstText = R.id.widget_date

    private val Told.face: DayFace get() = checkNotNull(faces).day

    private fun LuachModel.hasOnly(tiles: List<Tile>) = todays.put(tiles.map(::PlacedTile))

    /** Also with every zman there is, on a day that has them all, by day and by night. */
    override fun moments(
        isRtl: Boolean,
        context: Context,
    ): List<Told> =
        super.moments(isRtl, context) +
            listOf("2027-04-21T09:20", "2027-04-20T21:00").map { erevPesach ->
                told(erevPesach, isRtl, context = context, change = { hasOnly(Zman.entries + LuachZman.entries) })
            }

    /** Also each row, with its picture before its time. */
    override fun assertRunsFromTheStart(
        room: View,
        isRtl: Boolean,
        at: String,
    ) {
        super.assertRunsFromTheStart(room, isRtl, at)
        val row = room.list.getChildAt(0)
        for ((part, isFirst) in mapOf(R.id.widget_icon to true, R.id.widget_time to false)) {
            if (!row.has(part)) continue
            val middle = row.findViewById<View>(part).run { leftIn(room) + width / 2 }
            assertEquals(isFirst != isRtl, middle < room.width / 2, "$at: $middle")
        }
    }

    private fun View.has(id: Int) = all.any { it.id == id }

    private val View.isMarked: Boolean
        get() = (findViewById<View>(R.id.widget_row).background as? ColorDrawable)?.color == mark

    private val mark get() = context.getColor(R.color.widget_next_row)

    /** What a row says, whichever way its parts stand. */
    private val DayRow.said get() = listOfNotNull(line.name, chip, line.time).joinToString(" ").replace(marks, "")
    private val View.saidInAll get() = said.joinToString(" ").replace('\n', ' ')

    @Test
    fun itHasHisZmanimInTheOrderOfTheDay() =
        inEveryLanguage { language ->
            for (now in listOf(MORNING, "2026-12-29T13:00", "2026-12-29T16:20", NIGHT)) {
                val told = told(now)
                val face = told.face
                for ((cells, sizes) in rooms) {
                    for (size in sizes) {
                        val at = "$now, $cells, $size in $language"
                        val shown = told.shown(size)
                        val rows = shown.list.rows
                        val date = listOf(face.date, face.hebrewDate).map { it.replace(marks, "") }
                        assertEquals(date, shown.said, at)

                        val expected = face.rows.takeLast(rows.size)
                        assertEquals(1, rows.count { it.isMarked }, at)
                        assertEquals(expected.map { it.isNext }, rows.map { it.isMarked }, at)
                        val isWide = size.width > 272
                        val said = expected.map { if (isWide) it else it.copy(chip = null) }.map { it.said }
                        val parts = { all: List<String> -> all.map { it.split(' ', '\u00A0').sorted() } }
                        assertEquals(parts(said), parts(rows.map { it.saidInAll }), at)

                        // The next one is first, unless that would leave room for more.
                        val isFirst = rows.first().isMarked
                        val isAll = rows.size == face.rows.size
                        assertTrue(isFirst || rows.sumOf { it.height } <= shown.roomOfList(), at)
                        assertTrue(isAll || rows.sumOf { it.height } + rows.first().height > shown.roomOfList(), at)
                    }
                }
                assertEquals(face.rows.size, told.shown(rooms.getValue("4x5").first()).list.count, "$now in $language")
            }
        }

    /** What the card has for its list, less the space over and under the rows. */
    private fun View.roomOfList(): Int =
        height - listOf(R.dimen.widget_head, R.dimen.widget_gap).sumOf(resources::getDimensionPixelSize)

    /** The widget on a home screen, which keeps what it can from one drawing to the next. */
    private fun onHomeScreen(told: Told): AppWidgetHostView {
        val id = put(SIZE)
        return onMain { host.createView(context, id, manager.getAppWidgetInfo(id)) }.apply { draws(told) }
    }

    private fun AppWidgetHostView.draws(told: Told) =
        onMain {
            // A real one draws a copy, which does not have all that the app set.
            updateAppWidget(RemoteViews(told.views(SIZE)))
            layOut(SIZE)
        }

    private val View.firstSeen: String get() = list.run { getChildAt(0).saidInAll }

    private fun View.scrollsTo(row: Int) =
        onMain {
            list.setSelectionFromTop(row, 0)
            layOut(SIZE)
        }

    @Test
    fun aMinuteLaterItIsWhereHeLeftIt() {
        val shown = onHomeScreen(told(MORNING))
        val before = shown.list
        shown.scrollsTo(row = 2)
        val (at, seen) = shown.list.firstVisiblePosition to shown.firstSeen
        assertTrue(at > 0)
        val later = told("2026-12-29T08:41")
        shown.draws(later)
        assertEquals(before, shown.list)
        assertEquals(at to seen, shown.list.firstVisiblePosition to shown.firstSeen)
        // It is drawn anew all the same.
        shown.scrollsTo(row = 0)
        val chip =
            later.face.rows
                .single { it.isNext }
                .chip
        assertTrue(assertNotNull(chip) in shown.firstSeen, shown.firstSeen)
    }

    @Test
    fun whenTheNextZmanChangesItMovesThere() {
        val shown = onHomeScreen(told(MORNING))
        shown.scrollsTo(row = 2)
        val later = told("2026-12-29T09:50")
        shown.draws(later)
        assertEquals(0, shown.list.firstVisiblePosition)
        val next = later.face.rows.single { it.isNext }
        assertEquals("Tefillah", next.line.name)
        assertTrue(next.line.name in shown.firstSeen, shown.firstSeen)
        assertTrue(shown.list.getChildAt(0).isMarked)
    }

    /** At night the chatzos that has passed stands before Netz; from alos on it is the coming one, after all others. */
    @Test
    fun whileTheNextZmanIsTheSameItIsWhereHeLeftItWhateverStandsBeforeIt() {
        val (night, morning) = listOf("2026-12-30T02:00", "2026-12-30T07:00").map(::told)
        assertEquals(listOf(1, 0), listOf(night, morning).map { told -> told.face.rows.indexOfFirst { it.isNext } })
        val shown = onHomeScreen(night)
        val before = shown.list
        shown.scrollsTo(row = 2)
        val seen = shown.firstSeen
        shown.draws(morning)
        assertEquals(before, shown.list)
        assertEquals(seen, shown.firstSeen)
    }

    @Test
    fun eachZmanThatCanBeNextHasACardOfItsOwn() =
        assertEquals(1 + TileGroup.DAY_ZMANIM.size, DayZmanimWidget.CARDS.distinct().size)

    @Test
    fun onceAllHavePassedNoneIsMarkedAndItStartsAtTheFirst() {
        val told = told("2026-12-29T12:30", change = { hasOnly(listOf(Zman.SUNRISE, LuachZman.LATEST_SHEMA)) })
        assertTrue(told.face.rows.none { it.isNext })
        for (size in sizes) {
            val rows = told.shown(size).list.rows
            assertEquals(told.face.rows.map { it.line.name }, rows.map { it.saidInAll.substringBefore(' ') }, "$size")
            assertTrue(rows.none { it.isMarked }, "$size")
        }
    }

    @Test
    fun atNightEachRowHasTheMarkOfAComingDay() {
        val told = told(NIGHT)
        assertEquals(told.face.rows.size - 1, told.face.rows.count { it.isOfAnotherDay })
        for (size in sizes) {
            val shown = told.shown(size).list.rows
            for ((row, view) in told.face.rows
                .takeLast(shown.size)
                .zip(shown)) {
                assertEquals(row.isOfAnotherDay, view.has(R.id.widget_coming), "${row.line}, $size")
                val said = view.findViewById<View>(R.id.widget_coming).contentDescription
                assertEquals(told.face.comingDay, said)
            }
        }
    }

    /** What a screen reader says of the time, which is under its name where it has no room beside it. */
    private fun View.saidOfTime() =
        (if (has(R.id.widget_time)) R.id.widget_time else R.id.widget_name).let {
            findViewById<View>(it).contentDescription?.toString()
        }

    @Test
    fun onePassedIsFadedAndSaysSo() {
        val told = told("2026-12-29T13:00")
        for (size in rooms.getValue("4x5")) {
            for ((row, view) in told.face.rows.zip(told.shown(size).list.rows)) {
                val at = "${row.line}, $size"
                assertEquals(row.isPassed, view.all.any { it.alpha < 1f }, at)
                assertEquals("${row.line.time}, Passed".takeIf { row.isPassed }, view.saidOfTime(), at)
            }
        }
    }

    @Test
    fun overByHisShitaTheTimeIsStruckThroughAndSaysSo() {
        val told = told(OVER, change = { goesByAnEarlierShema() })
        val over = told.face.rows.single { it.isOver }
        for (size in sizes) {
            val struck =
                told
                    .shown(size)
                    .list.rows
                    .filter { row -> row.texts.any { it.struck.isNotEmpty() } }
            val row = struck.single()
            assertEquals(
                listOf(over.line.time.replace(marks, "")),
                row.texts.map { it.struck }.filter { it.isNotEmpty() },
            )
            val said = "${over.line.time}, ${checkNotNull(told.faces).over}"
            assertTrue(said in checkNotNull(row.saidOfTime()), "$size: ${row.saidOfTime()}")
        }
    }

    /** The list hands a view on from one row to another. */
    @Test
    fun aRowWrittenOverAnotherKeepsNothingOfIt() {
        val (night, over) = told(NIGHT) to told(OVER, change = { goesByAnEarlierShema() })
        val size = rooms.getValue("4x5").first()
        val (from, to) = listOf(over, night).map { it.shown(size).list }
        val old = from.rows.single { it.isMarked }
        val new = to.adapter.run { getView(count - 1, old, to) }
        assertEquals(old, new)
        val fresh = to.rows.last()
        assertEquals(fresh.said, new.said)
        assertNull(new.saidOfTime())
        assertTrue(!new.isMarked && new.texts.all { it.struck.isEmpty() })
    }

    @Test
    fun aTapOnARowOpensToday() {
        val list = told("2026-12-29T13:00").shown(rooms.getValue("4x5").first()).list
        // One that has passed, which is laid out by itself, and one still to come.
        for (row in listOf(0, list.childCount - 1)) {
            assertOpensToday {
                onMain { list.run { assertTrue(performItemClick(getChildAt(row), row, getItemIdAtPosition(row))) } }
            }
        }
    }

    @Test
    fun whereThereIsNoRoomForHowLongIsLeftAScreenReaderSaysIt() {
        val told = told(MORNING)
        val chip = assertNotNull(told.face.rows.firstNotNullOfOrNull { it.chip })
        for (size in sizes) {
            for (row in told.shown(size).list.rows) {
                val saysIt = row.saidOfTime().orEmpty().endsWith(", $chip")
                assertEquals(row.isMarked && !row.has(R.id.widget_left), saysIt, "$size: ${row.saidOfTime()}")
            }
        }
    }

    @Test
    fun whereThePhoneIsLateItDoesNotSayHowLongIsLeft() {
        val told = told(MORNING, showsTimeLeft = false)
        assertTrue(
            sizes.all { size ->
                told
                    .shown(size)
                    .list.rows
                    .none { it.has(R.id.widget_left) }
            },
        )
    }

    /** As the library does, whose service gives the rows to the phone from there. */
    @Test
    fun onAndroid12AndOlderItsRowsCanBeKeptOnThePhone() {
        val told = told(NIGHT)
        val rows =
            with(DayZmanimWidget()) { told.drawing.rows(told.face, SIZE, width = told.drawing.pixels(SIZE.width)) }
        val parcel = Parcel.obtain()
        try {
            // A picture that is too large for it goes along beside the bytes, which is then refused.
            rows.forEach { (_, row) -> row.writeToParcel(parcel, 0) }
            assertTrue(parcel.marshall().isNotEmpty())
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun beforeAndroid12OnlyTheUpperCornersOfTheSkyAreCut() {
        val sky = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) }
        sky.cutCorners(radius = 40f, isWhole = false)
        val corners = listOf(0 to 0, 199 to 0, 0 to 99, 199 to 99).map { (x, y) -> sky.getPixel(x, y) }
        assertEquals(listOf(0, 0, -1, -1), corners)
    }

    @Test
    fun itsColorsAreThePalettes() {
        for (isDark in listOf(false, true)) {
            val night = if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            val phone =
                context.createConfigurationContext(
                    Configuration(context.resources.configuration).apply {
                        uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or night
                    },
                )
            val palette = luachPalette(isDark)
            val colors =
                mapOf(
                    R.color.widget_card to palette.surface,
                    R.color.widget_text to palette.text,
                    R.color.widget_muted to palette.textMuted,
                    R.color.widget_next_row to palette.picture,
                    R.color.widget_accent to palette.accent,
                    R.color.widget_on_accent to palette.onAccent,
                )
            for ((color, its) in colors) {
                val name = context.resources.getResourceEntryName(color)
                assertEquals("%06X".format(its), "%06X".format(phone.getColor(color) and 0xFFFFFF), "$name, $isDark")
            }
        }
    }

    @Test
    fun itsCornerBeforeAndroid12IsTheBanners() {
        val corner = context.resources.getDimension(R.dimen.widget_corner_banner)
        assertEquals(Corner.Banner.value, corner / context.resources.displayMetrics.density)
    }

    private companion object {
        const val NIGHT = "2026-12-29T21:00"

        /** Of 4x2, in which not all rows have room. */
        val SIZE = SizeF(380f, 176f)
    }
}
