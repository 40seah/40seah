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
import app.fortyseah.places.Place
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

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
                    override fun onSensorChanged(event: SensorEvent) {
                        // The sensor goes by the earth's magnet, which is some degrees off true north.
                        val degrees = (magneticDegrees(event.values) + field.declination).mod(FULL_CIRCLE)
                        trySend(Heading(degrees, event.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW))
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor,
                        accuracy: Int,
                    ) = Unit
                }
            sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose { sensors.unregisterListener(listener) }
        }.conflate()

    /** Where the top of the screen points, whichever way the phone is held. */
    private fun magneticDegrees(rotation: FloatArray): Float {
        val ofPhone = FloatArray(MATRIX)
        SensorManager.getRotationMatrixFromVector(ofPhone, rotation)
        val (x, y) =
            when (ContextCompat.getDisplayOrDefault(context).rotation) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
        val ofScreen = FloatArray(MATRIX)
        SensorManager.remapCoordinateSystem(ofPhone, x, y, ofScreen)
        val azimuth = SensorManager.getOrientation(ofScreen, FloatArray(3)).first()
        return Math.toDegrees(azimuth.toDouble()).toFloat()
    }

    companion object {
        private const val FULL_CIRCLE = 360f
        private const val MATRIX = 9

        /** Null on a phone without a compass. */
        fun of(context: Context): AndroidCompass? {
            val sensors = context.getSystemService<SensorManager>() ?: return null
            return sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { AndroidCompass(context, sensors, it) }
        }
    }
}
