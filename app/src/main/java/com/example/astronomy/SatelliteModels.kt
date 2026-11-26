package com.example.astronomy

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OmmGpElement(
    @SerialName("OBJECT_NAME") val objectName: String,
    @SerialName("OBJECT_ID") val objectId: String = "",
    @SerialName("NORAD_CAT_ID") val noradCatId: Int,
    @SerialName("EPOCH") val epoch: String,
    @SerialName("MEAN_MOTION") val meanMotion: Double,
    @SerialName("ECCENTRICITY") val eccentricity: Double,
    @SerialName("INCLINATION") val inclinationDeg: Double,
    @SerialName("RA_OF_ASC_NODE") val raanDeg: Double,
    @SerialName("ARG_OF_PERICENTER") val argPericenterDeg: Double,
    @SerialName("MEAN_ANOMALY") val meanAnomalyDeg: Double,
    @SerialName("MEAN_MOTION_DOT") val meanMotionDot: Double = 0.0
)

enum class SatelliteGroup(val displayName: String, val query: String) {
    STATIONS("Stations (ISS / Tiangong)", "GROUP=stations&FORMAT=json"),
    STARLINK("Starlink", "GROUP=starlink&FORMAT=json"),
    VISUAL("Bright Visual", "GROUP=visual&FORMAT=json")
}

data class SatelliteLivePosition(
    val noradId: Int,
    val name: String,
    val azimuthDeg: Double,
    val altitudeDeg: Double,
    val rangeKm: Double,
    val orbitAltitudeKm: Double,
    val velocityKmS: Double,
    val isSunlit: Boolean
)

data class SatellitePassPrediction(
    val id: String,
    val noradId: Int,
    val name: String,
    val group: SatelliteGroup,
    val riseEpochMs: Long,
    val peakEpochMs: Long,
    val setEpochMs: Long,
    val riseAzimuthDeg: Double,
    val peakAzimuthDeg: Double,
    val setAzimuthDeg: Double,
    val maxAltitudeDeg: Double,
    val isVisiblePass: Boolean,
    val trajectoryPoints: List<HorizontalCoords>
) {
    val durationSeconds: Long get() = ((setEpochMs - riseEpochMs) / 1000L).coerceAtLeast(0L)

    fun isActiveAt(epochMs: Long): Boolean = epochMs in riseEpochMs..setEpochMs
}
