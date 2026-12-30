package app.fortyseah.zmanim.android

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.util.SizeF
import android.view.View
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.drawable.toBitmap
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.widget.Faces
import app.fortyseah.luach.ui.widget.skyPicture
import app.fortyseah.places.Place
import app.fortyseah.shell.toFront
import app.fortyseah.testing.HeldAlarm
import app.fortyseah.testing.LEADING_MATTERS
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.zmanim.android.widget.Drawing
import app.fortyseah.zmanim.android.widget.NextZmanWidget
import app.fortyseah.zmanim.android.widget.cutCorners
import app.fortyseah.zmanim.android.widget.draw
import app.fortyseah.zmanim.android.widget.drawing
import app.fortyseah.zmanim.android.widget.eachMinuteIsOnTime
import app.fortyseah.zmanim.roundedEarlier
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The widget of the next zman, as a home screen draws it, and the app that keeps it and the others right. */
class NextZmanWidgetTest : WidgetPhoneTest("NextZmanWidget", NextZmanWidget(), "4x1", "2x1", "2x2", "4x2", "4x3") {
    override val textIds = listOf(R.string.widget_next, R.string.widget_next_about)
    override val textsIn =
        mapOf(
            ENGLISH to listOf("Next zman", "The next zman, and how long is left"),
            "he" to listOf("הזמן הבא", "הזמן הבא וכמה זמן נשאר"),
            "yi" to listOf("קומענדיגער זמן", "דער קומענדיגער זמן, און וויפיל צייט ס׳איז נאך דא"),
        )

    override val firstText = R.id.widget_name

    private val Told.face get() = checkNotNull(faces).next

    override fun mayHaveCity(size: SizeF) = size.height >= Drawing.ONE_ROW && size.width >= Drawing.NARROW

    /** The sky of the widget has the day's arc on it. */
    private fun Told.hasArc(size: SizeF): Boolean = !shown(size).hasPlainSky(checkNotNull(glance).today)

