package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astronomy.AstroMath
import com.example.astronomy.CelestialCategory
import com.example.astronomy.MoonPhaseInfo
import com.example.astronomy.ProjectedCelestialObject
import com.example.astronomy.SkySnapshot
import com.example.data.ObservatorySettings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAstroColors
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

private data class UnitVec3(val ux: Double, val uy: Double, val uz: Double)

private data class AmbientFieldStar(
    val ux: Double,
    val uy: Double,
    val uz: Double,
    val altDeg: Double,
    val radiusFactor: Float,
    val alpha: Float
)

private data class SkyGridGeometry(
    val altCircles: List<List<UnitVec3>>,
    val azMeridians: List<List<UnitVec3>>,
    val horizonRing: List<UnitVec3>,
    val cardinals: List<Pair<UnitVec3, String>>
)

@Composable
fun SkyCanvas(
    snapshot: SkySnapshot,
    settings: ObservatorySettings,
    isArCameraActive: Boolean,
    viewAzimuthDeg: Double,
    viewAltitudeDeg: Double,
    viewRollDeg: Double,
    fovVerticalDeg: Double,
    centerTarget: ProjectedCelestialObject?,
    locateTarget: ProjectedCelestialObject?,
    onPan: (deltaAzDeg: Double, deltaAltDeg: Double) -> Unit,
    onZoom: (scaleFactor: Float) -> Unit,
    onObjectTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val astroColors = LocalAstroColors.current
    val textMeasurer = rememberTextMeasurer()

    // Deterministic ambient background starfield with precomputed world ENU unit vectors
    val ambientStars = remember {
        val rng = Random(42_071)
        List(210) {
            val az = rng.nextDouble(0.0, 360.0)
            // Uniform area distribution on upper hemisphere (-10..90 deg)
            val u = rng.nextDouble(-0.15, 1.0)
            val alt = AstroMath.toDegrees(asin(u.coerceIn(-1.0, 1.0)))
            val vec = AstroMath.horizontalToUnitVector(az, alt)
            AmbientFieldStar(
                ux = vec[0],
                uy = vec[1],
                uz = vec[2],
                altDeg = alt,
                radiusFactor = rng.nextFloat() * 1.1f + 0.6f,
                alpha = rng.nextFloat() * 0.45f + 0.15f
            )
        }
    }

    // Precompute world ENU unit vectors for static Alt-Az grid rings, horizon, and cardinals
    val gridGeometry = remember {
        fun vecAt(azDeg: Double, altDeg: Double): UnitVec3 {
            val v = AstroMath.horizontalToUnitVector(azDeg, altDeg)
            return UnitVec3(v[0], v[1], v[2])
        }

        val altCircles = listOf(30.0, 60.0).map { alt ->
            (0..72).map { azStep -> vecAt(azStep * 5.0, alt) }
        }
        val azMeridians = (0 until 8).map { azIdx ->
            val az = azIdx * 45.0
            (-10..85 step 5).map { altStep -> vecAt(az, altStep.toDouble()) }
        }
        val horizonRing = (0..90).map { azStep -> vecAt(azStep * 4.0, 0.0) }
        val cardinalDirs = listOf(
            0.0 to "N", 45.0 to "NE", 90.0 to "E", 135.0 to "SE",
            180.0 to "S", 225.0 to "SW", 270.0 to "W", 315.0 to "NW"
        ).map { (az, label) -> vecAt(az, 1.5) to label }

        SkyGridGeometry(
            altCircles = altCircles,
            azMeridians = azMeridians,
            horizonRing = horizonRing,
            cardinals = cardinalDirs
        )
    }

    val currentSnapshot by rememberUpdatedState(snapshot)
    val currentSettings by rememberUpdatedState(settings)
    val currentViewAz by rememberUpdatedState(viewAzimuthDeg)
    val currentViewAlt by rememberUpdatedState(viewAltitudeDeg)
    val currentViewRoll by rememberUpdatedState(viewRollDeg)
    val currentFov by rememberUpdatedState(fovVerticalDeg)
    val currentOnPan by rememberUpdatedState(onPan)
    val currentOnZoom by rememberUpdatedState(onZoom)
    val currentOnTap by rememberUpdatedState(onObjectTapped)

    val labelStyle = remember(astroColors) {
        TextStyle(
            fontFamily = PlusJakartaFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = astroColors.starDefault
        )
    }
    val planetLabelStyle = remember(astroColors) {
        TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = astroColors.planetGlow
        )
    }
    val constellationLabelStyle = remember(astroColors) {
        TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
            color = astroColors.constellationLabel
        )
    }
    val compassLabelStyle = remember(astroColors) {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = astroColors.horizonLine
        )
    }
    val dsoLabelStyle = remember(astroColors) {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 10.sp,
            color = astroColors.deepSkyMarker
        )
    }

    // Cache measured TextLayoutResult across 60fps frames to prevent Paragraph allocation churn
    val labelCache = remember(astroColors) { HashMap<String, TextLayoutResult>(192) }
    fun measureCached(
        cacheKey: String,
        text: String,
        style: TextStyle
    ): TextLayoutResult {
        labelCache[cacheKey]?.let { return it }
        if (labelCache.size > 400) {
            labelCache.clear()
        }
        return textMeasurer.measure(text, style).also { labelCache[cacheKey] = it }
    }

    val dashTrajectory = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    val dashDso = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f) }
    val dashEcliptic = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        currentOnZoom(zoom)
                    }
                    if (pan.x != 0f || pan.y != 0f) {
                        val h = size.height.coerceAtLeast(1)
                        val degPerPx = currentFov / h.toDouble()
                        val cosAlt = cos(AstroMath.toRadians(currentViewAlt)).coerceAtLeast(0.25)
                        val deltaAz = -(pan.x * degPerPx) / cosAlt
                        val deltaAlt = pan.y * degPerPx
                        currentOnPan(deltaAz, deltaAlt)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    if (w <= 0f || h <= 0f) return@detectTapGestures
                    val basis = AstroMath.buildCameraBasis(currentViewAz, currentViewAlt, currentViewRoll)
                    val focalLength = (h / 2.0) / tan(AstroMath.toRadians(currentFov) / 2.0)
                    val halfW = w / 2f
                    val halfH = h / 2f
                    val maxTapDistPx = 44.dp.toPx()

                    var bestId: String? = null
                    var bestScore = Float.MAX_VALUE

                    for (obj in currentSnapshot.allObjects) {
                        if (obj.category == CelestialCategory.DEEP_SKY && !currentSettings.showDeepSky) continue
                        val pt = AstroMath.projectUnitVectorToScreen(
                            obj.unitX,
                            obj.unitY,
                            obj.unitZ,
                            basis,
                            focalLength,
                            halfW,
                            halfH
                        ) ?: continue
                        val dist = hypot(pt.x - tapOffset.x, pt.y - tapOffset.y)
                        if (dist <= maxTapDistPx) {
                            // Prefer planets & stars over constellation center labels when overlapping
                            val weight = when (obj.category) {
                                CelestialCategory.PLANET, CelestialCategory.SUN_MOON -> 0.7f
                                CelestialCategory.SATELLITE -> 0.75f
                                CelestialCategory.CONSTELLATION -> 1.35f
                                else -> 1.0f
                            }
                            if (dist * weight < bestScore) {
                                bestScore = dist * weight
                                bestId = obj.id
                            }
                        }
                    }
                    bestId?.let { currentOnTap(it) }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val basis = AstroMath.buildCameraBasis(viewAzimuthDeg, viewAltitudeDeg, viewRollDeg)
        val focalLength = (h / 2.0) / tan(AstroMath.toRadians(fovVerticalDeg) / 2.0)
        val halfW = w / 2f
        val halfH = h / 2f

        // 1. Background sky dome (only in Star Chart mode; AR Camera uses live passthrough)
        if (!isArCameraActive) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        astroColors.skyZenith,
                        astroColors.skyHorizon,
                        astroColors.skyBelowHorizon
                    )
                )
            )
            // Ambient deep-space field stars
            for (ambient in ambientStars) {
                val pt = AstroMath.projectUnitVectorToScreen(
                    ambient.ux,
                    ambient.uy,
                    ambient.uz,
                    basis,
                    focalLength,
                    halfW,
                    halfH
                ) ?: continue
                if (pt.x < -10f || pt.x > w + 10f || pt.y < -10f || pt.y > h + 10f) continue
                val dim = if (ambient.altDeg < 0.0) 0.25f else 1f
                drawCircle(
                    color = astroColors.starDefault.copy(alpha = ambient.alpha * dim),
                    radius = ambient.radiusFactor * density * 0.7f,
                    center = Offset(pt.x, pt.y)
                )
            }
        } else {
            // Subtle edge vignette over camera passthrough for label legibility
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x55040711)),
                    center = Offset(halfW, halfH),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }

        // 2. Alt-Az Spherical Coordinate Grid
        if (settings.showGrid) {
            drawAltAzGrid(
                geometry = gridGeometry,
                basis = basis,
                focalLength = focalLength,
                halfW = halfW,
                halfH = halfH,
                w = w,
                h = h,
                gridColor = astroColors.gridLine
            )
        }

        // 3. Horizon 0-degree circle & Cardinal markers
        drawHorizonAndCardinals(
            geometry = gridGeometry,
            basis = basis,
            focalLength = focalLength,
            halfW = halfW,
            halfH = halfH,
            w = w,
            h = h,
            horizonColor = astroColors.horizonLine,
            compassStyle = compassLabelStyle,
            measureCached = ::measureCached
        )

        // 4. Ecliptic Solar Path
        if (settings.showEcliptic) {
            drawEclipticPath(
                snapshot = snapshot,
                basis = basis,
                focalLength = focalLength,
                halfW = halfW,
                halfH = halfH,
                w = w,
                eclipticColor = astroColors.eclipticLine,
                dashEffect = dashEcliptic
            )
        }

        // 4b. Active Satellite Pass Trajectory Arc
        if (snapshot.activeTrajectoryPoints.size >= 2) {
            val trajColor = astroColors.reticlePrimary
            val strokeW = 2.dp.toPx()
            for (i in 0 until snapshot.activeTrajectoryPoints.size - 1) {
                val a = snapshot.activeTrajectoryPoints[i]
                val b = snapshot.activeTrajectoryPoints[i + 1]
                val pA = AstroMath.projectUnitVectorToScreen(a.unitX, a.unitY, a.unitZ, basis, focalLength, halfW, halfH) ?: continue
                val pB = AstroMath.projectUnitVectorToScreen(b.unitX, b.unitY, b.unitZ, basis, focalLength, halfW, halfH) ?: continue
                if (hypot(pA.x - pB.x, pA.y - pB.y) < w) {
                    drawLine(
                        color = trajColor.copy(alpha = 0.85f),
                        start = Offset(pA.x, pA.y),
                        end = Offset(pB.x, pB.y),
                        strokeWidth = strokeW,
                        pathEffect = dashTrajectory
                    )
                }
            }
        }

        // 4c. Live Satellites Overhead
        for (sat in snapshot.allObjects) {
            if (sat.category != CelestialCategory.SATELLITE || sat.altitudeDeg < -2.0) continue
            val pt = AstroMath.projectUnitVectorToScreen(sat.unitX, sat.unitY, sat.unitZ, basis, focalLength, halfW, halfH) ?: continue
            if (pt.x < -40f || pt.x > w + 40f || pt.y < -40f || pt.y > h + 40f) continue

            val satColor = if (astroColors.nightVisionActive) astroColors.reticlePrimary else sat.tintColor
            val halfSpan = 7.dp.toPx()
            val diamondR = 3.5.dp.toPx()
            val alpha = if (sat.isAboveHorizon) 0.95f else 0.35f

            // Solar panel wings + diamond body
            drawLine(
                color = satColor.copy(alpha = alpha),
                start = Offset(pt.x - halfSpan, pt.y),
                end = Offset(pt.x + halfSpan, pt.y),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            val body = Path().apply {
                moveTo(pt.x, pt.y - diamondR)
                lineTo(pt.x + diamondR, pt.y)
                lineTo(pt.x, pt.y + diamondR)
                lineTo(pt.x - diamondR, pt.y)
                close()
            }
            drawPath(path = body, color = satColor.copy(alpha = alpha))

            val layout = measureCached("sat:${sat.id}:${satColor.value}", sat.name, dsoLabelStyle.copy(color = satColor))
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(pt.x + halfSpan + 4.dp.toPx(), pt.y - layout.size.height / 2f),
                alpha = alpha
            )
        }

        // 5. Constellation Lines & Labels
        if (settings.showConstellationLines || settings.showConstellationLabels) {
            val lineStroke = 1.35.dp.toPx()
            for (const in snapshot.constellations) {
                if (settings.showConstellationLines) {
                    for ((aId, bId) in const.record.edges) {
                        val nodeA = const.starNodes[aId] ?: continue
                        val nodeB = const.starNodes[bId] ?: continue
                        val pA = AstroMath.projectUnitVectorToScreen(nodeA.unitX, nodeA.unitY, nodeA.unitZ, basis, focalLength, halfW, halfH) ?: continue
                        val pB = AstroMath.projectUnitVectorToScreen(nodeB.unitX, nodeB.unitY, nodeB.unitZ, basis, focalLength, halfW, halfH) ?: continue
                        if ((pA.x < -200f && pB.x < -200f) || (pA.x > w + 200f && pB.x > w + 200f)) continue
                        if ((pA.y < -200f && pB.y < -200f) || (pA.y > h + 200f && pB.y > h + 200f)) continue

                        val lineAlpha = if (nodeA.altitudeDeg < 0.0 && nodeB.altitudeDeg < 0.0) 0.25f else 0.75f
                        drawLine(
                            color = astroColors.constellationLine.copy(alpha = astroColors.constellationLine.alpha * lineAlpha),
                            start = Offset(pA.x, pA.y),
                            end = Offset(pB.x, pB.y),
                            strokeWidth = lineStroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
                if (settings.showConstellationLabels && const.centerAltitudeDeg > -12.0) {
                    val cPt = AstroMath.projectUnitVectorToScreen(
                        const.centerUnitX,
                        const.centerUnitY,
                        const.centerUnitZ,
                        basis,
                        focalLength,
                        halfW,
                        halfH
                    )
                    if (cPt != null && cPt.x in 20f..(w - 20f) && cPt.y in 40f..(h - 40f)) {
                        val title = const.record.name.uppercase()
                        val layout = measureCached("const:${const.record.id}", title, constellationLabelStyle)
                        val alpha = if (const.centerAltitudeDeg < 0.0) 0.35f else 0.85f
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(cPt.x - layout.size.width / 2f, cPt.y - layout.size.height / 2f),
                            alpha = alpha
                        )
                    }
                }
            }
        }

        // 6. Deep-Sky Objects
        if (settings.showDeepSky) {
            val dsoRadius = 8.dp.toPx()
            val dsoStroke = Stroke(width = 1.5.dp.toPx(), pathEffect = dashDso)
            for (dso in snapshot.allObjects) {
                if (dso.category != CelestialCategory.DEEP_SKY) continue
                val pt = AstroMath.projectUnitVectorToScreen(dso.unitX, dso.unitY, dso.unitZ, basis, focalLength, halfW, halfH) ?: continue
                if (pt.x < -40f || pt.x > w + 40f || pt.y < -40f || pt.y > h + 40f) continue
                val alpha = if (dso.isAboveHorizon) 0.9f else 0.3f

                drawOval(
                    color = astroColors.deepSkyMarker.copy(alpha = alpha),
                    topLeft = Offset(pt.x - dsoRadius, pt.y - dsoRadius * 0.65f),
                    size = Size(dsoRadius * 2f, dsoRadius * 1.3f),
                    style = dsoStroke
                )

                val layout = measureCached("dso:${dso.id}", dso.name.substringBefore(" "), dsoLabelStyle)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(pt.x + dsoRadius + 4.dp.toPx(), pt.y - layout.size.height / 2f),
                    alpha = alpha
                )
            }
        }

        // 7. Catalog Stars
        val labelCutoffMag = if (fovVerticalDeg < 42.0) 3.2f else 2.25f
        for (obj in snapshot.allObjects) {
            if (obj.category != CelestialCategory.STAR) continue
            val pt = AstroMath.projectUnitVectorToScreen(obj.unitX, obj.unitY, obj.unitZ, basis, focalLength, halfW, halfH) ?: continue
            if (pt.x < -30f || pt.x > w + 30f || pt.y < -30f || pt.y > h + 30f) continue

            val mag = obj.magnitude.toFloat()
            val radiusPx = ((3.8f - mag * 0.55f).coerceIn(1.5f, 5.2f)) * density
            val alpha = if (obj.isAboveHorizon) 1f else 0.28f
            val starColor = if (astroColors.nightVisionActive) astroColors.starDefault else obj.tintColor

            if (mag < 1.6f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(starColor.copy(alpha = 0.55f * alpha), Color.Transparent),
                        center = Offset(pt.x, pt.y),
                        radius = radiusPx * 3.4f
                    ),
                    radius = radiusPx * 3.4f,
                    center = Offset(pt.x, pt.y)
                )
            }
            drawCircle(
                color = starColor.copy(alpha = alpha),
                radius = radiusPx,
                center = Offset(pt.x, pt.y)
            )
            // Bright core glint
            if (mag < 2.1f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f * alpha),
                    radius = radiusPx * 0.45f,
                    center = Offset(pt.x, pt.y)
                )
            }

            // Label prominent stars (or when zoomed in)
            if (mag <= labelCutoffMag) {
                val layout = measureCached("star:${obj.id}", obj.name, labelStyle)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(pt.x + radiusPx + 5.dp.toPx(), pt.y - layout.size.height / 2f),
                    alpha = alpha * 0.92f
                )
            }
        }

        // 8. Planets, Moon, and Sun
        for (obj in snapshot.allObjects) {
            if (obj.category != CelestialCategory.PLANET && obj.category != CelestialCategory.SUN_MOON) continue
            val pt = AstroMath.projectUnitVectorToScreen(obj.unitX, obj.unitY, obj.unitZ, basis, focalLength, halfW, halfH) ?: continue
            if (pt.x < -60f || pt.x > w + 60f || pt.y < -60f || pt.y > h + 60f) continue

            val alpha = if (obj.isAboveHorizon) 1f else 0.35f
            val planetColor = if (astroColors.nightVisionActive) astroColors.planetGlow else obj.tintColor
            val baseRadius = when {
                obj.isMoon -> 11.dp.toPx()
                obj.isSun -> 13.dp.toPx()
                else -> 6.5.dp.toPx()
            }

            // Glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(planetColor.copy(alpha = 0.5f * alpha), Color.Transparent),
                    center = Offset(pt.x, pt.y),
                    radius = baseRadius * 3.0f
                ),
                radius = baseRadius * 3.0f,
                center = Offset(pt.x, pt.y)
            )

            // Saturn ring
            if (obj.hasRings) {
                rotate(degrees = -22f, pivot = Offset(pt.x, pt.y)) {
                    drawOval(
                        color = planetColor.copy(alpha = 0.9f * alpha),
                        topLeft = Offset(pt.x - baseRadius * 2.1f, pt.y - baseRadius * 0.58f),
                        size = Size(baseRadius * 4.2f, baseRadius * 1.16f),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }

            if (obj.isMoon && obj.moonPhaseInfo != null) {
                drawLunarPhaseDisc(
                    center = Offset(pt.x, pt.y),
                    radius = baseRadius,
                    phaseInfo = obj.moonPhaseInfo,
                    litColor = planetColor,
                    nightVision = astroColors.nightVisionActive,
                    alpha = alpha
                )
            } else {
                drawCircle(
                    color = planetColor.copy(alpha = alpha),
                    radius = baseRadius,
                    center = Offset(pt.x, pt.y)
                )
            }

            val labelLayout = measureCached("planet:${obj.id}", obj.name, planetLabelStyle)
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(pt.x + baseRadius + 6.dp.toPx(), pt.y - labelLayout.size.height / 2f),
                alpha = alpha
            )
        }

        // 9. Lock-on Targeting Bracket around Center Object
        centerTarget?.let { target ->
            val tPt = AstroMath.projectUnitVectorToScreen(target.unitX, target.unitY, target.unitZ, basis, focalLength, halfW, halfH)
            if (tPt != null) {
                val ringRadius = 22.dp.toPx()
                drawCircle(
                    color = astroColors.reticleLocked,
                    radius = ringRadius,
                    center = Offset(tPt.x, tPt.y),
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        pathEffect = dashTrajectory
                    )
                )
            }
        }

        // 10. Center Crosshair Reticle
        drawCenterReticle(halfW, halfH, astroColors.reticlePrimary)

        // 11. Locate Guidance Vector Ring & Arrow
        locateTarget?.let { target ->
            drawLocateGuidance(
                target = target,
                basis = basis,
                focalLength = focalLength,
                halfW = halfW,
                halfH = halfH,
                w = w,
                h = h,
                accentColor = astroColors.reticleLocked,
                labelStyle = planetLabelStyle,
                measureCached = ::measureCached
            )
        }
    }
}

