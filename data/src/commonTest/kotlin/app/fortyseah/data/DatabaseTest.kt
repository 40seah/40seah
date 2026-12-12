package app.fortyseah.data

import kotlin.test.Test
import kotlin.test.assertEquals

class DatabaseTest {
    @Test
    fun schemaStartsAtVersionOne() {
        assertEquals(1, Database.SCHEMA_VERSION)
    }
}
