package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Estimates
import app.fortyseah.engine.facts.Today
import app.fortyseah.engine.facts.WhenWasIt
import app.fortyseah.engine.rules.AfterBirth
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.Waiting
import app.fortyseah.zmanim.instantIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

/** The entry being made: everything filled in from the button press, editable until it saves. */
data class EntryDraft(
    val type: EntryType,
    /** The effective time: the press, the time chosen, or a hefsek's or mikvah's usual time. Pausing never moves it. */
    val at: Instant,
    val place: Place,
    val autoSave: AutoSave,
    val showMore: Boolean = type in EntryChoices.more,
    /** The time she pressed, set or saved, kept while [at] is another, as a hefsek's is, so it comes back after. */
    val ownTime: Instant? = null,
    /** The saved entry being changed, as it is stored; null for a new entry. */
    val editing: StoredEntry? = null,
    /** [editing] opened in place of a new mikvah, being tonight's already: another type is a new entry again. */
    val insteadOfNew: Boolean = false,
    /** She changed neither the type nor the day of [editing]: back in its own place it has its own moment again. */
    val asSaved: Boolean = true,
    /** For a saved sighting: whether it counts for vestos and toward a vest kavua (off only on the rav's word). */
    val countsForVestos: Boolean = true,
    val countsForKavua: Boolean = true,
    /** A note the user typed; blank is none. */
    val note: String = "",
    /** What to ask her about when a new entry was: until she answers, nothing saves it. */
    val asked: WhenWasIt = WhenWasIt.Known,
    /** The day she picked for a hefsek, or night for a mikvah, which a change of that type and back, or of city, keeps. */
    val dayPicked: Pair<EntryType, LocalDate>? = null,
    /** For a shailah: what it is about, and the answer when it is already known ("Ask rav" is pending). */
    val kind: ShailahKind? = null,
    /** What a shailah of its moment can be about: before a hefsek only spotting, which is kept and asks nothing. */
    val kinds: List<ShailahKind> = ShailahKind.entries,
    val outcome: ShailahOutcome = ShailahOutcome.PENDING,
    /** Her own [kind] and [outcome], while its moment allows only spotting, to come back with another moment. */
    val picked: Pair<ShailahKind?, ShailahOutcome>? = null,
    /** For a bedikah, or a shailah about one: which of [slots] it is. */
    val slot: BedikahSlot? = null,
    /** The bedikos one of its moment can be: the day's own or, where one makes up for day 7, the one before the mikvah. */
    val slots: List<BedikahSlot> = USUAL_SLOTS,
    /** The week page opened it for today's bedikah: while it is about one, there is nothing to ask in any city. */
    val forTodaysBedikah: Boolean = false,
    /**
     * Types not offered unless the entry already is one: Stopped nursing except after a birth whose 24 months it can
     * still change.
     */
    val hidden: Set<EntryType> = emptySet(),
    /** She picked [place] herself: one the phone finds later does not replace it. */
    val placeChosen: Boolean = false,
    /** When the screen opened, which is the press: what it asks about, and what a city that arrives late goes by. */
    val openedAt: Instant = at,
) {
    /** The type chips: the main ones, and the rest once More… is open; an answer saved as an entry, its own. */
    val types: List<EntryType>
        get() =
            (EntryChoices.main + EntryChoices.more.takeIf { showMore }.orEmpty())
                .filter { it !in hidden || it == type }
                .let { chips -> if (type in EntryChoices.main + EntryChoices.more) chips else chips + type }

    /** Its time is known: a hefsek's or mikvah's usual time, or her own. Else she answers or chooses it first. */
    val timeChosen: Boolean get() = asked == WhenWasIt.Known && (type.isOfADay || ownTime != null)

    /** A bedikah, or a shailah about one: either fills a bedikah's place in the day. */
    val aboutBedikah: Boolean
        get() = type == EntryType.BEDIKAH || (type == EntryType.SHAILAH && kind == ShailahKind.BEDIKAH)
}

/** The bedikos an entry can be of on most days, and where one makes up for day 7, which is over. */
private val USUAL_SLOTS = DAY_SLOTS + BedikahSlot.AfterOnah
private val SLOTS_BEFORE_MIKVAH = listOf(BedikahSlot.BeforeMikvah, BedikahSlot.AfterOnah)

/**
 * The entry on the entry screen, from the press that opens it to its save: [save] runs when the countdown ends or Save
 * is pressed. [Page.Entry] is among the pages exactly while there is a draft, so neither opens or closes alone.
 */
