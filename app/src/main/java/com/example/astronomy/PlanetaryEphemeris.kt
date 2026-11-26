package com.example.astronomy

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class EphemerisResult(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: CelestialCategory,
    val raHours: Double,
    val decDeg: Double,
    val distanceAu: Double,
    val magnitude: Double,
    val tintColor: Color,
    val description: String,
    val isMoon: Boolean = false,
    val isSun: Boolean = false,
    val hasRings: Boolean = false,
    val moonPhaseInfo: MoonPhaseInfo? = null
)

/**
 * Computes real-time geocentric equatorial coordinates (RA, Dec) and apparent magnitudes
 * for the Sun, Moon, and major planets using JPL J2000 orbital elements & Meeus lunar series.
 */
object PlanetaryEphemeris {

    private data class OrbitalElements(
        val id: String,
        val name: String,
        val subtitle: String,
        val a: Double,       // semi-major axis (AU)
        val e: Double,       // eccentricity
        val i: Double,       // inclination (deg)
        val l: Double,       // mean longitude (deg)
        val wBar: Double,    // longitude of perihelion (deg)
        val omega: Double,   // longitude of ascending node (deg)
        val aDot: Double,
        val eDot: Double,
        val iDot: Double,
        val lDot: Double,    // deg / Julian century
        val wBarDot: Double,
        val omegaDot: Double,
        val h0: Double,      // absolute visual magnitude H
        val tint: Color,
        val hasRings: Boolean = false,
        val description: String
    )

    // JPL Standish 1800-2050 AD Keplerian elements (J2000 epoch)
    private val planetElements = listOf(
        OrbitalElements(
            id = "planet_mercury",
            name = "Mercury",
            subtitle = "Innermost Terrestrial Planet",
            a = 0.38709927, e = 0.20563593, i = 7.00497902,
            l = 252.25032350, wBar = 77.45779628, omega = 48.33076593,
            aDot = 0.00000037, eDot = 0.00001906, iDot = -0.00594749,
            lDot = 149472.67411175, wBarDot = 0.16047689, omegaDot = -0.12534081,
            h0 = -0.36, tint = Color(0xFFD0C9BE),
            description = "Swift inner world best spotted low near the western twilight or eastern dawn horizon."
        ),
        OrbitalElements(
            id = "planet_venus",
            name = "Venus",
            subtitle = "Evening & Morning Star",
            a = 0.72333566, e = 0.00677672, i = 3.39467605,
            l = 181.97909950, wBar = 131.60246718, omega = 76.67984255,
            aDot = 0.00000390, eDot = -0.00004107, iDot = -0.00078890,
            lDot = 58517.81538729, wBarDot = 0.00268329, omegaDot = -0.27769418,
            h0 = -4.40, tint = Color(0xFFFFF1C7),
            description = "Brightest planetary beacon in Earth's sky, shrouded in reflective sulfuric acid clouds."
        ),
        OrbitalElements(
            id = "planet_mars",
            name = "Mars",
            subtitle = "The Red Planet",
            a = 1.52371034, e = 0.09339410, i = 1.84969142,
            l = -4.55343205, wBar = -23.94362959, omega = 49.55953891,
            aDot = 0.00001847, eDot = 0.00007882, iDot = -0.00813131,
            lDot = 19140.30268499, wBarDot = 0.44441088, omegaDot = -0.29257343,
            h0 = -1.52, tint = Color(0xFFFF7A59),
            description = "Distinctive rust-ochre world; through small telescopes look for Syrtis Major and polar caps."
        ),
        OrbitalElements(
            id = "planet_jupiter",
            name = "Jupiter",
            subtitle = "Gas Giant & Galilean System",
            a = 5.20288700, e = 0.04838624, i = 1.30439695,
            l = 34.39644051, wBar = 14.72847983, omega = 100.47390909,
            aDot = -0.00011607, eDot = -0.00013253, iDot = -0.00183714,
            lDot = 3034.74612775, wBarDot = 0.21252668, omegaDot = 0.20469106,
            h0 = -9.40, tint = Color(0xFFF6D6A6),
            description = "Colossal gas giant; even binoculars reveal Io, Europa, Ganymede, and Callisto lined along its equator."
        ),
        OrbitalElements(
            id = "planet_saturn",
            name = "Saturn",
            subtitle = "Ringed Gas Giant",
            a = 9.53667594, e = 0.05386179, i = 2.48599187,
            l = 49.95424423, wBar = 92.59887831, omega = 113.66242448,
            aDot = -0.00125060, eDot = -0.00050991, iDot = 0.00193609,
            lDot = 1222.11384885, wBarDot = -0.41897216, omegaDot = -0.28867794,
            h0 = -8.88, tint = Color(0xFFEBD294), hasRings = true,
            description = "Jewel of the solar system; its icy A and B rings plus Titan are unmistakable in a small scope."
        ),
        OrbitalElements(
            id = "planet_uranus",
            name = "Uranus",
            subtitle = "Ice Giant",
            a = 19.18916464, e = 0.04725744, i = 0.77263783,
            l = 313.23810451, wBar = 170.95427630, omega = 74.01692503,
            aDot = -0.00196176, eDot = -0.00004397, iDot = -0.00242939,
            lDot = 428.48202785, wBarDot = 0.40805281, omegaDot = 0.04240589,
            h0 = -7.19, tint = Color(0xFF9BE7EC),
            description = "Pale cyan ice giant orbiting on its side; visible as a steady turquoise star in binoculars."
        ),
        OrbitalElements(
            id = "planet_neptune",
            name = "Neptune",
            subtitle = "Outer Ice Giant",
            a = 30.06992276, e = 0.00859048, i = 1.77004347,
            l = -55.12002969, wBar = 44.96476227, omega = 131.78422574,
            aDot = 0.00026291, eDot = 0.00005105, iDot = 0.00035372,
            lDot = 218.45945325, wBarDot = -0.32241464, omegaDot = -0.00508664,
            h0 = -6.87, tint = Color(0xFF7CA4FF),
            description = "Deep azure world at the frontier of the solar system; requires binoculars or a telescope to spot."
        )
    )

