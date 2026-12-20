package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertTrue

/** Only the engine works out a halachic fact or a time; every other module reads its answers (AGENTS.md). */
class SingleSourceTest {
    /** The modules that work facts out, as the build lists them for the EngineOnly opt-in. */
    private val calculators =
        SourceScan
            .firstGroup(Regex("""(?m)^fortyseah\.calculators=(.+)$"""), "gradle.properties")
            .split(',')
            .map { it.removePrefix(":") }
            .toSet()

    /** Opting in to the engine's building blocks, or reading the fields that decide a day, onah or separation. */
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
    fun nothingOutsideTheEngineWorksOutAHalachicFact() {
        val found =
            SourceScan.root
                .listFiles { f -> f.isDirectory && f.name !in calculators }!!
                .flatMap { module ->
                    SourceScan.mainFolders(module).flatMap { SourceScan.kotlinFiles(it).toList() }
                }.flatMap { file ->
                    SourceScan.code(file.readText(), strings = true).lines().mapIndexedNotNull { i, line ->
                        deciding.find(line)?.takeUnless { line.trimStart().startsWith("import ") }?.let {
                            "${SourceScan.path(file)}:${i + 1}: ${it.value}"
                        }
                    }
                }
        assertTrue(found.isEmpty(), "Ask the engine for these instead (AGENTS.md):\n" + found.joinToString("\n"))
    }
}
