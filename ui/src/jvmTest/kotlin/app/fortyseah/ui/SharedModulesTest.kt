package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** The modules a zmanim app will share with 40seah stay free of niddah rules and text (ADR 0039). */
class SharedModulesTest {
    private val shared = listOf("zmanim", "design", "zmanim-ui").map { File(SourceScan.root, it) }

    /** Every module's source sets that ship, such as commonMain, jvmMain and Android's main. */
    private fun mainFolders(module: File): List<File> =
        File(module, "src").listFiles { f -> f.name.endsWith("Main") || f.name == "main" }.orEmpty().toList()

    /**
     * Words of 40seah's own rules, in English; the other languages hold the same keys (StringsTest). The day's two
     * onahs stay, because the halachic clock in :zmanim gives their bounds.
     */
    private val niddahWord =
        Regex(
            """\b(niddah|nidah|hefsek|mikvah|mikveh|bedikah|bedikos|shailah|shailos|vest|vestos|veses|kavua|""" +
                """sighting|stain|tevilah)\b""",
            RegexOption.IGNORE_CASE,
        )

    @Test
    fun sharedModulesHoldNoNiddahRuleOrText() {
        val found =
            shared.flatMap { module ->
                assertTrue(module.isDirectory, "a shared module is gone: $module")
                mainFolders(module)
                    .flatMap { it.walkTopDown().filter { f -> f.extension == "kt" || f.extension == "xml" } }
                    .flatMap { file ->
                        file.readLines().mapIndexedNotNull { i, line ->
                            niddahWord.find(line)?.let { "${SourceScan.path(file)}:${i + 1}: ${it.value}" }
                        }
                    }
            }
        assertTrue(found.isEmpty(), "Keep these in 40seah's own modules (ADR 0039):\n" + found.joinToString("\n"))
    }

    /** Two files of one package and name in two modules would make two classes of one name in the app. */
    @Test
    fun noSourceFileIsInTwoModules() {
        val paths =
            SourceScan.root
                .listFiles()!!
                .flatMap(::mainFolders)
                .flatMap { folder ->
                    val kotlin = File(folder, "kotlin")
                    SourceScan.kotlinFiles(kotlin).map { SourceScan.path(it, kotlin) }.toList()
                }
        val twice = paths.repeated()
        assertTrue(twice.isEmpty(), "Give these files a name of their own in each module: $twice")
    }
}
