package com.example.astronomy

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

data class SkySnapshot(
    val epochMillis: Long,
    val julianDate: Double,
    val lstHours: Double,
    val observer: ObserverLocation,
    val moonPhase: MoonPhaseInfo,
    val allObjects: List<ProjectedCelestialObject>,
    val constellations: List<ProjectedConstellation>,
    val eclipticPoints: List<HorizontalCoords>,
    val activeTrajectoryPoints: List<HorizontalCoords> = emptyList(),
    val activeTrajectoryLabel: String? = null
) {
    val objectById: Map<String, ProjectedCelestialObject> = allObjects.associateBy { it.id }

    val visiblePlanets: List<ProjectedCelestialObject>
        get() = allObjects.filter { it.category == CelestialCategory.PLANET && it.isAboveHorizon }
            .sortedByDescending { it.altitudeDeg }

    val allPlanets: List<ProjectedCelestialObject>
        get() = allObjects.filter { it.category == CelestialCategory.PLANET }
            .sortedByDescending { it.altitudeDeg }

    val moon: ProjectedCelestialObject?
        get() = allObjects.firstOrNull { it.isMoon }

    val overheadSatellites: List<ProjectedCelestialObject>
        get() = allObjects.filter { it.category == CelestialCategory.SATELLITE && it.isAboveHorizon }
            .sortedByDescending { it.altitudeDeg }
}

object SkyEngine {

    val presetLocations: List<ObserverLocation> = listOf(
        ObserverLocation("sf", "San Francisco, US", 37.7749, -122.4194),
        ObserverLocation("mauna_kea", "Mauna Kea, HI", 19.8207, -155.4681),
        ObserverLocation("atacama", "Atacama Desert, CL", -23.0234, -67.7538),
        ObserverLocation("greenwich", "Greenwich, UK", 51.4769, -0.0005),
        ObserverLocation("tokyo", "Tokyo, JP", 35.6762, 139.6503),
        ObserverLocation("sydney", "Sydney, AU", -33.8688, 151.2093)
    )

