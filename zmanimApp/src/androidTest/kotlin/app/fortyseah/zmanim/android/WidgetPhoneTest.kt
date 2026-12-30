package app.fortyseah.zmanim.android

import android.app.Activity
import android.app.Instrumentation
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.Spanned
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.text.style.StrikethroughSpan
import android.util.SizeF
import android.view.View
import android.view.ViewGroup
import android.widget.ListView
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.drawToBitmap
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.platform.io.PlatformTestStorageRegistry
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.widget.Faces
import app.fortyseah.luach.ui.widget.ZmanLine
import app.fortyseah.luach.ui.widget.faces
import app.fortyseah.luach.ui.widget.noPlaceFace
import app.fortyseah.places.Place
import app.fortyseah.store.Store
import app.fortyseah.store.openDriver
import app.fortyseah.testing.LEADING_MATTERS
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.android.widget.Drawing
import app.fortyseah.zmanim.android.widget.HomeWidget
import app.fortyseah.zmanim.android.widget.Spot
import app.fortyseah.zmanim.android.widget.composed
import app.fortyseah.zmanim.android.widget.cutCorners
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * A home screen widget as a home screen draws it, in the rooms of so many [cells], first the one it starts at, and what
 * holds for every widget. [name] is its class's, which the phone keeps.
 */
