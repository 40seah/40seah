package app.fortyseah.ui

import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.Reminders
import app.fortyseah.ui.text.NotificationText
import app.fortyseah.ui.text.backupReminders
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.reminderDoneLabel
import app.fortyseah.ui.text.scheduledReminders
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.toNSDateComponents
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIBackgroundTaskInvalid
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionProvidesAppNotificationSettings
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionAuthenticationRequired
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNNotificationTrigger
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/**
 * Local notifications. iOS shows them while the app is closed but wakes it for none, so the whole schedule is set
 * ahead each time the app leaves the screen (ADR 0040).
 */
internal object IosReminders {
    private const val DONE = "done"

    private val center get() = UNUserNotificationCenter.currentNotificationCenter()
    private val scope = MainScope()
    private val lock = Mutex()
    private lateinit var model: AppModel

    // Kotlin/Native cannot make a singleton of an Objective-C class; iOS holds its delegate weakly.
    private val events = NotificationEvents()

    /** Whether iOS lets the app notify, null until it answers; read again whenever the app comes to the front. */
    var allowed: Boolean? = null
        private set

    /** Before launch ends, so a Done tapped while the app was closed reaches [NotificationEvents]. */
    fun start(model: AppModel) {
        this.model = model
        center.delegate = events
        refreshAllowed()
    }

    fun refreshAllowed() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            val lets =
                status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional ||
                    status == UNAuthorizationStatusEphemeral
            // Allowed before the link to the app's settings was asked for: asking again shows no prompt.
            if (lets && settings.providesAppNotificationSettings == false) authorize {}
            scope.launch {
                allowed = lets
                model.platformChanged()
            }
        }
    }

    /** Asks for notifications, and for the link to the app's own settings on its notification page in Settings. */
    private fun authorize(onAnswer: () -> Unit) =
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or
                UNAuthorizationOptionProvidesAppNotificationSettings,
        ) { _, _ -> onAnswer() }

    /** The phone's prompt the first time; after a refusal, only the app's page in Settings can allow them. */
    fun request() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            when (settings?.authorizationStatus) {
                UNAuthorizationStatusNotDetermined -> {
                    authorize {
                        scope.launch {
                            refreshAllowed()
                            rebuild()
                        }
                    }
                }

                UNAuthorizationStatusDenied -> {
                    scope.launch { openSettings(UIApplicationOpenNotificationSettingsURLString) }
                }
            }
        }
    }

    /** Replaces every scheduled notification with the current schedule; iOS lets it finish in the background. */
    fun rebuild() {
        val app = UIApplication.sharedApplication
        var task = UIBackgroundTaskInvalid
        task = app.beginBackgroundTaskWithExpirationHandler { app.endBackgroundTask(task) }
        scope.launch {
            try {
                rebuildNow()
            } finally {
                app.endBackgroundTask(task)
            }
        }
    }

    private suspend fun rebuildNow() =
        lock.withLock {
            val now = model.now()
            // A trigger must be at least a moment away.
            val reminders =
                scheduledReminders(model, phoneUses24HourClock(), Reminders.IPHONE_DAYS, Reminders.IPHONE_REMINDERS)
                    .filter { it.reminder.at - now >= 1.seconds }
                    .map { (reminder, text, done) ->
                        val seconds = (reminder.at - now).toDouble(DurationUnit.SECONDS)
                        val trigger =
                            UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                                seconds,
                                repeats = false,
                            )
                        Planned(reminder.key, text, trigger, done)
                    }
            // By the phone's own clock, so in another time zone too none comes on Shabbos.
            val backups =
                backupReminders(model, setOf(BackupReminders.IPHONE)).map { backup ->
                    val time =
                        backup.at.date.toNSDateComponents().apply {
                            // The time by hand: LocalDateTime's own conversion adds nanoseconds, which a trigger would match.
                            hour = backup.at.hour.toLong()
                            minute = backup.at.minute.toLong()
                            // Or iOS would read the year by the calendar the phone uses.
                            calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
                        }
                    val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(time, repeats = false)
                    Planned(backup.key, backup.text, trigger)
                }
            val upcoming = reminders + backups
            val done =
                UNNotificationAction.actionWithIdentifier(
                    DONE,
                    reminderDoneLabel(),
                    UNNotificationActionOptionAuthenticationRequired,
                )
            // Locked, iOS shows only the app's name and the category's placeholder, unless previews are set to Always.
            val categories =
                upcoming.distinctBy { it.category }.map {
                    val actions = if (it.done == null) emptyList() else listOf(done)
                    UNNotificationCategory.categoryWithIdentifier(
                        it.category,
                        actions,
                        emptyList<Any>(),
                        it.text.public,
                        0u,
                    )
                }
            center.setNotificationCategories(categories.toSet())
            center.removeAllPendingNotificationRequests()
            upcoming.forEach { planned ->
                val content =
                    UNMutableNotificationContent().apply {
                        setTitle(planned.text.title)
                        setBody(planned.text.body)
                        setSound(UNNotificationSound.defaultSound)
                        setCategoryIdentifier(planned.category)
                        planned.done?.let { setUserInfo(it.toMap<Any?, Any?>()) }
                    }
                center.addNotificationRequest(
                    UNNotificationRequest.requestWithIdentifier(planned.key, content, planned.trigger),
                    withCompletionHandler = null,
                )
            }
        }

    /** One notification to set ahead; [done] as in `ScheduledReminder`. */
    private class Planned(
        val key: String,
        val text: NotificationText,
        val trigger: UNNotificationTrigger,
        val done: Map<String, String>? = null,
    ) {
        /** One for each lock-screen word ("Reminder", "Shabbat", "Yom Tov"), and for each with Done. */
        val category: String get() = (if (done == null) "reminder:" else "bedikah:") + text.public
    }

    /** The notification center's calls: a reminder comes while the app is open, Done or the link in Settings is tapped. */
    private class NotificationEvents :
        NSObject(),
        UNUserNotificationCenterDelegateProtocol {
        /** With the app open, a reminder shows as a banner as it would on any other screen. */
        @ObjCSignatureOverride
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
        ) {
            withCompletionHandler(
                UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or
                    UNNotificationPresentationOptionSound,
            )
        }

        /** The link on the app's notification page in Settings, or under one of its notifications. */
        @ObjCSignatureOverride
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            openSettingsForNotification: UNNotification?,
        ) = model.open(Card(CardKind.NOTIFICATIONS))

        /** Done on a bedikah reminder checks it off without opening the app. */
        @ObjCSignatureOverride
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            val request = didReceiveNotificationResponse.notification.request
            scope.launch {
                if (didReceiveNotificationResponse.actionIdentifier == DONE) {
                    model.checkOffReminder(request.content.userInfo)
                    center.removeDeliveredNotificationsWithIdentifiers(listOf(request.identifier))
                    // Before iOS is told the work is done: it may suspend the app straight after.
                    rebuildNow()
                }
                withCompletionHandler()
            }
        }
    }
}
