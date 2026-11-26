package com.example.astronomy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object AstroMath {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    fun toRadians(deg: Double): Double = deg * DEG_TO_RAD
    fun toDegrees(rad: Double): Double = rad * RAD_TO_DEG

    fun normalizeDegrees(deg: Double): Double {
        val m = deg % 360.0
        return if (m < 0.0) m + 360.0 else m
    }

    fun normalizeHours(hours: Double): Double {
        val m = hours % 24.0
        return if (m < 0.0) m + 24.0 else m
    }

    /**
     * Converts Unix epoch milliseconds to Julian Date (JD).
     * 1970-01-01T00:00:00Z = JD 2440587.5
     */
    fun toJulianDate(epochMillis: Long): Double {
        return 2440587.5 + (epochMillis.toDouble() / 86_400_000.0)
    }

    /**
     * Greenwich Mean Sidereal Time in hours [0, 24) using Meeus formula.
     */
    fun greenwichMeanSiderealTimeHours(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val gmstDeg = 280.46061837 +
            360.98564736629 * (jd - 2451545.0) +
            0.000387933 * t * t -
            (t * t * t) / 38710000.0
        return normalizeDegrees(gmstDeg) / 15.0
    }

    /**
     * Local Sidereal Time in hours [0, 24). East longitude is positive.
     */
    fun localSiderealTimeHours(jd: Double, longitudeDeg: Double): Double {
        return normalizeHours(greenwichMeanSiderealTimeHours(jd) + longitudeDeg / 15.0)
    }

    /**
     * Converts Equatorial (RA in hours, Dec in degrees) to Horizontal (Azimuth 0=N..90=E, Altitude).
     */
    fun equatorialToHorizontal(
        raHours: Double,
        decDeg: Double,
        latitudeDeg: Double,
        lstHours: Double
    ): HorizontalCoords {
        val hourAngleDeg = normalizeDegrees((lstHours - raHours) * 15.0)
        val ha = toRadians(hourAngleDeg)
        val dec = toRadians(decDeg)
        val lat = toRadians(latitudeDeg)

        val sinAlt = sin(dec) * sin(lat) + cos(dec) * cos(lat) * cos(ha)
        val altRad = asin(sinAlt.coerceIn(-1.0, 1.0))

        val cosAlt = cos(altRad)
        val azDeg = if (abs(cosAlt) < 1e-9) {
            0.0
        } else {
            val sinAz = -cos(dec) * sin(ha) / cosAlt
            val cosAz = (sin(dec) - sin(altRad) * sin(lat)) / (cosAlt * cos(lat))
            normalizeDegrees(toDegrees(atan2(sinAz, cosAz)))
        }

        // Standard Bennett atmospheric refraction near horizon (for objects > -1 deg)
        val rawAltDeg = toDegrees(altRad)
        val refractedAltDeg = if (rawAltDeg > -1.0) {
            val arg = toRadians(rawAltDeg + 7.31 / (rawAltDeg + 4.4))
            val refractionArcmin = 1.0 / tan(arg)
            rawAltDeg + (refractionArcmin / 60.0)
        } else {
            rawAltDeg
        }

        val altR = toRadians(refractedAltDeg.coerceIn(-90.0, 90.0))
        val azR = toRadians(azDeg)
        val cosAltR = cos(altR)
        return HorizontalCoords(
            azimuthDeg = azDeg,
            altitudeDeg = refractedAltDeg.coerceIn(-90.0, 90.0),
            unitX = cosAltR * sin(azR),
            unitY = cosAltR * cos(azR),
            unitZ = sin(altR)
        )
    }

    /**
     * Converts Horizontal (Az, Alt) unit direction vector in world (East, North, Up) coordinates.
     */
    fun horizontalToUnitVector(azimuthDeg: Double, altitudeDeg: Double): DoubleArray {
        val az = toRadians(azimuthDeg)
        val alt = toRadians(altitudeDeg)
        val cosAlt = cos(alt)
        return doubleArrayOf(
            cosAlt * sin(az), // East (+X)
            cosAlt * cos(az), // North (+Y)
            sin(alt)          // Up (+Z)
        )
    }

    /**
     * Extracts (Azimuth, Altitude) from a world (East, North, Up) unit direction vector.
     */
    fun unitVectorToHorizontal(v: DoubleArray): HorizontalCoords {
        val norm = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(1e-9)
        val x = v[0] / norm
        val y = v[1] / norm
        val z = (v[2] / norm).coerceIn(-1.0, 1.0)
        val alt = toDegrees(asin(z))
        val az = normalizeDegrees(toDegrees(atan2(x, y)))
        return HorizontalCoords(az, alt)
    }

    /**
     * Great-circle angular separation in degrees between two horizontal coordinates.
     */
    fun angularSeparationDeg(az1: Double, alt1: Double, az2: Double, alt2: Double): Double {
        val v1 = horizontalToUnitVector(az1, alt1)
        val v2 = horizontalToUnitVector(az2, alt2)
        val dot = (v1[0] * v2[0] + v1[1] * v2[1] + v1[2] * v2[2]).coerceIn(-1.0, 1.0)
        return toDegrees(acos(dot))
    }

    /**
     * Camera basis constructed from view Azimuth, Altitude, and Roll (in degrees).
     * Guarantees zero gimbal lock even when aiming straight at the Zenith.
     */
    data class CameraBasis(
        val forward: DoubleArray,
        val right: DoubleArray,
        val up: DoubleArray
    )

    fun buildCameraBasis(viewAzDeg: Double, viewAltDeg: Double, viewRollDeg: Double = 0.0): CameraBasis {
        val f = horizontalToUnitVector(viewAzDeg, viewAltDeg)
        // Right vector when roll = 0 is perpendicular to forward and worldUp (0, 0, 1)
        val rx0: Double
        val ry0: Double
        val horizLen = sqrt(f[0] * f[0] + f[1] * f[1])
        if (horizLen > 1e-4) {
            rx0 = f[1] / horizLen
            ry0 = -f[0] / horizLen
        } else {
            // Near zenith/nadir: use azimuth directly to preserve smooth horizon orientation
            val azRad = toRadians(viewAzDeg)
            rx0 = cos(azRad)
            ry0 = -sin(azRad)
        }
        val right0 = doubleArrayOf(rx0, ry0, 0.0)
        // up0 = right0 x forward
        val up0 = doubleArrayOf(
            right0[1] * f[2] - right0[2] * f[1],
            right0[2] * f[0] - right0[0] * f[2],
            right0[0] * f[1] - right0[1] * f[0]
        )

        val rollRad = toRadians(viewRollDeg)
        val cosR = cos(rollRad)
        val sinR = sin(rollRad)

        val right = doubleArrayOf(
            right0[0] * cosR + up0[0] * sinR,
            right0[1] * cosR + up0[1] * sinR,
            right0[2] * cosR + up0[2] * sinR
        )
        val up = doubleArrayOf(
            -right0[0] * sinR + up0[0] * cosR,
            -right0[1] * sinR + up0[1] * cosR,
            -right0[2] * sinR + up0[2] * cosR
        )
        return CameraBasis(forward = f, right = right, up = up)
    }

    /**
     * Fast great-circle angular separation using precomputed unit vectors (zero trig on target).
     */
    fun angularSeparationUnitDeg(
        basisForward: DoubleArray,
        ux: Double,
        uy: Double,
        uz: Double
    ): Double {
        val dot = (basisForward[0] * ux + basisForward[1] * uy + basisForward[2] * uz).coerceIn(-1.0, 1.0)
        return toDegrees(acos(dot))
    }

    /**
     * Fast gnomonic projection from precomputed world ENU unit vector (zero sin/cos per point).
     */
    fun projectUnitVectorToScreen(
        ux: Double,
        uy: Double,
        uz: Double,
        basis: CameraBasis,
        focalLength: Double,
        halfW: Float,
        halfH: Float
    ): ScreenPoint? {
        val pz = ux * basis.forward[0] + uy * basis.forward[1] + uz * basis.forward[2]
        if (pz <= 0.08) return null

        val px = ux * basis.right[0] + uy * basis.right[1] + uz * basis.right[2]
        val py = ux * basis.up[0] + uy * basis.up[1] + uz * basis.up[2]

        val invPz = focalLength / pz
        return ScreenPoint(
            x = (halfW + px * invPz).toFloat(),
            y = (halfH - py * invPz).toFloat(),
            depth = pz
        )
    }

    /**
     * Projects a sky direction (targetAz, targetAlt) onto screen coordinates using gnomonic projection.
     * Returns null if the object is behind the camera hemisphere.
     */
    fun projectToScreen(
        targetAzDeg: Double,
        targetAltDeg: Double,
        basis: CameraBasis,
        fovVerticalDeg: Double,
        screenWidth: Float,
        screenHeight: Float
    ): ScreenPoint? {
        if (screenWidth <= 0f || screenHeight <= 0f) return null
        val v = horizontalToUnitVector(targetAzDeg, targetAltDeg)
        val focalLength = (screenHeight / 2.0) / tan(toRadians(fovVerticalDeg) / 2.0)
        return projectUnitVectorToScreen(
            ux = v[0],
            uy = v[1],
            uz = v[2],
            basis = basis,
            focalLength = focalLength,
            halfW = screenWidth / 2f,
            halfH = screenHeight / 2f
        )
    }

    /**
     * Computes 2D direction angle (in radians, 0 = right, PI/2 = down) from precomputed world ENU unit vector.
     */
    fun guidanceAngleUnitRad(
        ux: Double,
        uy: Double,
        uz: Double,
        basis: CameraBasis
    ): Double {
        val px = ux * basis.right[0] + uy * basis.right[1] + uz * basis.right[2]
        val py = ux * basis.up[0] + uy * basis.up[1] + uz * basis.up[2]
        return if (abs(px) < 1e-5 && abs(py) < 1e-5) {
            0.0 // Directly behind: prompt turn right
        } else {
            atan2(-py, px) // screen Y points down
        }
    }

    /**
     * Computes 2D direction angle (in radians, 0 = right, PI/2 = down) from screen center toward any target,
     * even if the target is currently behind the camera.
     */
    fun guidanceAngleRad(
        targetAzDeg: Double,
        targetAltDeg: Double,
        basis: CameraBasis
    ): Double {
        val v = horizontalToUnitVector(targetAzDeg, targetAltDeg)
        return guidanceAngleUnitRad(v[0], v[1], v[2], basis)
    }

    fun formatRa(raHours: Double): String {
        val norm = normalizeHours(raHours)
        val h = floor(norm).toInt()
        val minRem = (norm - h) * 60.0
        val m = floor(minRem).toInt()
        val s = ((minRem - m) * 60.0).toInt().coerceIn(0, 59)
        return "%02dh %02dm %02ds".format(h, m, s)
    }

    fun formatDec(decDeg: Double): String {
        val sign = if (decDeg >= 0.0) "+" else "-"
        val absDec = abs(decDeg)
        val d = floor(absDec).toInt()
        val minRem = (absDec - d) * 60.0
        val m = floor(minRem).toInt()
        val s = ((minRem - m) * 60.0).toInt().coerceIn(0, 59)
        return "%s%02d° %02d′ %02d″".format(sign, d, m, s)
    }

    fun compassCardinal(azDeg: Double): String {
        val norm = normalizeDegrees(azDeg)
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = ((norm + 22.5) / 45.0).toInt() % 8
        return dirs[idx]
    }

    fun formatAzimuth(azDeg: Double): String {
        val norm = normalizeDegrees(azDeg)
        return "%03d° %s".format(norm.toInt(), compassCardinal(norm))
    }

    fun formatLst(lstHours: Double): String {
        val norm = normalizeHours(lstHours)
        val h = floor(norm).toInt()
        val m = floor((norm - h) * 60.0).toInt()
        return "%02dh %02dm".format(h, m)
    }
}
