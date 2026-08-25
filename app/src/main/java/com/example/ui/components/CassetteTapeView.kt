package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CassetteTheme
import com.example.model.SongMetadata

@Composable
fun CassetteTapeView(
    metadata: SongMetadata,
    theme: CassetteTheme,
    reelAngle: Float,
    currentPositionMs: Long,
    totalDurationMs: Long,
    onEditMetadata: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Tape transfer physics: Left reel empties as right reel fills up
    val progress = (currentPositionMs.toFloat() / totalDurationMs.coerceAtLeast(1000L).toFloat())
        .coerceIn(0f, 1f)
    val leftTapeFullness = 1.0f - (progress * 0.75f) // 1.0 down to 0.25
    val rightTapeFullness = 0.25f + (progress * 0.75f) // 0.25 up to 1.0

    var showEditDialog by remember { mutableStateOf(false) }

    if (showEditDialog) {
        MetadataEditDialog(
            currentArtist = metadata.artist,
            currentTitle = metadata.title,
            onDismiss = { showEditDialog = false },
            onSave = { newArtist, newTitle ->
                onEditMetadata(newArtist, newTitle)
                showEditDialog = false
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .aspectRatio(1.58f), // Standard compact cassette aspect ratio
        contentAlignment = Alignment.Center
    ) {
        // 1. Ambient warm backlight glow around cassette
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                theme.ambientGlowColor.copy(alpha = 0.45f),
                                theme.ambientGlowColor.copy(alpha = 0.15f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.width * 0.65f
                        ),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                    )
                }
        )

        // 2. Main Cassette Outer Acrylic Shell
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(elevation = 18.dp, shape = RoundedCornerShape(14.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2C2D35),
                            Color(0xFF191A20),
                            Color(0xFF101116)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF5E606E), Color(0xFF2A2B33), Color(0xFF454652))
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            // Cassette body details (Corner screws + metallic bevel highlights)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Draw corner screws
                val screwMargin = 12.dp.toPx()
                val screwRadius = 4.5.dp.toPx()
                val screwOffsets = listOf(
                    Offset(screwMargin, screwMargin),
                    Offset(w - screwMargin, screwMargin),
                    Offset(screwMargin, h - screwMargin),
                    Offset(w - screwMargin, h - screwMargin),
                    Offset(w / 2f, h * 0.76f) // Center screw
                )

                for (pos in screwOffsets) {
                    // Screw socket
                    drawCircle(color = Color(0xFF0D0E12), radius = screwRadius + 1.5f, center = pos)
                    drawCircle(color = Color(0xFF2E303A), radius = screwRadius, center = pos)
                    // Screw cross thread
                    drawLine(
                        color = Color(0xFF0F1015),
                        start = Offset(pos.x - screwRadius * 0.7f, pos.y),
                        end = Offset(pos.x + screwRadius * 0.7f, pos.y),
                        strokeWidth = 1.8f
                    )
                    drawLine(
                        color = Color(0xFF0F1015),
                        start = Offset(pos.x, pos.y - screwRadius * 0.7f),
                        end = Offset(pos.x, pos.y + screwRadius * 0.7f),
                        strokeWidth = 1.8f
                    )
                }

                // Top & bottom chamfer highlights
                drawLine(
                    color = Color(0x33FFFFFF),
                    start = Offset(20.dp.toPx(), 4.dp.toPx()),
                    end = Offset(w - 20.dp.toPx(), 4.dp.toPx()),
                    strokeWidth = 1f
                )
            }

            // 3. Vintage Paper Label Layer
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.labelBgColor)
                    .border(1.dp, Color(0x33000000), RoundedCornerShape(8.dp))
            ) {
                // Top Header Section: ARTISTE, SONG, SIDE A
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEditDialog = true }
                    ) {
                        // ARTISTE
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ARTISTE :",
                                color = theme.accentRedColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = metadata.artist,
                                color = theme.textColor,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Cursive,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Thin separator line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.8.dp)
                                .background(Color(0x33000000))
                                .padding(vertical = 1.dp)
                        )

                        // SONG
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SONG :",
                                color = theme.accentRedColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = metadata.title,
                                color = theme.textColor,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Cursive,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Thin separator line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.8.dp)
                                .background(Color(0x33000000))
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // SIDE A RED BADGE
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(theme.accentRedColor, RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = metadata.side,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "SIDE",
                            color = theme.textColor.copy(alpha = 0.8f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                // 4. Center Transparent Tape Window (Hosts Left & Right Spools)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF14151B), Color(0xFF0A0B0F), Color(0xFF16171E))
                            )
                        )
                        .border(1.5.dp, Color(0xFF383A48), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    // Tape connecting ribbon across window
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val leftCenter = Offset(w * 0.28f, h * 0.5f)
                        val rightCenter = Offset(w * 0.72f, h * 0.5f)

                        // Bottom connecting tape ribbon path
                        val tapePath = Path().apply {
                            moveTo(leftCenter.x, leftCenter.y + 24.dp.toPx())
                            lineTo(rightCenter.x, rightCenter.y + 24.dp.toPx())
                        }
                        drawPath(
                            path = tapePath,
                            color = theme.tapeColor,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Acrylic Glass Window Reflection Highlights
                        val shinePath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w * 0.45f, 0f)
                            lineTo(w * 0.15f, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = shinePath,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0x18FFFFFF), Color.Transparent)
                            )
                        )
                    }

                    // Left & Right Spools Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Reel (Counter-clockwise rotation, tape shrinks)
                        TapeSpoolReel(
                            rotationAngle = -reelAngle,
                            tapeFullness = leftTapeFullness,
                            tapeColor = theme.tapeColor,
                            size = 80.dp
                        )

                        // Center Window Scale Indicator (100 ... 50 ... 0)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "100  50  0",
                                color = Color(0x88FFFFFF),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(3.dp)
                                    .background(Color(0x44FFFFFF), RoundedCornerShape(1.dp))
                            )
                        }

                        // Right Reel (Counter-clockwise rotation, tape expands)
                        TapeSpoolReel(
                            rotationAngle = -reelAngle,
                            tapeFullness = rightTapeFullness,
                            tapeColor = theme.tapeColor,
                            size = 80.dp
                        )
                    }
                }

                // 5. Bottom Label Footer: TYPE I, CHF60, NOISE REDUCTION
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = metadata.tapeType,
                        color = theme.textColor.copy(alpha = 0.85f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 9.sp
                    )

                    // Big CHF60 Center Logo
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "CHF",
                            color = theme.accentRedColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "60",
                            color = theme.textColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Text(
                        text = metadata.noiseReduction,
                        color = theme.textColor.copy(alpha = 0.85f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 6. Bottom Textured Trapezoid Drive Section
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(24.dp)
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                    .background(Color(0xFF14151B))
                    .border(1.dp, Color(0xFF2E303D), RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Center head access opening
                    drawRoundRect(
                        color = Color(0xFF0A0B0E),
                        topLeft = Offset(w * 0.35f, h * 0.15f),
                        size = Size(w * 0.3f, h * 0.7f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )

                    // Left & right guide roller holes
                    drawCircle(color = Color(0xFF0A0B0E), radius = 3.dp.toPx(), center = Offset(w * 0.18f, h * 0.5f))
                    drawCircle(color = Color(0xFF0A0B0E), radius = 3.dp.toPx(), center = Offset(w * 0.82f, h * 0.5f))
                }
            }
        }
    }
}

@Composable
fun MetadataEditDialog(
    currentArtist: String,
    currentTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var artist by remember { mutableStateOf(currentArtist) }
    var title by remember { mutableStateOf(currentTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Personnaliser la cassette",
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Entrez le nom de l'artiste et le titre de la chanson à inscrire sur l'étiquette de la cassette :",
                    fontSize = 13.sp,
                    color = Color(0xCCFFFFFF)
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artiste") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF7A59),
                        focusedLabelColor = Color(0xFFFF7A59),
                        unfocusedTextColor = Color.White,
                        focusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de la chanson") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF7A59),
                        focusedLabelColor = Color(0xFFFF7A59),
                        unfocusedTextColor = Color.White,
                        focusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(artist, title) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7A59))
            ) {
                Text("Enregistrer", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = Color(0xAAFFFFFF))
            }
        },
        containerColor = Color(0xFF1E2028),
        shape = RoundedCornerShape(16.dp)
    )
}
