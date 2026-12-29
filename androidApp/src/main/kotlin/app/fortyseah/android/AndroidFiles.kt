package app.fortyseah.android

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import app.fortyseah.data.ExportFile
import app.fortyseah.data.readAtMost
import app.fortyseah.ui.PhoneFiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Android's own file picker. */
class AndroidFiles(
    private val activity: ComponentActivity,
    private val scope: CoroutineScope,
) : PhoneFiles {
    override val canPickFiles: Boolean get() = true

    private var saving: Pair<ByteArray, (Boolean) -> Unit>? = null
    private var opening: ((ByteArray?) -> Unit)? = null

    private val create: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            val (bytes, done) = saving ?: return@registerForActivityResult
            saving = null
            finishPick(uri, done, false) {
                activity.contentResolver.openOutputStream(it, "wt")?.use { out -> out.write(bytes) } != null
            }
        }

    private val open: ActivityResultLauncher<Array<String>> =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val done = opening ?: return@registerForActivityResult
            opening = null
            finishPick(uri, done, null) {
                activity.contentResolver.openInputStream(it)?.use { input -> input.readAtMost(ExportFile.MAX_BYTES) }
            }
        }

    /**
     * Ends a file pick: [fallback] when nothing was picked or the file could not be read or written, otherwise what
     * [io] gives, worked out off the main thread.
     */
    private fun <T> finishPick(
        uri: Uri?,
        done: (T) -> Unit,
        fallback: T,
        io: (Uri) -> T,
    ) {
        if (uri == null) return done(fallback)
        scope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    try {
                        io(uri)
                    } catch (_: IOException) {
                        fallback
                    } catch (_: SecurityException) {
                        fallback
                    }
                }
            done(result)
        }
    }

    override fun saveFile(
        name: String,
        bytes: ByteArray,
        onDone: (Boolean) -> Unit,
    ) {
        saving = bytes to onDone
        create.launch(name)
    }

    override fun openFile(onOpened: (ByteArray?) -> Unit) {
        opening = onOpened
        open.launch(arrayOf("*/*"))
    }
}
