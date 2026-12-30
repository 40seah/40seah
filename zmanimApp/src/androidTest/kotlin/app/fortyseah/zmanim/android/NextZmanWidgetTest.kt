package app.fortyseah.zmanim.android

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Instrumentation
import android.app.PendingIntent
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.util.SizeF
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.children
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.widget.Faces
import app.fortyseah.luach.ui.widget.ZmanLine
import app.fortyseah.luach.ui.widget.faces
import app.fortyseah.luach.ui.widget.noPlaceFace
import app.fortyseah.luach.ui.widget.skyPicture
import app.fortyseah.places.Place
import app.fortyseah.shell.toFront
import app.fortyseah.store.Store
import app.fortyseah.store.openDriver
import app.fortyseah.testing.HeldAlarm
import app.fortyseah.testing.LEADING_MATTERS
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.testing.at
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.android.widget.Drawing
import app.fortyseah.zmanim.android.widget.NextZmanWidget
import app.fortyseah.zmanim.android.widget.composed
import app.fortyseah.zmanim.android.widget.cutCorners
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The widget of the next zman, as a home screen draws it, and the app that keeps it right. */
class NextZmanWidgetTest : ZmanimPhoneTest() {
    private val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    private val host by lazy { AppWidgetHost(context, HOST) }

    private fun model(
        now: String,
        place: Place? = brooklyn,
    ): LuachModel {
        val clock = TestClock(brooklyn.at(now))
        return LuachModel(Store(openDriver(context, name = null), clock), clock).apply { place?.let(::pickPlace) }
    }

    /** What the widget says and draws from at one moment. */
    private class Told(
        val drawing: Drawing,
        val glance: AtAGlance?,
        val faces: Faces?,
        val noPlace: String,
    ) {
        val face get() = checkNotNull(faces).next
    }

    private fun told(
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

    /** The widget in a room of [size], as the home screen lays it out. */
    private fun Told.shown(
        size: SizeF,
        context: Context = this@NextZmanWidgetTest.context,
    ): View {
        val views = NextZmanWidget().views(drawing, size)
        return onMain {
            val (width, height) = drawing.pixels(size.width) to drawing.pixels(size.height)
            val room = FrameLayout(context)
            room.addView(views.apply(context, room))
            val exactly = { length: Int -> View.MeasureSpec.makeMeasureSpec(length, View.MeasureSpec.EXACTLY) }
            // The second time, as a home screen does once a text has its size.
            repeat(2) {
                room.measure(exactly(width), exactly(height))
                room.layout(0, 0, width, height)
            }
            room
        }
    }

    private val View.all: List<View>
        get() = if (visibility != View.VISIBLE) emptyList() else listOf(this) + inside

    private val View.inside: List<View> get() =
        (this as? ViewGroup)
            ?.children
            ?.toList()
            .orEmpty()
            .flatMap { it.all }

    private val View.texts: List<TextView> get() = all.filterIsInstance<TextView>()

    private val View.said: List<String> get() = texts.map { "${it.text}".replace(marks, "") }

    private val ZmanLine.said get() = "$name $time".replace(marks, "")

    private val TextView.struck: String
        get() =
            (text as? Spanned)
                ?.run {
                    val spans = getSpans(0, length, StrikethroughSpan::class.java)
                    spans.joinToString { "${subSequence(getSpanStart(it), getSpanEnd(it))}" }
                }.orEmpty()
                .replace(marks, "")

    /** The sky of the widget has the day's arc on it. */
    private fun Told.hasArc(size: SizeF): Boolean {
        val shown = shown(size).findViewById<ImageView>(R.id.widget_sky).drawable.toBitmap()
        val plain =
            skyPicture(checkNotNull(glance).today, IntSize(shown.width, shown.height), null, Density(context), false)
        return !shown.sameAs(plain.asAndroidBitmap())
    }

    @Test
    fun itSaysWhatTodaySays() =
        inEveryLanguage { language ->
            for (now in LEADING_MATTERS.keys) {
                val told = told(now)
                for (size in SIZES.values.flatten()) {
                    val shown = told.shown(size)
                    val said = shown.said
                    val isInFull = shown.findViewById<View>(R.id.widget_passed) != null
                    val name = told.face.run { if (isInFull) words else short }
                    val expected = listOfNotNull(name, told.face.figure, told.face.chip).map { it.replace(marks, "") }
                    assertEquals(emptyList(), expected - said.toSet(), "$now, $size in $language: $said")
                }
            }
        }

    @Test
    fun everySizeShowsWhatItShould() {
        val told = told(MORNING)
        val (passed, after) = told.face.run { assertNotNull(passed) to assertNotNull(after) }
        for ((cells, sizes) in SIZES) {
            for (size in sizes) {
                val shown = told.shown(size)
                val all = shown.said.joinToString(" ")
                assertEquals(cells != "2x1", after.name in all && after.time in all, "after, in $cells, $size: $all")
                assertEquals(cells in LARGE, passed.said in shown.said, "passed, in $cells, $size: $all")
                if (cells in LARGE) assertTrue(shown.findViewById<View>(R.id.widget_passed).alpha < 1f, "$size")
                val isUpright = size.width / size.height < 3
                val arc = cells in LARGE
                if (isUpright || !arc) assertEquals(arc, told.hasArc(size), "the arc, in $cells, $size")
            }
        }
    }

    @Test
    fun nothingIsCut() =
        inEveryLanguage { language ->
            for (scale in listOf(0.85f, 1f, 2f)) {
                val configuration = Configuration(context.resources.configuration).apply { fontScale = scale }
                val scaled = context.createConfigurationContext(configuration)
                val moments = LEADING_MATTERS.keys.map { told(it, isRtl = language != "en", context = scaled) }
                val over = told(OVER, isRtl = language != "en", context = scaled, change = { goesByAnEarlierShema() })
                val none = told(MORNING, place = null, isRtl = language != "en", context = scaled)
                val cut =
                    (moments + over + none).flatMap { told ->
                        SIZES.values.flatten().flatMap { size ->
                            told.shown(size, scaled).run { texts.mapNotNull { it.cut(this) } }.map { "$it in $size" }
                        }
                    }
                assertEquals(emptyList(), cut, "${cut.size} in $language at $scale")
            }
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
                textSize < least -> "is too small"
                else -> null
            }
        return why?.let { "'$text' $it" }
    }

