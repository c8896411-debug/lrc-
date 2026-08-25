package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-fidelity vintage cassette spool reel with:
 * - Magnetic brown tape roll (radius dynamically scales from min to max)
 * - White plastic hub with ribs / spokes
 * - Red tape clamp / lock tooth
 * - Center drive axle teeth (6 gear teeth)
 * - Full 360 degree rotation preserved across play/pause
 */
@Composable
fun TapeSpoolReel(
    rotationAngle: Float,
    tapeFullness: Float, // 0.0f (empty) to 1.0f (full)
    tapeColor: Color = Color(0xFF231612),
    modifier: Modifier = Modifier,
    size: Dp = 86.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f
            val hubRadius = maxRadius * 0.48f

            // Dynamic tape roll radius based on fullness
            val minTapeRadius = hubRadius + 2f
            val currentTapeRadius = minTapeRadius + (maxRadius - minTapeRadius) * tapeFullness.coerceIn(0f, 1f)

            // 1. Draw Magnetic Tape Layer (with realistic concentric magnetic sheen)
            if (currentTapeRadius > hubRadius + 1f) {
                // Base dark brown magnetic tape
                drawCircle(
                    color = tapeColor,
                    radius = currentTapeRadius,
                    center = center
                )

                // Concentric tape winding texture rings
                val numTextureRings = 8
                for (i in 1..numTextureRings) {
                    val r = hubRadius + (currentTapeRadius - hubRadius) * (i.toFloat() / numTextureRings)
                    drawCircle(
                        color = Color(0x22FFFFFF),
                        radius = r,
                        center = center,
                        style = Stroke(width = 0.8f)
                    )
                }

                // Outer edge tape highlight
                drawCircle(
                    color = Color(0x33000000),
                    radius = currentTapeRadius,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            }

            // 2. Draw Rotating Hub & Spokes (Rotates continuously with audio)
            rotate(degrees = rotationAngle, pivot = center) {
                drawReelHub(center = center, hubRadius = hubRadius)
            }
        }
    }
}

private fun DrawScope.drawReelHub(center: Offset, hubRadius: Float) {
    // Outer white plastic ring
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFCFCFC), Color(0xFFE2E2E6), Color(0xFFBEBFC5)),
            center = center,
            radius = hubRadius
        ),
        radius = hubRadius,
        center = center
    )

    // Outer rim border
    drawCircle(
        color = Color(0xFF8E8E93),
        radius = hubRadius,
        center = center,
        style = Stroke(width = 1.2f)
    )

    // Mid recess channel
    val midRadius = hubRadius * 0.74f
    drawCircle(
        color = Color(0x33000000),
        radius = midRadius,
        center = center,
        style = Stroke(width = 2.5f)
    )

    // Spoke ribs / cutouts (12 radial slots)
    val numSpokes = 12
    for (i in 0 until numSpokes) {
        val angleRad = (i * (360f / numSpokes)) * (PI / 180f).toFloat()
        val startR = hubRadius * 0.76f
        val endR = hubRadius * 0.94f
        val p1 = Offset(center.x + cos(angleRad) * startR, center.y + sin(angleRad) * startR)
        val p2 = Offset(center.x + cos(angleRad) * endR, center.y + sin(angleRad) * endR)

        drawLine(
            color = Color(0x55000000),
            start = p1,
            end = p2,
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
    }

    // Iconic Red Tape Anchor Marker (the distinctive red lock tab from cassette tapes!)
    val redAngle = -45f * (PI / 180f).toFloat()
    val redR1 = hubRadius * 0.72f
    val redR2 = hubRadius * 0.96f
    val redPath = Path().apply {
        val sweepAngle = 24f * (PI / 180f).toFloat()
        val a1 = redAngle - sweepAngle / 2f
        val a2 = redAngle + sweepAngle / 2f

        moveTo(center.x + cos(a1) * redR1, center.y + sin(a1) * redR1)
        lineTo(center.x + cos(a1) * redR2, center.y + sin(a1) * redR2)
        lineTo(center.x + cos(a2) * redR2, center.y + sin(a2) * redR2)
        lineTo(center.x + cos(a2) * redR1, center.y + sin(a2) * redR1)
        close()
    }
    drawPath(path = redPath, color = Color(0xFFE53935))
    drawPath(path = redPath, color = Color(0xFFB71C1C), style = Stroke(width = 1f))

    // Inner axle drive hub (white plastic gear collar)
    val innerHubRadius = hubRadius * 0.48f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFEDEDED), Color(0xFFC0C0C0)),
            center = center,
            radius = innerHubRadius
        ),
        radius = innerHubRadius,
        center = center
    )

    drawCircle(
        color = Color(0xFF757575),
        radius = innerHubRadius,
        center = center,
        style = Stroke(width = 1f)
    )

    // Drive axle center hole (transparent/dark through hole)
    val holeRadius = innerHubRadius * 0.65f
    drawCircle(
        color = Color(0xFF141419),
        radius = holeRadius,
        center = center
    )

    // Inner Drive Axle Teeth (6 drive teeth that grab the player spindle)
    val numTeeth = 6
    val toothWidthRad = 12f * (PI / 180f).toFloat()
    for (i in 0 until numTeeth) {
        val toothAngle = (i * (360f / numTeeth)) * (PI / 180f).toFloat()
        val a1 = toothAngle - toothWidthRad / 2f
        val a2 = toothAngle + toothWidthRad / 2f
        val innerR = holeRadius - 1.5f
        val outerR = holeRadius + (innerHubRadius - holeRadius) * 0.6f

        val toothPath = Path().apply {
            moveTo(center.x + cos(a1) * innerR, center.y + sin(a1) * innerR)
            lineTo(center.x + cos(a1) * outerR, center.y + sin(a1) * outerR)
            lineTo(center.x + cos(a2) * outerR, center.y + sin(a2) * outerR)
            lineTo(center.x + cos(a2) * innerR, center.y + sin(a2) * innerR)
            close()
        }

        drawPath(path = toothPath, color = Color(0xFFF5F5F7))
        drawPath(path = toothPath, color = Color(0xFF9E9E9E), style = Stroke(width = 0.8f))
    }
}
