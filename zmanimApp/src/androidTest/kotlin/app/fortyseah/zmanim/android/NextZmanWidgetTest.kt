package app.fortyseah.zmanim.android

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.content.res.Configuration
import android.util.SizeF
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.drawable.toBitmap
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.widget.Faces
import app.fortyseah.luach.ui.widget.faces
import app.fortyseah.luach.ui.widget.skyPicture
import app.fortyseah.places.Place
import app.fortyseah.shell.toFront
import app.fortyseah.testing.HeldAlarm
import app.fortyseah.testing.LEADING_MATTERS
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.tzfat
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

/** The widget of the next zman, as a home screen draws it, and the app that keeps it and the others right. */
class NextZmanWidgetTest : WidgetPhoneTest("NextZmanWidget", NextZmanWidget(), "4x1", "2x1", "2x2", "4x2", "4x3") {
    override val textIds = listOf(R.string.widget_next, R.string.widget_next_about)
    override val textsIn =
        mapOf(
            "en" to listOf("Next zman", "The next zman, and how long is left"),
            "he" to listOf("הזמן הבא", "הזמן הבא וכמה זמן נשאר"),
            "yi" to listOf("קומענדיגער זמן", "דער קומענדיגער זמן, און וויפיל צייט ס׳איז נאך דא"),
        )

    private val Told.face get() = checkNotNull(faces).next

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
                for (size in sizes) {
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
        for ((cells, sizes) in rooms) {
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
    fun eachPictureIsLevelWithItsText() {
        val pictures =
            mapOf(
                R.id.widget_icon to R.id.widget_name,
                R.id.widget_after_icon to R.id.widget_after_name,
                R.id.widget_passed_icon to R.id.widget_passed_name,
            )
        val told = told(MORNING)
        for (size in sizes) {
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
            for (size in sizes) {
                val room = told(MORNING, isRtl).shown(size, homeScreen)
                val name = room.findViewById<TextView>(R.id.widget_name)
                val left = name.upTo(room).sumOf { it.left } + name.compoundPaddingLeft
                val line = checkNotNull(name.layout)
                val before = if (isRtl) room.width - left - line.getLineRight(0) else left + line.getLineLeft(0)
                assertTrue(before < room.width / 3, "$size in $language: $before")
            }
        }

    private val tasks get() = context.getSystemService(ActivityManager::class.java).appTasks

    private fun isOpen() =
        onMain { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).isNotEmpty() }

    /** Closes the app, then taps the widget, so that it is the widget that started the app and not the icon. */
    private fun openFromTheWidget() {
        tasks.forEach { it.finishAndRemoveTask() }
        waitFor("end of what was open") { tasks.isEmpty() }
        tap(told(MORNING))
        waitFor("app from the widget") { isOpen() }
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

    @Test
    fun overByHisShitaTheTimeIsStruckThrough() {
        val told = told(OVER, change = { goesByAnEarlierShema() })
        assertTrue(told.face.isOver)
        val over = checkNotNull(told.faces).over
        for (size in sizes) {
            val shown = told.shown(size)
            val figure = shown.findViewById<TextView>(R.id.widget_figure)
            assertEquals(told.face.figure, figure.struck, "$size")
            assertEquals("${told.face.figure}, $over", figure.contentDescription, "$size")
            assertTrue(shown.findViewById<View>(R.id.widget_warning) in shown.all, "$size")
            assertEquals(1, shown.texts.count { it.struck.isNotEmpty() }, "$size")
        }
        val open = told(MORNING)
        assertTrue(sizes.all { size -> open.shown(size).texts.all { it.struck.isEmpty() } })
    }

    @Test
    fun theZmanAfterIsStruckThroughOnceItIsOver() {
        val told = told("2027-01-01T09:20", change = { goesByAnEarlierShema() })
        val after = assertNotNull(told.face.after)
        assertTrue(told.face.afterIsOver && !told.face.isOver)
        for (size in rooms.filterKeys { it != "2x1" }.values.flatten()) {
            val struck = told.shown(size).texts.single { it.struck.isNotEmpty() }
            assertEquals(after.time, struck.struck, "$size")
            assertTrue("${struck.contentDescription}".endsWith(checkNotNull(told.faces).over), "$size")
        }
    }

    @Test
    fun aScreenReaderHearsThatTheZmanBeforeHasPassed() {
        val told = told(MORNING)
        val passed = assertNotNull(told.face.passed)
        for (size in rooms.filterKeys { it in LARGE }.values.flatten()) {
            val said = told.shown(size).findViewById<View>(R.id.widget_passed_name).contentDescription
            assertEquals("${passed.name} ${passed.time}, Passed", said, "$size")
        }
    }

    @Test
    fun wherePhoneIsLateItDoesNotSayHowLongIsLeft() {
        val told = told(MORNING, showsTimeLeft = false)
        for (size in sizes) assertFalse(told.face.chip in told.shown(size).said, "$size")
    }

    @Test
    fun beforeAndroid12ThePicturesCornersAreCut() {
        val sky = skyPicture(null, IntSize(200, 100), null, Density(context), false).asAndroidBitmap()
        sky.cutCorners(radius = 40f)
        val corners = listOf(0 to 0, 199 to 0, 0 to 99, 199 to 99, 8 to 8).map { (x, y) -> sky.getPixel(x, y) }
        assertEquals(setOf(0), corners.toSet())
        assertTrue(listOf(100 to 0, 0 to 50, 20 to 20).all { (x, y) -> sky.getPixel(x, y) != 0 })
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
            waitFor("first drawing") { listOf(gone, stays).all { held(it).said.isNotEmpty() } }
            change { model.pickPlace(brooklyn) }
            val atFirst = held(stays).said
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
            val said = held(stays).said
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
            waitFor("first drawing") { held(id).said.isNotEmpty() }
            val shown =
                listOf(brooklyn, jerusalem).map { place ->
                    change { model.pickPlace(place) }
                    val said = held(id).said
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

    private companion object {
        const val MINUTE = "app.fortyseah.zmanim.action.MINUTE"
        const val MINUTE_LONG = 60_000L
        val LARGE = setOf("4x2", "4x3")
    }
}
