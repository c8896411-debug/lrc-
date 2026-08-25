package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerEngine
import com.example.model.*
import com.example.parser.LrcParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class LyricVideoViewModel(application: Application) : AndroidViewModel(application) {

    val audioEngine = AudioPlayerEngine(application)

    val isPlaying = audioEngine.isPlaying
    val currentPositionMs = audioEngine.currentPositionMs
    val durationMs = audioEngine.durationMs
    val reelAngle = audioEngine.reelAngle
    val amplitudes = audioEngine.amplitudes

    private val _songMetadata = MutableStateFlow(
        SongMetadata(
            title = "Blinding Lights",
            artist = "The Weeknd",
            durationMs = 201000L
        )
    )
    val songMetadata = _songMetadata.asStateFlow()

    private val _currentLrcRaw = MutableStateFlow(LrcParser.DEFAULT_BLINDING_LIGHTS_LRC)
    val currentLrcRaw = _currentLrcRaw.asStateFlow()

    private val _lyricLines = MutableStateFlow<List<LrcLine>>(emptyList())
    val lyricLines = _lyricLines.asStateFlow()

    private val _lyricStyle = MutableStateFlow(LyricStyle())
    val lyricStyle = _lyricStyle.asStateFlow()

    private val _cassetteTheme = MutableStateFlow(CassetteThemes.VINTAGE_AMBER)
    val cassetteTheme = _cassetteTheme.asStateFlow()

    private val _backgroundConfig = MutableStateFlow(BackgroundConfig())
    val backgroundConfig = _backgroundConfig.asStateFlow()

    private val _isFullscreenPreview = MutableStateFlow(false)
    val isFullscreenPreview = _isFullscreenPreview.asStateFlow()

    // Active & Next lyric lines calculated from current playback position
    val currentLine: StateFlow<LrcLine?> = combine(lyricLines, currentPositionMs) { lines, posMs ->
        if (lines.isEmpty()) return@combine null
        val found = lines.find { posMs in it.startMs..it.endMs }
        found ?: lines.lastOrNull { it.startMs <= posMs } ?: lines.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val nextLine: StateFlow<LrcLine?> = combine(lyricLines, currentPositionMs) { lines, posMs ->
        if (lines.isEmpty()) return@combine null
        val currentIndex = lines.indexOfLast { it.startMs <= posMs }
        if (currentIndex in 0 until lines.size - 1) {
            lines[currentIndex + 1]
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Parse initial lyrics
        _lyricLines.value = LrcParser.parse(_currentLrcRaw.value)
    }

    fun togglePlayPause() {
        audioEngine.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        audioEngine.seekTo(positionMs)
    }

    fun seekRelative(offsetMs: Long) {
        audioEngine.seekRelative(offsetMs)
    }

    fun updateMetadata(artist: String, title: String) {
        _songMetadata.value = _songMetadata.value.copy(
            artist = artist.ifBlank { "Artiste Inconnu" },
            title = title.ifBlank { "Titre de la chanson" }
        )
    }

    fun updateLyricStyle(newStyle: LyricStyle) {
        _lyricStyle.value = newStyle
    }

    fun updateCassetteTheme(theme: CassetteTheme) {
        _cassetteTheme.value = theme
    }

    fun updateBackgroundConfig(config: BackgroundConfig) {
        _backgroundConfig.value = config
    }

    fun setFullscreenPreview(active: Boolean) {
        _isFullscreenPreview.value = active
    }

    fun loadAudioFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            var extractedTitle: String? = null
            var extractedArtist: String? = null

            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                extractedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                extractedArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                retriever.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            launch(Dispatchers.Main) {
                _songMetadata.value = _songMetadata.value.copy(
                    title = extractedTitle ?: "Ma Chanson",
                    artist = extractedArtist ?: "Artiste",
                    audioUri = uri,
                    isCustomAudio = true
                )
                audioEngine.loadCustomAudio(uri) { dur ->
                    _songMetadata.value = _songMetadata.value.copy(durationMs = dur)
                }
            }
        }
    }

    fun updateLrcText(newText: String) {
        _currentLrcRaw.value = newText
        _lyricLines.value = LrcParser.parse(newText)
    }

    fun loadLrcFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader().readText()
                } ?: return@launch

                launch(Dispatchers.Main) {
                    updateLrcText(content)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadCustomFontFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val fontFile = File(context.cacheDir, "custom_font_${System.currentTimeMillis()}.ttf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(fontFile).use { output ->
                        input.copyTo(output)
                    }
                }

                val typeface = Typeface.createFromFile(fontFile)
                if (typeface != null) {
                    val customFamily = FontFamily(typeface)
                    launch(Dispatchers.Main) {
                        _lyricStyle.value = _lyricStyle.value.copy(
                            fontChoice = BuiltInFont.CUSTOM,
                            customFontName = "Police perso"
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setCustomBackgroundImage(uri: Uri?) {
        _backgroundConfig.value = _backgroundConfig.value.copy(customImageUri = uri)
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
