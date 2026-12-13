package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * No source file in the project imports what it does not use: dead imports are boilerplate, and they hide which
 * helpers a file really depends on. ktlint no longer checks this, so this test does. Operators and delegates
 * (`getValue`, `plus` and the like) are used without their names, so they are not checked.
 */
class UnusedImportsTest {
    private val root = File("..").canonicalFile

    private val operators =
        setOf(
            "getValue",
            "setValue",
            "provideDelegate",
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

    private val import = Regex("""^import ([\w.`]+)(?: as (\w+))?\s*$""", RegexOption.MULTILINE)

    @Test
    fun everyImportIsUsed() {
        assertTrue(File(root, "settings.gradle.kts").isFile, "run from a module: ${root.absolutePath}")
        val unused =
            SourceScan
                .kotlinFiles(root)
                .flatMap { file ->
                    val text = file.readText()
                    // Only code counts as a use, not a comment.
                    val code = SourceScan.code(import.replace(text, ""), strings = false)
                    import.findAll(text).mapNotNull { m ->
                        val name = (m.groupValues[2].ifEmpty { m.groupValues[1].substringAfterLast('.') }).trim('`')
                        val used = name == "*" || name in operators || Regex("""\b${Regex.escape(name)}\b""") in code
                        if (used) null else "${file.relativeTo(root).invariantSeparatorsPath}: $name"
                    }
                }.toList()
        assertTrue(unused.isEmpty(), "Remove the unused imports:\n" + unused.joinToString("\n"))
    }
}
