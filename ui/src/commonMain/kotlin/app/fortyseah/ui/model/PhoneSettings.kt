package app.fortyseah.ui.model

import app.fortyseah.store.PhoneSetting
import app.fortyseah.store.StoredSettings
import app.fortyseah.zmanim.validOrNull
import kotlinx.serialization.json.JsonElement

// What 40seah keeps on this phone for itself: a switch in Flag, anything else in PhoneValue. The shared modules keep
// PlaceSetting, CalendarViewSetting and, in StoredSettings, the Zmanim page's shitos. A released key never changes.

/** An on/off setting kept on this phone, off until it is turned on. */
enum class Flag(
    override val key: String,
) : PhoneSetting {
    APP_LOCK("app-lock"),
    CALENDAR_STRIP_HINTED("calendar-strip-hinted"),
    ZMANIM_STRIP_HINTED("zmanim-strip-hinted"),

    /** Today's hint that an underlined word explains itself, until the first explanation opens. */
    TERMS_HINTED("terms-hinted"),

    /** The Zmanim page shows every luach time that is on, not only the key times. */
    ZMANIM_ALL("zmanim-all-times"),

    /** Today offers to add past periods, until the first entry or "Not now". */
    PAST_PERIODS_OFFER("past-periods-offer"),

    /** The phone has been asked for notifications once: Android stops showing its prompt after two refusals. */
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

    /** Today asks once about an open shailah last saved before this, in epoch milliseconds ([ShailahsModel]). */
    OLD_SHAILAHS("old-shailahs-before"),

    /** The reminders she chose ([NotificationPrefsCodec]). */
    NOTIFICATIONS("notifications"),

    /** The version whose notes What's new last showed. */
    WHATS_NEW_SEEN("whats-new-seen"),

    /** The saves waiting to be confirmed ([ToConfirmCodec]). */
    TO_CONFIRM("to-confirm"),

    /** The entry screen's countdown in whole seconds, 0 for off ([AutoSave]). */
    AUTO_SAVE_SECONDS("auto-save-seconds"),

    /** What each entry counts for by this version, for the next to compare, and the changed ones ([KeptDaysCodec]). */
    ENTRY_DAYS("entry-days"),

    /** The places she left lately and when, for an onah of that trip ([PlacesLeftCodec]). */
    PLACES_LEFT("places-left"),
}

/** What [decode] makes of the row of [value]; null when there is none or it is not one this version can read. */
internal fun <T> StoredSettings.read(
    value: PhoneValue,
    decode: (JsonElement) -> T,
): T? = validOrNull { get(value)?.let(decode) }
