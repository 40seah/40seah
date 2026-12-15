package app.fortyseah.ui.model

import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import kotlin.math.roundToLong

/** The type chips on the entry screen, in order. Shailah is a main type; the rest wait under More…. */
object EntryChoices {
    val main: List<EntryType> = listOf(EntryType.SIGHTING, EntryType.HEFSEK, EntryType.MIKVAH, EntryType.SHAILAH)
    val more: List<EntryType> =
        listOf(
            EntryType.BEDIKAH,
            EntryType.PREGNANCY,
            EntryType.BIRTH,
            EntryType.MISCARRIAGE,
            EntryType.STOPPED_NURSING,
        )

    /** Entries of a day, not a moment: saved at their usual time (AppModel.usualTime), with no time row. */
    val dayOnly: Set<EntryType> = setOf(EntryType.HEFSEK, EntryType.MIKVAH)

    /**
     * Places of earlier entries to offer on the location row, newest first and without repeats: two places
     * within about a kilometer with the same label are the same place.
     */
    fun recentPlaces(
        entries: List<StoredEntry>,
        limit: Int = 4,
    ): List<Place> =
        entries
            .sortedByDescending { it.at }
            .map { it.place }
            .distinctBy { placeKey(it) }
            .take(limit)

    internal fun placeKey(place: Place): String =
        "${(place.latitude * 100).roundToLong()},${(place.longitude * 100).roundToLong()},${place.label}"
}