    /** This view and those it is in, up to [room]. */
    private fun View.upTo(room: View): List<View> =
        generateSequence(this) { it.parent as? View }.takeWhile { it !== room }.toList()

    private val View.runsOut: Boolean
        get() = (parent as View).let { left < 0 || top < 0 || right > it.width || bottom > it.height }

    @Test
    fun eachPictureIsLevelWithItsText() {
        val pictures =
            mapOf(
                R.id.widget_icon to R.id.widget_name,
                R.id.widget_after_icon to R.id.widget_after_name,
                R.id.widget_passed_icon to R.id.widget_passed_name,
            )
        val told = told(MORNING)
        for (size in SIZES.values.flatten()) {
            val room = told.shown(size)
            for ((picture, text) in pictures) {
                val (its, texts) = listOf(picture, text).map { room.findViewById<View>(it)?.middleIn(room) }
                if (its == null) continue
                assertTrue(abs(its - assertNotNull(texts)) <= told.drawing.pixels(1f), "$size: $its, $texts")
            }
        }
    }

    /** How far down in [room] the middle of what it shows is. */
    private fun View.middleIn(room: View): Int = upTo(room).sumOf { it.top } + (paddingTop + height - paddingBottom) / 2

    @Test
    fun aHebrewAppOnAnEnglishPhoneRunsFromTheRight() =
        inEveryLanguage { language ->
            // The home screen draws it, and is in the phone's own language.
            val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
            val homeScreen = context.createConfigurationContext(configuration)
            val isRtl = language != "en"
            for (size in SIZES.values.flatten()) {
                val room = told(MORNING, isRtl).shown(size, homeScreen)
                val name = room.findViewById<TextView>(R.id.widget_name)
                val left = name.upTo(room).sumOf { it.left } + name.compoundPaddingLeft
                val line = checkNotNull(name.layout)
                val before = if (isRtl) room.width - left - line.getLineRight(0) else left + line.getLineLeft(0)
                assertTrue(before < room.width / 3, "$size in $language: $before")
            }
        }

    @Test
    fun beforeACityIsChosenItSaysSo() {
        val told = told(MORNING, place = null)
        for (size in SIZES.values.flatten()) assertEquals(listOf(told.noPlace), told.shown(size).said, "$size")
        onMain { app.model.selectTab(LuachTab.SETTINGS) }
        assertOpensToday(told)
    }

