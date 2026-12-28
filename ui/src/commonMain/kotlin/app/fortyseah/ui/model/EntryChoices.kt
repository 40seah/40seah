package app.fortyseah.ui.model

import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.places.Place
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

    /** What a shailah can be about in the niddah days before a hefsek, when a spot is only kept (ADR 0129). */
    val beforeHefsek: List<ShailahKind> = listOf(ShailahKind.SPOTTING)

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
