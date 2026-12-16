package app.fortyseah.diagnostics

import android.os.Build

internal actual fun phoneLine(): String =
    "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
