package app.fortyseah.ui.model

import app.fortyseah.store.PhoneSetting
import app.fortyseah.zmanim.ui.place.LocationSource

// Every setting this phone keeps for itself: a switch in Flag, anything else in PhoneValue. The Zmanim page's list of
// shitos is the one other, in StoredSettings. A released key never changes, or what she chose is lost.

/** An on/off setting kept on this phone, off until it is turned on. */
enum class Flag(
    override val key: String,
) : PhoneSetting {
    APP_LOCK("app-lock"),
    HEBREW_CALENDAR("calendar-hebrew"),
    OTHER_DATES("calendar-other-dates"),
    CALENDAR_STRIP_HINTED("calendar-strip-hinted"),
    ZMANIM_STRIP_HINTED("zmanim-strip-hinted"),

    /** Today's hint that an underlined word explains itself, until the first explanation opens. */
    TERMS_HINTED("terms-hinted"),

    /** The Zmanim page shows every luach time that is on, not only the key times. */
    ZMANIM_ALL("zmanim-all-times"),

    /** Today offers to add past periods, until the first entry or "Not now". */
    PAST_PERIODS_OFFER("past-periods-offer"),

    /** The phone has been asked for location once: Android stops showing its prompt after two refusals. */
    LOCATION_ASKED("location-asked"),

    /** The same for notifications. */
    NOTIFICATIONS_ASKED("notifications-asked"),

    /** The phone let reminders come when the app was last open, and she has not said Not now since it stopped. */
    REMINDERS_CAME("reminders-came"),

    /** She says the app is on the phone's own list of apps that never sleep, which the app cannot read. */
    NEVER_SLEEPING("never-sleeping"),
}

/** A setting kept on this phone that holds more than on or off. */
enum class PhoneValue(
    override val key: String,
) : PhoneSetting {
    SETUP_DONE("setup-done"),

    /** The highest number of a setup step this phone was asked. */
    ASKED("asked"),

    /** When the app was last on screen, in epoch milliseconds. */
    LAST_OPENED("last-opened"),

    /** The reminders she chose ([NotificationPrefsCodec]). */
    NOTIFICATIONS("notifications"),

    /** The version whose notes What's new last showed. */
    WHATS_NEW_SEEN("whats-new-seen"),

    /** The saves waiting to be confirmed ([ToConfirmCodec]). */
    TO_CONFIRM("to-confirm"),

    /** The time zone the phone was in when she said she is still at her place. */
    STAYED_IN_ZONE("stayed-in-zone"),

    /** The place she chose. */
    HOME_PLACE("home-place"),

    /** The place the phone last found. */
    LAST_PLACE("last-place"),

    /** The entry screen's countdown in whole seconds, 0 for off ([AutoSave]). */
    AUTO_SAVE_SECONDS("auto-save-seconds"),

    /** What the calendar adds for holidays, as a [HolidayLevel]'s key. */
    HOLIDAYS_SHOWN("calendar-holidays"),

    /** Which service names places and answers searches, as a `PlaceLookup`'s key. */
    PLACE_LOOKUP("place-lookup"),
}

/** The setting a place from this source is kept in. */
internal val LocationSource.setting: PhoneValue
    get() =
        when (this) {
            LocationSource.CHOSEN -> PhoneValue.HOME_PLACE
            LocationSource.PHONE -> PhoneValue.LAST_PLACE
        }
