package app.fortyseah.ui.checks

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Screens never write a number of dp, sp or em, a divider or a corner of their own; those come from the shared
 * pieces (ADR 0023). Nor do they build a tap, control, sheet, bar or motion of their own (ADR 0036).
 */
class DesignRulesTest {
    /** The files that define the values: the tokens, the theme's text sizes and the icons' grid. */
    private val definitions = setOf("theme/Tokens.kt", "theme/Theme.kt", "theme/LineIcon.kt")

    /** Drawings, whose numbers are their geometry, not the layout's. */
    private val drawings =
        setOf(
            "extras/Celebration.kt", // the confetti
            "extras/MikvahPool.kt", // the pool
            "parts/RoundButton.kt", // the button and its ring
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

    /** What only the pieces in parts/ and theme/ import: taps, Material's controls, dialogs, sheets, bars, shadows. */
    private val ownPiece =
        Regex(
            listOf(
                """^import androidx\.compose\.material3\.(?!(MaterialTheme|Text)$)\w+$""",
                """^import androidx\.compose\.foundation\.(clickable|combinedClickable|selection\.\w+)$""",
                """^import androidx\.compose\.foundation\.gestures\.detectTapGestures$""",
                """^import androidx\.compose\.ui\.input\.pointer\.pointerInput$""",
                """^import androidx\.compose\.ui\.draw\.(shadow|dropShadow|innerShadow)$""",
            ).joinToString("|"),
        )

    /** Timings of their own; screens take theirs from the theme, and drawings keep their own. */
    private val ownMotion = Regex("""^import androidx\.compose\.animation\.core\.(tween|spring|keyframes)$""")

    /** Each file under [roots] outside [skip], with how many lines match [rule]; comments and strings left out. */
    private fun hits(
        rule: Regex,
        roots: List<File> = SourceScan.screenFolders,
        skip: (String) -> Boolean,
    ): List<String> =
        roots.flatMap { root ->
            assertTrue(root.isDirectory, "a checked folder is gone: ${root.absolutePath}")
            SourceScan
                .kotlinFiles(root)
                .map { SourceScan.path(it, root) to it }
                .filterNot { (path, _) -> skip(path) }
                .mapNotNull { (path, file) ->
                    val count =
                        SourceScan.code(file.readText(), strings = true).lines().count { rule.containsMatchIn(it) }
                    "$path: $count lines".takeIf { count > 0 }
                }
        }

    private fun shared(path: String) = path.startsWith("parts/") || path.startsWith("theme/")

    @Test
    fun screensUseTheSharedValues() {
        val wrong = hits(ownValue) { it in definitions || it in drawings }
        assertTrue(
            wrong.isEmpty(),
            "Use Space, Corner and Sizes from theme/Tokens.kt and the pieces in parts/ instead of your own numbers " +
                "or dividers (CONTRIBUTING.md, \"One design\"):\n" +
                wrong.joinToString("\n"),
        )
    }

    @Test
    fun screensUseTheSharedPieces() {
        val wrong = hits(ownPiece, skip = ::shared) + hits(ownMotion) { shared(it) || it in drawings }
        assertTrue(
            wrong.isEmpty(),
            "Use press, the buttons, rows, sheets and bars in parts/ and the theme's motion instead of building " +
                "your own (docs/HELPERS.md, ADR 0036):\n" +
                wrong.joinToString("\n"),
        )
    }

    /** Every module and app, platform source sets too; only tests set the direction, to draw each language. */
    @Test
    fun screensLeaveTheLayoutDirectionToThePlatform() {
        // Tests draw right to left on purpose, and so does :screenkit, the drawing support they share.
        val tests = Regex("""(^|/)src/\w*[Tt]est/|^screenkit/""")
        val override = Regex("""\bLocalLayoutDirection\s+provides""")
        val wrong = hits(override, listOf(SourceScan.root)) { tests.containsMatchIn(it) }
        assertTrue(
            wrong.isEmpty(),
            "The platform sets right to left from the app's language; no app code may override it " +
                "(ADR 0014):\n" +
                wrong.joinToString("\n"),
        )
    }

    /** A scene holds megabytes outside the Java heap until its pixels are closed, as :screenkit's helpers do. */
    @Test
    fun onlyScreenkitOpensAScene() {
        val opened = Regex("""\b(ImageComposeScene|renderComposeScene)\s*\(""")
        val wrong = hits(opened, listOf(SourceScan.root)) { it.startsWith("screenkit/") }
        assertTrue(
            wrong.isEmpty(),
            "Draw with ScreenshotTests, whileInWindow or whileComposed from :screenkit, which free what they draw " +
                "(docs/rules/tests.md):\n" +
                wrong.joinToString("\n"),
        )
    }

    /** Adding a file to the exemptions is a change to this number, which a reviewer sees. */
    @Test
    fun theExemptionsAreFew() {
        assertEquals(3, drawings.size)
        assertTrue(
            drawings.all { path -> SourceScan.screenFolders.any { File(it, path).isFile } },
            "a listed file is gone: take it off the list",
        )
    }
}
