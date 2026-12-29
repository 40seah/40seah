package app.fortyseah.ui.entry

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ChipsBlock
import app.fortyseah.design.parts.ChoiceDialog
import app.fortyseah.design.parts.DateDialog
import app.fortyseah.design.parts.Hint
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.SheetPage
import app.fortyseah.design.parts.TextDialog
import app.fortyseah.design.parts.TimeDialog
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.parts.inView
import app.fortyseah.design.res.add
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.engine.facts.AnswerPreview
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.facts.WhenWasIt
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.EntryDraft
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.EntryChoices
import app.fortyseah.ui.model.fillColors
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_answer
import app.fortyseah.ui.res.entry_choose_time
import app.fortyseah.ui.res.entry_counts_explain
import app.fortyseah.ui.res.entry_counts_for_kavua
import app.fortyseah.ui.res.entry_counts_for_vestos
import app.fortyseah.ui.res.entry_counts_from
import app.fortyseah.ui.res.entry_day
import app.fortyseah.ui.res.entry_edit_title
import app.fortyseah.ui.res.entry_location
import app.fortyseah.ui.res.entry_mikvah_postponed
import app.fortyseah.ui.res.entry_mikvah_shailah_open
import app.fortyseah.ui.res.entry_night_of
import app.fortyseah.ui.res.entry_note
import app.fortyseah.ui.res.entry_sunset_today
import app.fortyseah.ui.res.entry_time
import app.fortyseah.ui.res.entry_time_note
import app.fortyseah.ui.res.entry_title
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.entry_tonight_counts_from
import app.fortyseah.ui.res.entry_type
import app.fortyseah.ui.res.entry_which_bedikah
import app.fortyseah.ui.res.place_search
import app.fortyseah.ui.res.type_more
import app.fortyseah.ui.text.answerName
import app.fortyseah.ui.text.kindName
import app.fortyseah.ui.text.nightText
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.typeName
import app.fortyseah.zmanim.ui.place.placeLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** What the entry screen can do; the model behind it makes every change. */
interface EntryActions {
    fun cancel()

    /** A tap anywhere but the buttons: the countdown stops, so the user can change things. */
    fun pause()

    /** [step] of the countdown passed. */
    fun tick(step: Duration)

    /** The save button. */
    fun submit()

    fun pickType(type: EntryType)

    fun showMore()

    /**
     * A new day for the entry. A time she set stays, but one she was still asked about is then to be chosen; a hefsek or
     * mikvah takes that day's usual time.
     */
    fun pickDate(date: LocalDate)

    /** A new time of day for the entry; its day stays. */
    fun pickClock(time: LocalTime)

    /** Saves a new hefsek or mikvah as of [date], one of the days or nights the screen asks about. */
    fun saveOn(date: LocalDate)

    /** Saves a new entry at the time of its press, when the screen asks whether it was now. */
    fun saveNow()

    fun pickPlace(to: Place)

    /** Deletes the saved entry being changed. */
    fun deleteEditing()

    /** For a saved sighting: whether it counts for vestos and toward a vest kavua. Saved with the entry. */
    fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    )

    /** For a shailah: what it is about. */
    fun pickKind(kind: ShailahKind)

    /** For a bedikah, or a shailah about one: which one it is. */
    fun pickSlot(slot: BedikahSlot)

    /** For a shailah: its answer, when it is already known. "Ask rav" saves it pending. */
    fun pickOutcome(outcome: ShailahOutcome)

    fun setNote(note: String)
}

/**
 * The entry screen (spec, "Entry screen"): type, day, time and place are filled in from the button press. Submit may
 * count down and save at zero; a tap anywhere else pauses it, after which only Submit saves.
 */