    @Test
    fun itSaysWhatTodaySays() =
        inEveryLanguage { language, _ ->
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
                // The narrowest has no room for it with the word that it has passed.
                val hasPassed = cells in LARGE && size.width > 276f
                assertEquals(
                    hasPassed,
                    passed.said.oneSpaced in shown.said.map { it.oneSpaced },
                    "passed, in $cells, $size: $all",
                )
                val isUpright = size.width / size.height < 3
                val arc = cells in LARGE
                if (isUpright || !arc) assertEquals(arc, told.hasArc(size), "the arc, in $cells, $size")
            }
        }
    }

    /** Its short name is all that a small widget says of it. */
    @Test
    fun itSaysWhichEndOfAFastItsTimeIs() =
        inEveryLanguage { language, isRtl ->
            val both = listOf("2027-03-21T21:15", "2027-03-22T11:00").map { told(it, isRtl) }
            for (size in sizes) {
                val names = both.map { "${it.shown(size).findViewById<TextView>(R.id.widget_name).text}" }
                assertEquals(both.map { it.face.words }, names, "$size in $language")
                assertEquals(2, names.distinct().size, "$size in $language")
            }
        }

    @Test
    fun theZmanBeforeIsPalerAndHasTheWordForIt() =
        inEveryLanguage { language, isRtl ->
            atEveryTextSize { scale, scaled ->
                for (now in LEADING_MATTERS.keys) {
                    val told = told(now, isRtl, context = scaled)
                    for (size in rooms.filterKeys { it in LARGE }.values.flatten()) {
                        val shown = told.shown(size, scaled)
                        // Where it has no room for the word, it is not there.
                        val passed = shown.texts.singleOrNull { it.id == R.id.widget_passed_name } ?: continue
                        val at = "$now, $size in $language at $scale: ${passed.text}"
                        assertTrue(checkNotNull(told.faces).passed in passed.text.oneSpaced, at)
                        // On the line of its time.
                        val ofTime = listOf(passed.text.indexOfFirst(Char::isDigit), passed.text.lastIndex)
                        assertEquals(1, ofTime.map(passed.layout::getLineForOffset).distinct().size, at)
                        assertEquals(told.face.ink.muted, passed.currentTextColor, at)
                    }
                }
            }
        }

    @Test
    fun howLongIsLeftIsNeverWrittenLargerThanTheName() =
        inEveryLanguage { language, isRtl ->
            atEveryTextSize { scale, scaled ->
                val told = told(MORNING, isRtl, context = scaled)
                for (size in sizes) {
                    val shown = told.shown(size, scaled)
                    val (left, name) =
                        listOf(R.id.widget_left, R.id.widget_name).map { shown.findViewById<TextView>(it).textSize }
                    // A pill that got smaller leaves the time more width, and it may then take a little of the name's height.
                    assertTrue(left < name + told.drawing.pixels(1f), "$size in $language at $scale: $left, $name")
                }
            }
        }

    @Test
    fun howLongIsLeftIsUnderTheArcBesideTheName() =
        inEveryLanguage { language, isRtl ->
            atEveryTextSize { scale, scaled ->
                val told = told(MORNING, isRtl, context = scaled)
                val size = SizeF(380f, 176f)
                assertTrue(told.hasArc(size))
                val room = told.shown(size, scaled)
                val top = room.findViewById<View>(R.id.widget_pill).upTo(room).sumOf { it.top }
                // Where skyPicture draws the ground that the sun rises from.
                val ground =
                    told.drawing.pixels(R.dimen.widget_edge) + 0.78f * told.drawing.pixels(R.dimen.widget_arc_height)
                assertTrue(top > ground, "$language at $scale: $top, $ground")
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
        inEveryLanguage { language, isRtl ->
            atEveryTextSize { scale, scaled ->
                for (now in LEADING_MATTERS.keys) {
                    val told = told(now, isRtl, context = scaled)
                    for (size in sizes) {
                        val room = told.shown(size, scaled)
                        for ((picture, text) in pictures) {
                            val its = room.all.find { it.id == picture }?.middleIn(room) ?: continue
                            val texts = room.findViewById<TextView>(text).written(room).centerY()
                            val at = "$now, $size in $language at $scale"
                            assertTrue(abs(its - texts) <= told.drawing.pixels(1f), "$at: $its, $texts")
                        }
                    }
                }
            }
        }
    }

    /** How far down in [room] the middle of what it shows is. */
    private fun View.middleIn(room: View): Int = upTo(room).sumOf { it.top } + (paddingTop + height - paddingBottom) / 2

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
    fun beforeAndroid12ThePicturesCornersAreCut() {
        val sky = skyPicture(null, IntSize(200, 100), null, Density(context), false).asAndroidBitmap()
        sky.cutCorners(radius = 40f, isWhole = true)
        assertEquals(setOf(0), (sky.corners + sky.getPixel(8, 8)).toSet())
        assertTrue(listOf(100 to 0, 0 to 50, 20 to 20).all { (x, y) -> sky.getPixel(x, y) != 0 })
    }

    @Test
    fun theMinutesAlarmNeverWakesThePhone() {
        put()
        change { planAhead() }
        val now = Clock.System.now()
        val (minute, later) = alarms(MINUTE)
        assertEquals(HeldAlarm(minute.at, Duration.ZERO, wakes = false), minute)
        assertEquals(minute.at.roundedEarlier(), minute.at)
        assertTrue((minute.at - now) in -1.minutes..1.minutes, "$minute at $now")
        // It stays when the phone drops all that are exact, as when he takes back his leave for them.
        assertFalse(later.wakes)
        assertTrue(later.window > Duration.ZERO, "$later")
        assertEquals(10.minutes, later.at - minute.at)
    }

    @Test
    fun theMinutesAlarmDrawsThemAnewAndSetsTheNext() {
        val id = put()
        waitFor("first drawing") { held(id).said.isNotEmpty() }
        manager.updateAppWidget(id, RemoteViews(context.packageName, R.layout.widget_frame))
        assertEquals(emptyList(), held(id).said)
        val minutes = forgetMinutes()
        goOff(minutes.first())
        waitFor("drawing at the minute") { held(id).said.isNotEmpty() }
        assertEquals(2, alarms(MINUTE).size)
    }

    /** Takes the minute's alarm and the later one from the phone. Gives what it would have sent for each. */
    private fun forgetMinutes(): List<PendingIntent> {
        val minute = Intent(MINUTE).setClassName(context, "app.fortyseah.zmanim.android.widget.MinuteReceiver")
        val both = listOf(0, 1).map { assertNotNull(kept(minute, it)) }
        both.forEach(context.getSystemService(AlarmManager::class.java)::cancel)
        assertEquals(emptyList(), alarms(MINUTE))
        return both
    }

    @Test
    fun onceTheLastIsTakenAwayThereIsNoAlarm() {
        val (first, last) = put() to put()
        change { planAhead() }
        host.deleteAppWidgetId(first)
        change { planAhead() }
        assertEquals(2, alarms(MINUTE).size)
        host.deleteAppWidgetId(last)
        waitFor("end of the alarms") { alarms(MINUTE).isEmpty() }
        change { planAhead() }
        assertEquals(emptyList(), alarms(MINUTE))
    }

    @Test
    fun oneMadeLargerIsDrawnForItsNewSize() {
        val id = put()
        waitFor("first drawing") { held(id).said.isNotEmpty() }
        assertFalse(held(id).has(R.id.widget_line))
        val size = rooms.getValue("4x2").first()
        manager.updateAppWidgetOptions(id, options(size))
        waitFor("drawing in $size") { held(id).let { onMain { it.layOut(size) } }.has(R.id.widget_line) }
    }

    /** What the app itself hands to a drawing. */
    @Test
    fun itRunsAsTheAppsLanguageAndSaysHowLongIsLeftWhereThePhoneIsOnTime() =
        keepingHisPlace {
            val id = put()
            inEveryLanguage { language, isRtl ->
                change { model.pickPlace(brooklyn) }
                val shown = held(id).let { onMain { it.layOut(sizes.first()) } }
                val direction = if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                assertEquals(direction, shown.findViewById<View>(android.R.id.background).layoutDirection, language)
                assertEquals(app.alarms.exactAllowed, shown.has(R.id.widget_left), language)
            }
        }

    /** The phone of these tests is always on time, so this is of others. */
    @Test
    fun aMinuteIsOnTimeOnlyWithExactAlarmsAndBeforeAndroid12OnlyWithoutTheBatterySaver() {
        val (before, since) = Build.VERSION_CODES.R to Build.VERSION_CODES.S

        fun onTime(
            exactAllowed: Boolean,
            savesBattery: Boolean,
        ) = listOf(before, since).map { sdk -> eachMinuteIsOnTime(exactAllowed, savesBattery, sdk) }
        assertEquals(listOf(true, true), onTime(exactAllowed = true, savesBattery = false))
        assertEquals(listOf(false, true), onTime(exactAllowed = true, savesBattery = true))
        assertEquals(listOf(false, false), onTime(exactAllowed = false, savesBattery = false))
    }

    @Test
    fun oneThatFailsToBeDrawnDoesNotStopTheApp() {
        val id = put()
        waitFor("first drawing") { held(id).said.isNotEmpty() }
        val before = held(id).said
        manager.draw(id) { error("synthetic") }
        assertEquals(before, held(id).said)
    }

    /** Android refuses a widget whose pictures have more than six bytes for each pixel of the screen. */
    @Test
    fun evenAsLargeAsTheScreenItsPicturesAreNotTooLargeForThePhone() {
        val screen = context.resources.displayMetrics
        val size = SizeF(screen.widthPixels / screen.density, screen.heightPixels / screen.density)
        val told = told(MORNING)
        assertTrue(told.hasArc(size))
        val shown = told.shown(size)
        val sky = onMain { shown.findViewById<ImageView>(R.id.widget_sky).drawable.toBitmap() }
        assertTrue(4 * sky.byteCount < 6 * screen.widthPixels * screen.heightPixels, "${sky.byteCount} for one of four")
    }

    /** Runs [test], which picks other places in the app, and then puts his back. */
    private fun keepingHisPlace(test: () -> Unit) {
        val before = app.model.locations.place
        try {
            test()
        } finally {
            if (before != null) change { model.pickPlace(before) }
        }
    }

    /** What the widget should say in its first size, by the app's own model. */
    private fun expected(place: Place): Faces =
        onMain {
            assertEquals(place, app.model.locations.place)
            checkNotNull(drawing(app, app.model, uses24HourClock = false, isRtl = false, showsTimeLeft = true).faces)
        }

    @Test
    fun oneTakenAwayWhileTheyAreDrawnDoesNotStopTheOthers() =
        keepingHisPlace {
            val (gone, stays) = put() to put()
            waitFor("first drawing") { listOf(gone, stays).all { held(it).said.isNotEmpty() } }
            change { model.pickPlace(brooklyn) }
            val atFirst = held(stays).said
            forgetMinutes()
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
            assertEquals(2, alarms(MINUTE).size)
            val said = held(stays).said
            assertTrue(expected(jerusalem).next.short in said && said != atFirst, "$said, at first $atFirst")
        }

    @Test
    fun whatHeChangesInTheAppIsDrawnAtOnce() =
        keepingHisPlace {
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
        val LARGE = setOf("4x2", "4x3")
    }
}
