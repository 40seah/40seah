package app.fortyseah.design.parts

import com.google.zxing.BinaryBitmap
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

actual fun qrModules(text: String): QrModules =
    Encoder.encode(text, ErrorCorrectionLevel.M).matrix.run { QrModules(width) { x, y -> get(x, y) == 1.toByte() } }

/**
 * What a QR code in a camera's picture says, whichever way it is turned; null when none can be read, as even a clear one
 * now and then. [light] is how bright each pixel is, a byte for each, with [rowStride] from one row to the next.
 */
fun readQrCode(
    light: ByteArray,
    rowStride: Int,
    width: Int,
    height: Int,
): String? {
    val picture = PlanarYUVLuminanceSource(light, rowStride, height, 0, 0, width, height, false)
    return try {
        QRCodeReader().decode(BinaryBitmap(HybridBinarizer(picture))).text
    } catch (_: ReaderException) {
        null
    }
}
