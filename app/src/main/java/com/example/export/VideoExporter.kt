package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.media.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object VideoExporter {

    /**
     * Renders a 9:16 vertical Lyric Video (MP4) using Android's hardware MediaCodec & MediaMuxer.
     * Encodes 1080x1920 (or 720x1280) H.264 video with spinning cassette reels, audio waveform, and synchronized lyrics.
     */
    suspend fun exportLyricVideoMp4(
        context: Context,
        songMetadata: SongMetadata,
        lyricLines: List<LrcLine>,
        lyricStyle: LyricStyle,
        cassetteTheme: CassetteTheme,
        durationSeconds: Int = 15, // Export clip length (15s, 30s, or full)
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val width = 720
            val height = 1280
            val frameRate = 30
            val totalFrames = durationSeconds * frameRate
            val bitRate = 4_000_000

            val outputFile = File(context.cacheDir, "lyric_video_${System.currentTimeMillis()}.mp4")
            if (outputFile.exists()) outputFile.delete()

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var muxerStarted = false

            val bufferInfo = MediaCodec.BufferInfo()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = 32f
                typeface = Typeface.DEFAULT_BOLD
                color = AndroidColor.WHITE
            }

            for (frame in 0 until totalFrames) {
                val currentMs = ((frame.toFloat() / frameRate) * 1000).toLong()
                val reelAngle = (frame * 6f) % 360f // spinning reel angle

                // Find active lyric line
                val activeLine = lyricLines.find { currentMs in it.startMs..it.endMs }
                    ?: lyricLines.firstOrNull { it.startMs <= currentMs }
                    ?: LrcLine(0L, 5000L, songMetadata.title)

                // Lock hardware canvas from encoder input surface
                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }

                // 1. Draw 9:16 Dark Aesthetic Background
                canvas.drawColor(AndroidColor.rgb(15, 16, 22))
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(40, 255, 122, 89)
                }
                canvas.drawCircle(width / 2f, height * 0.55f, width * 0.45f, bgPaint)

                // 2. Draw Top Lyric Display
                val min = activeLine.startMs / 60000
                val sec = (activeLine.startMs % 60000) / 1000
                val hundredths = (activeLine.startMs % 1000) / 10
                textPaint.textSize = 22f
                textPaint.color = AndroidColor.argb(160, 255, 255, 255)
                canvas.drawText(String.format("[%02d:%02d.%02d]", min, sec, hundredths), width / 2f, height * 0.22f, textPaint)

                textPaint.textSize = 38f
                textPaint.color = AndroidColor.rgb(255, 122, 89)
                canvas.drawText(activeLine.text, width / 2f, height * 0.27f, textPaint)

                // 3. Draw Audio Visualizer Bars
                val numBars = 25
                val barSpacing = width / (numBars + 1).toFloat()
                for (b in 0 until numBars) {
                    val dist = kotlin.math.abs(b - numBars / 2)
                    val wave = (sin(frame * 0.2 + b * 0.5) * 0.5 + 0.5).toFloat()
                    val barH = (30f * wave + 10f).coerceAtLeast(6f)
                    val bx = (b + 1) * barSpacing
                    val by = height * 0.36f
                    paint.color = if (dist <= 2) AndroidColor.rgb(255, 122, 89) else AndroidColor.argb(140, 255, 255, 255)
                    canvas.drawRect(bx - 3f, by - barH / 2f, bx + 3f, by + barH / 2f, paint)
                }

                // 4. Draw Cassette Body Frame
                val cassLeft = width * 0.08f
                val cassTop = height * 0.42f
                val cassRight = width * 0.92f
                val cassBottom = height * 0.72f

                // Outer casing
                paint.color = AndroidColor.rgb(32, 33, 40)
                canvas.drawRoundRect(cassLeft, cassTop, cassRight, cassBottom, 20f, 20f, paint)

                // Label
                val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(232, 224, 210) }
                canvas.drawRoundRect(cassLeft + 16f, cassTop + 14f, cassRight - 16f, cassBottom - 14f, 12f, 12f, lblPaint)

                // Label Text (Artist / Title)
                val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.rgb(229, 57, 53)
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                }
                canvas.drawText("ARTISTE :", cassLeft + 70f, cassTop + 42f, labelTextPaint)
                labelTextPaint.color = AndroidColor.rgb(30, 30, 30)
                canvas.drawText(songMetadata.artist, cassLeft + 180f, cassTop + 42f, labelTextPaint)

                labelTextPaint.color = AndroidColor.rgb(229, 57, 53)
                canvas.drawText("SONG :", cassLeft + 60f, cassTop + 72f, labelTextPaint)
                labelTextPaint.color = AndroidColor.rgb(30, 30, 30)
                canvas.drawText(songMetadata.title, cassLeft + 180f, cassTop + 72f, labelTextPaint)

                // Side A Badge
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(229, 57, 53) }
                canvas.drawRect(cassRight - 65f, cassTop + 24f, cassRight - 35f, cassTop + 54f, badgePaint)
                labelTextPaint.color = AndroidColor.WHITE
                canvas.drawText("A", cassRight - 50f, cassTop + 46f, labelTextPaint)

                // Spools Center Window
                val winLeft = cassLeft + 26f
                val winTop = cassTop + 85f
                val winRight = cassRight - 26f
                val winBottom = cassBottom - 50f
                paint.color = AndroidColor.rgb(18, 19, 24)
                canvas.drawRoundRect(winLeft, winTop, winRight, winBottom, 10f, 10f, paint)

                // Draw Left & Right Spools with Rotation
                val spoolRadius = (winBottom - winTop) * 0.42f
                val leftSpoolX = winLeft + (winRight - winLeft) * 0.28f
                val rightSpoolX = winLeft + (winRight - winLeft) * 0.72f
                val spoolY = (winTop + winBottom) / 2f

                drawSpoolOnCanvas(canvas, leftSpoolX, spoolY, spoolRadius, -reelAngle)
                drawSpoolOnCanvas(canvas, rightSpoolX, spoolY, spoolRadius, -reelAngle)

                // Bottom CHF60
                val chfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 28f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                chfPaint.color = AndroidColor.rgb(229, 57, 53)
                canvas.drawText("CHF60", width / 2f, cassBottom - 20f, chfPaint)

                inputSurface.unlockCanvasAndPost(canvas)

                // Drain encoder output
                while (true) {
                    val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, 0)
                    if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    } else if (outputBufferIndex >= 0) {
                        val outputBuffer = encoder.getOutputBuffer(outputBufferIndex)
                        if (outputBuffer != null && bufferInfo.size > 0 && muxerStarted) {
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            bufferInfo.presentationTimeUs = (frame * 1_000_000L) / frameRate
                            muxer.writeSampleData(videoTrackIndex, outputBuffer, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outputBufferIndex, false)
                    } else {
                        break
                    }
                }

                val progress = (frame + 1).toFloat() / totalFrames
                onProgress(progress)
            }

            // Signal EOS
            encoder.signalEndOfInputStream()
            while (true) {
                val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, 10000)
                if (outputBufferIndex >= 0) {
                    val outputBuffer = encoder.getOutputBuffer(outputBufferIndex)
                    if (outputBuffer != null && bufferInfo.size > 0 && muxerStarted) {
                        muxer.writeSampleData(videoTrackIndex, outputBuffer, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outputBufferIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                } else if (outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    break
                }
            }

            encoder.stop()
            encoder.release()
            if (muxerStarted) {
                muxer.stop()
                muxer.release()
            }

            // Copy to shared gallery or return FileProvider URI
            val finalUri = saveVideoToGallery(context, outputFile)
            Result.success(finalUri)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun drawSpoolOnCanvas(canvas: Canvas, cx: Float, cy: Float, radius: Float, angle: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Magnetic Tape
        paint.color = AndroidColor.rgb(40, 26, 20)
        canvas.drawCircle(cx, cy, radius, paint)

        // Plastic Hub
        paint.color = AndroidColor.rgb(230, 230, 235)
        canvas.drawCircle(cx, cy, radius * 0.65f, paint)

        // Center axle hole
        paint.color = AndroidColor.rgb(18, 19, 24)
        canvas.drawCircle(cx, cy, radius * 0.28f, paint)

        // Red Marker
        val redAngleRad = (angle - 45f) * (PI / 180f).toFloat()
        val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(229, 57, 53) }
        val mx = cx + cos(redAngleRad) * (radius * 0.5f)
        val my = cy + sin(redAngleRad) * (radius * 0.5f)
        canvas.drawCircle(mx, my, radius * 0.12f, markerPaint)
    }

    private fun saveVideoToGallery(context: Context, videoFile: File): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "CassetteLyrics_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/CassetteLyrics")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: Uri.fromFile(videoFile)

        resolver.openOutputStream(uri)?.use { outputStream ->
            videoFile.inputStream().use { inputStream ->
                inputStream.copyTo(outputStream)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }

        return uri
    }

    fun shareVideoIntent(context: Context, videoUri: Uri): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, videoUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
