package app.fortyseah.ui.checks

import java.io.File

internal fun <T> Iterable<T>.repeated(): Set<T> = groupingBy { it }.eachCount().filterValues { it > 1 }.keys

/** Reading the project's own files, for the tests that check how the code is written and what the apps declare. */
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

    /** The modules that hold screens, shared pieces and on-screen text, found by their composeResources folder. */
    val screenModules: List<File> =
        root.listFiles { f -> File(f, "src/commonMain/composeResources").isDirectory }!!.sortedBy { it.name }

    /** Each Android app's manifest, beside its folder of resources, `res`. */
    val androidManifests: List<File> =
        root
            .listFiles()!!
            .map { File(it, "src/main/AndroidManifest.xml") }
            .filter { it.isFile }
            .sorted()

    /** Each of those modules' folder for its own package, as its build file names it. */
    val screenFolders: List<File> =
        screenModules.map { module ->
            val name = firstGroup(Regex("""(?m)^\s*namespace = "(.+)"$"""), "${module.name}/build.gradle.kts")
            File(module, "src/commonMain/kotlin/${name.replace('.', '/')}")
        }

    /** String literals (raw ones first), char literals, then comments; one pass, so a "//" in one is no comment. */
    private val stringOrComment =
        Regex(""""{3}[\s\S]*?"{3}|"(\\.|[^"\\\n])*"|'(\\(?:u[0-9a-fA-F]{4}|.)|[^'\\\n])'|//[^\n]*|/\*[\s\S]*?\*/""")

    /** Whether a [stringOrComment] match is a string or char literal rather than a comment. */
    private fun isLiteral(match: String): Boolean = match.startsWith("\"") || match.startsWith("'")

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
            if (isLiteral(m.value)) continue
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

    /** [module]'s source sets that ship, such as commonMain, jvmMain and Android's main. */
    fun mainFolders(module: File): List<File> =
        File(module, "src").listFiles { f -> f.name.endsWith("Main") || f.name == "main" }.orEmpty().toList()

    /** The project's file at [path], such as `docs/HELPERS.md`. */
    fun file(path: String): File = File(root, path)

    /** [pattern]'s first group, where it first matches the project's file at [path]; fails naming both if nowhere. */
    fun firstGroup(
        pattern: Regex,
        path: String,
    ): String = checkNotNull(pattern.find(file(path).readText())) { "$path has no $pattern" }.groupValues[1]

    /** The package that [text], a Kotlin file's, declares; null when it declares none, as a build file does. */
    fun packageOf(text: String): String? = packageLine.find(text)?.groupValues?.get(1)

    private val packageLine = Regex("""(?m)^package (\S+)""")

    /** Every file under [root], leaving out build output and hidden folders. */
    fun files(root: File): Sequence<File> =
        root
            .walkTopDown()
            .onEnter { it == root || (it.name != "build" && !it.name.startsWith(".")) }
            .filter { it.isFile }

    /** Every Kotlin file under [root], leaving out build output. */
    fun kotlinFiles(root: File): Sequence<File> = files(root).filter { it.extension == "kt" || it.extension == "kts" }

    /**
     * [text] with comments blanked, and string and char literals too when [strings] is true; line breaks stay, so
     * line numbers do not move.
     */
    fun code(
        text: String,
        strings: Boolean,
    ): String =
        stringOrComment.replace(text) { m ->
            if (isLiteral(m.value) && !strings) m.value else "\n".repeat(m.value.count { it == '\n' })
        }

    /** "[where]:<line>: <hit>" for every hit [find] gives on each of [lines], counting lines from 1. */
    fun lineHits(
        where: String,
        lines: List<String>,
        find: (String) -> List<String>,
    ): List<String> = lines.flatMapIndexed { i, line -> find(line).map { "$where:${i + 1}: $it" } }
}
