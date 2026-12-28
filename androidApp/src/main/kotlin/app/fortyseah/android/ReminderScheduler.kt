package app.fortyseah.android

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.content.edit
import androidx.core.os.bundleOf
import app.fortyseah.design.phone.AndroidDisplay
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.text.NotificationText
import app.fortyseah.ui.text.ScheduledNotification
import app.fortyseah.ui.text.backupReminders
import app.fortyseah.ui.text.reminderChannelName
import app.fortyseah.ui.text.reminderDoneLabel
import app.fortyseah.ui.text.scheduledReminders
import app.fortyseah.zmanim.instantIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Each rebuild replaces the last alarms, exact for the hefsek deadline; a daily alarm keeps it rolling. Only
 * request codes are stored: each notification's words ride in its alarm, so nothing about the user is written.
 */
object ReminderScheduler {
    const val ACTION_SHOW = "app.fortyseah.action.SHOW_REMINDER"
    const val ACTION_REBUILD = "app.fortyseah.action.REBUILD_REMINDERS"

    /** The Done button on a bedikah reminder: checks it off without opening the app. */
    const val ACTION_DONE = "app.fortyseah.action.BEDIKAH_DONE"

    /** What a bedikah reminder's Done hands back to `checkOffReminder`; none for the other kinds. */
    const val EXTRA_DONE = "done"
    const val EXTRA_TEXT = "text"
    const val EXTRA_PUBLIC = "public"
    const val EXTRA_ID = "id"

    /** When what the reminder is about is over; none for one that asks her to open the app. */
    private const val EXTRA_ENDS = "ends"
    const val CHANNEL = "reminders"

    private const val PREFS = "alarms"
    private const val CODES = "codes"
    private const val REBUILD_CODE = 1
    private val WINDOW_MS = 10.minutes.inWholeMilliseconds

    private val lock = Mutex()

    suspend fun rebuild(
        context: Context,
        model: AppModel,
    ) = lock.withLock {
        // The model is main-thread only (its zmanim cache is not thread-safe); with the cache warm this is quick.
        val (scheduled, backups) =
            withContext(Dispatchers.Main) {
                scheduledReminders(model, AndroidDisplay(context).uses24HourClock, ReminderSpan.ANDROID) to
                    backupReminders(model, model.reminders.backupsNeeded(context.pausesWhenUnused(), isSamsung))
            }
        withContext(Dispatchers.IO) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.getStringSet(CODES, emptySet()).orEmpty().forEach { code ->
                existing(context, code.toInt(), receiver(context, ACTION_SHOW))?.let { alarms.cancel(it) }
            }

            val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
            val codes = mutableSetOf<String>()

            fun set(
                notification: ScheduledNotification,
                at: Instant,
                ends: Instant? = null,
                exact: Boolean = false,
            ) {
                val code = notification.key.hashCode()
                val intent =
                    receiver(context, ACTION_SHOW)
                        .putExtra(EXTRA_TEXT, notification.text.text)
                        .putExtra(EXTRA_PUBLIC, notification.text.public)
                        .putExtra(EXTRA_ID, code)
                ends?.let { intent.putExtra(EXTRA_ENDS, it.toEpochMilliseconds()) }
                notification.done?.let { intent.putExtra(EXTRA_DONE, bundleOf(*it.toList().toTypedArray())) }
                val operation = broadcast(context, code, intent)
                val millis = at.toEpochMilliseconds()
                if (exact && exactAllowed) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, operation)
                } else {
                    alarms.setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW_MS, operation)
                }
                codes += code.toString()
            }
            scheduled.forEach { set(it, it.reminder.at, it.reminder.ends, it.reminder.exact) }
            backups.forEach { set(it, it.at.instantIn(TimeZoneContext.System.currentTimeZone())) }
            prefs.edit { putStringSet(CODES, codes) }

            // Roll the schedule forward once a day.
            val again = broadcast(context, REBUILD_CODE, receiver(context, ACTION_REBUILD))
            alarms.set(AlarmManager.RTC, System.currentTimeMillis() + AlarmManager.INTERVAL_DAY, again)
        }
    }

    /**
     * Posts one reminder: private, with a public version that says only "Reminder", "Shabbos" or "Yom Tov". A sleeping
     * phone can hold an [alarm] for hours, so one that comes too late shows nothing.
     */
    suspend fun show(
        context: Context,
        model: AppModel,
        alarm: Intent,
    ) {
        val ends = alarm.getLongExtra(EXTRA_ENDS, Long.MAX_VALUE)
        if (!withContext(Dispatchers.Main) { model.reminders.mayRemind(Instant.fromEpochMilliseconds(ends)) }) return
        val id = alarm.getIntExtra(EXTRA_ID, 0)
        val words =
            NotificationText(alarm.getStringExtra(EXTRA_TEXT).orEmpty(), alarm.getStringExtra(EXTRA_PUBLIC).orEmpty())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                reminderChannelName(),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                setShowBadge(false)
            },
        )
        val open =
            PendingIntent.getActivity(
                context,
                0,
                context.toFront(),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val publicVersion = withAppIcon(context).setContentTitle(words.public).build()
        val notification =
            withAppIcon(context)
                .setContentTitle(words.title)
                .apply { if (words.body.isNotEmpty()) setContentText(words.body) }
                .setStyle(Notification.BigTextStyle().bigText(words.text))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .apply { if (alarm.hasExtra(EXTRA_DONE)) addAction(doneAction(context, alarm)) }
                .build()
        manager.notify(id, notification)
    }

    /** A notification with the app icon's letters on its violet. */
    private fun withAppIcon(context: Context) =
        Notification
            .Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(context.getColor(R.color.notification))

    /** Done on a bedikah reminder: the [alarm]'s bedikah, day and notification, back to [ReminderReceiver]. */
    private suspend fun doneAction(
        context: Context,
        alarm: Intent,
    ): Notification.Action {
        val done = broadcast(context, alarm.getIntExtra(EXTRA_ID, 0), Intent(alarm).setAction(ACTION_DONE))
        val icon = Icon.createWithResource(context, R.drawable.ic_stat_reminder)
        return Notification.Action.Builder(icon, reminderDoneLabel(), done).build()
    }

    private fun receiver(
        context: Context,
        action: String,
    ) = Intent(context, ReminderReceiver::class.java).setAction(action)

    private fun broadcast(
        context: Context,
        code: Int,
        intent: Intent,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** The alarm set earlier with [code], if any. */
    private fun existing(
        context: Context,
        code: Int,
        intent: Intent,
    ): PendingIntent? =
        PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
}