@Composable
fun EntryScreen(
    draft: EntryDraft,
    now: Instant,
    currentPlace: Place?,
    recentPlaces: List<Place>,
    sunset: (LocalDate, Place) -> Instant,
    /** The day an entry of a type at a moment is of, at a place: a mikvah entered the morning after is last night's. */
    entryDay: (EntryType, Instant, Place) -> LocalDate,
    /** The nights a mikvah entered now at a place can be of, as if the saved entry being changed were not there. */
    mikvahNights: (Place, StoredEntry?) -> MikvahNights,
    actions: EntryActions,
    /** Opens the city search for the entry's place, over this screen. */
    onSearchPlace: () -> Unit,
    preview: (EntryDraft) -> AnswerPreview?,
) {
    val p = LocalPalette.current
    val tz = draft.place.timeZone
    // The countdown redraws this screen ten times a second; the day changes only with the entry.
    val day = remember(draft.type, draft.at, draft.place) { entryDay(draft.type, draft.at, draft.place) }
    val mikvah = draft.type == EntryType.MIKVAH
    val nights = remember(now, mikvah, draft.place) { if (mikvah) mikvahNights(draft.place, draft.editing) else null }
    val countsFrom = nights?.countsFrom(day)
    val postponedTo = nights?.postponedFrom(day).takeIf { draft.editing == null }
    // The day an entry of this type made now is of.
    val madeNow = remember(now, draft.type, draft.place) { entryDay(draft.type, now, draft.place) }
    // The one picker open over the screen; opening one pauses the countdown.
    var picking by remember { mutableStateOf<Picker?>(null) }
    val open = { picker: Picker ->
        actions.pause()
        picking = picker
    }
    // Once a page: not again after she cancels it, turns the phone or comes back.
    var timeAsked by rememberSaveable { mutableStateOf(false) }
    // A city found late can ask while another picker is open, which keeps what she typed in it.
    val asksForTime = draft.asked is WhenWasIt.TimeOf && picking == null && !timeAsked
    LaunchedEffect(asksForTime) {
        if (asksForTime) {
            timeAsked = true
            open(Picker.CLOCK)
        }
    }

    /** Closes the picker and uses what it gave, unless it was cancelled. */
    fun <T> done(
        value: T?,
        use: (T) -> Unit,
    ) {
        picking = null
        if (value != null) use(value)
    }

    val answers = answersTo(draft, day, nights, madeNow, actions) { open(Picker.DATE) }
    val title = if (draft.editing != null) Res.string.entry_edit_title else Res.string.entry_title
    SheetPage(
        title = stringResource(title),
        onClose = actions::cancel,
        onTap = actions::pause,
        footer = { CountdownArea(draft, entryDay, mikvahNights, answers, actions) },
        // Her tap, which stops the countdown, gives a short room to the entry.
        footerScrolls = !draft.autoSave.running,
        // The answers can stand one under the other, as on a phone, and the types are to be seen over them.
        footerRoom =
            Sizes.PinnedFootRoom +
                (Sizes.Button + Space.Medium + Space.Section) * (answers.size - 1).coerceAtLeast(0),
    ) {
        Column {
            ChipsBlock(stringResource(Res.string.entry_type)) {
                draft.types.forEach { type -> TypeChip(type, type == draft.type) { actions.pickType(type) } }
                if (!draft.showMore) {
                    // More… opens more types rather than being one of them: a quiet gray button.
                    Chip(stringResource(Res.string.type_more), actions::showMore, tint = color(p.textMuted), dot = true)
                }
            }
            // What a shailah is about: a second, smaller row inside the Type block, which grows by it.
            if (draft.type == EntryType.SHAILAH) {
                ChipsBlock(null) {
                    draft.kinds.forEach { kind ->
                        ShailahPill(
                            kindName(kind),
                            onClick = { actions.pickKind(kind) },
                            selected = kind == draft.kind,
                        )
                    }
                }
            }
            // Which bedikah: so a check-off filled in later, or a shailah about one, lands in its place.
            if (draft.aboutBedikah) {
                ChipsBlock(stringResource(Res.string.entry_which_bedikah)) {
                    val slots = DAY_SLOTS + BedikahSlot.AfterOnah + listOfNotNull(draft.editing?.bedikahSlot)
                    slots.distinct().forEach { slot ->
                        Chip(slotName(slot), { actions.pickSlot(slot) }, selected = slot == draft.slot)
                    }
                }
            }
        }

        val place = placeLabel(draft.place, currentPlace)
        RowsCard {
            // The day and the time of day are chosen apart, so an entry from a calendar day opens
            // on that day and a time is one tap. A hefsek or mikvah has no time row: it is of the day, or night.
            val dayValue =
                when {
                    answers.any() -> stringResource(Res.string.entry_choose_time)
                    nights != null -> nightText(day, nights) ?: shortDateText(day)
                    day == now.toLocalDateTime(tz).date -> stringResource(Res.string.entry_today)
                    else -> shortDateText(day)
                }
            ListRow(
                stringResource(if (mikvah) Res.string.entry_night_of else Res.string.entry_day),
                value = dayValue,
                onClick = { open(Picker.DATE) },
            )
            if (!draft.type.isOfADay) {
                ListRow(
                    stringResource(Res.string.entry_time),
                    value =
                        if (draft.timeChosen) timeText(draft.at, tz) else stringResource(Res.string.entry_choose_time),
                    // Not now: the day comes first, and then the time.
                    onClick = { open(if (draft.asked == WhenWasIt.NowOrEarlier) Picker.DATE else Picker.CLOCK) },
                )
            }
            ListRow(
                stringResource(Res.string.entry_location),
                value = place,
                onClick = { open(Picker.PLACE) },
            )
            // A spot from before a hefsek is only kept: it has no answer.
            if (draft.type == EntryType.SHAILAH && draft.kinds != EntryChoices.beforeHefsek) {
                ListRow(
                    stringResource(Res.string.entry_answer),
                    value = answerName(draft.outcome),
                    onClick = { open(Picker.ANSWER) },
                    // One that waits is opened for its answer.
                    modifier = Modifier.inView(draft.editing?.shailahOutcome == ShailahOutcome.PENDING),
                )
            }
            ListRow(
                stringResource(Res.string.entry_note),
                value = draft.note.trim().ifEmpty { stringResource(DesignRes.string.add) },
                onClick = { open(Picker.NOTE) },
            )
        }

        // Sunset changes only with the day or place.
        val sunsetAt = remember(day, draft.place) { sunset(day, draft.place) }
        // A shailah saved with its answer: what that answer changes, from the engine.
        val effect =
            if (draft.type == EntryType.SHAILAH) {
                val key = Triple(draft.at, draft.place, draft.kind)
                answerEffect(draft.outcome, draft.at, draft.place, draft.place, key) { preview(draft) }
                    .take(MAX_EFFECT_LINES)
            } else {
                emptyList()
            }
        val helper =
            buildList {
                if (nights?.held == true) {
                    add(stringResource(Res.string.entry_mikvah_shailah_open))
                }
                addAll(effect)
                if (effect.isEmpty() &&
                    draft.timeChosen &&
                    draft.at == draft.openedAt &&
                    draft.autoSave.total != null &&
                    !draft.type.isOfADay
                ) {
                    add(stringResource(Res.string.entry_time_note))
                }
                if (postponedTo != null) {
                    add(stringResource(Res.string.entry_mikvah_postponed, shortDateText(postponedTo)))
                }
                // But for a mikvah's tonight, there is no sunset to name while the day is asked.
                val dayKnown = nights != null || answers.isEmpty()
                if (effect.isEmpty() && postponedTo == null && dayKnown) {
                    val (line, at) =
                        when {
                            countsFrom == null -> Res.string.entry_sunset_today to sunsetAt
                            draft.asked == WhenWasIt.Known -> Res.string.entry_counts_from to countsFrom
                            else -> Res.string.entry_tonight_counts_from to countsFrom
                        }
                    add(stringResource(line, timeText(at, tz), place))
                }
            }
        if (helper.any()) Hint(helper.joinToString("\n"), Modifier.fillMaxWidth(), TextAlign.Center)
        if (draft.editing != null && draft.type == EntryType.SIGHTING) {
            RowsCard {
                ToggleRow(
                    stringResource(Res.string.entry_counts_for_vestos),
                    draft.countsForVestos,
                    { actions.setCounts(it, it) },
                )
                ToggleRow(
                    stringResource(Res.string.entry_counts_for_kavua),
                    draft.countsForKavua,
                    { actions.setCounts(draft.countsForVestos, it) },
                    enabled = draft.countsForVestos,
                )
            }
            Note(stringResource(Res.string.entry_counts_explain))
        }
    }

    when (picking) {
        Picker.DATE -> {
            // No day later than the one an entry made now is of: none still ahead, but a mikvah's tonight.
            DateDialog(day, latest = nights?.offered?.lastOrNull() ?: madeNow) {
                done(it) { date ->
                    if (draft.asked == WhenWasIt.NowOrEarlier) picking = Picker.CLOCK
                    actions.pickDate(date)
                }
            }
        }

        Picker.CLOCK -> {
            TimeDialog(shortDateText(day), draft.at.toLocalDateTime(tz).time) { done(it, actions::pickClock) }
        }

        Picker.ANSWER -> {
            ChoiceDialog(
                title = stringResource(Res.string.entry_answer),
                choices = ShailahOutcome.entries.map { it to answerName(it) },
                selected = draft.outcome,
            ) { done(it, actions::pickOutcome) }
        }

        Picker.NOTE -> {
            TextDialog(stringResource(Res.string.entry_note), draft.note) { done(it, actions::setNote) }
        }

        Picker.PLACE -> {
            ChoiceDialog(
                title = stringResource(Res.string.entry_location),
                choices =
                    (listOfNotNull(currentPlace) + recentPlaces.filter { it != currentPlace })
                        .map { it to placeLabel(it, currentPlace) },
                selected = draft.place,
                last =
                    stringResource(Res.string.place_search) to {
                        picking = null
                        onSearchPlace()
                    },
            ) { done(it, actions::pickPlace) }
        }

        null -> {}
    }
}

/** An entry type's chip, in its color, with a dot. */
@Composable
private fun TypeChip(
    type: EntryType,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalPalette.current.fillColors(type)
    Chip(
        typeName(type),
        onClick,
        selected = selected,
        tint = color(colors.fill),
        // Text on a selected chip is the fill's own, so dark brown on amber, which white would not pass.
        onTint = color(colors.onFill),
        dot = true,
    )
}

private enum class Picker { DATE, CLOCK, PLACE, ANSWER, NOTE }

/** The helper line under the card has room for three lines. */
private const val MAX_EFFECT_LINES = 3
