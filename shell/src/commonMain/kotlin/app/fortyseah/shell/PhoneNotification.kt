package app.fortyseah.shell

import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A notification's two faces: [text] once the phone is unlocked, [public] on the lock screen, the same if not private. */
data class NotificationText(
    val text: String,
    val public: String = text,
) {
    /** The first line, the notification's title. */
    val title: String get() = text.substringBefore('\n')

    /** The rest, on one line under the title. */
    val body: String get() = text.substringAfter('\n', "").replace('\n', ' ')
}

/** How many days ahead Android is given an app's notifications: it wakes the app each day to give it more. */
const val DAYS_SET_AHEAD = 8

/** When a notification comes. */
sealed interface NotificationTime {
    data class At(
        val instant: Instant,
    ) : NotificationTime

    /** A time on the phone's own clock, wherever the phone is then. */
    data class OnPhoneClock(
        val time: LocalDateTime,
    ) : NotificationTime
}

/** How near its time a notification has to come. */
enum class NotificationTiming {
    /** A little later will do. */
    ABOUT,

    /** At its time, or a little later on a phone that does not allow that. */
    EXACT,

    /** At its time, or a little earlier on such a phone: one that is no use late. It comes once, also after a restart. */
    EXACT_OR_EARLIER,
    ;

    /** Between when the phone may show one due [at], as set [now], and [notBefore]; null for the exact moment. */
    internal fun window(
        at: Instant,
        now: Instant,
        exactAllowed: Boolean,
        notBefore: Instant? = null,
    ): OpenEndRange<Instant>? =
        when {
            this != ABOUT && exactAllowed -> null
            this == EXACT_OR_EARLIER -> listOfNotNull(at - WINDOW, now, notBefore).max()..<at
            else -> at..<at + WINDOW
        }

    private companion object {
        /** The shortest that Android keeps to. */
        val WINDOW = 10.minutes
    }
}

/** What an app hands the phone to show: its words and when, on either phone. */
data class PhoneNotification(
    /** Stable for the same notification from one plan to the next. */
    val key: String,
    val text: NotificationText,
    val at: NotificationTime,
    /** When what it is about is over, and it may no longer show; null for one that is never too late. */
    val until: Instant? = null,
    val timing: NotificationTiming = NotificationTiming.ABOUT,
    /** What its button hands back to the app; null for one without. */
    val button: Map<String, String>? = null,
    /** Before this it may not show, where [timing] lets it come early. */
    val notBefore: Instant? = null,
)
