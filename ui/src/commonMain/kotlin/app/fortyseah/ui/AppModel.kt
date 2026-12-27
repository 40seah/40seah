package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ExportFile
import app.fortyseah.data.ExportFileException
import app.fortyseah.data.LocalStore
import app.fortyseah.data.NewerDataException
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.phoneCrypto
import app.fortyseah.data.slot
import app.fortyseah.data.sync.ShareResult
import app.fortyseah.data.sync.Sharing
import app.fortyseah.data.sync.SharingPhone
import app.fortyseah.data.sync.ShowResult
import app.fortyseah.data.sync.ShownCode
import app.fortyseah.data.sync.sharingPhone
import app.fortyseah.data.time
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.Report
import app.fortyseah.diagnostics.ReportedApp
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.BedikahAfterOnah
import app.fortyseah.engine.facts.DayName
import app.fortyseah.engine.facts.Estimates
import app.fortyseah.engine.facts.OnahDetail
import app.fortyseah.engine.facts.SevenDay
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Today
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.place.ChosenLocationService
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.place.PlaceMatch
import app.fortyseah.engine.rules.AfterBirth
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.DayCounts
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Kavua
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.instantIn
import app.fortyseah.engine.time.utcDate
import app.fortyseah.engine.time.validOrNull
import app.fortyseah.ui.entry.DraftCountdown
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.model.AppTime
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.NotificationPrefsCodec
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.Progress
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ReminderSchedule
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.model.Reminders
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.TimeChoice
import app.fortyseah.ui.model.ToConfirmCodec
import app.fortyseah.ui.model.Travel
import app.fortyseah.ui.model.Waiting
import app.fortyseah.ui.model.WhatsNew
import app.fortyseah.ui.model.ZmanimDay
import app.fortyseah.ui.model.bedikahTicks
import app.fortyseah.ui.model.handledBedikos
import app.fortyseah.ui.model.monthAt
import app.fortyseah.ui.model.onAnotherClock
import app.fortyseah.ui.model.problemSections
import app.fortyseah.ui.model.release
import app.fortyseah.ui.model.spanGrid
import app.fortyseah.ui.model.zmanimDay
import app.fortyseah.ui.place.BundledPlaces
import app.fortyseah.ui.place.Location
import app.fortyseah.ui.place.LocationSource
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.settings_about
import app.fortyseah.ui.res.settings_app_lock
import app.fortyseah.ui.res.settings_auto_save
import app.fortyseah.ui.res.settings_backup
import app.fortyseah.ui.res.settings_bedikos
import app.fortyseah.ui.res.settings_calendar
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_deleted
import app.fortyseah.ui.res.settings_discreet
import app.fortyseah.ui.res.settings_export
import app.fortyseah.ui.res.settings_how_to
import app.fortyseah.ui.res.settings_kavua
import app.fortyseah.ui.res.settings_language
import app.fortyseah.ui.res.settings_minhag
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.settings_place_lookup
import app.fortyseah.ui.res.settings_rav
import app.fortyseah.ui.res.settings_shabbos
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.ui.res.settings_terms
import app.fortyseah.ui.res.settings_tour
import app.fortyseah.ui.res.sharing_every
import app.fortyseah.ui.res.sharing_server
import app.fortyseah.ui.res.sharing_share
import app.fortyseah.ui.res.sharing_show
import app.fortyseah.ui.res.sharing_title
import app.fortyseah.ui.res.where_title
import app.fortyseah.ui.settings.HowTo
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import app.fortyseah.zmanim.ui.res.zmanim_settings
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app's name, never translated: on Welcome, in file names and reports, and as the export file's extension. */
const val APP_NAME = "40seah"

/** The project's code on GitHub, which every link to it starts from. */
const val REPOSITORY = "https://github.com/40seah/40seah"

/** [path] in the repository, as `main` has it. */
fun repositoryFile(path: String) = "$REPOSITORY/blob/main/$path"

/** What each phone supplies to the shared screens. */
interface Platform {
    /**
     * The accessibility timeout for content the user must act on: Android's "Time to take action" setting.
     * Takes and returns milliseconds; returns [millis] where the phone has no such setting.
     */
    fun accessibilityTimeout(millis: Long): Long = millis

    /** The app came to the front, before the model catches up: the phone refreshes what it supplies. */
    fun onReturn() {}

    /** The app left the screen, after an entry counting down was saved: the phone sets its reminders again. */
    fun onLeave() {}

    /** The app left the screen while [job] sends what changed: the phone lets the app run until it is done, if it can. */
    fun finishAfterLeaving(job: Job) {}

    /** Asks for the current location, with the phone's permission prompt if needed. The answer comes later. */
    fun requestLocation() {}

    /** Whether [requestLocation] can do anything on this phone. */
    val canRequestLocation: Boolean get() = false

    /** Whether the phone lets the app read its location now. */
    val locationAllowed: Boolean get() = false

    /** The phone's own place lookup, which needs [offline] for time zones; null where there is none. */
    fun phoneLookup(offline: LocationService): LocationService? = null

    /** The phone's own place lookup, "Google" or "Apple", or null where there is none. A name, not translated. */
    val phoneLookupName: String? get() = null

    /** Whether the app's language can be chosen apart from the phone's. */
    val canChooseLanguage: Boolean get() = false

    /** The app's chosen language ("en", "he" or "yi"), or null to follow the phone. */
    val language: String? get() = null

    /** Switches the app's language; null follows the phone again. The screens are recreated. */
    fun chooseLanguage(tag: String?) {}

    /** Whether the phone lets this app post notifications; null until the phone has answered. */
    val notificationsAllowed: Boolean? get() = true

    /** The time zone the phone's own clock is on now; null where it is not asked about. */
    val timeZone: TimeZone? get() = null

    /** Asks for permission to post notifications: the phone's prompt, or its settings once it no longer prompts. */
    fun requestNotifications() {}

    /** Whether the phone may stop this app, reminders and all, when it is left unopened; null where phones never do. */
    val pausesWhenUnused: Boolean? get() = null

    /** Opens the phone's page with the switch behind [pausesWhenUnused]. */
    fun openPauseSetting() {}

    /** Whether the phone has a list of its own of apps it never puts to sleep, which the app cannot read (Samsung). */
    val hasNeverSleepingList: Boolean get() = false

    /** Opens that list. */
    fun openNeverSleepingList() {}

    /** The phone's own backup service, "Google" or "Apple", or null where backup is not offered. */
    val backupName: String? get() = null

    /** Turns the phone's backup on or off; the choice is kept by the platform, outside the backed-up data. */
    fun setBackupOn(on: Boolean) {}

    /** When backup last ran and since when it has been on; null while it is off, so it also says whether it is on. */
    fun backupRecord(): BackupRecord? = null

    /** Opens the phone's own backup screen: only there can the user back up now or allow mobile data. */
    fun openBackupSettings() {}

    /** Whether the phone can save a file where the user picks and open one they pick. */
    val canPickFiles: Boolean get() = false

    /** Asks where to save [bytes], suggesting [name]; [onDone] is true once the file is written. */
    fun saveFile(
        name: String,
        bytes: ByteArray,
        onDone: (Boolean) -> Unit,
    ) {
        onDone(false)
    }

    /** Asks the user for a file and reads it; null when they cancel or it cannot be read. */
    fun openFile(onOpened: (ByteArray?) -> Unit) {
        onOpened(null)
    }

    /** Whether this phone has a camera for [CodeCamera], and lets apps use it at all. */
    val canScan: Boolean get() = false

    /**
     * What the camera sees, on for as long as this is on the page: [onRead] gets what a QR code in it says, maybe more
     * than once. The phone asks for the camera first where it has to. [onFailed] when she refused it, or it did not work.
     */
    @Composable
    fun CodeCamera(
        onRead: (String) -> Unit,
        onFailed: (refused: Boolean) -> Unit,
        modifier: Modifier,
    ) = Unit

    /** Opens a database in memory, for the tour's made-up calendar; null where the tour is not offered. */
    val memoryDriver: (() -> SqlDriver)? get() = null

    /** The app's version as the build names it, CI's test builds with "+" and the build after it; "" where none. */
    val appVersion: String get() = ""

    /** Whether the user turned animations off on the phone. */
    val reduceMotion: Boolean get() = false

    /** Whether Navigation 3's own pages slide here, as on the iPhone; elsewhere the app slides them. */
    val pagesSlide: Boolean get() = false

    /** Whether the phone itself shows the time on the 24 hour clock ("16:29"), as its own clock does. */
    val uses24HourClock: Boolean get() = false

    /** Whether the phone can ask for a fingerprint, face or screen lock (it has a screen lock). */
    val canLock: Boolean get() = false

    /** Asks for the fingerprint, face or screen lock; [onResult] is true once the user is let in. */
    fun authenticate(onResult: (Boolean) -> Unit) {
        onResult(false)
    }
}

/** Stands in where the phone supplies nothing: every member keeps its default. */
object NoPlatform : Platform

