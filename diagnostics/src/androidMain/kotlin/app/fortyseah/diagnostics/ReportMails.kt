package app.fortyseah.diagnostics

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Hands a report's file to the email app, which may read only that file (res/xml/diagnostics_report_files.xml). */
class ReportFiles : FileProvider()

/** Where the last report's file waits for the email app; the cache-path in diagnostics_report_files.xml. */
private val Context.reports: File get() = File(cacheDir, "reports")

/** Starts [DebugLog] outside the backed-up files, so debug mode stays on this phone; the last report goes. */
fun Context.startDebugLog() = DebugLog.start(noBackupFilesDir.path) { reports.deleteRecursively() }

/**
 * Opens an email app with [mail] filled in and its file attached; the person sends it, or not. False when the phone
 * has no email app. Only email apps are offered, as the report goes to one address.
 */
fun Context.openMail(mail: ReportMail): Boolean {
    reports.deleteRecursively()
    val file = File(reports.apply { mkdirs() }, mail.fileName).apply { writeText(mail.attachment) }
    // The provider's authorities in this module's AndroidManifest.xml.
    val uri = FileProvider.getUriForFile(this, "$packageName.reports", file)
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(mail.to))
            putExtra(Intent.EXTRA_SUBJECT, mail.subject)
            putExtra(Intent.EXTRA_TEXT, mail.body)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(mail.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        }
    return try {
        startActivity(send)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