private fun DrawScope.drawLunarPhaseDisc(
    center: Offset,
    radius: Float,
    phaseInfo: MoonPhaseInfo,
    litColor: Color,
    nightVision: Boolean,
    alpha: Float
) {
    val shadowColor = if (nightVision) Color(0xFF280608) else Color(0xFF172036)
    drawCircle(
        color = shadowColor.copy(alpha = 0.92f * alpha),
        radius = radius,
        center = center
    )

    val angleRad = phaseInfo.phaseAngleDeg * PI / 180.0
    val waxing = phaseInfo.phaseAngleDeg <= 180.0
    val k = cos(angleRad).toFloat()
    val steps = 20

    val path = Path().apply {
        if (waxing) {
            for (i in 0..steps) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = center.x + (radius * cos(theta)).toFloat()
                val y = center.y + (radius * sin(theta)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            for (i in steps downTo 0) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = center.x + (radius * k * cos(theta)).toFloat()
                val y = center.y + (radius * sin(theta)).toFloat()
                lineTo(x, y)
            }
        } else {
            for (i in 0..steps) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = center.x - (radius * cos(theta)).toFloat()
                val y = center.y + (radius * sin(theta)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            for (i in steps downTo 0) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = center.x - (radius * k * cos(theta)).toFloat()
                val y = center.y + (radius * sin(theta)).toFloat()
                lineTo(x, y)
            }
        }
        close()
    }
    drawPath(path = path, color = litColor.copy(alpha = alpha))

    drawArc(
        color = litColor.copy(alpha = 0.45f * alpha),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius).topLeft,
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawAltAzGrid(
    geometry: SkyGridGeometry,
    basis: AstroMath.CameraBasis,
    focalLength: Double,
    halfW: Float,
    halfH: Float,
    w: Float,
    h: Float,
    gridColor: Color
) {
    val strokeW = 0.8.dp.toPx()
    for (ring in geometry.altCircles) {
        var prev: Offset? = null
        for (v in ring) {
            val pt = AstroMath.projectUnitVectorToScreen(v.ux, v.uy, v.uz, basis, focalLength, halfW, halfH)
            if (pt != null && prev != null && hypot(pt.x - prev.x, pt.y - prev.y) < w) {
                drawLine(gridColor, prev, Offset(pt.x, pt.y), strokeWidth = strokeW)
            }
            prev = pt?.let { Offset(it.x, it.y) }
        }
    }
    for (meridian in geometry.azMeridians) {
        var prev: Offset? = null
        for (v in meridian) {
            val pt = AstroMath.projectUnitVectorToScreen(v.ux, v.uy, v.uz, basis, focalLength, halfW, halfH)
            if (pt != null && prev != null && hypot(pt.x - prev.x, pt.y - prev.y) < h) {
                drawLine(gridColor, prev, Offset(pt.x, pt.y), strokeWidth = strokeW)
            }
            prev = pt?.let { Offset(it.x, it.y) }
        }
    }
}

private fun DrawScope.drawHorizonAndCardinals(
    geometry: SkyGridGeometry,
    basis: AstroMath.CameraBasis,
    focalLength: Double,
    halfW: Float,
    halfH: Float,
    w: Float,
    h: Float,
    horizonColor: Color,
    compassStyle: TextStyle,
    measureCached: (String, String, TextStyle) -> TextLayoutResult
) {
    val strokeW = 1.4.dp.toPx()
    var prev: Offset? = null
    for (v in geometry.horizonRing) {
        val pt = AstroMath.projectUnitVectorToScreen(v.ux, v.uy, v.uz, basis, focalLength, halfW, halfH)
        if (pt != null && prev != null && hypot(pt.x - prev.x, pt.y - prev.y) < w) {
            drawLine(horizonColor.copy(alpha = 0.65f), prev, Offset(pt.x, pt.y), strokeWidth = strokeW)
        }
        prev = pt?.let { Offset(it.x, it.y) }
    }

    for ((vec, label) in geometry.cardinals) {
        val pt = AstroMath.projectUnitVectorToScreen(vec.ux, vec.uy, vec.uz, basis, focalLength, halfW, halfH) ?: continue
        if (pt.x in 12f..(w - 12f) && pt.y in 12f..(h - 12f)) {
            val layout = measureCached("card:$label", label, compassStyle)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(pt.x - layout.size.width / 2f, pt.y - layout.size.height / 2f)
            )
        }
    }
}

