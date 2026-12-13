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
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.text.reminderChannelName
import app.fortyseah.ui.text.reminderDoneLabel
import app.fortyseah.ui.text.reminderText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The phone's side of the rolling reminder schedule. Every rebuild cancels the alarms it set last time and sets
 * the shared schedule's alarms afresh: exact for the hefsek deadline, within a few minutes for the rest. A daily
 * alarm rebuilds it again, so the schedule keeps rolling forward even when the app is not opened.
 *
 * Only alarm request codes are kept (in [PREFS]); the words of each notification ride in its alarm, so nothing
 * about the user is written anywhere new.
 */
object ReminderScheduler {
    const val ACTION_SHOW = "app.fortyseah.action.SHOW_REMINDER"
    const val ACTION_REBUILD = "app.fortyseah.action.REBUILD_REMINDERS"

    /** The Done button on a bedikah reminder: checks it off without opening the app. */
    const val ACTION_DONE = "app.fortyseah.action.BEDIKAH_DONE"

    /** The bedikah a reminder is about, by its stored name, and its day; none for the other kinds. */
    const val EXTRA_SLOT = "slot"
    const val EXTRA_DAY = "day"
    const val EXTRA_TEXT = "text"
    const val EXTRA_PUBLIC = "public"
    const val EXTRA_ID = "id"
    const val CHANNEL = "reminders"

    private const val PREFS = "alarms"
    private const val CODES = "codes"
    private const val REBUILD_CODE = 1
    private const val WINDOW_MS = 10 * 60 * 1000L
    private const val DAY_MS = 24 * 60 * 60 * 1000L

    private val lock = Mutex()

    suspend fun rebuild(
        context: Context,
        model: AppModel,
    ) = lock.withLock {
        // The model is main-thread only (its zmanim cache is not thread-safe); with the cache warm this is quick.
        val (reminders, words, tz) =
            withContext(Dispatchers.Main) {
                Triple(
                    model.reminders(),
                    model.notificationPrefs(),
                    model.place()?.timeZone ?: TimeZone.currentSystemDefault(),
                )
            }
        withContext(Dispatchers.IO) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.getStringSet(CODES, emptySet()).orEmpty().forEach { code ->
                pending(context, code.toInt(), Intent(context, ReminderReceiver::class.java).setAction(ACTION_SHOW))
                    ?.let { alarms.cancel(it) }
            }

            val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
            val uses24HourClock = context.phoneUses24HourClock()
            val codes = mutableSetOf<String>()
            reminders.forEach { reminder ->
                val text = reminderText(reminder, words, tz, uses24HourClock)
                val code = reminder.key.hashCode()
                val intent =
                    Intent(context, ReminderReceiver::class.java)
                        .setAction(ACTION_SHOW)
                        .putExtra(EXTRA_TEXT, text.text)
                        .putExtra(EXTRA_PUBLIC, text.public)
                        .putExtra(EXTRA_ID, code)
                reminder.bedikahSlot?.let { slot ->
                    val day = reminder.at.toLocalDateTime(tz).date
                    intent.putExtra(EXTRA_SLOT, slot.key).putExtra(EXTRA_DAY, day.toString())
                }
                val operation =
                    PendingIntent.getBroadcast(
                        context,
                        code,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                val at = reminder.at.toEpochMilliseconds()
                if (reminder.exact && exactAllowed) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
                } else {
                    alarms.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MS, operation)
                }
                codes += code.toString()
            }
            prefs.edit().putStringSet(CODES, codes).apply()

            // Roll the schedule forward once a day.
            val again =
                PendingIntent.getBroadcast(
                    context,
                    REBUILD_CODE,
                    Intent(context, ReminderReceiver::class.java).setAction(ACTION_REBUILD),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            alarms.set(AlarmManager.RTC, Clock.System.now().toEpochMilliseconds() + DAY_MS, again)
        }
    }

    /**
     * Posts one reminder: private, with a public version that says only "Reminder", "Shabbos" or "Yom Tov". A
     * bedikah reminder (its [alarm] names the bedikah) has a Done button, on the private version only.
     */
    suspend fun show(
        context: Context,
        alarm: Intent,
    ) {
        val id = alarm.getIntExtra(EXTRA_ID, 0)
        val text = alarm.getStringExtra(EXTRA_TEXT).orEmpty()
        val public = alarm.getStringExtra(EXTRA_PUBLIC).orEmpty()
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
                Intent(
                    context,
                    MainActivity::class.java,
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val lines = text.lines()
        val publicVersion =
            Notification
                .Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setContentTitle(public)
                .build()
        val notification =
            Notification
                .Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setContentTitle(lines.first())
                .apply { if (lines.size > 1) setContentText(lines.drop(1).joinToString(" ")) }
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .apply { if (alarm.getStringExtra(EXTRA_SLOT) != null) addAction(doneAction(context, alarm)) }
                .build()
        manager.notify(id, notification)
    }

    /** Done on a bedikah reminder: the [alarm]'s bedikah, day and notification, back to [ReminderReceiver]. */
    private suspend fun doneAction(
        context: Context,
        alarm: Intent,
    ): Notification.Action {
        val done =
            PendingIntent.getBroadcast(
                context,
                alarm.getIntExtra(EXTRA_ID, 0),
                Intent(alarm).setAction(ACTION_DONE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val icon = Icon.createWithResource(context, R.drawable.ic_stat_reminder)
        return Notification.Action.Builder(icon, reminderDoneLabel(), done).build()
    }

    private fun pending(
        context: Context,
        code: Int,
        intent: Intent,
    ): PendingIntent? =
        PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
}
