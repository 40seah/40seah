package app.fortyseah.ui

import java.io.File

/** Reading the project's own Kotlin sources, for the tests that check how the code is written. */
internal object SourceScan {
    /** String literals (raw ones first), then comments; one pass, so a "//" inside a string is no comment. */
    private val stringOrComment =
        Regex(""""{3}[\s\S]*?"{3}|"(\\.|[^"\\\n])*"|//[^\n]*|/\*[\s\S]*?\*/""")

    /** Every Kotlin file under [root], leaving out build output. */
    fun kotlinFiles(root: File): Sequence<File> =
        root
            .walkTopDown()
            .onEnter { it == root || (it.name != "build" && !it.name.startsWith(".")) }
            .filter { it.isFile && (it.extension == "kt" || it.extension == "kts") }

    /**
     * [text] with comments blanked, and string literals too when [strings] is true; line breaks stay, so line
     * numbers do not move.
     */
    fun code(
        text: String,
        strings: Boolean,
    ): String =
        stringOrComment.replace(text) { m ->
            val isString = m.value.startsWith("\"")
            if (isString && !strings) m.value else "\n".repeat(m.value.count { it == '\n' })
        }
}
