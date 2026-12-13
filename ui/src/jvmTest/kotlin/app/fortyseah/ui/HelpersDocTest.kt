package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * docs/HELPERS.md, the list every contributor reads before writing code, stays complete and true. Each heading
 * names a file, and each bullet under it names helpers in backticks before its colon. Under a full heading, every
 * declaration of the file that is not private is named, with the members of its objects; under a _(selected)_
 * heading, every name is still declared in the file. Every file of the shared folders has a full heading.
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
    ) {
        val file get() = File(File("..").canonicalFile, path)
    }

    private val headingLine = Regex("""^### `([^`]+)`( _\(selected\)_)?$""")

    private val headings: List<Heading> by lazy {
        val found = mutableListOf<Triple<String, Boolean, MutableSet<String>>>()
        var open = false
        doc.readLines().forEach { line ->
            val match = headingLine.find(line)
            when {
                match != null -> {
                    found += Triple(match.groupValues[1], match.groupValues[2].isNotEmpty(), mutableSetOf())
                    open = true
                }

                line.startsWith("#") -> {
                    open = false
                }

                open && line.trimStart().startsWith("- ") -> {
                    // `ListRow` or `Modifier.swipeToMove` before the colon; what follows it is the description.
                    val names = line.substringBefore(": ")
                    Regex(
                        """`([\w.]+)`""",
                    ).findAll(names).forEach { found.last().third += it.groupValues[1].split('.') }
                }
            }
        }
        found.map { (path, selected, names) -> Heading(path, selected, names) }
    }

    private fun code(file: File) = SourceScan.code(file.readText(), strings = true)

    /** The names a file declares at its top level, other than private ones, with the members of its objects. */
    private fun shared(file: File): List<String> {
        val code = code(file)
        val topLevel =
            Regex(
                """^(?:@\w+(?:\([^)]*\))?\s+)*(?:(?:internal|public|suspend|inline|operator|infix|const|data|value|""" +
                    """sealed|enum|abstract|open|expect|actual|lateinit|fun(?=\s+interface))\s+)*""" +
                    """(?:fun|val|var|object|class|interface|typealias)\s+(?:<[^>]+>\s+)?(?:[\w.]+(?:<[^>]*>)?\.)?""" +
                    """(\w+)""",
                RegexOption.MULTILINE,
            ).findAll(code).map { it.groupValues[1] }
        val objectMembers =
            Regex("""^(?:internal )?object \w+ \{\n([\s\S]*?)^}""", RegexOption.MULTILINE)
                .findAll(code)
                .flatMap { body ->
                    Regex("""^ {4}(?:const |internal )?(?:val|fun) (\w+)""", RegexOption.MULTILINE)
                        .findAll(body.groupValues[1])
                        .map { it.groupValues[1] }
                }
        return (topLevel + objectMembers).toList()
    }

    /** Every name a file declares, at any depth. */
    private fun declared(file: File): Set<String> =
        Regex("""\b(?:fun|val|var|class|object|interface|typealias)\s+(?:<[^>]+>\s+)?(?:[\w.]+(?:<[^>]*>)?\.)?(\w+)""")
            .findAll(code(file))
            .map { it.groupValues[1] }
            .toSet()

    @Test
    fun everyHeadingIsWellFormedAndNamesAFile() {
        val malformed = doc.readLines().filter { it.startsWith("### ") && !headingLine.matches(it) }
        assertTrue(malformed.isEmpty(), "docs/HELPERS.md: a ### heading is a file path in backticks: $malformed")
        assertTrue(headings.size > 20, "docs/HELPERS.md lists too few files: ${headings.size}")
        val missing = headings.filterNot { it.file.isFile }.map { it.path }
        assertTrue(missing.isEmpty(), "docs/HELPERS.md names files that are gone: $missing")
    }

    @Test
    fun fullHeadingsNameEverySharedDeclaration() {
        val unlisted =
            headings.filterNot { it.selected }.flatMap { h ->
                shared(h.file).filterNot { it in h.names }.map { "${h.path}: $it" }
            }
        assertTrue(
            unlisted.isEmpty(),
            "Name these in docs/HELPERS.md, under their file:\n${unlisted.joinToString("\n")}",
        )
    }

    @Test
    fun selectedHeadingsNameOnlyWhatIsDeclared() {
        val stale =
            headings.filter { it.selected }.flatMap { h ->
                val declared = declared(h.file)
                h.names.filterNot { it in declared }.map { "${h.path}: $it" }
            }
        assertTrue(
            stale.isEmpty(),
            "docs/HELPERS.md names what its file no longer declares:\n${stale.joinToString("\n")}",
        )
    }

    @Test
    fun everySharedFileIsListedInFull() {
        val full = headings.filterNot { it.selected }.map { it.path }.toSet()
        val unlisted =
            sharedFolders
                .flatMap { folder ->
                    File(root, folder).walkTopDown().filter { it.extension == "kt" }.map {
                        it.relativeTo(root).invariantSeparatorsPath
                    }
                }.filterNot { it in full }
        assertTrue(unlisted.isEmpty(), "Give these files a full heading in docs/HELPERS.md: $unlisted")
    }
}
