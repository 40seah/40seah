package app.fortyseah.shell

import app.fortyseah.design.phone.openSettings
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.toNSDateComponents
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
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
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.Instant

/**
 * An app's local notifications. iOS shows them while the app is closed but wakes it for none, so the app sets its whole
 * schedule ahead (ADR 0040). It calls back on the main thread.
 */
class IosNotifications(
    /** What iOS calls the button, on every notification that has one. */
    private val buttonId: String,
    /** One for each [NotificationText.public], and for each with a button. */
    private val category: (PhoneNotification) -> String,
    /** iOS said whether the app may notify, as [notificationsAllowed] now has it. */
    private val onChecked: () -> Unit,
    /** The user answered the prompt, either way. */
    private val onAnswered: () -> Unit,
    /** The button was pressed, with its [PhoneNotification.button]; iOS may suspend the app once this returns. */
    private val onButton: suspend (Map<Any?, *>) -> Unit,
    /** The link to the app's own settings was tapped, in Settings or under a notification. */
    private val onSettings: () -> Unit,
) : PhoneReminders {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()
    private val scope = MainScope()
    private val lock = Mutex()

    // iOS holds its delegate weakly.
    private val events = Events()

    /** Read again whenever the app comes to the front. */
    override var notificationsAllowed: Boolean? = null
        private set

    /** Before launch ends, so a button pressed while the app was closed reaches [Events]. */
    fun start() {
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
                notificationsAllowed = lets
                onChecked()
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
    override fun requestNotifications() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            when (settings?.authorizationStatus) {
                UNAuthorizationStatusNotDetermined -> {
                    authorize {
                        scope.launch {
                            refreshAllowed()
                            onAnswered()
                        }
                    }
                }

                UNAuthorizationStatusDenied -> {
                    scope.launch { openSettings(UIApplicationOpenNotificationSettingsURLString) }
                }
            }
        }
    }

    /** Sets [ahead] in place of every notification set before. */
    suspend fun replace(
        now: () -> Instant,
        buttonLabel: String,
        ahead: suspend () -> List<PhoneNotification>,
    ) = lock.withLock {
        val from = now()
        val upcoming = ahead().mapNotNull { set -> set.request(from, category(set))?.let { set to it } }
        val button =
            UNNotificationAction.actionWithIdentifier(
                buttonId,
                buttonLabel,
                UNNotificationActionOptionAuthenticationRequired,
            )
        // Locked, iOS shows only the app's name and the category's placeholder, unless previews are set to Always.
        val categories =
            upcoming.map { it.first }.distinctBy(category).map {
                UNNotificationCategory.categoryWithIdentifier(
                    category(it),
                    if (it.button == null) emptyList() else listOf(button),
                    emptyList<Any>(),
                    it.text.public,
                    0u,
                )
            }
        center.setNotificationCategories(categories.toSet())
        center.removeAllPendingNotificationRequests()
        upcoming.forEach { (_, request) -> center.addNotificationRequest(request, withCompletionHandler = null) }
    }

    /** The notification center's calls: one comes with the app open, or its button or the link in Settings is tapped. */
    private inner class Events :
        NSObject(),
        UNUserNotificationCenterDelegateProtocol {
        /** With the app open, a notification shows as a banner as it would on any other screen. */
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

        @ObjCSignatureOverride
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            openSettingsForNotification: UNNotification?,
        ) {
            scope.launch { onSettings() }
        }

        @ObjCSignatureOverride
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            val request = didReceiveNotificationResponse.notification.request
            scope.launch {
                if (didReceiveNotificationResponse.actionIdentifier == buttonId) {
                    center.removeDeliveredNotificationsWithIdentifiers(listOf(request.identifier))
                    onButton(request.content.userInfo)
                }
                withCompletionHandler()
            }
        }
    }
}

/** What iOS is given; null for one less than a second away, which its trigger does not take. */
internal fun PhoneNotification.request(
    now: Instant,
    category: String,
): UNNotificationRequest? {
    val trigger =
        when (at) {
            is NotificationTime.At -> {
                val away = at.instant - now
                if (away < 1.seconds) return null
                UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                    away.toDouble(DurationUnit.SECONDS),
                    repeats = false,
                )
            }

            is NotificationTime.OnPhoneClock -> {
                val time =
                    at.time.date.toNSDateComponents().apply {
                        // By hand: LocalDateTime's own conversion adds nanoseconds, which a trigger would match.
                        hour = at.time.hour.toLong()
                        minute = at.time.minute.toLong()
                        // Or iOS would read the year by the calendar the phone uses.
                        calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
                    }
                UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(time, repeats = false)
            }
        }
    val content =
        UNMutableNotificationContent().apply {
            setTitle(text.title)
            setBody(text.body)
            setSound(UNNotificationSound.defaultSound)
            setCategoryIdentifier(category)
            button?.let { setUserInfo(it.toMap<Any?, Any?>()) }
        }
    return UNNotificationRequest.requestWithIdentifier(key, content, trigger)
}
