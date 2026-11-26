package com.example.sensors

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.astronomy.AstroMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class DeviceSkyOrientation(
    val azimuthDeg: Double = 180.0,
    val altitudeDeg: Double = 35.0,
    val rollDeg: Double = 0.0,
    val sensorAvailable: Boolean = false,
    val sensorAccuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
)

/**
 * Tracks live 3D orientation of the device's rear camera in world (East, North, Up) space
 * using Sensor.TYPE_ROTATION_VECTOR (with accelerometer+magnetometer fallback).
 * Avoids Euler gimbal lock near the zenith and applies magnetic declination for true north.
 */
class SkyOrientationTracker(private val context: Context) : SensorEventListener {

    private val sensorManager: SensorManager? by lazy {
        runCatching {
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
    }
    private val displayManager: DisplayManager? by lazy {
        runCatching {
            context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        }.getOrNull()
    }
    private val rotationSensor: Sensor? by lazy {
        runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        }.getOrNull()
    }
    private val accelSensor: Sensor? by lazy {
        runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        }.getOrNull()
    }
    private val magSensor: Sensor? by lazy {
        runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        }.getOrNull()
    }

    private val _orientation = MutableStateFlow(DeviceSkyOrientation())
    val orientation: StateFlow<DeviceSkyOrientation> = _orientation.asStateFlow()

    private val rawMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val accelReading = FloatArray(3)
    private val magReading = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false

    // Smoothed camera forward and right vectors in world ENU space
    private var smoothForward = doubleArrayOf(0.0, 0.82, 0.57)
    private var smoothRight = doubleArrayOf(1.0, 0.0, 0.0)
    private var isInitialized = false

    @Volatile
    private var magneticDeclinationDeg: Double = 0.0

    fun updateObserverForDeclination(latDeg: Double, lonDeg: Double) {
        runCatching {
            val field = GeomagneticField(
                latDeg.toFloat(),
                lonDeg.toFloat(),
                0f,
                System.currentTimeMillis()
            )
            magneticDeclinationDeg = field.declination.toDouble()
        }
    }

    fun start() {
        val sm = sensorManager ?: return
        val hasAny = rotationSensor != null || (accelSensor != null && magSensor != null)
        _orientation.value = _orientation.value.copy(sensorAvailable = hasAny)
        runCatching {
            if (rotationSensor != null) {
                sm.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            } else {
                accelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
                magSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            }
        }
    }

    fun stop() {
        runCatching {
            sensorManager?.unregisterListener(this)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        _orientation.value = _orientation.value.copy(sensorAccuracy = accuracy)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rawMatrix, event.values)
                processRotationMatrix(rawMatrix)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, accelReading, 0, 3)
                hasAccel = true
                if (hasMag && SensorManager.getRotationMatrix(rawMatrix, null, accelReading, magReading)) {
                    processRotationMatrix(rawMatrix)
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magReading, 0, 3)
                hasMag = true
                if (hasAccel && SensorManager.getRotationMatrix(rawMatrix, null, accelReading, magReading)) {
                    processRotationMatrix(rawMatrix)
                }
            }
        }
    }

    private fun processRotationMatrix(r: FloatArray) {
        val rotation = currentDisplayRotation()
        when (rotation) {
            Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                r, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix
            )
            Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                r, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix
            )
            Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                r, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix
            )
            else -> System.arraycopy(r, 0, remappedMatrix, 0, 9)
        }

        // Columns of remappedMatrix map device axes to World (East, North, Up):
        // Rear camera looks along device -Z -> (-R[2], -R[5], -R[8])
        val rawFx = -remappedMatrix[2].toDouble()
        val rawFy = -remappedMatrix[5].toDouble()
        val rawFz = -remappedMatrix[8].toDouble()

        // Screen right is device +X -> (R[0], R[3], R[6])
        val rawRx = remappedMatrix[0].toDouble()
        val rawRy = remappedMatrix[3].toDouble()
        val rawRz = remappedMatrix[6].toDouble()

        val alpha = if (!isInitialized) 1.0 else 0.16
        isInitialized = true

        smoothForward = normalizeVec(
            doubleArrayOf(
                smoothForward[0] + alpha * (rawFx - smoothForward[0]),
                smoothForward[1] + alpha * (rawFy - smoothForward[1]),
                smoothForward[2] + alpha * (rawFz - smoothForward[2])
            )
        )
        smoothRight = normalizeVec(
            doubleArrayOf(
                smoothRight[0] + alpha * (rawRx - smoothRight[0]),
                smoothRight[1] + alpha * (rawRy - smoothRight[1]),
                smoothRight[2] + alpha * (rawRz - smoothRight[2])
            )
        )

        val horiz = AstroMath.unitVectorToHorizontal(smoothForward)
        val trueAzimuth = AstroMath.normalizeDegrees(horiz.azimuthDeg + magneticDeclinationDeg)

        // Compute screen roll relative to unrolled horizon basis
        val unrolled = AstroMath.buildCameraBasis(horiz.azimuthDeg, horiz.altitudeDeg, 0.0)
        val dotRight = smoothRight[0] * unrolled.right[0] + smoothRight[1] * unrolled.right[1] + smoothRight[2] * unrolled.right[2]
        val dotUp = smoothRight[0] * unrolled.up[0] + smoothRight[1] * unrolled.up[1] + smoothRight[2] * unrolled.up[2]
        val rollDeg = AstroMath.toDegrees(atan2(dotUp, dotRight))

        _orientation.value = _orientation.value.copy(
            azimuthDeg = trueAzimuth,
            altitudeDeg = horiz.altitudeDeg,
            rollDeg = rollDeg
        )
    }

    private fun currentDisplayRotation(): Int {
        return try {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        } catch (_: Throwable) {
            Surface.ROTATION_0
        }
    }

    private fun normalizeVec(v: DoubleArray): DoubleArray {
        val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(1e-9)
        return doubleArrayOf(v[0] / len, v[1] / len, v[2] / len)
    }
}
