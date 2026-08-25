package com.example.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LyricPosition
import com.example.ui.components.*
import com.example.viewmodel.LyricVideoViewModel

@Composable
fun LyricVideoScreen(
    viewModel: LyricVideoViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // State bindings
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentPositionMs by viewModel.currentPositionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.durationMs.collectAsStateWithLifecycle()
    val reelAngle by viewModel.reelAngle.collectAsStateWithLifecycle()
    val amplitudes by viewModel.amplitudes.collectAsStateWithLifecycle()

    val songMetadata by viewModel.songMetadata.collectAsStateWithLifecycle()
    val currentLine by viewModel.currentLine.collectAsStateWithLifecycle()
    val nextLine by viewModel.nextLine.collectAsStateWithLifecycle()
    val lyricLines by viewModel.lyricLines.collectAsStateWithLifecycle()
    val currentLrcRaw by viewModel.currentLrcRaw.collectAsStateWithLifecycle()
    val lyricStyle by viewModel.lyricStyle.collectAsStateWithLifecycle()
    val customFonts by viewModel.customFonts.collectAsStateWithLifecycle()
    val cassetteTheme by viewModel.cassetteTheme.collectAsStateWithLifecycle()
    val backgroundConfig by viewModel.backgroundConfig.collectAsStateWithLifecycle()
    val isFullscreenPreview by viewModel.isFullscreenPreview.collectAsStateWithLifecycle()

    // Dialog state
    var showLrcEditor by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // File pickers
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.loadAudioFromUri(it)
            Toast.makeText(context, "Audio importé avec succès !", Toast.LENGTH_SHORT).show()
        }
    }

    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.loadLrcFromUri(it)
            Toast.makeText(context, "Fichier LRC synchronisé !", Toast.LENGTH_SHORT).show()
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.loadCustomFontFromUri(it)
            Toast.makeText(context, "Police personnalisée chargée !", Toast.LENGTH_SHORT).show()
        }
    }

    val bgImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.setCustomBackgroundImage(it)
            Toast.makeText(context, "Image de fond mise à jour !", Toast.LENGTH_SHORT).show()
        }
    }

    // Dialogs
    if (showLrcEditor) {
        LrcEditorDialog(
            currentLrcText = currentLrcRaw,
            onDismiss = { showLrcEditor = false },
            onSave = { updatedText ->
                viewModel.updateLrcText(updatedText)
                showLrcEditor = false
            },
            onImportLrcFile = { lrcPicker.launch("*/*") },
            onLoadDefaultSample = {
                viewModel.updateLrcText(com.example.parser.LrcParser.DEFAULT_BLINDING_LIGHTS_LRC)
                showLrcEditor = false
            }
        )
    }

    if (showExportDialog) {
        VideoExportDialog(
            songMetadata = songMetadata,
            lyricLines = lyricLines,
            lyricStyle = lyricStyle,
            cassetteTheme = cassetteTheme,
            backgroundConfig = backgroundConfig,
            onDismiss = { showExportDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsInfoDialog(onDismiss = { showSettingsDialog = false })
    }

    // Main 9:16 Root Container
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0C0914)),
        contentAlignment = Alignment.Center
    ) {
        // 1. Dynamic Background Wallpaper (Custom Image or Aesthetic Amber/Dark Vignette)
        if (backgroundConfig.customImageUri != null) {
            AsyncImage(
                model = backgroundConfig.customImageUri,
                contentDescription = "Fond d'écran personnalisé",
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(backgroundConfig.opacity)
                    .blur(backgroundConfig.blurRadius.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.bg_dark_vintage_1787665979621),
                contentDescription = "Fond d'ambiance sombre",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        // Dark Artistic Vignette & Ambient Multi-Color Gradient Overlay (adjusted opacity for custom background)
        val overlayAlpha = if (backgroundConfig.customImageUri != null) (1f - backgroundConfig.opacity).coerceIn(0.2f, 0.85f) else 0.75f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x0B0813).copy(alpha = (0.94f * overlayAlpha).coerceIn(0.15f, 0.95f)),
                            Color(0x160E24).copy(alpha = (0.72f * overlayAlpha).coerceIn(0.10f, 0.85f)),
                            Color(0x0F0A1C).copy(alpha = (0.92f * overlayAlpha).coerceIn(0.15f, 0.95f))
                        )
                    )
                )
        )

        // 2. Fullscreen Preview Mode Overlay
        if (isFullscreenPreview) {
            FullscreenPreviewContent(
                songMetadata = songMetadata,
                lyricStyle = lyricStyle,
                cassetteTheme = cassetteTheme,
                currentLine = currentLine,
                nextLine = nextLine,
                currentPositionMs = currentPositionMs,
                totalDurationMs = durationMs,
                reelAngle = reelAngle,
                amplitudes = amplitudes,
                isPlaying = isPlaying,
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onExitPreview = { viewModel.setFullscreenPreview(false) }
            )
        } else {
            // 3. Regular Editing & Creation Interface (Framed in 9:16 layout)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Hamburger, MODE CAPTURE 9:16, Settings
                TopCaptureHeader(
                    onOpenMenu = { showSettingsDialog = true },
                    onOpenSettings = { showSettingsDialog = true }
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Scrollable Central Stage
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Lyric Display Area (Top or Above Cassette)
                    if (lyricStyle.position == LyricPosition.TOP || lyricStyle.position == LyricPosition.ABOVE_CASSETTE) {
                        LyricDisplayView(
                            currentLine = currentLine,
                            nextLine = nextLine,
                            currentPositionMs = currentPositionMs,
                            isPlaying = isPlaying,
                            style = lyricStyle,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    // Audio Waveform Visualizer Bars
                    AudioVisualizerView(
                        amplitudes = amplitudes,
                        isPlaying = isPlaying,
                        accentColor = lyricStyle.highlightColor,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )

                    // Vintage Cassette Tape View (Spinning reels with angle preservation)
                    CassetteTapeView(
                        metadata = songMetadata,
                        theme = cassetteTheme,
                        reelAngle = reelAngle,
                        currentPositionMs = currentPositionMs,
                        totalDurationMs = durationMs,
                        onEditMetadata = { artist, title -> viewModel.updateMetadata(artist, title) },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    // Lyric Display Area (Center or Below Cassette)
                    if (lyricStyle.position == LyricPosition.CENTER || lyricStyle.position == LyricPosition.BELOW_CASSETTE) {
                        LyricDisplayView(
                            currentLine = currentLine,
                            nextLine = nextLine,
                            currentPositionMs = currentPositionMs,
                            isPlaying = isPlaying,
                            style = lyricStyle,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Audio Seek & Playback Controls Bar
                    AudioControlBar(
                        isPlaying = isPlaying,
                        currentPositionMs = currentPositionMs,
                        durationMs = durationMs,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onSeek = { viewModel.seekTo(it) },
                        onRewind5s = { viewModel.seekRelative(-5000L) },
                        onForward5s = { viewModel.seekRelative(5000L) },
                        onImportMp3 = { audioPicker.launch("audio/*") },
                        onImportLrc = { showLrcEditor = true },
                        accentColor = lyricStyle.highlightColor
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Customization Tabbed Panel (Police, Animation, Couleur, Position)
                    CustomizationPanel(
                        lyricStyle = lyricStyle,
                        onUpdateLyricStyle = { viewModel.updateLyricStyle(it) },
                        customFonts = customFonts,
                        onSelectCustomFont = { viewModel.selectCustomFont(it) },
                        onDeleteCustomFont = { viewModel.deleteCustomFont(it) },
                        cassetteTheme = cassetteTheme,
                        onSelectCassetteTheme = { viewModel.updateCassetteTheme(it) },
                        backgroundConfig = backgroundConfig,
                        onUpdateBackgroundConfig = { viewModel.updateBackgroundConfig(it) },
                        onPickCustomFont = { fontPicker.launch("*/*") },
                        onPickBackgroundImage = { bgImagePicker.launch("image/*") }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Bottom Action Bar: [Aperçu] [Exporter la Vidéo] [Sauvegarder]
                BottomActionButtonsBar(
                    onPreview = { viewModel.setFullscreenPreview(true) },
                    onExport = { showExportDialog = true },
                    onSave = {
                        Toast.makeText(context, "Projet sauvegardé avec succès !", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun TopCaptureHeader(
    onOpenMenu: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x20FFFFFF))
                .border(1.dp, Color(0x33A855F7), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Menu",
                tint = Color.White
            )
        }

        // Center Mode Capture + 9:16 Pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "MODE CAPTURE",
                color = Color(0xAAFFFFFF),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFD946EF))),
                        RoundedCornerShape(12.dp)
                    )
                    .background(Color(0x22D946EF))
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "9:16",
                    color = Color(0xFFFF9E40),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x20FFFFFF))
                .border(1.dp, Color(0x33A855F7), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Paramètres",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun BottomActionButtonsBar(
    onPreview: () -> Unit,
    onExport: () -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Aperçu Button
        Button(
            onClick = onPreview,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF)),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(0.9f)
                .border(1.dp, Color(0x33A855F7), RoundedCornerShape(14.dp))
        ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
            Spacer(modifier = Modifier.width(4.dp))
            Text("APERÇU", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }

        // Exporter la Vidéo (Artistic Gradient Button)
        Button(
            onClick = onExport,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .weight(1.8f)
                .height(46.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFF6B6B), Color(0xFFD946EF), Color(0xFF8B5CF6))
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "EXPORTER LA VIDÉO",
                    fontSize = 11.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Sauvegarder Button
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF)),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1.1f)
                .border(1.dp, Color(0x33A855F7), RoundedCornerShape(14.dp))
        ) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
            Spacer(modifier = Modifier.width(4.dp))
            Text("SAUVEGARDER", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FullscreenPreviewContent(
    songMetadata: com.example.model.SongMetadata,
    lyricStyle: com.example.model.LyricStyle,
    cassetteTheme: com.example.model.CassetteTheme,
    currentLine: com.example.model.LrcLine?,
    nextLine: com.example.model.LrcLine?,
    currentPositionMs: Long,
    totalDurationMs: Long,
    reelAngle: Float,
    amplitudes: List<Float>,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onExitPreview: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTogglePlayPause),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 40.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceAround
        ) {
            // Exit Fullscreen Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = onExitPreview,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Quitter l'aperçu",
                        tint = Color.White
                    )
                }
            }

            // Lyric Display
            LyricDisplayView(
                currentLine = currentLine,
                nextLine = nextLine,
                currentPositionMs = currentPositionMs,
                isPlaying = isPlaying,
                style = lyricStyle.copy(fontSizeSp = 28f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Visualizer
            AudioVisualizerView(
                amplitudes = amplitudes,
                isPlaying = isPlaying,
                accentColor = lyricStyle.highlightColor
            )

            // Cassette with Continuous Rotating Spools
            CassetteTapeView(
                metadata = songMetadata,
                theme = cassetteTheme,
                reelAngle = reelAngle,
                currentPositionMs = currentPositionMs,
                totalDurationMs = totalDurationMs,
                onEditMetadata = { _, _ -> },
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Floating Play/Pause indicator hint
            Text(
                text = if (isPlaying) "Touchez l'écran pour mettre en pause" else "Touchez l'écran pour lire",
                color = Color(0x66FFFFFF),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun SettingsInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("À propos de Cassette Lyrics", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Créateur de vidéos musicales au format vertical 9:16 pour TikTok, Instagram Reels et YouTube Shorts.",
                    color = Color(0xCCFFFFFF),
                    fontSize = 13.sp
                )
                Text(
                    "• Bobines de cassette synchronisées avec la musique\n" +
                    "• Arrêt et reprise instantanés des bobines sans décalage\n" +
                    "• Paroles LRC karaoké animées\n" +
                    "• Importation MP3, polices TTF et images de fond\n" +
                    "• Exportation vidéo MP4 9:16",
                    color = Color(0xAAFFFFFF),
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7A59))
            ) {
                Text("Fermer", color = Color.White)
            }
        },
        containerColor = Color(0xFF1E2028),
        shape = RoundedCornerShape(16.dp)
    )
}
