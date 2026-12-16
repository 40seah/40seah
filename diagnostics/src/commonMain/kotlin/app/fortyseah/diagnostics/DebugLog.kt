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

    /** Deletes what a report left on the phone, when debug mode is turned off. */
    private var cleanUp: () -> Unit = {}

    /** Lines written since the file was last cut back to [KEEP]. */
    private var written = 0

    /** Debug mode is on: the log's file exists. Screens read it as state. */
    var on: Boolean by mutableStateOf(false)
        private set

    /** Whether [start] gave the log a folder, so debug mode can be offered. */
    val available: Boolean get() = file != null

    /**
     * Finds the log in [folder], kept between runs of the app, and notes crashes from now on. Call once at launch;
     * [cleanUp] deletes the platform's copy of the last report, which an email app may still be reading at launch.
     */
    fun start(
        folder: String,
        cleanUp: () -> Unit = {},
    ) {
        this.cleanUp = cleanUp
        val dir = Path(folder)
        SystemFileSystem.createDirectories(dir)
        if (file == null) onCrash { note("crash: " + it.stackTraceToString()) }
        val path = Path(dir, FILE_NAME)
        file = path
        on = SystemFileSystem.exists(path)
        written = if (on) read(path).size else 0
    }

    /** Turns debug mode on with an empty log, or off, deleting the log. */
    fun turn(on: Boolean) {
        val path = file ?: return
        if (on == this.on) return
        if (on) {
            SystemFileSystem.sink(path).close()
        } else {
            SystemFileSystem.delete(path, mustExist = false)
            cleanUp()
        }
        written = 0
        this.on = on
    }

    /** Adds a line, with the time, while debug mode is on. */
    fun note(text: String) {
        val path = file?.takeIf { on } ?: return
        write(path, "${Clock.System.now()}  $text\n", append = true)
        written += text.count { it == '\n' } + 1
        if (written > 2 * KEEP) {
            val kept = lines()
            write(path, kept.joinToString("\n", postfix = "\n"), append = false)
            written = kept.size
        }
    }

    /** The log's last [KEEP] lines, oldest first; none while debug mode is off. */
    fun lines(): List<String> =
        file
            ?.takeIf { on }
            ?.let(::read)
            ?.takeLast(KEEP)
            .orEmpty()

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
