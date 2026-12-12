package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HebrewDate
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.DayCounts
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.MonthKey
import app.fortyseah.ui.model.OnahDetail
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.model.dayCounts
import app.fortyseah.ui.model.gridRange
import app.fortyseah.ui.model.monthGrid
import app.fortyseah.ui.model.onahsOn
import app.fortyseah.ui.model.todayView
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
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
}

/** The Today screen's content for one moment. */
data class TodayState(
    val view: TodayView,
    val weekday: DayOfWeek,
    val hebrewDate: HebrewDate,
    val place: Place,
)

/** The entry being made: everything filled in from the button press, editable until it saves. */
data class EntryDraft(
    val type: EntryType,
    /** The effective time: the button press, unless the user changes it. Pausing never moves it. */
    val at: Instant,
    val place: Place?,
    val autoSave: AutoSave,
    val showMore: Boolean = type in EntryChoices.more,
    /** False when opened from a past day: the time must be chosen before it can save. */
    val timeChosen: Boolean = true,
) {
    /** Everything needed to save is there. */
    val complete: Boolean get() = place != null && timeChosen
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
)

/** An entry just saved, for the Undo bar. */
data class JustSaved(
    val id: String,
    val type: EntryType,
    val at: Instant,
    val place: Place,
)

/**
 * The state behind the shared screens: reads entries and settings from [store], runs the engine, and makes every
 * write. All calls come from the main thread, so the store's writes stay in one place.
 */
