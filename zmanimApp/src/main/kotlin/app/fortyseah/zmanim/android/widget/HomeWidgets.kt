package app.fortyseah.zmanim.android.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.AlarmManagerCompat
import androidx.core.widget.updateAppWidget
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.luach.ui.widget.faces
import app.fortyseah.luach.ui.widget.noPlaceFace
import app.fortyseah.zmanim.android.ZmanimApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** The app's widgets that are on his home screen, as the phone holds them. */
internal class HomeWidgets(
    private val app: ZmanimApplication,
) {
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val lock = Mutex()

    /** Draws them all, or the [resized] one, and sets the next minute's alarm while there is one. */
    suspend fun redraw(resized: Int? = null) =
        lock.withLock {
            // A phone without a home screen has no manager.
            val manager = app.getSystemService(AppWidgetManager::class.java) ?: return@withLock
            val shown = WIDGETS.associateWith { manager.getAppWidgetIds(ComponentName(app, it.javaClass)) }
            if (shown.values.all { it.isEmpty() }) return@withLock alarms.cancel(minute)
            val isExact = AlarmManagerCompat.canScheduleExactAlarms(alarms)
            // Before the drawing, so that one that fails does not end them all.
            wakeNextMinute(isExact)
            val drawing = withContext(Dispatchers.Main) { drawing(isExact) }
            for ((widget, ids) in shown) {
                ids.filter { resized == null || it == resized }.forEach { id ->
                    manager.draw(id) { widget.views(drawing, it) }
                }
            }
        }

    /** Draws the widget [id], unless he has just taken it away, which the library does not allow for. */
    private fun AppWidgetManager.draw(
        id: Int,
        views: (Spot) -> RemoteViews,
    ) {
        var nth = 0
        try {
            updateAppWidget(id) { views(Spot(id, nth++, it.toSizeF())) }
        } catch (failure: RuntimeException) {
            if (getAppWidgetInfo(id) != null) throw failure
        }
    }

    /** What they say now. On the main thread, as the model is. */
    private fun drawing(isExact: Boolean): Drawing {
        val model = app.model
        val place = model.locations.place
        val glance = place?.let { model.atAGlance(model.now(), it) }
        return composed(app, AndroidDisplay(app).uses24HourClock) {
            Drawing(
                context = app,
                glance = glance,
                faces = faces(glance, place, model.shitos.chanukah),
                noPlace = noPlaceFace(),
                isRtl = app.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL,
                showsTimeLeft = isExact,
            )
        }
    }

    /** Not to wake a phone that sleeps: it draws them once he wakes it, and until then no one looks. */
    private fun wakeNextMinute(isExact: Boolean) {
        val minute = 1.minutes.inWholeMilliseconds
        val next = (Clock.System.now().toEpochMilliseconds() / minute + 1) * minute
        if (isExact) {
            alarms.setExact(AlarmManager.RTC, next, this.minute)
        } else {
            alarms.set(AlarmManager.RTC, next, this.minute)
        }
    }

    private val minute: PendingIntent by lazy {
        val intent = Intent(app, MinuteReceiver::class.java).setAction(MINUTE)
        PendingIntent.getBroadcast(app, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object {
        const val MINUTE = "app.fortyseah.zmanim.action.MINUTE"
        val WIDGETS = listOf(NextZmanWidget(), DayZmanimWidget(), ShabbosWidget())
    }
}

/** Where a widget is drawn: the [id] it has on his home screen, which shows it in one of some sizes, this the [nth]. */
internal class Spot(
    val id: Int,
    val nth: Int,
    /** In dp. */
    val size: SizeF,
)

/** One of the app's widgets. Its class's name never changes, as the phone keeps it. */
abstract class HomeWidget : AppWidgetProvider() {
    /** How it looks in [spot]. */
    internal abstract fun views(
        drawing: Drawing,
        spot: Spot,
    ): RemoteViews

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) = redraw(context)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        options: Bundle,
    ) = redraw(context, resized = id)

    override fun onDisabled(context: Context) = redraw(context)
}