@OptIn(ModelWorkings::class)
class EntryModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val settings: SettingsModel,
    private val calendar: CalendarModel,
    private val saves: SavesModel,
    private val shailahs: ShailahsModel,
    private val updateCheck: UpdateCheckModel,
    private val pages: PagesModel,
    /** When the app last came to the front ([AppModel.returnedAt]). */
    private val returnedAt: () -> Instant,
) : EntryActions {
    private var held: EntryDraft? by mutableStateOf(null)

    var draft: EntryDraft?
        get() = held

        @ModelWorkings
        internal set(value) {
            if (held == null && value != null) pages.opened.push(Page.Entry)
            if (held != null && value == null) pages.opened.close(Page.Entry)
            held = value?.withKinds(held)?.withSlots(held)
        }

    /** This entry with the bedikos one of its moment can be, worked out anew once that is another than [before]'s. */
    private fun EntryDraft.withSlots(before: EntryDraft?): EntryDraft {
        if (!aboutBedikah || (before?.aboutBedikah == true && before.at == at && before.place == place)) return this
        val then = calendar.snapshotOf(place, at, calendar.entriesBut(editing)).today
        val ofThen = if (then.beforeMikvah == null) USUAL_SLOTS else SLOTS_BEFORE_MIKVAH
        val offered = (ofThen + listOfNotNull(editing?.bedikahSlot)).distinct()
        return copy(slots = offered, slot = slot?.takeIf { it in offered } ?: editing?.bedikahSlot)
    }

    /**
     * This entry with what a shailah of its moment can be about, worked out anew once that is another than [before]'s.
     * One saved about something else, or answered, keeps what it says.
     */
    private fun EntryDraft.withKinds(before: EntryDraft?): EntryDraft {
        if (type != EntryType.SHAILAH || (before?.type == type && before.at == at && before.place == place)) return this
        val saved = editing?.takeIf { it.type == type }
        val mayBeSpotting =
            saved == null ||
                (saved.shailahKind == ShailahKind.SPOTTING && saved.shailahOutcome == ShailahOutcome.PENDING)
        val spottingOnly =
            mayBeSpotting && calendar.snapshotOf(place, entries = calendar.entriesBut(editing)).awaitedHefsekAt(at)
        val own = picked ?: (kind to outcome)
        return if (spottingOnly) {
            copy(
                kinds = EntryChoices.beforeHefsek,
                kind = ShailahKind.SPOTTING,
                outcome = ShailahOutcome.PENDING,
                picked = own,
            )
        } else {
            copy(kinds = ShailahKind.entries, kind = own.first, outcome = own.second, picked = null)
        }
    }

    /** Changes the draft; any change but the countdown's own ticks pauses it. */
    internal fun edit(change: (EntryDraft) -> EntryDraft) {
        val d = draft ?: return
        draft = change(d).let { it.copy(autoSave = it.autoSave.pause()) }
    }

    override fun pause() = edit { it }

    override fun tick(step: Duration) = step { it.advance(step) }

    override fun submit() = step { it.submit() }

    /** The app went to the background: a draft still counting down saves at once. */
    @ModelWorkings
    internal fun leaveApp() = step { it.leaveApp() }

    private fun step(next: (AutoSave) -> AutoSave) {
        val d = draft?.takeIf { it.timeChosen } ?: return
        val stepped = d.copy(autoSave = next(d.autoSave))
        draft = stepped
        if (stepped.autoSave.saved) save()
    }

    /**
     * She was at [place] since the app came back: the draft and every save waiting that were made for now since then
     * take it, unless she chose the city or edited the entry.
     */
    @ModelWorkings
    internal fun cityArrivedLate(place: Place) {
        draft?.let { d ->
            val takesIt = d.editing == null && !d.keepsItsCity && isForNow(d)
            if (takesIt) draft = d.inPlace(place)
        }
        saves.arrivedLate(place, returnedAt())
    }

    /** She chose its city, or opened it before the app came back: a city that arrives late is not its own. */
    private val EntryDraft.keepsItsCity: Boolean get() = placeChosen || openedAt < returnedAt()

    /** Whether [draft] is of today, or she is still asked when it was, so its city is where she is. */
    fun isForNow(draft: EntryDraft): Boolean = draft.asked != WhenWasIt.Known || core.isToday(draft.at, draft.place)

    /** Edit on the window: its entry opens instead. */
    fun editConfirming() {
        val entry = saves.confirming.singleOrNull() ?: return
        saves.confirmed()
        openEntry(entry.id)
    }

    /**
     * The day card's button on [date]. Today behaves like the Today screen's button; on a past day the screen has
     * no countdown (see [newDraft]).
     */
    fun pressOn(
        date: LocalDate,
        action: Action,
    ) {
        if (!core.mayEdit()) return
        val snapshot = calendar.snapshot() ?: return
        if (date == snapshot.dayInProgress) press(action) else draft = newDraft(action.type, snapshot.place, date)
    }

    /**
     * A new entry of the day it was opened on, however long ago, with no day she picked for it as a [type]: as one it
     * is made at its press ([asPressed]).
     */
    private fun isOfItsPress(
        d: EntryDraft,
        type: EntryType,
    ): Boolean =
        d.editing == null && d.dayPicked?.first != type &&
            d.place.dateOf(d.ownTime ?: d.at) == d.place.dateOf(d.openedAt)

    /**
     * The entry's type changed. The time she pressed, set or saved comes back with a type that has a time. A new entry
     * made a mikvah when tonight's is already entered gives way to that one ([EntryDraft.insteadOfNew]).
     */
    override fun pickType(type: EntryType) {
        val from = draft ?: return
        val newMikvah = type == EntryType.MIKVAH && type != from.type && isOfItsPress(from, type)
        if (newMikvah && openMikvahAhead(from.place)) return
        edit {
            val d = if (from.insteadOfNew && type != from.type) from.asNew() else from
            when {
                type == d.type -> d
                isOfItsPress(d, type) -> d.asPressed(type)
                else -> d.movedTo(type, d.dayPicked?.takeIf { it.first == type }?.second ?: d.dayMeant(type))
            }
        }
    }

    /** A new entry for now in place of the mikvah the button opened, with the city, note and types she chose. */
    private fun EntryDraft.asNew(): EntryDraft {
        val new = newDraft(EntryType.SIGHTING, if (placeChosen) place else calendar.place() ?: place)
        val typed = note.takeIf { it != editing?.let(::draftOf)?.note }
        return new.copy(placeChosen = placeChosen, showMore = showMore, note = typed.orEmpty())
    }

    /**
     * The entry's day changed. Its time of day stays, or it takes that day's [CalendarModel.usualTime]; a time she set
     * moves by the same number of days, so it comes back on the day she picked. If its time was asked, she sets it next.
     */
    override fun pickDate(date: LocalDate) {
        edit { d ->
            val days = entryDay(d).daysUntil(date)
            d
                .copy(
                    ownTime =
                        d.ownTime
                            // A press she was asked about is no time of another day.
                            ?.takeUnless { d.asked != WhenWasIt.Known && it == d.openedAt }
                            ?.plus(days, DateTimeUnit.DAY, d.place.timeZone),
                    dayPicked = (d.type to date).takeIf { d.type.isOfADay },
                ).movedTo(d.type, date)
        }
    }

    override fun saveOn(date: LocalDate) {
        pickDate(date)
        submit()
    }

    override fun saveNow() {
        edit { it.copy(asked = WhenWasIt.Known) }
        submit()
    }

    override fun pickPlace(to: Place) = edit { it.inPlace(to).copy(placeChosen = true) }

    /**
     * This entry [to] another place. One of its press is as if made there, a time she set keeping its moment; a hefsek or
     * mikvah of a day, or a day still waiting for its time, stays on it, at that day's time there, or at [savedAt].
     */
    private fun EntryDraft.inPlace(to: Place): EntryDraft =
        when {
            to == place -> this
            isOfItsPress(this, type) && (type.isOfADay || ownTime != null) -> copy(place = to).asPressed(type)
            type.isOfADay || !timeChosen -> copy(place = to, at = savedAt(to) ?: timeInPlace(to))
            else -> copy(place = to)
        }

    /**
     * When it is saved, having no time she gave, once moved [to] a place
     * ([app.fortyseah.engine.facts.Snapshot.timeInPlace]).
     */
    private fun EntryDraft.timeInPlace(to: Place): Instant =
        calendar.snapshotOf(to).timeInPlace(type, at, place, to, editing?.id).wholeMillisUp()

    /** The moment it is stored with, if that was at [to] and she changed neither its type nor its day since. */
    private fun EntryDraft.savedAt(to: Place): Instant? = editing?.takeIf { asSaved && it.place == to }?.at

    /** This entry as a [type] of [date], at its [timeOn] that day, unless it is saved and still on its own day. */
    private fun EntryDraft.movedTo(
        type: EntryType,
        date: LocalDate,
    ): EntryDraft {
        val kept = editing != null && type == this.type && calendar.entryDay(type, at, place) == date
        val time = if (kept) at else timeOn(type, date, place)
        return copy(type = type, at = time, asSaved = asSaved && kept, asked = WhenWasIt.Known)
    }

    /**
     * This new entry as one of [type] made at its press, with what the engine asks about that moment at its place. Only
     * she saves one she is asked about, or a mikvah before its night, not the countdown.
     */
    private fun EntryDraft.asPressed(type: EntryType): EntryDraft {
        val then = calendar.snapshotOf(place, openedAt)
        val about = copy(type = type).aboutBedikah
        // The time of the press is asked about; one she set is her answer.
        val asked =
            then
                .whenWasIt(type, about)
                .takeUnless { forTodaysBedikah && about }
                ?.takeIf { it is WhenWasIt.Days || ownTime == openedAt }
                ?: WhenWasIt.Known
        val nights = if (type == EntryType.MIKVAH) then.mikvahNights else null
        val made =
            when {
                asked is WhenWasIt.TimeOf -> copy(type = type, at = Estimates.noon(asked.date, place))

                // Mikvah night is on a later date: it keeps its own time, and in the seven days does not count.
                nights?.offered?.isEmpty() == true -> copy(type = type, at = ownTime ?: at)

                else -> movedTo(type, nights?.offered?.last() ?: dayMeant(type))
            }
        val beforeItsNight = nights != null && (nights.countsFrom != null || nights.postponed != null)
        return made.copy(
            asked = asked,
            autoSave = if (asked != WhenWasIt.Known || beforeItsNight) autoSave.pause() else autoSave,
        )
    }

    /** From her own time, the day she means by this entry as a [type]; else the day the screen shows. */
    private fun EntryDraft.dayMeant(type: EntryType): LocalDate =
        ownTime?.let { calendar.meantDate(type, it, place) } ?: entryDay(this)

    /** A hefsek's or mikvah's usual time of [date] at [place]. Others keep their time, or noon still to choose. */
    private fun EntryDraft.timeOn(
        type: EntryType,
        date: LocalDate,
        place: Place,
    ): Instant = calendar.usualTime(type, date, place, except = editing?.id) ?: ownTime ?: Estimates.noon(date, place)

    /**
     * Opens the mikvah already entered for tonight at [place], if any, in place of a second one; false when there is
     * none.
     */
    private fun openMikvahAhead(place: Place?): Boolean {
        val id = place?.let { calendar.snapshotOf(it).today.mikvahEnteredId } ?: return false
        openEntry(id)
        draft = draft?.copy(insteadOfNew = true)
        return true
    }

    /** The entry's time of day changed; its day stays. A time she set is her own: it stays through type changes. */
    override fun pickClock(time: LocalTime) {
        edit { d ->
            val tz = d.place.timeZone
            val at =
                d.at
                    .toLocalDateTime(tz)
                    .date
                    .atTime(time)
                    .instantIn(tz)
            d.copy(at = at, ownTime = at, asked = WhenWasIt.Known)
        }
    }

    private fun entryDay(d: EntryDraft): LocalDate = calendar.entryDay(d.type, d.at, d.place)

    /** Places of earlier entries, newest first. */
    fun recentPlaces(): List<Place> = EntryChoices.recentPlaces(store.entries.active())

    fun press(action: Action) {
        if (!core.mayEdit()) return
        val place = calendar.place() ?: return
        if (action == Action.MIKVAH && openMikvahAhead(place)) return
        draft = newDraft(action.type, place)
    }

    /**
     * An entry at [place], with the week page's [kind] and [slot]. From a press (no [date]) it is made now ([asPressed]).
     * On a [date] already over it waits for Submit, at [at] if known.
     */
    @ModelWorkings
    internal fun newDraft(
        type: EntryType,
        place: Place,
        date: LocalDate? = null,
        at: Instant? = null,
        kind: ShailahKind? = null,
        slot: BedikahSlot? = null,
    ): EntryDraft {
        val now = core.now()
        val draft =
            EntryDraft(
                type,
                at ?: now,
                place,
                AutoSave(if (date == null) settings.autoSaveDuration() else null),
                ownTime = at ?: now.takeIf { date == null },
                hidden = hiddenTypes { calendar.snapshotOf(place, now).today },
                kind = kind,
                slot = slot,
                forTodaysBedikah = kind == ShailahKind.BEDIKAH && date == null,
                openedAt = now,
            )
        return when {
            at != null -> draft
            date == null -> draft.asPressed(type)
            else -> draft.movedTo(type, date)
        }
    }

    /** Closes the entry screen. The open-shailos list stays under it. */
    override fun cancel() {
        draft = null
    }

    override fun showMore() = edit { it.copy(showMore = true) }

    override fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    ) = edit { it.copy(countsForVestos = forVestos, countsForKavua = forKavua) }

    override fun pickKind(kind: ShailahKind) =
        edit { d ->
            val picked = d.copy(kind = kind, picked = d.picked?.copy(first = kind))
            // One about a bedikah may be asked about where another is not.
            if (isOfItsPress(picked, d.type)) picked.asPressed(d.type) else picked
        }

    override fun pickSlot(slot: BedikahSlot) = edit { it.copy(slot = slot) }

    override fun pickOutcome(outcome: ShailahOutcome) = edit { it.copy(outcome = outcome) }

    override fun setNote(note: String) = edit { it.copy(note = note) }

    /**
     * The time the entry [id] is saved with. A mikvah shows none she could correct, so one that does not count, as when
     * an update made nightfall later, takes its night's time anew.
     */
    private fun EntryDraft.timeSaved(id: String): Instant {
        if (type != EntryType.MIKVAH) return at
        val days = calendar.snapshotOf(place).entryDays
        return if (id in days && days[id] == null) timeOn(type, entryDay(this), place) else at
    }

    private fun save() {
        // Left open as submitted, it would be tried again on leaving the app.
        if (!core.mayEdit()) return cancel()
        val d = draft ?: return
        if (d.editing != null) {
            saves.saved {
                updateCheck.sawTo(d.editing.id)
                Waiting(
                    store.entries.edit(
                        d.editing.id,
                        type = d.type,
                        at = d.timeSaved(d.editing.id),
                        place = d.place,
                        note = d.note,
                        kind = d.kind,
                        slot = d.slot,
                        outcome = d.outcome,
                        countsForVestos = d.countsForVestos,
                        countsForKavua = d.countsForKavua,
                    ),
                )
            }
            draft = null
            saves.settled(d.editing.id)
            shailahs.closeListWhenNoneOpen()
            return
        }
        val slot = d.slot ?: likelySlot(d)
        store.transaction {
            saves.saved {
                val made =
                    store.entries.add(
                        d.type,
                        d.at,
                        d.place,
                        d.note,
                        kind = d.kind,
                        outcome = d.outcome,
                        slot = slot,
                    )
                if (d.keepsItsCity) saves.settled(made.id)
                Waiting(made)
            }
            saves.choseCity(d.place, forNow = d.placeChosen && isForNow(d))
        }
        draft = null
    }

    /**
     * The bedikah a new [d] most likely fills when none was picked: the one after an onah while it is needed, or
     * before the mikvah while it is, else the first of its day still open. Null for other entries.
     */
    private fun likelySlot(d: EntryDraft): BedikahSlot? {
        if (!d.aboutBedikah) return null
        val then = calendar.snapshotOf(d.place, d.at)
        return calendar
            .ticksAt(then, then.sevenDayInProgress)
            .firstOrNull { it.state == TickState.OPEN && it.slot in d.slots }
            ?.slot
    }

    /** Opens a saved entry to change or delete it, in place of a day's card. Only Save saves: there is no countdown. */
    fun openEntry(id: String) {
        val e = core.standing(id) ?: return
        pages.calendarDay = null
        draft = draftOf(e)
    }

    /** The moment the [saved] entry has once moved [to] another place, as [inPlace] moves one on the screen. */
    @ModelWorkings
    internal fun timeIn(
        saved: StoredEntry,
        to: Place,
    ): Instant = draftOf(saved).inPlace(to).at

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

    /** Stopped nursing, unless she is still counted as nursing after a birth ([Today.nursing]) by [today] now. */
    private fun hiddenTypes(today: () -> Today? = { calendar.snapshot()?.today }): Set<EntryType> {
        val nursing = settings.halachic().vestos.afterBirth == AfterBirth.WHILE_NURSING && today()?.nursing == true
        return setOfNotNull(EntryType.STOPPED_NURSING.takeUnless { nursing })
    }

    /** Deletes the entry being changed: it moves to Recently deleted, and nothing waits for it. */
    override fun deleteEditing() {
        if (!core.mayEdit()) return
        val d = draft ?: return
        val id = d.editing?.id ?: return
        store.transaction {
            store.entries.delete(id)
            saves.deleted()
        }
        draft = null
        shailahs.closeListWhenNoneOpen()
    }
}
