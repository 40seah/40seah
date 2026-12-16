package app.fortyseah.ui.model

import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.StoredEntry
import app.fortyseah.diagnostics.ReportSection
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.place.BundledPlaces
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Where testers' problem reports go. The address only fills in the email; the app sends nothing itself. */
const val REPORT_ADDRESS: String = "bugs@40seah.org"

/** How far past today a report's timeline runs, so the onahs and mikvah night to come are in it. */
private const val REPORT_AHEAD_DAYS = 60

/**
 * 40seah's sections of a problem report (ADR 0049): every setting, every record, and what the engine works out at
 * [now]. Unless [exactPlaces], each place goes to its nearest town and each entry's time to its minute first.
 */
internal suspend fun problemSections(
    store: LocalStore,
    place: Place?,
    now: Instant,
    exactPlaces: Boolean,
): List<ReportSection> =
    withContext(Dispatchers.Default) {
        val towns = if (exactPlaces) null else BundledPlaces.index()
        val move: (Place) -> Place = { towns?.townNear(it) ?: it }
        // An entry's time taken from the exact place's sunset would give that place away; when it was saved would not.
        val blur = towns?.let { { e: StoredEntry -> e.copy(place = move(e.place), at = e.at.toMinute()) } }
        val settings =
            store.settings.all().map { (key, value) ->
                "$key = ${store.settings.placeOf(value)?.let(move) ?: value}"
            }
        val records = RecordsFile.write(store, blur)
        val entries =
            blur?.let { b -> store.entries.active().map { b(it).toEngineEntry() } } ?: store.entries.forEngine()
        val halachic = store.settings.halachic()
        val results =
            place?.let(move)?.let { "Place: $it\n" + workedOut(entries, halachic, it, now) }
        listOf(
            ReportSection("Settings", settings.joinToString("\n")),
            ReportSection("Records", records),
            ReportSection("Worked out", results ?: "No place to work out times for"),
        )
    }

private fun Instant.toMinute(): Instant = Instant.fromEpochSeconds(epochSeconds - epochSeconds.mod(60L))

/** The status at [now] and the timeline from the first entry to [REPORT_AHEAD_DAYS] ahead, one item a line. */
private fun workedOut(
    entries: List<Entry>,
    settings: HalachicSettings,
    place: Place,
    now: Instant,
): String {
    val today = now.toLocalDateTime(place.timeZone).date
    val first = entries.minOfOrNull { it.at }?.toLocalDateTime(place.timeZone)?.date ?: today
    // One clock for both runs, so each day's zmanim are worked out once.
    val clock = HalachicClock(settings.time)
    val timeline = Engine.computeTimeline(entries, settings, place, first, today.plusDays(REPORT_AHEAD_DAYS), clock)
    val status = Engine.status(entries, settings, place, now, clock)
    val items =
        listOf(
            "Period" to timeline.periods,
            "Onah" to timeline.onahs,
            "Cycle" to timeline.cycles,
            "Flag" to timeline.flags,
            "Vest kavua" to timeline.kavuahs,
            "Kavua suggestion" to timeline.kavuaSuggestions,
            "Pending shailah" to timeline.pendingShailahs,
        ).flatMap { (name, list) -> list.map { "$name: $it" } }
    val paused = listOf("Vestos paused from: ${timeline.vestosPausedFrom}", "Nursing: ${timeline.nursing}")
    return (listOf("Now: $now", "Rules: $settings", "Status: $status") + paused + items).joinToString("\n")
}
