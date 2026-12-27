package app.fortyseah.ui

import app.fortyseah.data.ExportFile
import app.fortyseah.data.toByteArray
import app.fortyseah.data.toNSData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.temporaryDirectory
import platform.Foundation.writeToURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.darwin.NSObject

/** The iPhone's own file picker, over [host]. */
@OptIn(ExperimentalForeignApi::class)
internal class IosFiles(
    private val host: UIViewController,
    private val scope: CoroutineScope,
) : PhoneFiles {
    override val canPickFiles: Boolean get() = true

    /** Kept while a file picker is open: the picker holds its delegate weakly. */
    private var picking: FilePicks? = null

    override fun saveFile(
        name: String,
        bytes: ByteArray,
        onDone: (Boolean) -> Unit,
    ) {
        val file = NSFileManager.defaultManager.temporaryDirectory.URLByAppendingPathComponent(name)
        if (file == null || !bytes.toNSData().writeToURL(file, atomically = true)) return onDone(false)
        pick(UIDocumentPickerViewController(forExportingURLs = listOf(file), asCopy = true)) { picked ->
            NSFileManager.defaultManager.removeItemAtURL(file, null)
            onDone(picked != null)
        }
    }

    override fun openFile(onOpened: (ByteArray?) -> Unit) {
        pick(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeData), asCopy = true)) { picked ->
            if (picked == null) return@pick onOpened(null)
            scope.launch { onOpened(withContext(Dispatchers.IO) { readExport(picked) }) }
        }
    }

    private fun pick(
        picker: UIDocumentPickerViewController,
        onPicked: (NSURL?) -> Unit,
    ) {
        val events =
            FilePicks { url ->
                picking = null
                onPicked(url)
            }
        picking = events
        picker.delegate = events
        host.presentViewController(picker, animated = true, completion = null)
    }

    /** The picked copy's bytes, unless it is too big to be an export; the copy is removed either way. */
    private fun readExport(url: NSURL): ByteArray? {
        val path = url.path ?: return null
        val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, null)
        val size = (attributes?.get(NSFileSize) as? NSNumber)?.longLongValue
        val fits = size != null && size <= ExportFile.MAX_BYTES
        val bytes = if (fits) NSData.dataWithContentsOfURL(url)?.toByteArray() else null
        NSFileManager.defaultManager.removeItemAtURL(url, null)
        return bytes
    }
}

/** The file picker's answer: the picked file, or null when the user cancels. */
private class FilePicks(
    private val onPicked: (NSURL?) -> Unit,
) : NSObject(),
    UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) = onPicked(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onPicked(null)
}
