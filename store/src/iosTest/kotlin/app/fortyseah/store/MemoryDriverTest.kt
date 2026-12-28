package app.fortyseah.store

import app.fortyseah.testing.TestSetting
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertNull

/** An iPhone's database in memory, which the tour's made-up calendar is kept in. */
class MemoryDriverTest {
    @Test
    fun twoDatabasesInMemoryShareNothing() {
        val (first, second) = List(2) { StoredSettings(Store(openMemoryDriver())) { emptyMap() } }
        val setting = TestSetting("a.key")
        first.put(setting, JsonPrimitive(true))
        assertNull(second[setting])
    }
}
