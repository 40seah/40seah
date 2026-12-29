package app.fortyseah.ui.model

import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.sync.Sharing
import app.fortyseah.diagnostics.ReportSection
import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.places.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Instant

/**
 * 40seah's sections of a problem report (ADR 0049): every setting, every record, and what the engine works out at [now]
 * for [place], having [left] others, as the phone showed it; of another phone's calendar, only this phone's settings.
 */
internal suspend fun problemSections(
    store: LocalStore,
    sharing: Sharing?,
    place: Place?,
    left: List<PlaceLeft>,
    now: Instant,
): List<ReportSection> {
    // The store is read here, as an export reads it; the rest runs off it.
    val settings = store.settings.all(shared = !store.viewing).map { (key, value) -> "$key = $value" }
    val shares = listOfNotNull(sharing?.takeIf { it.on }?.let { section("Sharing", it.reportLines()) })
    if (store.viewing) return listOf(section("Settings", settings)) + shares
    val records = RecordsFile.write(store)
    val entries = store.entries.forEngine()
    val halachic = store.settings.halachic()
    return withContext(Dispatchers.Default) {
        listOf(
            section("Settings", settings),
            ReportSection("Records", records),
            ReportSection(
                "Worked out",
                place?.let { "Place: $it\n" + Engine.workings(entries, halachic, it, now, left) }
                    ?: "No place to work out times for",
            ),
        ) + shares
    }
}

private fun section(
    title: String,
    lines: List<String>,
) = ReportSection(title, lines.joinToString("\n"))
