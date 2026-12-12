package app.fortyseah.location

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Files in one private folder. Writes go to a temporary file first and are renamed into place. */
class DirectoryFileStore(
    private val directory: File,
) : FileStore {
    override suspend fun read(name: String): ByteArray? =
        withContext(Dispatchers.IO) {
            file(name).takeIf { it.isFile }?.readBytes()
        }

    override suspend fun write(
        name: String,
        bytes: ByteArray,
    ) = withContext(Dispatchers.IO) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create $directory")
        val temporary = File(directory, "$name.partial")
        temporary.writeBytes(bytes)
        if (!temporary.renameTo(file(name))) {
            temporary.delete()
            throw IOException("Cannot save $name")
        }
    }

    override suspend fun delete(name: String) {
        withContext(Dispatchers.IO) { file(name).delete() }
    }

    private fun file(name: String): File {
        val safe = name.isNotEmpty() && name.none { it == '/' || it == '\\' } && name != "." && name != ".."
        require(safe) { "Bad file name" }
        return File(directory, name)
    }

    companion object {
        /**
         * The city list's folder: in the app's no-backup storage, because the file is downloaded again on a new
         * phone and would only make backups bigger.
         */
        fun forPlaceList(context: Context): DirectoryFileStore =
            DirectoryFileStore(File(context.noBackupFilesDir, "places"))
    }
}
