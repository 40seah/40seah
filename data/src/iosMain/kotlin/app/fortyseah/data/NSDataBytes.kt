@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package app.fortyseah.data

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create

// Kotlin/Native has no conversion between NSData and ByteArray of its own.

fun ByteArray.toNSData(): NSData =
    usePinned { NSData.create(bytes = if (isEmpty()) null else it.addressOf(0), length = size.toULong()) }

fun NSData.toByteArray(): ByteArray = bytes?.readBytes(length.toInt()) ?: ByteArray(0)