    private val earthElements = OrbitalElements(
        id = "earth", name = "Earth", subtitle = "",
        a = 1.00000261, e = 0.01671123, i = -0.00001531,
        l = 100.46457166, wBar = 102.93768193, omega = 0.0,
        aDot = 0.00000562, eDot = -0.00004392, iDot = -0.01294668,
        lDot = 35999.37244981, wBarDot = 0.32327364, omegaDot = 0.0,
        h0 = 0.0, tint = Color.White, description = ""
    )

    private fun heliocentricEcliptic(el: OrbitalElements, centuries: Double): DoubleArray {
        val a = el.a + el.aDot * centuries
        val e = el.e + el.eDot * centuries
        val i = AstroMath.toRadians(el.i + el.iDot * centuries)
        val l = AstroMath.normalizeDegrees(el.l + el.lDot * centuries)
        val wBar = AstroMath.normalizeDegrees(el.wBar + el.wBarDot * centuries)
        val omega = AstroMath.normalizeDegrees(el.omega + el.omegaDot * centuries)

        val w = AstroMath.toRadians(wBar - omega)
        val omegaRad = AstroMath.toRadians(omega)
        val mDeg = AstroMath.normalizeDegrees(l - wBar)
        val m = AstroMath.toRadians(if (mDeg > 180.0) mDeg - 360.0 else mDeg)

        // Solve Kepler's equation E - e*sin(E) = M via Newton-Raphson
        var eccAnomaly = m + e * sin(m)
        repeat(6) {
            val delta = (eccAnomaly - e * sin(eccAnomaly) - m) / (1.0 - e * cos(eccAnomaly))
            eccAnomaly -= delta
        }

        val xv = a * (cos(eccAnomaly) - e)
        val yv = a * sqrt(1.0 - e * e) * sin(eccAnomaly)

        val cosW = cos(w)
        val sinW = sin(w)
        val cosO = cos(omegaRad)
        val sinO = sin(omegaRad)
        val cosI = cos(i)
        val sinI = sin(i)

        val x = (cosO * cosW - sinO * sinW * cosI) * xv + (-cosO * sinW - sinO * cosW * cosI) * yv
        val y = (sinO * cosW + cosO * sinW * cosI) * xv + (-sinO * sinW + cosO * cosW * cosI) * yv
        val z = (sinW * sinI) * xv + (cosW * sinI) * yv
        return doubleArrayOf(x, y, z)
    }

