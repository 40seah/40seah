package app.fortyseah.ui.checks

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The engine's timeline, calculator and facts, `Place.kt` and the zmanim time code write no number but 0 and 1 outside
 * a named constant (ADRs 0080, 0081, 0116), not even on an option's entry; which constants are halachic is for reviewers.
 */
class NamedNumbersTest {
    private val engine = "engine/src/commonMain/kotlin/app/fortyseah/engine"
    private val zmanimFolder = SourceScan.file("zmanim/src/commonMain/kotlin/app/fortyseah/zmanim")
    private val factsFolder = SourceScan.file("$engine/facts")

    /** Their constants are in a companion only, never at the top level. */
    private val calculatorFolder = SourceScan.file("$engine/calculator")

    /** These may have constants in a named object or at the top level too. */
    private val others =
        listOf("$engine/rules/Timeline.kt", "places/src/commonMain/kotlin/app/fortyseah/places/Place.kt")
            .map(SourceScan::file) + SourceScan.kotlinFiles(factsFolder) + SourceScan.kotlinFiles(zmanimFolder)

    /** A number literal; a decimal one whole (`.5` too), the end of a range such as `1..30` too. */
    private val number = Regex("""(?<![\w.])\.\d\w*|(?<!\w)\d\w*(?:\.\d\w*)?""")

    /** A named constant, such as `const val MAX_MOVE_DAYS = 7`. */
    private val constant = Regex("""^\s*((private|internal|const) )*val [A-Z][A-Z0-9_]*(: [^=]+)? =""")

    /** A companion or named object's first line, its kind in group 1; an anonymous `object :` holds no constants. */
    private val objectStart = Regex("""\b(companion object|object \w+)\b.*\{$""")

    /** 0 and 1 in any form: `0L`, `1u` and `1f` are still 0 and 1. */
    private fun isZeroOrOne(literal: String): Boolean =
        literal.trimEnd('L', 'l', 'U', 'u', 'F', 'f') in setOf("0", "1", "0.0", "1.0")

    @Test
    fun theCalculationCodeWritesNoNumberOutsideANamedConstant() {
        listOf(
            zmanimFolder,
            factsFolder,
            calculatorFolder,
        ).forEach { check(it.isDirectory) { "$it is gone: point the guard at where it went" } }
        val calculator = SourceScan.kotlinFiles(calculatorFolder).toList().flatMap { unnamed(it, strict = true) }
        val found = calculator + others.flatMap { unnamed(it, strict = false) }
        assertEquals(
            emptyList(),
            found,
            "Name these as constants: the calculator's in a companion, the others' also in a named object or at " +
                "the top level; the engine's halachic ones in FixedRules or on their option (ADRs 0075, 0080, 0081, 0116)",
        )
    }

    /** [file]'s numbers outside a named constant: in a companion if [strict], else also a named object or the top. */
    private fun unnamed(
        file: File,
        strict: Boolean,
    ): List<String> {
        val lines = SourceScan.code(file.readText(), strings = true).lines()
        val inObject = objectLines(lines, companionsOnly = strict)
        val outside =
            lines.mapIndexed { i, line ->
                val atTop = !strict && line.firstOrNull()?.isWhitespace() == false
                if (constant.containsMatchIn(line) && (atTop || i in inObject)) "" else line
            }
        return SourceScan.lineHits(SourceScan.path(file), outside) { line ->
            number
                .findAll(line)
                .map { it.value }
                .filterNot(::isZeroOrOne)
                .toList()
        }
    }

    /** The lines of every companion (and named object, unless [companionsOnly]) to where its braces close. */
    private fun objectLines(
        lines: List<String>,
        companionsOnly: Boolean,
    ): Set<Int> =
        lines.indices
            .filter { i ->
                val kind = objectStart.find(lines[i].trimEnd())?.groupValues?.get(1)
                kind != null && (!companionsOnly || kind.startsWith("companion"))
            }.flatMap { start -> start..start + closingOffset(lines.drop(start)) }
            .toSet()

    /** How many lines after the first of [lines] its braces close. */
    private fun closingOffset(lines: List<String>): Int {
        val depth = lines.runningFold(0) { d, line -> d + line.count { it == '{' } - line.count { it == '}' } }
        return depth.drop(1).indexOfFirst { it == 0 }
    }
}
