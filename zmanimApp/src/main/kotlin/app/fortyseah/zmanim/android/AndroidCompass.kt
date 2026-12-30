package app.fortyseah.zmanim.android

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.Matrix
import android.view.Surface
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import app.fortyseah.luach.ui.Heading
import app.fortyseah.luach.ui.PhoneCompass
import app.fortyseah.places.Place
import app.fortyseah.zmanim.FULL_CIRCLE
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.seconds

/** The compass of an Android phone, from the [sensor] that Android has already put together from the phone's own. */
class AndroidCompass private constructor(
    private val context: Context,
    private val sensors: SensorManager,
    private val sensor: Sensor,
) : PhoneCompass {
    override fun headings(place: Place): Flow<Heading> =
        callbackFlow {
            val field =
                GeomagneticField(
                    place.latitude.toFloat(),
                    place.longitude.toFloat(),
                    0f,
                    System.currentTimeMillis(),
                )
            val listener =
                object : SensorEventListener {
                    private var rotation: FloatArray? = null
                    private var roughUntil = Long.MIN_VALUE

                    override fun onSensorChanged(event: SensorEvent) {
                        // Only the magnet's own sensor tells how well the compass is set, and nothing of metal near it.
                        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                            val isUnset = event.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                            val isRough = isUnset || rotation?.let { isDisturbed(event.values, it, field) } == true
                            if (isRough) roughUntil = event.timestamp + ROUGH_FOR.inWholeNanoseconds
                            return
                        }
                        // Android uses the event's own array again for the next one.
                        rotation = event.values.clone()
                        val turn = ContextCompat.getDisplayOrDefault(context).rotation
                        // The sensor goes by the earth's magnet, which is some degrees off true north.
                        val degrees = magneticDegrees(event.values, turn) + field.declination
                        trySend(Heading(degrees.mod(FULL_CIRCLE.toFloat()), isRough = event.timestamp < roughUntil))
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor,
                        accuracy: Int,
                    ) = Unit
                }
            listOfNotNull(sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD), sensor).forEach {
                sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
            awaitClose { sensors.unregisterListener(listener) }
        }.conflate()

    companion object {
        /** Null on a phone without a compass. The second sensor is what a phone without a gyroscope has. */
        fun of(context: Context): AndroidCompass? {
            val sensors = context.getSystemService<SensorManager>() ?: return null
            return listOf(Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
                .firstNotNullOfOrNull(sensors::getDefaultSensor)
                ?.let { AndroidCompass(context, sensors, it) }
        }
    }
}

/**
 * Which way one looks who holds the phone as its sensor's [rotation] says, from the magnet's north, on a screen turned by
 * [screenTurn], a `Surface.ROTATION_`: where its top points, or its back once he holds it up.
 */
internal fun magneticDegrees(
    rotation: FloatArray,
    screenTurn: Int,
): Float {
    val ofPhone = FloatArray(MATRIX).also { SensorManager.getRotationMatrixFromVector(it, rotation) }
    val ofScreen =
        when (screenTurn) {
            Surface.ROTATION_90 -> ofPhone.seenAlong(SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X)
            Surface.ROTATION_180 -> ofPhone.seenAlong(SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y)
            Surface.ROTATION_270 -> ofPhone.seenAlong(SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X)
            else -> ofPhone
        }
    val isHeldUp = ofScreen[FACES_THE_SKY] < HELD_UP
    val ahead = if (isHeldUp) ofScreen.seenAlong(SensorManager.AXIS_X, SensorManager.AXIS_Z) else ofScreen
    return Math.toDegrees(SensorManager.getOrientation(ahead, FloatArray(3)).first().toDouble()).toFloat()
}

/**
 * Whether what the [magnet]'s sensor feels, on a phone held as [rotation] says, is so far from the [earth]'s field at the
 * place that the metal or magnet beside it can turn the compass by [TURNED]. What only turns it aside is not found.
 */
internal fun isDisturbed(
    magnet: FloatArray,
    rotation: FloatArray,
    earth: GeomagneticField,
): Boolean {
    val ofPhone = FloatArray(MATRIX).also { SensorManager.getRotationMatrixFromVector(it, rotation) }
    // The matrix's last row is the way up, as the phone is held.
    val down = -magnet.indices.sumOf { (magnet[it] * ofPhone[UP + it]).toDouble() }
    val strength = Matrix.length(magnet[0], magnet[1], magnet[2]).toDouble()
    val level = sqrt((strength.pow(2) - down.pow(2)).coerceAtLeast(0.0))
    val levelOfEarth = earth.horizontalStrength / NANOTESLAS
    val metal = hypot(level - levelOfEarth, down - earth.z / NANOTESLAS)
    return metal > levelOfEarth * sin(Math.toRadians(TURNED))
}

private fun FloatArray.seenAlong(
    x: Int,
    y: Int,
) = FloatArray(MATRIX).also { SensorManager.remapCoordinateSystem(this, x, y, it) }

private const val MATRIX = 9

/** Where a rotation matrix has how much the screen faces the sky: 1 lying flat, 0 upright, and less past that. */
private const val FACES_THE_SKY = 8

/** 60 degrees up. There the top and the back point the same way, but for a phone that also leans to a side. */
private const val HELD_UP = 0.5f

/** Where its last row begins. */
private const val UP = 6

/** In a microtesla, which the sensor goes by. */
private const val NANOTESLAS = 1000

/** How many degrees metal has to be able to turn the compass before the app says so: half of an eighth part (ADR 0157). */
private const val TURNED = 22.5

/** How long the compass stays rough after the last sign of it, so that the page does not say so on and off. */
private val ROUGH_FOR = 2.seconds