    private fun eclipticToEquatorial(xEcl: Double, yEcl: Double, zEcl: Double, centuries: Double): EquatorialCoords {
        val oblDeg = 23.4392911 - 0.0130042 * centuries
        val obl = AstroMath.toRadians(oblDeg)
        val cosObl = cos(obl)
        val sinObl = sin(obl)

        val xEq = xEcl
        val yEq = yEcl * cosObl - zEcl * sinObl
        val zEq = yEcl * sinObl + zEcl * cosObl

        val raRad = atan2(yEq, xEq)
        val raHours = AstroMath.normalizeDegrees(AstroMath.toDegrees(raRad)) / 15.0
        val r = sqrt(xEq * xEq + yEq * yEq + zEq * zEq).coerceAtLeast(1e-9)
        val decDeg = AstroMath.toDegrees(asin((zEq / r).coerceIn(-1.0, 1.0)))
        return EquatorialCoords(raHours, decDeg)
    }

    fun computeAll(jd: Double): List<EphemerisResult> {
        val centuries = (jd - 2451545.0) / 36525.0
        val earthPos = heliocentricEcliptic(earthElements, centuries)

        // Sun: geocentric vector is -earthPos
        val sunEq = eclipticToEquatorial(-earthPos[0], -earthPos[1], -earthPos[2], centuries)
        val sunDist = sqrt(earthPos[0] * earthPos[0] + earthPos[1] * earthPos[1] + earthPos[2] * earthPos[2])
        val sunResult = EphemerisResult(
            id = "sun",
            name = "Sun",
            subtitle = "G2V Main-Sequence Star",
            category = CelestialCategory.SUN_MOON,
            raHours = sunEq.raHours,
            decDeg = sunEq.decDeg,
            distanceAu = sunDist,
            magnitude = -26.74,
            tintColor = Color(0xFFFFD86E),
            description = "Our local star. Never look directly at the Sun through unfiltered optics or binoculars.",
            isSun = true
        )

        // Moon (Meeus Ch. 47 simplified main terms + Sun elongation for phase)
        val moonResult = computeMoon(jd, centuries, sunEq)

        // Planets
        val planetResults = planetElements.map { el ->
            val pPos = heliocentricEcliptic(el, centuries)
            val gx = pPos[0] - earthPos[0]
            val gy = pPos[1] - earthPos[1]
            val gz = pPos[2] - earthPos[2]

            val rHelio = sqrt(pPos[0] * pPos[0] + pPos[1] * pPos[1] + pPos[2] * pPos[2]).coerceAtLeast(1e-6)
            val delta = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(1e-6)
            val rSun = sunDist.coerceAtLeast(1e-6)

            // Phase angle for visual magnitude approximation
            val cosPhase = ((rHelio * rHelio + delta * delta - rSun * rSun) / (2.0 * rHelio * delta)).coerceIn(-1.0, 1.0)
            val phaseDeg = AstroMath.toDegrees(acos(cosPhase))
            val mag = el.h0 + 5.0 * log10(rHelio * delta) + 0.014 * phaseDeg

            val eq = eclipticToEquatorial(gx, gy, gz, centuries)
            EphemerisResult(
                id = el.id,
                name = el.name,
                subtitle = el.subtitle,
                category = CelestialCategory.PLANET,
                raHours = eq.raHours,
                decDeg = eq.decDeg,
                distanceAu = delta,
                magnitude = (mag * 100.0).roundToInt() / 100.0,
                tintColor = el.tint,
                description = el.description,
                hasRings = el.hasRings
            )
        }

        return listOf(moonResult, sunResult) + planetResults
    }

