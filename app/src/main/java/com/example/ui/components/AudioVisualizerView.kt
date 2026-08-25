package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Aesthetic audio visualizer inspired by the reference UI:
 * Features dotted & bar spectrum with dynamic center peak in amber accent.
 */
@Composable
fun AudioVisualizerView(
    amplitudes: List<Float>,
    isPlaying: Boolean,
    accentColor: Color = Color(0xFFFF7A59),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val totalBars = 35
            val barSpacing = size.width / (totalBars + 1)
            val maxHeight = size.height * 0.9f
            val midIndex = totalBars / 2

            for (i in 0 until totalBars) {
                val distFromCenter = kotlin.math.abs(i - midIndex).toFloat()
                val centerWeight = (1.0f - (distFromCenter / (totalBars / 2f))).coerceIn(0.1f, 1.0f)

                // Map to amplitude index
                val ampIndex = (i % amplitudes.size)
                val baseAmp = amplitudes.getOrElse(ampIndex) { 0.2f }

                val barHeight = if (distFromCenter > 10) {
                    // Outer small dots/ticks
                    3.dp.toPx()
                } else {
                    val computed = (maxHeight * baseAmp * centerWeight).coerceAtLeast(3.dp.toPx())
                    computed
                }

                val x = (i + 1) * barSpacing
                val y = (size.height - barHeight) / 2f

                val isCenterBar = (i == midIndex)
                val barColor = when {
                    isCenterBar -> accentColor
                    distFromCenter <= 2 -> accentColor.copy(alpha = 0.85f)
                    distFromCenter <= 6 -> Color.White.copy(alpha = 0.65f)
                    else -> Color.White.copy(alpha = 0.3f)
                }

                val barWidth = if (isCenterBar) 2.2.dp.toPx() else 1.5.dp.toPx()

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x - barWidth / 2f, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }
    }
}
