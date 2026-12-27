package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.model.Waiting

/** The shailahs still waiting for an answer, an answer given at once, and what Today would show after one. */
@OptIn(ModelWorkings::class)
class ShailahsModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val calendar: CalendarModel,
    private val saves: SavesModel,
    private val pages: PagesModel,
) {
    /** Shailahs with no answer yet, oldest first: the open-shailos list. */
    fun openShailahs(): List<StoredEntry> =
        store.entries
            .active()
            .filter { it.type == EntryType.SHAILAH && it.shailahOutcome == ShailahOutcome.PENDING }
            .sortedBy { it.at }

    /**
     * Answers the shailah [id] at once: a swipe on the open-shailos list (right for OK, left and confirmed for
     * Niddah).
     */
    fun answerNow(
        id: String,
        outcome: ShailahOutcome,
    ) {
        if (!core.mayEdit()) return
        val before = store.entries.get(id) ?: return
        saves.saved { Waiting(store.entries.answerShailah(id, outcome, before.answerNote)) }
        closeListWhenNoneOpen()
    }

    /** The list closes with its last open shailah. */
    @ModelWorkings
    internal fun closeListWhenNoneOpen() {
        if (openShailahs().isEmpty()) pages.closeShailahList()
    }

    /** What the Today screen would show if the shailah [id] were answered [outcome]. */
    fun previewAnswer(
        id: String,
        outcome: ShailahOutcome,
    ): TodayView? = calendar.place()?.let { preview(store.entries.forEngine(), id, outcome, it) }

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
    ): TodayView = calendar.snapshotOf(place, entries = entries).preview(id, outcome)

    private companion object {
        /** The id of a shailah on the entry screen, for its preview; never saved. */
        const val DRAFT_ID = "draft-shailah"
    }
}
