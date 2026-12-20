package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `TimelineCalculator.kt`, `Place.kt` and the zmanim time folder write no number but 0 and 1 outside a named constant
 * (ADR 0080); that the engine's halachic ones are in `FixedRules` or on their option is for reviewers.
 */
class NamedNumbersTest {
    private val calculator =
        SourceScan.file(
            "engine/src/commonMain/kotlin/app/fortyseah/engine/rules/TimelineCalculator.kt",
        )

    private val timeFolder = SourceScan.file("zmanim/src/commonMain/kotlin/app/fortyseah/engine/time")

    /** The zmanim files, whose constants may be at the top level as well as in a companion object. */
    private val zmanimFiles =
        listOf(SourceScan.file("zmanim/src/commonMain/kotlin/app/fortyseah/engine/place/Place.kt")) +
            SourceScan.kotlinFiles(timeFolder)

    /** A number literal; a decimal one whole (`.5` too), the end of a range such as `1..30` too. */
    private val number = Regex("""(?<![\w.])\.\d\w*|(?<!\w)\d\w*(?:\.\d\w*)?""")

    /** A named constant, such as `const val MAX_MOVE_DAYS = 7`. */
    private val constant = Regex("""^\s*((private|internal|const) )*val [A-Z][A-Z0-9_]*(: [^=]+)? =""")

    private val companionStart = Regex("""\bcompanion object\b.*\{$""")

    /** 0 and 1 in any form: `0L`, `1u` and `1f` are still 0 and 1. */
    private fun isZeroOrOne(literal: String): Boolean =
        literal.trimEnd('L', 'l', 'U', 'u', 'F', 'f') in setOf("0", "1", "0.0", "1.0")

    @Test
    fun theCalculationCodeWritesNoNumberOutsideANamedConstant() {
        check(timeFolder.isDirectory) { "$timeFolder is gone: point the guard at where it went" }
        val found = unnamed(calculator, topLevel = false) + zmanimFiles.flatMap { unnamed(it, topLevel = true) }
        assertEquals(
            emptyList(),
            found,
            "Name these: in the calculator's companion, FixedRules or their option; or as constants (ADR 0080)",
        )
    }

    /** The numbers in [file] outside a named constant in a companion object, or at the top level if [topLevel]. */
    private fun unnamed(
        file: File,
        topLevel: Boolean,
    ): List<String> {
        val lines = SourceScan.code(file.readText(), strings = true).lines()
        val inCompanion = companionLines(lines)
        val outside =
            lines.mapIndexed { i, line ->
                val atTop = topLevel && line.firstOrNull()?.isWhitespace() == false
                if (constant.containsMatchIn(line) && (atTop || i in inCompanion)) "" else line
            }
        return SourceScan.lineHits(SourceScan.path(file), outside) { line ->
            number
                .findAll(line)
                .map { it.value }
                .filterNot(::isZeroOrOne)
                .toList()
        }
    }

    /** The lines of every companion object, to where its braces close; comments and literals are already blanked. */
    private fun companionLines(lines: List<String>): Set<Int> =
        lines.indices
            .filter { companionStart.containsMatchIn(lines[it].trimEnd()) }
            .flatMap { start -> start..start + closingOffset(lines.drop(start)) }
            .toSet()

    /** How many lines after the first of [lines] its braces close. */
    private fun closingOffset(lines: List<String>): Int {
        val depth = lines.runningFold(0) { d, line -> d + line.count { it == '{' } - line.count { it == '}' } }
        return depth.drop(1).indexOfFirst { it == 0 }
    }
}
