package app.fortyseah.ui.checks

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * ktlint no longer checks unused imports. Operators are used without their names, and delegates count only in a
 * file that uses `by`.
 */
class UnusedImportsTest {
    private val root = SourceScan.root

    private val operators =
        setOf(
            "plus",
            "minus",
            "times",
            "div",
            "rem",
            "rangeTo",
            "rangeUntil",
            "contains",
            "compareTo",
            "invoke",
            "iterator",
            "next",
            "hasNext",
            "get",
            "set",
            "inc",
            "dec",
            "not",
            "unaryMinus",
            "unaryPlus",
            "plusAssign",
            "minusAssign",
        ) + (1..9).map { "component$it" }

    /** Used by `by`: a file that delegates nothing uses none of them. */
    private val delegates = setOf("getValue", "setValue", "provideDelegate")

    private val import = Regex("""^import ([\w.`]+)(?: as (\w+))?\s*$""", RegexOption.MULTILINE)

    private val template = Regex("""\$\{(?:[^{}]|\{[^{}]*})*}|\$\w+""")

    @Test
    fun everyImportIsUsed() {
        val unused =
            SourceScan
                .kotlinFiles(root)
                .flatMap { file ->
                    val text = file.readText()
                    // What is in a file's own package needs no import.
                    val home = SourceScan.packageOf(text)
                    // Only code counts as a use, not a comment, nor a string but for what its templates name.
                    val body = import.replace(text, "")
                    val templates = template.findAll(SourceScan.code(body, strings = false)).map { it.value }
                    val code = SourceScan.code(body, strings = true) + templates.joinToString("\n", "\n")
                    import.findAll(text).mapNotNull { m ->
                        val name = (m.groupValues[2].ifEmpty { m.groupValues[1].substringAfterLast('.') }).trim('`')
                        val own = m.groupValues[2].isEmpty() && m.groupValues[1].substringBeforeLast('.') == home
                        val used =
                            !own &&
                                when (name) {
                                    "*", in operators -> true
                                    in delegates -> Regex("""\bby\b""") in code
                                    else -> Regex("""\b${Regex.escape(name)}\b""") in code
                                }
                        if (used) null else "${SourceScan.path(file)}: $name"
                    }
                }.toList()
        assertTrue(unused.isEmpty(), "Remove the unused imports:\n" + unused.joinToString("\n"))
    }
}
