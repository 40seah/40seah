package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Screens never write a number of dp, sp or em, a divider or a corner of their own; those come from the shared
 * pieces (ADR 0023). Nor do they build a tap, control, sheet, bar or motion of their own (ADR 0036).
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

    /** Taps, controls, sheets, bars and motion that only the shared pieces in parts/ and theme/ may build. */
    private val ownPiece =
        Regex(
            listOf(
                """\.(clickable|combinedClickable|toggleable|selectable)\(""",
                """\b(IconButton|Switch|RadioButton|Checkbox|AlertDialog|ModalBottomSheet|NavigationBar|Snackbar)\(""",
                """\b(Surface|TextButton|Button|OutlinedButton)\(""",
                """\b(tween|spring|keyframes)\(""",
            ).joinToString("|"),
        )

    /** Each checked file outside [skip] with its lines that match [rule]; comments and strings are left out. */
    private fun hits(
        rule: Regex,
        skip: (String) -> Boolean,
    ): List<String> =
        SourceScan
            .kotlinFiles(root)
            .map { it.relativeTo(root).invariantSeparatorsPath to it }
            .filterNot { (path, _) -> skip(path) || path in drawings }
            .mapNotNull { (path, file) ->
                val count = SourceScan.code(file.readText(), strings = true).lines().count { rule.containsMatchIn(it) }
                "$path: $count lines".takeIf { count > 0 }
            }.toList()

    @Test
    fun screensUseTheSharedValues() {
        assertTrue(root.isDirectory, "run from the ui module: ${root.absolutePath}")
        val wrong = hits(ownValue) { it in definitions }
        assertTrue(
            wrong.isEmpty(),
            "Use Space, Corner and Sizes from theme/Tokens.kt and the pieces in parts/ instead of your own numbers " +
                "or dividers (CONTRIBUTING.md, \"One design\"):\n" +
                wrong.joinToString("\n"),
        )
    }

    @Test
    fun screensUseTheSharedPieces() {
        val wrong = hits(ownPiece) { it.startsWith("parts/") || it.startsWith("theme/") }
        assertTrue(
            wrong.isEmpty(),
            "Use press, the buttons, rows, sheets and bars in parts/ and the theme's motion instead of building " +
                "your own (docs/HELPERS.md, ADR 0036):\n" +
                wrong.joinToString("\n"),
        )
    }

    /** Adding a file to the exemptions is a change to this number, which a reviewer sees. */
    @Test
    fun theExemptionsAreFew() {
        assertEquals(3, drawings.size)
        assertTrue(drawings.all { File(root, it).isFile }, "a listed file is gone: take it off the list")
    }
}
