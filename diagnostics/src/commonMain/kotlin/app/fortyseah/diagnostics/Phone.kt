package app.fortyseah.diagnostics

/** The phone's maker, model and system version, for a report: "Google Pixel 8, Android 16 (API 36)". */
internal expect fun phoneLine(): String

/** Calls [record] with any exception that would end the app, before the platform's own handler ends it. */
internal expect fun onCrash(record: (Throwable) -> Unit)
