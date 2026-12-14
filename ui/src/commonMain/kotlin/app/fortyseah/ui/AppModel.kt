package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ExportFile
import app.fortyseah.data.ExportFileException
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.SyncFormatMismatchException
import app.fortyseah.data.exportCipher
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.LocationService
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.place.PlaceMatch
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
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.slot
import app.fortyseah.engine.time.CalendarDay
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HebrewDate
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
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
import app.fortyseah.ui.model.RuleCards
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.ZmanRow
import app.fortyseah.ui.model.bedikahTicks
import app.fortyseah.ui.model.dayCounts
import app.fortyseah.ui.model.daySlots
import app.fortyseah.ui.model.gridRange
import app.fortyseah.ui.model.handledBedikos
import app.fortyseah.ui.model.hebrewMonthAt
import app.fortyseah.ui.model.hebrewMonthsBetween
import app.fortyseah.ui.model.on
import app.fortyseah.ui.model.onahsOn
import app.fortyseah.ui.model.preparationOn
import app.fortyseah.ui.model.sevenDaysOn
import app.fortyseah.ui.model.spanGrid
import app.fortyseah.ui.model.todayView
import app.fortyseah.ui.model.zmanimRows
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
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.settings_place_lookup
import app.fortyseah.ui.res.settings_shabbos
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.ui.res.zmanim_other_city
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.theme.LineIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearMonth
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

/** What each phone supplies to the shared screens. */
interface Platform {
    /**
     * The accessibility timeout for content the user must act on: Android's "Time to take action" setting.
     * Takes and returns milliseconds; returns [millis] where the phone has no such setting.
     */
    fun accessibilityTimeout(millis: Long): Long = millis

    /** Asks for the current location, with the phone's permission prompt if needed. The answer comes later. */
    fun requestLocation() {}

    /** Whether [requestLocation] can do anything on this phone. */
    val canRequestLocation: Boolean get() = false

    /**
     * Place names and search through [lookup]: the offline city list, or the phone's own lookup when chosen.
     * Null when neither is available yet.
     */
    suspend fun locationService(lookup: PlaceLookup): LocationService? = null

    /** The phone's own place lookup, "Google" or "Apple", or null where there is none. A name, not translated. */
    val phoneLookupName: String? get() = null

    /** Whether the offline city list is on the phone. */
    suspend fun hasPlaceList(): Boolean = false

    /** Downloads the offline city list and checks it against the hash built into the app. */
    suspend fun downloadPlaceList(): PlaceListResult = PlaceListResult.FAILED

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

    /** Whether the phone can ask for a fingerprint, face or screen lock (it has a screen lock). */
    val canLock: Boolean get() = false

    /** Asks for the fingerprint, face or screen lock; [onResult] is true once the user is let in. */
    fun authenticate(onResult: (Boolean) -> Unit) {
        onResult(false)
    }
}

/** Stands in where the phone supplies nothing: every member keeps its default. */
object NoPlatform : Platform

/** How restoring an export file ended. */
enum class ImportResult { DONE, WRONG_PASSPHRASE, NOT_A_FILE, TOO_NEW }

/** How a download of the offline city list ended. */
enum class PlaceListResult {
    DONE,
    NO_CONNECTION,

    /** The file did not pass its check and was deleted. */
    REJECTED,
    FAILED,
}

/**
 * The setting cards, each opened over Settings (or as a first-run step), with its [title] and the [icon] on its
 * Settings row. A rule and a topic of rules take their titles from what they open.
 */
enum class CardKind(
    val title: StringResource?,
    val icon: LineIcon? = null,
) {
    LANGUAGE(Res.string.settings_language, LineIcon.GLOBE),
    CUSTOM(Res.string.settings_custom, LineIcon.BOOK),

    /** One topic of the Custom card: its rules, each opening its own card. */
    RULE_GROUP(null),
    RULE(null),
    HOME(Res.string.settings_home, LineIcon.HOME),
    PLACE_LOOKUP(Res.string.settings_place_lookup, LineIcon.PIN),
    PAST_PERIODS(Res.string.settings_past_periods, LineIcon.HISTORY),
    CALENDAR(Res.string.settings_calendar, LineIcon.CALENDAR),
    AUTO_SAVE(Res.string.settings_auto_save, LineIcon.TIMER),
    BEDIKOS(Res.string.settings_bedikos, LineIcon.CHECK),
    KAVUA(Res.string.settings_kavua, LineIcon.REPEAT),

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

    /** Another city for the Zmanim tab: a search, not a setting. */
    ZMANIM_CITY(Res.string.zmanim_other_city),
}

/**
 * An open card; [rule] names the rule for [CardKind.RULE], [group] the topic for [CardKind.RULE_GROUP], [source] the
 * source for [CardKind.SOURCE].
 */
data class Card(
    val kind: CardKind,
    val rule: String? = null,
    val group: RuleGroup? = null,
    val source: Source? = null,
)

/** The Vest kavua card's content, as of [now]. */
data class KavuaState(
    val suggestions: List<KavuaPattern> = emptyList(),
    val kavuahs: List<Kavua> = emptyList(),
    val now: Instant = Instant.DISTANT_PAST,
)