class AppModel(
    private val store: LocalStore,
    private val platform: Platform,
    private val clock: Clock = Clock.System,
) {
    /** The phone's current place, set by the platform when it has a fix. */
    var currentPlace: Place? by mutableStateOf(null)

    /** Bumped on every write, so screens that read the store recompose. */
    var revision: Int by mutableIntStateOf(0)
        private set

    var draft: EntryDraft? by mutableStateOf(null)
        private set

    /** The shailah whose answer is being recorded. */
    var answering: StoredEntry? by mutableStateOf(null)
        private set

    var justSaved: JustSaved? by mutableStateOf(null)
        private set

    /** An entry screen or the shailah answer is open over the tabs. */
    val hasOverlay: Boolean get() = draft != null || answering != null

    fun now(): Instant = clock.now()

    /** Where times are worked out for: the current place, or else the place of the latest entry. */
    fun place(): Place? =
        currentPlace ?: store.entries
            .active()
            .maxByOrNull { it.at }
            ?.place

    /** The Today screen at [now], or null with no place to work out times for. */
    fun today(now: Instant = clock.now()): TodayState? {
        val place = place() ?: return null
        val entries = store.entries.forEngine()
        val settings = store.settings.halachic()
        val status = Engine.status(entries, settings, place, now)
        val today = now.toLocalDateTime(place.timeZone).date
        val lastOnahEnd =
            Engine
                .computeTimeline(entries, settings, place, today.minus(DatePeriod(days = LOOK_BACK_DAYS)), today)
                .onahs
                .lastOrNull { it.end <= now }
                ?.end
        val moment = HalachicClock(settings.time).classify(now, place)
        return TodayState(todayView(status, place, now, lastOnahEnd), today.dayOfWeek, moment.hebrewDate, place)
    }

    /** The Hebrew date whose daytime falls on [date]. */
    fun hebrewDate(date: LocalDate): HebrewDate = KosherZmanim(store.settings.halachic().time).hebrewDate(date)

    /** The month grid for [month], or null with no place to work out times for. */
    fun month(
        month: MonthKey,
        now: Instant = clock.now(),
    ): MonthGrid? {
        val place = place() ?: return null
        val settings = store.settings.halachic()
        val range = gridRange(month)
        val timeline =
            Engine.computeTimeline(store.entries.forEngine(), settings, place, range.start, range.endInclusive)
        val zmanim = KosherZmanim(settings.time)
        return monthGrid(month, timeline, place.timeZone, now.toLocalDateTime(place.timeZone).date, zmanim::hebrewDate)
    }

    /** The day card for [date], or null with no place. */
    fun day(
        date: LocalDate,
        now: Instant = clock.now(),
    ): DayState? {
        val place = place() ?: return null
        val tz = place.timeZone
        val settings = store.settings.halachic()
        val stored = store.entries.active()
        val entries = stored.map { it.toEngineEntry() }
        val today = now.toLocalDateTime(tz).date
        val zmanim = HalachicClock(settings.time).boundaries(date, place)
        // The status in the middle of the day, or now for today.
        val at = if (date == today) now else zmanim.sunrise + (zmanim.sunset - zmanim.sunrise) / 2
        val status = Engine.status(entries, settings, place, at)
        val view = todayView(status, place, at)
        val first = stored.minOfOrNull { it.at.toLocalDateTime(it.place.timeZone).date } ?: date
        val history = Engine.computeTimeline(entries, settings, place, minOf(first, date), date)
        val dates = stored.associate { it.id to it.at.toLocalDateTime(it.place.timeZone).date }
        val around =
            Engine.computeTimeline(
                entries,
                settings,
                place,
                date.minus(DatePeriod(days = 1)),
                date.plus(DatePeriod(days = 1)),
            )
        return DayState(
            date = date,
            hebrewDate = KosherZmanim(settings.time).hebrewDate(date),
            status = view.lines.firstOrNull(),
            onahs = onahsOn(date, around.onahs, tz) { dates[it] },
            entries = stored.filter { dates[it.id] == date }.sortedBy { it.at },
            zmanim = zmanim,
            counts = dayCounts(date, history.cycles),
            isFuture = date > today,
            isToday = date == today,
            action = if (date == today) today(now)?.view?.action ?: view.action else view.action,
            place = place,
        )
    }

    /**
     * The day card's button on [date]. Today behaves like the Today screen's button; on a past day the screen has
     * no countdown and the time must be chosen.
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
        val noon = LocalDateTime(date, LocalTime(12, 0)).toInstant(place.timeZone)
        val type = if (action == Action.SHAILAH) EntryType.SHAILAH else EntryChoices.preselected(action)
        draft = EntryDraft(type, noon, place, AutoSave(null), timeChosen = false)
    }

    /** Sunset on [date] at [place], for the helper line under the entry form. */
    fun sunset(
        date: LocalDate,
        place: Place,
    ): Instant = HalachicClock(store.settings.halachic().time).boundaries(date, place).sunset

    /** Places of earlier entries, newest first. */
    fun recentPlaces(): List<Place> = EntryChoices.recentPlaces(store.entries.active())

    /** The round button was pressed: the press time is the entry's time. */
    fun press(action: Action) {
        val at = clock.now()
        if (action == Action.SHAILAH) {
            val entries = store.entries.forEngine()
            val place = place()
            val pendingId =
                place?.let {
                    Engine
                        .status(entries, store.settings.halachic(), it, at)
                        .let { s -> (s.next as? NextEntry.Shailah)?.entryId }
                }
            val pending = pendingId?.let { store.entries.get(it) }
            if (pending != null) {
                answering = pending
                return
            }
        }
        draft = EntryDraft(EntryChoices.preselected(action), at, place(), AutoSave(autoSaveDuration()))
    }

    /** The countdown for this phone: the auto-save setting, scaled by the accessibility timeout. */
    fun autoSaveDuration(): Duration? {
        val seconds = store.settings[AutoSave.SETTING_KEY]?.jsonPrimitive?.intOrNull
        return AutoSave.durationFor(seconds, platform::accessibilityTimeout)
    }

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
    fun tick(step: Duration) {
        val d = draft ?: return
        if (!d.complete) return
        val next = d.copy(autoSave = d.autoSave.advance(step))
        draft = next
        if (next.autoSave.saved) save()
    }

    /** Submit. Does nothing without a place: the screen asks for one first. */
    fun submit() {
        val d = draft ?: return
        if (!d.complete) return
        draft = d.copy(autoSave = d.autoSave.submit())
        save()
    }

    fun cancel() {
        draft = null
        answering = null
    }

    /** The app went to the background or the phone locked: an entry still counting down saves at once. */
    fun leaveApp() {
        val d = draft ?: return
        if (!d.complete) return
        val next = d.copy(autoSave = d.autoSave.leaveApp())
        draft = next
        if (next.autoSave.saved) save()
    }

    private fun save() {
        val d = draft ?: return
        val place = d.place ?: return
        val saved = store.entries.add(d.type, d.at, place)
        draft = null
        justSaved = JustSaved(saved.id, saved.type, saved.at, place)
        revision++
    }

    /** Undo moves the entry to Recently deleted, where it can still be restored. */
    fun undo() {
        val s = justSaved ?: return
        store.entries.delete(s.id)
        justSaved = null
        revision++
    }

    fun dismissUndo() {
        justSaved = null
    }

    /** What the Today screen would show if the open shailah were answered [outcome]. */
    fun previewAnswer(outcome: ShailahOutcome): TodayView? {
        val shailah = answering ?: return null
        val place = place() ?: return null
        val now = clock.now()
        val status =
            Engine.previewShailah(
                store.entries.forEngine(),
                store.settings.halachic(),
                place,
                now,
                shailah.id,
                outcome,
            )
        return todayView(status, place, now)
    }

    /** Saves the rav's answer; [ShailahOutcome.PENDING] keeps it waiting. */
    fun answer(outcome: ShailahOutcome) {
        val shailah = answering ?: return
        store.entries.answerShailah(shailah.id, outcome.takeUnless { it == ShailahOutcome.PENDING })
        answering = null
        revision++
    }

    private companion object {
        /** Far enough back to find the latest onah, which is at most about a month and a half before today. */
        const val LOOK_BACK_DAYS = 45
        val UNDO_SECONDS = 10.seconds
    }
}
