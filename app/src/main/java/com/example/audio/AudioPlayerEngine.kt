package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

class AudioPlayerEngine(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(120_000L)
    val durationMs = _durationMs.asStateFlow()

    // Reel physics: Exact continuous rotation preserved across play/pause
    private val _reelAngle = MutableStateFlow(0f)
    val reelAngle = _reelAngle.asStateFlow()

    // Visualizer amplitudes (16 to 32 frequency bands)
    private val _amplitudes = MutableStateFlow(List(24) { 0.15f })
    val amplitudes = _amplitudes.asStateFlow()

    private var lastUpdateNanos: Long = 0L
    private val degreesPerSecond = 160f // RPM rotation speed for cassette reel

    init {
        loadDemoTrack()
    }

    private fun loadDemoTrack() {
        coroutineScope.launch(Dispatchers.IO) {
            val demoFile = SynthAudioGenerator.getOrCreateDemoWav(context)
            launch(Dispatchers.Main) {
                initPlayerWithFile(demoFile)
            }
        }
    }

    fun loadCustomAudio(uri: Uri, onDurationFound: ((Long) -> Unit)? = null) {
        release()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                setOnPreparedListener { player ->
                    val dur = player.duration.toLong().coerceAtLeast(1000L)
                    _durationMs.value = dur
                    onDurationFound?.invoke(dur)
                }
                setOnCompletionListener {
                    _isPlaying.value = false
                    _currentPositionMs.value = 0L
                    stopProgressTracker()
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun initPlayerWithFile(file: File) {
        if (!file.exists()) return
        release()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { player ->
                    _durationMs.value = player.duration.toLong().coerceAtLeast(1000L)
                }
                setOnCompletionListener {
                    _isPlaying.value = false
                    _currentPositionMs.value = 0L
                    stopProgressTracker()
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun play() {
        val mp = mediaPlayer ?: return
        if (!mp.isPlaying) {
            try {
                mp.start()
                _isPlaying.value = true
                lastUpdateNanos = System.nanoTime()
                startProgressTracker()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            try {
                mp.pause()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        _isPlaying.value = false
        stopProgressTracker()
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _durationMs.value)
        try {
            mp.seekTo(clamped.toInt())
            _currentPositionMs.value = clamped
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun seekRelative(offsetMs: Long) {
        val target = (_currentPositionMs.value + offsetMs).coerceIn(0L, _durationMs.value)
        seekTo(target)
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        lastUpdateNanos = System.nanoTime()

        progressJob = coroutineScope.launch {
            while (isActive && _isPlaying.value) {
                val mp = mediaPlayer
                val now = System.nanoTime()
                val deltaSec = (now - lastUpdateNanos) / 1_000_000_000.0f
                lastUpdateNanos = now

                // Seamless reel angle rotation
                val newAngle = (_reelAngle.value + degreesPerSecond * deltaSec) % 360f
                _reelAngle.value = newAngle

                if (mp != null && mp.isPlaying) {
                    try {
                        val currentMs = mp.currentPosition.toLong()
                        _currentPositionMs.value = currentMs
                    } catch (e: Exception) {
                        // ignore transient
                    }
                }

                // Generate dynamic visualizer bars with energetic rhythm
                val posSec = _currentPositionMs.value / 1000.0
                val bpmFactor = sin(posSec * 5.7) * 0.4 + 0.6
                val newAmps = List(24) { i ->
                    val freqPhase = (i * 0.4) + posSec * 4.2
                    val wave = (sin(freqPhase) * 0.5 + 0.5) * bpmFactor
                    val randomJitter = (Math.random().toFloat() * 0.15f)
                    (wave.toFloat() * 0.85f + randomJitter).coerceIn(0.08f, 1.0f)
                }
                _amplitudes.value = newAmps

                delay(16L) // ~60 FPS
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
        // On pause, dampen visualizer bars slightly but preserve reel angle!
        val currentAmps = _amplitudes.value
        _amplitudes.value = currentAmps.map { (it * 0.3f).coerceAtLeast(0.05f) }
    }

    fun release() {
        stopProgressTracker()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null
        _isPlaying.value = false
    }
}
