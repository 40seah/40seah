package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Screens use the shared design pieces and never set their own sizes, so they cannot drift apart: distances,
 * corners and sizes come from `theme/Tokens.kt`, lists from `parts/`, text sizes from the theme's typography. A
 * screen that writes a number of dp, sp or em, a divider of its own or a corner of its own fails here (ADR 0023).
 */
class DesignRulesTest {
    private val root = File("src/commonMain/kotlin/app/fortyseah/ui")

    /** The files that define the values: the tokens, the theme's text sizes and the icons' grid. */
    private val definitions = setOf("theme/Tokens.kt", "theme/Theme.kt", "theme/LineIcon.kt")

    /** Drawings, whose numbers are their geometry, not the layout's. */
    private val drawings =
        setOf(
            "extras/Celebration.kt", // the confetti
            "extras/MikvahPool.kt", // the pool
            "today/RoundButton.kt", // the button and its ring
        )

    /**
     * Screens not moved onto the shared pieces yet, with how many lines still set their own values. A file may not
     * gain any, and a file that loses some must have its count lowered here, so the list only shrinks.
     */
    private val notYet =
        mapOf(
            "App.kt" to 2,
            "calendar/CalendarScreen.kt" to 34,
            "calendar/DayCard.kt" to 11,
            "entry/Countdown.kt" to 4,
            "entry/EntryScreen.kt" to 21,
            "entry/ShailahScreen.kt" to 24,
            "entry/Sheet.kt" to 9,
            "place/PlaceSearch.kt" to 4,
            "settings/CardParts.kt" to 21,
            "settings/ExportCard.kt" to 3,
            "settings/LockAndBackup.kt" to 1,
            "settings/NotificationCards.kt" to 5,
            "settings/PastPeriodsCard.kt" to 6,
            "settings/Pickers.kt" to 1,
            "settings/RecentlyDeleted.kt" to 2,
            "today/TodayScreen.kt" to 21,
            "zmanim/ZmanimScreen.kt" to 9,
        )

    private val ownValue =
        Regex(
            listOf(
                """\b\d+(\.\d+)?[fF]?\s*\)?\s*\.\s*(dp|sp|em)\b""", // 16.dp, 1.5f.sp, (8).dp
                """\b(Dp|TextUnit)\(\s*\d""",
                """\b(Horizontal|Vertical)?Divider\(""",
                """\b(RoundedCorner|CutCorner)Shape\(\s*(\d|percent)""",
            ).joinToString("|"),
        )

    /** Comments and string literals, which may mention sizes freely. */
    private val noise = Regex("""//[^\n]*|/\*[\s\S]*?\*/|"(\\.|[^"\\\n])*"""")

    /** Each checked file with how many of its lines set their own values. */
    private fun counts(): Map<String, Int> =
        root
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .associate { file ->
                val code = noise.replace(file.readText()) { m -> "\n".repeat(m.value.count { it == '\n' }) }
                file.relativeTo(root).invariantSeparatorsPath to code.lines().count { ownValue.containsMatchIn(it) }
            }.filterKeys { it !in definitions && it !in drawings }

    @Test
    fun screensUseTheSharedValues() {
        assertTrue(root.isDirectory, "run from the ui module: ${root.absolutePath}")
        val wrong =
            counts()
                .filter { (path, count) -> count != (notYet[path] ?: 0) }
                .map { (path, count) -> "$path: $count lines set their own values, ${notYet[path] ?: 0} allowed" }
        assertTrue(
            wrong.isEmpty(),
            "Use Space, Corner and Sizes from theme/Tokens.kt and the pieces in parts/ instead of your own numbers " +
                "or dividers (CONTRIBUTING.md, \"One design\"). Where a count went down, lower it in " +
                "DesignRulesTest:\n" +
                wrong.joinToString("\n"),
        )
    }

    /** Adding a file to the exemptions is a change to this number, which a reviewer sees. */
    @Test
    fun theExemptionsAreFew() {
        assertEquals(3, drawings.size)
        assertTrue(notYet.keys.all { File(root, it).isFile }, "a listed file is gone: take it off the list")
    }
}
