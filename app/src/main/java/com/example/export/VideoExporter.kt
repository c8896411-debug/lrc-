package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.media.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object VideoExporter {

    /**
     * Renders a clean 9:16 vertical Lyric Video (MP4) using Android hardware MediaCodec & MediaMuxer.
     * Contains only the aesthetic background, synchronized lyrics in custom font, visualizer, and vintage cassette.
     */
    suspend fun exportLyricVideoMp4(
        context: Context,
        songMetadata: SongMetadata,
        lyricLines: List<LrcLine>,
        lyricStyle: LyricStyle,
        cassetteTheme: CassetteTheme,
        backgroundConfig: BackgroundConfig? = null,
        durationSeconds: Int = 15, // Export clip length (15s, 30s, or full)
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val width = 720
            val height = 1280
            val frameRate = 30
            val totalFrames = durationSeconds * frameRate
            val bitRate = 5_000_000

            // Load custom background bitmap if present
            val bgBitmap: Bitmap? = if (backgroundConfig?.customImageUri != null) {
                try {
                    context.contentResolver.openInputStream(backgroundConfig.customImageUri)?.use { input ->
                        val original = BitmapFactory.decodeStream(input)
                        if (original != null) {
                            Bitmap.createScaledBitmap(original, width, height, true)
                        } else null
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            } else null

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
            val customTypeface = resolveTypeface(lyricStyle)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = customTypeface
            }

            val highlightArgb = lyricStyle.highlightColor.toArgb()
            val primaryArgb = lyricStyle.primaryTextColor.toArgb()
            val secondaryArgb = lyricStyle.secondaryTextColor.toArgb()
            val glowArgb = lyricStyle.glowColor.toArgb()
            val themeAmbientArgb = cassetteTheme.ambientGlowColor.toArgb()
            val themeLabelArgb = cassetteTheme.labelBgColor.toArgb()
            val themeTapeArgb = cassetteTheme.tapeColor.toArgb()

            val effectiveLines = if (lyricLines.isNotEmpty()) lyricLines else listOf(LrcLine(0L, 10000L, songMetadata.title))

            for (frame in 0 until totalFrames) {
                val currentMs = ((frame.toFloat() / frameRate) * 1000).toLong()
                val reelAngle = (frame * 7f) % 360f // smooth continuous spinning spools
                val totalProgress = (frame.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f)

                // Find active & next lyric line
                val activeLineIndex = effectiveLines.indexOfLast { it.startMs <= currentMs }.coerceAtLeast(0)
                val activeLine = effectiveLines.getOrNull(activeLineIndex) ?: effectiveLines.first()
                val nextLine = effectiveLines.getOrNull(activeLineIndex + 1)

                val lineDur = (activeLine.endMs - activeLine.startMs).coerceAtLeast(1000L)
                val lineElapsed = (currentMs - activeLine.startMs).coerceIn(0L, lineDur)
                val lineProgress = (lineElapsed.toFloat() / lineDur.toFloat()).coerceIn(0f, 1f)

                // Lock hardware canvas
                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }

                // 1. Draw 9:16 Background (Custom Image with opacity or Obsidian Dark with radial ambient glow)
                canvas.drawColor(AndroidColor.rgb(12, 9, 20))

                if (bgBitmap != null && backgroundConfig != null) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        alpha = (backgroundConfig.opacity * 255).toInt().coerceIn(10, 255)
                    }
                    canvas.drawBitmap(bgBitmap, 0f, 0f, bgPaint)

                    // Subtle dark overlay to ensure readability
                    val overlayAlpha = ((1f - backgroundConfig.opacity) * 0.75f).coerceIn(0.15f, 0.85f)
                    val overlayPaint = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, height.toFloat(),
                            AndroidColor.argb((overlayAlpha * 240).toInt(), 11, 8, 19),
                            AndroidColor.argb((overlayAlpha * 230).toInt(), 15, 10, 28),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
                } else {
                    val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            width / 2f, height * 0.42f, width * 0.65f,
                            AndroidColor.argb(55, AndroidColor.red(themeAmbientArgb), AndroidColor.green(themeAmbientArgb), AndroidColor.blue(themeAmbientArgb)),
                            AndroidColor.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(width / 2f, height * 0.42f, width * 0.65f, ambientPaint)
                }

                // 2. Draw Synchronized Lyrics in Custom Font with Full Animation
                drawAnimatedLyrics(
                    canvas = canvas,
                    width = width,
                    height = height,
                    activeLine = activeLine,
                    nextLine = nextLine,
                    lineProgress = lineProgress,
                    frame = frame,
                    lyricStyle = lyricStyle,
                    customTypeface = customTypeface,
                    highlightArgb = highlightArgb,
                    primaryArgb = primaryArgb,
                    secondaryArgb = secondaryArgb,
                    glowArgb = glowArgb
                )

                // 3. Draw Audio Waveform Visualizer Bars
                drawAudioVisualizer(canvas, width, height, frame, highlightArgb)

                // 4. Draw Cassette Tape (Theme colors, spinning spools, magnetic tape transfer, CHF60)
                drawCassetteTape(
                    canvas = canvas,
                    width = width,
                    height = height,
                    songMetadata = songMetadata,
                    cassetteTheme = cassetteTheme,
                    reelAngle = reelAngle,
                    progress = totalProgress,
                    themeLabelArgb = themeLabelArgb,
                    themeTapeArgb = themeTapeArgb
                )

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

            // Copy to shared gallery
            val finalUri = saveVideoToGallery(context, outputFile)
            Result.success(finalUri)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun resolveTypeface(style: LyricStyle): Typeface {
        if (style.fontChoice == BuiltInFont.CUSTOM && !style.customFontPath.isNullOrBlank()) {
            val file = File(style.customFontPath)
            if (file.exists()) {
                try {
                    val tf = Typeface.createFromFile(file)
                    if (tf != null) return tf
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        return when (style.fontChoice) {
            BuiltInFont.SCRIPT_CURSIVE -> Typeface.create("cursive", Typeface.BOLD_ITALIC) ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            BuiltInFont.SERIF_ELEGANT -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            BuiltInFont.SANS_MODERN -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            BuiltInFont.MONOSPACE_RETRO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            BuiltInFont.DISPLAY_BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            BuiltInFont.ELEGANT_ITALIC -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            else -> Typeface.DEFAULT_BOLD
        }
    }

    private fun drawAnimatedLyrics(
        canvas: Canvas,
        width: Int,
        height: Int,
        activeLine: LrcLine,
        nextLine: LrcLine?,
        lineProgress: Float,
        frame: Int,
        lyricStyle: LyricStyle,
        customTypeface: Typeface,
        highlightArgb: Int,
        primaryArgb: Int,
        secondaryArgb: Int,
        glowArgb: Int
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = customTypeface
            textAlign = Paint.Align.CENTER
        }

        // Lyric Y-position based on preference
        val lyricY = when (lyricStyle.position) {
            LyricPosition.TOP -> height * 0.18f
            LyricPosition.ABOVE_CASSETTE -> height * 0.26f
            LyricPosition.CENTER -> height * 0.38f
            LyricPosition.BELOW_CASSETTE -> height * 0.82f
        }

        // 1. Timestamp Tag: [00:12.35]
        if (lyricStyle.showTimestamp) {
            val min = activeLine.startMs / 60000
            val sec = (activeLine.startMs % 60000) / 1000
            val hundredths = (activeLine.startMs % 1000) / 10
            val timeTag = String.format("[%02d:%02d.%02d]", min, sec, hundredths)

            textPaint.textSize = 20f
            textPaint.color = AndroidColor.argb(160, 255, 255, 255)
            textPaint.setShadowLayer(6f, 0f, 2f, AndroidColor.argb(120, 0, 0, 0))
            canvas.drawText(timeTag, width / 2f, lyricY - 45f, textPaint)
        }

        // 2. Main Animated Lyric Line
        textPaint.textSize = lyricStyle.fontSizeSp * 1.5f
        textPaint.setShadowLayer(lyricStyle.textShadowRadius, 0f, 3f, glowArgb)

        when (lyricStyle.animationType) {
            LyricAnimationType.KARAOKE_FILL -> {
                val words = activeLine.words
                if (words.isNotEmpty()) {
                    val activeWordIndex = (lineProgress * words.size).toInt().coerceIn(0, words.size - 1)
                    val fullText = words.joinToString(" ") { it.text }
                    textPaint.color = primaryArgb
                    canvas.drawText(fullText, width / 2f, lyricY, textPaint)

                    val highlightedText = words.take(activeWordIndex + 1).joinToString(" ") { it.text }
                    textPaint.color = highlightArgb
                    textPaint.textAlign = Paint.Align.LEFT
                    val totalW = textPaint.measureText(fullText)
                    val startX = (width - totalW) / 2f
                    canvas.drawText(highlightedText, startX, lyricY, textPaint)
                    textPaint.textAlign = Paint.Align.CENTER
                } else {
                    val text = activeLine.text
                    val charCount = (lineProgress * text.length).toInt().coerceIn(0, text.length)
                    val highlightedText = text.take(charCount)
                    textPaint.color = AndroidColor.argb(120, AndroidColor.red(primaryArgb), AndroidColor.green(primaryArgb), AndroidColor.blue(primaryArgb))
                    canvas.drawText(text, width / 2f, lyricY, textPaint)

                    textPaint.color = highlightArgb
                    textPaint.textAlign = Paint.Align.LEFT
                    val totalW = textPaint.measureText(text)
                    val startX = (width - totalW) / 2f
                    canvas.drawText(highlightedText, startX, lyricY, textPaint)
                    textPaint.textAlign = Paint.Align.CENTER
                }
            }
            LyricAnimationType.TYPEWRITER -> {
                val charCount = (lineProgress * activeLine.text.length).toInt().coerceIn(0, activeLine.text.length)
                val visible = activeLine.text.take(charCount)
                textPaint.color = highlightArgb
                canvas.drawText(visible, width / 2f, lyricY, textPaint)
            }
            LyricAnimationType.GLOW_PULSE -> {
                val pulse = 1f + 0.06f * sin(frame * 0.35f).toFloat()
                textPaint.textSize = lyricStyle.fontSizeSp * 1.5f * pulse
                textPaint.color = highlightArgb
                textPaint.setShadowLayer(lyricStyle.textShadowRadius * 1.8f, 0f, 0f, glowArgb)
                canvas.drawText(activeLine.text, width / 2f, lyricY, textPaint)
            }
            LyricAnimationType.BOUNCE -> {
                val bounceScale = if (lineProgress < 0.25f) 0.85f + 0.15f * sin(lineProgress / 0.25f * (PI / 2f)).toFloat() else 1.0f
                textPaint.textSize = lyricStyle.fontSizeSp * 1.5f * bounceScale
                textPaint.color = highlightArgb
                canvas.drawText(activeLine.text, width / 2f, lyricY, textPaint)
            }
            LyricAnimationType.SMOOTH_FADE -> {
                val alpha = ((lineProgress * 4f).coerceAtMost(1f) * ((1f - lineProgress) * 4f).coerceAtMost(1f)).coerceIn(0.1f, 1f)
                textPaint.color = AndroidColor.argb((alpha * 255).toInt(), AndroidColor.red(highlightArgb), AndroidColor.green(highlightArgb), AndroidColor.blue(highlightArgb))
                canvas.drawText(activeLine.text, width / 2f, lyricY, textPaint)
            }
            LyricAnimationType.MINIMAL_HIGHLIGHT -> {
                textPaint.color = highlightArgb
                canvas.drawText(activeLine.text, width / 2f, lyricY, textPaint)
            }
        }

        // 3. Subtitle / Next Line Preview
        if (lyricStyle.showNextLinePreview && nextLine != null) {
            textPaint.textSize = lyricStyle.fontSizeSp * 0.95f
            textPaint.color = secondaryArgb
            textPaint.setShadowLayer(4f, 0f, 2f, AndroidColor.argb(80, 0, 0, 0))
            canvas.drawText(nextLine.text, width / 2f, lyricY + 42f, textPaint)
        }
    }

    private fun drawAudioVisualizer(canvas: Canvas, width: Int, height: Int, frame: Int, highlightArgb: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val numBars = 31
        val barSpacing = width / (numBars + 1).toFloat()
        val by = height * 0.355f

        for (b in 0 until numBars) {
            val dist = kotlin.math.abs(b - numBars / 2)
            val wave = (sin(frame * 0.22 + b * 0.45) * 0.5 + 0.5).toFloat()
            val barH = (36f * wave + 8f).coerceAtLeast(6f)
            val bx = (b + 1) * barSpacing

            if (dist <= 3) {
                paint.color = highlightArgb
            } else {
                paint.color = AndroidColor.argb(150, 220, 220, 240)
            }
            canvas.drawRoundRect(bx - 3.5f, by - barH / 2f, bx + 3.5f, by + barH / 2f, 3f, 3f, paint)
        }
    }

    private fun drawCassetteTape(
        canvas: Canvas,
        width: Int,
        height: Int,
        songMetadata: SongMetadata,
        cassetteTheme: CassetteTheme,
        reelAngle: Float,
        progress: Float,
        themeLabelArgb: Int,
        themeTapeArgb: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Exact cassette dimensions (aspect ratio ~ 1.58)
        val cassLeft = width * 0.065f
        val cassRight = width * 0.935f
        val cassWidth = cassRight - cassLeft
        val cassHeight = cassWidth / 1.58f
        val cassTop = height * 0.44f
        val cassBottom = cassTop + cassHeight

        // 1. Ambient Warm Glow behind Cassette
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val glowColor = cassetteTheme.ambientGlowColor.toArgb()
            shader = RadialGradient(
                (cassLeft + cassRight) / 2f,
                (cassTop + cassBottom) / 2f,
                cassWidth * 0.7f,
                AndroidColor.argb(100, AndroidColor.red(glowColor), AndroidColor.green(glowColor), AndroidColor.blue(glowColor)),
                AndroidColor.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cassLeft - 20f, cassTop - 20f, cassRight + 20f, cassBottom + 20f, 30f, 30f, glowPaint)

        // 2. Outer Acrylic Shell (Dark gradient casing)
        val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cassLeft, cassTop, cassLeft, cassBottom,
                AndroidColor.rgb(44, 45, 53),
                AndroidColor.rgb(16, 17, 22),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cassLeft, cassTop, cassRight, cassBottom, 22f, 22f, shellPaint)

        // Shell border stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = AndroidColor.rgb(75, 78, 92)
        }
        canvas.drawRoundRect(cassLeft, cassTop, cassRight, cassBottom, 22f, 22f, borderPaint)

        // Top chamfer highlight line
        val chamferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(50, 255, 255, 255)
            strokeWidth = 1.5f
        }
        canvas.drawLine(cassLeft + 30f, cassTop + 6f, cassRight - 30f, cassTop + 6f, chamferPaint)

        // 4 Corner Screws
        val screwMargin = 16f
        val screwRadius = 5.5f
        val screwOffsets = listOf(
            PointF(cassLeft + screwMargin, cassTop + screwMargin),
            PointF(cassRight - screwMargin, cassTop + screwMargin),
            PointF(cassLeft + screwMargin, cassBottom - screwMargin),
            PointF(cassRight - screwMargin, cassBottom - screwMargin)
        )
        val screwBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(13, 14, 18) }
        val screwCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(46, 48, 58) }
        val screwThreadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(15, 16, 21)
            strokeWidth = 1.8f
        }
        for (pos in screwOffsets) {
            canvas.drawCircle(pos.x, pos.y, screwRadius + 1.5f, screwBasePaint)
            canvas.drawCircle(pos.x, pos.y, screwRadius, screwCapPaint)
            canvas.drawLine(pos.x - screwRadius * 0.7f, pos.y, pos.x + screwRadius * 0.7f, pos.y, screwThreadPaint)
            canvas.drawLine(pos.x, pos.y - screwRadius * 0.7f, pos.x, pos.y + screwRadius * 0.7f, screwThreadPaint)
        }

        // 3. Vintage Paper Label
        val lblLeft = cassLeft + 18f
        val lblTop = cassTop + 14f
        val lblRight = cassRight - 18f
        val lblBottom = cassBottom - 16f

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = themeLabelArgb }
        canvas.drawRoundRect(lblLeft, lblTop, lblRight, lblBottom, 14f, 14f, lblPaint)

        // Label border
        val lblBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = AndroidColor.argb(50, 0, 0, 0)
        }
        canvas.drawRoundRect(lblLeft, lblTop, lblRight, lblBottom, 14f, 14f, lblBorderPaint)

        // Header: ARTISTE & SONG + Separators
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(229, 57, 53)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.LEFT
        }
        val textValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(28, 28, 30)
            textSize = 19f
            typeface = Typeface.create("cursive", Typeface.BOLD) ?: Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.LEFT
        }
        val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(45, 0, 0, 0)
            strokeWidth = 1f
        }

        // ARTISTE row
        val artistRowY = lblTop + 32f
        canvas.drawText("ARTISTE :", lblLeft + 16f, artistRowY, headerPaint)
        canvas.drawText(songMetadata.artist, lblLeft + 115f, artistRowY, textValPaint)
        canvas.drawLine(lblLeft + 16f, artistRowY + 8f, lblRight - 80f, artistRowY + 8f, sepPaint)

        // SONG row
        val songRowY = artistRowY + 28f
        canvas.drawText("SONG :", lblLeft + 16f, songRowY, headerPaint)
        canvas.drawText(songMetadata.title, lblLeft + 115f, songRowY, textValPaint)
        canvas.drawLine(lblLeft + 16f, songRowY + 8f, lblRight - 80f, songRowY + 8f, sepPaint)

        // SIDE A Red Badge
        val badgeLeft = lblRight - 65f
        val badgeTop = lblTop + 14f
        val badgeRight = lblRight - 22f
        val badgeBottom = lblTop + 56f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(229, 57, 53) }
        canvas.drawRoundRect(badgeLeft, badgeTop, badgeRight, badgeBottom, 6f, 6f, badgePaint)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(songMetadata.side, (badgeLeft + badgeRight) / 2f, badgeTop + 28f, badgeTextPaint)

        val sideSubTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(180, 20, 20, 20)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SIDE", (badgeLeft + badgeRight) / 2f, badgeBottom + 14f, sideSubTextPaint)

        // 4. Center Transparent Tape Window
        val winLeft = lblLeft + 12f
        val winTop = lblTop + 78f
        val winRight = lblRight - 12f
        val winBottom = lblBottom - 44f

        val winPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                winLeft, winTop, winLeft, winBottom,
                AndroidColor.rgb(20, 21, 27),
                AndroidColor.rgb(10, 11, 15),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(winLeft, winTop, winRight, winBottom, 10f, 10f, winPaint)

        val winBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = AndroidColor.rgb(56, 58, 72)
        }
        canvas.drawRoundRect(winLeft, winTop, winRight, winBottom, 10f, 10f, winBorderPaint)

        // Bottom connecting tape ribbon between spools
        val spoolY = (winTop + winBottom) / 2f
        val leftSpoolX = winLeft + (winRight - winLeft) * 0.27f
        val rightSpoolX = winLeft + (winRight - winLeft) * 0.73f

        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeTapeArgb
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(leftSpoolX, spoolY + 36f, rightSpoolX, spoolY + 36f, ribbonPaint)

        // Acrylic reflection highlight on tape window
        val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                winLeft, winTop, winLeft + (winRight - winLeft) * 0.4f, winBottom,
                AndroidColor.argb(25, 255, 255, 255),
                AndroidColor.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        val shinePath = android.graphics.Path().apply {
            moveTo(winLeft, winTop)
            lineTo(winLeft + (winRight - winLeft) * 0.42f, winTop)
            lineTo(winLeft + (winRight - winLeft) * 0.14f, winBottom)
            lineTo(winLeft, winBottom)
            close()
        }
        canvas.drawPath(shinePath, shinePaint)

        // Center Scale Indicator (100 ... 50 ... 0)
        val scalePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(130, 255, 255, 255)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("100  50  0", (winLeft + winRight) / 2f, spoolY - 6f, scalePaint)
        val scaleBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(70, 255, 255, 255)
        }
        canvas.drawRoundRect((winLeft + winRight) / 2f - 24f, spoolY + 2f, (winLeft + winRight) / 2f + 24f, spoolY + 6f, 2f, 2f, scaleBarPaint)

        // Spools Left & Right with Dynamic Tape Transfer
        val winHeight = winBottom - winTop
        val maxSpoolRadius = winHeight * 0.44f
        val leftTapeFullness = 1.0f - (progress * 0.75f)
        val rightTapeFullness = 0.25f + (progress * 0.75f)

        drawSpoolOnCanvas(canvas, leftSpoolX, spoolY, maxSpoolRadius, leftTapeFullness, -reelAngle, themeTapeArgb)
        drawSpoolOnCanvas(canvas, rightSpoolX, spoolY, maxSpoolRadius, rightTapeFullness, -reelAngle, themeTapeArgb)

        // 5. Bottom Label Footer: TYPE I, CHF60, NOISE REDUCTION
        val footerY = lblBottom - 12f
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(200, 30, 30, 30)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(songMetadata.tapeType, lblLeft + 16f, footerY, footerTextPaint)

        // Centered CHF60
        val chfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(229, 57, 53)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val sixtyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(28, 28, 30)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.LEFT
        }
        val centerCassX = (lblLeft + lblRight) / 2f
        canvas.drawText("CHF", centerCassX, footerY, chfPaint)
        canvas.drawText("60", centerCassX, footerY, sixtyPaint)

        footerTextPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(songMetadata.noiseReduction, lblRight - 16f, footerY, footerTextPaint)

        // 6. Bottom Trapezoid Drive Head Section
        val trapWidth = cassWidth * 0.70f
        val trapLeft = (cassLeft + cassRight) / 2f - trapWidth / 2f
        val trapRight = (cassLeft + cassRight) / 2f + trapWidth / 2f
        val trapTop = cassBottom - 18f
        val trapBottom = cassBottom + 12f

        val trapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(20, 21, 27)
        }
        canvas.drawRoundRect(trapLeft, trapTop, trapRight, trapBottom, 8f, 8f, trapPaint)

        val trapHolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(10, 11, 14) }
        // Center head access
        canvas.drawRoundRect(centerCassX - 35f, trapTop + 6f, centerCassX + 35f, trapBottom - 4f, 4f, 4f, trapHolePaint)
        // Guide holes
        canvas.drawCircle(trapLeft + 30f, (trapTop + trapBottom) / 2f, 5f, trapHolePaint)
        canvas.drawCircle(trapRight - 30f, (trapTop + trapBottom) / 2f, 5f, trapHolePaint)
    }

    private fun drawSpoolOnCanvas(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxRadius: Float,
        tapeFullness: Float,
        angle: Float,
        tapeColor: Int
    ) {
        val hubRadius = maxRadius * 0.50f
        val minTapeRadius = hubRadius + 2f
        val currentTapeRadius = minTapeRadius + (maxRadius - minTapeRadius) * tapeFullness.coerceIn(0f, 1f)

        // 1. Magnetic Tape roll
        if (currentTapeRadius > hubRadius + 1f) {
            val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tapeColor }
            canvas.drawCircle(cx, cy, currentTapeRadius, tapePaint)

            // Concentric sheen rings
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = AndroidColor.argb(30, 255, 255, 255)
            }
            val numRings = 5
            for (i in 1..numRings) {
                val r = hubRadius + (currentTapeRadius - hubRadius) * (i.toFloat() / numRings)
                canvas.drawCircle(cx, cy, r, ringPaint)
            }
        }

        // 2. White Plastic Hub
        val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, hubRadius,
                AndroidColor.rgb(252, 252, 252),
                AndroidColor.rgb(215, 215, 222),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, hubRadius, hubPaint)

        // Outer rim border
        val hubRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = AndroidColor.rgb(142, 142, 147)
        }
        canvas.drawCircle(cx, cy, hubRadius, hubRimPaint)

        // Spoke slots (12 radial tick lines)
        val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.5f
            color = AndroidColor.argb(85, 0, 0, 0)
            strokeCap = Paint.Cap.ROUND
        }
        val numSpokes = 12
        for (i in 0 until numSpokes) {
            val a = (angle + i * (360f / numSpokes)) * (PI / 180f).toFloat()
            val startR = hubRadius * 0.72f
            val endR = hubRadius * 0.92f
            canvas.drawLine(
                cx + cos(a) * startR,
                cy + sin(a) * startR,
                cx + cos(a) * endR,
                cy + sin(a) * endR,
                spokePaint
            )
        }

        // Iconic Red Tape Anchor Tab at -45 deg
        val redAngle = (angle - 45f) * (PI / 180f).toFloat()
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(229, 57, 53) }
        val redX = cx + cos(redAngle) * (hubRadius * 0.82f)
        val redY = cy + sin(redAngle) * (hubRadius * 0.82f)
        canvas.drawCircle(redX, redY, hubRadius * 0.11f, redPaint)

        // Center Drive Axle Hole & Gear Teeth
        val axlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(12, 13, 17) }
        canvas.drawCircle(cx, cy, hubRadius * 0.44f, axlePaint)

        // Center axle inner hole
        val innerHolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(6, 7, 9) }
        canvas.drawCircle(cx, cy, hubRadius * 0.28f, innerHolePaint)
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
