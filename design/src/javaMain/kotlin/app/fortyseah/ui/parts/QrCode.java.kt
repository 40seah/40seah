package app.fortyseah.ui.parts

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

actual fun qrModules(text: String): QrModules =
    Encoder.encode(text, ErrorCorrectionLevel.M).matrix.run { QrModules(width) { x, y -> get(x, y) == 1.toByte() } }
