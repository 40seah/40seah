package app.fortyseah.diagnostics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.time.Clock

/**
 * Debug mode and its log: while on, a file in the app's folder keeps the last [KEEP] lines (screens, saves, timings,
 * crashes), and turning it off deletes it. Notes come from the main thread; only a crash is noted from another.
 */
object DebugLog {
    const val KEEP: Int = 500

    private const val FILE_NAME = "debug.log"

    private var file: Path? = null

    /** Lines written since the file was last cut back to [KEEP]. */
    private var written = 0

    private var notesCrashes = false

    /** Debug mode is on: the log's file exists. Screens read it as state. */
    var on: Boolean by mutableStateOf(false)
        private set

    /** Whether [start] gave the log a folder, so debug mode can be offered. */
    val available: Boolean get() = file != null

    /** Finds the log in [folder], kept between runs, and notes crashes from now on; none without one. Call at launch. */
    fun start(folder: String?) {
        file = null
        on = false
        if (folder == null) return
        safely(Unit) {
            SystemFileSystem.createDirectories(Path(folder))
            val path = Path(folder, FILE_NAME)
            file = path
            on = SystemFileSystem.exists(path)
            written = if (on) read(path).size else 0
        }
        if (file == null || notesCrashes) return
        onCrash { note("crash: " + it.stackTraceToString()) }
        notesCrashes = true
    }

    /** Turns debug mode on with an empty log, or off, deleting the log. */
    fun turn(on: Boolean) {
        val path = file ?: return
        if (on == this.on) return
        written = 0
        this.on = on
        safely(
            Unit,
        ) { if (on) SystemFileSystem.sink(path).close() else SystemFileSystem.delete(path, mustExist = false) }
    }

    /** Adds a line, with the time, while debug mode is on. */
    fun note(text: String) {
        val path = file?.takeIf { on } ?: return
        safely(Unit) {
            write(path, "${Clock.System.now()}  $text\n", append = true)
            written += text.count { it == '\n' } + 1
            if (written >= 2 * KEEP) {
                val kept = read(path).takeLast(KEEP)
                write(path, kept.joinToString("\n", postfix = "\n"), append = false)
                written = kept.size
            }
        }
    }

    /** The log's last [KEEP] lines, oldest first; none while debug mode is off. */
    fun lines(): List<String> = file?.takeIf { on }?.let { safely(emptyList()) { read(it).takeLast(KEEP) } }.orEmpty()

    /** Runs a step on the log's file; any failure turns debug mode off rather than reaching the app. */
    private inline fun <T> safely(
        failed: T,
        step: () -> T,
    ): T =
        try {
            step()
        } catch (e: Exception) {
            on = false
            failed
        }

    private fun read(path: Path): List<String> =
        SystemFileSystem
            .source(path)
            .buffered()
            .use { it.readString() }
            .lines()
            .filter { it.isNotEmpty() }

    private fun write(
        path: Path,
        text: String,
        append: Boolean,
    ) = SystemFileSystem.sink(path, append).buffered().use { it.writeString(text) }
}