private fun DrawScope.drawEclipticPath(
    snapshot: SkySnapshot,
    basis: AstroMath.CameraBasis,
    focalLength: Double,
    halfW: Float,
    halfH: Float,
    w: Float,
    eclipticColor: Color,
    dashEffect: PathEffect
) {
    val pts = snapshot.eclipticPoints
    if (pts.isEmpty()) return
    val strokeW = 1.2.dp.toPx()
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        val pA = AstroMath.projectUnitVectorToScreen(a.unitX, a.unitY, a.unitZ, basis, focalLength, halfW, halfH) ?: continue
        val pB = AstroMath.projectUnitVectorToScreen(b.unitX, b.unitY, b.unitZ, basis, focalLength, halfW, halfH) ?: continue
        if (hypot(pA.x - pB.x, pA.y - pB.y) < w) {
            drawLine(
                color = eclipticColor,
                start = Offset(pA.x, pA.y),
                end = Offset(pB.x, pB.y),
                strokeWidth = strokeW,
                pathEffect = dashEffect
            )
        }
    }
}

private fun DrawScope.drawCenterReticle(cx: Float, cy: Float, color: Color) {
    val gap = 8.dp.toPx()
    val arm = 16.dp.toPx()
    val stroke = 1.4.dp.toPx()
    val ringR = 20.dp.toPx()

    drawCircle(
        color = color.copy(alpha = 0.45f),
        radius = ringR,
        center = Offset(cx, cy),
        style = Stroke(width = 1.dp.toPx())
    )
    drawLine(color.copy(alpha = 0.7f), Offset(cx - arm, cy), Offset(cx - gap, cy), stroke)
    drawLine(color.copy(alpha = 0.7f), Offset(cx + gap, cy), Offset(cx + arm, cy), stroke)
    drawLine(color.copy(alpha = 0.7f), Offset(cx, cy - arm), Offset(cx, cy - gap), stroke)
    drawLine(color.copy(alpha = 0.7f), Offset(cx, cy + gap), Offset(cx, cy + arm), stroke)
}

