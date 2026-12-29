package app.fortyseah.testing

import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.store.recordJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.time.Clock

/** 40seah's store on an in-memory database of its own, with the current schema. */
fun freshStore(clock: Clock = TestClock()): LocalStore = LocalStore(freshDriver(), clock)

/** Restores here the backup file [from] writes. */
fun LocalStore.restoreFrom(from: LocalStore) = RecordsFile.apply(this, RecordsFile.write(from))

/** Puts [note] on the answer of the shailah [id], beside the shailah's own note, as one was saved before ADR 0069. */
fun LocalStore.noteOnAnswer(
    id: String,
    note: String,
) = transaction {
    val row = db.entriesQueries.byId(id).executeAsOne()
    val extras = recordJson.parseToJsonElement(row.payload).jsonObject + ("answer-note" to JsonPrimitive(note))
    db.entriesQueries.upsert(row.copy(payload = JsonObject(extras).toString()))
}
