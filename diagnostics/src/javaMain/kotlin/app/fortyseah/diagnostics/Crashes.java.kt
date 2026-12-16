package app.fortyseah.diagnostics

internal actual fun onCrash(record: (Throwable) -> Unit) {
    val before = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, e ->
        try {
            record(e)
        } finally {
            // With no handler before ours, the JVM would only have printed the crash.
            before?.uncaughtException(thread, e) ?: e.printStackTrace()
        }
    }
}
