package com.example

import com.example.astronomy.AstroMath
import com.example.astronomy.CelestialCatalog
import com.example.astronomy.ObserverLocation
import com.example.astronomy.PlanetaryEphemeris
import com.example.astronomy.SkyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AstroEngineTest {

    @Test
    fun `julian date at J2000 epoch matches 2451545_0`() {
        // 2000-01-01T12:00:00Z = 946728000000L ms
        val jd = AstroMath.toJulianDate(946_728_000_000L)
        assertEquals(2451545.0, jd, 1e-6)
    }

    @Test
    fun `polaris altitude approximates observer latitude in northern hemisphere`() {
        val lat = 37.7749
        val polaris = CelestialCatalog.starById.getValue("polaris")
        val lst = 6.5
        val horiz = AstroMath.equatorialToHorizontal(
            raHours = polaris.raHours,
            decDeg = polaris.decDeg,
            latitudeDeg = lat,
            lstHours = lst
        )
        assertTrue(
            "Polaris altitude (${horiz.altitudeDeg}) should be within 1.5 deg of latitude $lat",
            abs(horiz.altitudeDeg - lat) < 1.5
        )
        assertTrue(
            "Polaris azimuth (${horiz.azimuthDeg}) should be near North (0/360)",
            horiz.azimuthDeg < 2.0 || horiz.azimuthDeg > 358.0
        )
    }

    @Test
    fun `gnomonic projection centers target when camera aims directly at it`() {
        val basis = AstroMath.buildCameraBasis(viewAzDeg = 145.0, viewAltDeg = 42.0, viewRollDeg = 0.0)
        val pt = AstroMath.projectToScreen(
            targetAzDeg = 145.0,
            targetAltDeg = 42.0,
            basis = basis,
            fovVerticalDeg = 60.0,
            screenWidth = 1080f,
            screenHeight = 2400f
        )
        assertNotNull(pt)
        assertEquals(540f, pt!!.x, 0.5f)
        assertEquals(1200f, pt.y, 0.5f)
    }

    @Test
    fun `gnomonic projection returns null for object behind camera`() {
        val basis = AstroMath.buildCameraBasis(viewAzDeg = 0.0, viewAltDeg = 15.0, viewRollDeg = 0.0)
        val pt = AstroMath.projectToScreen(
            targetAzDeg = 180.0,
            targetAltDeg = 15.0,
            basis = basis,
            fovVerticalDeg = 60.0,
            screenWidth = 1080f,
            screenHeight = 2400f
        )
        assertNull(pt)
    }

    @Test
    fun `every constellation edge references valid star id in catalog`() {
        for (constellation in CelestialCatalog.constellations) {
            for ((a, b) in constellation.edges) {
                assertNotNull("Missing star $a in ${constellation.name}", CelestialCatalog.starById[a])
                assertNotNull("Missing star $b in ${constellation.name}", CelestialCatalog.starById[b])
            }
        }
    }

    @Test
    fun `planetary ephemeris and sky snapshot compute valid coordinates`() {
        val observer = ObserverLocation("sf", "San Francisco", 37.7749, -122.4194)
        val snapshot = SkyEngine.computeSnapshot(observer, System.currentTimeMillis())
        val planets = snapshot.allPlanets
        assertEquals(7, planets.size)
        for (p in planets) {
            assertTrue(p.azimuthDeg in 0.0..360.0)
            assertTrue(p.altitudeDeg in -90.0..90.0)
        }
        val moonPhase = snapshot.moonPhase
        assertTrue(moonPhase.illuminationPercent in 0..100)
        assertTrue(PlanetaryEphemeris.computeAll(snapshot.julianDate).size == 9)
    }

    @Test
    fun `dead reckoning displacement shifts latitude and longitude accurately`() {
        val anchorLat = 3.1390 // Kuala Lumpur area
        val anchorLon = 101.6869
        // Walking 111.32m north ~ +0.001 deg latitude
        val (lat1, lon1) = com.example.sensors.DeadReckoningTracker.applyDisplacement(
            anchorLatDeg = anchorLat,
            anchorLonDeg = anchorLon,
            northMeters = 111.32,
            eastMeters = 0.0
        )
        assertEquals(anchorLat + 0.001, lat1, 1e-4)
        assertEquals(anchorLon, lon1, 1e-6)

        val formatted = com.example.sensors.LocationRepository.formatObserverLocation(lat1, lon1, "Standing Here")
        assertTrue(formatted.name.startsWith("Standing Here"))
        assertTrue(formatted.isGps)
    }

    @Test
    fun `satellite propagator computes realistic ISS altitude velocity and pass predictions`() {
        val issElement = com.example.astronomy.OmmGpElement(
            objectName = "ISS (ZARYA)",
            objectId = "1998-067A",
            noradCatId = 25544,
            epoch = "2026-11-24T12:00:00.000000",
            meanMotion = 15.5012,
            eccentricity = 0.00062,
            inclinationDeg = 51.6416,
            raanDeg = 120.5,
            argPericenterDeg = 45.0,
            meanAnomalyDeg = 10.0,
            meanMotionDot = 0.00012
        )
        val observer = ObserverLocation("sf", "San Francisco", 37.7749, -122.4194)
        val epochMs = com.example.astronomy.SatellitePropagator.parseEpochMillisUtc(issElement.epoch)
        val pos = com.example.astronomy.SatellitePropagator.propagatePosition(issElement, observer, epochMs)

        assertTrue("ISS orbit altitude (${pos.orbitAltitudeKm}) should be LEO ~380-460km", pos.orbitAltitudeKm in 350.0..480.0)
        assertTrue("ISS speed (${pos.velocityKmS}) should be ~7.6 km/s", pos.velocityKmS in 7.3..8.0)

        val passes = com.example.astronomy.SatellitePropagator.predictPasses(
            elements = listOf(issElement),
            group = com.example.astronomy.SatelliteGroup.STATIONS,
            observer = observer,
            startEpochMs = epochMs,
            hoursAhead = 24,
            minPeakAltitudeDeg = 5.0
        )
        assertTrue("ISS should produce at least one pass >= 5 deg in 24h", passes.isNotEmpty())
        assertTrue("Pass peak should be <= 90 deg", passes.all { it.maxAltitudeDeg in 5.0..90.0 })
    }

    @Test
    fun `precomputed unit-vector projection and guidance match trigonometric projection`() {
        val observer = ObserverLocation("sf", "San Francisco", 37.7749, -122.4194)
        val snapshot = SkyEngine.computeSnapshot(observer, 1_764_000_000_000L)
        val basis = AstroMath.buildCameraBasis(viewAzDeg = 135.0, viewAltDeg = 35.0, viewRollDeg = 12.0)
        val w = 1080f
        val h = 2400f
        val fov = 58.0
        val focalLength = (h / 2.0) / kotlin.math.tan(AstroMath.toRadians(fov) / 2.0)

        for (obj in snapshot.allObjects) {
            val lenSq = obj.unitX * obj.unitX + obj.unitY * obj.unitY + obj.unitZ * obj.unitZ
            assertEquals("Normalized ENU vector expected for ${obj.name}", 1.0, lenSq, 1e-6)

            val ptLegacy = AstroMath.projectToScreen(obj.azimuthDeg, obj.altitudeDeg, basis, fov, w, h)
            val ptFast = AstroMath.projectUnitVectorToScreen(obj.unitX, obj.unitY, obj.unitZ, basis, focalLength, w / 2f, h / 2f)
            assertEquals(ptLegacy == null, ptFast == null)
            if (ptLegacy != null && ptFast != null) {
                assertEquals(ptLegacy.x, ptFast.x, 1e-3f)
                assertEquals(ptLegacy.y, ptFast.y, 1e-3f)
            }

            val guideLegacy = AstroMath.guidanceAngleRad(obj.azimuthDeg, obj.altitudeDeg, basis)
            val guideFast = AstroMath.guidanceAngleUnitRad(obj.unitX, obj.unitY, obj.unitZ, basis)
            assertEquals(guideLegacy, guideFast, 1e-5)
        }
    }
}