/** The first-run steps, in order. */
enum class SetupStep {
    LANGUAGE,
    PLACES,
    HOME,
    PAST_PERIODS,
    READY,
}

/** One day on the Zmanim tab. */
data class ZmanimDay(
    val date: LocalDate,
    val hebrewDate: HebrewDate,
    val calendarDay: CalendarDay,
    val rows: List<ZmanRow>,
    val place: Place,
    val nightfall: TwilightRule,
)

/** The Today screen's content for one moment. */
data class TodayState(
    val view: TodayView,
    val weekday: DayOfWeek,
    val hebrewDate: HebrewDate,
    val place: Place,
    /** Today's bedikos to check off in the seven days, or the one after an onah; none otherwise. */
    val ticks: List<BedikahTick> = emptyList(),
    /** Bedikos a day, which names the ticks. */
    val bedikosPerDay: Int = 0,
)

/** The entry being made: everything filled in from the button press, editable until it saves. */
data class EntryDraft(
    val type: EntryType,
    /** The effective time: the press, the time chosen, or a hefsek's or mikvah's usual time. Pausing never moves it. */
    val at: Instant,
    val place: Place?,
    val autoSave: AutoSave,
    val showMore: Boolean = type in EntryChoices.more,
    /** The time she pressed, set or saved, kept while the type is a hefsek or mikvah so it comes back after. */
    val ownTime: Instant? = null,
    /** The id of the saved entry being changed; null for a new entry. */
    val editing: String? = null,
    /** For a saved sighting: whether it counts for vestos and toward a veses kavua (off only on the rav's word). */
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
     * Shailah is offered on the type row. Not during the niddah days before a hefsek, when a question changes
     * nothing, unless the entry already is one.
     */
    val shailahOffered: Boolean = true,
) {
    /** The type chips on the first row, from the stage. */
    val mainTypes: List<EntryType>
        get() = EntryChoices.main.filter { it != EntryType.SHAILAH || shailahOffered || type == EntryType.SHAILAH }

    /** A hefsek or mikvah: of a day or night, with no time of its own ([EntryChoices.dayOnly]). */
    val dayOnly: Boolean get() = type in EntryChoices.dayOnly

    /** Its time is known: a hefsek's or mikvah's usual time, or her own. Else (a past day) it must be chosen. */
    val timeChosen: Boolean get() = dayOnly || ownTime != null

    /** Everything needed to save is there. */
    val complete: Boolean get() = place != null && timeChosen

    /** A bedikah, or a shailah about one: either fills a bedikah's place in the day. */
    val aboutBedikah: Boolean
        get() = type == EntryType.BEDIKAH || (type == EntryType.SHAILAH && kind == ShailahKind.BEDIKAH)

    /** The entry's place, else [fallback]. */
    fun placeOr(fallback: Place?): Place? = place ?: fallback

    /** The time zone the entry's times are in: its place's, else [fallback]'s. */
    fun zone(fallback: Place?): TimeZone? = placeOr(fallback)?.timeZone
}

