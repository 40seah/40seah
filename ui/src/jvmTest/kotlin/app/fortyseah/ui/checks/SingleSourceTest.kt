package app.fortyseah.ui.checks

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Only an app's calculator works out a fact (AGENTS.md), only the store and `:data` reach its raw parts (ADR 0107), and
 * only the model's parts what it works by (ADR 0114).
 */
class SingleSourceTest {
    /** The modules that work facts out, as the build lists them for the EngineOnly opt-in. */
    private val calculators =
        SourceScan
            .firstGroup(Regex("""(?m)^fortyseah\.calculators=(.+)$"""), "gradle.properties")
            .split(',')
            .map { it.removePrefix(":") }
            .toSet()

    /** Opting in to the calculators' building blocks, or reading the fields that decide a day, onah or separation. */
    private val deciding =
        Regex(
            listOf(
                "isBeinHashmashos",
                "heldUntil",
                "dayDate",
                "earliestHefsekDate",
                "EngineOnly",
            ).joinToString("|") { "\\b$it" },
        )

    @Test
    fun nothingOutsideTheCalculatorsWorksOutAHalachicFact() {
        val found = outside(calculators, deciding)
        assertTrue(found.isEmpty(), "Ask the app's calculator instead (AGENTS.md):\n" + found.joinToString("\n"))
    }

    /** `:testkit` too, which never ships, to write rows as another version might. */
    @Test
    fun onlyTheStoreAndItsDataReachTheRawStore() {
        val found = outside(setOf("store", "data", "testkit"), Regex("""\bStoreParts\b"""))
        assertTrue(found.isEmpty(), "Save through the settings or the entries (ADR 0107):\n" + found.joinToString("\n"))
    }

    /** A screen calls a part of the model, which alone may opt in to what the model works by (ADR 0114). */
    @Test
    fun onlyTheModelsPartsUseItsWorkings() {
        val model = SourceScan.file("ui/src/commonMain/kotlin/app/fortyseah/ui")
        val found =
            outside(emptySet(), Regex("""\bModelWorkings\b""")) {
                it.parentFile == model && (it.name == "ModelCore.kt" || it.name.endsWith("Model.kt"))
            }
        assertTrue(found.isEmpty(), "Call what a part of the model offers (ADR 0114):\n" + found.joinToString("\n"))
    }

    /**
     * Where the main code and the build file of every module but [allowed] have [pattern], comments left out, but for
     * the files that [may].
     */
    private fun outside(
        allowed: Set<String>,
        pattern: Regex,
        may: (File) -> Boolean = { false },
    ): List<String> =
        SourceScan.root
            .listFiles { f -> f.isDirectory && f.name !in allowed }!!
            .flatMap { module ->
                SourceScan.mainFolders(module).flatMap(SourceScan::kotlinFiles) +
                    listOf(File(module, "build.gradle.kts")).filter(File::exists)
            }.filterNot(may)
            .flatMap { file ->
                // A build file names an opt-in in a string.
                val code = SourceScan.code(file.readText(), strings = file.extension == "kt")
                SourceScan.lineHits(SourceScan.path(file), code.lines()) { line ->
                    listOfNotNull(pattern.find(line)?.value.takeUnless { line.trimStart().startsWith("import ") })
                }
            }
}
