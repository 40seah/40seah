package app.fortyseah.ui

import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Path
import java.nio.file.PathMatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** CI runs ui's JVM tests for a change to any file they read; its trigger and script cannot read Gradle's list. */
class CiTriggerTest {
    private fun glob(pattern: String): PathMatcher = FileSystems.getDefault().getPathMatcher("glob:$pattern")

    @Test
    fun aChangeToAnyFileTheTestsReadRunsTheJvmJob() {
        val read =
            checkNotNull(
                System.getProperty("fortyseah.read"),
            ) { "run through Gradle's jvmTest" }.split(',').map(::glob)
        val ci = File(SourceScan.root, ".github/workflows/ci.yml").readLines()
        val trigger =
            ci
                .dropWhile { "paths: &built" !in it }
                .drop(1)
                .takeWhile { it.trimStart().startsWith("- ") }
                .map { it.trim().removePrefix("- ").trim('"') }
        val script = { name: String ->
            ci.single { it.trim().startsWith("$name=") }.substringAfter('=').trim('\'', '"')
        }
        val skipJvm = Regex(script("skip_jvm").replace("\$not_built", script("not_built")))
        val testedDocs = Regex(script("tested_docs"))
        // The files the tests read, as Gradle's input tree finds them: no build output, no hidden folder.
        val files =
            SourceScan.root
                .walkTopDown()
                .onEnter { it == SourceScan.root || (it.name != "build" && !it.name.startsWith(".")) }
                .filter { it.isFile }
                .map { SourceScan.path(it) }
                .filter { path -> read.any { it.matches(Path.of(path)) } }
                .toList()
        assertTrue(
            files.any { it.startsWith("docs/") } && files.any { it.startsWith("androidApp/") },
            "the list reads both",
        )
        // As GitHub has it, the last pattern that matches a file decides whether a change to it starts a run.
        val noRun =
            files.filter { file ->
                trigger.last { glob(it.removePrefix("!")).matches(Path.of(file)) }.startsWith("!")
            }
        assertEquals(emptyList(), noRun, "let these back in, at the end of ci.yml's paths")
        val noJvm = files.filter { skipJvm.containsMatchIn(it) && !testedDocs.containsMatchIn(it) }
        assertEquals(emptyList(), noJvm, "ci.yml's skip_jvm leaves out these, or tested_docs must take them")
    }
}
