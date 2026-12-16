package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ExportFile
import app.fortyseah.data.ExportFileException
import app.fortyseah.data.LocalStore
import app.fortyseah.data.NewerDataException
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.SettingsRepository
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.exportCipher
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.Report
import app.fortyseah.diagnostics.ReportMail
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.ChosenLocationService
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.place.PlaceMatch
import app.fortyseah.engine.rules.AfterBirth
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Kavua
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.engine.rules.slot
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.Shita
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.plusDays
import app.fortyseah.engine.time.utcDate
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.Counting
import app.fortyseah.ui.entry.DraftCountdown
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.DayCounts
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.NotificationPrefsCodec
import app.fortyseah.ui.model.OnahDetail
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PastPeriods
import app.fortyseah.ui.model.Reminder
import app.fortyseah.ui.model.Reminders
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.ZmanimDay
import app.fortyseah.ui.model.bedikahTicks
import app.fortyseah.ui.model.dayCounts
import app.fortyseah.ui.model.gridRange
import app.fortyseah.ui.model.handledBedikos
import app.fortyseah.ui.model.monthAt
import app.fortyseah.ui.model.on
import app.fortyseah.ui.model.onahsOn
import app.fortyseah.ui.model.preparationOn
import app.fortyseah.ui.model.problemSections
import app.fortyseah.ui.model.sevenDaysOn
import app.fortyseah.ui.model.spanGrid
import app.fortyseah.ui.model.todayView
import app.fortyseah.ui.model.zmanimRows
import app.fortyseah.ui.place.BundledPlaces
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
import app.fortyseah.ui.res.settings_home
import app.fortyseah.ui.res.settings_kavua
import app.fortyseah.ui.res.settings_language
import app.fortyseah.ui.res.settings_minhag
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.settings_place_lookup
import app.fortyseah.ui.res.settings_shabbos
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import app.fortyseah.zmanim.ui.res.zmanim_settings
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearMonth
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.measureTimedValue
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app's name in file names and reports; also the export file's extension. */
private const val APP_NAME = "40seah"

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

    /** Asks for the current location, with the phone's permission prompt if needed. The answer comes later. */
    fun requestLocation() {}

    /** Whether [requestLocation] can do anything on this phone. */
    val canRequestLocation: Boolean get() = false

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

    /** Whether the phone lets this app post notifications. */
    val notificationsAllowed: Boolean get() = true

    /** Asks for permission to post notifications, with the phone's prompt if needed. */
    fun requestNotifications() {}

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

    /** The app's version as the store lists it, or "" where there is none. */
    val appVersion: String get() = ""

    /** Whether the user turned animations off on the phone. */
    val reduceMotion: Boolean get() = false

    /** Whether the phone itself shows the time on the 24 hour clock ("16:29"), as its own clock does. */
    val uses24HourClock: Boolean get() = false

    /** Opens the phone's email app with a message filled in, for the person to send; false with none. Null: no email. */
    val mail: ((ReportMail) -> Boolean)? get() = null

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
    /** Stored the other way round, as the setting was first named. */
    val inverted: Boolean = false,
) {
    APP_LOCK("app-lock"),
    HEBREW_CALENDAR("calendar-hebrew"),
    OTHER_DATES("calendar-other-dates"),
    CALENDAR_STRIP_HINTED("calendar-strip-hinted"),
    ZMANIM_STRIP_HINTED("zmanim-strip-hinted"),

    /** The Zmanim page shows every luach time that is on, not only the key times. */
    ZMANIM_ALL("zmanim-all-times"),
    BEDIKAH_TICKS("bedikah-ticks-hidden", inverted = true),
}

/** A switch, read again whenever a setting changes. */
@Composable
fun AppModel.rememberFlag(flag: Flag): Boolean = remember(revision) { flag(flag) }

/** The halachic settings, read again whenever a setting changes. */
@Composable
fun AppModel.rememberHalachic(): HalachicSettings = remember(revision) { halachic() }

/** The luach list, read again whenever a setting changes. */
@Composable
fun AppModel.rememberShitos(): Map<LuachZman, List<Shita>> = remember(revision) { shitos() }

/** Where times are worked out for ([AppModel.place]), read again when a setting or the current place changes. */
@Composable
fun AppModel.rememberPlace(): Place? = remember(revision, currentPlace) { place() }

/** A one-time hint's "shown" call, which turns [flag] on, or null once it has been shown. */
@Composable
fun AppModel.rememberHint(flag: Flag): (() -> Unit)? = if (rememberFlag(flag)) null else ({ setFlag(flag, true) })

enum class ImportResult { DONE, WRONG_PASSPHRASE, NOT_A_FILE, TOO_NEW }

/**
 * The setting cards, each opened over Settings (or as a first-run step), with its [title] and the [icon] on its
 * Settings row. A rule and a topic of rules take their titles from what they open.
 */
enum class CardKind(
    val title: StringResource?,
    val icon: LineIcon? = null,
) {
    LANGUAGE(Res.string.settings_language, LineIcon.GLOBE),
    MINHAG(Res.string.settings_minhag, LineIcon.BOOK),

    /** Custom's own page: the preset it starts from, then every rule, each opening its own card. */
    CUSTOM(Res.string.settings_custom),
    RULE(null),
    HOME(Res.string.settings_home, LineIcon.HOME),
    PLACE_LOOKUP(Res.string.settings_place_lookup, LineIcon.PIN),
    PAST_PERIODS(Res.string.settings_past_periods, LineIcon.HISTORY),
    CALENDAR(Res.string.settings_calendar, LineIcon.CALENDAR),
    AUTO_SAVE(Res.string.settings_auto_save, LineIcon.TIMER),
    BEDIKOS(Res.string.settings_bedikos, LineIcon.CHECK),
    KAVUA(Res.string.settings_kavua, LineIcon.REPEAT),

    /** The Zmanim settings page (ADR 0042): its rows open [ZMAN] cards. */
    ZMANIM(ZmanimRes.string.zmanim_settings, LineIcon.CLOCK),
    ZMAN(null),

    NOTIFICATIONS(Res.string.settings_notifications, LineIcon.BELL),
    SHABBOS(Res.string.settings_shabbos, LineIcon.SUNSET),
    DISCREET(Res.string.settings_discreet, LineIcon.EYE_OFF),
    APP_LOCK(Res.string.settings_app_lock, LineIcon.LOCK),
    BACKUP(Res.string.settings_backup, LineIcon.CLOUD),
    EXPORT(Res.string.settings_export, LineIcon.EXPORT),
    DELETED(Res.string.settings_deleted, LineIcon.TRASH),

    /** Help: the sources of rulings, each opening its own card. */
    SOURCES(Res.string.settings_sources, LineIcon.QUESTION),
    SOURCE(null),
    ABOUT(Res.string.settings_about, LineIcon.INFO),

    /** Report a problem, under Advanced while debug mode is on (ADR 0049). */
    REPORT(DiagnosticsRes.string.report_problem, LineIcon.MAIL),

    /** Another city for the Zmanim tab: a search, not a setting. */
    ZMANIM_CITY(ZmanimRes.string.zmanim_other_city),
}

/**
 * An open card; [key] names the rule for [CardKind.RULE] or the zmanim table row for [CardKind.ZMAN], [source] the
 * source for [CardKind.SOURCE].
 */
data class Card(
    val kind: CardKind,
    val key: String? = null,
    val source: Source? = null,
)

/** The Vest kavua card's content, as of [now]. */
data class KavuaState(
    val suggestions: List<KavuaPattern> = emptyList(),
    val kavuahs: List<Kavua> = emptyList(),
    val now: Instant = Instant.DISTANT_PAST,
)