private fun DrawScope.drawLocateGuidance(
    target: ProjectedCelestialObject,
    basis: AstroMath.CameraBasis,
    focalLength: Double,
    halfW: Float,
    halfH: Float,
    w: Float,
    h: Float,
    accentColor: Color,
    labelStyle: TextStyle,
    measureCached: (String, String, TextStyle) -> TextLayoutResult
) {
    val proj = AstroMath.projectUnitVectorToScreen(target.unitX, target.unitY, target.unitZ, basis, focalLength, halfW, halfH)
    val inCenter = proj != null && hypot(proj.x - halfW, proj.y - halfH) < 36.dp.toPx()

    if (proj != null) {
        val ringR = 26.dp.toPx()
        drawCircle(
            color = accentColor,
            radius = ringR,
            center = Offset(proj.x, proj.y),
            style = Stroke(width = 2.dp.toPx())
        )
    }

    if (!inCenter) {
        val angleRad = AstroMath.guidanceAngleUnitRad(target.unitX, target.unitY, target.unitZ, basis)
        val guideRadius = minOf(w, h) * 0.28f
        val tipX = halfW + (cos(angleRad) * guideRadius).toFloat()
        val tipY = halfH + (sin(angleRad) * guideRadius).toFloat()

        // Draw directional chevron pointing along angleRad
        val arrowSize = 14.dp.toPx()
        val leftAngle = angleRad + PI * 0.82
        val rightAngle = angleRad - PI * 0.82
        val path = Path().apply {
            moveTo(tipX, tipY)
            lineTo(tipX + (cos(leftAngle) * arrowSize).toFloat(), tipY + (sin(leftAngle) * arrowSize).toFloat())
            lineTo(tipX + (cos(angleRad + PI) * arrowSize * 0.4f).toFloat(), tipY + (sin(angleRad + PI) * arrowSize * 0.4f).toFloat())
            lineTo(tipX + (cos(rightAngle) * arrowSize).toFloat(), tipY + (sin(rightAngle) * arrowSize).toFloat())
            close()
        }
        drawPath(path = path, color = accentColor)

        val badge = measureCached("locate:${target.id}", "→ ${target.name}", labelStyle)
        val labelDist = guideRadius + 24.dp.toPx()
        val lx = (halfW + (cos(angleRad) * labelDist).toFloat() - badge.size.width / 2f)
            .coerceIn(16f, (w - badge.size.width - 16f).coerceAtLeast(16f))
        val ly = (halfH + (sin(angleRad) * labelDist).toFloat() - badge.size.height / 2f)
            .coerceIn(80.dp.toPx(), (h - badge.size.height - 80.dp.toPx()).coerceAtLeast(80.dp.toPx()))
        drawText(badge, topLeft = Offset(lx, ly))
    }
}
