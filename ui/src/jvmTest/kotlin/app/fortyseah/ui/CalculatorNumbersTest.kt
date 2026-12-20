package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The calculator writes no number of its own: a halachic one comes from `FixedRules` or its option, and its companion
 * names the rest (ADRs 0075 and 0078). 0 and 1 stay, as the first, a step, or the next or previous one.
 */
class CalculatorNumbersTest {
    private val path = "engine/src/commonMain/kotlin/app/fortyseah/engine/rules/TimelineCalculator.kt"

    /** A number literal, also the end of a range such as `1..30`, but not a digit inside a name. */
    private val number = Regex("""(?<![\w.])\d\w*(?:\.\d\w*)?""")

    @Test
    fun theCalculatorWritesNoNumberOutsideItsCompanion() {
        val lines = SourceScan.code(SourceScan.file(path).readText(), strings = true).lines()
        val companion = lines.indexOfFirst { it.trim() == "private companion object {" }
        check(companion >= 0) { "$path has no companion object" }
        // Its end is where its braces close; comments and strings are blanked, so every brace is code.
        val depth =
            lines.drop(companion).runningFold(0) { d, line ->
                d + line.count { it == '{' } -
                    line.count { it == '}' }
            }
        val companionEnd = companion + depth.drop(1).indexOfFirst { it == 0 }
        val outside =
            lines.mapIndexed { i, line ->
                if (i in
                    companion..companionEnd
                ) {
                    ""
                } else {
                    line.replace("..", " .. ")
                }
            }
        val found =
            SourceScan.lineHits(path, outside) { line ->
                number
                    .findAll(line)
                    .map { it.value }
                    .filterNot { it == "0" || it == "1" }
                    .toList()
            }
        assertEquals(emptyList(), found, "Name these in FixedRules, on their option, or in the companion (ADR 0078)")
    }
}
