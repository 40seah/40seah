package app.fortyseah.ui

import java.io.File

/** What occurs more than once. */
internal fun <T> Iterable<T>.repeated(): Set<T> = groupingBy { it }.eachCount().filterValues { it > 1 }.keys

/** Reading the project's own Kotlin sources, for the tests that check how the code is written. */
internal object SourceScan {
    /** The project's root, from a module's tests. */
    val root: File =
        File("..").canonicalFile.also {
            check(File(it, "settings.gradle.kts").isFile) { "run from a module: $it" }
        }

    /** [file]'s path under [from], with forward slashes on every system. */
    fun path(
        file: File,
        from: File = root,
    ): String = file.relativeTo(from).invariantSeparatorsPath

    /** The modules that hold screens, shared pieces and on-screen text: each one with a composeResources folder. */
    val screenModules: List<File> =
        root.listFiles { f -> File(f, "src/commonMain/composeResources").isDirectory }!!.sortedBy { it.name }

    /** Each of those modules' package folder; a file's path under it (`parts/Lists.kt`) is the same in every one. */
    val screenFolders: List<File> = screenModules.map { File(it, "src/commonMain/kotlin/app/fortyseah/ui") }

    /** String literals (raw ones first), then comments; one pass, so a "//" inside a string is no comment. */
    private val stringOrComment =
        Regex(""""{3}[\s\S]*?"{3}|"(\\.|[^"\\\n])*"|//[^\n]*|/\*[\s\S]*?\*/""")

    /** A comment's first line and how many lines of text it has. */
    data class Comment(
        val line: Int,
        val lines: Int,
    )

    /** Every comment in [text]; a run of `//` lines on their own counts as one. */
    fun comments(text: String): List<Comment> {
        val found = mutableListOf<Comment>()
        var lastLine = -1
        for (m in stringOrComment.findAll(text)) {
            if (m.value.startsWith("\"")) continue
            val line = text.take(m.range.first).count { it == '\n' } + 1
            val ownLine = text.substring(text.lastIndexOf('\n', m.range.first) + 1, m.range.first).isBlank()
            val lines = m.value.lines().count { it.trim().trim('/', '*').isNotBlank() }
            if (m.value.startsWith("//") && ownLine && lastLine == line - 1 && found.isNotEmpty()) {
                found[found.lastIndex] = found.last().let { it.copy(lines = it.lines + 1) }
            } else {
                found += Comment(line, lines)
            }
            lastLine = if (m.value.startsWith("//") && ownLine) line else -1
        }
        return found
    }

    /** Every Kotlin file under [root], leaving out build output. */
    fun kotlinFiles(root: File): Sequence<File> =
        root
            .walkTopDown()
            .onEnter { it == root || (it.name != "build" && !it.name.startsWith(".")) }
            .filter { it.isFile && (it.extension == "kt" || it.extension == "kts") }

    /**
     * [text] with comments blanked, and string literals too when [strings] is true; line breaks stay, so line
     * numbers do not move.
     */
    fun code(
        text: String,
        strings: Boolean,
    ): String =
        stringOrComment.replace(text) { m ->
            val isString = m.value.startsWith("\"")
            if (isString && !strings) m.value else "\n".repeat(m.value.count { it == '\n' })
        }
}
