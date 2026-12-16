package app.fortyseah.diagnostics

internal actual fun phoneLine(): String =
    listOf("os.name", "os.version", "os.arch").joinToString(" ") { System.getProperty(it).orEmpty() }
