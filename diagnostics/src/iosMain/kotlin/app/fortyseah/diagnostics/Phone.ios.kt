package app.fortyseah.diagnostics

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.terminateWithUnhandledException

// UIDevice.model says only "iPhone"; uname's machine names the model, such as iPhone16,1.
@OptIn(ExperimentalForeignApi::class)
internal actual fun phoneLine(): String =
    memScoped {
        val name = alloc<utsname>().also { uname(it.ptr) }.machine.toKString()
        UIDevice.currentDevice.let { "$name, ${it.systemName} ${it.systemVersion}" }
    }

@OptIn(ExperimentalNativeApi::class)
internal actual fun onCrash(record: (Throwable) -> Unit) {
    var before: ReportUnhandledExceptionHook? = null
    before =
        setUnhandledExceptionHook {
            try {
                record(it)
            } finally {
                before?.invoke(it) ?: terminateWithUnhandledException(it)
            }
        }
}
