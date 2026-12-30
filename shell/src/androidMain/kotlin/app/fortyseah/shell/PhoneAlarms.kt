package app.fortyseah.shell

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.annotation.ColorRes
import androidx.core.content.edit
import app.fortyseah.zmanim.instantIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * An app's own names for its alarms, and the look of its notifications. The names of a released app never change: an
 * update finds by them the alarms that the version before it set.
 */
class AlarmStyle(
    val receiver: Class<out AlarmReceiver>,
    /** The action that shows a notification, the one that plans ahead again, and its button's; null without one. */
    val show: String,
    val renew: String,
    val button: String?,
    val channel: String,
    /** Read as each notification shows, as an app may let its icon be changed. */
    val icon: (Context) -> Int,
    @param:ColorRes val color: Int,
    /** A locked phone shows only [NotificationText.public]; else it shows them whole. */
    val isPrivate: Boolean,
    /** One goes from the phone by itself when what it is about is over, and not only when it is opened or swiped away. */
    val leavesWhenOver: Boolean,
    /** What a tap opens. */
    val open: (Context) -> Intent,
)

/**
 * An app's alarms and the notifications they show. Only request codes are stored: each notification's words ride in its
 * alarm, so nothing about the user is written.
 */
class PhoneAlarms(
    private val context: Context,
    internal val style: AlarmStyle,
) {
    private val manager = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val prefs by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val lock = Mutex()

    /** Whether the phone lets the app set an alarm for an exact moment. */
    internal val exactAllowed: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    /** The app's notifications and its one channel are both on. */
    internal val mayNotify: Boolean
        get() {
            val importance = notifications.getNotificationChannel(style.channel)?.importance
            return notifications.areNotificationsEnabled() && importance != NotificationManager.IMPORTANCE_NONE
        }

    /**
     * Sets [ahead], asked on the main thread, in place of the last alarms; a daily alarm keeps it rolling. One already
     * due comes now if its alarm was lost, as when the phone was off, but not if it is new or has shown.
     */
    suspend fun replace(ahead: suspend () -> List<PhoneNotification>) =
        lock.withLock {
            val now = Clock.System.now()
            val planned = withContext(Dispatchers.Main) { ahead() }.associateBy { "${it.code}" }
            withContext(Dispatchers.IO) {
                val before = codes(CODES)
                before.forEach { code -> held(code.toInt())?.let { manager.cancel(it) } }
                val shown = codes(SHOWN) intersect planned.keys
                val toSet = (planned - shown).filter { (code, one) -> one.moment > now || code in before }
                val exactAllowed = exactAllowed
                toSet.values.forEach { set(it, exactAllowed) }
                prefs.edit {
                    putStringSet(CODES, toSet.keys)
                    putStringSet(SHOWN, shown.ifEmpty { null })
                }

                // Roll the schedule forward once a day.
                val again = broadcast(RENEW_CODE, receiver(style.renew))
                manager.set(AlarmManager.RTC, System.currentTimeMillis() + AlarmManager.INTERVAL_DAY, again)
            }
        }

    private fun set(
        notification: PhoneNotification,
        exactAllowed: Boolean,
    ) {
        val at = notification.moment
        val operation = broadcast(notification.code, alarm(notification))
        val window = notification.timing.window(at, Clock.System.now(), exactAllowed, notification.notBefore)
        if (window == null) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), operation)
        } else {
            // Android takes a window of no length for an exact moment, which it does not allow here.
            val length = (window.endExclusive - window.start).inWholeMilliseconds.coerceAtLeast(1)
            manager.setWindow(AlarmManager.RTC_WAKEUP, window.start.toEpochMilliseconds(), length, operation)
        }
    }

    /** What the alarm of [notification] hands [AlarmReceiver], and it to [show]. */
    internal fun alarm(notification: PhoneNotification): Intent =
        receiver(style.show)
            .putExtra(EXTRA_TEXT, notification.text.text)
            .putExtra(EXTRA_PUBLIC, notification.text.public)
            .putExtra(EXTRA_ID, notification.code)
            .apply {
                notification.until?.let { putExtra(EXTRA_UNTIL, it.toEpochMilliseconds()) }
                notification.button?.let { values ->
                    // By hand: androidx's bundleOf is deprecated in favor of this.
                    putExtra(EXTRA_BUTTON, Bundle().apply { values.forEach(::putString) })
                }
                if (notification.timing == NotificationTiming.EXACT_OR_EARLIER) putExtra(EXTRA_ONCE, true)
            }

    /** Posts the notification of an [alarm] that went off. */
    internal suspend fun show(
        alarm: Intent,
        channelName: String,
        buttonLabel: String?,
    ) {
        val id = alarm.getIntExtra(EXTRA_ID, 0)
        if (alarm.getBooleanExtra(EXTRA_ONCE, false) && !isFirst("$id")) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val words =
            NotificationText(alarm.getStringExtra(EXTRA_TEXT).orEmpty(), alarm.getStringExtra(EXTRA_PUBLIC).orEmpty())
        val isPrivate = style.isPrivate
        val visibility = if (isPrivate) Notification.VISIBILITY_PRIVATE else Notification.VISIBILITY_PUBLIC
        notifications.createNotificationChannel(
            NotificationChannel(style.channel, channelName, NotificationManager.IMPORTANCE_DEFAULT).apply {
                lockscreenVisibility = visibility
                setShowBadge(false)
            },
        )
        val open = PendingIntent.getActivity(context, 0, style.open(context), PendingIntent.FLAG_IMMUTABLE)
        val leaves = alarm.until?.takeIf { style.leavesWhenOver }
        val notification =
            withAppIcon()
                .setContentTitle(words.title)
                .apply { if (words.body.isNotEmpty()) setContentText(words.body) }
                // Opened, the whole text without the title, which would repeat it and which Android may cut short.
                .setStyle(Notification.BigTextStyle().setBigContentTitle("").bigText(words.text))
                .setVisibility(visibility)
                .apply { if (isPrivate) setPublicVersion(withAppIcon().setContentTitle(words.public).build()) }
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .apply { leaves?.let { setTimeoutAfter(it.fromNow()) } }
                .apply { if (alarm.hasExtra(EXTRA_BUTTON)) addAction(button(alarm, id, buttonLabel)) }
                .build()
        notifications.notify(id, notification)
    }

    /**
     * Whether [code] shows for the first time, and keeps that it did: [replace] sets one that is due again until then,
     * also while its alarm is on its way.
     */
    private suspend fun isFirst(code: String): Boolean =
        lock.withLock {
            val shown = codes(SHOWN)
            if (code !in shown) prefs.edit { putStringSet(SHOWN, shown + code) }
            code !in shown
        }

    private fun withAppIcon() =
        Notification
            .Builder(context, style.channel)
            .setSmallIcon(style.icon(context))
            .setColor(context.getColor(style.color))

    /** The notification's button: the [alarm]'s own values and notification, back to [AlarmReceiver]. */
    private fun button(
        alarm: Intent,
        id: Int,
        label: String?,
    ): Notification.Action {
        val pressed = broadcast(id, Intent(alarm).setAction(style.button))
        return Notification.Action.Builder(null, label, pressed).build()
    }

    private val PhoneNotification.code: Int get() = key.hashCode()

    private val PhoneNotification.moment: Instant
        get() =
            when (val time = at) {
                is NotificationTime.At -> time.instant
                is NotificationTime.OnPhoneClock -> time.time.instantIn(TimeZoneContext.System.currentTimeZone())
            }

    /** In milliseconds, and never none, which Android takes for no end. */
    private fun Instant.fromNow(): Long = (this - Clock.System.now()).inWholeMilliseconds.coerceAtLeast(1)

    private fun codes(kept: String): Set<String> = prefs.getStringSet(kept, null).orEmpty()

    private fun receiver(action: String) = Intent(context, style.receiver).setAction(action)

    private fun broadcast(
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
    private fun held(code: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            code,
            receiver(style.show),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Released under these names: an alarm set by the version before an update still has them. */
    internal companion object {
        const val EXTRA_BUTTON = "done"
        const val EXTRA_ID = "id"
        private const val EXTRA_UNTIL = "ends"
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_PUBLIC = "public"
        private const val EXTRA_ONCE = "once"

        private const val PREFS = "alarms"
        private const val CODES = "codes"
        private const val SHOWN = "shown"
        private const val RENEW_CODE = 1

        /** When what an alarm is about is over; null for one that is never too late. */
        val Intent.until: Instant?
            get() = if (hasExtra(EXTRA_UNTIL)) Instant.fromEpochMilliseconds(getLongExtra(EXTRA_UNTIL, 0)) else null
    }
}
