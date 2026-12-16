package app.fortyseah.diagnostics

import platform.UIKit.UIDevice
import kotlin.experimental.ExperimentalNativeApi

internal actual fun phoneLine(): String =
    UIDevice.currentDevice.let { "${it.model}, ${it.systemName} ${it.systemVersion}" }

@OptIn(ExperimentalNativeApi::class)
internal actual fun onCrash(record: (Throwable) -> Unit) {
    var before: ReportUnhandledExceptionHook? = null
    before =
        setUnhandledExceptionHook {
            record(it)
            before?.invoke(it)
        }
}
