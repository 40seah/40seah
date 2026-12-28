package app.fortyseah.ui

import app.fortyseah.data.ExportFile
import app.fortyseah.data.ExportFileException
import app.fortyseah.data.LocalStore
import app.fortyseah.data.NewerDataException
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.phoneCrypto
import app.fortyseah.data.sync.Sharing
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.Report
import app.fortyseah.diagnostics.ReportedApp
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.places.Place
import app.fortyseah.ui.model.AppTime
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.TimeChoice
import app.fortyseah.ui.model.Waiting
import app.fortyseah.ui.model.problemSections
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.utcDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Instant

enum class ImportResult(
    val restored: Boolean = false,
) {
    DONE(restored = true),

    /** Restored, and the minhag before, after and in the file are not all the same, so she is told which it is now. */
    DONE_WITH_ANOTHER_MINHAG(restored = true),
    WRONG_PASSPHRASE,
    NOT_A_FILE,
    TOO_NEW,
}

/**
 * Her records beside the day's entries: past periods added at once, what she deleted, a sealed copy made or
 * restored, and a problem report.
 */
@OptIn(ModelWorkings::class)
class RecordsModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val calendar: CalendarModel,
    private val saves: SavesModel,
    private val sharing: Sharing?,
    private val sync: SyncModel,
) {
    /**
     * Saves past periods as sightings, each closed by an estimated hefsek and mikvah when they fit before the next;
     * the latest only with [wentToMikvah]. False with no place, or where this phone may not.
     */
    fun savePastPeriods(
        periods: List<PastPeriod>,
        wentToMikvah: Boolean,
    ): Boolean {
        if (!core.mayEdit()) return false
        val place = calendar.place() ?: return false
        if (periods.isEmpty()) return true
        val now = core.now()
        val saved = sightings().mapTo(mutableSetOf()) { it.date }
        val snapshot = calendar.snapshotOf(place, now)
        val chosen =
            periods
                .filter { it.date !in saved }
                .map {
                    AppTime(it.date, if (it.onah == Onah.DAY) TimeChoice.PERIOD_BY_DAY else TimeChoice.PERIOD_AT_NIGHT)
                }.associateBy { saves.timeOf(it, snapshot) }
        val times = chosen.keys.filter { it < now }.sorted()
        if (times.isEmpty()) return true
        saves.saved {
            val begun = times.map { store.entries.add(EntryType.SIGHTING, it, place) }
            val sightingTimes =
                store.entries
                    .forEngine()
                    .filter { it.type == EntryType.SIGHTING }
                    .map { it.at }
            val closed =
                times.flatMap { start ->
                    val next = sightingTimes.firstOrNull { it > start }
                    when {
                        next != null -> closePeriod(start, next, fitsOnly = true, place)
                        wentToMikvah -> closePeriod(start, now, fitsOnly = false, place)
                        else -> emptyList()
                    }
                }
            Waiting(begun + closed, begun.zip(times) { sighting, at -> sighting.id to chosen.getValue(at) }.toMap())
        }
        return true
    }

    /**
     * Saves the hefsek and mikvah that most likely closed a past period begun at [start]
     * ([app.fortyseah.engine.facts.Snapshot.closing]).
     */
    private fun closePeriod(
        start: Instant,
        limit: Instant,
        fitsOnly: Boolean,
        place: Place,
    ): List<StoredEntry> =
        calendar.snapshotOf(place).closing(start, limit, fitsOnly).map { (type, at) ->
            store.entries.add(type, at, place)
        }

    /** The stored sightings, newest first and one a day. */
    fun sightings(): List<StoredEntry> =
        store.entries
            .active()
            .filter { it.type == EntryType.SIGHTING }
            .sortedByDescending { it.at }
            .distinctBy { it.date }

    /** The number of sightings stored, for the Ready summary. */
    fun sightingCount(): Int = store.entries.active().count { it.type == EntryType.SIGHTING }

    /** Not of another phone's calendar: no copy of it is made here. */
    fun canExport(): Boolean = core.canEdit && core.platform.canPickFiles && phoneCrypto() != null

    /** Everything entered, sealed with [passphrase]. The key derivation takes about a second, off the main thread. */
    suspend fun exportFile(passphrase: String): ByteArray {
        val crypto = phoneCrypto() ?: error("Export is not available")
        val text = RecordsFile.write(store)
        return withContext(Dispatchers.Default) { ExportFile.seal(text, passphrase, crypto) }
    }

    /** The app as a problem report names it, and where reports go (ADR 0095). */
    val reportedApp: ReportedApp
        get() = ReportedApp(APP_NAME, core.platform.appVersion, "help@40seah.org", "$REPOSITORY/issues")

    /** A full problem report as of now (ADR 0049), with exact places and times. */
    suspend fun report(): Report =
        core.now().let { Report(reportedApp, problemSections(store, sharing, calendar.place(), it), made = it) }

    /** A name for the export that says nothing about what the app is for. */
    fun exportName(): String = "$APP_NAME-${core.now().utcDate()}.$APP_NAME"

    /** Restores [file]: its records are replayed, so entries on this phone stay and the newer change wins. */
    suspend fun importFile(
        file: ByteArray,
        passphrase: String,
    ): ImportResult {
        val crypto = phoneCrypto() ?: return ImportResult.NOT_A_FILE
        val text =
            try {
                withContext(Dispatchers.Default) { ExportFile.open(file, passphrase, crypto) }
            } catch (e: ExportFileException) {
                return when (e.reason) {
                    ExportFileException.Reason.NOT_AN_EXPORT -> ImportResult.NOT_A_FILE
                    ExportFileException.Reason.TOO_NEW -> ImportResult.TOO_NEW
                    ExportFileException.Reason.WRONG_PASSPHRASE -> ImportResult.WRONG_PASSPHRASE
                }
            }
        val before = store.settings.halachic().preset
        val inFile: PresetId?
        try {
            inFile = store.transaction { RecordsFile.apply(store, text).also { saves.entriesChanged() } }
            DebugLog.note("entries imported")
        } catch (e: NewerDataException) {
            return ImportResult.TOO_NEW
        } catch (e: IllegalArgumentException) {
            return ImportResult.NOT_A_FILE
        } catch (e: IllegalStateException) {
            return ImportResult.NOT_A_FILE
        }
        sync.sendSoon()
        val now = store.settings.halachic().preset
        return if (now == before && now == inFile) ImportResult.DONE else ImportResult.DONE_WITH_ANOTHER_MINHAG
    }

    /** Deleted entries, most recently deleted first, for the Recently deleted card. */
    fun recentlyDeleted(): List<StoredEntry> = store.entries.recentlyDeleted()

    fun restore(id: String) {
        if (!core.mayEdit()) return
        store.transaction {
            store.entries.restore(id)
            saves.entriesChanged()
        }
    }
}
