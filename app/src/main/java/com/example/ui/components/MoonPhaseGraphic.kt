package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.astronomy.MoonPhaseInfo
import com.example.ui.theme.LocalAstroColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MoonPhaseGraphic(
    phaseInfo: MoonPhaseInfo,
    modifier: Modifier = Modifier
) {
    val astroColors = LocalAstroColors.current
    val litColor = if (astroColors.nightVisionActive) astroColors.planetGlow else Color(0xFFF6EEDB)
    val darkSideColor = if (astroColors.nightVisionActive) Color(0xFF280608) else Color(0xFF1A2238)

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f * 0.86f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle lunar halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(litColor.copy(alpha = 0.24f), Color.Transparent),
                center = center,
                radius = radius * 1.35f
            ),
            radius = radius * 1.35f,
            center = center
        )

        // Dark lunar disc base
        drawCircle(
            color = darkSideColor,
            radius = radius,
            center = center
        )

        // Lit hemisphere + elliptical terminator
        val angleRad = phaseInfo.phaseAngleDeg * PI / 180.0
        val waxing = phaseInfo.phaseAngleDeg <= 180.0
        val k = cos(angleRad).toFloat() // +1 new, 0 quarter, -1 full

        val path = Path().apply {
            val steps = 48
            if (waxing) {
                // Right limb arc from top (-90) to bottom (+90)
                for (i in 0..steps) {
                    val theta = -PI / 2.0 + (PI * i / steps)
                    val x = center.x + (radius * cos(theta)).toFloat()
                    val y = center.y + (radius * sin(theta)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                // Terminator back from bottom (+90) to top (-90)
                for (i in steps downTo 0) {
                    val theta = -PI / 2.0 + (PI * i / steps)
                    val x = center.x + (radius * k * cos(theta)).toFloat()
                    val y = center.y + (radius * sin(theta)).toFloat()
                    lineTo(x, y)
                }
            } else {
                // Left limb arc from top (-90) to bottom (+90)
                for (i in 0..steps) {
                    val theta = -PI / 2.0 + (PI * i / steps)
                    val x = center.x - (radius * cos(theta)).toFloat()
                    val y = center.y + (radius * sin(theta)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                // Terminator back from bottom to top
                for (i in steps downTo 0) {
                    val theta = -PI / 2.0 + (PI * i / steps)
                    val x = center.x - (radius * k * cos(theta)).toFloat()
                    val y = center.y + (radius * sin(theta)).toFloat()
                    lineTo(x, y)
                }
            }
            close()
        }

        drawPath(path = path, color = litColor)

        // Subtle rim outline
        drawArc(
            color = litColor.copy(alpha = 0.35f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 1.5f)
        )
    }
}
