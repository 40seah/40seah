@file:OptIn(ExperimentalForeignApi::class)

package app.fortyseah.data

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.refTo
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks

// The Security framework is C: what it creates or copies is the caller's to release, which Kotlin does not do itself.

/** [ref], as a create or copy call returned it, released when the scope ends. */
internal fun <T : CPointer<*>> MemScope.owned(ref: T?): T? = ref?.also { defer { CFRelease(it) } }

/** A dictionary of [entries], which lasts as long as the scope. */
internal fun MemScope.cfDictionary(vararg entries: Pair<CFStringRef?, CFTypeRef?>): CFDictionaryRef? =
    owned(
        CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr),
    ).also { entries.forEach { (key, value) -> CFDictionaryAddValue(it, key, value) } }

/** A copy of [bytes], which are never empty, that lasts as long as the scope. */
@OptIn(ExperimentalUnsignedTypes::class)
internal fun MemScope.cfData(bytes: ByteArray): CFDataRef? =
    owned(CFDataCreate(null, bytes.asUByteArray().refTo(0), bytes.size.toLong()))

internal fun CFDataRef.toByteArray(): ByteArray =
    CFDataGetBytePtr(this)?.readBytes(CFDataGetLength(this).toInt()) ?: ByteArray(0)