/** The day card's content for one civil date. */
data class DayState(
    val date: LocalDate,
    val hebrewDate: HebrewDate,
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
    val bedikosPerDay: Int = 0,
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
    val autoSave: AutoSave,
    /** Opened from the open-shailos list: the arrows and a swipe move to the next or previous open one. */
    val fromList: Boolean,
) {
    /** Something can be saved: an answer is picked, or an answer saved before is being changed. */
    val complete: Boolean
        get() = outcome != ShailahOutcome.PENDING || shailah.shailahOutcome != ShailahOutcome.PENDING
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
) {
    /**
     * What the phone supplies. On Android it belongs to the activity on screen, which sets it when it is created
     * and puts [NoPlatform] back when it is destroyed, while the model lives as long as the app does. Setup that
     * the user has not moved through yet starts at the new platform's first step, which may be the language.
     */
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

    var draft: EntryDraft? by mutableStateOf(null)
        private set

    /** The shailah card on screen: the answer being recorded. */
    var answering: AnswerDraft? by mutableStateOf(null)
        private set

    /** The open-shailos list is on screen. */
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

    /** The tab on screen. */
    var tab: Tab by mutableStateOf(Tab.Today)
        private set

    /** The day whose card is open on the Calendar tab, if any. */
    var calendarDay: LocalDate? by mutableStateOf(null)

    /** The calendar was opened from a line on the Today screen, so Back goes back to Today. */
    private var fromToday: Boolean by mutableStateOf(false)

    /** The user picked [tab] in the bottom bar. */
    fun selectTab(tab: Tab) {
        this.tab = tab
        fromToday = false
    }

    /** Opens [date]'s card on the Calendar tab, from the Today screen; Back, or closing the card, returns to Today. */
    fun showDay(date: LocalDate) {
        tab = Tab.Calendar
        calendarDay = date
        fromToday = true
    }

    /**
     * How many months [date] is from this month, in Hebrew months with [hebrew]: the page the calendar opens on.
     * 0 with no place to work it out for.
     */
    fun monthsAway(
        date: LocalDate,
        hebrew: Boolean,
        now: Instant = clock.now(),
    ): Int {
        val basis = calendarBasis(now) ?: return 0
        return if (hebrew) {
            hebrewMonthsBetween(basis.today, date, basis.clock::hebrewDate)
        } else {
            basis.today.yearMonth.monthsUntil(date.yearMonth)
        }
    }

    /** The first-run step on screen, or null once setup is done. */
    var setup: SetupStep? by mutableStateOf(null)
        private set

    init {
        current = store.settings.place(LAST_PLACE_KEY)
        locked = appLock()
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
            draft != null || answering != null || shailahList || bedikahWeek || cards.isNotEmpty() ||
                zmanimPlace != null ||
                fromToday ||
                (setup != null && setup != firstStep())

    /** The phone's Back: closes the top thing open, one at a time. */
    fun back() {
        when {
            draft != null || answering != null -> cancel()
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

    fun open(card: Card) {
        cards = cards + card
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
            store.settings.put(SETUP_DONE_KEY, JsonPrimitive(true))
            revision++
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

    /** The halachic settings in use. */
    fun halachic(): HalachicSettings = store.settings.halachic()

    /**
     * A clock for the times and Hebrew dates of the settings in use, kept while they stay the same. Every engine run
     * is given it: almost all of a run's time goes to the zmanim of the days in the history, which the clock caches
     * (up to a few thousand days), so a screen after the first costs a few milliseconds instead of tens. Main thread
     * only, like the rest of the model: the clock is not thread-safe.
     */
    private fun halachicClock(settings: HalachicSettings = halachic()): HalachicClock =
        kept?.takeIf { it.rules == settings.time }?.clock
            ?: KeptClock(settings.time, HalachicClock(settings.time)).also { kept = it }.clock

    private class KeptClock(
        val rules: TimeRules,
        val clock: HalachicClock,
    )

    private var kept: KeptClock? = null

    /** Picks a preset. Custom starts from the values last saved for it, or Chassidish's. */
    fun choosePreset(id: PresetId) {
        if (id == PresetId.CUSTOM) {
            val rules = store.settings.storedRules() + (SettingsCodec.PRESET to PresetId.CUSTOM.key)
            store.settings.saveHalachic(SettingsCodec.decode(rules))
        } else {
            store.settings.put(SettingsCodec.PRESET, JsonPrimitive(id.key))
        }
        revision++
    }

    /** Sets one rule of Custom. False when the value is refused, for example out of range. */
    fun setRule(
        key: String,
        value: String,
    ): Boolean {
        val changed = RuleCards.change(halachic(), key, value) ?: return false
        store.settings.saveHalachic(changed)
        revision++
        return true
    }

    /** A per-phone switch, off until it is turned on. */
    private fun flag(key: String): Boolean = store.settings[key]?.jsonPrimitive?.booleanOrNull ?: false

    private fun setFlag(
        key: String,
        on: Boolean,
    ) {
        store.settings.put(key, JsonPrimitive(on))
        revision++
    }

    private fun storedAutoSaveSeconds(): Int? = store.settings[AutoSave.SETTING_KEY]?.jsonPrimitive?.intOrNull

    /** Patterns waiting for a decision, and the veses kavua in effect or uprooted, for the Veses kavua card. */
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
    ) {
        store.settings.decideKavua(pattern.key, choice?.let { KavuaDecision(pattern.key, it, cancelsOnahBeinonis) })
        revision++
    }

    /** The auto-save countdown in whole seconds, 0 for off. */
    fun autoSaveSeconds(): Int = storedAutoSaveSeconds() ?: AutoSave.DEFAULT.inWholeSeconds.toInt()

    fun setAutoSaveSeconds(seconds: Int) {
        store.settings.put(AutoSave.SETTING_KEY, JsonPrimitive(seconds))
        revision++
    }

    /** The home location, used when the phone's location is not known. */
    fun homePlace(): Place? = store.settings.place(HOME_KEY)

    fun setHomePlace(place: Place?) {
        if (place == null) store.settings.remove(HOME_KEY) else store.settings.putPlace(HOME_KEY, place)
        revision++
    }

    fun placeLookup(): PlaceLookup =
        PlaceLookup.of(store.settings[PlaceLookup.SETTING_KEY]?.jsonPrimitive?.contentOrNull)

    fun setPlaceLookup(lookup: PlaceLookup) {
        store.settings.put(PlaceLookup.SETTING_KEY, JsonPrimitive(lookup.key))
        revision++
    }

    /** The notification settings: per phone, never backed up. */
    fun notificationPrefs(): NotificationPrefs =
        store.settings[NOTIFICATIONS_KEY]?.let { NotificationPrefsCodec.decode(it) } ?: NotificationPrefs()

    fun setNotificationPrefs(prefs: NotificationPrefs) {
        store.settings.put(NOTIFICATIONS_KEY, NotificationPrefsCodec.encode(prefs))
        revision++
    }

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

    /** Something outside the store changed (the city list, a platform setting): screens read it again. */
    fun placesChanged() {
        revision++
    }

    /** Places matching [query] through the chosen lookup; empty when there is nothing to search with. */
    suspend fun search(query: String): List<PlaceMatch> {
        if (query.isBlank()) return emptyList()
        return platform.locationService(placeLookup())?.search(query.trim()).orEmpty()
    }

    /** Whether a search can run: the city list is on the phone, or the phone's lookup is chosen. */
    suspend fun canSearch(): Boolean = platform.locationService(placeLookup()) != null

    /**
     * Saves past periods as sightings, skipping a date that already has one. Each period that a later one follows
     * also gets an estimated hefsek on its earliest day and a mikvah on its mikvah night, when both fit before the
     * next period began. The latest gets them only with [wentToMikvah], so the app starts out permitted; otherwise
     * it starts out separated. Returns false with no place to work out times for.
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
        times.forEach { store.entries.add(EntryType.SIGHTING, it, place) }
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
     * Adds an estimated hefsek and mikvah after the sighting at [start], judged only by the entries up to then.
     * With [fitsOnly], adds them only when the mikvah night comes before [limit]; otherwise each is held just
     * before [limit] (now, for the latest period).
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
        val mikvah =
            Engine
                .status(
                    upTo(hefsekAt) + hefsekEntry(hefsekAt, place),
                    settings,
                    place,
                    hefsekAt + 1.minutes,
                    clock,
                ).next
        if (mikvah !is NextEntry.Mikvah) return
        val mikvahAt = PastPeriods.intoNight(mikvah.night)
        if (fitsOnly && mikvahAt >= limit) return
        store.entries.add(EntryType.HEFSEK, hefsekAt, place)
        store.entries.add(EntryType.MIKVAH, minOf(mikvahAt, limit - 1.minutes), place)
    }

    private fun hefsekEntry(
        at: Instant,
        place: Place,
    ) = Entry("past-hefsek", EntryType.HEFSEK, at, place)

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
        val rows = zmanimRows(KosherZmanim(settings.time).day(date, place), today, tomorrow, full)
        return ZmanimDay(date, today.hebrewDate, today, rows, place, settings.time.nightfall)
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
        val status = Engine.status(entries, settings, place, now, clock)
        val today = now.toLocalDateTime(place.timeZone).date
        val lastOnahEnd =
            Engine
                .computeTimeline(entries, settings, place, today.plusDays(-LOOK_BACK_DAYS), today, clock)
                .onahs
                .lastOrNull { it.end <= now }
                ?.end
        val moment = clock.classify(now, place)
        val perDay = settings.separation.bedikosPerDay
        val ticks = ticksAt(status, today, perDay, place, daily = bedikahTicksShown())
        val view = todayView(status, place, now, lastOnahEnd)
        return TodayState(view, today.dayOfWeek, moment.hebrewDate, place, ticks, perDay)
    }

    /**
     * The bedikos to check off at a moment of [status] on [date]: the one after an onah while it is needed, else
     * the day's own in the seven days ([daily]).
     */
    private fun ticksAt(
        status: Status,
        date: LocalDate,
        perDay: Int,
        place: Place,
        daily: Boolean = true,
    ): List<BedikahTick> {
        val stored = store.entries.active()
        val afterOnah = status.bedikahNeeded
        if (afterOnah != null) {
            return bedikahTicks(listOf(BedikahSlot.AfterOnah), stored.filter { it.at >= afterOnah.start })
        }
        if (!daily || status.sevenDaysOn(date, place.timeZone) == null) return emptyList()
        return dayTicks(date, perDay, stored)
    }

    /**
     * The bedikos of the seven days' civil [date] from [stored], each marked when checked off after sunset where it
     * was saved.
     */
    private fun dayTicks(
        date: LocalDate,
        perDay: Int,
        stored: List<StoredEntry>,
    ): List<BedikahTick> = bedikahTicks(daySlots(perDay), stored.on(date)) { sunset(it.date, it.place) }

    /** How many bedikos a day the halachic settings ask for. */
    fun bedikosPerDay(): Int = halachic().separation.bedikosPerDay

    /** Whether the day's bedikah ticks show on Today during the seven days (the Bedikos card's switch). */
    fun bedikahTicksShown(): Boolean = !flag(BEDIKAH_TICKS_HIDDEN_KEY)

    fun setBedikahTicksShown(on: Boolean) = setFlag(BEDIKAH_TICKS_HIDDEN_KEY, !on)

    /** The seven days so far, each with its bedikos, for the week sheet; empty outside the seven days. */
    fun bedikahDays(now: Instant = clock.now()): List<BedikahDay> {
        val place = place() ?: return emptyList()
        val settings = halachic()
        val status = statusAt(now, place, settings)
        val today = now.toLocalDateTime(place.timeZone).date
        val cycle = status.sevenDaysOn(today, place.timeZone) ?: return emptyList()
        val stored = store.entries.active()
        val perDay = settings.separation.bedikosPerDay
        return cycle.sevenDays
            .withIndex()
            .filter { it.value <= today }
            .map { (i, date) -> BedikahDay(date, i + 1, dayTicks(date, perDay, stored), date == today) }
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
        val at = bedikahTime(slot, day, place, now, settings.separation.bedikosPerDay)
        val saved = store.entries.add(EntryType.BEDIKAH, at, place, slot = slot)
        justSaved = JustSaved(saved, now, checkedOff = true)
        revision++
    }

    /**
     * "Shailah" on a day of the week sheet: a new shailah about that day's bedikah, on the entry screen, with the
     * day's first bedikah still open picked. Today's counts down like a press; an earlier day's waits for Save, at
     * that bedikah's usual time, or with its time to choose when none is open.
     */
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
                    slot?.let { bedikahTime(it, day.date, place, clock.now(), bedikosPerDay()) },
                )
            }
        draft = base.copy(kind = ShailahKind.BEDIKAH, slot = slot)
    }

    /** When bedikah [slot] of [day] is saved: [now] for today's or the one after an onah, else its usual time. */
    private fun bedikahTime(
        slot: BedikahSlot,
        day: LocalDate,
        place: Place,
        now: Instant,
        perDay: Int,
    ): Instant {
        val tz = place.timeZone
        if (day == now.toLocalDateTime(tz).date || slot !is BedikahSlot.OfDay) return now
        return notificationPrefs().bedikahAt(day, slot.number, perDay, sunset(day, place), tz)
    }

    /** The Hebrew date whose daytime falls on [date]. */
    fun hebrewDate(date: LocalDate): HebrewDate = halachicClock().hebrewDate(date)

    /** The month grid for [month], or null with no place to work out times for. */
    fun month(
        month: YearMonth,
        now: Instant = clock.now(),
    ): MonthGrid? = grid(month.days, hebrew = false, now)

    /** The Hebrew month [offset] months from this one, or null with no place to work out times for. */
    fun hebrewMonth(
        offset: Int,
        now: Instant = clock.now(),
    ): MonthGrid? {
        val basis = calendarBasis(now) ?: return null
        return grid(hebrewMonthAt(basis.today, offset, basis.clock::hebrewDate), hebrew = true, now)
    }

    private fun grid(
        days: ClosedRange<LocalDate>,
        hebrew: Boolean,
        now: Instant,
    ): MonthGrid? = calendarBasis(now)?.grid(days, hebrew)

    /**
     * What the calendar is drawn from at [now], kept while nothing it depends on changes, so that opening the
     * calendar again, or paging back to a month already seen, costs nothing. Null with no place. Main thread only:
     * the basis and its clock are not thread-safe.
     */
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
     * The calendar's grids for one state of the data. The engine walks the whole history on every run, whatever
     * range it is asked for, so one run covers [WINDOW_MONTHS] months either side of the month asked for, and the
     * neighbouring months the calendar draws while it pages come out of the same run. Every run shares [clock], so
     * the zmanim of the history's days are worked out once.
     */
    private class CalendarBasis(
        val key: Key,
        private val entries: List<Entry>,
        /** The entries with the next step on time, for the days ahead; see [projectedEntries]. */
        private val projected: List<Entry>?,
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

    /** Whether the calendar shows Hebrew months instead of civil ones. */
    fun hebrewCalendar(): Boolean = flag(HEBREW_CALENDAR_KEY)

    fun setHebrewCalendar(on: Boolean) = setFlag(HEBREW_CALENDAR_KEY, on)

    /**
     * A tap on a calendar's icon in the calendar header ([hebrew] for the Hebrew one). The other calendar's icon
     * goes off, then overlay, then main, and the old main stays on as the overlay; the main one's icon turns the
     * overlay off, back to one calendar alone.
     */
    fun tapCalendar(hebrew: Boolean) {
        when {
            hebrew == hebrewCalendar() -> setOtherDates(false)
            otherDates() -> setHebrewCalendar(hebrew)
            else -> setOtherDates(true)
        }
    }

    /** Whether the calendar's sheet has dipped once to show the quick settings strip behind it. */
    fun calendarStripHinted(): Boolean = flag(CALENDAR_STRIP_HINTED_KEY)

    fun setCalendarStripHinted() = setFlag(CALENDAR_STRIP_HINTED_KEY, true)

    /** Whether each calendar square also shows its date in the other calendar, small. */
    fun otherDates(): Boolean = flag(OTHER_DATES_KEY)

    fun setOtherDates(on: Boolean) = setFlag(OTHER_DATES_KEY, on)

    /**
     * The entries as if the next step happens on time, for drawing the days ahead: while a hefsek is due, one is
     * added half an hour before its earliest deadline that is still ahead. The seven days and mikvah night then
     * follow from the engine; after mikvah night the calendar draws the mikvah as done (see dayShades). Null when
     * no hefsek is due.
     */
    private fun projectedEntries(
        entries: List<Entry>,
        settings: HalachicSettings,
        place: Place,
        now: Instant,
        clock: HalachicClock,
    ): List<Entry>? {
        val next = Engine.status(entries, settings, place, now, clock).next as? NextEntry.Hefsek ?: return null
        val today = now.toLocalDateTime(place.timeZone).date
        val deadline =
            listOfNotNull(
                next.deadlineToday,
                next.earliestDeadline,
            ).firstOrNull { PastPeriods.beforeDeadline(it) > now }
                ?: Engine.hefsekDeadline(settings, place, maxOf(today, next.earliestDate).plusDays(1), clock)
        return entries + Entry(PROJECTED_HEFSEK, EntryType.HEFSEK, PastPeriods.beforeDeadline(deadline), place)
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
        val view = todayView(Engine.status(entries, settings, place, at, halachicClock), place, at)
        val dates = stored.associate { it.id to it.date }
        // One timeline serves both: the cycles from the first entry on, and the onahs of the days either side.
        val from = minOf(dates.values.minOrNull() ?: date, date.plusDays(-1))
        val timeline = Engine.computeTimeline(entries, settings, place, from, date.plusDays(1), halachicClock)
        val perDay = settings.separation.bedikosPerDay
        val cycles = timeline.cycles
        val sevenDays = sevenDaysOn(date, cycles, tz)
        val onDate = stored.on(date)
        return DayState(
            date = date,
            hebrewDate = halachicClock.hebrewDate(date),
            status = view.lines.firstOrNull(),
            onahs = onahsOn(date, timeline.onahs, tz) { dates[it] },
            entries = onDate.sortedBy { it.at },
            zmanim = zmanim,
            counts = dayCounts(date, cycles),
            isFuture = date > today,
            isToday = date == today,
            action = view.action,
            place = place,
            bedikos = if (sevenDays != null) dayTicks(date, perDay, onDate) else emptyList(),
            bedikosPerDay = perDay,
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
        if (place == null || date == today || (action == Action.SHAILAH && openShailahs().isNotEmpty())) {
            press(action)
            return
        }
        draft = newDraft(action.type, date)
    }

    /** The entry's type changed. The time she pressed, set or saved comes back with a type that has a time. */
    fun pickType(type: EntryType) {
        edit { d ->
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
    fun pickDate(date: LocalDate) {
        edit { d ->
            val place = d.placeOr(place()) ?: return@edit d
            val days = entryDay(d, place).daysUntil(date)
            d.copy(ownTime = d.ownTime?.plus(days, DateTimeUnit.DAY, place.timeZone)).movedTo(d.type, date, place)
        }
    }

    /**
     * The entry's place changed. A time she set keeps its moment; a hefsek or mikvah, or a day still waiting for its
     * time, stays on the day it showed, at that day's time there.
     */
    fun pickPlace(to: Place) {
        edit { d ->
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
     * This draft as [type] on [date]. A hefsek or mikvah takes its [usualTime], unless it is a saved one still on
     * its own day, which keeps its time. Another type takes the time she pressed, set or saved (already on [date]);
     * with none, noon, still to choose.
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
    fun pickClock(time: LocalTime) {
        edit { d ->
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
     * The day she most likely means by an entry of [type] made at [at]. A mikvah is of the last night that began:
     * entered the morning after, it is still last night's. A hefsek is of the day whose sunrise came last, so one
     * entered that evening or after midnight is still that day's. Any other entry is of its civil date.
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
     * When an entry of [type] on [date] is saved, for the types with no time of their own ([EntryChoices.dayOnly]).
     * A mikvah is that night's: half an hour after nightfall, or now if sooner, but not before nightfall. A hefsek
     * is before that day's deadline (sunset, or candle lighting before Shabbos or Yom Tov): now, while the deadline
     * is still ahead; after it, half an hour before it, and after any entry saved before it but [except] the one
     * being changed, so a sighting just before stays before the hefsek. Null for other types, which need a time.
     */
    internal fun usualTime(
        type: EntryType,
        date: LocalDate,
        place: Place,
        except: String? = null,
    ): Instant? {
        if (type !in EntryChoices.dayOnly) return null
        val settings = halachic()
        val halachicClock = halachicClock(settings)
        val now = clock.now()
        if (type == EntryType.MIKVAH) {
            val nightfall = halachicClock.boundaries(date, place).nightfall
            return now.coerceIn(nightfall, PastPeriods.intoNight(nightfall))
        }
        val deadline = Engine.hefsekDeadline(settings, place, date, halachicClock)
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

    /** The status at [at] at [place], from every entry. */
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

    /**
     * The round button was pressed: the press time is the entry's time, or for a hefsek or mikvah that day's
     * [usualTime]. While a shailah is open, the button opens its card, or the open-shailos list when there are
     * several.
     */
    fun press(action: Action) {
        if (action == Action.SHAILAH) {
            val open = openShailahs()
            when (open.size) {
                0 -> Unit
                1 -> return openAnswer(open.single().id)
                else -> return openShailahList()
            }
        }
        draft = newDraft(action.type)
    }

    /**
     * A new entry of [type]. Made now, from a press (no [date]), it counts down to save, at the press time. On an
     * earlier [date] it waits for Save: at [at] when the app knows the time (a bedikah's usual time, which then
     * counts as hers), else with its time still to choose. A hefsek or mikvah takes its [usualTime] either way.
     */
    private fun newDraft(
        type: EntryType,
        date: LocalDate? = null,
        at: Instant? = null,
    ): EntryDraft {
        val place = place()
        val now = clock.now()
        val draft =
            EntryDraft(
                type,
                at ?: now,
                place,
                AutoSave(if (date == null) autoSaveDuration() else null),
                ownTime = at ?: now.takeIf { date == null },
                shailahOffered = type != EntryType.HEFSEK,
            )
        if (place == null || at != null) return draft
        // A mikvah pressed while mikvah night has not come (a mis-tap in the seven days) keeps the press time.
        if (type == EntryType.MIKVAH && date == null && statusAt(now, place).kind == PeriodKind.SEVEN_DAYS) return draft
        return draft.movedTo(type, date ?: meantDay(type, now, place), place)
    }

    /** The countdown for this phone: the auto-save setting, scaled by the accessibility timeout. */
    fun autoSaveDuration(): Duration? = AutoSave.durationFor(storedAutoSaveSeconds(), platform::accessibilityTimeout)

    /** How long the Undo bar stays: about 10 seconds, scaled the same way. */
    fun undoDuration(): Duration = platform.accessibilityTimeout(UNDO_SECONDS.inWholeMilliseconds).milliseconds

    /** Changes the draft; any change other than the countdown's own ticks pauses it. */
    fun edit(change: (EntryDraft) -> EntryDraft) {
        val d = draft ?: return
        draft = change(d).let { it.copy(autoSave = it.autoSave.pause()) }
    }

    /** A tap anywhere on the entry screen. */
    fun pause() = edit { it }

    /** [step] of the countdown passed. Saves when it reaches zero. */
    fun tick(step: Duration) = stepDraft { it.advance(step) }

    /** Submit. Does nothing without a place: the screen asks for one first. */
    fun submit() = stepDraft { it.submit() }

    /** Moves the entry's countdown by [step], once the entry is complete, and saves when that saves it. */
    private fun stepDraft(step: (AutoSave) -> AutoSave) {
        val d = draft ?: return
        if (!d.complete) return
        val next = d.copy(autoSave = step(d.autoSave))
        draft = next
        if (next.autoSave.saved) save()
    }

    /** Closes the entry screen or the shailah card ("Not yet"). The open-shailos list stays under the card. */
    fun cancel() {
        draft = null
        answering = null
    }

    fun canExport(): Boolean = platform.canPickFiles && exportCipher() != null

    /** Everything entered, sealed with [passphrase]. The key derivation takes about a second, off the main thread. */
    suspend fun exportFile(passphrase: String): ByteArray {
        val cipher = exportCipher() ?: error("Export is not available")
        val text = RecordsFile.write(store)
        return withContext(Dispatchers.Default) { ExportFile.seal(text, passphrase, cipher) }
    }

    /** A name for the export that says nothing about what the app is for. */
    fun exportName(): String = "40seah-${clock.now().toString().take(10)}.40seah"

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
        } catch (e: SyncFormatMismatchException) {
            return ImportResult.TOO_NEW
        } catch (e: IllegalArgumentException) {
            return ImportResult.NOT_A_FILE
        } catch (e: IllegalStateException) {
            return ImportResult.NOT_A_FILE
        }
        revision++
        return ImportResult.DONE
    }

    /** Whether the app asks for the fingerprint, face or screen lock when it opens. Per phone. */
    fun appLock(): Boolean = flag(APP_LOCK_KEY)

    fun setAppLock(on: Boolean) = setFlag(APP_LOCK_KEY, on)

    /** The app came to the front: it locks again after [LOCK_GRACE] away. */
    fun returnToApp() {
        inFront = true
        expireUndo()
        val left = leftAt
        if (appLock() && (left == null || clock.now() - left >= LOCK_GRACE)) locked = true
    }

    fun unlock() {
        locked = false
    }

    /** The app went to the background or the phone locked: an entry still counting down saves at once. */
    fun leaveApp() {
        inFront = false
        leftAt = clock.now()
        stepAnswer { it.leaveApp() }
        stepDraft { it.leaveApp() }
    }

    private fun save() {
        val d = draft ?: return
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
            store.entries.setCounts(d.editing, d.countsForVestos, d.countsForKavua)
            val shailah = store.entries.get(d.editing)?.takeIf { it.type == EntryType.SHAILAH }
            if (shailah != null && shailah.shailahOutcome != d.outcome) {
                store.entries.answerShailah(shailah.id, d.outcome, shailah.answerNote)
            }
            draft = null
            justSaved = null
            revision++
            return
        }
        val slot = d.slot ?: likelySlot(d, place)
        val saved =
            store.entries.add(d.type, d.at, place, note = d.note, kind = d.kind, outcome = d.outcome, slot = slot)
        draft = null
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
        return ticksAt(status, d.at.toLocalDateTime(place.timeZone).date, settings.separation.bedikosPerDay, place)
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
        }
        justSaved = null
        revision++
    }

    /** Opens a saved entry to change or delete it. Nothing saves until Save: there is no countdown. */
    fun openEntry(id: String) {
        val e = store.entries.get(id)?.takeUnless { it.deleted } ?: return
        draft =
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
            )
    }

    /** Deletes the entry being changed: it moves to Recently deleted, with Undo. */
    fun deleteEditing() {
        val d = draft ?: return
        val id = d.editing ?: return
        val e = store.entries.delete(id)
        draft = null
        justSaved = JustSaved(e, clock.now(), deleted = true)
        revision++
    }

    /** Deleted entries, most recently deleted first, for the Recently deleted card. */
    fun recentlyDeleted(): List<StoredEntry> = store.entries.recentlyDeleted()

    fun restore(id: String) {
        store.entries.restore(id)
        revision++
    }

    /** How much longer Undo is offered. */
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

    fun openShailahList() {
        shailahList = true
    }

    fun closeShailahList() {
        shailahList = false
    }

    /**
     * Opens the card for the shailah [id]: from the Today button, the day card or a row of the open-shailos list
     * ([fromList]). A shailah answered before opens with its answer and note, to change them.
     */
    fun openAnswer(
        id: String,
        fromList: Boolean = false,
    ) {
        val shailah = store.entries.get(id)?.takeIf { it.type == EntryType.SHAILAH && !it.deleted } ?: return
        answering =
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
    fun moveAnswer(step: Int) {
        val next = shailahBeside(step) ?: return
        openAnswer(next.id, fromList = true)
    }

    /** Whether the card's arrows lead anywhere: (previous, next). */
    fun answerNeighbours(): Pair<Boolean, Boolean> = (shailahBeside(-1) != null) to (shailahBeside(1) != null)

    /** The open shailah [step] places from the one on the card, when the card came from the list. */
    private fun shailahBeside(step: Int): StoredEntry? {
        val a = answering?.takeIf { it.fromList } ?: return null
        val open = openShailahs()
        val i = open.indexOfFirst { it.id == a.shailah.id }
        return if (i < 0) null else open.getOrNull(i + step)
    }

    /**
     * An answer was picked on the card. For an open shailah the countdown starts; it saves at zero, like an entry.
     * Changing an answer saved before has no countdown.
     */
    fun pickAnswer(outcome: ShailahOutcome) {
        val a = answering ?: return
        val countdown =
            if (a.shailah.shailahOutcome == ShailahOutcome.PENDING && outcome != ShailahOutcome.PENDING) {
                AutoSave(autoSaveDuration())
            } else {
                AutoSave(null)
            }
        answering = a.copy(outcome = outcome, autoSave = countdown)
    }

    /** Changes the card; any change but the countdown's own ticks pauses it, as on the entry screen. */
    private fun editAnswer(change: (AnswerDraft) -> AnswerDraft) {
        val a = answering ?: return
        answering = change(a).let { it.copy(autoSave = it.autoSave.pause()) }
    }

    /** Moves the card's countdown on; saves the answer if that ends it. */
    private fun stepAnswer(step: (AutoSave) -> AutoSave) {
        val a = answering ?: return
        val next = a.copy(autoSave = step(a.autoSave))
        answering = next
        if (next.autoSave.saved) saveAnswer()
    }

    /** The note on the answer changed; typing pauses the countdown. */
    fun editAnswerNote(note: String) = editAnswer { it.copy(note = note) }

    /** A tap anywhere on the card but its buttons. */
    fun pauseAnswer() = editAnswer { it }

    /** [step] of the card's countdown passed. Saves when it reaches zero. */
    fun tickAnswer(step: Duration) = stepAnswer { it.advance(step) }

    /** Save on the card. */
    fun submitAnswer() {
        val a = answering ?: return
        if (!a.complete) return
        saveAnswer()
    }

    private fun saveAnswer() {
        val a = answering ?: return
        answering = null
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
        val saved = store.entries.answerShailah(id, outcome, note)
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
        val shailah = Entry(DRAFT_ID, EntryType.SHAILAH, d.at, place)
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
        const val APP_LOCK_KEY = "app-lock"
        const val HEBREW_CALENDAR_KEY = "calendar-hebrew"
        const val OTHER_DATES_KEY = "calendar-other-dates"
        const val CALENDAR_STRIP_HINTED_KEY = "calendar-strip-hinted"
        const val BEDIKAH_TICKS_HIDDEN_KEY = "bedikah-ticks-hidden"

        /** The id of a shailah on the entry screen, for its preview; never saved. */
        const val DRAFT_ID = "draft-shailah"

        /** The id of the hefsek drawn on the calendar's days ahead; never saved. */
        const val PROJECTED_HEFSEK = "projected-hefsek"

        /** How long the app may be away before it locks again: a short grace period. */
        val LOCK_GRACE: Duration = 60.seconds

        /** Far enough back to find the latest onah, which is at most about a month and a half before today. */
        const val LOOK_BACK_DAYS = 45
        val UNDO_SECONDS = 10.seconds
    }
}
