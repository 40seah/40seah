package app.fortyseah.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

// A comment says what the code cannot, in two lines at most; longer explanations go in docs/ or an ADR.
class CommentLengthTest {
    private val root = File("..").canonicalFile

    @Test
    fun noCommentIsLongerThanTwoLines() {
        assertTrue(File(root, "settings.gradle.kts").isFile, "run from a module: ${root.absolutePath}")
        val long =
            SourceScan
                .kotlinFiles(root)
                .flatMap { file ->
                    SourceScan
                        .comments(file.readText())
                        .filter { it.lines > 2 }
                        .map { "${file.relativeTo(root).invariantSeparatorsPath}:${it.line}" }
                }.toList()
        assertTrue(long.isEmpty(), "Cut these comments to two lines:\n" + long.joinToString("\n"))
    }
}