    fun computeSnapshot(
        observer: ObserverLocation,
        epochMillis: Long,
        satelliteElements: List<OmmGpElement> = emptyList(),
        activePassTrajectory: List<HorizontalCoords> = emptyList(),
        activeTrajectoryLabel: String? = null
    ): SkySnapshot {
        val jd = AstroMath.toJulianDate(epochMillis)
        val lst = AstroMath.localSiderealTimeHours(jd, observer.longitudeDeg)

        // 1. Planets, Sun, Moon
        val ephemeris = PlanetaryEphemeris.computeAll(jd)
        val moonPhase = ephemeris.firstOrNull { it.isMoon }?.moonPhaseInfo
            ?: MoonPhaseInfo(50, "First Quarter", 7.4, 90.0)

        val solarObjects = ephemeris.map { ep ->
            val horiz = AstroMath.equatorialToHorizontal(ep.raHours, ep.decDeg, observer.latitudeDeg, lst)
            val distText = if (ep.isMoon) {
                val km = (ep.distanceAu * 149_597_870.7).toInt()
                "%,d km".format(km)
            } else {
                "%.2f AU".format(ep.distanceAu)
            }
            val detail1 = if (ep.isMoon && ep.moonPhaseInfo != null) {
                "${ep.moonPhaseInfo.phaseName} (${ep.moonPhaseInfo.illuminationPercent}%)"
            } else {
                "Mag %+.1f".format(ep.magnitude)
            }
            val detail2 = "Dist $distText"
            ProjectedCelestialObject(
                id = ep.id,
                name = ep.name,
                subtitle = ep.subtitle,
                category = ep.category,
                raHours = ep.raHours,
                decDeg = ep.decDeg,
                azimuthDeg = horiz.azimuthDeg,
                altitudeDeg = horiz.altitudeDeg,
                magnitude = ep.magnitude,
                distanceText = distText,
                constellationName = nearestConstellationName(ep.raHours, ep.decDeg),
                detailPrimary = detail1,
                detailSecondary = detail2,
                description = ep.description,
                tintColor = ep.tintColor,
                isMoon = ep.isMoon,
                isSun = ep.isSun,
                hasRings = ep.hasRings,
                moonPhaseInfo = ep.moonPhaseInfo,
                unitX = horiz.unitX,
                unitY = horiz.unitY,
                unitZ = horiz.unitZ
            )
        }

        // 2. Live Satellites from real NORAD GP elements
        val sunUnit = SatellitePropagator.sunEciDirectionUnit(jd)
        val satObjects = satelliteElements.map { el ->
            val pos = SatellitePropagator.propagatePosition(el, observer, epochMillis, sunUnit)
            val vec = AstroMath.horizontalToUnitVector(pos.azimuthDeg, pos.altitudeDeg)
            val raDecApprox = horizontalToApproxRaDec(pos.azimuthDeg, pos.altitudeDeg, observer.latitudeDeg, lst)
            val sunlitLabel = if (pos.isSunlit) "Sunlit" else "In Shadow"
            ProjectedCelestialObject(
                id = "sat_${el.noradCatId}",
                name = pos.name,
                subtitle = "NORAD #${el.noradCatId} • $sunlitLabel",
                category = CelestialCategory.SATELLITE,
                raHours = raDecApprox.raHours,
                decDeg = raDecApprox.decDeg,
                azimuthDeg = pos.azimuthDeg,
                altitudeDeg = pos.altitudeDeg,
                magnitude = if (pos.noradId == 25544) -2.5 else 2.2,
                distanceText = "%,.0f km range".format(pos.rangeKm),
                constellationName = "Orbit ${"%.0f".format(pos.orbitAltitudeKm)} km",
                detailPrimary = "Alt ${"%.0f".format(pos.orbitAltitudeKm)} km • ${"%.2f".format(pos.velocityKmS)} km/s",
                detailSecondary = "$sunlitLabel • ${"%.0f".format(pos.rangeKm)} km",
                description = "Live orbital pass propagated from CelesTrak NORAD GP elements (inclination ${"%.1f°".format(el.inclinationDeg)}).",
                tintColor = Color(0xFF5CE1E6),
                unitX = vec[0],
                unitY = vec[1],
                unitZ = vec[2]
            )
        }

        // 3. Stars
        val starHorizontalMap = HashMap<String, HorizontalCoords>(CelestialCatalog.stars.size)
        val starObjects = CelestialCatalog.stars.map { star ->
            val horiz = AstroMath.equatorialToHorizontal(star.raHours, star.decDeg, observer.latitudeDeg, lst)
            starHorizontalMap[star.id] = horiz
            val constName = CelestialCatalog.constellationById[star.constellationId]?.name ?: "Sky"
            ProjectedCelestialObject(
                id = "star_${star.id}",
                name = star.name,
                subtitle = "${star.bayer} • $constName",
                category = CelestialCategory.STAR,
                raHours = star.raHours,
                decDeg = star.decDeg,
                azimuthDeg = horiz.azimuthDeg,
                altitudeDeg = horiz.altitudeDeg,
                magnitude = star.magnitude,
                distanceText = "%.0f ly".format(star.distanceLy),
                constellationName = constName,
                detailPrimary = star.spectralClass.label,
                detailSecondary = "Mag %+.2f".format(star.magnitude),
                description = star.description,
                tintColor = star.spectralClass.color,
                unitX = horiz.unitX,
                unitY = horiz.unitY,
                unitZ = horiz.unitZ
            )
        }

        // 4. Deep-Sky Objects
        val dsoObjects = CelestialCatalog.deepSkyObjects.map { dso ->
            val horiz = AstroMath.equatorialToHorizontal(dso.raHours, dso.decDeg, observer.latitudeDeg, lst)
            val constName = CelestialCatalog.constellationById[dso.constellationId]?.name ?: "Sky"
            ProjectedCelestialObject(
                id = dso.id,
                name = "${dso.catalogCode} ${dso.name}",
                subtitle = "${dso.objectType} in $constName",
                category = CelestialCategory.DEEP_SKY,
                raHours = dso.raHours,
                decDeg = dso.decDeg,
                azimuthDeg = horiz.azimuthDeg,
                altitudeDeg = horiz.altitudeDeg,
                magnitude = dso.magnitude,
                distanceText = dso.distanceText,
                constellationName = constName,
                detailPrimary = dso.objectType,
                detailSecondary = "Size ${dso.angularSizeArcmin.toInt()}′ • Mag %.1f".format(dso.magnitude),
                description = dso.viewingTip,
                tintColor = Color(0xFFB39DFF),
                unitX = horiz.unitX,
                unitY = horiz.unitY,
                unitZ = horiz.unitZ
            )
        }

        // 5. Constellations
        val projectedConstellations = CelestialCatalog.constellations.map { const ->
            val centerHoriz = AstroMath.equatorialToHorizontal(
                const.centerRaHours,
                const.centerDecDeg,
                observer.latitudeDeg,
                lst
            )
            val nodes = mutableMapOf<String, ProjectedStarNode>()
            for ((a, b) in const.edges) {
                CelestialCatalog.starById[a]?.let { st ->
                    val h = starHorizontalMap[a] ?: AstroMath.equatorialToHorizontal(st.raHours, st.decDeg, observer.latitudeDeg, lst)
                    nodes[a] = ProjectedStarNode(st, h.azimuthDeg, h.altitudeDeg, h.unitX, h.unitY, h.unitZ)
                }
                CelestialCatalog.starById[b]?.let { st ->
                    val h = starHorizontalMap[b] ?: AstroMath.equatorialToHorizontal(st.raHours, st.decDeg, observer.latitudeDeg, lst)
                    nodes[b] = ProjectedStarNode(st, h.azimuthDeg, h.altitudeDeg, h.unitX, h.unitY, h.unitZ)
                }
            }
            ProjectedConstellation(
                record = const,
                centerAzimuthDeg = centerHoriz.azimuthDeg,
                centerAltitudeDeg = centerHoriz.altitudeDeg,
                starNodes = nodes,
                centerUnitX = centerHoriz.unitX,
                centerUnitY = centerHoriz.unitY,
                centerUnitZ = centerHoriz.unitZ
            )
        }

        val constellationObjects = projectedConstellations.map { pc ->
            ProjectedCelestialObject(
                id = "const_${pc.record.id}",
                name = pc.record.name,
                subtitle = "Constellation (${pc.record.abbreviation}) • ${pc.record.bestSeason}",
                category = CelestialCategory.CONSTELLATION,
                raHours = pc.record.centerRaHours,
                decDeg = pc.record.centerDecDeg,
                azimuthDeg = pc.centerAzimuthDeg,
                altitudeDeg = pc.centerAltitudeDeg,
                magnitude = 2.0,
                distanceText = "${pc.starNodes.size} key stars",
                constellationName = pc.record.genitive,
                detailPrimary = pc.record.bestSeason,
                detailSecondary = "IAU ${pc.record.abbreviation}",
                description = pc.record.mythology,
                tintColor = Color(0xFF7BA7FF),
                unitX = pc.centerUnitX,
                unitY = pc.centerUnitY,
                unitZ = pc.centerUnitZ
            )
        }

        // 6. Ecliptic curve
        val obliquity = AstroMath.toRadians(23.4393)
        val eclipticPoints = (0 until 36).map { idx ->
            val lambda = AstroMath.toRadians(idx * 10.0)
            val sinDec = kotlin.math.sin(obliquity) * kotlin.math.sin(lambda)
            val decDeg = AstroMath.toDegrees(kotlin.math.asin(sinDec))
            val raRad = kotlin.math.atan2(
                kotlin.math.cos(obliquity) * kotlin.math.sin(lambda),
                kotlin.math.cos(lambda)
            )
            val raHours = AstroMath.normalizeDegrees(AstroMath.toDegrees(raRad)) / 15.0
            AstroMath.equatorialToHorizontal(raHours, decDeg, observer.latitudeDeg, lst)
        }

        return SkySnapshot(
            epochMillis = epochMillis,
            julianDate = jd,
            lstHours = lst,
            observer = observer,
            moonPhase = moonPhase,
            allObjects = solarObjects + satObjects + starObjects + dsoObjects + constellationObjects,
            constellations = projectedConstellations,
            eclipticPoints = eclipticPoints,
            activeTrajectoryPoints = activePassTrajectory,
            activeTrajectoryLabel = activeTrajectoryLabel
        )
    }

