package app.fortyseah.engine

import kotlin.test.Test
import kotlin.test.assertTrue

class EngineTest {
    @Test
    fun rulesVersionIsPositive() {
        assertTrue(Engine.RULES_VERSION > 0)
    }
}
