package app.fortyseah.zmanim.android

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import app.fortyseah.luach.ui.Heading
import app.fortyseah.luach.ui.PhoneCompass
import app.fortyseah.luach.ui.model.CompassCheck
import app.fortyseah.luach.ui.model.MagneticField
import app.fortyseah.places.Place
import app.fortyseah.zmanim.FULL_CIRCLE
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.time.Duration.Companion.nanoseconds

/**
 * The compass of an Android phone, from the [sensor] that Android has already put together from the phone's own, and the
 * [magnet]'s, which tells whether it may be off.
 */
class AndroidCompass private constructor(
    private val context: Context,
    private val sensors: SensorManager,
    private val sensor: Sensor,
    private val magnet: Sensor,
) : PhoneCompass {
    override fun headings(place: Place): Flow<Heading> =
        callbackFlow {
            val earth = place.magneticField(System.currentTimeMillis())
            val check = CompassCheck(earth.inMicroteslas())
            val listener =
                object : SensorEventListener {
                    private var lastFelt: FloatArray? = null
                    private var isUnset = false

                    override fun onSensorChanged(event: SensorEvent) {
                        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                            // Android uses the event's own array again for the next one.
                            lastFelt = event.values.clone()
                            isUnset = event.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                            return
                        }
                        // Until the magnet has been felt, nothing is known of how far off the direction may be.
                        val felt = lastFelt?.let { fieldOf(it, event.values) } ?: return
                        val turn = ContextCompat.getDisplayOrDefault(context).rotation
                        // The sensor goes by the earth's magnet, which is some degrees off true north.
                        val degrees = magneticDegrees(event.values, turn) + earth.declination
                        val isRough = check.isOff(felt, isUnset, event.timestamp.nanoseconds)
                        trySend(Heading(degrees.mod(FULL_CIRCLE.toFloat()), isRough))
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor,
                        accuracy: Int,
                    ) = Unit
                }
            listOf(magnet, sensor).forEach {
                sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
            awaitClose { sensors.unregisterListener(listener) }
        }.conflate()

    companion object {
        /** Null on a phone without a compass. The second sensor is what a phone without a gyroscope has. */
        fun of(context: Context): AndroidCompass? {
            val sensors = context.getSystemService<SensorManager>() ?: return null
            val magnet = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) ?: return null
            return listOf(Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
                .firstNotNullOfOrNull(sensors::getDefaultSensor)
                ?.let { AndroidCompass(context, sensors, it, magnet) }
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
    val ofPhone = matrixOf(rotation)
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

/** What the [magnet]'s sensor feels, on a phone held as [rotation] says, by the compass the phone goes by. */
internal fun fieldOf(
    magnet: FloatArray,
    rotation: FloatArray,
): MagneticField {
    val ofPhone = matrixOf(rotation)

    // The matrix's rows are east, north and up.
    fun along(row: Int) = magnet.indices.sumOf { (magnet[it] * ofPhone[row * 3 + it]).toDouble() }.toFloat()
    return MagneticField(east = along(0), north = along(1), down = -along(2))
}

/** The earth's own field here [at] a time in milliseconds. */
internal fun Place.magneticField(at: Long) = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, at)

/** By the needle of a compass, which has nothing to its east. */
internal fun GeomagneticField.inMicroteslas() =
    MagneticField(east = 0f, north = horizontalStrength / NANOTESLAS, down = z / NANOTESLAS)

internal fun matrixOf(rotation: FloatArray) =
    FloatArray(MATRIX).also { SensorManager.getRotationMatrixFromVector(it, rotation) }

private fun FloatArray.seenAlong(
    x: Int,
    y: Int,
) = FloatArray(MATRIX).also { SensorManager.remapCoordinateSystem(this, x, y, it) }

private const val MATRIX = 9

/** Where a rotation matrix has how much the screen faces the sky: 1 lying flat, 0 upright, and less past that. */
private const val FACES_THE_SKY = 8

/** 60 degrees up. There the top and the back point the same way, but for a phone that also leans to a side. */
private const val HELD_UP = 0.5f

/** So many are a microtesla, which the sensor goes by. */
private const val NANOTESLAS = 1000
