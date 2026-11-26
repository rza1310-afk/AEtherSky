package com.example.astronomy

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Keplerian orbital propagator with J2 secular perturbations for LEO/MEO satellites
 * using CelesTrak OMM/GP elements. Computes real-time topocentric Azimuth/Altitude,
 * Earth-shadow sunlight visibility, and 24-hour pass predictions for any GPS site.
 */
object SatellitePropagator {

    private const val MU_EARTH_KM3_S2 = 398600.4418
    private const val RE_KM = 6378.137
    private const val J2 = 1.08262668e-3
    private const val TWO_PI = 2.0 * PI
    private const val SECONDS_PER_DAY = 86400.0

    private class PreparedElement(val element: OmmGpElement) {
        val name: String = element.objectName.trim()
        val epochMs: Long = parseEpochMillisUtc(element.epoch)
        val e: Double = element.eccentricity.coerceIn(0.0, 0.95)
        val sqrtOneMinusESq: Double = sqrt(1.0 - e * e)
        val incRad: Double = AstroMath.toRadians(element.inclinationDeg)
        val cosInc: Double = cos(incRad)
        val sinInc: Double = sin(incRad)
        val n0RevPerDay: Double = element.meanMotion.coerceAtLeast(0.1)
        val n0RadPerSec: Double = n0RevPerDay * TWO_PI / SECONDS_PER_DAY
        val nDotRadPerSec2: Double = element.meanMotionDot * TWO_PI / (SECONDS_PER_DAY * SECONDS_PER_DAY)
        val a0Km: Double = (MU_EARTH_KM3_S2 / (n0RadPerSec * n0RadPerSec)).pow(1.0 / 3.0)
        val p0Km: Double = a0Km * (1.0 - e * e)
        val j2Base: Double = (RE_KM / p0Km).pow(2.0) * n0RadPerSec
        val raanDot: Double = -1.5 * J2 * j2Base * cosInc
        val argPerigeeDot: Double = 0.75 * J2 * j2Base * (5.0 * cosInc * cosInc - 1.0)
        val raan0Rad: Double = AstroMath.toRadians(element.raanDeg)
        val argP0Rad: Double = AstroMath.toRadians(element.argPericenterDeg)
        val m0Rad: Double = AstroMath.toRadians(element.meanAnomalyDeg)
    }

