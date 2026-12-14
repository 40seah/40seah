package app.fortyseah.ui

import app.fortyseah.ui.text.ScheduledReminder
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.reminderDoneLabel
import app.fortyseah.ui.text.scheduledReminders
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIBackgroundTaskInvalid
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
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

    /** iOS keeps only the 64 soonest; the rest are set again on a later rebuild. */
    private const val LIMIT = 64

    private val center get() = UNUserNotificationCenter.currentNotificationCenter()
    private val scope = MainScope()
    private val lock = Mutex()
    private lateinit var model: AppModel

    // Kotlin/Native cannot make a singleton of an Objective-C class; iOS holds its delegate weakly.
    private val events = NotificationEvents()

    /** Whether iOS lets the app notify; read again whenever the app comes to the front. */
    var allowed: Boolean = false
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
            scope.launch {
                allowed = status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional ||
                    status == UNAuthorizationStatusEphemeral
                model.platformChanged()
            }
        }
    }

    /** The phone's prompt the first time; after a refusal, only the app's page in Settings can allow them. */
    fun request() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            when (settings?.authorizationStatus) {
                UNAuthorizationStatusNotDetermined -> {
                    center.requestAuthorizationWithOptions(
                        UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
                    ) { _, _ ->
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
            val upcoming =
                scheduledReminders(model, phoneUses24HourClock())
                    .filter { it.reminder.at - now >= 1.seconds }
                    .sortedBy { it.reminder.at }
                    .take(LIMIT)
            val done =
                UNNotificationAction.actionWithIdentifier(
                    DONE,
                    reminderDoneLabel(),
                    UNNotificationActionOptionAuthenticationRequired,
                )
            // Locked, iOS shows only the app's name and the category's placeholder, unless previews are set to Always.
            val categories =
                upcoming.distinctBy(::categoryOf).map {
                    val actions = if (it.done == null) emptyList() else listOf(done)
                    UNNotificationCategory.categoryWithIdentifier(
                        categoryOf(it),
                        actions,
                        emptyList<Any>(),
                        it.text.public,
                        0u,
                    )
                }
            center.setNotificationCategories(categories.toSet())
            center.removeAllPendingNotificationRequests()
            upcoming.forEach { scheduled ->
                val content =
                    UNMutableNotificationContent().apply {
                        setTitle(scheduled.text.title)
                        setBody(scheduled.text.body)
                        setSound(UNNotificationSound.defaultSound)
                        setCategoryIdentifier(categoryOf(scheduled))
                        scheduled.done?.let { setUserInfo(it.toMap<Any?, Any?>()) }
                    }
                val seconds = (scheduled.reminder.at - now).toDouble(DurationUnit.SECONDS)
                val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
                center.addNotificationRequest(
                    UNNotificationRequest.requestWithIdentifier(scheduled.reminder.key, content, trigger),
                    withCompletionHandler = null,
                )
            }
        }

    /** One category for each lock-screen word ("Reminder", "Shabbos", "Yom Tov"), and for each with Done. */
    private fun categoryOf(scheduled: ScheduledReminder): String =
        (if (scheduled.done == null) "reminder:" else "bedikah:") + scheduled.text.public

    /** The notification center's answers: a reminder shown while the app is open, or Done tapped. */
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
