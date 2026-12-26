package app.fortyseah.data

import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertNull

/** An iPhone's database in memory, which the tour's made-up calendar is kept in. */
class MemoryDriverTest {
    @Test
    fun twoDatabasesInMemoryShareNothing() {
        val (first, second) = List(2) { LocalStore(openMemoryDriver()) }
        first.settings.put("a.key", JsonPrimitive(true))
        assertNull(second.settings["a.key"])
    }
}
