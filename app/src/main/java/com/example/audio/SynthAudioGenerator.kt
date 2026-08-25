package com.example.audio

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

object SynthAudioGenerator {

    /**
     * Generates an energetic 80s synthwave demo track in PCM/WAV format
     * saved to app cache directory. Returns the File.
     */
    fun getOrCreateDemoWav(context: Context): File {
        val cacheFile = File(context.cacheDir, "demo_synthwave.wav")
        if (cacheFile.exists() && cacheFile.length() > 100_000) {
            return cacheFile
        }

        try {
            generateSynthwaveWav(cacheFile)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return cacheFile
    }

    private fun generateSynthwaveWav(outFile: File) {
        val sampleRate = 44100
        val durationSeconds = 120 // 2 minutes
        val totalSamples = sampleRate * durationSeconds

        // Frequencies for "Blinding Lights" key (F minor / Eb / Db / Ab)
        val melodyNotes = listOf(
            659.25, 659.25, 587.33, 523.25, 587.33, 523.25, 440.0, 392.0,
            523.25, 587.33, 659.25, 587.33, 523.25, 440.0, 392.0, 440.0
        )
        val bassNotes = listOf(174.61, 155.56, 138.59, 207.65) // F, Eb, Db, Ab

        val bpm = 171.0
        val beatDuration = 60.0 / bpm
        val samplesPerBeat = (sampleRate * beatDuration).toInt()

        val pcmData = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val currentBeat = (t / beatDuration).toInt()

            // Bass note
            val bassFreq = bassNotes[(currentBeat / 8) % bassNotes.size]
            val bassWave = sin(2 * PI * bassFreq * t) * 0.35 +
                    sin(2 * PI * bassFreq * 2 * t) * 0.15

            // Melody synth
            val melodyIndex = (currentBeat * 2) % melodyNotes.size
            val melodyFreq = melodyNotes[melodyIndex]
            val melodyWave = (sin(2 * PI * melodyFreq * t) +
                    0.5 * sin(2 * PI * melodyFreq * 2 * t) +
                    0.25 * sin(2 * PI * melodyFreq * 3 * t)) * 0.28

            // Pad / chord synth
            val padFreq = bassFreq * 2.0
            val padWave = (sin(2 * PI * padFreq * t) + sin(2 * PI * (padFreq * 1.25) * t)) * 0.12

            // Beat: Kick on beat, snare on 2 and 4, hihat on eighths
            val beatPhase = (i % samplesPerBeat).toDouble() / samplesPerBeat
            val subBeatPhase = (i % (samplesPerBeat / 2)).toDouble() / (samplesPerBeat / 2)

            // Kick drum
            val isKick = (currentBeat % 2 == 0)
            val kickDecay = if (isKick) Math.exp(-beatPhase * 18.0) else 0.0
            val kickFreq = 120.0 * Math.exp(-beatPhase * 15.0) + 45.0
            val kick = sin(2 * PI * kickFreq * t) * kickDecay * 0.45

            // Snare drum
            val isSnare = (currentBeat % 2 == 1)
            val snareDecay = if (isSnare) Math.exp(-beatPhase * 12.0) else 0.0
            val snareNoise = ((Math.random() * 2.0 - 1.0) * 0.6 + sin(2 * PI * 220.0 * t) * 0.4) * snareDecay * 0.35

            // Hi-hat
            val hihatDecay = Math.exp(-subBeatPhase * 25.0)
            val hihat = (Math.random() * 2.0 - 1.0) * hihatDecay * 0.12

            val combined = (bassWave + melodyWave + padWave + kick + snareNoise + hihat).coerceIn(-1.0, 1.0)
            pcmData[i] = (combined * Short.MAX_VALUE).toInt().toShort()
        }

        writeWavFile(outFile, pcmData, sampleRate)
    }

    private fun writeWavFile(file: File, pcmData: ShortArray, sampleRate: Int) {
        val totalAudioLen = pcmData.size * 2L
        val totalDataLen = totalAudioLen + 36
        val channels = 1
        val byteRate = sampleRate * channels * 2

        val header = ByteArray(44)
        val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        buffer.put("RIFF".toByteArray())
        buffer.putInt(totalDataLen.toInt())
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16) // Subchunk1Size (16 for PCM)
        buffer.putShort(1.toShort()) // AudioFormat (1 for PCM)
        buffer.putShort(channels.toShort()) // NumChannels
        buffer.putInt(sampleRate) // SampleRate
        buffer.putInt(byteRate) // ByteRate
        buffer.putShort((channels * 2).toShort()) // BlockAlign
        buffer.putShort(16.toShort()) // BitsPerSample
        buffer.put("data".toByteArray())
        buffer.putInt(totalAudioLen.toInt())

        FileOutputStream(file).use { fos ->
            fos.write(header)
            val byteBuf = ByteBuffer.allocate(pcmData.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in pcmData) {
                byteBuf.putShort(sample)
            }
            fos.write(byteBuf.array())
        }
    }
}
