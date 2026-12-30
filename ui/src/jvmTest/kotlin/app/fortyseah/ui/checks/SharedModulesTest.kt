package app.fortyseah.ui.checks

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** The modules the zmanim app is built from stay free of niddah rules and text (ADR 0039). */
class SharedModulesTest {
    private val shared =
        listOf(
            "places",
            "zmanim",
            "store",
            "design",
            "calendar-ui",
            "zmanim-ui",
            "diagnostics",
            "shell",
            "screenkit",
            "testing",
            // The zmanim app's own screens.
            "luach-ui",
        ).map(SourceScan::file)

    /**
     * Words of 40seah's own rules, in English; the other languages hold the same keys (StringsTest). The day's two
     * onahs stay, because the halachic clock in :zmanim gives their bounds.
     */
    private val niddahWords =
        (
            "niddah nidah hefsek mikvah mikva mikveh bedikah bedikos shailah shailos vest vestos veses veset kavua " +
                "sighting stain spotting tevilah"
        ).split(' ').toSet()

    /** The words of a line, names split too: `hefsekDeadline` and `MIKVAH_NIGHT` hold "hefsek" and "mikvah". */
    private val word = Regex("[A-Z]?[a-z]+|[A-Z]+(?![a-z])")

    /** The first of [niddahWords] in [line], plurals in "s" too. */
    private fun niddahWord(line: String): String? =
        word
            .findAll(line)
            .map { it.value.lowercase() }
            .firstOrNull { it in niddahWords || it.removeSuffix("s") in niddahWords }

    /** What of a module has names, comments or text of ours: its code, its text and its tables. */
    private val written = setOf("kt", "xml", "sq", "sqm")

    /** Released before the store was shared, and a released migration never changes (store/AGENTS.md). */
    private val released = SourceScan.file("store/src/commonMain/sqldelight/app/fortyseah/store/db/2.sqm")

    @Test
    fun sharedModulesHoldNoNiddahRuleOrText() {
        val found =
            (shared + SourceScan.file("zmanimApp")).flatMap { module ->
                assertTrue(module.isDirectory, "a shared module is gone: $module")
                // Tests too: a zmanim app carries the shared modules' tests with their code.
                File(module, "src")
                    .walkTopDown()
                    .filter { it.extension in written && it != released }
                    .flatMap { file ->
                        SourceScan.lineHits(SourceScan.path(file), file.readLines()) { listOfNotNull(niddahWord(it)) }
                    }
            }
        assertTrue(found.isEmpty(), "Keep these in 40seah's own modules (ADR 0039):\n" + found.joinToString("\n"))
    }

    /** The one package two modules share, for tests alone. */
    private val fixtures = "app.fortyseah.testing"

    /** The packages of what a module ships, each once. */
    private fun packages(module: File): List<String> =
        SourceScan
            .mainFolders(module)
            .flatMap { SourceScan.kotlinFiles(File(it, "kotlin")) }
            .mapNotNull { SourceScan.packageOf(it.readText()) }
            .distinct()

    @Test
    fun aSharedModulesPackagesBeginWithItsName() {
        val others =
            shared.flatMap { module ->
                val own = "app.fortyseah." + module.name.replace('-', '.')
                packages(module).filterNot { it == own || it.startsWith("$own.") }.map { "${module.name}: $it" }
            }
        assertTrue(others.isEmpty(), "Name these for their module (ADR 0107): $others")
    }

    /**
     * Two files of one package and name in two modules would make two classes of one name in the app. Only `:testkit`,
     * which does not ship, adds to another's package, in files of other names (ADR 0159).
     */
    @Test
    fun noPackageIsInTwoModules() {
        val twice =
            SourceScan.root
                .listFiles()!!
                .flatMap { module -> packages(module).filterNot { module.name == "testkit" && it == fixtures } }
                .repeated()
        assertTrue(twice.isEmpty(), "Give each module packages of its own (ADR 0107): $twice")
        val names =
            listOf("testing", "testkit")
                .flatMap { SourceScan.mainFolders(File(SourceScan.root, it)) }
                .flatMap { SourceScan.kotlinFiles(File(it, "kotlin")) }
                .map { it.name }
        assertTrue(names.repeated().isEmpty(), "Name these files of $fixtures apart: ${names.repeated()}")
    }
}