    private fun computeMoon(jd: Double, t: Double, sunEq: EquatorialCoords): EphemerisResult {
        val d = jd - 2451545.0
        val lPrime = AstroMath.normalizeDegrees(218.3164477 + 13.17639648 * d) // Moon mean longitude
        val mSun = AstroMath.normalizeDegrees(357.5291092 + 0.98560028 * d)   // Sun mean anomaly
        val mMoon = AstroMath.normalizeDegrees(134.9633964 + 13.06499295 * d) // Moon mean anomaly
        val elong = AstroMath.normalizeDegrees(297.8501921 + 12.19074912 * d) // Mean elongation
        val f = AstroMath.normalizeDegrees(93.2720950 + 13.22935024 * d)      // Argument of latitude

        val mM = AstroMath.toRadians(mMoon)
        val mS = AstroMath.toRadians(mSun)
        val dRad = AstroMath.toRadians(elong)
        val fRad = AstroMath.toRadians(f)

        val lonDeg = lPrime +
            6.289 * sin(mM) +
            1.274 * sin(2 * dRad - mM) +
            0.658 * sin(2 * dRad) +
            0.214 * sin(2 * mM) -
            0.186 * sin(mS) -
            0.114 * sin(2 * fRad)

        val latDeg = 5.128 * sin(fRad) +
            0.280 * sin(mM + fRad) +
            0.277 * sin(mM - fRad) +
            0.173 * sin(2 * dRad - fRad)

        val distKm = 385001.0 -
            20905.0 * cos(mM) -
            3699.0 * cos(2 * dRad - mM) -
            2956.0 * cos(2 * dRad) -
            570.0 * cos(2 * mM)

        val lonRad = AstroMath.toRadians(lonDeg)
        val latRad = AstroMath.toRadians(latDeg)
        val xEcl = cos(latRad) * cos(lonRad)
        val yEcl = cos(latRad) * sin(lonRad)
        val zEcl = sin(latRad)

        val eq = eclipticToEquatorial(xEcl, yEcl, zEcl, t)

        // Phase angle & illumination
        val sunRaRad = AstroMath.toRadians(sunEq.raHours * 15.0)
        val sunDecRad = AstroMath.toRadians(sunEq.decDeg)
        val moonRaRad = AstroMath.toRadians(eq.raHours * 15.0)
        val moonDecRad = AstroMath.toRadians(eq.decDeg)

        val cosPsi = (sin(sunDecRad) * sin(moonDecRad) +
            cos(sunDecRad) * cos(moonDecRad) * cos(sunRaRad - moonRaRad)).coerceIn(-1.0, 1.0)
        val psiDeg = AstroMath.toDegrees(acos(cosPsi))
        val illumFraction = (1.0 - cos(AstroMath.toRadians(psiDeg))) / 2.0
        val illumPct = (illumFraction * 100.0).roundToInt().coerceIn(0, 100)

        val phaseAngle = AstroMath.normalizeDegrees(elong)
        val ageDays = (phaseAngle / 360.0) * 29.530588
        val phaseName = when {
            illumPct <= 3 -> "New Moon"
            phaseAngle < 85.0 -> "Waxing Crescent"
            phaseAngle < 95.0 -> "First Quarter"
            phaseAngle < 174.0 -> "Waxing Gibbous"
            illumPct >= 97 -> "Full Moon"
            phaseAngle < 265.0 -> "Waning Gibbous"
            phaseAngle < 275.0 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        val moonMag = -12.7 + 0.026 * abs(180.0 - psiDeg) + 4e-9 * Math.pow(abs(180.0 - psiDeg), 4.0)

        return EphemerisResult(
            id = "moon",
            name = "Moon",
            subtitle = "$phaseName • $illumPct% Lit",
            category = CelestialCategory.SUN_MOON,
            raHours = eq.raHours,
            decDeg = eq.decDeg,
            distanceAu = distKm / 149_597_870.7,
            magnitude = (moonMag * 10.0).roundToInt() / 10.0,
            tintColor = Color(0xFFF7F4E8),
            description = "Earth's natural satellite (${distKm.roundToInt()} km away). Best lunar crater shadows appear along the terminator during crescent and quarter phases.",
            isMoon = true,
            moonPhaseInfo = MoonPhaseInfo(
                illuminationPercent = illumPct,
                phaseName = phaseName,
                ageDays = (ageDays * 10.0).roundToInt() / 10.0,
                phaseAngleDeg = phaseAngle
            )
        )
    }

    private fun acos(x: Double): Double = kotlin.math.acos(x)
}
