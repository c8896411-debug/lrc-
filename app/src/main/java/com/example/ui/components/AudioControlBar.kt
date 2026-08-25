package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AudioControlBar(
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onRewind5s: () -> Unit,
    onForward5s: () -> Unit,
    onImportMp3: () -> Unit,
    onImportLrc: () -> Unit,
    accentColor: Color = Color(0xFFFF7A59),
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableStateOf(0f) }

    val currentSec = currentPositionMs / 1000
    val totalSec = durationMs / 1000
    val formattedCurrent = String.format("%02d:%02d", currentSec / 60, currentSec % 60)
    val formattedTotal = String.format("%02d:%02d", totalSec / 60, totalSec % 60)

    val sliderProgress = if (isDragging) {
        dragProgress
    } else {
        (currentPositionMs.toFloat() / durationMs.coerceAtLeast(1000L).toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Sleek Time Slider
        Slider(
            value = sliderProgress,
            onValueChange = {
                isDragging = true
                dragProgress = it
            },
            onValueChangeFinished = {
                isDragging = false
                val targetMs = (dragProgress * durationMs).toLong()
                onSeek(targetMs)
            },
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color(0x33FFFFFF)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        )

        // 2. Timestamps Row: 00:12 and 03:21
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formattedCurrent,
                color = Color(0xAAFFFFFF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = formattedTotal,
                color = Color(0xAAFFFFFF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Playback Controls Row: [MP3]  [◀◀]  [ ▶ / ⏸ ]  [▶▶]  [LRC]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // MP3 Import Button
            CircularMediaButton(
                label = "MP3",
                icon = Icons.Default.AudioFile,
                onClick = onImportMp3
            )

            // Rewind 5s Button
            IconButton(
                onClick = onRewind5s,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0x22FFFFFF))
                    .border(1.dp, Color(0x33A855F7), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Replay5,
                    contentDescription = "Reculer de 5s",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Big Center Glowing Play/Pause Button
            PlayPauseGlowButton(
                isPlaying = isPlaying,
                accentColor = accentColor,
                onClick = onTogglePlayPause
            )

            // Forward 5s Button
            IconButton(
                onClick = onForward5s,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0x22FFFFFF))
                    .border(1.dp, Color(0x33A855F7), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Forward5,
                    contentDescription = "Avancer de 5s",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // LRC Import / Edit Button
            CircularMediaButton(
                label = "LRC",
                icon = Icons.Default.Description,
                onClick = onImportLrc
            )
        }
    }
}

@Composable
private fun PlayPauseGlowButton(
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.05f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "play_scale"
    )

    Box(
        modifier = Modifier
            .size(68.dp)
            .scale(scale)
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                ambientColor = Color(0xFFD946EF),
                spotColor = Color(0xFFFF6B6B)
            )
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3B1E38),
                        Color(0xFF1B1425),
                        Color(0xFF0F0B15)
                    )
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFFFF6B6B),
                        Color(0xFFD946EF),
                        Color(0xFFA855F7),
                        Color(0xFFFF9E40),
                        Color(0xFFFF6B6B)
                    )
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Lecture",
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
    }
}

@Composable
private fun CircularMediaButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0x22FFFFFF))
                .border(1.dp, Color(0x33A855F7), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color(0xDDFFFFFF),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}
