package app.fortyseah.data

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.recordJson
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.noteOnAnswer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class EntryRepositoryTest {
    private val clock = TestClock()
    private val store = freshStore(clock)
    private val entries = store.entries

    @Test
    fun addsAnEntryWithEveryColumn() {
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-30T15:00:00Z"), jerusalem, note = "after shul")
        val read = entries.get(e.id)!!
        assertEquals(e, read)
        assertEquals(EntryType.SIGHTING, read.type)
        assertEquals(jerusalem, read.place)
        assertEquals("Asia/Jerusalem", read.place.tzId)
        assertEquals("after shul", read.note)
        assertEquals(clock.time, read.createdAt)
        assertEquals(store.deviceId, read.version.deviceId)
        assertEquals(AuthorRole.WIFE, read.authorRole)
        assertEquals(36, e.id.length)
    }

    @Test
    fun everyWriteAppendsOneRecordWithTheRowAfterIt() {
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-30T15:00:00Z"), brooklyn)
        clock.advance(1.minutes)
        val edited = entries.edit(e.id, at = Instant.parse("2026-11-30T16:00:00Z"))
        entries.delete(e.id)
        entries.restore(e.id)
        val log = store.changeLog.all()
        assertEquals(4, log.size)
        assertTrue(log.zipWithNext().all { (a, b) -> a.hlc < b.hlc })
        assertEquals(edited.version.hlc, log[1].hlc)
        val row = recordJson.decodeFromString(EntryRecord.serializer(), log[1].contents)
        assertEquals(Instant.parse("2026-11-30T16:00:00Z").toEpochMilliseconds(), row.effectiveEpoch)
        assertEquals(ChangeRecord.ENTRIES, log[1].table)
        assertEquals(e.id, log[1].rowId)
    }

    @Test
    fun aRecordWithAnElevationStillReads() {
        // A record from before schema 2 still has its elevation, which is ignored (ADR 0031).
        entries.add(EntryType.SIGHTING, Instant.parse("2026-11-30T15:00:00Z"), brooklyn)
        val contents =
            store.changeLog
                .all()
                .single()
                .contents
        val old = recordJson.parseToJsonElement(contents).jsonObject + ("elevation_m" to JsonPrimitive(58.5))
        assertEquals(
            recordJson.decodeFromString(EntryRecord.serializer(), contents),
            recordJson.decodeFromString(EntryRecord.serializer(), JsonObject(old).toString()),
        )
    }

    @Test
    fun editOverwritesInPlaceAndKeepsCreationTime() {
        val e = entries.add(EntryType.HEFSEK, Instant.parse("2026-12-04T20:00:00Z"), brooklyn)
        clock.advance(5.minutes)
        val edited = entries.edit(e.id, at = Instant.parse("2026-12-04T20:30:00Z"), place = jerusalem)
        assertEquals(e.createdAt, edited.createdAt)
        assertEquals(clock.time, edited.updatedAt)
        assertTrue(edited.version > e.version)
        assertEquals(listOf(edited), entries.active())
    }

    @Test
    fun anEditOfEverythingIsOneRecord() {
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-12-06T18:00:00Z"), brooklyn)
        val edited =
            entries.edit(
                e.id,
                type = EntryType.SHAILAH,
                at = Instant.parse("2026-12-06T19:00:00Z"),
                place = jerusalem,
                note = "day 2",
                kind = ShailahKind.BEDIKAH,
                slot = BedikahSlot.OfDay(1),
                outcome = ShailahOutcome.CONTINUE,
                countsForVestos = false,
                countsForKavua = false,
            )
        val expected =
            mapOf(
                "note" to "day 2",
                "kind" to "bedikah",
                "slot" to "1",
                "outcome" to "continue",
                "ignore-vestos" to "true",
                "ignore-kavua" to "true",
            )
        assertEquals(expected, edited.payload.mapValues { it.value.jsonPrimitive.content })
        assertEquals(EntryType.SHAILAH to jerusalem, edited.type to edited.place)
        assertEquals(edited, entries.get(e.id))
        assertEquals(2, store.changeLog.size())
    }

    @Test
    fun anEditThatChangesNothingLogsNothing() {
        val e = entries.add(EntryType.MIKVAH, Instant.parse("2026-12-10T23:00:00Z"), brooklyn)
        assertEquals(e, entries.edit(e.id, at = e.at))
        assertEquals(1, store.changeLog.size())
    }

    @Test
    fun deleteMovesToRecentlyDeletedAndRestoreBringsItBack() {
        val a = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T15:00:00Z"), brooklyn)
        val b = entries.add(EntryType.BEDIKAH, Instant.parse("2026-11-02T15:00:00Z"), brooklyn)
        clock.advance(1.minutes)
        entries.delete(a.id)
        clock.advance(1.minutes)
        entries.delete(b.id)
        assertEquals(emptyList(), entries.active())
        assertEquals(listOf(b.id, a.id), entries.recentlyDeleted().map { it.id })
        assertEquals(emptyList(), entries.forEngine())

        entries.restore(a.id)
        assertEquals(listOf(a.id), entries.active().map { it.id })
        assertEquals(listOf(b.id), entries.recentlyDeleted().map { it.id })
    }

    @Test
    fun missingEntriesAndDuplicateIdsAreRefused() {
        assertFailsWith<IllegalArgumentException> { entries.delete("nope") }
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T15:00:00Z"), brooklyn)
        assertFailsWith<IllegalArgumentException> { entries.add(EntryType.SIGHTING, e.at, brooklyn, id = e.id) }
        assertEquals(1, store.changeLog.size())
    }

    @Test
    fun shailahStartsPendingAndKeepsItsAnswer() {
        val s = entries.add(EntryType.SHAILAH, Instant.parse("2026-12-06T18:00:00Z"), brooklyn, note = "bedikah day 2")
        assertEquals(ShailahOutcome.PENDING, s.shailahOutcome)
        assertNull(s.payload["outcome"])

        val answered = entries.edit(s.id, outcome = ShailahOutcome.NIDDAH)
        assertEquals(ShailahOutcome.NIDDAH, entries.get(s.id)!!.shailahOutcome)
        assertEquals("bedikah day 2", answered.note)
        assertEquals(ShailahOutcome.NIDDAH, entries.forEngine().single().outcome)

        entries.edit(s.id, outcome = ShailahOutcome.CONTINUE)
        assertEquals(ShailahOutcome.CONTINUE, entries.get(s.id)!!.shailahOutcome)

        entries.edit(s.id, outcome = ShailahOutcome.PENDING)
        assertNull(entries.get(s.id)!!.payload["outcome"])
        assertEquals(4, store.changeLog.size())
    }

    @Test
    fun onlyAShailahTakesAnAnswer() {
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-12-06T18:00:00Z"), brooklyn)
        assertEquals(e, entries.edit(e.id, kind = ShailahKind.SPOTTING, outcome = ShailahOutcome.NIDDAH))
    }

    @Test
    fun changingAShailahToAnotherTypeDropsItsAnswer() {
        val s = entries.add(EntryType.SHAILAH, Instant.parse("2026-12-06T18:00:00Z"), brooklyn)
        entries.edit(s.id, outcome = ShailahOutcome.NIDDAH)
        val changed = entries.edit(s.id, type = EntryType.SIGHTING)
        assertEquals(ShailahOutcome.PENDING, changed.shailahOutcome)
    }

    @Test
    fun aShailahKeepsItsKindAndTheNoteOnItsAnswer() {
        val s =
            entries.add(
                EntryType.SHAILAH,
                Instant.parse("2026-12-06T18:00:00Z"),
                brooklyn,
                kind = ShailahKind.SPOTTING,
            )
        assertEquals(ShailahKind.SPOTTING, s.shailahKind)
        assertEquals(ShailahOutcome.PENDING, s.shailahOutcome)

        store.noteOnAnswer(s.id, "Rabbi K., by phone")
        val answered = entries.edit(s.id, outcome = ShailahOutcome.CONTINUE)
        assertEquals("Rabbi K., by phone", answered.answerNote)
        assertEquals(ShailahKind.SPOTTING, answered.shailahKind)
        // Its one note takes the place of both.
        val noted = entries.edit(s.id, note = "Rabbi K.")
        assertEquals("Rabbi K." to null, noted.note to noted.answerNote)

        // Names from a newer version read as no kind and no answer, so the shailah stays open.
        val newer = s.copy(payload = JsonObject(mapOf("kind" to JsonPrimitive("x"), "outcome" to JsonPrimitive("y"))))
        assertNull(newer.shailahKind)
        assertEquals(ShailahOutcome.PENDING, newer.shailahOutcome)
        // So does what is no text at all.
        assertNull(s.copy(payload = JsonObject(mapOf("note" to JsonArray(emptyList())))).note)

        assertEquals(ShailahKind.OTHER, entries.edit(s.id, kind = ShailahKind.OTHER).shailahKind)
        val sighting = entries.edit(s.id, type = EntryType.SIGHTING)
        assertTrue(StoredEntry.SHAILAH_KEYS.none { it in sighting.payload })
    }

    @Test
    fun spottingIsStillSavedAsAStain() {
        val at = Instant.parse("2026-12-06T18:00:00Z")
        val spot = entries.add(EntryType.SHAILAH, at, brooklyn, kind = ShailahKind.SPOTTING)
        assertEquals(JsonPrimitive("stain"), spot.toRecord().payload["kind"])
        assertTrue(spot.toEngineEntry().aboutSpotting)
        // An older entry with no kind is not one, nor is one about a bedikah.
        assertFalse(entries.add(EntryType.SHAILAH, at, brooklyn).toEngineEntry().aboutSpotting)
        assertFalse(
            entries.add(EntryType.SHAILAH, at, brooklyn, kind = ShailahKind.BEDIKAH).toEngineEntry().aboutSpotting,
        )
    }

    @Test
    fun aBedikahKeepsItsSlot() {
        val b =
            entries.add(
                EntryType.BEDIKAH,
                Instant.parse("2026-12-14T14:12:00Z"),
                brooklyn,
                slot = BedikahSlot.OfDay(1),
            )
        assertEquals(BedikahSlot.OfDay(1), b.bedikahSlot)
        assertEquals(BedikahSlot.AfterOnah, entries.edit(b.id, slot = BedikahSlot.AfterOnah).bedikahSlot)
        // A name from a newer version reads as no slot.
        assertNull(b.copy(payload = JsonObject(mapOf("slot" to JsonPrimitive("noon")))).bedikahSlot)
        assertNull(entries.add(EntryType.BEDIKAH, Instant.parse("2026-12-14T20:00:00Z"), brooklyn).bedikahSlot)
    }

    @Test
    fun aShailahCanBeSavedWithItsAnswer() {
        val s =
            entries.add(
                EntryType.SHAILAH,
                Instant.parse("2026-12-06T18:00:00Z"),
                brooklyn,
                outcome = ShailahOutcome.NIDDAH,
            )
        assertEquals(ShailahOutcome.NIDDAH, entries.get(s.id)!!.shailahOutcome)
        // Other types take neither a kind nor an answer.
        val e =
            entries.add(
                EntryType.SIGHTING,
                s.at,
                brooklyn,
                kind = ShailahKind.SPOTTING,
                outcome = ShailahOutcome.NIDDAH,
            )
        assertTrue(e.payload.isEmpty())
    }

    @Test
    fun notesCanBeCleared() {
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-12-06T18:00:00Z"), brooklyn, note = "x")
        assertNull(entries.edit(e.id, note = " ").note)
    }

    @Test
    fun theEngineSeesTheStoredHistory() {
        entries.add(EntryType.SIGHTING, Instant.parse("2026-11-01T16:00:00Z"), brooklyn)
        entries.add(EntryType.HEFSEK, Instant.parse("2026-11-05T20:00:00Z"), brooklyn)
        val stray = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-07T16:00:00Z"), brooklyn)
        entries.delete(stray.id)
        val settings = store.settings.halachic()
        val now = Instant.parse("2026-11-08T12:00:00Z")
        val fromStore = Engine.status(entries.forEngine(), settings, brooklyn, now, left = emptyList())
        val direct =
            Engine.status(
                entries.active().map { it.toEngineEntry() },
                Presets.of(PresetId.CHASSIDISH),
                brooklyn,
                now,
                left = emptyList(),
            )
        assertEquals(direct, fromStore)
        assertNotEquals(Engine.status(emptyList(), settings, brooklyn, now, left = emptyList()), fromStore)
    }

    @Test
    fun aSightingCanBeMarkedAsNotCountingForVestosOrKavua() {
        val e = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-30T15:00:00Z"), brooklyn)
        assertTrue(e.toEngineEntry().countsForVestos && e.toEngineEntry().countsForKavua)
        entries.edit(e.id, countsForVestos = false, countsForKavua = true)
        val off = entries.forEngine().single()
        assertEquals(false, off.countsForVestos)
        assertEquals(true, off.countsForKavua)
        entries.edit(e.id, countsForVestos = true, countsForKavua = true)
        assertTrue(entries.get(e.id)!!.payload.isEmpty(), "only \"does not count\" is stored")
    }

    @Test
    fun theKeptListFollowsEveryWriteAndNothingThatFailed() {
        val first = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-30T15:00:00Z"), brooklyn)
        val kept = entries.active()
        assertTrue(kept === entries.active(), "read once until something is written")
        assertEquals(listOf(first.id), entries.forEngine().map { it.id })

        val second = entries.add(EntryType.HEFSEK, Instant.parse("2026-12-04T20:00:00Z"), brooklyn)
        assertEquals(listOf(first.id, second.id), entries.active().map { it.id })
        assertEquals(listOf(first.id, second.id), entries.forEngine().map { it.id })

        entries.delete(first.id)
        assertEquals(listOf(second.id), entries.active().map { it.id })

        // A write that fails rolls back, and the list read afterwards matches the database.
        assertFailsWith<IllegalArgumentException> {
            entries.add(EntryType.MIKVAH, Instant.parse("2026-12-10T23:00:00Z"), brooklyn, id = second.id)
        }
        assertEquals(listOf(second.id), entries.active().map { it.id })
    }

    @Test
    fun writesSavedTogetherAreUndoneTogether() {
        val first = entries.add(EntryType.SIGHTING, Instant.parse("2026-11-30T15:00:00Z"), brooklyn)
        val logged = store.changeLog.all()
        assertFailsWith<IllegalArgumentException> {
            store.transaction {
                entries.edit(first.id, note = "Synthetic")
                entries.add(EntryType.MIKVAH, Instant.parse("2026-12-10T23:00:00Z"), brooklyn, id = first.id)
            }
        }
        assertEquals(listOf(first), entries.active())
        assertEquals(logged, store.changeLog.all())
    }
}
