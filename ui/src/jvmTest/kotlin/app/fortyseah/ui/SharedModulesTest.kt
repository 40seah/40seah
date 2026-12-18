package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** The modules a zmanim app will share with 40seah stay free of niddah rules and text (ADR 0039). */
class SharedModulesTest {
    private val shared =
        listOf("zmanim", "design", "zmanim-ui", "diagnostics", "screenkit").map {
            File(SourceScan.root, it)
        }

    /** [module]'s source sets that ship, such as commonMain, jvmMain and Android's main. */
    private fun mainFolders(module: File): List<File> =
        File(module, "src").listFiles { f -> f.name.endsWith("Main") || f.name == "main" }.orEmpty().toList()

    /**
     * Words of 40seah's own rules, in English; the other languages hold the same keys (StringsTest). The day's two
     * onahs stay, because the halachic clock in :zmanim gives their bounds.
     */
    private val niddahWords =
        (
            "niddah nidah hefsek mikvah mikva mikveh bedikah bedikos shailah shailos vest vestos veses veset kavua " +
                "sighting stain tevilah"
        ).split(' ').toSet()

    /** The words of a line, names split too: `hefsekDeadline` and `MIKVAH_NIGHT` hold "hefsek" and "mikvah". */
    private val word = Regex("[A-Z]?[a-z]+|[A-Z]+(?![a-z])")

    /** The first of [niddahWords] in [line], plurals in "s" too. */
    private fun niddahWord(line: String): String? =
        word
            .findAll(line)
            .map { it.value.lowercase() }
            .firstOrNull { it in niddahWords || it.removeSuffix("s") in niddahWords }

    @Test
    fun sharedModulesHoldNoNiddahRuleOrText() {
        val found =
            shared.flatMap { module ->
                assertTrue(module.isDirectory, "a shared module is gone: $module")
                // Tests too: a zmanim app carries the shared modules' tests with their code.
                File(module, "src")
                    .walkTopDown()
                    .filter { it.extension == "kt" || it.extension == "xml" }
                    .flatMap { file ->
                        file.readLines().mapIndexedNotNull { i, line ->
                            niddahWord(line)?.let { "${SourceScan.path(file)}:${i + 1}: $it" }
                        }
                    }
            }
        assertTrue(found.isEmpty(), "Keep these in 40seah's own modules (ADR 0039):\n" + found.joinToString("\n"))
    }

    /** Two files of one package and name in two modules would make two classes of one name in the app. */
    @Test
    fun noSourceFileIsInTwoModules() {
        val paths =
            SourceScan.root.listFiles()!!.flatMap { module ->
                mainFolders(module)
                    .flatMap { folder ->
                        val kotlin = File(folder, "kotlin")
                        SourceScan.kotlinFiles(kotlin).map { SourceScan.path(it, kotlin) }.toList()
                    }.distinct()
            }
        val twice = paths.repeated()
        assertTrue(twice.isEmpty(), "Give these files a name of their own in each module: $twice")
    }
}
