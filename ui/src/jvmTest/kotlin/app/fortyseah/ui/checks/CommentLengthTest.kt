package app.fortyseah.ui.checks

import kotlin.test.Test
import kotlin.test.assertTrue

// A comment says what the code cannot, in two lines at most; longer explanations go in docs/ or an ADR.
class CommentLengthTest {
    @Test
    fun noCommentIsLongerThanTwoLines() {
        val long =
            SourceScan
                .kotlinFiles(SourceScan.root)
                .flatMap { file ->
                    SourceScan
                        .comments(file.readText())
                        .filter { it.lines > 2 }
                        .map { "${SourceScan.path(file)}:${it.line}" }
                }.toList()
        assertTrue(long.isEmpty(), "Cut these comments to two lines:\n" + long.joinToString("\n"))
    }
}
