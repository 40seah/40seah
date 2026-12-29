@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package app.fortyseah.design.parts

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreImage.CIContext
import platform.CoreImage.CIFilter
import platform.CoreImage.filterWithName
import platform.CoreImage.kCIFormatRGBA8
import platform.Foundation.NSASCIIStringEncoding
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding

private const val RGBA = 4

/** Core Image draws one pixel to a square, with a margin one square wide. */
private const val MARGIN = 1

actual fun qrModules(text: String): QrModules {
    val message = NSString.create(string = text).dataUsingEncoding(NSASCIIStringEncoding)
    val input = mapOf<Any?, Any?>("inputMessage" to message, "inputCorrectionLevel" to "M")
    val image = checkNotNull(CIFilter.filterWithName("CIQRCodeGenerator", withInputParameters = input)?.outputImage)
    val width = image.extent.useContents { size.width.toInt() }
    val pixels = ByteArray(width * width * RGBA)
    pixels.usePinned {
        CIContext().render(
            image,
            toBitmap = it.addressOf(0),
            rowBytes = (width * RGBA).toLong(),
            bounds = image.extent,
            format = kCIFormatRGBA8,
            colorSpace = null,
        )
    }
    return QrModules(width - 2 * MARGIN) { x, y -> pixels[((y + MARGIN) * width + x + MARGIN) * RGBA] == 0.toByte() }
}
