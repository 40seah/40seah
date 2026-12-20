package app.fortyseah.ui.model

import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.diagnostics.ReportSection
import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Instant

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
                place?.let { "Place: $it\n" + Engine.workings(entries, halachic, it, now) }
                    ?: "No place to work out times for",
            ),
        )
    }
}
