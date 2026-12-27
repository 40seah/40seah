package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the phone says of the app. */
class PhoneAppTest {
    @Test
    fun theReleaseLeavesOutTheBuildCiAddsToATestBuild() {
        fun named(version: String) =
            object : PhoneApp {
                override val appVersion = version
            }.release
        assertEquals("0.1.2", named("0.1.2+pr71.57"))
        assertEquals("0.1.2", named("0.1.2"))
        assertEquals("", named(""))
    }
}
