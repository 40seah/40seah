package app.fortyseah.engine.rules

import app.fortyseah.engine.Engine
import app.fortyseah.engine.TestPlaces
import app.fortyseah.engine.place.Place
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant
import kotlin.time.Instant

/** Builds a list of entries for a test, one line per entry, in local time at [place]. */
class History(
    val place: Place = TestPlaces.brooklyn,
) {
    val entries = mutableListOf<Entry>()

    fun at(localDateTime: String): Instant = LocalDateTime.parse(localDateTime).toInstant(place.timeZone)

    fun add(
        type: EntryType,
        localDateTime: String,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
    ): Entry {
        val entry =
            Entry("${type.name.lowercase()}-${entries.size + 1}", type, at(localDateTime), place, outcome = outcome)
        entries += entry
        return entry
    }

    fun sighting(t: String) = add(EntryType.SIGHTING, t)

    fun hefsek(t: String) = add(EntryType.HEFSEK, t)

    fun mikvah(t: String) = add(EntryType.MIKVAH, t)

    fun shailah(
        t: String,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
    ) = add(EntryType.SHAILAH, t, outcome)

    /** A whole cycle: sighting, hefsek on the earliest day at 13:00, mikvah on the night after day 7. */
    fun cycle(
        sightingAt: String,
        settings: HalachicSettings = Presets.standardAshkenazi,
    ) {
        sighting(sightingAt)
        val timeline = timeline(settings, LocalDate.parse(sightingAt.take(10)), LocalDate.parse(sightingAt.take(10)))
        val c = timeline.cycles.last()
        hefsek("${c.earliestHefsekDate}T13:00")
        val after = timeline(settings, c.earliestHefsekDate, c.earliestHefsekDate).cycles.last()
        mikvah("${after.sevenDays.last()}T21:30")
    }

    fun timeline(
        settings: HalachicSettings = Presets.standardAshkenazi,
        from: LocalDate,
        to: LocalDate,
    ): Timeline = Engine.computeTimeline(entries, settings, place, from, to)

    fun timeline(
        from: String,
        to: String,
        settings: HalachicSettings = Presets.standardAshkenazi,
    ): Timeline = timeline(settings, LocalDate.parse(from), LocalDate.parse(to))

    fun status(
        now: String,
        settings: HalachicSettings = Presets.standardAshkenazi,
    ): Status = Engine.status(entries, settings, place, at(now))
}

/** Onah slots as readable strings, such as "night of 2027-01-31" or "day of 2027-02-01". */
fun Timeline.slots(): List<String> = onahs.map { it.slot.toString() }

fun Timeline.onah(slot: String): VesesOnah? = onahs.firstOrNull { it.slot.toString() == slot }

/** A short code for a reason, as the golden fixtures write it: "beinonis30", "haflagah26", "or-zarua" and so on. */
fun Reason.code(): String =
    when (this) {
        is Reason.OnahBeinonis -> "beinonis$day"
        is Reason.Haflagah -> "haflagah$intervalDays"
        is Reason.YomHachodesh -> if (movedFromMissingDay) "hachodesh-moved" else "hachodesh"
        is Reason.KavuaHaflagah -> "kavua-haflagah$intervalDays"
        is Reason.KavuaHachodesh -> "kavua-hachodesh$dayOfMonth"
        is Reason.OrZarua -> "or-zarua"
        is Reason.FromEntry -> type.name.lowercase()
        is Reason.SevenDaysEnded -> "seven-days-ended"
        Reason.NoEntries -> "no-entries"
    }

fun VesesOnah.kinds(): List<String> = reasons.map { it.code() }
