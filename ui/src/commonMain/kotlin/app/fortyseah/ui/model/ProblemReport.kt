package app.fortyseah.ui.model

import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.diagnostics.ReportSection
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.plusDays
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** How far past today a report's timeline runs, so the onahs and mikvah night to come are in it. */
private const val REPORT_AHEAD_DAYS = 60

/**
 * 40seah's sections of a problem report (ADR 0049): every setting, every record, and what the engine works out at
 * [now] for [place], as the phone showed it. The store is read here, as an export reads it; the rest runs off it.
 */
internal suspend fun problemSections(
    store: LocalStore,
    place: Place?,
    now: Instant,
): List<ReportSection> {
    val settings = store.settings.all()
    val records = RecordsFile.write(store)
    val entries = store.entries.forEngine()
    val halachic = store.settings.halachic()
    return withContext(Dispatchers.Default) {
        listOf(
            ReportSection("Settings", settings.entries.joinToString("\n") { (key, value) -> "$key = $value" }),
            ReportSection("Records", records),
            ReportSection(
                "Worked out",
                place?.let { "Place: $it\n" + workedOut(entries, halachic, it, now) }
                    ?: "No place to work out times for",
            ),
        )
    }
}

/** The status at [now] and the timeline from the first entry to [REPORT_AHEAD_DAYS] ahead, one item a line. */
private fun workedOut(
    entries: List<Entry>,
    settings: HalachicSettings,
    place: Place,
    now: Instant,
): String {
    val today = now.toLocalDateTime(place.timeZone).date
    val first = entries.minOfOrNull { it.at }?.toLocalDateTime(place.timeZone)?.date ?: today
    // A clock of its own, as the app's is not shared across threads; both runs use it, so zmanim are worked out once.
    val clock = HalachicClock(settings.time)
    val timeline = Engine.computeTimeline(entries, settings, place, first, today.plusDays(REPORT_AHEAD_DAYS), clock)
    val status = Engine.status(entries, settings, place, now, clock)
    // Every list in Timeline, so a new one is added here too.
    val items =
        listOf(
            "Period" to timeline.periods,
            "Onah" to timeline.onahs,
            "Cycle" to timeline.cycles,
            "Flag" to timeline.flags,
            "Vest kavua" to timeline.kavuahs,
            "Kavua suggestion" to timeline.kavuaSuggestions,
            "Pending shailah" to timeline.pendingShailahs,
            "Vest start" to timeline.vestStarts,
        ).flatMap { (name, list) -> list.map { "$name: $it" } }
    val paused = listOf("Vestos paused from: ${timeline.vestosPausedFrom}", "Nursing: ${timeline.nursing}")
    return (listOf("Now: $now", "Rules: $settings", "Status: $status") + paused + items).joinToString("\n")
}
