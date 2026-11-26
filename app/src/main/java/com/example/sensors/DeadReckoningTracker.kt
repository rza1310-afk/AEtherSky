package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class DeadReckoningState(
    val deltaNorthMeters: Double = 0.0,
    val deltaEastMeters: Double = 0.0,
    val stepCount: Int = 0,
    val sensorAvailable: Boolean = false
) {
    val totalDisplacementMeters: Double
        get() = hypot(deltaNorthMeters, deltaEastMeters)
}

/**
 * Telephone Inner Sensor Dead Reckoning (IMU Pedestrian Stride Integration).
 * Uses Sensor.TYPE_LINEAR_ACCELERATION combined with current true compass heading
 * to track displacement between GNSS/Wi-Fi/Cell fixes with zero extra permissions.
 */
class DeadReckoningTracker(context: Context) : SensorEventListener {

    private val sensorManager: SensorManager? by lazy {
        runCatching {
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()
    }
    private val linearAccelSensor: Sensor? by lazy {
        runCatching {
            sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        }.getOrNull()
    }

    private val _state = MutableStateFlow(DeadReckoningState())
    val state: StateFlow<DeadReckoningState> = _state.asStateFlow()

    @Volatile
    private var currentHeadingDeg: Double = 0.0

    private var wasBelowThreshold = true
    private var lastStepTimestampMs = 0L

    fun updateHeading(azimuthDeg: Double) {
        currentHeadingDeg = azimuthDeg
    }

    fun start() {
        val sm = sensorManager ?: return
        val available = linearAccelSensor != null
        _state.value = _state.value.copy(sensorAvailable = available)
        runCatching {
            linearAccelSensor?.let {
                sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    fun stop() {
        runCatching {
            sensorManager?.unregisterListener(this)
        }
    }

    fun resetOrigin() {
        _state.value = _state.value.copy(
            deltaNorthMeters = 0.0,
            deltaEastMeters = 0.0,
            stepCount = 0
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_LINEAR_ACCELERATION) return
        val ax = event.values[0].toDouble()
        val ay = event.values[1].toDouble()
        val az = event.values[2].toDouble()
        val mag = sqrt(ax * ax + ay * ay + az * az)

        val now = System.currentTimeMillis()
        if (mag < 0.75) {
            wasBelowThreshold = true
        } else if (wasBelowThreshold && mag > 1.85 && (now - lastStepTimestampMs) > 360L) {
            wasBelowThreshold = false
            lastStepTimestampMs = now

            val strideMeters = 0.72
            val headingRad = Math.toRadians(currentHeadingDeg)
            val dN = strideMeters * cos(headingRad)
            val dE = strideMeters * sin(headingRad)

            val prev = _state.value
            _state.value = prev.copy(
                deltaNorthMeters = prev.deltaNorthMeters + dN,
                deltaEastMeters = prev.deltaEastMeters + dE,
                stepCount = prev.stepCount + 1
            )
        }
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_378_137.0

        /**
         * Applies a local tangent-plane displacement (northMeters, eastMeters) to WGS-84 coordinates.
         */
        fun applyDisplacement(
            anchorLatDeg: Double,
            anchorLonDeg: Double,
            northMeters: Double,
            eastMeters: Double
        ): Pair<Double, Double> {
            val dLatDeg = Math.toDegrees(northMeters / EARTH_RADIUS_METERS)
            val cosLat = cos(Math.toRadians(anchorLatDeg)).coerceAtLeast(0.01)
            val dLonDeg = Math.toDegrees(eastMeters / (EARTH_RADIUS_METERS * cosLat))
            val nextLat = (anchorLatDeg + dLatDeg).coerceIn(-89.9999, 89.9999)
            var nextLon = ((anchorLonDeg + dLonDeg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
            if (nextLon == -180.0 && anchorLonDeg + dLonDeg > 0) nextLon = 180.0
            return nextLat to nextLon
        }
    }
}
