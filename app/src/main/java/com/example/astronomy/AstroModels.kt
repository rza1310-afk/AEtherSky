package com.example.astronomy

import androidx.compose.ui.graphics.Color

data class ObserverLocation(
    val id: String,
    val name: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val isGps: Boolean = false
)

data class HorizontalCoords(
    val azimuthDeg: Double,
    val altitudeDeg: Double,
    val unitX: Double = 0.0,
    val unitY: Double = 0.0,
    val unitZ: Double = 0.0
)

data class EquatorialCoords(
    val raHours: Double,
    val decDeg: Double
)

enum class SpectralClass(val label: String, val color: Color) {
    O("O-type Blue Supergiant", Color(0xFF9BB8FF)),
    B("B-type Blue-White", Color(0xFFCAD8FF)),
    A("A-type White", Color(0xFFF2F5FF)),
    F("F-type Yellow-White", Color(0xFFFFF4DC)),
    G("G-type Yellow", Color(0xFFFFE4A8)),
    K("K-type Amber", Color(0xFFFFC285)),
    M("M-type Red Giant", Color(0xFFFF8F6B))
}

enum class CelestialCategory(val displayName: String) {
    PLANET("Planet"),
    SUN_MOON("Sun & Moon"),
    SATELLITE("Satellite"),
    STAR("Star"),
    CONSTELLATION("Constellation"),
    DEEP_SKY("Deep Sky")
}

data class StarRecord(
    val id: String,
    val name: String,
    val bayer: String,
    val constellationId: String,
    val raHours: Double,
    val decDeg: Double,
    val magnitude: Double,
    val spectralClass: SpectralClass,
    val distanceLy: Double,
    val description: String,
    val showLabelInSky: Boolean = true
)

data class ConstellationRecord(
    val id: String,
    val name: String,
    val genitive: String,
    val abbreviation: String,
    val bestSeason: String,
    val mythology: String,
    val centerRaHours: Double,
    val centerDecDeg: Double,
    val edges: List<Pair<String, String>>
)

data class DeepSkyRecord(
    val id: String,
    val catalogCode: String,
    val name: String,
    val objectType: String,
    val constellationId: String,
    val raHours: Double,
    val decDeg: Double,
    val magnitude: Double,
    val angularSizeArcmin: Double,
    val distanceText: String,
    val viewingTip: String
)

data class MoonPhaseInfo(
    val illuminationPercent: Int,
    val phaseName: String,
    val ageDays: Double,
    val phaseAngleDeg: Double
)

data class ProjectedCelestialObject(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: CelestialCategory,
    val raHours: Double,
    val decDeg: Double,
    val azimuthDeg: Double,
    val altitudeDeg: Double,
    val magnitude: Double,
    val distanceText: String,
    val constellationName: String,
    val detailPrimary: String,
    val detailSecondary: String,
    val description: String,
    val tintColor: Color,
    val isMoon: Boolean = false,
    val isSun: Boolean = false,
    val hasRings: Boolean = false,
    val moonPhaseInfo: MoonPhaseInfo? = null,
    val unitX: Double = 0.0,
    val unitY: Double = 0.0,
    val unitZ: Double = 0.0
) {
    val isAboveHorizon: Boolean get() = altitudeDeg >= 0.0
}

data class ProjectedStarNode(
    val star: StarRecord,
    val azimuthDeg: Double,
    val altitudeDeg: Double,
    val unitX: Double = 0.0,
    val unitY: Double = 0.0,
    val unitZ: Double = 0.0
)

data class ProjectedConstellation(
    val record: ConstellationRecord,
    val centerAzimuthDeg: Double,
    val centerAltitudeDeg: Double,
    val starNodes: Map<String, ProjectedStarNode>,
    val centerUnitX: Double = 0.0,
    val centerUnitY: Double = 0.0,
    val centerUnitZ: Double = 0.0
) {
    val isAboveHorizon: Boolean get() = centerAltitudeDeg >= -10.0
}

data class ScreenPoint(
    val x: Float,
    val y: Float,
    val depth: Double
)
