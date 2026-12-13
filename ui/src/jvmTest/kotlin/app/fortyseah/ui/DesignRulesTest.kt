package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Screens use the shared design pieces and never set their own sizes, so they cannot drift apart: distances,
 * corners and sizes come from `theme/Tokens.kt`, lists from `parts/`, text sizes from the theme's typography. A
 * screen that writes a number of dp or sp, a divider of its own or a corner of its own fails here.
 */
class DesignRulesTest {
    private val root = File("src/commonMain/kotlin/app/fortyseah/ui")

    /** Where the values and shared pieces themselves are defined. */
    private val shared = listOf("theme/", "parts/")

    /** Drawings, whose numbers are their geometry, not the layout's. */
    private val drawings =
        setOf(
            "extras/Celebration.kt", // the confetti
            "extras/MikvahPool.kt", // the pool
            "today/RoundButton.kt", // the button and its ring
        )

    /** Screens not moved onto the shared pieces yet. Remove each as it moves; the list only shrinks. */
    private val notYet =
        setOf(
            "App.kt",
            "calendar/CalendarScreen.kt",
            "calendar/DayCard.kt",
            "entry/Countdown.kt",
            "entry/EntryScreen.kt",
            "entry/ShailahScreen.kt",
            "entry/Sheet.kt",
            "place/PlaceSearch.kt",
            "settings/CardParts.kt",
            "settings/ExportCard.kt",
            "settings/LockAndBackup.kt",
            "settings/NotificationCards.kt",
            "settings/PastPeriodsCard.kt",
            "settings/Pickers.kt",
            "settings/RecentlyDeleted.kt",
            "settings/SettingsScreen.kt",
            "today/TodayScreen.kt",
            "zmanim/ZmanimScreen.kt",
        )

    private val ownValue = Regex("""\b\d+(\.\d+)?\.(dp|sp)\b|HorizontalDivider\(|RoundedCornerShape\(\s*\d""")

    private fun sources(): Map<String, String> =
        root
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

    @Test
    fun screensUseTheSharedValues() {
        assertTrue(root.isDirectory, "run from the ui module: ${root.absolutePath}")
        val offenders =
            sources()
                .filterKeys { path -> shared.none { path.startsWith(it) } && path !in drawings && path !in notYet }
                .mapNotNull { (path, text) ->
                    val lines = text.lines().withIndex().filter { ownValue.containsMatchIn(it.value) }
                    if (lines.isEmpty()) null else "$path:" + lines.joinToString { "${it.index + 1}" }
                }
        if (offenders.isNotEmpty()) {
            fail(
                "Use Space, Corner and Sizes from theme/Tokens.kt and the pieces in parts/ instead of your own " +
                    "numbers or dividers (CONTRIBUTING.md, \"One design\"):\n" + offenders.joinToString("\n"),
            )
        }
    }

    @Test
    fun theNotYetListOnlyShrinks() {
        val text = sources()
        val done = notYet.filter { path -> text[path]?.let { !ownValue.containsMatchIn(it) } ?: true }
        assertTrue(done.isEmpty(), "Already on the shared pieces, take them off the list in DesignRulesTest: $done")
    }
}
