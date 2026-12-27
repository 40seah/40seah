package app.fortyseah.design

import app.fortyseah.design.parts.qrModules
import app.fortyseah.design.parts.readQrCode
import java.awt.Color
import java.awt.Graphics2D
import java.awt.image.BufferedImage
import java.awt.image.ConvolveOp
import java.awt.image.DataBufferByte
import java.awt.image.Kernel
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Reads drawn codes from pictures as a phone's camera hands them over: how bright each pixel is, with some noise. */
class ReadQrCodeTest {
    private val random = Random(1)

    /** About as long as the code on his phone. */
    private val text = "a1B2-_".repeat(20)

    /** The code with its white margin, a pixel to a square. */
    private val code =
        qrModules(text).run {
            BufferedImage(size + 2 * MARGIN, size + 2 * MARGIN, BufferedImage.TYPE_BYTE_GRAY).also {
                for (y in 0 until it.height) {
                    for (x in 0 until it.width) {
                        val inside = x - MARGIN in 0 until size && y - MARGIN in 0 until size
                        val dark = inside && this[x - MARGIN, y - MARGIN]
                        it.setRGB(x, y, (if (dark) Color.BLACK else Color.WHITE).rgb)
                    }
                }
            }
        }

    /** A picture of the [code], [size] of its height, held as [hold] turns it. */
    private fun picture(
        size: Double = 0.6,
        blur: Int = 1,
        brightness: Double = 1.0,
        hold: Graphics2D.() -> Unit = {},
    ): ByteArray {
        val drawn = BufferedImage(STRIDE, HEIGHT, BufferedImage.TYPE_BYTE_GRAY)
        drawn.createGraphics().run {
            color = Color.GRAY
            fillRect(0, 0, WIDTH, HEIGHT)
            // No hand holds quite still from one picture to the next.
            translate(WIDTH / 2 + random.nextInt(20), HEIGHT / 2 + random.nextInt(20))
            hold()
            val square = size * HEIGHT / code.width
            scale(square, square)
            drawImage(code, -code.width / 2, -code.width / 2, null)
            dispose()
        }
        val soft = ConvolveOp(Kernel(blur, blur, FloatArray(blur * blur) { 1f / (blur * blur) })).filter(drawn, null)
        // Android leaves out the end of the last row, past the picture.
        val light = (soft.raster.dataBuffer as DataBufferByte).data.copyOf(STRIDE * (HEIGHT - 1) + WIDTH)
        for (i in light.indices) {
            val noisy = light[i].toUByte().toInt() * brightness + random.nextInt(-NOISE, NOISE)
            light[i] = noisy.toInt().coerceIn(0, 255).toByte()
        }
        return light
    }

    private fun read(light: ByteArray) = readQrCode(light, STRIDE, WIDTH, HEIGHT)

    @Test
    fun aCodeIsReadHoweverThePhoneIsHeld() {
        val held =
            mapOf(
                "straight" to { picture() },
                "on its side" to { picture { rotate(Math.PI / 2) } },
                "upside down" to { picture { rotate(Math.PI) } },
                "at an angle" to { picture { rotate(Math.PI / 6) } },
                "tilted" to { picture { shear(0.2, 0.0).also { scale(1.0, 0.8) } } },
                "from afar" to { picture(size = 0.25) },
                "out of focus" to { picture(blur = 7) },
                "in the dark" to { picture(brightness = 0.15) },
            )
        held.forEach { (how, picture) ->
            // A camera sees many pictures, and the reader misses a clear one now and then.
            val read = List(10) { read(picture()) }
            assertContains(read, text, how)
            assertEquals(setOf(text), read.filterNotNull().toSet(), how)
        }
    }

    @Test
    fun aPictureWithNoWholeCodeReadsAsNothing() {
        assertNull(read(ByteArray(STRIDE * HEIGHT)))
        assertNull(read(picture(size = 1.5)))
    }

    private companion object {
        const val WIDTH = 1280
        const val HEIGHT = 720

        /** Some cameras pad each row. */
        const val STRIDE = WIDTH + 64
        const val MARGIN = 4
        const val NOISE = 6
    }
}