    private fun horizontalToApproxRaDec(
        azDeg: Double,
        altDeg: Double,
        latDeg: Double,
        lstHours: Double
    ): EquatorialCoords {
        val az = AstroMath.toRadians(azDeg)
        val alt = AstroMath.toRadians(altDeg)
        val lat = AstroMath.toRadians(latDeg)
        val sinDec = kotlin.math.sin(alt) * kotlin.math.sin(lat) +
            kotlin.math.cos(alt) * kotlin.math.cos(lat) * kotlin.math.cos(az)
        val decRad = kotlin.math.asin(sinDec.coerceIn(-1.0, 1.0))
        val cosDec = kotlin.math.cos(decRad).coerceAtLeast(1e-6)
        val sinHa = -kotlin.math.cos(alt) * kotlin.math.sin(az) / cosDec
        val cosHa = (kotlin.math.sin(alt) - kotlin.math.sin(decRad) * kotlin.math.sin(lat)) / (cosDec * kotlin.math.cos(lat).coerceAtLeast(1e-6))
        val haHours = AstroMath.normalizeDegrees(AstroMath.toDegrees(kotlin.math.atan2(sinHa, cosHa))) / 15.0
        return EquatorialCoords(
            raHours = AstroMath.normalizeHours(lstHours - haHours),
            decDeg = AstroMath.toDegrees(decRad)
        )
    }

    private fun nearestConstellationName(raHours: Double, decDeg: Double): String {
        var bestName = "Ecliptic"
        var bestScore = Double.MAX_VALUE
        for (c in CelestialCatalog.constellations) {
            var dRa = abs(raHours - c.centerRaHours)
            if (dRa > 12.0) dRa = 24.0 - dRa
            val dDec = abs(decDeg - c.centerDecDeg) / 15.0
            val score = dRa * dRa + dDec * dDec
            if (score < bestScore) {
                bestScore = score
                bestName = c.name
            }
        }
        return bestName
    }
}
