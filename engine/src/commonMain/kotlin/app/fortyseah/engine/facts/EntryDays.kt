package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.entryDate
import app.fortyseah.engine.rules.sevenDaysOn
import app.fortyseah.engine.rules.slot
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate

/** The civil [date] an entry counts for; with an [onah], a night is dated by the evening it begins. */
data class EntryDay(
    val date: LocalDate,
    /** Only for what counts as a sighting. */
    val onah: Onah? = null,
)

/** How many periods back an update's changes are shown to her (ADR 0124). */
private const val PERIODS_BACK = 3

/** What the engine counts as a sighting, with a shailah answered niddah. */
private val STARTS = setOf(EntryType.SIGHTING, EntryType.BIRTH, EntryType.MISCARRIAGE)

/**
 * What each of [entries] since the third-last period began counts for, by id: null where it does not count. What no rule
 * gives a day, such as a pregnancy or a bedikah outside the seven days, is left out.
 */
internal fun Timeline.entryDays(
    entries: List<Entry>,
    clock: HalachicClock,
): Map<String, EntryDay?> {
    // A sighting in the seven days or before the mikvah begins a cycle, but not another period.
    val from =
        cycles
            .filterNot { it.isRestart }
            .takeLast(PERIODS_BACK)
            .firstOrNull()
            ?.start ?: return emptyMap()
    val mikvahs = cycles.mapNotNull { it.mikvahId }
    val refusals = setOf(FlagKind.HEFSEK_TOO_EARLY, FlagKind.HEFSEK_NOT_EXPECTED)
    val refused = flags.filter { it.kind in refusals }.map { it.entryId }
    return buildMap {
        for (entry in entries.filter { !it.deleted && it.at >= from }) {
            val bedikah = bedikahDates[entry.id]
            when {
                entry.type.isOfADay -> {
                    val counts = if (entry.type == EntryType.HEFSEK) entry.id !in refused else entry.id in mikvahs
                    put(entry.id, EntryDay(clock.entryDate(entry.type, entry.at, entry.place)).takeIf { counts })
                }

                entry.type in STARTS || entry.outcome == ShailahOutcome.NIDDAH -> {
                    val slot = clock.classify(entry.at, entry.place).slot
                    put(entry.id, EntryDay(slot.startDate, slot.onah))
                }

                bedikah != null && sevenDaysOn(bedikah.date) != null -> {
                    put(entry.id, EntryDay(bedikah.date).takeIf { bedikah.counts })
                }
            }
        }
    }
}
