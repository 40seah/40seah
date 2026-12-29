@file:OptIn(ExperimentalForeignApi::class)

package app.fortyseah.data.sync

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.posix.AF_INET
import platform.posix.POLLIN
import platform.posix.SIGPIPE
import platform.posix.SIG_IGN
import platform.posix.SOCK_STREAM
import platform.posix.accept
import platform.posix.bind
import platform.posix.close
import platform.posix.getsockname
import platform.posix.listen
import platform.posix.poll
import platform.posix.pollfd
import platform.posix.read
import platform.posix.signal
import platform.posix.sockaddr_in
import platform.posix.socket
import platform.posix.socklen_tVar
import platform.posix.write

/** A server on this machine that answers each request as [respond] writes it, byte for byte: iOS has none to use. */
internal class LocalServer(
    private val respond: Connection.() -> Unit,
) {
    class Connection(
        private val socket: Int,
    ) {
        /** False once the phone has closed the connection. */
        fun send(bytes: ByteArray): Boolean {
            var sent = 0
            while (sent < bytes.size) {
                val more = bytes.usePinned { write(socket, it.addressOf(sent), (bytes.size - sent).convert()) }
                if (more <= 0) return false
                sent += more.toInt()
            }
            return true
        }

        fun send(head: String) = send((head.trimIndent().lines() + "" + "").joinToString("\r\n").encodeToByteArray())

        /** What came next, or null once the phone has closed the connection. */
        fun receive(): ByteArray? {
            val bytes = ByteArray(16 * 1024)
            val size = bytes.usePinned { read(socket, it.addressOf(0), bytes.size.convert()) }.toInt()
            return if (size > 0) bytes.copyOf(size) else null
        }
    }

    /** The first line and the headers of each request. */
    val heads = mutableListOf<List<String>>()
    private val listener = socket(AF_INET, SOCK_STREAM, 0)
    val address = "http://127.0.0.1:${listen()}"

    private val serving =
        CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                if (!hasCaller()) continue
                val socket = accept(listener, null, null)
                if (socket < 0) break
                serve(socket)
                close(socket)
            }
        }

    init {
        // Or writing to a connection the phone closed would end the test's process.
        signal(SIGPIPE, SIG_IGN)
        // Not in [stop]: the next test's listener may get its number, and a loop still running would take the callers.
        serving.invokeOnCompletion { close(listener) }
    }

    fun stop() = serving.cancel()

    /** Waits for one only briefly, so that the loop sees when it is to stop. */
    private fun hasCaller(): Boolean =
        memScoped {
            val asked =
                alloc<pollfd> {
                    fd = listener
                    events = POLLIN.convert()
                }
            poll(asked.ptr, 1u, 50) > 0
        }

    /** On a free port, which it gives. */
    private fun listen(): Int =
        memScoped {
            val size = alloc<socklen_tVar> { value = sizeOf<sockaddr_in>().convert() }
            val here =
                alloc<sockaddr_in> {
                    sin_family = AF_INET.convert()
                    sin_port = 0u
                    // 127.0.0.1, the first byte lowest.
                    sin_addr.s_addr = 0x0100007Fu
                }
            check(bind(listener, here.ptr.reinterpret(), size.value) == 0)
            check(listen(listener, 8) == 0)
            check(getsockname(listener, here.ptr.reinterpret(), size.ptr) == 0)
            // Its high byte comes first.
            here.sin_port.toInt().let { (it and 0xff shl 8) or (it shr 8) }
        }

    private fun serve(socket: Int) {
        val connection = Connection(socket)
        var request = ""
        while (END !in request) request += (connection.receive() ?: return).decodeToString()
        heads += request.substringBefore(END).lines()
        connection.respond()
    }

    private companion object {
        const val END = "\r\n\r\n"
    }
}