/** An on/off setting kept on this phone, off until it is turned on. */
enum class Flag(
    val key: String,
) {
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

/** A switch, read again whenever a setting changes. */
@Composable
fun AppModel.rememberFlag(flag: Flag): Boolean = remember(revision) { flag(flag) }

/** The halachic settings, read again whenever a setting changes. */
@Composable
fun AppModel.rememberHalachic(): HalachicSettings = remember(revision) { halachic() }

/** The notification settings, read again whenever a setting changes. */
@Composable
fun AppModel.rememberNotificationPrefs(): NotificationPrefs = remember(revision) { notificationPrefs() }

/** The luach list, read again whenever a setting changes. */
@Composable
fun AppModel.rememberShitos(): Map<LuachZman, List<Shita>> = remember(revision) { shitos() }

/** Where times are worked out for ([AppModel.place]), read again when a setting or the location changes. */
@Composable
fun AppModel.rememberPlace(): Place? = remember(revision, location) { place() }

/** What [read] asks the phone, asked again on the way back from its prompt or its settings, or once it finds her. */
@Composable
fun <T> AppModel.rememberFromPhone(read: () -> T): T {
    val focused = LocalWindowInfo.current.isWindowFocused
    return remember(revision, location, inFront, focused) { read() }
}

/** A one-time hint's "shown" call, which turns [flag] on, or null once it has been shown. */
@Composable
fun AppModel.rememberHint(flag: Flag): (() -> Unit)? = if (rememberFlag(flag)) null else ({ setFlag(flag, true) })

enum class ImportResult { DONE, WRONG_PASSPHRASE, NOT_A_FILE, TOO_NEW }

/**
 * The setting cards, each opened over Settings (or as a first-run step), with its [title] and the [icon] on its
 * Settings row, or the card its row is [under]. A rule and a topic of rules take their titles from what they open.
 */
enum class CardKind(
    val title: StringResource?,
    val icon: LineIcon? = null,
    val under: CardKind? = null,
) {
    LANGUAGE(Res.string.settings_language, LineIcon.GLOBE),
    MINHAG(Res.string.settings_minhag, LineIcon.BOOK),

    /** Custom's own page: the preset it starts from, then every rule, each opening its own card. */
    CUSTOM(Res.string.settings_custom, under = MINHAG),
    RULE(null, under = CUSTOM),

    /** "Where are you?", on the first run and whenever no location is known too. */
    WHERE(Res.string.where_title, LineIcon.PIN),

    /** Where one entry was made: "Where are you?" or, for an earlier day, "Where were you?". */
    ENTRY_PLACE(null),
    PLACE_LOOKUP(Res.string.settings_place_lookup, LineIcon.PIN),
    PAST_PERIODS(Res.string.settings_past_periods, LineIcon.HISTORY),
    CALENDAR(Res.string.settings_calendar, LineIcon.CALENDAR),
    AUTO_SAVE(Res.string.settings_auto_save, LineIcon.TIMER),
    BEDIKOS(Res.string.settings_bedikos, LineIcon.CHECK),
    KAVUA(Res.string.settings_kavua, LineIcon.REPEAT),

    /** The questions for her rav and his answers (ADR 0087). */
    RAV(Res.string.settings_rav, LineIcon.QUESTION),

    /** The Zmanim settings page (ADR 0042): its rows open [ZMAN] cards. */
    ZMANIM(ZmanimRes.string.zmanim_settings, LineIcon.CLOCK),
    ZMAN(null, under = ZMANIM),

    NOTIFICATIONS(Res.string.settings_notifications, LineIcon.BELL),
    SHABBOS(Res.string.settings_shabbos, LineIcon.SUNSET),
    DISCREET(Res.string.settings_discreet, LineIcon.EYE_OFF),
    APP_LOCK(Res.string.settings_app_lock, LineIcon.LOCK),
    BACKUP(Res.string.settings_backup, LineIcon.CLOUD),

    SHARING(Res.string.sharing_title, LineIcon.PEOPLE),

    /** Opened from [SHARING]: what the other phone will see, to agree to before its code is scanned. */
    SHARE_AGREE(Res.string.sharing_share, under = SHARING),

    /** Opened from [SHARING]: the code that brings another phone's calendar here. */
    SHARE_CODE(Res.string.sharing_show, under = SHARING),

    /** Opened from [SHARING], as is [SYNC_EVERY], which only a phone that shows another's calendar has. */
    SYNC_SERVER(Res.string.sharing_server, under = SHARING),
    SYNC_EVERY(Res.string.sharing_every, under = SHARING),
    EXPORT(Res.string.settings_export, LineIcon.EXPORT),
    DELETED(Res.string.settings_deleted, LineIcon.TRASH),

    /** Help: how to do each thing in the app, each opening its own page (ADR 0096). */
    HOW_TO(Res.string.settings_how_to, LineIcon.QUESTION),
    HOW_TO_PAGE(null),

    /** Help: the tour of the main screens. */
    TOUR(Res.string.settings_tour, LineIcon.PLAY),

    /** Help: the sources of rulings, each opening its own card. */
    SOURCES(Res.string.settings_sources, LineIcon.BOOK),
    SOURCE(null),

    /** Help: every term the app explains, each opening its explanation. */
    TERMS(Res.string.settings_terms, LineIcon.GLOSSARY),
    ABOUT(Res.string.settings_about, LineIcon.INFO),

    /** Report a problem, opened from About (ADR 0095). */
    REPORT(DiagnosticsRes.string.report_problem, under = ABOUT),

    /** Another city for the Zmanim tab: a choice, not a setting. */
    ZMANIM_CITY(ZmanimRes.string.zmanim_other_city),
}

/**
 * An open card; [key] names the rule for [CardKind.RULE], or for [CardKind.MINHAG] one searched for that only Custom
 * can change, or the zmanim table row for [CardKind.ZMAN]; [source] and [howTo] what their own kinds show.
 */
data class Card(
    val kind: CardKind,
    val key: String? = null,
    val source: Source? = null,
    val howTo: HowTo? = null,
)

/** The settings row a place from this source is kept in. */
internal val LocationSource.key: String
    get() =
        when (this) {
            LocationSource.CHOSEN -> "home-place"
            LocationSource.PHONE -> "last-place"
        }

/** The Vest kavua card's content, as of [now]. */
data class KavuaState(
    val suggestions: List<KavuaPattern> = emptyList(),
    val kavuahs: List<Kavua> = emptyList(),
    val now: Instant = Instant.DISTANT_PAST,
)

/**
 * What the first run shows, in order. After an update a phone is shown once each whose [number] is above the last it
 * was asked ([AppModel.askNew]), so numbers never go down: a new one goes last, or shares the number of the one after.
 */
enum class SetupStep(
    val number: Int,
    /** The question this page opens over, a step only while it is open; null for a question of its own. */
    val over: SetupStep? = null,
    /** Whether it asks something: a part of the bar, with a way back to the one before. */
    val asks: Boolean = true,
) {
    WELCOME(1, asks = false),
    LANGUAGE(1),
    MINHAG(1),
    WHERE(1),
    ANOTHER_CITY(1, over = WHERE),

    /** The code that brings another phone's calendar, for a phone whose user asked for one on [WELCOME]. */
    CODE(1),
    REMINDERS(2),

    /** The end of a first run, which offers the tour. */
    FINISH(3, asks = false),
    TOUR(3, asks = false),
    ;

    companion object {
        /** The highest number: where a phone asked everything stands. */
        val LATEST: Int = entries.maxOf { it.number }
    }
}

/** The Today screen's content for one moment. */
data class TodayState(
    val view: TodayView,
    /** The civil date at the place, for the day card behind Today's Why. */
    val date: LocalDate,
    /** The date line: what people call the day now, and the Hebrew date. */
    val dayName: DayName,
    val hebrewDate: HebrewLocalDate,
    val place: Place,
    /** Today's bedikos to check off in the seven days, or the one after an onah; none otherwise. */
    val ticks: List<BedikahTick> = emptyList(),
    /** Today is a day of the seven days, ticked or not: the week page is open to her. */
    val inSevenDays: Boolean = false,
)

/** The entry being made: everything filled in from the button press, editable until it saves. */
data class EntryDraft(
    val type: EntryType,
    /** The effective time: the press, the time chosen, or a hefsek's or mikvah's usual time. Pausing never moves it. */
    val at: Instant,
    val place: Place,
    val autoSave: AutoSave,
    val showMore: Boolean = type in EntryChoices.more,
    /** The time she pressed, set or saved, kept while the type is a hefsek or mikvah so it comes back after. */
    val ownTime: Instant? = null,
    /** The saved entry being changed, as it is stored; null for a new entry. */
    val editing: StoredEntry? = null,
    /** She changed neither the type nor the day of [editing]: back in its own place it has its own moment again. */
    val asSaved: Boolean = true,
    /** For a saved sighting: whether it counts for vestos and toward a vest kavua (off only on the rav's word). */
    val countsForVestos: Boolean = true,
    val countsForKavua: Boolean = true,
    /** A note the user typed; blank is none. */
    val note: String = "",
    /** For a shailah: what it is about, and the answer when it is already known ("Ask rav" is pending). */
    val kind: ShailahKind? = null,
    val outcome: ShailahOutcome = ShailahOutcome.PENDING,
    /** For a bedikah, or a shailah about one: which of the day's it is, or the one after an onah. */
    val slot: BedikahSlot? = null,
    /**
     * Types not offered unless the entry already is one: Shailah in the niddah days before a hefsek, when a question
     * changes nothing; Stopped nursing except after a birth whose 24 months it can still change.
     */
    val hidden: Set<EntryType> = emptySet(),
    /** She picked [place] herself: one the phone finds later does not replace it. */
    val placeChosen: Boolean = false,
    /** When the screen opened: a city that arrives late is not that of an entry opened before she left the app. */
    val openedAt: Instant = at,
) {
    /** The type chips: the main ones, and the rest once More… is open; an answer saved as an entry, its own. */
    val types: List<EntryType>
        get() =
            (EntryChoices.main + EntryChoices.more.takeIf { showMore }.orEmpty())
                .filter { it !in hidden || it == type }
                .let { chips -> if (type in EntryChoices.main + EntryChoices.more) chips else chips + type }

    /** Its time is known: a hefsek's or mikvah's usual time, or her own. Else (a past day) it must be chosen first. */
    val timeChosen: Boolean get() = type.isOfADay || ownTime != null

    /** A bedikah, or a shailah about one: either fills a bedikah's place in the day. */
    val aboutBedikah: Boolean
        get() = type == EntryType.BEDIKAH || (type == EntryType.SHAILAH && kind == ShailahKind.BEDIKAH)
}

/** The day card's content for one civil date. */
data class DayState(
    val date: LocalDate,
    val hebrewDate: HebrewLocalDate,
    val status: StatusLine?,
    val onahs: List<OnahDetail>,
    val entries: List<StoredEntry>,
    val zmanim: DayBoundaries,
    val counts: DayCounts?,
    /** The round button is hidden on future days. */
    val isFuture: Boolean,
    val isToday: Boolean,
    val action: Action,
    val place: Place,
    /** The day's bedikos, on a day of the seven days; none on other days. */
    val bedikos: List<BedikahTick> = emptyList(),
    /** Mikvah night is on Shabbos or Yom Tov, and this is the day to prepare for it. */
    val preparation: StatusLine.PrepareMikvah? = null,
    /** This is mikvah night and a shailah of its cycle is still open: it holds only if the answer is OK. */
    val mikvahHeld: Boolean = false,
)

/** This moment in whole milliseconds, rounded up: the store drops the rest, putting one at nightfall just before it. */
internal fun Instant.wholeMillisUp(): Instant {
    val whole = Instant.fromEpochMilliseconds(toEpochMilliseconds())
    return if (whole < this) whole + 1.milliseconds else whole
}

/**
 * The state behind the shared screens: reads entries and settings from [store], runs the engine, and makes every
 * write. All calls come from the main thread, so the store's writes stay in one place.
 */
class AppModel(
    private val store: LocalStore,
    platform: Platform = NoPlatform,
    private val clock: Clock = Clock.System,
    phone: SharingPhone? = sharingPhone(),
    /** Where sharing runs, on the main thread, and nothing else: [removeNow] ends all that is in it. */
    private val sharingScope: CoroutineScope = MainScope(),
    /**
     * The calendar here or how sharing stands may have changed with no tap: the phone sets its reminders and its next
     * syncs again, and gives the job that does. Not the [Platform]'s, which goes with the screens while a sync goes on.
     */
    private val onSynced: () -> Job? = { null },
) : EntryActions {
    /** Shares this phone's calendar or shows another's; null where sharing is not offered. */
    val sharing: Sharing? = phone?.let { Sharing(store, it, clock, ::arrived, ::removed) }

    /** Whether this phone shows another phone's calendar. */
    val viewing: Boolean get() = store.viewing

    /** Whether this phone may change the calendar it holds. */
    val canEdit: Boolean get() = store.canEdit

    /** A tap here would have changed another phone's calendar: a window says so until [sawRefused]. */
    var refused: Boolean by mutableStateOf(false)
        private set

    fun sawRefused() {
        refused = false
    }

    /**
     * Whether a tap may change the calendar here: if not, it is [refused]. Every tap that writes asks this first, and the
     * store itself refuses the rest, as [importFile].
     */
    private fun mayEdit(): Boolean {
        refused = !canEdit
        return canEdit
    }

    /** Another phone's calendar came, in the transaction that saves it: this phone is asked nothing more of setup. */
    private fun arrived() {
        store.onceCommitted {
            startOver()
            val _ = onSynced()
        }
        forgetCalendar()
        // As after a first run: What's new waits for the next update.
        if (neverSetUp) sawWhatsNew()
    }

    /** The other phone's calendar goes, in the transaction that removes it: this one is as new, but for its own ways. */
    private fun removed() {
        store.onceCommitted(::startOver)
        forgetCalendar()
        store.settings.remove(SETUP_DONE_KEY)
        store.settings.remove(ASKED_KEY)
    }

    /** Drops what this phone keeps about the calendar on it, as another's comes in its place or goes. */
    private fun forgetCalendar() {
        store.settings.remove(TO_CONFIRM_KEY)
        store.settings.remove(Flag.PAST_PERIODS_OFFER.key)
        // Another's reminders are off until turned on. What is hidden stays hidden: a choice of privacy, as the lock is.
        val old = notificationPrefs()
        val off = if (viewing) ReminderKind.entries.toSet() else ReminderKind.START_OFF
        val prefs = NotificationPrefs(off, discreet = old.discreet, discreetText = old.discreetText)
        store.settings.put(NOTIFICATIONS_KEY, NotificationPrefsCodec.encode(prefs))
    }

    /** Another calendar is here than before: whatever was open or asked over the last one is dropped. */
    private fun startOver() {
        selectTab(Tab.Today)
        calendarDay = null
        sawTravel()
        sawRefused()
        startFirstRun()
        revision++
    }

    /** She read that the other phone never got her calendar. */
    fun sawNotReceived() {
        sharing?.sawNotReceived()
        revision++
    }

    /** Whether a sync has anything to do: the two phones share, or the relay may not have word that this one stopped. */
    val syncs: Boolean get() = sharing?.plan()?.run { soon || every != null } == true

    /**
     * Runs [step]; however it ended, the open screens and the phone's reminders follow what it changed. The reminders are
     * left as they are when it went to its end and [changed] nothing, by what it gave.
     */
    private suspend fun <T> follow(
        changed: (T) -> Boolean = { true },
        step: suspend Sharing.() -> T,
    ): T {
        var plans = true
        try {
            return checkNotNull(sharing).step().also { plans = changed(it) }
        } finally {
            synced(plans)
        }
    }

    private suspend fun synced(plans: Boolean = true) {
        revision++
        if (plans) onSynced()?.join()
    }

    /** Shares this phone's calendar with the one whose code was [scanned]. */
    suspend fun share(scanned: String): ShareResult =
        follow { share(scanned) }.also {
            // Her page says it now. Had it closed before, the Sharing page would.
            if (it == ShareResult.SOMEONE_ANSWERED) sawNotReceived()
        }

    /** One look for the calendar that [code] asks for. It goes on without its page, which closes as the calendar comes. */
    suspend fun lookForCalendar(code: ShownCode): ShowResult =
        sharingScope
            .async {
                checkNotNull(sharing).lookForCalendar(code).also { if (it != ShowResult.NOTHING_YET) synced() }
            }.await()

    /** One sync, if this phone [syncs]; [look] as in [Sharing.sync]. */
    suspend fun sync(look: Boolean = true) {
        // One in the background always plans, so that what it could not send is left to the phone.
        if (syncs) follow(changed = { it || !look }) { sync(look) }
    }

    /** A sync that [syncNow] started is still running. */
    var syncing: Boolean by mutableStateOf(false)
        private set

    fun syncNow() {
        if (syncing || !syncs) return
        syncing = true
        sharingScope.launch {
            try {
                sync()
            } finally {
                syncing = false
            }
        }
    }

    /** The wait of [sendSoon]. */
    private var sending: Job? = null

    /** Sends what changed here [SEND_AFTER] its last change. */
    private fun sendSoon() {
        sending?.cancel()
        if (!syncs) return
        // The sync is a job of its own, so that a change made during it does not cancel it.
        sending = sharingScope.launch { delay(SEND_AFTER).also { syncInBackground() } }
    }

    /** One sync that no screen waits for. It is done once [onSynced]'s job is; [removeNow] ends it like any other. */
    fun syncInBackground(): Job {
        sending?.cancel()
        return sharingScope.launch { sync(look = false) }
    }

    /** Stops sharing, from either phone; false when the phone could not save that, and nothing changed. */
    fun stopSharing(): Boolean {
        // What it saves before it asks the server anything shows at once.
        sharingScope.launch(start = CoroutineStart.UNDISPATCHED) { follow { stop() } }
        revision++
        val sharing = checkNotNull(sharing)
        return if (viewing) !sharing.goesOn else !sharing.on
    }

    /** Removes another phone's calendar without telling that phone, once stopping has begun. */
    fun removeNow() {
        // A request with no answer would keep it waiting.
        sharingScope.coroutineContext.cancelChildren()
        sharingScope.launch { follow { removeNow() } }
    }

    /** What the phone supplies: the activity sets it, and restores [NoPlatform] when destroyed. */
    var platform: Platform = platform

    /** The one location kept on the phone, so the app opens with it and background reminders use it. */
    var location: Location? by mutableStateOf(null)
        private set

    /** The app came to the front with location not allowed, and the phone has found nothing since. */
    private var locationOff: Boolean by mutableStateOf(false)

    /** What the travel window shows, if anything. */
    var travel: Travel? by mutableStateOf(null)
        private set

    /** Where she was before a move she has not yet been told of, or has not read about. */
    private var movedFrom: Place? = null

    /** How many times the phone has reported its place, the same one again included. */
    var timesFound: Int by mutableIntStateOf(0)
        private set

    /** The place the phone last reported, even one [foundPlace] did not take. */
    var lastFound: Place? by mutableStateOf(null)
        private set

    /** Asks where she is if the phone's clock is not that of her place, unless she said she is still there. */
    fun checkTravel() {
        if (viewing || !inFront || locked || setup != null) return
        val zone = platform.timeZone ?: return
        val place = place() ?: return
        val stayedIn = store.settings.text(STAYED_IN_ZONE_KEY)
        if (stayedIn != null && stayedIn != zone.id) store.settings.remove(STAYED_IN_ZONE_KEY)
        if (stayedIn != zone.id && onAnotherClock(zone, place, clock.now())) {
            travel = Travel.Ask(zone, place)
        } else if (travel !is Travel.Moved) {
            tellMoved(greet = true)
        }
    }

    /** She is still at her place, whatever clock the phone is on: not asked again until it is in another zone. */
    fun stayedInPlace() {
        rememberZone()
        tellMoved(greet = false)
    }

    private fun rememberZone() {
        platform.timeZone?.let { put(STAYED_IN_ZONE_KEY, JsonPrimitive(it.id)) }
    }

    /** She read that her times moved with her. */
    fun sawTravel() {
        travel = null
        movedFrom = null
    }

    /** Tells her what the move from [movedFrom] did: the caution always, another clock only if [greet]. */
    private fun tellMoved(greet: Boolean) {
        val from = movedFrom
        val to = place()
        sawTravel()
        // The calendar of another phone does not move with this one.
        if (viewing || from == null || to == null) return
        val sooner = endsSooner(from, to)
        if (sooner || (greet && onAnotherClock(from.timeZone, to, clock.now()))) {
            travel = Travel.Moved(to, sooner)
            movedFrom = from
        }
    }

    private fun offPhonesClock(place: Place) = platform.timeZone?.let { onAnotherClock(it, place, clock.now()) } == true

    /** Whether the seven days end sooner than where the hefsek was made at [to], and not at [from]. */
    private fun endsSooner(
        from: Place,
        to: Place,
    ): Boolean {
        val now = clock.now()
        val soonerAt = { place: Place -> snapshotOf(place, now).today.sevenDaysEndSooner }
        return soonerAt(to) && !soonerAt(from)
    }

    /**
     * She picked [place]: it replaces whatever was kept. The phone's own place stays the phone's while it finds it. It
     * answers the travel window's question. She is told only when the seven days now end sooner.
     */
    fun chooseDefaultPlace(place: Place) {
        val told = travel
        val from = place()
        movedFrom = movedFrom ?: from
        store.transaction {
            if (platform.locationAllowed && location == Location(place, LocationSource.PHONE)) {
                locationOff = false
            } else {
                keep(Location(place, LocationSource.CHOSEN))
            }
            if (told is Travel.Ask && place != from) cityArrivedLate(place)
            if (offPhonesClock(place)) rememberZone()
        }
        // Else the phone found this place while she was picking it, and the window tells her so.
        if ((told as? Travel.Moved)?.place != place) tellMoved(greet = false)
    }

    /**
     * The phone found [place]: it replaces what was kept, and she is told of a move. One off the phone's own clock may
     * be old: it does not replace a city she picked that is on that clock, and otherwise [checkTravel] asks.
     */
    fun foundPlace(place: Place) {
        timesFound++
        lastFound = place
        locationOff = false
        val found = Location(place, LocationSource.PHONE)
        // The phone reports its place each time the app opens, usually the same one: nothing to redo then.
        if (found == location) return
        val offClock = offPhonesClock(place)
        val picked = location?.takeIf { it.source == LocationSource.CHOSEN }?.place
        if (offClock && picked != null && !offPhonesClock(picked)) return
        val from = place()
        // In the first run she is only now saying where she is.
        if (asked() > 0) movedFrom = movedFrom ?: from
        store.transaction {
            keep(found)
            if (place != from) cityArrivedLate(place)
            // "Still in ..." was said of where she was.
            if (offClock && from != null && onAnotherClock(from.timeZone, place, clock.now())) {
                store.settings.remove(STAYED_IN_ZONE_KEY)
            }
        }
        if (!offClock) {
            tellMoved(greet = true)
            return
        }
        // The question was about where she was, and [checkTravel] asks nothing while she is away.
        val asked = travel is Travel.Ask
        travel = null
        if (asked) checkTravel()
    }

    /**
     * She was at [place] since the app came back: the draft and every save waiting that were made for now since then
     * take it, unless she chose the city or edited the entry.
     */
    private fun cityArrivedLate(place: Place) {
        entry.draft?.let { d ->
            val takesIt = d.editing == null && !d.keepsItsCity && isForNow(d)
            if (takesIt) entry.draft = d.inPlace(place)
        }
        val saves =
            toConfirm.filter { save ->
                val e = save.entries.singleOrNull()
                e != null && e.createdAt >= returnedAt && e.id !in settledByHer && isToday(e.at, e.place)
            }
        moveWaiting(saves, place)
    }

    /** She chose its city, or opened it before the app came back: a city that arrives late is not its own. */
    private val EntryDraft.keepsItsCity: Boolean get() = placeChosen || openedAt < returnedAt

    /** The entries saved since the app started that she edited or that keep their city ([keepsItsCity]). */
    private val settledByHer = mutableSetOf<String>()

    private fun keep(kept: Location) {
        val other = LocationSource.entries.single { it != kept.source }
        store.settings.putPlace(kept.source.key, kept.place, replacing = other.key)
        location = kept
    }

    private fun storedLocation(source: LocationSource): Location? =
        store.settings.place(source.key)?.let { Location(it, source) }

    /** A phone from before one location may hold both rows: the phone's stays only while location is allowed. */
    private fun settleLocation() {
        val allowed = platform.locationAllowed
        locationOff = !allowed
        val chosen = storedLocation(LocationSource.CHOSEN) ?: return
        val found = storedLocation(LocationSource.PHONE) ?: return
        keep(if (allowed) found else chosen)
    }

    /** Where this phone is has to be said: there is no place, or the phone's is kept with location off. */
    val ownPlaceNeeded: Boolean
        get() = setup == null && location.let { it == null || (it.source == LocationSource.PHONE && locationOff) }

    /** As [ownPlaceNeeded], before any screen; another phone's calendar needs only a [place], and the Zmanim tab asks. */
    val placeNeeded: Boolean get() = if (viewing) place() == null else ownPlaceNeeded

    /** Bumped on every write, so screens that read the store recompose. */
    var revision: Int by mutableIntStateOf(0)
        private set

    /** What is open, in the order it opened: Today at the root, the page on screen last (ADR 0065). */
    private val stack = mutableStateListOf<Page>(Page.Home(Tab.Today))
    val pages: List<Page> get() = stack

    val entry = DraftCountdown(stack, ::save)

    /** The app lock is up: nothing shows until the user unlocks. */
    var locked: Boolean by mutableStateOf(false)
        private set

    private var leftAt: Instant? = null

    /** When the app last came to the front, or else started. */
    var returnedAt: Instant by mutableStateOf(clock.now())
        private set

    /** The app is on screen: false between [leaveApp] and [returnToApp], when nothing needs to keep time. */
    var inFront: Boolean by mutableStateOf(true)
        private set

    /** Another city chosen on the Zmanim tab; null shows the usual place. */
    var zmanimPlace: Place? by mutableStateOf(null)
        private set

    /** Shows [place] on the Zmanim tab: another city, unless it is this phone's own and needs no asking. */
    fun showZmanimAt(place: Place) {
        zmanimPlace = place.takeIf { ownPlaceNeeded || it != ownPlace() }
    }

    /** The tab under whatever is open over it. */
    val tab: Tab get() = stack.filterIsInstance<Page.Home>().last().tab

    /** The day whose card is open on the Calendar tab, if any. */
    var calendarDay: LocalDate? by mutableStateOf(null)

    /** The calendar was opened from a line on the Today screen, so Back goes back to Today. */
    private var fromToday: Boolean by mutableStateOf(false)

    /** The user picked [tab] in the app's frame. */
    fun selectTab(tab: Tab) {
        DebugLog.note("tab $tab")
        show(tab)
        fromToday = false
    }

    /** Opens [date]'s card on the Calendar tab, from the Today screen; Back, or closing the card, returns to Today. */
    fun showDay(date: LocalDate) {
        show(Tab.Calendar)
        calendarDay = date
        fromToday = true
    }

    /** [tab] over Today, the root, with nothing over it: a draft still open, as its page slides in, is cancelled. */
    private fun show(tab: Tab) {
        cancel()
        stack.removeRange(1, stack.size)
        if (tab != Tab.Today) stack += Page.Home(tab)
    }

    /** Opens [page] on top; one already open, such as a rule from its own source, is gone back to instead. */
    private fun push(page: Page) {
        val open = stack.indexOf(page)
        if (open >= 0) stack.removeRange(open + 1, stack.size) else stack += page
    }

    /** Back: closes the page on top as its own Back or Close button does; another tab goes to Today. */
    fun back() {
        when (val top = stack.last()) {
            Page.Entry -> cancel()
            Page.ShailahList -> closeShailahList()
            Page.BedikahWeek -> closeBedikahWeek()
            is Page.Setting -> closeCard(top.card)
            is Page.Home -> if (top.tab != Tab.Today) selectTab(Tab.Today)
        }
    }

    /** The step on screen, of the first run or new since an update; null when none is. */
    var setup: SetupStep? by mutableStateOf(null)
        private set

    /** Asked for on Welcome: the calendar comes from another phone, with her minhag, and reminders start off. */
    private var fromAnotherPhone = false

    /** [asked] and [neverSetUp] as [setup] began, so a page on its way out keeps its bar and its Back. */
    private var askedBefore = 0
    private var newBefore = false

    init {
        location = storedLocation(LocationSource.PHONE) ?: storedLocation(LocationSource.CHOSEN)
        locked = flag(Flag.APP_LOCK)
        startFirstRun()
        // From before this was kept, or restored: counted from now.
        if (lastOpened() == null) keepOpened()
        store.onLogged = ::sendSoon
    }

    /** The day card was closed: back to Today if it was opened from there, otherwise the calendar stays. */
    fun closeDay() {
        calendarDay = null
        if (fromToday) selectTab(Tab.Today)
    }

    /** Opens [card] on top, or goes back to it when it is already open ([push]). */
    fun open(card: Card) {
        DebugLog.note("card ${card.kind} ${card.key.orEmpty()}")
        push(Page.Setting(card))
    }

    /** Closes [card] if it is on top: what ends once its page is left, or while it slides away, closes no other. */
    fun closeCard(card: Card) {
        if (stack.last() == Page.Setting(card)) stack.removeAt(stack.lastIndex)
    }

    /**
     * The highest [SetupStep.number] this phone was asked: 0 before its first run. One set up before the numbers, or
     * with entries restored from a backup, was asked the first ones. One that shows another's calendar is asked none.
     */
    private fun asked(): Int =
        SetupStep.LATEST.takeIf { viewing }
            ?: store.settings[ASKED_KEY]?.jsonPrimitive?.intOrNull
            ?: if (neverSetUp && !hasEntries) 0 else 1

    /** Shows the first run from its beginning, or nothing once it was gone through. */
    private fun startFirstRun() {
        setup = null
        if (asked() == 0) startSetup()
    }

    val hasEntries: Boolean get() = store.entries.active().isNotEmpty()

    /** No setup was finished on this phone: a new one, or one whose entries came from a backup. */
    private val neverSetUp: Boolean get() = store.settings[SETUP_DONE_KEY] == null

    /** Shows what this phone was not yet asked, if anything. */
    private fun startSetup() {
        askedBefore = asked()
        newBefore = neverSetUp
        setup = steps.firstOrNull()
    }

    /** What this run of [setup] shows. Not kept: the phone's [platform] is set only after a first run begins. */
    private val steps: List<SetupStep> get() = SetupStep.entries.filter { it.number > askedBefore && applies(it) }

    private fun applies(step: SetupStep): Boolean =
        when (step) {
            SetupStep.WELCOME, SetupStep.WHERE -> true

            SetupStep.LANGUAGE -> offers(CardKind.LANGUAGE)

            SetupStep.MINHAG -> !fromAnotherPhone

            // Never a step of its own: [changeCity] opens it.
            SetupStep.ANOTHER_CITY -> false

            SetupStep.CODE -> fromAnotherPhone

            SetupStep.REMINDERS -> !fromAnotherPhone && (newBefore || remindersMayStop())

            SetupStep.FINISH -> askedBefore == 0 && offers(CardKind.TOUR)

            SetupStep.TOUR -> offers(CardKind.TOUR)
        }

    /** Reminders come here now, but not once Android pauses the app. */
    private fun remindersMayStop(): Boolean =
        platform.notificationsAllowed == true && platform.pausesWhenUnused == true && !notificationPrefs().allOff

    /** The step Back on [step] leads to, if any: from the code to Welcome, for a calendar of his own after all. */
    private fun before(step: SetupStep): SetupStep? =
        step.over
            ?: if (step == SetupStep.CODE) SetupStep.WELCOME else steps.lastOrNull { it < step }?.takeIf { step.asks }

    /** The step on screen and those that Back goes to from it, a back stack of their own; empty when none is shown. */
    val setupSteps: List<SetupStep> get() = generateSequence(setup, ::before).toList().asReversed()

    /** Where [step] is among the questions asked here, for its bar; null for what asks nothing or is asked alone. */
    fun progress(step: SetupStep): Progress? {
        val questions = steps.filter { it.asks }
        val at = questions.indexOf(step.over ?: step) + 1
        return Progress(at, questions.size).takeIf { at > 0 && questions.size > 1 }
    }

    /** Back on [step], to the one [before]; null on the first. Does nothing once another step is on screen. */
    fun stepBack(step: SetupStep? = setup): (() -> Unit)? {
        val before = step?.let(::before) ?: return null
        return { if (setup == step) setup = before }
    }

    /** Opens the search for another city over "Where are you?"; Back closes it, and so does picking one. */
    fun changeCity() {
        if (setup == SetupStep.WHERE) setup = SetupStep.ANOTHER_CITY
    }

    /**
     * The step after [step], if it is still on screen, or Today after the last; WHERE waits until a place is known.
     * Welcome goes on to a calendar of this phone's own, or to one [fromAnotherPhone].
     */
    fun nextStep(
        step: SetupStep,
        fromAnotherPhone: Boolean = false,
    ) {
        if (step != setup || (step == SetupStep.WHERE && place() == null)) return
        if (step == SetupStep.WELCOME) {
            this.fromAnotherPhone = fromAnotherPhone
            sharing?.sawEnded()
        }
        val next = steps.firstOrNull { it > step }
        // Past the last question nothing before it is asked again, though what follows is cut short.
        if (next?.asks != true) keepAsked(next?.let { it.number - 1 } ?: SetupStep.LATEST)
        setup = next
    }

    /** Leaves out what follows [step], if it is still on screen, for good. */
    fun endSetup(step: SetupStep) {
        if (step != setup) return
        keepAsked(SetupStep.LATEST)
        setup = null
    }

    /** Asks what is new since this phone was last asked, if anything, once What's new is closed. */
    fun askNew() {
        if (setup != null || locked || asked() >= SetupStep.LATEST || whatsNew() != null) return
        startSetup()
        if (setup == null) keepAsked(SetupStep.LATEST)
    }

    /** Every step up to [number] was shown or passed over; after a first run Today also offers past periods. */
    private fun keepAsked(number: Int) =
        store.transaction {
            val firstRun = asked() == 0
            // Setup before the numbers always asked for notifications and kept no word of it: no prompt may show again.
            if (!neverSetUp && store.settings[ASKED_KEY] == null) setFlag(Flag.NOTIFICATIONS_ASKED, true)
            put(SETUP_DONE_KEY, JsonPrimitive(true))
            put(ASKED_KEY, JsonPrimitive(number))
            if (firstRun) {
                setFlag(Flag.PAST_PERIODS_OFFER, true)
                // A new phone has nothing new to see: What's new waits for the next update.
                sawWhatsNew()
            }
        }

    /** What Today shows once after an update, past the first run and the lock; null until the next update. */
    fun whatsNew(): WhatsNew? {
        val seen = store.settings.text(WHATS_NEW_KEY)
        val running = platform.release
        return WhatsNew(running, seen).takeIf { running.isNotEmpty() && running != seen && setup == null && !locked }
    }

    /** What's new was closed, or had nothing to show for this version. */
    fun sawWhatsNew() = put(WHATS_NEW_KEY, JsonPrimitive(platform.release))

    /** What the card at the top of Today offers, if anything. */
    fun offer(): Offer? = Offer.entries.firstOrNull(::applies)

    private fun applies(offer: Offer): Boolean =
        flag(offer.flag) &&
            when (offer) {
                Offer.REMINDERS_OFF -> platform.notificationsAllowed == false && !notificationPrefs().allOff
                Offer.PAST_PERIODS -> !hasEntries
            }

    fun take(offer: Offer) =
        when (offer) {
            Offer.REMINDERS_OFF -> platform.requestNotifications()
            Offer.PAST_PERIODS -> open(Card(CardKind.PAST_PERIODS))
        }

    /** Not now: past periods are not offered again, nor are reminders until they have come again. */
    fun dismiss(offer: Offer) = setFlag(offer.flag, false)

    /** Remembers that the phone lets reminders come, to say so if it stops. */
    private fun noteReminders() {
        if (platform.notificationsAllowed == true && !flag(Flag.REMINDERS_CAME)) setFlag(Flag.REMINDERS_CAME, true)
    }

    /** The time [chosen] gives at the [snapshot]'s place, for a bedikah in its [slot]. */
    private fun timeOf(
        chosen: AppTime,
        snapshot: Snapshot,
        slot: BedikahSlot? = null,
    ): Instant =
        when (chosen.choice) {
            TimeChoice.USUAL -> {
                notificationPrefs().bedikahAt(
                    chosen.date,
                    checkNotNull(slot?.ofDay) { "Chosen only for a bedikah with a usual time" },
                    snapshot.bedikahDeadline(chosen.date),
                    snapshot.bedikahStart(chosen.date),
                    snapshot.place.timeZone,
                )
            }

            TimeChoice.MIDDAY -> {
                snapshot.bedikahTimeOf(chosen.date)
            }

            TimeChoice.PERIOD_BY_DAY -> {
                snapshot.pastPeriodTime(chosen.date, Onah.DAY)
            }

            TimeChoice.PERIOD_AT_NIGHT -> {
                snapshot.pastPeriodTime(chosen.date, Onah.NIGHT)
            }
        }

    /** The saves not yet confirmed, oldest first; entries gone or deleted left out. */
    private val toConfirm: List<Waiting>
        get() =
            validOrNull { store.settings[TO_CONFIRM_KEY]?.let { ToConfirmCodec.decode(it, ::standing) } }
                .orEmpty()
                .filter { it.entries.isNotEmpty() }

    private fun keepToConfirm(saves: List<Waiting>) = put(TO_CONFIRM_KEY, ToConfirmCodec.encode(saves))

    /** What the confirmation window shows: the entries of the first save waiting for her, none when none is. */
    val confirming: List<StoredEntry> get() = toConfirm.firstOrNull()?.entries.orEmpty()

    /** Whether [confirming] is one entry made for now, so its city is where she is. */
    val confirmingIsForNow: Boolean get() = confirming.singleOrNull()?.let { isToday(it.at, it.place) } == true

    /** Whether [draft] is of today, so its city is where she is. */
    fun isForNow(draft: EntryDraft): Boolean = isToday(draft.at, draft.place)

    private fun isToday(
        at: Instant,
        place: Place,
    ): Boolean = place.dateOf(at) == place.dateOf(clock.now())

    /** She said [confirming] was made at [to]. */
    fun correctPlace(to: Place) {
        if (!mayEdit()) return
        val forNow = confirmingIsForNow
        settledByHer += confirming.map { it.id }
        store.transaction {
            moveWaiting(toConfirm.take(1), to)
            choseCity(to, forNow)
        }
    }

    /** She chose [place] for an entry: with location off, for one made for now ([forNow]) she is there too. */
    private fun choseCity(
        place: Place,
        forNow: Boolean,
    ) {
        if (forNow && !platform.locationAllowed) chooseDefaultPlace(place)
    }

    /** Moves [saves] to [to] as [inPlace] does, but a time the app chose is chosen again there ([timeOf]). */
    private fun moveWaiting(
        saves: List<Waiting>,
        to: Place,
    ) {
        if (saves.isEmpty()) return
        val there = snapshotOf(to)
        store.transaction {
            for (save in saves) {
                for (e in save.entries) {
                    // Behind the old city that day may still be going on there: never a time still ahead.
                    val again = save.appTimes[e.id]?.let { timeOf(it, there, e.bedikahSlot).coerceAtMost(there.now) }
                    store.entries.edit(e.id, at = again ?: draftOf(e).inPlace(to).at, place = to)
                }
            }
            entriesChanged()
        }
    }

    /** She confirmed [confirming]: the next save waiting, if any, shows. */
    fun confirmed() = keepToConfirm(toConfirm.drop(1))

    /** Edit on the window: its entry opens instead. */
    fun editConfirming() {
        val entry = confirming.singleOrNull() ?: return
        confirmed()
        openEntry(entry.id)
    }

    /** The entries [write] saved or answered, all or none: they wait to be confirmed, one already waiting only once. */
    private fun saved(write: () -> Waiting) =
        store.transaction {
            val save = write()
            val ids = save.entries.map { it.id }
            val others =
                toConfirm
                    .map { other -> other.copy(entries = other.entries.filter { it.id !in ids }) }
                    .filter { it.entries.isNotEmpty() }
            keepToConfirm(others + save)
            entriesChanged()
        }

    /** Every entry write ends here: screens recompose, and Today's offer ends once an entry stands. */
    private fun entriesChanged() {
        if (flag(Flag.PAST_PERIODS_OFFER) && store.entries.active().isNotEmpty()) dismiss(Offer.PAST_PERIODS)
        revision++
    }

    // Settings

    /** The rules of her minhag, without her decisions, bedikos or a rav's answers, for the tour's made-up calendar. */
    fun minhagRules(): HalachicSettings = store.settings.minhagRules()

    fun halachic(): HalachicSettings = store.settings.halachic()

    /** Kept while the settings stay the same: it caches the zmanim that take most of an engine run. Not thread-safe. */
    private fun halachicClock(settings: HalachicSettings = halachic()): HalachicClock =
        kept?.takeIf { it.rules == settings.time } ?: HalachicClock(settings.time).also { kept = it }

    private var kept: HalachicClock? = null

    /**
     * The engine's answer about the entries at [at] in the calendar's [place]; null with no place. Kept while nothing
     * it depends on changes, so paging the calendar reuses its runs. Not thread-safe.
     */
    private fun snapshot(at: Instant = clock.now()): Snapshot? {
        val place = place() ?: return null
        val key = SnapshotKey(revision, place, halachic(), at)
        snapshotKept?.takeIf { it.first == key }?.let { return it.second }
        return snapshotOf(place, at).also { snapshotKept = key to it }
    }

    /** The engine's answer about [entries], the stored ones unless given, at [place] at [at]. */
    private fun snapshotOf(
        place: Place,
        at: Instant = clock.now(),
        entries: List<Entry> = store.entries.forEngine(),
    ): Snapshot {
        val settings = halachic()
        return Engine.snapshot(entries, settings, place, at, halachicClock(settings))
    }

    private data class SnapshotKey(
        val revision: Int,
        val place: Place,
        val settings: HalachicSettings,
        val at: Instant,
    )

    private var snapshotKept: Pair<SnapshotKey, Snapshot>? = null

    /**
     * Picks a preset, with its times (ADR 0042). Custom returns to the rules she last edited in it, or else starts from
     * the minhag in use (ADR 0048), and keeps the times in use: hers do not come back once a named preset replaced them.
     */
    fun choosePreset(id: PresetId) {
        if (!mayEdit()) return
        val chosen =
            if (id == PresetId.CUSTOM) {
                val current = halachic()
                val stored = store.settings.storedRules()
                val start =
                    if (SettingsCodec.rules.any { it.key in stored }) {
                        SettingsCodec.decode(stored + (SettingsCodec.PRESET to PresetId.CUSTOM.key))
                    } else {
                        Presets.custom(current.base)
                    }
                start.copy(time = current.time)
            } else {
                Presets.of(id)
            }
        store.settings.saveHalachic(chosen)
        revision++
    }

    /** Starts Custom again from the rules and times of the named preset [base], after she confirms. */
    fun startCustomFrom(base: PresetId) {
        if (!mayEdit()) return
        store.settings.saveHalachic(Presets.custom(base))
        revision++
    }

    /** Sets the calendar's times; under a named minhag, she has confirmed that it becomes Custom, starting from it. */
    fun setCalendarTimes(rules: TimeRules) {
        if (!mayEdit()) return
        val settings = halachic()
        val custom = if (settings.isEditable) settings else Presets.custom(settings.preset)
        // Dawn is a rule of the preset, not a calendar time: it stays as it is.
        store.settings.saveHalachic(custom.copy(time = rules.copy(dawn = custom.time.dawn)))
        revision++
    }

    /** The shitos on for each luach time, kept on this phone. */
    fun shitos(): Map<LuachZman, List<Shita>> = store.settings.shitos()

    fun setShitos(
        zman: LuachZman,
        shitos: List<Shita>,
    ) {
        store.settings.saveShitos(zman, shitos)
        revision++
    }

    fun resetShitos() {
        store.settings.resetShitos()
        revision++
    }

    /** The bedikos of the seven days she is reminded of, or none (ADR 0103). */
    fun remindOfBedikos(plan: BedikahPlan) {
        if (!mayEdit()) return
        store.transaction {
            store.settings.saveBedikahPlan(plan)
            // Off for good, not only while hidden: turned on again, the phone's reminders start off.
            if (plan.keepsNone) setNotificationPrefs(notificationPrefs())
        }
        revision++
    }

    /** Sets one rule of Custom. False when refused: under a named preset, for an option this version lacks, or here. */
    fun setRule(
        key: String,
        value: String,
    ): Boolean {
        if (!mayEdit()) return false
        val changed = SettingsCodec.change(halachic(), key, value) ?: return false
        store.settings.saveHalachic(changed)
        revision++
        return true
    }

    fun flag(flag: Flag): Boolean = store.settings[flag.key]?.jsonPrimitive?.booleanOrNull ?: false

    fun setFlag(
        flag: Flag,
        on: Boolean,
    ) = put(flag.key, JsonPrimitive(on))

    /** Keeps a setting on this phone; screens that read it recompose. */
    private fun put(
        key: String,
        value: JsonElement,
    ) {
        store.settings.put(key, value)
        revision++
    }

    private fun storedAutoSaveSeconds(): Int? = store.settings[AutoSave.SETTING_KEY]?.jsonPrimitive?.intOrNull

    /** Patterns waiting for a decision, and the vest kavua in effect or uprooted, for the Vest kavua card. */
    fun kavuahs(now: Instant = clock.now()): KavuaState {
        val snapshot = snapshot(now) ?: return KavuaState()
        return KavuaState(snapshot.kavuaSuggestions, snapshot.kavuahs, now)
    }

    fun ravQuestions(now: Instant = clock.now()): List<RavQuestion> = snapshot(now)?.ravQuestions.orEmpty()

    /** Saves her rav's [answer] to [question], one of [SettingsCodec.answersTo]; null takes it back. */
    fun answerRav(
        question: RavQuestion,
        answer: String?,
    ) {
        if (!mayEdit()) return
        store.settings.answerRav(question, answer)
        revision++
    }

    /**
     * Her answer about a day of the seven with no bedikah: she [checked] it, saved as a bedikah at a time that counts
     * for it, or missed it, saved so the engine adds a day or starts again, by her preset.
     */
    fun answerMissingBedikah(
        date: LocalDate,
        checked: Boolean,
    ) {
        if (!mayEdit()) return
        val snapshot = snapshot() ?: return
        val time = AppTime(date, TimeChoice.MIDDAY)
        // She is asked only about a day she keeps with none recorded, so its first kept slot is open.
        if (checked) {
            val first =
                checkNotNull(
                    snapshot
                        .day(date)
                        .sevenDay
                        ?.times
                        ?.firstOrNull(),
                ) { "Asked about a day she keeps" }
            return checkOff(first.slot, date, time)
        }
        saved {
            Waiting(store.entries.add(EntryType.MISSED_BEDIKAH, timeOf(time, snapshot), snapshot.place), time)
        }
    }

    /** Accepts or ignores a pattern, or (with [choice] null) takes the decision back. */
    fun decideKavua(
        pattern: KavuaPattern,
        choice: KavuaChoice?,
        cancelsOnahBeinonis: Boolean? = null,
    ) {
        if (!mayEdit()) return
        store.settings.decideKavua(pattern.key, choice?.let { KavuaDecision(pattern.key, it, cancelsOnahBeinonis) })
        revision++
    }

    /** The auto-save countdown in whole seconds, 0 for off. */
    fun autoSaveSeconds(): Int = storedAutoSaveSeconds() ?: AutoSave.DEFAULT.inWholeSeconds.toInt()

    fun setAutoSaveSeconds(seconds: Int) = put(AutoSave.SETTING_KEY, JsonPrimitive(seconds))

    fun placeLookup(): PlaceLookup = PlaceLookup.of(store.settings.text(PlaceLookup.SETTING_KEY))

    fun setPlaceLookup(lookup: PlaceLookup) = put(PlaceLookup.SETTING_KEY, JsonPrimitive(lookup.key))

    /**
     * The notification settings: per phone, never backed up. The bedikos' are off while she is reminded of none, as
     * their switch is not shown then (ADR 0103).
     */
    fun notificationPrefs(): NotificationPrefs {
        val prefs = store.settings[NOTIFICATIONS_KEY]?.let { NotificationPrefsCodec.decode(it) } ?: NotificationPrefs()
        return if (halachic().bedikos.keepsNone) prefs.turned(ReminderKind.BEDIKAH, false) else prefs
    }

    fun setNotificationPrefs(prefs: NotificationPrefs) {
        // Setup, which asks for this elsewhere, was not gone through on a phone that shows another's calendar.
        val firstOn = viewing && notificationPrefs().allOff && !prefs.allOff
        put(NOTIFICATIONS_KEY, NotificationPrefsCodec.encode(prefs))
        if (firstOn && platform.notificationsAllowed != true) platform.requestNotifications()
    }

    /** The reminders over [span], and those already due that still matter; none with no place. */
    fun reminders(span: ReminderSpan): ReminderSchedule {
        val snapshot = snapshot() ?: return ReminderSchedule(emptyList(), emptyList())
        return Reminders.schedule(
            snapshot,
            notificationPrefs(),
            span,
            checkedOff = handledBedikos(store.entries.active(), snapshot),
            hers = !viewing,
        )
    }

    /** Why this Android phone may stop the reminders, by what `Platform` names the same; asked behind the app too. */
    fun backupsNeeded(
        pausesWhenUnused: Boolean?,
        hasNeverSleepingList: Boolean,
    ): Set<BackupReminders> =
        setOfNotNull(
            BackupReminders.SAMSUNG.takeIf { hasNeverSleepingList && !flag(Flag.NEVER_SLEEPING) },
            BackupReminders.PAUSED.takeIf { pausesWhenUnused == true },
        )

    /** Whether a reminder about something over at [ends] may show now: not once it is, nor on Shabbos or Yom Tov. */
    fun mayRemind(ends: Instant): Boolean = clock.now() < ends && snapshot()?.resting != true

    /** When to ask her to open the app, by the phone's clock, where [which] may stop reminders; none with no place. */
    fun backups(which: Set<BackupReminders>): List<LocalDateTime> {
        val snapshot = snapshot() ?: return emptyList()
        val phones = TimeZoneContext.System.currentTimeZone()
        val opened = lastOpened()?.toLocalDateTime(phones) ?: return emptyList()
        return Reminders.backups(
            snapshot,
            notificationPrefs(),
            opened.date,
            clock.now().toLocalDateTime(phones),
            which,
        )
    }

    /** When the app was last on screen; a rebuild of the reminders behind it does not count. */
    private fun lastOpened(): Instant? =
        store.settings[LAST_OPENED_KEY]
            ?.jsonPrimitive
            ?.longOrNull
            ?.let(Instant::fromEpochMilliseconds)

    /** Kept without a new [revision]: no screen shows it. */
    private fun keepOpened() = store.settings.put(LAST_OPENED_KEY, JsonPrimitive(clock.now().toEpochMilliseconds()))

    /** A platform setting outside the store changed: screens read it again. */
    fun platformChanged() {
        revision++
        noteReminders()
    }

    /** Searches through the chosen lookup, with the city list in the app behind it. */
    suspend fun search(query: String): List<PlaceMatch> {
        if (query.isBlank()) return emptyList()
        val offline = BundledPlaces.service()
        return ChosenLocationService(placeLookup(), offline, platform.phoneLookup(offline)).search(query.trim())
    }

    /**
     * Saves past periods as sightings, each closed by an estimated hefsek and mikvah when they fit before the next;
     * the latest only with [wentToMikvah]. False with no place, or where this phone may not.
     */
    fun savePastPeriods(
        periods: List<PastPeriod>,
        wentToMikvah: Boolean,
    ): Boolean {
        if (!mayEdit()) return false
        val place = place() ?: return false
        if (periods.isEmpty()) return true
        val now = clock.now()
        val saved = sightings().mapTo(mutableSetOf()) { it.date }
        val snapshot = snapshotOf(place, now)
        val chosen =
            periods
                .filter { it.date !in saved }
                .map {
                    AppTime(it.date, if (it.onah == Onah.DAY) TimeChoice.PERIOD_BY_DAY else TimeChoice.PERIOD_AT_NIGHT)
                }.associateBy { timeOf(it, snapshot) }
        val times = chosen.keys.filter { it < now }.sorted()
        if (times.isEmpty()) return true
        saved {
            val begun = times.map { store.entries.add(EntryType.SIGHTING, it, place) }
            val sightingTimes =
                store.entries
                    .forEngine()
                    .filter { it.type == EntryType.SIGHTING }
                    .map { it.at }
            val closed =
                times.flatMap { start ->
                    val next = sightingTimes.firstOrNull { it > start }
                    when {
                        next != null -> closePeriod(start, next, fitsOnly = true, place)
                        wentToMikvah -> closePeriod(start, now, fitsOnly = false, place)
                        else -> emptyList()
                    }
                }
            Waiting(begun + closed, begun.zip(times) { sighting, at -> sighting.id to chosen.getValue(at) }.toMap())
        }
        return true
    }

    /** Saves the hefsek and mikvah that most likely closed a past period begun at [start] ([Snapshot.closing]). */
    private fun closePeriod(
        start: Instant,
        limit: Instant,
        fitsOnly: Boolean,
        place: Place,
    ): List<StoredEntry> =
        snapshotOf(place).closing(start, limit, fitsOnly).map { (type, at) -> store.entries.add(type, at, place) }

    /** The stored sightings, newest first and one a day. */
    fun sightings(): List<StoredEntry> =
        store.entries
            .active()
            .filter { it.type == EntryType.SIGHTING }
            .sortedByDescending { it.at }
            .distinctBy { it.date }

    /** The number of sightings stored, for the Ready summary. */
    fun sightingCount(): Int = store.entries.active().count { it.type == EntryType.SIGHTING }

    /** The Zmanim tab for [date] at [place]. */
    fun zmanim(
        date: LocalDate,
        place: Place,
        full: Boolean,
    ): ZmanimDay = zmanimDay(date, place, halachicClock(), if (full) shitos() else emptyMap())

    fun now(): Instant = clock.now()

    /** Where the calendar's times are worked out for: here, or while another's is shown, by its latest entry so far. */
    fun place(): Place? = theirPlace() ?: ownPlace()

    private fun theirPlace(): Place? =
        if (viewing) {
            store.entries
                .active()
                .lastOrNull { it.at <= clock.now() }
                ?.place
        } else {
            null
        }

    /** Where this phone is, for its own zmanim. */
    fun ownPlace(): Place? = location?.place

    /** The Today screen at [now], or null with no place to work out times for. */
    fun today(now: Instant = clock.now()): TodayState? {
        val snapshot = snapshot(now) ?: return null
        val today = snapshot.today
        val ticks = ticksAt(today.afterOnah, today.sevenDay)
        return TodayState(
            today.view,
            snapshot.date,
            today.dayName,
            today.hebrewDate,
            snapshot.place,
            ticks,
            inSevenDays = today.sevenDay != null,
        )
    }

    /** The bedikos to check off: those an onah calls for while it does, else those she keeps that day of the seven. */
    private fun ticksAt(
        afterOnah: BedikahAfterOnah?,
        sevenDay: SevenDay?,
    ): List<BedikahTick> {
        val stored = store.entries.active()
        if (afterOnah != null) {
            val since = stored.filter { it.at >= afterOnah.since }
            return bedikahTicks(List(afterOnah.count) { BedikahSlot.AfterOnah }, since)
        }
        if (sevenDay == null) return emptyList()
        return dayTicks(sevenDay, stored)
    }

    /**
     * A day of the seven days' bedikos: those she keeps, and any other recorded in a slot of the day, from [stored] as
     * the engine files them, marked when too late.
     */
    private fun dayTicks(
        day: SevenDay,
        stored: List<StoredEntry>,
    ): List<BedikahTick> {
        val facts = day.bedikos.associateBy { it.entryId }
        val entries = stored.filter { it.id in facts }
        val slots = DAY_SLOTS.filter { s -> s in day.times.map { it.slot } || entries.any { it.bedikahSlot == s } }
        return bedikahTicks(slots, entries) { facts.getValue(it.id) }
    }

    /** The seven days so far, each with its bedikos, for the week page; empty outside the seven days. */
    fun bedikahDays(now: Instant = clock.now()): List<BedikahDay> {
        val snapshot = snapshot(now) ?: return emptyList()
        val stored = store.entries.active()
        return snapshot.sevenDaysSoFar.map {
            BedikahDay(
                it.date,
                it.day,
                dayTicks(it, stored),
                it.date == snapshot.date,
            )
        }
    }

    fun openBedikahWeek() = push(Page.BedikahWeek)

    fun closeBedikahWeek() {
        stack -= Page.BedikahWeek
    }

    /**
     * A bedikah tick of [date] (today when null) was tapped. An open one is checked off at once. A checked
     * one, or one held by a shailah, opens its entry, to fix it or delete it.
     */
    fun tapBedikah(
        tick: BedikahTick,
        date: LocalDate? = null,
    ) {
        val entry = tick.entry
        when (tick.state) {
            TickState.DONE, TickState.QUESTION -> entry?.let { openEntry(it.id) }
            TickState.OPEN -> checkOff(tick.slot, date)
        }
    }

    /**
     * Saves the bedikah [slot] as done: now, or at its usual time on a day before ([date]). The reminder's Done
     * button does the same.
     */
    fun checkOff(
        slot: BedikahSlot,
        date: LocalDate? = null,
    ) = checkOff(slot, date, chosen = null)

    /** As [checkOff], at the time [chosen] gives, or else as [bedikahTime] has it. */
    private fun checkOff(
        slot: BedikahSlot,
        date: LocalDate?,
        chosen: AppTime?,
    ) {
        if (!mayEdit()) return
        val now = clock.now()
        val snapshot = snapshot(now) ?: return
        val place = snapshot.place
        val day = date ?: snapshot.bedikahDate(now, place).date
        // Once is enough: a second tap, or Done on a reminder already checked off in the app, saves nothing; after one
        // too early or late, a bedikah done again is saved.
        val open =
            when (slot) {
                BedikahSlot.AfterOnah -> snapshot.today.afterOnah != null
                is BedikahSlot.OfDay -> (day to slot) !in handledBedikos(store.entries.active(), snapshot)
            }
        if (!open) return
        val time = chosen ?: usualOf(slot, day, snapshot)
        val at = time?.let { timeOf(it, snapshot, slot) } ?: now
        saved { Waiting(store.entries.add(EntryType.BEDIKAH, at, place, slot = slot), time) }
    }

    /** A new shailah about the day's first open bedikah. Today's counts down; an earlier day's waits for Save. */
    fun askAboutBedikah(day: BedikahDay) {
        if (!mayEdit()) return
        val snapshot = snapshot() ?: return
        val slot = day.ticks.firstOrNull { it.state == TickState.OPEN }?.slot
        val base =
            if (day.isToday) {
                newDraft(EntryType.SHAILAH, snapshot.place)
            } else {
                newDraft(
                    EntryType.SHAILAH,
                    snapshot.place,
                    day.date,
                    slot?.let { bedikahTime(it, day.date, snapshot) },
                )
            }
        entry.draft = base.copy(kind = ShailahKind.BEDIKAH, slot = slot)
    }

    /** When bedikah [slot] of [day] is saved: now for today's or the one after an onah, else its usual time. */
    private fun bedikahTime(
        slot: BedikahSlot,
        day: LocalDate,
        snapshot: Snapshot,
    ): Instant = usualOf(slot, day, snapshot)?.let { timeOf(it, snapshot, slot) } ?: snapshot.now

    /** The choice of bedikah [slot]'s usual time on [day]; null for one done now, today's or the one after an onah. */
    private fun usualOf(
        slot: BedikahSlot,
        day: LocalDate,
        snapshot: Snapshot,
    ): AppTime? = AppTime(day, TimeChoice.USUAL).takeIf { day != snapshot.date && slot.ofDay != null }

    /** When in the day the bedikah is; null for the one after an onah. */
    private val BedikahSlot.ofDay: BedikahTime? get() = (this as? BedikahSlot.OfDay)?.time

    /** The month [offset] months from this one, a Hebrew month with [hebrew]; null with no place to work out times for. */
    fun month(
        offset: Int,
        hebrew: Boolean,
        now: Instant = clock.now(),
    ): MonthGrid? {
        val snapshot = snapshot(now) ?: return null
        return grid(monthAt(snapshot.date, offset, hebrew), hebrew, now)
    }

    /** Kept with the snapshot they were drawn from, so paging back costs nothing. Not thread-safe. */
    private fun grid(
        days: ClosedRange<LocalDate>,
        hebrew: Boolean,
        now: Instant,
    ): MonthGrid? {
        val snapshot = snapshot(now) ?: return null
        if (gridsOf !== snapshot) {
            grids.clear()
            gridsOf = snapshot
        }
        return grids.getOrPut(days to hebrew) {
            val parshas = KosherZmanim(halachic().time)
            val inIsrael = halachicClock().inIsrael(snapshot.place)
            spanGrid(days, hebrew, snapshot.date, { parshas.parsha(it, inIsrael) }, snapshot::tints)
        }
    }

    private var gridsOf: Snapshot? = null
    private val grids = mutableMapOf<Pair<ClosedRange<LocalDate>, Boolean>, MonthGrid>()

    /**
     * The other calendar's icon cycles off, overlay, main (the old main becomes the overlay); main's turns overlay off.
     */
    fun tapCalendar(hebrew: Boolean) {
        when {
            hebrew == flag(Flag.HEBREW_CALENDAR) -> setFlag(Flag.OTHER_DATES, false)
            flag(Flag.OTHER_DATES) -> setFlag(Flag.HEBREW_CALENDAR, hebrew)
            else -> setFlag(Flag.OTHER_DATES, true)
        }
    }

    /** The next day with onah beinonis by day, if one is ahead. */
    fun nextOnahBeinonis(now: Instant): LocalDate? = snapshot(now)?.nextOnahBeinonis()

    /** The day card for [date], or null with no place. */
    fun day(
        date: LocalDate,
        now: Instant = clock.now(),
    ): DayState? {
        val snapshot = snapshot(now) ?: return null
        val day = snapshot.day(date)
        val stored = store.entries.active().associateBy { it.id }
        return DayState(
            date = date,
            hebrewDate = day.hebrewDate,
            status = day.standing,
            onahs = day.onahs,
            entries = day.entryIds.mapNotNull(stored::get),
            zmanim = day.zmanim,
            counts = day.counts,
            isFuture = date > snapshot.date,
            isToday = date == snapshot.date,
            action = day.action,
            place = snapshot.place,
            bedikos = day.sevenDay?.let { dayTicks(it, stored.values.toList()) }.orEmpty(),
            preparation = day.preparation,
            mikvahHeld = day.mikvahHeld,
        )
    }

    /**
     * The day card's button on [date]. Today behaves like the Today screen's button; on a past day the screen has
     * no countdown (see [newDraft]).
     */
    fun pressOn(
        date: LocalDate,
        action: Action,
    ) {
        if (!mayEdit()) return
        val place = place() ?: return
        if (date == place.dateOf(clock.now())) press(action) else entry.draft = newDraft(action.type, place, date)
    }

    /** The entry's type changed. The time she pressed, set or saved comes back with a type that has a time. */
    override fun pickType(type: EntryType) {
        entry.edit { d ->
            // From her own time, the day she means by the new type; else the day the screen shows.
            if (type == d.type) d else d.movedTo(type, d.ownTime?.let { meantDate(type, it, d.place) } ?: entryDay(d))
        }
    }

    /**
     * The entry's day changed. Its time of day stays, or it takes that day's [usualTime]; a time she set moves by
     * the same number of days, so it comes back on the day she picked.
     */
    override fun pickDate(date: LocalDate) {
        entry.edit { d ->
            val days = entryDay(d).daysUntil(date)
            d.copy(ownTime = d.ownTime?.plus(days, DateTimeUnit.DAY, d.place.timeZone)).movedTo(d.type, date)
        }
    }

    override fun pickPlace(to: Place) = entry.edit { it.inPlace(to).copy(placeChosen = true) }

    /**
     * This entry [to] another place. A time she set keeps its moment; a hefsek or mikvah, or a day still waiting for
     * its time, stays on the day it showed, at that day's time there, or at [savedAt].
     */
    private fun EntryDraft.inPlace(to: Place): EntryDraft =
        when {
            to == place -> this
            type.isOfADay || !timeChosen -> copy(place = to, at = savedAt(to) ?: timeInPlace(to))
            else -> copy(place = to)
        }

    /** When it is saved, having no time she gave, once moved [to] a place ([Snapshot.timeInPlace]). */
    private fun EntryDraft.timeInPlace(to: Place): Instant =
        snapshotOf(to).timeInPlace(type, at, place, to, editing?.id).wholeMillisUp()

    /** The moment it is stored with, if that was at [to] and she changed neither its type nor its day since. */
    private fun EntryDraft.savedAt(to: Place): Instant? = editing?.takeIf { asSaved && it.place == to }?.at

    /** This entry as a [type] of [date], at its [timeOn] that day, unless it is saved and still on its own day. */
    private fun EntryDraft.movedTo(
        type: EntryType,
        date: LocalDate,
    ): EntryDraft {
        val kept = editing != null && type == this.type && entryDay(type, at, place) == date
        return copy(type = type, at = if (kept) at else timeOn(type, date, place), asSaved = asSaved && kept)
    }

    /** A hefsek's or mikvah's [usualTime] of [date] at [place]. Others keep their time, or noon still to choose. */
    private fun EntryDraft.timeOn(
        type: EntryType,
        date: LocalDate,
        place: Place,
    ): Instant = usualTime(type, date, place, except = editing?.id) ?: ownTime ?: Estimates.noon(date, place)

    /** The entry's time of day changed; its day stays. A time she set is her own: it stays through type changes. */
    override fun pickClock(time: LocalTime) {
        entry.edit { d ->
            val tz = d.place.timeZone
            val at =
                d.at
                    .toLocalDateTime(tz)
                    .date
                    .atTime(time)
                    .instantIn(tz)
            d.copy(at = at, ownTime = at)
        }
    }

    /** The day an entry of [type] at [at] is of as the engine counts it ([entryDate]): the entry screen's Day row. */
    fun entryDay(
        type: EntryType,
        at: Instant,
        place: Place,
    ): LocalDate = snapshotOf(place).entryDate(type, at, place)

    private fun entryDay(d: EntryDraft): LocalDate = entryDay(d.type, d.at, d.place)

    /** The day she most likely means by an entry of [type] at [at] in [place] ([Snapshot.meantDate]). */
    private fun meantDate(
        type: EntryType,
        at: Instant,
        place: Place,
    ): LocalDate = snapshotOf(place).meantDate(type, at, place)

    /** When a hefsek or mikvah of [date] at [place] is saved ([Snapshot.usualTime]); null for other types. */
    internal fun usualTime(
        type: EntryType,
        date: LocalDate,
        place: Place,
        except: String? = null,
    ): Instant? = snapshotOf(place).usualTime(type, date, place, except)?.wholeMillisUp()

    /** Sunset on [date] at [place], for the helper line under the entry form. */
    fun sunset(
        date: LocalDate,
        place: Place,
    ): Instant = halachicClock().boundaries(date, place).sunset

    /** Places of earlier entries, newest first. */
    fun recentPlaces(): List<Place> = EntryChoices.recentPlaces(store.entries.active())

    fun press(action: Action) {
        if (!mayEdit()) return
        entry.draft = newDraft(action.type, place() ?: return)
    }

    /**
     * An entry at [place]. From a press (no [date]) it counts down to save. On an earlier [date] it waits for Save, at
     * [at] if known.
     */
    private fun newDraft(
        type: EntryType,
        place: Place,
        date: LocalDate? = null,
        at: Instant? = null,
    ): EntryDraft {
        val now = clock.now()
        val today by lazy { snapshotOf(place, now).today }
        val draft =
            EntryDraft(
                type,
                at ?: now,
                place,
                AutoSave(if (date == null) autoSaveDuration() else null),
                ownTime = at ?: now.takeIf { date == null },
                hidden = hiddenTypes { today } + setOfNotNull(EntryType.SHAILAH.takeIf { type == EntryType.HEFSEK }),
                openedAt = now,
            )
        if (at != null) return draft
        // A mikvah pressed while mikvah night has not come (a mis-tap in the seven days) keeps the press time.
        if (type == EntryType.MIKVAH && date == null && today.kind == PeriodKind.SEVEN_DAYS) return draft
        return draft.movedTo(type, date ?: meantDate(type, now, place))
    }

    /** The countdown for this phone: the auto-save setting, scaled by the accessibility timeout. */
    fun autoSaveDuration(): Duration? = AutoSave.durationFor(storedAutoSaveSeconds(), platform::accessibilityTimeout)

    /** Closes the entry screen. The open-shailos list stays under it. */
    override fun cancel() {
        entry.draft = null
    }

    override fun showMore() = entry.edit { it.copy(showMore = true) }

    override fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    ) = entry.edit { it.copy(countsForVestos = forVestos, countsForKavua = forKavua) }

    override fun pickKind(kind: ShailahKind) = entry.edit { it.copy(kind = kind) }

    override fun pickSlot(slot: BedikahSlot) = entry.edit { it.copy(slot = slot) }

    override fun pickOutcome(outcome: ShailahOutcome) = entry.edit { it.copy(outcome = outcome) }

    override fun setNote(note: String) = entry.edit { it.copy(note = note) }

    /** Not of another phone's calendar: no copy of it is made here. */
    fun canExport(): Boolean = canEdit && platform.canPickFiles && phoneCrypto() != null

    /**
     * Whether this phone has [kind]'s card: a row to it shows only then. What she deleted stays on her phone, so on
     * another the card would say that nothing was.
     */
    fun offers(kind: CardKind): Boolean =
        when (kind) {
            CardKind.LANGUAGE -> platform.canChooseLanguage

            CardKind.BACKUP -> canEdit && platform.backupName != null

            CardKind.EXPORT -> canExport()

            CardKind.DELETED -> canEdit

            CardKind.CUSTOM -> halachic().isEditable

            CardKind.SHARING -> sharing != null

            CardKind.SHARE_AGREE -> !viewing && sharing?.goesOn == false

            CardKind.SHARE_CODE, CardKind.SYNC_SERVER -> sharing?.on == false

            // Until either of them stops, his phone checks for changes; how often is asked only for a server of one's own.
            CardKind.SYNC_EVERY -> viewing && sharing?.let { it.goesOn && it.server.isNotEmpty() } == true

            CardKind.TOUR -> platform.memoryDriver != null

            else -> true
        }

    /** Whether this phone sends reminders of [kind]: a hefsek and the bedikos are for the one who does them. */
    fun offers(kind: ReminderKind): Boolean =
        when (kind) {
            ReminderKind.HEFSEK -> !viewing
            ReminderKind.BEDIKAH -> !viewing && !halachic().bedikos.keepsNone
            else -> true
        }

    /** Everything entered, sealed with [passphrase]. The key derivation takes about a second, off the main thread. */
    suspend fun exportFile(passphrase: String): ByteArray {
        val crypto = phoneCrypto() ?: error("Export is not available")
        val text = RecordsFile.write(store)
        return withContext(Dispatchers.Default) { ExportFile.seal(text, passphrase, crypto) }
    }

    /** The app as a problem report names it, and where reports go (ADR 0095). */
    val reportedApp: ReportedApp
        get() = ReportedApp(APP_NAME, platform.appVersion, "help@40seah.org", "$REPOSITORY/issues")

    /** A full problem report as of now (ADR 0049), with exact places and times. */
    suspend fun report(): Report =
        clock.now().let { Report(reportedApp, problemSections(store, sharing, place(), it), made = it) }

    /** A name for the export that says nothing about what the app is for. */
    fun exportName(): String = "$APP_NAME-${clock.now().utcDate()}.$APP_NAME"

    /** Restores [file]: its records are replayed, so entries on this phone stay and the newer change wins. */
    suspend fun importFile(
        file: ByteArray,
        passphrase: String,
    ): ImportResult {
        val crypto = phoneCrypto() ?: return ImportResult.NOT_A_FILE
        val text =
            try {
                withContext(Dispatchers.Default) { ExportFile.open(file, passphrase, crypto) }
            } catch (e: ExportFileException) {
                return when (e.reason) {
                    ExportFileException.Reason.NOT_AN_EXPORT -> ImportResult.NOT_A_FILE
                    ExportFileException.Reason.TOO_NEW -> ImportResult.TOO_NEW
                    ExportFileException.Reason.WRONG_PASSPHRASE -> ImportResult.WRONG_PASSPHRASE
                }
            }
        try {
            store.transaction {
                RecordsFile.apply(store, text)
                entriesChanged()
            }
            DebugLog.note("entries imported")
        } catch (e: NewerDataException) {
            return ImportResult.TOO_NEW
        } catch (e: IllegalArgumentException) {
            return ImportResult.NOT_A_FILE
        } catch (e: IllegalStateException) {
            return ImportResult.NOT_A_FILE
        }
        sendSoon()
        return ImportResult.DONE
    }

    /** The app came to the front: it locks again after [LOCK_GRACE] away. */
    fun returnToApp() {
        keepOpened()
        settleLocation()
        returnedAt = clock.now()
        platform.onReturn()
        noteReminders()
        inFront = true
        // Back on the clock of the place it asks about: no wait for the phone to find her.
        (travel as? Travel.Ask)?.let { if (!offPhonesClock(it.place)) travel = null }
        val left = leftAt
        if (flag(Flag.APP_LOCK) && (left == null || clock.now() - left >= LOCK_GRACE)) locked = true
        syncNow()
    }

    fun unlock() {
        locked = false
    }

    /** The app went to the background or the phone locked: an entry still counting down saves at once. */
    fun leaveApp() {
        inFront = false
        leftAt = clock.now()
        keepOpened()
        // Allowed since she opened the app, as in setup.
        noteReminders()
        entry.leaveApp()
        platform.onLeave()
        if (sharing?.plan()?.soon == true) platform.finishAfterLeaving(syncInBackground())
    }

    private fun save() {
        // Left open as submitted, it would be tried again on leaving the app.
        if (!mayEdit()) return cancel()
        val d = entry.draft ?: return
        if (d.editing != null) {
            saved {
                store.entries.edit(
                    d.editing.id,
                    type = d.type,
                    at = d.at,
                    place = d.place,
                    note = d.note,
                    kind = d.kind,
                    slot = d.slot,
                )
                val counted = store.entries.setCounts(d.editing.id, d.countsForVestos, d.countsForKavua)
                // A note on the answer, from before the two notes were one, was moved into the note when opened.
                val isShailah = d.type == EntryType.SHAILAH
                Waiting(if (isShailah) store.entries.answerShailah(d.editing.id, d.outcome) else counted)
            }
            entry.draft = null
            settledByHer += d.editing.id
            closeListWhenNoneOpen()
            return
        }
        val slot = d.slot ?: likelySlot(d)
        store.transaction {
            saved {
                val made =
                    store.entries.add(d.type, d.at, d.place, d.note, kind = d.kind, outcome = d.outcome, slot = slot)
                if (d.keepsItsCity) settledByHer += made.id
                Waiting(made)
            }
            choseCity(d.place, forNow = d.placeChosen && isForNow(d))
        }
        entry.draft = null
    }

    /**
     * The bedikah a new [d] most likely fills when none was picked: the one after an onah while it is needed, else
     * the first of its day still open. Null for other entries.
     */
    private fun likelySlot(d: EntryDraft): BedikahSlot? {
        if (!d.aboutBedikah) return null
        val then = snapshotOf(d.place, d.at).today
        return ticksAt(then.afterOnah, then.sevenDay).firstOrNull { it.state == TickState.OPEN }?.slot
    }

    /** Opens a saved entry to change or delete it, in place of a day's card. Only Save saves: there is no countdown. */
    fun openEntry(id: String) {
        val e = standing(id) ?: return
        calendarDay = null
        entry.draft = draftOf(e)
    }

    /** The entry [id], unless it is gone or deleted. */
    private fun standing(id: String): StoredEntry? = store.entries.get(id)?.takeUnless { it.deleted }

    /** The saved entry [e] as the entry screen changes it. */
    private fun draftOf(e: StoredEntry): EntryDraft =
        EntryDraft(
            e.type,
            e.at,
            e.place,
            AutoSave(null),
            ownTime = e.at.takeUnless { e.type.isOfADay },
            editing = e,
            countsForVestos = e.countsForVestos,
            countsForKavua = e.countsForKavua,
            // A shailah has one note; one on its answer, saved before, joins it.
            note = listOfNotNull(e.note, e.answerNote).joinToString("\n"),
            kind = e.shailahKind,
            outcome = e.shailahOutcome,
            slot = e.bedikahSlot,
            hidden = hiddenTypes(),
        )

    /** Stopped nursing, unless she is still counted as nursing after a birth ([Status.nursing]) by the [status] now. */
    private fun hiddenTypes(today: () -> Today? = { snapshot()?.today }): Set<EntryType> {
        val nursing = halachic().vestos.afterBirth == AfterBirth.WHILE_NURSING && today()?.nursing == true
        return setOfNotNull(EntryType.STOPPED_NURSING.takeUnless { nursing })
    }

    /** Deletes the entry being changed: it moves to Recently deleted, and nothing waits for it. */
    override fun deleteEditing() {
        if (!mayEdit()) return
        val d = entry.draft ?: return
        val id = d.editing?.id ?: return
        store.transaction {
            store.entries.delete(id)
            // Written without it, so an entry restored later is not asked about.
            keepToConfirm(toConfirm)
            entriesChanged()
        }
        entry.draft = null
        closeListWhenNoneOpen()
    }

    /** Deleted entries, most recently deleted first, for the Recently deleted card. */
    fun recentlyDeleted(): List<StoredEntry> = store.entries.recentlyDeleted()

    fun restore(id: String) {
        if (!mayEdit()) return
        store.transaction {
            store.entries.restore(id)
            entriesChanged()
        }
    }

    /** Shailahs with no answer yet, oldest first: the open-shailos list. */
    fun openShailahs(): List<StoredEntry> =
        store.entries
            .active()
            .filter { it.type == EntryType.SHAILAH && it.shailahOutcome == ShailahOutcome.PENDING }
            .sortedBy { it.at }

    /** Opens the open-shailos list, from Today's line, however many are open. */
    fun openShailahList() = push(Page.ShailahList)

    fun closeShailahList() {
        stack -= Page.ShailahList
    }

    /**
     * Answers the shailah [id] at once: a swipe on the open-shailos list (right for OK, left and confirmed for
     * Niddah).
     */
    fun answerNow(
        id: String,
        outcome: ShailahOutcome,
    ) {
        if (!mayEdit()) return
        val before = store.entries.get(id) ?: return
        saved { Waiting(store.entries.answerShailah(id, outcome, before.answerNote)) }
        closeListWhenNoneOpen()
    }

    /** The list closes with its last open shailah. */
    private fun closeListWhenNoneOpen() {
        if (openShailahs().isEmpty()) closeShailahList()
    }

    /** What the Today screen would show if the shailah [id] were answered [outcome]. */
    fun previewAnswer(
        id: String,
        outcome: ShailahOutcome,
    ): TodayView? = place()?.let { preview(store.entries.forEngine(), id, outcome, it) }

    /** What the Today screen would show if the shailah on the entry screen were saved with its answer. */
    fun previewDraft(d: EntryDraft): TodayView {
        val shailah = Entry(DRAFT_ID, EntryType.SHAILAH, d.at, d.place, aboutBedikah = d.aboutBedikah)
        val others = store.entries.forEngine().filter { it.id != d.editing?.id }
        return preview(others + shailah, DRAFT_ID, d.outcome, d.place)
    }

    /** What Today would show at [place] now, if the shailah [id] among [entries] were answered [outcome]. */
    private fun preview(
        entries: List<Entry>,
        id: String,
        outcome: ShailahOutcome,
        place: Place,
    ): TodayView = snapshotOf(place, entries = entries).preview(id, outcome)

    internal companion object {
        const val SETUP_DONE_KEY = "setup-done"

        /** The highest number of a [SetupStep] this phone was asked; kept on the phone only. */
        const val ASKED_KEY = "asked"

        /** When the app was last on screen, in epoch milliseconds; kept on the phone only. */
        const val LAST_OPENED_KEY = "last-opened"
        const val NOTIFICATIONS_KEY = "notifications"

        /** The version whose notes What's new last showed; kept on the phone only, like every key not shared. */
        const val WHATS_NEW_KEY = "whats-new-seen"

        /** The saves waiting to be confirmed ([ToConfirmCodec]); kept on the phone only too. */
        const val TO_CONFIRM_KEY = "to-confirm"

        /** The time zone the phone was in when she said she is still at her place; kept on the phone only too. */
        const val STAYED_IN_ZONE_KEY = "stayed-in-zone"

        /** The id of a shailah on the entry screen, for its preview; never saved. */
        const val DRAFT_ID = "draft-shailah"

        /** How long the app may be away before it locks again: a short grace period. */
        val LOCK_GRACE: Duration = 60.seconds

        /** How long after the last change her calendar is sent, so that a few made together go out once. */
        private val SEND_AFTER = 1.minutes
    }
}