abstract class WidgetPhoneTest(
    private val name: String,
    private val widget: HomeWidget,
    vararg cells: String,
) : ZmanimPhoneTest() {
    protected val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val host by lazy { AppWidgetHost(context, HOST) }
    protected val manager: AppWidgetManager get() = context.getSystemService(AppWidgetManager::class.java)

    protected val rooms = cells.associateWith(ROOMS::getValue)
    protected val sizes = rooms.values.flatten()

    /** What the phone's list of widgets calls it and says of it, and in each language. */
    protected abstract val textIds: List<Int>
    protected abstract val textsIn: Map<String, List<String>>

    protected fun model(
        now: String,
        place: Place? = brooklyn,
    ): LuachModel {
        val clock = TestClock(brooklyn.at(now))
        return LuachModel(Store(openDriver(context, name = null), clock), clock).apply { place?.let(::pickPlace) }
    }

    /** What the widget says and draws from at one moment. */
    protected class Told internal constructor(
        internal val drawing: Drawing,
        val glance: AtAGlance?,
        val faces: Faces?,
        val noPlace: String,
    )

    protected fun told(
        now: String,
        isRtl: Boolean = false,
        place: Place? = brooklyn,
        showsTimeLeft: Boolean = true,
        change: LuachModel.() -> Unit = {},
        context: Context = this.context,
    ): Told =
        onMain {
            val model = model(now, place).apply(change)
            val glance = place?.let { model.atAGlance(model.now(), it) }
            composed(context, uses24HourClock = false) {
                val faces = faces(glance, place, model.shitos.chanukah)
                val noPlace = noPlaceFace()
                Told(Drawing(context, glance, faces, noPlace, isRtl, showsTimeLeft), glance, faces, noPlace.text)
            }
        }

    protected fun Told.views(size: SizeF) = widget.views(drawing, Spot(id = 0, nth = 0, size))

    /** The widget in a room of [size], as the home screen lays it out. */
    protected fun Told.shown(
        size: SizeF,
        context: Context = this@WidgetPhoneTest.context,
    ): View =
        onMain {
            // Nothing else is given the rows of a list.
            val room = AppWidgetHostView(context)
            room.addView(views(size).apply(context, room))
            room.layOut(size)
        }

    protected fun <T : View> T.layOut(size: SizeF): T {
        val density = resources.displayMetrics.density
        val (width, height) = listOf(size.width, size.height).map { (it * density).roundToInt() }
        // The second time, as a home screen does once a text has its size.
        repeat(2) {
            measure(exactly(width), exactly(height))
            layout(0, 0, width, height)
        }
        return this
    }

    private fun exactly(length: Int) = View.MeasureSpec.makeMeasureSpec(length, View.MeasureSpec.EXACTLY)

    /** The list that is shown, laid out. */
    protected val View.list: ListView get() = all.filterIsInstance<ListView>().single()

    /** Each row of the list, also those that it has no room for now, by itself. */
    protected val ListView.rows: List<View>
        get() =
            (0 until count).also { assertTrue(!it.isEmpty(), "a list with no rows") }.map { at ->
                val row = adapter.getView(at, null, this)
                val any = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                row.measure(exactly(width), any)
                row.layout(0, 0, row.measuredWidth, row.measuredHeight)
                row
            }

    /** All that is seen, but for the rows of a list. */
    protected val View.all: List<View>
        get() = if (visibility != View.VISIBLE) emptyList() else listOf(this) + inside

    private val View.inside: List<View> get() =
        (this as? ViewGroup)
            ?.takeIf { it !is ListView }
            ?.children
            ?.toList()
            .orEmpty()
            .flatMap { it.all }

    protected val View.texts: List<TextView> get() = all.filterIsInstance<TextView>()

    protected val View.said: List<String> get() = texts.map { "${it.text}".replace(marks, "") }

    protected val ZmanLine.said get() = "$name $time".replace(marks, "")

    protected val TextView.struck: String
        get() =
            (text as? Spanned)
                ?.run {
                    val spans = getSpans(0, length, StrikethroughSpan::class.java)
                    spans.joinToString { "${subSequence(getSpanStart(it), getSpanEnd(it))}" }
                }.orEmpty()
                .replace(marks, "")

    /** Moments at which everything that it ever says is on it. */
    protected open fun moments(
        isRtl: Boolean,
        context: Context,
    ): List<Told> =
        LEADING_MATTERS.keys.map { told(it, isRtl, context = context) } +
            told(OVER, isRtl, context = context, change = { goesByAnEarlierShema() }) +
            told(MORNING, isRtl, place = null, context = context)

    /** Runs [test] with the phone's smallest, usual and largest text. */
    protected fun atEveryTextSize(test: (scale: Float, scaled: Context) -> Unit) {
        for (scale in listOf(0.85f, 1f, 2f)) {
            val configuration = Configuration(context.resources.configuration).apply { fontScale = scale }
            test(scale, context.createConfigurationContext(configuration))
        }
    }

    @Test
    fun nothingIsCut() =
        inEveryLanguage { language ->
            atEveryTextSize { scale, scaled ->
                val cut =
                    moments(isRtl = language != "en", scaled).flatMap { told ->
                        sizes.flatMap { size ->
                            told.shown(size, scaled).cuts().map { "$it in $size" }
                        }
                    }
                assertEquals(emptyList(), cut, "${cut.size} in $language at $scale")
            }
        }

    /** What cannot be read whole in this widget, and why. */
    protected fun View.cuts(): List<String> {
        val parts = listOf(this) + all.filterIsInstance<ListView>().flatMap { it.rows }
        return parts.flatMap { part -> part.texts.mapNotNull { it.cut(part) } }
    }

    /** Why the text cannot be read whole in [room]; null when it can. */
    private fun TextView.cut(room: View): String? {
        val lines = checkNotNull(layout) { "$text was never laid out" }
        val each = 0 until lines.lineCount
        val ends = each.map { lines.getLineEnd(it) }
        val inner = width - compoundPaddingLeft - compoundPaddingRight
        val high = height - compoundPaddingTop - compoundPaddingBottom
        // With the phone's smallest text it is smaller from the start; a text steps by whole dp.
        val (most, step) = listOf(R.dimen.widget_text, R.dimen.widget_text_step).map(resources::getDimension)
        val least = minOf(resources.getDimension(R.dimen.widget_text_least), most - step)
        val why =
            when {
                upTo(room).any { it.runsOut } -> "runs out"
                ends.last() < text.length || each.any { lines.getEllipsisCount(it) > 0 } -> "ends early"
                lines.height > high -> "is ${lines.height} high in $high"
                each.any { lines.getLineMax(it) > inner + 1 } -> "is too wide"
                ends.dropLast(1).any { !text[it - 1].isWhitespace() } -> "breaks inside a word"
                sizeRead < least -> "is too small"
                else -> null
            }
        return why?.let { "'$text' $it" }
    }

    /** The size of the smallest of its letters, but for the AM or PM that follows a clock time. */
    private val TextView.sizeRead: Float
        get() {
            val unread = listOf(MARK, marks).flatMap { it.findAll(text) }.flatMap { it.range }.toSet()
            return text.indices.filter { it !in unread }.minOfOrNull { sizeAt(it) } ?: textSize
        }

    /** The size that the letter [at] is really written in. */
    protected fun TextView.sizeAt(at: Int): Float {
        val spans = (text as? Spanned)?.getSpans(at, at + 1, MetricAffectingSpan::class.java).orEmpty()
        return TextPaint(paint).apply { spans.forEach { it.updateMeasureState(this) } }.textSize
    }

    /** This view and those it is in, up to [room]. */
    protected fun View.upTo(room: View): List<View> =
        generateSequence(this) { it.parent as? View }.takeWhile { it !== room }.toList()

    private val View.runsOut: Boolean
        get() = (parent as View).let { left < 0 || top < 0 || right > it.width || bottom > it.height }

    /** The text at the start of its first line. */
    protected abstract val firstText: Int

    @Test
    fun aHebrewAppOnAnEnglishPhoneRunsFromTheRight() =
        inEveryLanguage { language ->
            // The home screen draws it, and is in the phone's own language.
            val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
            val homeScreen = context.createConfigurationContext(configuration)
            val isRtl = language != "en"
            for (size in sizes) {
                val room = told(MORNING, isRtl).shown(size, homeScreen)
                assertRunsFromTheStart(room, isRtl, "$size in $language")
            }
        }

    protected open fun assertRunsFromTheStart(
        room: View,
        isRtl: Boolean,
        at: String,
    ) {
        val text = room.findViewById<TextView>(firstText)
        val left = text.leftIn(room) + text.compoundPaddingLeft
        val line = checkNotNull(text.layout)
        val before = if (isRtl) room.width - left - line.getLineRight(0) else left + line.getLineLeft(0)
        assertTrue(before < room.width / 3, "$at: $before")
    }

    protected fun View.leftIn(room: View): Int = upTo(room).sumOf { it.left }

    @Test
    fun beforeACityIsChosenItSaysSo() {
        val told = told(MORNING, place = null)
        for (size in sizes) assertEquals(listOf(told.noPlace), told.shown(size).said, "$size")
        onMain { app.model.selectTab(LuachTab.SETTINGS) }
        assertOpensToday { tap(told) }
    }

    @Test
    fun aTapOpensToday() = assertOpensToday { tap(told(MORNING)) }

    protected fun assertOpensToday(tap: () -> Unit) {
        val monitor = instrumentation.addMonitor(MainActivity::class.java.name, null, false)
        var opened: Activity? = null
        try {
            for (tab in listOf(LuachTab.SETTINGS, LuachTab.LUACH)) {
                onMain {
                    app.model.selectTab(tab)
                    app.model.openZman = Zman.SUNSET to brooklyn.dateOf(app.model.now())
                }
                tap()
                opened = monitor.waitForActivityWithTimeout(LIMIT.inWholeMilliseconds) ?: opened
                instrumentation.waitForIdleSync()
                waitFor("Today") { onMain { app.model.tab } == LuachTab.TODAY }
                assertNull(onMain { app.model.openZman }, "a sheet covers Today")
            }
            assertNotNull(opened)
        } finally {
            instrumentation.removeMonitor(monitor)
            onMain { opened?.finish() }
        }
    }

    protected fun tap(told: Told) {
        val shown = told.shown(sizes.first())
        onMain { assertTrue(shown.findViewById<View>(android.R.id.background).performClick()) }
    }

    protected fun waitFor(
        what: String,
        isSo: () -> Boolean,
    ) {
        val until = Clock.System.now() + LIMIT
        while (!isSo()) {
            check(Clock.System.now() < until) { "no $what in $LIMIT" }
            instrumentation.waitForIdleSync()
        }
    }

    @Test
    fun thePickerNamesItInTheAppsLanguage() {
        assertEquals(textIds, listOf(info.activityInfo.labelRes, info.descriptionRes))
        inEveryLanguage { language -> assertEquals(textsIn[language], textIds.map(context::getString)) }
    }

    private val provider = ComponentName(context, "app.fortyseah.zmanim.android.widget.$name")

    /** What the phone's list of widgets has of it. */
    private val info get() = manager.installedProviders.single { it.provider == provider }

    /** Writes what the pictures in `res` should be, so that they can be taken again: docker/README.md says how. */
    @Test
    fun thePickerShowsItAsItIsAtFirst() {
        val id = info.previewImage
        val file = "${context.resources.getResourceEntryName(id)}.webp"
        val taken = mutableListOf<Bitmap>()
        val kept = mutableListOf<Bitmap>()
        inEveryLanguage { language ->
            val folder = if (language == "en") "drawable-nodpi" else "drawable-$language-nodpi"
            taken += pictureAtFirst(isRtl = language != "en")
            PlatformTestStorageRegistry.getInstance().openOutputFile("$folder/$file").use {
                taken.last().compress(Bitmap.CompressFormat.WEBP_LOSSY, QUALITY, it)
            }
            kept += BitmapFactory.decodeResource(context.resources, id)
        }
        // Once all are written.
        assertEquals(taken.map { it.width to it.height }, kept.map { it.width to it.height })
        for (picture in kept) {
            val (right, foot) = picture.width - 1 to picture.height - 1
            val corners = listOf(0 to 0, right to 0, 0 to foot, right to foot).map { (x, y) -> picture.getPixel(x, y) }
            assertEquals(listOf(0, 0, 0, 0), corners)
            assertEquals(1, kept.count(picture::sameAs), "one picture for two languages")
        }
    }

    private fun pictureAtFirst(isRtl: Boolean): Bitmap {
        val light = context.inLook(isDark = false)
        val shown = told(MORNING, isRtl, context = light).shown(rooms.values.first().last(), light)
        val radius = context.resources.getDimension(R.dimen.widget_corner_banner)
        return onMain { shown.drawToBitmap().apply { cutCorners(radius) } }
    }

    /** The phone in its dark look or its light one. */
    protected fun Context.inLook(isDark: Boolean): Context {
        val night = if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val look =
            Configuration(resources.configuration).apply {
                uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or night
            }
        return createConfigurationContext(look)
    }

    /** Puts the widget on a home screen of the test's own. */
    protected fun put(size: SizeF = sizes.first()): Int {
        shell("appwidget grantbind --package ${context.packageName} --user 0")
        val id = host.allocateAppWidgetId()
        val options =
            Bundle().apply {
                putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(size))
            }
        assertTrue(manager.bindAppWidgetIdIfAllowed(id, provider, options))
        return id
    }

    @AfterTest
    fun takeAway() {
        host.deleteHost()
        change { planAhead() }
    }

    /** What the phone holds for the widget [id], as its home screen would draw it. */
    protected fun held(id: Int): View = onMain { host.createView(context, id, manager.getAppWidgetInfo(id)) }

    /** Goes by the Ateret Torah, whose Shema and Tefillah are over while the Gra's are still open. */
    protected fun LuachModel.goesByAnEarlierShema() = shitos.pick(ZmanimPreset.of(Authority.ATERET_TORAH.key))

    protected companion object {
        private const val HOST = 40

        /** Of 100: more only makes the pictures larger. */
        private const val QUALITY = 90
        const val MORNING = "2026-12-29T08:40"
        const val OVER = "2026-12-29T09:20"

        /** What sets apart the parts of a line that runs both ways. */
        val marks = Regex("[\u200E\u200F\u202A-\u202E\u2066-\u2069]")

        /** What marks a clock time as before or after noon, in any language. */
        private val MARK = Regex("""(?<=\d:\d\d)[ \u00A0]\S+""")

        /** By Android's own table for a phone held upright and on its side, and the design's. */
        private val ROOMS =
            mapOf(
                "2x1" to listOf(SizeF(130f, 102f), SizeF(269f, 51f), SizeF(184f, 82f)),
                "4x1" to listOf(SizeF(276f, 102f), SizeF(553f, 51f), SizeF(380f, 82f)),
                "2x2" to listOf(SizeF(130f, 220f), SizeF(269f, 117f), SizeF(184f, 176f)),
                "4x2" to listOf(SizeF(276f, 220f), SizeF(553f, 117f), SizeF(380f, 176f)),
                "2x3" to listOf(SizeF(130f, 338f), SizeF(269f, 183f), SizeF(184f, 302f)),
                "4x3" to listOf(SizeF(276f, 338f), SizeF(553f, 183f), SizeF(380f, 302f)),
                "4x5" to listOf(SizeF(276f, 574f), SizeF(553f, 315f), SizeF(380f, 554f)),
            )
    }
}