    @Test
    fun aTapOpensToday() = assertOpensToday(told(MORNING))

    private fun assertOpensToday(told: Told) {
        val opened = instrumentation.addMonitor(MainActivity::class.java.name, null, false)
        try {
            for (tab in listOf(LuachTab.SETTINGS, LuachTab.LUACH)) {
                onMain {
                    app.model.selectTab(tab)
                    app.model.openZman = Zman.SUNSET to brooklyn.dateOf(app.model.now())
                }
                tap(told)
                opened.waitForActivityWithTimeout(LIMIT.inWholeMilliseconds)
                instrumentation.waitForIdleSync()
                waitFor("Today") { onMain { app.model.tab } == LuachTab.TODAY }
                assertNull(onMain { app.model.openZman }, "a sheet covers Today")
            }
            assertNotNull(opened.lastActivity)
        } finally {
            instrumentation.removeMonitor(opened)
            onMain { opened.lastActivity?.finish() }
        }
    }

    private val tasks get() = context.getSystemService(ActivityManager::class.java).appTasks

    private fun isOpen() =
        onMain { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).isNotEmpty() }

    /** The app opened from the widget with none of it open yet, as its alone in the phone's list of recent apps. */
    private fun openFromTheWidget() {
        tasks.forEach { it.finishAndRemoveTask() }
        waitFor("end of what was open") { tasks.isEmpty() }
        tap(told(MORNING))
        waitFor("app from the widget") { isOpen() }
    }

    private fun tap(told: Told) {
        val shown = told.shown(SIZES.getValue("4x1").first())
        onMain { assertTrue(shown.findViewById<View>(android.R.id.background).performClick()) }
    }

    private fun goHome() {
        shell("input keyevent HOME")
        waitFor("home screen") { !isOpen() }
    }

    @Test
    fun itsIconGoesBackToTheAppThatTheWidgetOpened() {
        openFromTheWidget()
        goHome()
        context.startActivity(context.packageManager.getLaunchIntentForPackage(context.packageName))
        waitFor("app from its icon") { isOpen() }
        assertEquals(listOf(1), tasks.map { checkNotNull(it.taskInfo).numActivities })
    }

    @Test
    fun anAlertStillOpensTheAppWhereItWas() {
        openFromTheWidget()
        onMain { app.model.selectTab(LuachTab.LUACH) }
        goHome()
        // As PhoneAlarms has it: the phone would hand out the widget's own if the two were alike.
        val alert = context.toFront(MainActivity::class.java)
        PendingIntent.getActivity(context, 0, alert, PendingIntent.FLAG_IMMUTABLE).send()
        waitFor("app from the alert") { isOpen() }
        assertEquals(LuachTab.LUACH, onMain { app.model.tab })
        assertEquals(listOf(1), tasks.map { checkNotNull(it.taskInfo).numActivities })
    }

    private fun waitFor(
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
    fun overByHisShitaTheTimeIsStruckThrough() {
        val told = told(OVER, change = { goesByAnEarlierShema() })
        assertTrue(told.face.isOver)
        val over = checkNotNull(told.faces).over
        for (size in SIZES.values.flatten()) {
            val shown = told.shown(size)
            val figure = shown.findViewById<TextView>(R.id.widget_figure)
            assertEquals(told.face.figure, figure.struck, "$size")
            assertEquals("${told.face.figure}, $over", figure.contentDescription, "$size")
            assertTrue(shown.findViewById<View>(R.id.widget_warning).isShownIn(shown), "$size")
            assertEquals(1, shown.texts.count { it.struck.isNotEmpty() }, "$size")
        }
        val open = told(MORNING)
        assertTrue(SIZES.values.flatten().all { size -> open.shown(size).texts.all { it.struck.isEmpty() } })
    }

    private fun View.isShownIn(room: View) = this in room.all

    @Test
    fun theZmanAfterIsStruckThroughOnceItIsOver() {
        val told = told("2027-01-01T09:20", change = { goesByAnEarlierShema() })
        val after = assertNotNull(told.face.after)
        assertTrue(told.face.afterIsOver && !told.face.isOver)
        for (size in SIZES.filterKeys { it != "2x1" }.values.flatten()) {
            val struck = told.shown(size).texts.single { it.struck.isNotEmpty() }
            assertEquals(after.time, struck.struck, "$size")
            assertTrue("${struck.contentDescription}".endsWith(checkNotNull(told.faces).over), "$size")
        }
    }

    @Test
    fun aScreenReaderHearsThatTheZmanBeforeHasPassed() {
        val told = told(MORNING)
        val passed = assertNotNull(told.face.passed)
        for (size in SIZES.filterKeys { it in LARGE }.values.flatten()) {
            val said = told.shown(size).findViewById<View>(R.id.widget_passed_name).contentDescription
            assertEquals("${passed.name} ${passed.time}, Passed", said, "$size")
        }
    }

    @Test
    fun wherePhoneIsLateItDoesNotSayHowLongIsLeft() {
        val told = told(MORNING, showsTimeLeft = false)
        for (size in SIZES.values.flatten()) assertFalse(told.face.chip in told.shown(size).said, "$size")
    }

    @Test
    fun beforeAndroid12ThePicturesCornersAreCut() {
        val sky = skyPicture(null, IntSize(200, 100), null, Density(context), false).asAndroidBitmap()
        sky.cutCorners(radius = 40f)
        val corners = listOf(0 to 0, 199 to 0, 0 to 99, 199 to 99, 8 to 8).map { (x, y) -> sky.getPixel(x, y) }
        assertEquals(setOf(0), corners.toSet())
        assertTrue(listOf(100 to 0, 0 to 50, 20 to 20).all { (x, y) -> sky.getPixel(x, y) != 0 })
    }

    /** Puts the widget on a home screen of the test's own. */
    private fun put(size: SizeF = SIZES.getValue("4x1").first()): Int {
        shell("appwidget grantbind --package ${context.packageName} --user 0")
        val id = host.allocateAppWidgetId()
        val options =
            Bundle().apply {
                putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(size))
            }
        assertTrue(manager.bindAppWidgetIdIfAllowed(id, provider, options))
        return id
    }

    private val manager get() = context.getSystemService(AppWidgetManager::class.java)
    private val provider = ComponentName(context, "app.fortyseah.zmanim.android.widget.NextZmanWidget")

    @AfterTest
    fun takeAway() {
        host.deleteHost()
        change { planAhead() }
    }

    @Test
    fun theMinutesAlarmNeverWakesThePhone() {
        put()
        change { planAhead() }
        val now = Clock.System.now()
        val held = alarms(MINUTE).single()
        assertEquals(HeldAlarm(held.at, Duration.ZERO, wakes = false), held)
        assertEquals(0, held.at.toEpochMilliseconds() % MINUTE_LONG)
        assertTrue((held.at - now) in (-MINUTE_LONG).milliseconds..MINUTE_LONG.milliseconds, "$held at $now")
    }

    @Test
    fun withNoWidgetThereIsNoAlarm() {
        put()
        change { planAhead() }
        assertEquals(1, alarms(MINUTE).size)
        host.deleteHost()
        change { planAhead() }
        assertEquals(emptyList(), alarms(MINUTE))
    }

    @Test
    fun thePickerNamesItInTheAppsLanguage() {
        val provider = manager.installedProviders.single { it.provider == provider }
        assertEquals(R.string.widget_next, provider.activityInfo.labelRes)
        assertEquals(R.string.widget_next_about, provider.descriptionRes)
        val names =
            mapOf(
                "en" to listOf("Next zman", "The next zman, and how long is left"),
                "he" to listOf("הזמן הבא", "הזמן הבא וכמה זמן נשאר"),
                "yi" to listOf("קומענדיגער זמן", "דער קומענדיגער זמן, און וויפיל צייט ס׳איז נאך דא"),
            )
        inEveryLanguage { language ->
            assertEquals(
                names[language],
                listOf(R.string.widget_next, R.string.widget_next_about).map(context::getString),
            )
        }
    }

    /** What the phone holds for the widget [id], as its home screen would draw it. */
    private fun held(id: Int): List<String> = onMain { host.createView(context, id, manager.getAppWidgetInfo(id)).said }

    /** What the widget should say in its first size, by the app's own model. */
    private fun expected(place: Place): Faces =
        onMain {
            composed(app, uses24HourClock = false) {
                app.model.run { checkNotNull(faces(atAGlance(now(), place), place, shitos.chanukah)) }
            }
        }

    @Test
    fun oneTakenAwayWhileTheyAreDrawnDoesNotStopTheOthers() {
        val before = app.model.locations.place
        val (gone, stays) = put() to put()
        try {
            waitFor("first drawing") { listOf(gone, stays).all { held(it).isNotEmpty() } }
            change { model.pickPlace(brooklyn) }
            val atFirst = held(stays)
            context.getSystemService(AlarmManager::class.java).cancel(
                PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(MINUTE).setClassName(context, "app.fortyseah.zmanim.android.widget.MinuteReceiver"),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            assertEquals(emptyList(), alarms(MINUTE))
            val isRead = CompletableDeferred<Unit>()
            runBlocking {
                // The main thread, on which they are composed, is kept busy until the alarm tells that they were read.
                val busy =
                    launch(Dispatchers.Main) {
                        app.model.pickPlace(jerusalem)
                        app.planning?.cancel()
                        runBlocking { isRead.await() }
                    }
                val redraw = async(Dispatchers.Default) { runCatching { app.widgets.redraw() } }
                val hasAlarm =
                    withTimeoutOrNull(5.seconds) {
                        while (alarms(MINUTE).isEmpty()) delay(50.milliseconds)
                        true
                    }
                host.deleteAppWidgetId(gone)
                isRead.complete(Unit)
                busy.join()
                assertNull(redraw.await().exceptionOrNull())
                assertEquals(true, hasAlarm, "the next minute's alarm comes before the drawing")
            }
            assertEquals(1, alarms(MINUTE).size)
            val said = held(stays)
            assertTrue(expected(jerusalem).next.short in said && said != atFirst, "$said, at first $atFirst")
        } finally {
            if (before != null) change { model.pickPlace(before) }
        }
    }

    @Test
    fun whatHeChangesInTheAppIsDrawnAtOnce() {
        val before = app.model.locations.place
        try {
            val id = put()
            // The phone itself asks for the first drawing, which must not pass for one of the app's own.
            waitFor("first drawing") { held(id).isNotEmpty() }
            val shown =
                listOf(brooklyn, jerusalem).map { place ->
                    change { model.pickPlace(place) }
                    val said = held(id)
                    assertTrue(expected(place).next.short in said, "$said")
                    said
                }
            assertTrue(shown[0] != shown[1], "$shown")
        } finally {
            if (before != null) change { model.pickPlace(before) }
        }
    }

    /** Which draws the widgets anew. Without it [change] fails. */
    @Test
    fun aHeightLearnedOrGoneByHasTheAppPlanAhead() {
        val byHeight = app.model.shitos.byHeight
        try {
            // Whichever height the app keeps already, one of the two is new.
            onMain { app.model.learnHeight(jerusalem) }
            change { model.learnHeight(tzfat) }
            change { model.shitos.byHeight = !byHeight }
        } finally {
            change { model.shitos.byHeight = byHeight }
        }
    }

    /** Goes by the Ateret Torah, whose Shema and Tefillah are over while the Gra's are still open. */
    private fun LuachModel.goesByAnEarlierShema() = shitos.pick(ZmanimPreset.of(Authority.ATERET_TORAH.key))

    private companion object {
        const val HOST = 40
        const val MINUTE = "app.fortyseah.zmanim.action.MINUTE"
        const val MINUTE_LONG = 60_000L
        const val MORNING = "2026-12-29T08:40"
        const val OVER = "2026-12-29T09:20"

        /** What sets apart the parts of a line that runs both ways. */
        val marks = Regex("[\u200E\u200F\u202A-\u202E\u2066-\u2069]")

        val LARGE = setOf("4x2", "4x3")

        /** The rooms of so many cells, by Android's own table for a phone held upright and on its side, and the design's. */
        val SIZES =
            mapOf(
                "2x1" to listOf(SizeF(130f, 102f), SizeF(269f, 51f), SizeF(184f, 82f)),
                "4x1" to listOf(SizeF(276f, 102f), SizeF(553f, 51f), SizeF(380f, 82f)),
                "2x2" to listOf(SizeF(130f, 220f), SizeF(269f, 117f), SizeF(184f, 176f)),
                "4x2" to listOf(SizeF(276f, 220f), SizeF(553f, 117f), SizeF(380f, 176f)),
                "4x3" to listOf(SizeF(276f, 338f), SizeF(553f, 183f), SizeF(380f, 302f)),
            )
    }
}
