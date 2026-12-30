package app.fortyseah.zmanim.android.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.widget.updateAppWidget
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.zmanim.android.ZmanimApplication
import app.fortyseah.zmanim.roundedEarlier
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
    private val power = app.getSystemService(PowerManager::class.java)
    private val lock = Mutex()

    /** Draws them all, or the [resized] one, and sets the next minute's alarm while there is one. */
    suspend fun redraw(resized: Int? = null) =
        lock.withLock {
            // A phone without a home screen has no manager.
            val manager = app.getSystemService(AppWidgetManager::class.java) ?: return@withLock
            val shown = WIDGETS.associateWith { manager.getAppWidgetIds(ComponentName(app, it.javaClass)) }
            if (shown.values.all { it.isEmpty() }) return@withLock listOf(minute, later).forEach(alarms::cancel)
            // Before the drawing, so that one that fails does not end them all.
            wakeNextMinute()
            val drawing = withContext(Dispatchers.Main) { orReported { drawing() } } ?: return@withLock
            for ((widget, ids) in shown) {
                ids.filter { resized == null || it == resized }.forEach { id ->
                    manager.draw(id) { widget.views(drawing, it) }
                }
            }
        }

    /** On the main thread, as the model is. */
    private fun drawing(): Drawing =
        drawing(
            app,
            app.model,
            AndroidDisplay(app).uses24HourClock,
            isRtl = app.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL,
            showsTimeLeft = eachMinuteIsOnTime(app.alarms.exactAllowed, power.isPowerSaveMode, Build.VERSION.SDK_INT),
        )

    /**
     * Not to wake a phone that sleeps: it draws them once he wakes it, and until then no one looks. When he takes back the
     * leave for exact alarms the phone drops the minute's, but not the [later] one, which is not exact.
     */
    private fun wakeNextMinute() {
        val next = Clock.System.now().roundedEarlier() + 1.minutes
        if (app.alarms.exactAllowed) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC, next.toEpochMilliseconds(), minute)
        } else {
            alarms.set(AlarmManager.RTC, next.toEpochMilliseconds(), minute)
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC, (next + LATER).toEpochMilliseconds(), later)
    }

    private val minute by lazy { wake(code = 0) }

    /** Set further on each minute, so that it comes only where the minute's did not. */
    private val later by lazy { wake(code = 1) }

    private fun wake(code: Int): PendingIntent {
        val intent = Intent(app, MinuteReceiver::class.java).setAction(MINUTE)
        return PendingIntent.getBroadcast(app, code, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        private const val MINUTE = "app.fortyseah.zmanim.action.MINUTE"
        private val LATER = 10.minutes

        /** The app's widgets, in the order the tour shows them. */
        val WIDGETS = listOf(NextZmanWidget(), DayZmanimWidget(), ShabbosWidget())
    }
}

/**
 * Whether the phone tells the app each minute on time, as "in 42 min" would else be wrong. A phone that [savesBattery] lets
 * an app's alarms through once in some minutes, and only from Android 12 on often enough for each minute.
 */
internal fun eachMinuteIsOnTime(
    exactAllowed: Boolean,
    savesBattery: Boolean,
    sdk: Int,
): Boolean = exactAllowed && (sdk >= Build.VERSION_CODES.S || !savesBattery)

/** Draws the widget [id]; one that he has just taken away fails, as the library does not allow for it. */
internal fun AppWidgetManager.draw(
    id: Int,
    views: (Spot) -> RemoteViews,
) {
    var nth = 0
    orReported({ getAppWidgetInfo(id) != null }) { updateAppWidget(id) { views(Spot(id, nth++, it.toSizeF())) } }
}

/**
 * What [draws] gives, or null where it fails, so that the app and its other widgets go on. The phone's log has where it
 * [matters], without the failure's own message, which could name what is his.
 */
private fun <T> orReported(
    matters: () -> Boolean = { true },
    draws: () -> T,
): T? =
    try {
        draws()
    } catch (failure: RuntimeException) {
        if (matters()) Log.e("Widgets", "Not drawn: ${failure::class.simpleName} ${failure.stackTrace.firstOrNull()}")
        null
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