    fun parseEpochMillisUtc(isoEpoch: String): Long {
        return try {
            val parts = isoEpoch.trim().split("T", " ")
            val dateParts = parts[0].split("-")
            val timePart = parts.getOrElse(1) { "00:00:00" }.substringBefore("Z")
            val timeSecAndFrac = timePart.split(".")
            val hms = timeSecAndFrac[0].split(":")
            val fracMs = timeSecAndFrac.getOrNull(1)?.take(3)?.padEnd(3, '0')?.toIntOrNull() ?: 0

            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.clear()
            cal.set(
                dateParts[0].toInt(),
                dateParts[1].toInt() - 1,
                dateParts[2].toInt(),
                hms[0].toInt(),
                hms[1].toInt(),
                hms[2].toInt()
            )
            cal.set(Calendar.MILLISECOND, fracMs)
            cal.timeInMillis
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun propagatePosition(
        element: OmmGpElement,
        observer: ObserverLocation,
        targetEpochMs: Long,
        sunEciUnit: DoubleArray? = null
    ): SatelliteLivePosition {
        return propagatePrepared(
            prep = PreparedElement(element),
            observerLatRad = AstroMath.toRadians(observer.latitudeDeg),
            observerLonDeg = observer.longitudeDeg,
            targetEpochMs = targetEpochMs,
            sunEciUnit = sunEciUnit
        )
    }

    private fun propagatePrepared(
        prep: PreparedElement,
        observerLatRad: Double,
        observerLonDeg: Double,
        targetEpochMs: Long,
        sunEciUnit: DoubleArray? = null
    ): SatelliteLivePosition {
        val dtSec = (targetEpochMs - prep.epochMs) / 1000.0
        val dtDays = dtSec / SECONDS_PER_DAY

        val e = prep.e
        val nCurrentRevPerDay = (prep.n0RevPerDay + prep.element.meanMotionDot * dtDays).coerceAtLeast(0.1)
        val nRadPerSec = nCurrentRevPerDay * TWO_PI / SECONDS_PER_DAY
        val aKm = (MU_EARTH_KM3_S2 / (nRadPerSec * nRadPerSec)).pow(1.0 / 3.0)

        val raanRad = prep.raan0Rad + prep.raanDot * dtSec
        val argPRad = prep.argP0Rad + prep.argPerigeeDot * dtSec

        var mRad = (prep.m0Rad + prep.n0RadPerSec * dtSec + 0.5 * prep.nDotRadPerSec2 * dtSec * dtSec) % TWO_PI
        if (mRad < 0) mRad += TWO_PI

        var eccAnomaly = mRad + e * sin(mRad)
        repeat(5) {
            val f = eccAnomaly - e * sin(eccAnomaly) - mRad
            val fPrime = 1.0 - e * cos(eccAnomaly)
            eccAnomaly -= f / fPrime.coerceAtLeast(1e-8)
        }

        val cosE = cos(eccAnomaly)
        val sinE = sin(eccAnomaly)
        val rKm = aKm * (1.0 - e * cosE)
        val nu = atan2(prep.sqrtOneMinusESq * sinE, cosE - e)

        val u = argPRad + nu
        val cosO = cos(raanRad)
        val sinO = sin(raanRad)
        val cosU = cos(u)
        val sinU = sin(u)

        val xEci = rKm * (cosO * cosU - sinO * sinU * prep.cosInc)
        val yEci = rKm * (sinO * cosU + cosO * sinU * prep.cosInc)
        val zEci = rKm * (sinU * prep.sinInc)

        val jd = AstroMath.toJulianDate(targetEpochMs)
        val lstRad = AstroMath.toRadians(AstroMath.localSiderealTimeHours(jd, observerLonDeg) * 15.0)
        val cosLat = cos(observerLatRad)
        val sinLat = sin(observerLatRad)
        val cosLst = cos(lstRad)
        val sinLst = sin(lstRad)

        val obsX = RE_KM * cosLat * cosLst
        val obsY = RE_KM * cosLat * sinLst
        val obsZ = RE_KM * sinLat

        val rx = xEci - obsX
        val ry = yEci - obsY
        val rz = zEci - obsZ

        val topS = sinLat * cosLst * rx + sinLat * sinLst * ry - cosLat * rz
        val topE = -sinLst * rx + cosLst * ry
        val topZ = cosLat * cosLst * rx + cosLat * sinLst * ry + sinLat * rz

        val rangeKm = sqrt(topS * topS + topE * topE + topZ * topZ).coerceAtLeast(1e-4)
        val altDeg = AstroMath.toDegrees(asin((topZ / rangeKm).coerceIn(-1.0, 1.0)))
        val azDeg = AstroMath.normalizeDegrees(AstroMath.toDegrees(atan2(topE, -topS)))

        val velocityKmS = sqrt(MU_EARTH_KM3_S2 * (2.0 / rKm - 1.0 / aKm).coerceAtLeast(0.0))

        val sunUnit = sunEciUnit ?: sunEciDirectionUnit(jd)
        val dotSun = xEci * sunUnit[0] + yEci * sunUnit[1] + zEci * sunUnit[2]
        val isSunlit = if (dotSun >= 0.0) {
            true
        } else {
            val perpSq = (xEci * xEci + yEci * yEci + zEci * zEci) - dotSun * dotSun
            perpSq > (RE_KM * RE_KM)
        }

        return SatelliteLivePosition(
            noradId = prep.element.noradCatId,
            name = prep.name,
            azimuthDeg = azDeg,
            altitudeDeg = altDeg,
            rangeKm = rangeKm,
            orbitAltitudeKm = (rKm - RE_KM).coerceAtLeast(0.0),
            velocityKmS = velocityKmS,
            isSunlit = isSunlit
        )
    }

    fun predictPasses(
        elements: List<OmmGpElement>,
        group: SatelliteGroup,
        observer: ObserverLocation,
        startEpochMs: Long,
        hoursAhead: Int = 24,
        minPeakAltitudeDeg: Double = 10.0,
        maxPasses: Int = 40
    ): List<SatellitePassPrediction> {
        val stepMs = 30_000L
        val endEpochMs = startEpochMs + hoursAhead * 3_600_000L
        val allPasses = mutableListOf<SatellitePassPrediction>()

        val obsLatRad = AstroMath.toRadians(observer.latitudeDeg)
        val obsLonDeg = observer.longitudeDeg
        val midSunUnit = sunEciDirectionUnit(AstroMath.toJulianDate(startEpochMs + (hoursAhead * 1_800_000L)))

        for (el in elements) {
            val prep = PreparedElement(el)
            var inPass = false
            var riseMs = startEpochMs
            var riseAz = 0.0
            var peakMs = startEpochMs
            var peakAlt = -90.0
            var peakAz = 0.0
            var peakSunlit = false
            val trajectory = mutableListOf<HorizontalCoords>()

            var t = startEpochMs
            while (t <= endEpochMs) {
                val pos = propagatePrepared(prep, obsLatRad, obsLonDeg, t, midSunUnit)
                if (pos.altitudeDeg >= 0.0) {
                    if (!inPass) {
                        inPass = true
                        var refinedRiseMs = t
                        var refinedRiseAz = pos.azimuthDeg
                        if (t > startEpochMs) {
                            for (back in 1..5) {
                                val probeT = t - back * 5_000L
                                val probe = propagatePrepared(prep, obsLatRad, obsLonDeg, probeT, midSunUnit)
                                if (probe.altitudeDeg >= 0.0) {
                                    refinedRiseMs = probeT
                                    refinedRiseAz = probe.azimuthDeg
                                } else {
                                    break
                                }
                            }
                        }
                        riseMs = refinedRiseMs
                        riseAz = refinedRiseAz
                        peakMs = t
                        peakAlt = pos.altitudeDeg
                        peakAz = pos.azimuthDeg
                        peakSunlit = pos.isSunlit
                        trajectory.clear()
                    }
                    val altR = AstroMath.toRadians(pos.altitudeDeg)
                    val azR = AstroMath.toRadians(pos.azimuthDeg)
                    val cosAlt = cos(altR)
                    trajectory.add(
                        HorizontalCoords(
                            azimuthDeg = pos.azimuthDeg,
                            altitudeDeg = pos.altitudeDeg,
                            unitX = cosAlt * sin(azR),
                            unitY = cosAlt * cos(azR),
                            unitZ = sin(altR)
                        )
                    )
                    if (pos.altitudeDeg > peakAlt) {
                        peakAlt = pos.altitudeDeg
                        peakAz = pos.azimuthDeg
                        peakMs = t
                        peakSunlit = pos.isSunlit
                    }
                } else if (inPass) {
                    inPass = false
                    var refinedSetMs = t
                    var refinedSetAz = pos.azimuthDeg
                    for (back in 1..5) {
                        val probeT = t - back * 5_000L
                        val probe = propagatePrepared(prep, obsLatRad, obsLonDeg, probeT, midSunUnit)
                        if (probe.altitudeDeg >= 0.0) {
                            refinedSetMs = probeT
                            refinedSetAz = probe.azimuthDeg
                            break
                        }
                    }

                    if (peakAlt >= minPeakAltitudeDeg && trajectory.size >= 2) {
                        val sunAltAtPeak = computeSunAltitudeDeg(observer, peakMs)
                        val visible = peakSunlit && sunAltAtPeak < -3.0
                        allPasses.add(
                            SatellitePassPrediction(
                                id = "${el.noradCatId}_$riseMs",
                                noradId = el.noradCatId,
                                name = prep.name,
                                group = group,
                                riseEpochMs = riseMs,
                                peakEpochMs = peakMs,
                                setEpochMs = refinedSetMs,
                                riseAzimuthDeg = riseAz,
                                peakAzimuthDeg = peakAz,
                                setAzimuthDeg = refinedSetAz,
                                maxAltitudeDeg = peakAlt,
                                isVisiblePass = visible,
                                trajectoryPoints = trajectory.toList()
                            )
                        )
                    }
                }
                t += stepMs
            }

            if (inPass && peakAlt >= minPeakAltitudeDeg && trajectory.size >= 2) {
                val sunAltAtPeak = computeSunAltitudeDeg(observer, peakMs)
                val visible = peakSunlit && sunAltAtPeak < -3.0
                allPasses.add(
                    SatellitePassPrediction(
                        id = "${el.noradCatId}_$riseMs",
                        noradId = el.noradCatId,
                        name = prep.name,
                        group = group,
                        riseEpochMs = riseMs,
                        peakEpochMs = peakMs,
                        setEpochMs = endEpochMs,
                        riseAzimuthDeg = riseAz,
                        peakAzimuthDeg = peakAz,
                        setAzimuthDeg = trajectory.last().azimuthDeg,
                        maxAltitudeDeg = peakAlt,
                        isVisiblePass = visible,
                        trajectoryPoints = trajectory.toList()
                    )
                )
            }
        }

        return allPasses
            .sortedWith(
                compareByDescending<SatellitePassPrediction> { it.isActiveAt(startEpochMs) }
                    .thenBy { it.riseEpochMs }
            )
            .take(maxPasses)
    }

    private fun computeSunAltitudeDeg(observer: ObserverLocation, epochMs: Long): Double {
        val jd = AstroMath.toJulianDate(epochMs)
        val n = jd - 2451545.0
        val lDeg = AstroMath.normalizeDegrees(280.460 + 0.9856474 * n)
        val gRad = AstroMath.toRadians(AstroMath.normalizeDegrees(357.528 + 0.9856003 * n))
        val lambdaRad = AstroMath.toRadians(lDeg + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad))
        val epsRad = AstroMath.toRadians(23.439 - 0.0000004 * n)
        val decDeg = AstroMath.toDegrees(asin(sin(epsRad) * sin(lambdaRad)))
        val raHours = AstroMath.normalizeDegrees(
            AstroMath.toDegrees(atan2(cos(epsRad) * sin(lambdaRad), cos(lambdaRad)))
        ) / 15.0
        val lst = AstroMath.localSiderealTimeHours(jd, observer.longitudeDeg)
        return AstroMath.equatorialToHorizontal(raHours, decDeg, observer.latitudeDeg, lst).altitudeDeg
    }

    fun sunEciDirectionUnit(jd: Double): DoubleArray {
        val n = jd - 2451545.0
        val lDeg = AstroMath.normalizeDegrees(280.460 + 0.9856474 * n)
        val gRad = AstroMath.toRadians(AstroMath.normalizeDegrees(357.528 + 0.9856003 * n))
        val lambdaRad = AstroMath.toRadians(lDeg + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad))
        val epsRad = AstroMath.toRadians(23.439 - 0.0000004 * n)
        return doubleArrayOf(
            cos(lambdaRad),
            cos(epsRad) * sin(lambdaRad),
            sin(epsRad) * sin(lambdaRad)
        )
    }
}
