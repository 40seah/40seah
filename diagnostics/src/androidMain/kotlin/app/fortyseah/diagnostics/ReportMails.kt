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

/**
 * Opens an email app with [mail] filled in and its file attached; the person sends it, or not. False when the phone
 * has no email app. Only email apps are offered, as the report goes to one address.
 */
fun Context.openMail(mail: ReportMail): Boolean {
    // The last report's file goes first: one at a time is kept, in the cache the phone may clear.
    val folder = File(cacheDir, "reports").apply { deleteRecursively() }
    val file = File(folder.apply { mkdirs() }, mail.fileName).apply { writeText(mail.attachment) }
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
