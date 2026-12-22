@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package app.fortyseah.data.sync

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.zlib.ZLIB_VERSION
import platform.zlib.Z_DEFAULT_COMPRESSION
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.compress2
import platform.zlib.compressBound
import platform.zlib.inflateEnd
import platform.zlib.inflateInit_
import platform.zlib.z_stream
import platform.zlib.inflate as zlibInflate

internal actual fun deflate(data: ByteArray): ByteArray =
    memScoped {
        val out = UByteArray(compressBound(data.size.convert()).toInt())
        val size = alloc<ULongVar>().apply { value = out.size.convert() }
        val source = if (data.isEmpty()) null else data.asUByteArray().refTo(0)
        val status = compress2(out.refTo(0), size.ptr, source, data.size.convert(), Z_DEFAULT_COMPRESSION)
        check(status == Z_OK) { "zlib failed: $status" }
        out.asByteArray().copyOf(size.value.toInt())
    }

internal actual fun inflate(
    data: ByteArray,
    limit: Long,
): ByteArray? {
    if (data.isEmpty()) return null
    return memScoped {
        // alloc gives zeroed memory, which tells zlib to use its own allocator.
        val stream = alloc<z_stream>()
        stream.next_in = data.asUByteArray().refTo(0).getPointer(this)
        stream.avail_in = data.size.convert()
        // zlib's inflateInit is a C macro, which Kotlin does not see.
        val ready = inflateInit_(stream.ptr, ZLIB_VERSION, sizeOf<z_stream>().convert())
        check(ready == Z_OK) { "zlib failed: $ready" }
        defer { inflateEnd(stream.ptr) }
        var out = UByteArray(FIRST_ROOM)
        var status: Int
        do {
            val size = stream.total_out.toInt()
            if (size == out.size) out = out.copyOf(size * 2)
            status =
                out.usePinned {
                    stream.next_out = it.addressOf(size)
                    stream.avail_out = (out.size - size).convert()
                    zlibInflate(stream.ptr, Z_NO_FLUSH)
                }
            // It goes on only for want of room: with room left, the data was cut short.
        } while (status == Z_OK && stream.avail_out == 0u && stream.total_out.toLong() <= limit)
        val whole = status == Z_STREAM_END && stream.total_out.toLong() <= limit
        if (whole) out.asByteArray().copyOf(stream.total_out.toInt()) else null
    }
}

private const val FIRST_ROOM = 64 * 1024
