package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertEquals

/** Synthetic changelogs in the real files' shape, not the app's real notes. */
class WhatsNewTest {
    private val english =
        """
        # Changelog

        A header line that is no item.

        ## 0.3.0

        - Three a
        - Three b

        ## 0.2.0

        ### Added

        - Two a

        ## 0.1.0

        Initial release.
        """.trimIndent()

    private fun versions(notes: List<ReleaseNotes>) = notes.map { it.version }

    @Test
    fun aChangelogIsItsSectionsNewestFirstWithOnlyTheirItems() {
        assertEquals(
            listOf(
                ReleaseNotes("0.3.0", listOf("Three a", "Three b")),
                ReleaseNotes("0.2.0", listOf("Two a")),
                ReleaseNotes("0.1.0", emptyList()),
            ),
            releases(english),
        )
    }

    @Test
    fun withNoVersionSeenOnlyTheRunningOneShows() {
        assertEquals(listOf("0.3.0"), versions(WhatsNew("0.3.0").notes(english)))
    }

    @Test
    fun skippedVersionsShowNewestFirstDownToTheOneSeen() {
        assertEquals(listOf("0.3.0", "0.2.0"), versions(WhatsNew("0.3.0", "0.1.0").notes(english)))
        assertEquals(listOf("0.3.0"), versions(WhatsNew("0.3.0", "0.2.0").notes(english)))
    }

    @Test
    fun aSeenVersionNotInTheFileOrNewerShowsOnlyTheRunningOne() {
        assertEquals(listOf("0.2.0"), versions(WhatsNew("0.2.0", "0.0.9").notes(english)))
        assertEquals(listOf("0.2.0"), versions(WhatsNew("0.2.0", "0.3.0").notes(english)))
    }

    @Test
    fun aRunningVersionWithNoSectionOrNoItemsShowsNothing() {
        assertEquals(emptyList(), WhatsNew("0.4.0", "0.3.0").notes(english))
        assertEquals(emptyList(), WhatsNew("0.1.0").notes(english))
    }

    @Test
    fun aReleaseIsABetaWhenItsMicroNumberIsNotZero() {
        fun beta(version: String) = ReleaseNotes(version, emptyList()).beta
        assertEquals(listOf(true, true, false, false, false), listOf("0.1.3", "1.0.12", "0.2.0", "1.0", "").map(::beta))
    }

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
