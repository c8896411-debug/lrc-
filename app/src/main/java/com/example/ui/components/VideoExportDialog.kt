package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.export.VideoExporter
import com.example.model.*
import kotlinx.coroutines.launch

@Composable
fun VideoExportDialog(
    songMetadata: SongMetadata,
    lyricLines: List<LrcLine>,
    lyricStyle: LyricStyle,
    cassetteTheme: CassetteTheme,
    backgroundConfig: BackgroundConfig? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedDuration by remember { mutableStateOf(15) } // 15s or 30s
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0f) }
    var exportedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (!isExporting) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF181A24),
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exporter la Vidéo 9:16",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isExporting) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (exportedVideoUri != null) {
                    // Success View
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Succès",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Vidéo générée avec succès !",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Format vertical 9:16 (MP4 / H.264)\nEnregistrée dans votre Galerie (Films/CassetteLyrics)",
                        color = Color(0xAAFFFFFF),
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val shareIntent = VideoExporter.shareVideoIntent(context, exportedVideoUri!!)
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Partager la vidéo"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF7A59)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Partager", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Terminer")
                        }
                    }
                } else if (isExporting) {
                    // Export Progress View
                    CircularProgressIndicator(
                        progress = { exportProgress },
                        color = Color(0xFFFF7A59),
                        trackColor = Color(0x33FFFFFF),
                        modifier = Modifier.size(60.dp),
                        strokeWidth = 5.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Encodage de la vidéo... ${(exportProgress * 100).toInt()}%",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Rendu des bobines animées et des paroles synchronisées",
                        color = Color(0x88FFFFFF),
                        fontSize = 11.sp
                    )
                } else {
                    // Export Configuration View
                    Text(
                        text = "Choisissez la durée du clip vidéo pour les réseaux sociaux (TikTok, Reels, Shorts) :",
                        color = Color(0xCCFFFFFF),
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DurationOptionCard(
                            title = "Story / Reel (15s)",
                            duration = 15,
                            isSelected = selectedDuration == 15,
                            onSelect = { selectedDuration = 15 },
                            modifier = Modifier.weight(1f)
                        )
                        DurationOptionCard(
                            title = "Short / TikTok (30s)",
                            duration = 30,
                            isSelected = selectedDuration == 30,
                            onSelect = { selectedDuration = 30 },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = Color(0xFFFF5252),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = {
                            isExporting = true
                            errorMessage = null
                            coroutineScope.launch {
                                val result = VideoExporter.exportLyricVideoMp4(
                                    context = context,
                                    songMetadata = songMetadata,
                                    lyricLines = lyricLines,
                                    lyricStyle = lyricStyle,
                                    cassetteTheme = cassetteTheme,
                                    backgroundConfig = backgroundConfig,
                                    durationSeconds = selectedDuration,
                                    onProgress = { exportProgress = it }
                                )
                                isExporting = false
                                result.fold(
                                    onSuccess = { uri -> exportedVideoUri = uri },
                                    onFailure = { err -> errorMessage = "Erreur: ${err.localizedMessage}" }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF7A59)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Générer la vidéo MP4 (9:16)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationOptionCard(
    title: String,
    duration: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0x33FF7A59) else Color(0x18FFFFFF))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color(0xFFFF7A59) else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${duration}s",
                color = if (isSelected) Color(0xFFFF7A59) else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = Color(0xAAFFFFFF),
                fontSize = 10.sp
            )
        }
    }
}
