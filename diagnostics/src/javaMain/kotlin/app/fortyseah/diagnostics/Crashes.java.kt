package app.fortyseah.diagnostics

internal actual fun onCrash(record: (Throwable) -> Unit) {
    val before = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, e ->
        record(e)
        before?.uncaughtException(thread, e)
    }
}