enum class SetupStep {
    LANGUAGE,
    PLACES,
    HOME,
    PAST_PERIODS,
    READY,
}

/** The Today screen's content for one moment. */
data class TodayState(
    val view: TodayView,
    val weekday: DayOfWeek,
    val hebrewDate: HebrewLocalDate,
    val place: Place,
    /** Today's bedikos to check off in the seven days, or the one after an onah; none otherwise. */
    val ticks: List<BedikahTick> = emptyList(),
)

/** The entry being made: everything filled in from the button press, editable until it saves. */
data class EntryDraft(
    val type: EntryType,
    /** The effective time: the press, the time chosen, or a hefsek's or mikvah's usual time. Pausing never moves it. */
    val at: Instant,
    val place: Place?,
    override val autoSave: AutoSave,
    val showMore: Boolean = type in EntryChoices.more,
    /** The time she pressed, set or saved, kept while the type is a hefsek or mikvah so it comes back after. */
    val ownTime: Instant? = null,
    /** The id of the saved entry being changed; null for a new entry. */
    val editing: String? = null,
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
) : Counting<EntryDraft> {
    /** The type chips: the main ones, and the rest once More… is open. */
    val types: List<EntryType>
        get() =
            (EntryChoices.main + EntryChoices.more.takeIf { showMore }.orEmpty())
                .filter { it !in hidden || it == type }

    /** A hefsek or mikvah: of a day or night, with no time of its own ([EntryChoices.dayOnly]). */
    val dayOnly: Boolean get() = type in EntryChoices.dayOnly

    /** Its time is known: a hefsek's or mikvah's usual time, or her own. Else (a past day) it must be chosen. */
    val timeChosen: Boolean get() = dayOnly || ownTime != null

    override val complete: Boolean get() = place != null && timeChosen

    override fun withAutoSave(autoSave: AutoSave) = copy(autoSave = autoSave)

    /** A bedikah, or a shailah about one: either fills a bedikah's place in the day. */
    val aboutBedikah: Boolean
        get() = type == EntryType.BEDIKAH || (type == EntryType.SHAILAH && kind == ShailahKind.BEDIKAH)

    fun placeOr(fallback: Place?): Place? = place ?: fallback

    /** The time zone the entry's times are in: its place's, else [fallback]'s. */
    fun zone(fallback: Place?): TimeZone? = placeOr(fallback)?.timeZone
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

/**
 * The shailah card: one shailah's answer being recorded (spec, "Shailah card"). Picking an answer starts the
 * countdown, as on the entry screen; a change to an answer saved before has no countdown and saves with Save.
 */
data class AnswerDraft(
    val shailah: StoredEntry,
    /** The answer picked; pending until one is. */
    val outcome: ShailahOutcome,
    /** A note on the answer, such as which rav answered; blank is none. */
    val note: String,
    override val autoSave: AutoSave,
    /** Opened from the open-shailos list: the arrows and a swipe move to the next or previous open one. */
    val fromList: Boolean,
) : Counting<AnswerDraft> {
    /** Something can be saved: an answer is picked, or an answer saved before is being changed. */
    override val complete: Boolean
        get() = outcome != ShailahOutcome.PENDING || shailah.shailahOutcome != ShailahOutcome.PENDING

    override fun withAutoSave(autoSave: AutoSave) = copy(autoSave = autoSave)
}

/** A shailah's answer as it was before the one just saved, for Undo. */
data class PreviousAnswer(
    val outcome: ShailahOutcome,
    val note: String?,
    /** The answer just saved, for the Undo bar's line. */
    val saved: ShailahOutcome,
)

/** An entry just saved, for the Undo bar. */
data class JustSaved(
    val entry: StoredEntry,
    /** When it was saved: Undo is offered for [AppModel.undoDuration] from then, whichever screen is open. */
    val savedAt: Instant,
    /** It was deleted, not saved: Undo brings it back. */
    val deleted: Boolean = false,
    /** A shailah's answer was saved: Undo puts back the one before. */
    val answered: PreviousAnswer? = null,
    /** A bedikah was checked off from a tick, where no screen closes after the save. */
    val checkedOff: Boolean = false,
)

/**
 * The state behind the shared screens: reads entries and settings from [store], runs the engine, and makes every
 * write. All calls come from the main thread, so the store's writes stay in one place.
 */
class AppModel(
    private val store: LocalStore,
    platform: Platform = NoPlatform,
    private val clock: Clock = Clock.System,
) : EntryActions,
    AnswerActions {
    /** What the phone supplies: the activity sets it, and restores [NoPlatform] when destroyed. */
    var platform: Platform = platform
        set(value) {
            field = value
            if (setup != null && !setupMoved) setup = firstStep()
        }

    private var setupMoved = false

    private var current: Place? by mutableStateOf(null)

    /**
     * The phone's current place, set by the platform when it has a fix. The last one is kept on the phone, so
     * the app opens with it and reminders scheduled in the background use it.
     */
    var currentPlace: Place?
        get() = current
        set(value) {
            // The phone reports its place each time the app opens, usually the same one: nothing to redo then.
            if (value == current) return
            current = value
            if (value != null) store.settings.putPlace(LAST_PLACE_KEY, value)
        }

    /** Bumped on every write, so screens that read the store recompose. */
    var revision: Int by mutableIntStateOf(0)
        private set

    val entry = DraftCountdown<EntryDraft>(::save)

    /** The shailah card on screen: the answer being recorded. */
    val answer = DraftCountdown<AnswerDraft>(::saveAnswer)

    var shailahList: Boolean by mutableStateOf(false)
        private set

    /** The week sheet of bedikos is open over Today. */
    var bedikahWeek: Boolean by mutableStateOf(false)
        private set

    var justSaved: JustSaved? by mutableStateOf(null)
        private set

    /** Open setting cards, the top one last. */
    var cards: List<Card> by mutableStateOf(emptyList())
        private set

    /** The app lock is up: nothing shows until the user unlocks. */
    var locked: Boolean by mutableStateOf(false)
        private set

    private var leftAt: Instant? = null

    /** The app is on screen: false between [leaveApp] and [returnToApp], when nothing needs to keep time. */
    var inFront: Boolean by mutableStateOf(true)
        private set

    /** Another city chosen on the Zmanim tab; null shows the usual place. */
    var zmanimPlace: Place? by mutableStateOf(null)

    var tab: Tab by mutableStateOf(Tab.Today)
        private set

    /** The day whose card is open on the Calendar tab, if any. */
    var calendarDay: LocalDate? by mutableStateOf(null)

    /** The calendar was opened from a line on the Today screen, so Back goes back to Today. */
    private var fromToday: Boolean by mutableStateOf(false)

    /** The user picked [tab] in the bottom bar. */
    fun selectTab(tab: Tab) {
        DebugLog.note("tab $tab")
        this.tab = tab
        fromToday = false
    }

    /** Opens [date]'s card on the Calendar tab, from the Today screen; Back, or closing the card, returns to Today. */
    fun showDay(date: LocalDate) {
        tab = Tab.Calendar
        calendarDay = date
        fromToday = true
    }

    /** The first-run step on screen, or null once setup is done. */
    var setup: SetupStep? by mutableStateOf(null)
        private set

    init {
        current = store.settings.place(LAST_PLACE_KEY)
        locked = flag(Flag.APP_LOCK)
        if (store.settings[SETUP_DONE_KEY] == null) {
            if (store.entries.active().isEmpty()) {
                setup = firstStep()
            } else {
                store.settings.put(SETUP_DONE_KEY, JsonPrimitive(true))
            }
        }
    }

    /**
     * Something is open over the tabs that Back closes: an entry, the shailah answer, a card, or the calendar
     * opened from Today.
     */
    val hasOverlay: Boolean
        get() =
            entry.draft != null || answer.draft != null || shailahList || bedikahWeek || cards.isNotEmpty() ||
                zmanimPlace != null ||
                fromToday ||
                (setup != null && setup != firstStep())

    /** The phone's Back: closes the top thing open, one at a time. */
    fun back() {
        when {
            entry.draft != null || answer.draft != null -> cancel()
            shailahList -> shailahList = false
            bedikahWeek -> bedikahWeek = false
            cards.isNotEmpty() -> cards = cards.dropLast(1)
            zmanimPlace != null -> zmanimPlace = null
            fromToday -> backToToday()
            setup != null -> setup?.let { step -> steps().getOrNull(steps().indexOf(step) - 1)?.let { moveTo(it) } }
        }
    }

    /** The day card was closed: back to Today if it was opened from there, otherwise the calendar stays. */
    fun closeDay() {
        if (fromToday) backToToday() else calendarDay = null
    }

    private fun backToToday() {
        calendarDay = null
        selectTab(Tab.Today)
    }

    /** Opens [card] on top; one already open, such as a rule from its own source, is gone back to instead. */
    fun open(card: Card) {
        DebugLog.note("card ${card.kind} ${card.key.orEmpty()}")
        val open = cards.indexOf(card)
        cards = if (open >= 0) cards.take(open + 1) else cards + card
    }

    fun closeCard() {
        cards = cards.dropLast(1)
    }

    private fun steps(): List<SetupStep> =
        SetupStep.entries.filter {
            it != SetupStep.LANGUAGE ||
                platform.canChooseLanguage
        }

    private fun firstStep(): SetupStep = steps().first()

    /** The next first-run step; after Ready, setup is done and Today opens. */
    fun nextStep() {
        val step = setup ?: return
        val next = steps().getOrNull(steps().indexOf(step) + 1)
        if (next == null) {
            put(SETUP_DONE_KEY, JsonPrimitive(true))
            // Reminders are on by default; Start is when the phone asks to allow them.
            platform.requestNotifications()
        }
        moveTo(next)
    }

    /** Opens a first-run step from the Ready summary. */
    fun goToStep(step: SetupStep) {
        if (setup != null) moveTo(step)
    }

    private fun moveTo(step: SetupStep?) {
        setup = step
        setupMoved = true
    }

    // Settings

    fun halachic(): HalachicSettings = store.settings.halachic()

    /** Kept while the settings stay the same: it caches the zmanim that take most of an engine run. Not thread-safe. */
    private fun halachicClock(settings: HalachicSettings = halachic()): HalachicClock =
        kept?.takeIf { it.rules == settings.time }?.clock
            ?: KeptClock(settings.time, HalachicClock(settings.time)).also { kept = it }.clock

    private class KeptClock(
        val rules: TimeRules,
        val clock: HalachicClock,
    )

    private var kept: KeptClock? = null

    /**
     * Picks a preset, with its times (ADR 0042). Custom returns to the rules she last edited in it, or else starts from
     * the minhag in use (ADR 0048), and keeps the times in use: hers do not come back once a named preset replaced them.
     */
    fun choosePreset(id: PresetId) {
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
        changeSettings("preset $id") { it.saveHalachic(chosen) }
    }

    /** Starts Custom again from the rules and times of the named preset [base], after she confirms. */
    fun startCustomFrom(base: PresetId) = changeSettings("custom from $base") { it.saveHalachic(Presets.custom(base)) }

    /** Sets the calendar's times; under a named minhag, she has confirmed that it becomes Custom, starting from it. */
    fun setCalendarTimes(rules: TimeRules) {
        val settings = halachic()
        val custom = if (settings.isEditable) settings else Presets.custom(settings.preset)
        changeSettings("times $rules") { it.saveHalachic(custom.copy(time = rules)) }
    }

    /** The shitos on for each luach time, kept on this phone. */
    fun shitos(): Map<LuachZman, List<Shita>> = store.settings.shitos()

    fun setShitos(
        zman: LuachZman,
        shitos: List<Shita>,
    ) = changeSettings("shitos $zman = $shitos") { it.saveShitos(zman, shitos) }

    fun resetShitos() = changeSettings("shitos reset") { it.resetShitos() }

    /** Sets one rule of Custom. False when it is refused: under a named preset, or an option this version lacks. */
    fun setRule(
        key: String,
        value: String,
    ): Boolean {
        val changed = SettingsCodec.change(halachic(), key, value) ?: return false
        changeSettings("rule $key = $value") { it.saveHalachic(changed) }
        return true
    }

    fun flag(flag: Flag): Boolean = (store.settings[flag.key]?.jsonPrimitive?.booleanOrNull ?: false) != flag.inverted

    fun setFlag(
        flag: Flag,
        on: Boolean,
    ) = put(flag.key, JsonPrimitive(on != flag.inverted))

    /** Keeps a setting on this phone; screens that read it recompose. */
    private fun put(
        key: String,
        value: JsonElement,
    ) = changeSettings("$key = $value") { it.put(key, value) }

    /** Notes a written entry in debug mode's log by its type, id and state, never its place, time or note. */
    private fun StoredEntry.logged(): StoredEntry =
        also { DebugLog.note("entry $type $id, deleted $deleted, answer $shailahOutcome") }

    /** Changes the settings, noted in debug mode's log as [what], which never names a place; screens recompose. */
    private fun changeSettings(
        what: String,
        change: (SettingsRepository) -> Unit,
    ) {
        DebugLog.note("setting $what")
        change(store.settings)
        revision++
    }

    private fun storedAutoSaveSeconds(): Int? = store.settings[AutoSave.SETTING_KEY]?.jsonPrimitive?.intOrNull

    /** Patterns waiting for a decision, and the vest kavua in effect or uprooted, for the Vest kavua card. */
    fun kavuahs(now: Instant = clock.now()): KavuaState {
        val place = place() ?: return KavuaState()
        val today = now.toLocalDateTime(place.timeZone).date
        val settings = halachic()
        val timeline =
            Engine.computeTimeline(store.entries.forEngine(), settings, place, today, today, halachicClock(settings))
        return KavuaState(timeline.kavuaSuggestions, timeline.kavuahs, now)
    }

    /** Accepts or ignores a pattern, or (with [choice] null) takes the decision back. */
    fun decideKavua(
        pattern: KavuaPattern,
        choice: KavuaChoice?,
        cancelsOnahBeinonis: Boolean? = null,
    ) = changeSettings("kavua ${pattern.key} = $choice") { settings ->
        settings.decideKavua(pattern.key, choice?.let { KavuaDecision(pattern.key, it, cancelsOnahBeinonis) })
    }

    /** The auto-save countdown in whole seconds, 0 for off. */
    fun autoSaveSeconds(): Int = storedAutoSaveSeconds() ?: AutoSave.DEFAULT.inWholeSeconds.toInt()

    fun setAutoSaveSeconds(seconds: Int) = put(AutoSave.SETTING_KEY, JsonPrimitive(seconds))

    /** The home location, used when the phone's location is not known. */
    fun homePlace(): Place? = store.settings.place(HOME_KEY)

    fun setHomePlace(place: Place?) =
        changeSettings("home ${if (place == null) "removed" else "set"}") {
            if (place == null) it.remove(HOME_KEY) else it.putPlace(HOME_KEY, place)
        }

    fun placeLookup(): PlaceLookup =
        PlaceLookup.of(store.settings[PlaceLookup.SETTING_KEY]?.jsonPrimitive?.contentOrNull)

    fun setPlaceLookup(lookup: PlaceLookup) = put(PlaceLookup.SETTING_KEY, JsonPrimitive(lookup.key))

    /** The notification settings: per phone, never backed up. */
    fun notificationPrefs(): NotificationPrefs =
        store.settings[NOTIFICATIONS_KEY]?.let { NotificationPrefsCodec.decode(it) } ?: NotificationPrefs()

    fun setNotificationPrefs(prefs: NotificationPrefs) = put(NOTIFICATIONS_KEY, NotificationPrefsCodec.encode(prefs))

    /** The rolling reminder schedule from [now], or none with no place to work out times for. */
    fun reminders(now: Instant = clock.now()): List<Reminder> {
        val place = place() ?: return emptyList()
        val settings = halachic()
        return Reminders.schedule(
            store.entries.forEngine(),
            settings,
            notificationPrefs(),
            place,
            now,
            clock = halachicClock(settings),
            checkedOff = handledBedikos(store.entries.active()),
        )
    }

    /** A platform setting outside the store changed: screens read it again. */
    fun platformChanged() {
        revision++
    }

    /** Searches through the chosen lookup, with the city list in the app behind it. */
    suspend fun search(query: String): List<PlaceMatch> {
        if (query.isBlank()) return emptyList()
        val offline = BundledPlaces.service()
        return ChosenLocationService(placeLookup(), offline, platform.phoneLookup(offline)).search(query.trim())
    }

    /**
     * Saves past periods as sightings, each closed by an estimated hefsek and mikvah when they fit before the next;
     * the latest only with [wentToMikvah]. False with no place.
     */
    fun savePastPeriods(
        periods: List<PastPeriod>,
        wentToMikvah: Boolean,
    ): Boolean {
        val place = place() ?: return false
        if (periods.isEmpty()) return true
        val halachicClock = halachicClock()
        val now = clock.now()
        val saved = sightingDates().toSet()
        val times =
            periods
                .filter { it.date !in saved }
                .map { PastPeriods.instant(it, halachicClock.boundaries(it.date, place)) }
                .filter { it < now }
                .sorted()
        times.forEach { store.entries.add(EntryType.SIGHTING, it, place).logged() }
        val sightings =
            store.entries
                .forEngine()
                .filter { it.type == EntryType.SIGHTING }
                .map { it.at }
        times.forEachIndexed { i, start ->
            val next = sightings.filter { it > start }.minOrNull()
            if (next == null) {
                if (wentToMikvah) closePeriod(start, now, fitsOnly = false, place)
            } else {
                closePeriod(start, next, fitsOnly = true, place)
            }
        }
        revision++
        return true
    }

    /**
     * Judged only by the entries up to [start]. With [fitsOnly], only when mikvah night comes before [limit];
     * otherwise each is held just before [limit].
     */
    private fun closePeriod(
        start: Instant,
        limit: Instant,
        fitsOnly: Boolean,
        place: Place,
    ) {
        val settings = halachic()
        val clock = halachicClock(settings)

        fun upTo(t: Instant) = store.entries.forEngine().filter { it.at <= t }
        val after = Engine.status(upTo(start + 1.minutes), settings, place, start + 1.minutes, clock).next
        if (after !is NextEntry.Hefsek) return
        val hefsek = PastPeriods.beforeDeadline(after.earliestDeadline)
        if (fitsOnly && hefsek >= limit) return
        val hefsekAt = minOf(hefsek, limit - 2.minutes)
        val mikvahAt = mikvahAfter(upTo(hefsekAt), hefsekAt, settings, place, clock) ?: return
        if (fitsOnly && mikvahAt >= limit) return
        store.entries.add(EntryType.HEFSEK, hefsekAt, place).logged()
        store.entries.add(EntryType.MIKVAH, minOf(mikvahAt, limit - 1.minutes), place).logged()
    }

    private fun hefsekEntry(
        at: Instant,
        place: Place,
    ) = Entry(ESTIMATED_HEFSEK, EntryType.HEFSEK, at, place)

    private fun mikvahEntry(
        at: Instant,
        place: Place,
    ) = Entry(ESTIMATED_MIKVAH, EntryType.MIKVAH, at, place)

    /** When the mikvah would be after a hefsek at [hefsekAt] added to [entries]: half an hour into mikvah night. */
    private fun mikvahAfter(
        entries: List<Entry>,
        hefsekAt: Instant,
        settings: HalachicSettings,
        place: Place,
        clock: HalachicClock,
    ): Instant? {
        val after = Engine.status(entries + hefsekEntry(hefsekAt, place), settings, place, hefsekAt + 1.minutes, clock)
        return (after.next as? NextEntry.Mikvah)?.night?.let(PastPeriods::intoNight)
    }

    /** The dates of the stored sightings, newest first, for the Past periods card. */
    fun sightingDates(): List<LocalDate> =
        store.entries
            .active()
            .filter { it.type == EntryType.SIGHTING }
            .sortedByDescending { it.at }
            .map { it.date }
            .distinct()

    /** The number of sightings stored, for the Ready summary. */
    fun sightingCount(): Int = store.entries.active().count { it.type == EntryType.SIGHTING }

    /** The Zmanim tab for [date] at [place]. */
    fun zmanim(
        date: LocalDate,
        place: Place,
        full: Boolean,
    ): ZmanimDay {
        val settings = halachic()
        val clock = halachicClock(settings)
        val today = clock.calendarDay(date, place)
        val tomorrow = clock.calendarDay(date.plusDays(1), place)
        val zmanim = KosherZmanim(settings.time)
        val luach = if (full) zmanim.luach(date, place, shitos()) else emptyList()
        val rows = zmanimRows(zmanim.day(date, place), settings.time, luach, today, tomorrow)
        return ZmanimDay(date, today.hebrewDate, today, rows, place)
    }

    fun now(): Instant = clock.now()

    /** Where times are worked out for: the current place, else the home location, else the latest entry's. */
    fun place(): Place? =
        currentPlace ?: homePlace() ?: store.entries
            .active()
            .maxByOrNull { it.at }
            ?.place

    /** The Today screen at [now], or null with no place to work out times for. */
    fun today(now: Instant = clock.now()): TodayState? {
        val place = place() ?: return null
        val entries = store.entries.forEngine()
        val settings = halachic()
        // One clock for both runs, so the zmanim of the history's days are worked out once.
        val clock = halachicClock(settings)
        val (status, took) = measureTimedValue { Engine.status(entries, settings, place, now, clock) }
        DebugLog.note("status ${status.kind} in $took")
        val today = now.toLocalDateTime(place.timeZone).date
        val lastOnahEnd =
            Engine
                .computeTimeline(entries, settings, place, today.plusDays(-LOOK_BACK_DAYS), today, clock)
                .onahs
                .lastOrNull { it.end <= now }
                ?.end
        val moment = clock.classify(now, place)
        val ticks = ticksAt(status, today, place, daily = flag(Flag.BEDIKAH_TICKS))
        val view = todayView(status, place, now, lastOnahEnd)
        // The weekday of the Hebrew day, which begins at sunset like its date.
        return TodayState(view, moment.dayDate.dayOfWeek, moment.hebrewDate, place, ticks)
    }

    /**
     * The bedikos to check off at a moment of [status] on [date]: the one after an onah while it is needed, else
     * the day's own in the seven days ([daily]).
     */
    private fun ticksAt(
        status: Status,
        date: LocalDate,
        place: Place,
        daily: Boolean = true,
    ): List<BedikahTick> {
        val stored = store.entries.active()
        val afterOnah = status.bedikahNeeded
        if (afterOnah != null) {
            val since = stored.filter { it.at >= afterOnah.start }
            return bedikahTicks(List(afterOnah.bedikos) { BedikahSlot.AfterOnah }, since)
        }
        if (!daily || status.sevenDaysOn(date, place.timeZone) == null) return emptyList()
        return dayTicks(date, stored)
    }

    /**
     * The bedikos of the seven days' civil [date] from [stored], each marked when checked off after sunset where it
     * was saved.
     */
    private fun dayTicks(
        date: LocalDate,
        stored: List<StoredEntry>,
    ): List<BedikahTick> = bedikahTicks(DAY_SLOTS, stored.on(date)) { sunset(it.date, it.place) }

    /** The seven days so far, each with its bedikos, for the week sheet; empty outside the seven days. */
    fun bedikahDays(now: Instant = clock.now()): List<BedikahDay> {
        val place = place() ?: return emptyList()
        val settings = halachic()
        val status = statusAt(now, place, settings)
        val today = now.toLocalDateTime(place.timeZone).date
        val cycle = status.sevenDaysOn(today, place.timeZone) ?: return emptyList()
        val stored = store.entries.active()
        return cycle.sevenDays
            .withIndex()
            .filter { it.value <= today }
            .map { (i, date) -> BedikahDay(date, i + 1, dayTicks(date, stored), date == today) }
    }

    fun openBedikahWeek() {
        bedikahWeek = true
    }

    fun closeBedikahWeek() {
        bedikahWeek = false
    }

    /**
     * A bedikah tick of [date] (today when null) was tapped. An open one is checked off at once, with Undo. A
     * checked one opens its entry, to fix its time or delete it; one held by a shailah opens the shailah.
     */
    fun tapBedikah(
        tick: BedikahTick,
        date: LocalDate? = null,
    ) {
        val entry = tick.entry
        when (tick.state) {
            TickState.DONE -> entry?.let { openEntry(it.id) }
            TickState.QUESTION -> entry?.let { openAnswer(it.id) }
            TickState.OPEN -> checkOff(tick.slot, date)
        }
    }

    /**
     * Saves the bedikah [slot] as done, with Undo: now, or at its usual time on a day before ([date]). The
     * reminder's Done button does the same.
     */
    fun checkOff(
        slot: BedikahSlot,
        date: LocalDate? = null,
    ) {
        val place = place() ?: return
        val now = clock.now()
        val tz = place.timeZone
        val day = date ?: now.toLocalDateTime(tz).date
        // Once is enough: a second tap, or Done on a reminder already checked off in the app, saves nothing.
        val settings = halachic()
        val status = statusAt(now, place, settings)
        val open =
            when (slot) {
                BedikahSlot.AfterOnah -> status.bedikahNeeded != null
                is BedikahSlot.OfDay -> (day to slot) !in handledBedikos(store.entries.active())
            }
        if (!open) return
        val at = bedikahTime(slot, day, place, now)
        val saved = store.entries.add(EntryType.BEDIKAH, at, place, slot = slot).logged()
        justSaved = JustSaved(saved, now, checkedOff = true)
        revision++
    }

    /** A new shailah about the day's first open bedikah. Today's counts down; an earlier day's waits for Save. */
    fun askAboutBedikah(day: BedikahDay) {
        val place = place() ?: return
        val slot = day.ticks.firstOrNull { it.state == TickState.OPEN }?.slot
        val base =
            if (day.isToday) {
                newDraft(EntryType.SHAILAH)
            } else {
                newDraft(
                    EntryType.SHAILAH,
                    day.date,
                    slot?.let { bedikahTime(it, day.date, place, clock.now()) },
                )
            }
        entry.draft = base.copy(kind = ShailahKind.BEDIKAH, slot = slot)
    }

    /** When bedikah [slot] of [day] is saved: [now] for today's or the one after an onah, else its usual time. */
    private fun bedikahTime(
        slot: BedikahSlot,
        day: LocalDate,
        place: Place,
        now: Instant,
    ): Instant {
        val tz = place.timeZone
        if (day == now.toLocalDateTime(tz).date || slot !is BedikahSlot.OfDay) return now
        return notificationPrefs().bedikahAt(day, slot.number, sunset(day, place), tz)
    }

    /** The Hebrew date whose daytime falls on [date]. */
    fun hebrewDate(date: LocalDate): HebrewLocalDate = halachicClock().hebrewDate(date)

    /** The month [offset] months from this one, a Hebrew month with [hebrew]; null with no place to work out times for. */
    fun month(
        offset: Int,
        hebrew: Boolean,
        now: Instant = clock.now(),
    ): MonthGrid? {
        val basis = calendarBasis(now) ?: return null
        return grid(monthAt(basis.today, offset, hebrew, basis.clock::hebrewDate), hebrew, now)
    }

    private fun grid(
        days: ClosedRange<LocalDate>,
        hebrew: Boolean,
        now: Instant,
    ): MonthGrid? = calendarBasis(now)?.grid(days, hebrew)

    /** Kept while nothing it depends on changes, so paging back costs nothing. Not thread-safe. */
    private fun calendarBasis(now: Instant): CalendarBasis? {
        val place = place() ?: return null
        val settings = halachic()
        val key = CalendarBasis.Key(revision, place, settings, now)
        basis?.takeIf { it.key == key }?.let { return it }
        val entries = store.entries.forEngine()
        val clock = halachicClock(settings)
        return CalendarBasis(key, entries, projectedEntries(entries, settings, place, now, clock), clock)
            .also { basis = it }
    }

    private var basis: CalendarBasis? = null

    /**
     * The engine walks the whole history whatever the range, so one run covers [WINDOW_MONTHS] either side of the
     * month asked for, and paging nearby reuses it.
     */
    private class CalendarBasis(
        val key: Key,
        private val entries: List<Entry>,
        /** The entries with the next steps on time, for the days ahead; see [projectedEntries]. */
        val projected: List<Entry>?,
        val clock: HalachicClock,
    ) {
        data class Key(
            val revision: Int,
            val place: Place,
            val settings: HalachicSettings,
            val now: Instant,
        )

        private val place = key.place
        private val settings = key.settings
        val today: LocalDate = key.now.toLocalDateTime(place.timeZone).date
        private val parshas = KosherZmanim(settings.time)
        private val inIsrael = clock.inIsrael(place)
        private val grids = mutableMapOf<Pair<ClosedRange<LocalDate>, Boolean>, MonthGrid>()
        private var run: Run? = null

        /** One engine run: the timeline over [days], and the projected one with it. */
        private class Run(
            val days: ClosedRange<LocalDate>,
            val timeline: Timeline,
            val projection: Timeline?,
        )

        fun grid(
            days: ClosedRange<LocalDate>,
            hebrew: Boolean,
        ): MonthGrid =
            grids.getOrPut(days to hebrew) {
                val range = gridRange(days)
                val run =
                    run?.takeIf { range.start >= it.days.start && range.endInclusive <= it.days.endInclusive }
                        ?: runAround(range).also { run = it }
                spanGrid(
                    days,
                    hebrew,
                    run.timeline,
                    place.timeZone,
                    today,
                    clock::hebrewDate,
                    { parshas.parsha(it, inIsrael) },
                    now = key.now,
                    projection = run.projection,
                )
            }

        private fun runAround(range: ClosedRange<LocalDate>): Run {
            val from =
                range.start.yearMonth
                    .minus(WINDOW_MONTHS, DateTimeUnit.MONTH)
                    .firstDay
            val to =
                range.endInclusive.yearMonth
                    .plus(WINDOW_MONTHS, DateTimeUnit.MONTH)
                    .lastDay
            return Run(
                from..to,
                Engine.computeTimeline(entries, settings, place, from, to, clock),
                projected?.let { Engine.computeTimeline(it, settings, place, from, to, clock) },
            )
        }

        private companion object {
            const val WINDOW_MONTHS = 3
        }
    }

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

    /**
     * For the days ahead, the next steps on time: while a hefsek is due, one half an hour before its next deadline;
     * then the mikvah on mikvah night. Null when neither is due.
     */
    private fun projectedEntries(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        clock: HalachicClock,
    ): List<Entry>? {
        val next = Engine.status(entries, settings, place, now, clock).next
        val hefsekAt =
            (next as? NextEntry.Hefsek)?.let { h ->
                listOf(h.nextDate, h.nextDate.plusDays(1))
                    .map { PastPeriods.beforeDeadline(clock.hefsekDeadline(it, place)) }
                    .first { it > now }
            }
        val mikvahAt =
            if (hefsekAt == null) {
                (next as? NextEntry.Mikvah)?.night?.let(PastPeriods::intoNight)
            } else {
                mikvahAfter(entries, hefsekAt, settings, place, clock)
            }
        val projected =
            listOfNotNull(hefsekAt?.let { hefsekEntry(it, place) }, mikvahAt?.let { mikvahEntry(it, place) })
        return projected.takeIf { it.isNotEmpty() }?.let { entries + it }
    }

    /** The day card for [date], or null with no place. */
    fun day(
        date: LocalDate,
        now: Instant = clock.now(),
    ): DayState? {
        val place = place() ?: return null
        val tz = place.timeZone
        val settings = halachic()
        val halachicClock = halachicClock(settings)
        val stored = store.entries.active()
        val entries = stored.map { it.toEngineEntry() }
        val today = now.toLocalDateTime(tz).date
        val zmanim = halachicClock.boundaries(date, place)
        // The status in the middle of the day, or now for today.
        val at = if (date == today) now else zmanim.midday
        // Days ahead show the next steps on time, as the calendar draws them.
        val projected = if (date > today) calendarBasis(now)?.projected else null
        val view = todayView(Engine.status(projected ?: entries, settings, place, at, halachicClock), place, at)
        val dates = stored.associate { it.id to it.date }
        // One timeline serves both: the cycles from the first entry on, and the onahs of the days either side.
        val from = minOf(dates.values.minOrNull() ?: date, date.plusDays(-1))
        val timeline = Engine.computeTimeline(entries, settings, place, from, date.plusDays(1), halachicClock)
        val cycles = timeline.cycles
        val sevenDays = sevenDaysOn(date, cycles, tz)
        val onDate = stored.on(date)
        return DayState(
            date = date,
            hebrewDate = halachicClock.hebrewDate(date),
            status = view.standing,
            onahs = onahsOn(date, timeline.onahs, tz) { dates[it] },
            entries = onDate.sortedBy { it.at },
            zmanim = zmanim,
            counts = dayCounts(date, timeline.vestStarts),
            isFuture = date > today,
            isToday = date == today,
            action = view.action,
            place = place,
            bedikos = if (sevenDays != null) dayTicks(date, onDate) else emptyList(),
            preparation = cycles.firstNotNullOfOrNull { it.preparationOn(date) },
            mikvahHeld =
                cycles.any { c ->
                    c.pendingShailahIds.isNotEmpty() && c.mikvahNight?.toLocalDateTime(tz)?.date == date
                },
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
        val place = place()
        val today = place?.let { clock.now().toLocalDateTime(it.timeZone).date }
        if (place == null || date == today) {
            press(action)
            return
        }
        entry.draft = newDraft(action.type, date)
    }

    /** The entry's type changed. The time she pressed, set or saved comes back with a type that has a time. */
    override fun pickType(type: EntryType) {
        entry.edit { d ->
            val place = d.placeOr(place())
            when {
                type == d.type -> d

                place == null -> d.copy(type = type)

                // From her own time, the day she means by the new type; else the day the screen shows.
                else -> d.movedTo(type, d.ownTime?.let { meantDay(type, it, place) } ?: entryDay(d, place), place)
            }
        }
    }

    /**
     * The entry's day changed. Its time of day stays, or it takes that day's [usualTime]; a time she set moves by
     * the same number of days, so it comes back on the day she picked.
     */
    override fun pickDate(date: LocalDate) {
        entry.edit { d ->
            val place = d.placeOr(place()) ?: return@edit d
            val days = entryDay(d, place).daysUntil(date)
            d.copy(ownTime = d.ownTime?.plus(days, DateTimeUnit.DAY, place.timeZone)).movedTo(d.type, date, place)
        }
    }

    /**
     * The entry's place changed. A time she set keeps its moment; a hefsek or mikvah, or a day still waiting for its
     * time, stays on the day it showed, at that day's time there.
     */
    override fun pickPlace(to: Place) {
        entry.edit { d ->
            // The day it showed; with no place yet, the day she means by it, as for a press.
            val day = d.place?.let { entryDay(d, it) } ?: meantDay(d.type, d.ownTime ?: d.at, to)
            when {
                to == d.place -> d
                d.dayOnly || !d.timeChosen -> d.copy(place = to).movedTo(d.type, day, to)
                else -> d.copy(place = to)
            }
        }
    }

    /**
     * A hefsek or mikvah takes its [usualTime], unless saved and still on its own day. Others keep their time, or noon
     * still to choose.
     */
    private fun EntryDraft.movedTo(
        type: EntryType,
        date: LocalDate,
        place: Place,
    ): EntryDraft {
        val kept = editing != null && type == this.type && entryDay(type, at, place) == date
        val usual = if (kept) at else usualTime(type, date, place, except = editing)
        return copy(type = type, at = usual ?: ownTime ?: date.atTime(12, 0).toInstant(place.timeZone))
    }

    /** The entry's time of day changed; its day stays. A time she set is her own: it stays through type changes. */
    override fun pickClock(time: LocalTime) {
        entry.edit { d ->
            val tz = d.zone(place()) ?: return@edit d
            val at =
                d.at
                    .toLocalDateTime(tz)
                    .date
                    .atTime(time)
                    .toInstant(tz)
            d.copy(at = at, ownTime = at)
        }
    }

    /**
     * A mikvah belongs to the last night that began, a hefsek to the day whose sunrise came last, anything else to its
     * civil date.
     */
    private fun meantDay(
        type: EntryType,
        at: Instant,
        place: Place,
    ): LocalDate {
        if (type !in EntryChoices.dayOnly) return at.toLocalDateTime(place.timeZone).date
        val slot = halachicClock().classify(at, place).slot
        return if (type == EntryType.MIKVAH) slot.dayDate.plusDays(-1) else slot.startDate
    }

    /**
     * The day an entry of [type] at [at] is of as the engine counts it, which the entry screen's Day row shows and
     * the latest day it offers: [meantDay], except that a hefsek saved after its day's sunset is the next day's.
     */
    fun entryDay(
        type: EntryType,
        at: Instant,
        place: Place?,
    ): LocalDate {
        val where = place ?: place() ?: return at.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val day = meantDay(type, at, where)
        return if (type == EntryType.HEFSEK && at >= sunset(day, where)) day.plusDays(1) else day
    }

    private fun entryDay(
        d: EntryDraft,
        place: Place,
    ): LocalDate = entryDay(d.type, d.at, place)

    /**
     * Mikvah: nightfall plus half an hour, or now if sooner but after nightfall. Hefsek: now before the deadline
     * (sunset, or candle lighting), else half an hour before it and after other entries but [except].
     */
    internal fun usualTime(
        type: EntryType,
        date: LocalDate,
        place: Place,
        except: String? = null,
    ): Instant? {
        if (type !in EntryChoices.dayOnly) return null
        val halachicClock = halachicClock()
        val now = clock.now()
        if (type == EntryType.MIKVAH) {
            val nightfall = halachicClock.boundaries(date, place).nightfall
            return now.coerceIn(nightfall, PastPeriods.intoNight(nightfall))
        }
        val deadline = halachicClock.hefsekDeadline(date, place)
        if (now < deadline) return now
        val last =
            store.entries
                .active()
                .filter { it.id != except && it.at < deadline }
                .maxOfOrNull { it.at }
        val before = PastPeriods.beforeDeadline(deadline)
        // Just after the last entry, but never past the deadline itself.
        return last?.let { (it + 1.minutes).coerceAtMost(deadline - 1.milliseconds).coerceAtLeast(before) } ?: before
    }

    private fun statusAt(
        at: Instant,
        place: Place,
        settings: HalachicSettings = halachic(),
    ): Status = Engine.status(store.entries.forEngine(), settings, place, at, halachicClock(settings))

    /** Sunset on [date] at [place]: the helper line under the entry form, and the hint on a late afternoon tick. */
    fun sunset(
        date: LocalDate,
        place: Place,
    ): Instant = halachicClock().boundaries(date, place).sunset

    /** Places of earlier entries, newest first. */
    fun recentPlaces(): List<Place> = EntryChoices.recentPlaces(store.entries.active())

    fun press(action: Action) {
        entry.draft = newDraft(action.type)
    }

    /** From a press (no [date]) it counts down to save. On an earlier [date] it waits for Save, at [at] if known. */
    private fun newDraft(
        type: EntryType,
        date: LocalDate? = null,
        at: Instant? = null,
    ): EntryDraft {
        val place = place()
        val now = clock.now()
        val status by lazy { place?.let { statusAt(now, it) } }
        val draft =
            EntryDraft(
                type,
                at ?: now,
                place,
                AutoSave(if (date == null) autoSaveDuration() else null),
                ownTime = at ?: now.takeIf { date == null },
                hidden = hiddenTypes { status } + setOfNotNull(EntryType.SHAILAH.takeIf { type == EntryType.HEFSEK }),
            )
        if (place == null || at != null) return draft
        // A mikvah pressed while mikvah night has not come (a mis-tap in the seven days) keeps the press time.
        if (type == EntryType.MIKVAH && date == null && status?.kind == PeriodKind.SEVEN_DAYS) return draft
        return draft.movedTo(type, date ?: meantDay(type, now, place), place)
    }

    /** The countdown for this phone: the auto-save setting, scaled by the accessibility timeout. */
    fun autoSaveDuration(): Duration? = AutoSave.durationFor(storedAutoSaveSeconds(), platform::accessibilityTimeout)

    /** How long the Undo bar stays: about 10 seconds, scaled the same way. */
    fun undoDuration(): Duration = platform.accessibilityTimeout(UNDO_SECONDS.inWholeMilliseconds).milliseconds

    /** Closes the entry screen or the shailah card ("Not yet"). The open-shailos list stays under the card. */
    override fun cancel() {
        entry.draft = null
        answer.draft = null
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

    fun canExport(): Boolean = platform.canPickFiles && exportCipher() != null

    /** Everything entered, sealed with [passphrase]. The key derivation takes about a second, off the main thread. */
    suspend fun exportFile(passphrase: String): ByteArray {
        val cipher = exportCipher() ?: error("Export is not available")
        val text = RecordsFile.write(store)
        return withContext(Dispatchers.Default) { ExportFile.seal(text, passphrase, cipher) }
    }

    /**
     * A problem report as of now (ADR 0049): unless [exactPlaces], each place moved to its nearest town and each
     * entry's time cut to the minute.
     */
    suspend fun report(exactPlaces: Boolean): Report =
        clock.now().let {
            Report(
                APP_NAME,
                platform.appVersion,
                problemSections(store, place(), it, exactPlaces),
                made = it,
            )
        }

    /** A name for the export that says nothing about what the app is for. */
    fun exportName(): String = "$APP_NAME-${clock.now().utcDate()}.$APP_NAME"

    /** Restores [file]: its records are replayed, so entries on this phone stay and the newer change wins. */
    suspend fun importFile(
        file: ByteArray,
        passphrase: String,
    ): ImportResult {
        val cipher = exportCipher() ?: return ImportResult.NOT_A_FILE
        val text =
            try {
                withContext(Dispatchers.Default) { ExportFile.open(file, passphrase, cipher) }
            } catch (e: ExportFileException) {
                return when (e.reason) {
                    ExportFileException.Reason.NOT_AN_EXPORT -> ImportResult.NOT_A_FILE
                    ExportFileException.Reason.TOO_NEW -> ImportResult.TOO_NEW
                    ExportFileException.Reason.WRONG_PASSPHRASE -> ImportResult.WRONG_PASSPHRASE
                }
            }
        try {
            RecordsFile.apply(store, text)
            DebugLog.note("entries imported")
        } catch (e: NewerDataException) {
            return ImportResult.TOO_NEW
        } catch (e: IllegalArgumentException) {
            return ImportResult.NOT_A_FILE
        } catch (e: IllegalStateException) {
            return ImportResult.NOT_A_FILE
        }
        revision++
        return ImportResult.DONE
    }

    /** The app came to the front: it locks again after [LOCK_GRACE] away. */
    fun returnToApp() {
        platform.onReturn()
        inFront = true
        expireUndo()
        val left = leftAt
        if (flag(Flag.APP_LOCK) && (left == null || clock.now() - left >= LOCK_GRACE)) locked = true
    }

    fun unlock() {
        locked = false
    }

    /** The app went to the background or the phone locked: an entry still counting down saves at once. */
    fun leaveApp() {
        inFront = false
        leftAt = clock.now()
        answer.leaveApp()
        entry.leaveApp()
        platform.onLeave()
    }

    private fun save() {
        val d = entry.draft ?: return
        val place = d.place ?: return
        if (d.editing != null) {
            store.entries.edit(
                d.editing,
                type = d.type,
                at = d.at,
                place = place,
                note = d.note,
                kind = d.kind,
                slot = d.slot,
            )
            store.entries.setCounts(d.editing, d.countsForVestos, d.countsForKavua).logged()
            val shailah = store.entries.get(d.editing)?.takeIf { it.type == EntryType.SHAILAH }
            if (shailah != null && shailah.shailahOutcome != d.outcome) {
                store.entries.answerShailah(shailah.id, d.outcome, shailah.answerNote).logged()
            }
            entry.draft = null
            justSaved = null
            revision++
            return
        }
        val slot = d.slot ?: likelySlot(d, place)
        val saved =
            store.entries.add(
                d.type,
                d.at,
                place,
                note = d.note,
                kind = d.kind,
                outcome = d.outcome,
                slot = slot,
            )
        saved.logged()
        entry.draft = null
        justSaved = JustSaved(saved, clock.now())
        revision++
    }

    /**
     * The bedikah a new [d] most likely fills when none was picked: the one after an onah while it is needed, else
     * the first of its day still open. Null for other entries.
     */
    private fun likelySlot(
        d: EntryDraft,
        place: Place,
    ): BedikahSlot? {
        if (!d.aboutBedikah) return null
        val settings = halachic()
        val status = statusAt(d.at, place, settings)
        return ticksAt(status, d.at.toLocalDateTime(place.timeZone).date, place)
            .firstOrNull { it.state == TickState.OPEN }
            ?.slot
    }

    /** Undo moves a new entry to Recently deleted, where it can still be restored, or brings a deleted one back. */
    fun undo() {
        val s = justSaved ?: return
        val before = s.answered
        when {
            before != null -> store.entries.answerShailah(s.entry.id, before.outcome, before.note)
            s.deleted -> store.entries.restore(s.entry.id)
            else -> store.entries.delete(s.entry.id)
        }.logged()
        justSaved = null
        revision++
    }

    /** Opens a saved entry to change or delete it. Nothing saves until Save: there is no countdown. */
    fun openEntry(id: String) {
        val e = store.entries.get(id)?.takeUnless { it.deleted } ?: return
        entry.draft =
            EntryDraft(
                e.type,
                e.at,
                e.place,
                AutoSave(null),
                ownTime = e.at.takeUnless { e.type in EntryChoices.dayOnly },
                editing = e.id,
                countsForVestos = e.countsForVestos,
                countsForKavua = e.countsForKavua,
                note = e.note.orEmpty(),
                kind = e.shailahKind,
                outcome = e.shailahOutcome,
                slot = e.bedikahSlot,
                hidden = hiddenTypes(),
            )
    }

    /** Stopped nursing, unless she is still counted as nursing after a birth ([Status.nursing]) by the [status] now. */
    private fun hiddenTypes(status: () -> Status? = { place()?.let { statusAt(clock.now(), it) } }): Set<EntryType> {
        val nursing = halachic().vestos.afterBirth == AfterBirth.WHILE_NURSING && status()?.nursing == true
        return setOfNotNull(EntryType.STOPPED_NURSING.takeUnless { nursing })
    }

    /** Deletes the entry being changed: it moves to Recently deleted, with Undo. */
    override fun deleteEditing() {
        val d = entry.draft ?: return
        val id = d.editing ?: return
        val e = store.entries.delete(id).logged()
        entry.draft = null
        justSaved = JustSaved(e, clock.now(), deleted = true)
        revision++
    }

    /** Deleted entries, most recently deleted first, for the Recently deleted card. */
    fun recentlyDeleted(): List<StoredEntry> = store.entries.recentlyDeleted()

    fun restore(id: String) {
        store.entries.restore(id).logged()
        revision++
    }

    fun undoLeft(): Duration {
        val s = justSaved ?: return Duration.ZERO
        return undoDuration() - (clock.now() - s.savedAt)
    }

    /** Takes the Undo bar away once its time is up. */
    fun expireUndo() {
        if (justSaved != null && undoLeft() <= Duration.ZERO) justSaved = null
    }

    /** Shailahs with no answer yet, oldest first: the open-shailos list. */
    fun openShailahs(): List<StoredEntry> =
        store.entries
            .active()
            .filter { it.type == EntryType.SHAILAH && it.shailahOutcome == ShailahOutcome.PENDING }
            .sortedBy { it.at }

    /** Opens the one open shailah's card, or the list when there are several. */
    fun openShailahList() {
        openShailahs().singleOrNull()?.let { return openAnswer(it.id) }
        shailahList = true
    }

    fun closeShailahList() {
        shailahList = false
    }

    /**
     * Opens the card for the shailah [id]: from Today's open-shailos line, the day card or a row of the open-shailos list
     * ([fromList]). A shailah answered before opens with its answer and note, to change them.
     */
    fun openAnswer(
        id: String,
        fromList: Boolean = false,
    ) {
        val shailah = store.entries.get(id)?.takeIf { it.type == EntryType.SHAILAH && !it.deleted } ?: return
        answer.draft =
            AnswerDraft(
                shailah = shailah,
                outcome = shailah.shailahOutcome,
                note = shailah.answerNote.orEmpty(),
                autoSave = AutoSave(null),
                fromList = fromList,
            )
    }

    /**
     * The card moves [step] open shailahs on (or back), as the arrows and a swipe do. An answer picked and not
     * saved is dropped, as "Not yet" would.
     */
    override fun moveAnswer(step: Int) {
        val next = shailahBeside(step) ?: return
        openAnswer(next.id, fromList = true)
    }

    /** Whether the card's arrows lead anywhere: (previous, next). */
    fun answerNeighbours(): Pair<Boolean, Boolean> = (shailahBeside(-1) != null) to (shailahBeside(1) != null)

    /** The open shailah [step] places from the one on the card, when the card came from the list. */
    private fun shailahBeside(step: Int): StoredEntry? {
        val a = answer.draft?.takeIf { it.fromList } ?: return null
        val open = openShailahs()
        val i = open.indexOfFirst { it.id == a.shailah.id }
        return if (i < 0) null else open.getOrNull(i + step)
    }

    /**
     * An answer was picked on the card. For an open shailah the countdown starts; it saves at zero, like an entry.
     * Changing an answer saved before has no countdown.
     */
    override fun pickAnswer(outcome: ShailahOutcome) {
        val a = answer.draft ?: return
        val countdown =
            if (a.shailah.shailahOutcome == ShailahOutcome.PENDING && outcome != ShailahOutcome.PENDING) {
                AutoSave(autoSaveDuration())
            } else {
                AutoSave(null)
            }
        answer.draft = a.copy(outcome = outcome, autoSave = countdown)
    }

    override fun editAnswerNote(note: String) = answer.edit { it.copy(note = note) }

    private fun saveAnswer() {
        val a = answer.draft ?: return
        answer.draft = null
        recordAnswer(a.shailah.id, a.outcome, a.note)
    }

    /**
     * Answers the shailah [id] at once, with Undo: a swipe on the open-shailos list (right for OK, left and
     * confirmed for Niddah).
     */
    fun answerNow(
        id: String,
        outcome: ShailahOutcome,
    ) {
        val shailah = store.entries.get(id) ?: return
        recordAnswer(id, outcome, shailah.answerNote)
    }

    private fun recordAnswer(
        id: String,
        outcome: ShailahOutcome,
        note: String?,
    ) {
        val before = store.entries.get(id) ?: return
        val saved = store.entries.answerShailah(id, outcome, note).logged()
        if (saved != before) {
            justSaved =
                JustSaved(
                    saved,
                    clock.now(),
                    answered = PreviousAnswer(before.shailahOutcome, before.answerNote, outcome),
                )
        }
        // The list closes with its last open shailah; Undo then shows on Today.
        if (openShailahs().isEmpty()) shailahList = false
        revision++
    }

    /** What the Today screen would show if the shailah [id] were answered [outcome]. */
    fun previewAnswer(
        id: String,
        outcome: ShailahOutcome,
    ): TodayView? = place()?.let { preview(store.entries.forEngine(), id, outcome, it) }

    /** What the Today screen would show if the shailah on the entry screen were saved with its answer. */
    fun previewDraft(d: EntryDraft): TodayView? {
        val place = d.placeOr(place()) ?: return null
        val shailah = Entry(DRAFT_ID, EntryType.SHAILAH, d.at, place, aboutBedikah = d.aboutBedikah)
        val others = store.entries.forEngine().filter { it.id != d.editing }
        return preview(others + shailah, DRAFT_ID, d.outcome, place)
    }

    /** The status at [place] now, as if the shailah [id] among [entries] were answered [outcome]. */
    private fun preview(
        entries: List<Entry>,
        id: String,
        outcome: ShailahOutcome,
        place: Place,
    ): TodayView? {
        val now = clock.now()
        val settings = halachic()
        val status = Engine.previewShailah(entries, settings, place, now, id, outcome, halachicClock(settings))
        return todayView(status, place, now)
    }

    internal companion object {
        const val SETUP_DONE_KEY = "setup-done"
        const val HOME_KEY = "home-place"
        const val LAST_PLACE_KEY = "last-place"
        const val NOTIFICATIONS_KEY = "notifications"

        /** The id of a shailah on the entry screen, for its preview; never saved. */
        const val DRAFT_ID = "draft-shailah"

        /** The id of the hefsek drawn on the calendar's days ahead; never saved. */
        const val ESTIMATED_HEFSEK = "estimated-hefsek"
        const val ESTIMATED_MIKVAH = "estimated-mikvah"

        /** How long the app may be away before it locks again: a short grace period. */
        val LOCK_GRACE: Duration = 60.seconds

        /** Far enough back to find the latest onah, which is at most about a month and a half before today. */
        const val LOOK_BACK_DAYS = 45
        val UNDO_SECONDS = 10.seconds
    }
}
