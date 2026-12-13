package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * docs/HELPERS.md, the list every contributor reads before writing code, stays complete and true. Each heading
 * names a file. Under a full heading, every declaration of the file that is not private is listed; under a
 * _(selected)_ heading, every name listed in backticks is still in the file. Every file of the shared folders has
 * a full heading.
 */
class HelpersDocTest {
    private val root = File("..").canonicalFile
    private val doc = File(root, "docs/HELPERS.md")

    /** The folders whose every file is shared, so every one of them is listed in full. */
    private val sharedFolders =
        listOf("parts", "theme", "text").map { "ui/src/commonMain/kotlin/app/fortyseah/ui/$it" }

    private class Heading(
        val path: String,
        val selected: Boolean,
        val names: Set<String>,
    )

    private val headings: List<Heading> by lazy {
        val heading = Regex("""^### `([^`]+)`( _\(selected\)_)?$""")
        val sections = mutableListOf<Pair<MatchResult, StringBuilder>>()
        doc.readLines().forEach { line ->
            val match = heading.find(line)
            when {
                match != null -> {
                    sections += match to StringBuilder()
                }

                line.startsWith("#") -> {
                    sections.lastOrNull()?.second?.append("\u0000")
                }

                else -> {
                    sections
                        .lastOrNull()
                        ?.second
                        ?.takeUnless { it.contains('\u0000') }
                        ?.appendLine(line)
                }
            }
        }
        sections.map { (match, body) ->
            // Names in backticks, such as `ListRow` or `Modifier.swipeToMove`; other code in backticks is prose.
            val names =
                Regex("""`([\w.]+)`""")
                    .findAll(body)
                    .flatMap { it.groupValues[1].split('.') }
                    .toSet()
            Heading(match.groupValues[1], match.groupValues[2].isNotEmpty(), names)
        }
    }

    /** The names a file declares at its top level, other than private ones. */
    private fun declarations(file: File): List<String> =
        Regex(
            """^(?:(?:internal|public|suspend|inline|operator|infix|const|data|sealed|enum|abstract|open|expect|""" +
                """actual)\s+)*(?:fun|val|var|object|class|interface)\s+(?:<[^>]+>\s+)?(?:[\w.]+(?:<[^>]*>)?\.)?""" +
                """(\w+)""",
            RegexOption.MULTILINE,
        ).findAll(SourceScan.code(file.readText(), strings = true)).map { it.groupValues[1] }.toList()

    @Test
    fun everyHeadingNamesAFile() {
        val missing = headings.map { it.path }.filterNot { File(root, it).isFile }
        assertTrue(missing.isEmpty(), "docs/HELPERS.md names files that are gone: $missing")
    }

    @Test
    fun fullHeadingsListEverySharedDeclaration() {
        val unlisted =
            headings.filterNot { it.selected }.flatMap { h ->
                declarations(File(root, h.path)).filterNot { it in h.names }.map { "${h.path}: $it" }
            }
        assertTrue(
            unlisted.isEmpty(),
            "List these in docs/HELPERS.md, under their file:\n${unlisted.joinToString("\n")}",
        )
    }

    @Test
    fun selectedHeadingsNameOnlyWhatExists() {
        val stale =
            headings.filter { it.selected }.flatMap { h ->
                val words = Regex("""\w+""").findAll(SourceScan.code(File(root, h.path).readText(), strings = true))
                val present = words.map { it.value }.toSet()
                h.names.filterNot { it in present }.map { "${h.path}: $it" }
            }
        assertTrue(stale.isEmpty(), "docs/HELPERS.md names what its file no longer has:\n${stale.joinToString("\n")}")
    }

    @Test
    fun everySharedFileIsListedInFull() {
        val full = headings.filterNot { it.selected }.map { it.path }.toSet()
        val unlisted =
            sharedFolders
                .flatMap { folder ->
                    File(root, folder)
                        .listFiles()
                        .orEmpty()
                        .filter { it.extension == "kt" }
                        .map { "$folder/${it.name}" }
                }.filterNot { it in full }
        assertTrue(unlisted.isEmpty(), "Give these files a full heading in docs/HELPERS.md: $unlisted")
    }
}
