package com.example.ui.components

import android.graphics.Typeface
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInFont
import com.example.model.LrcLine
import com.example.model.LyricAnimationType
import com.example.model.LyricStyle
import java.io.File

@Composable
fun rememberLyricFontFamily(style: LyricStyle): FontFamily {
    return remember(style.fontChoice, style.customFontPath) {
        if (style.fontChoice == BuiltInFont.CUSTOM && !style.customFontPath.isNullOrBlank()) {
            val file = File(style.customFontPath)
            if (file.exists()) {
                try {
                    val tf = Typeface.createFromFile(file)
                    if (tf != null) FontFamily(tf) else style.fontChoice.fontFamily
                } catch (e: Exception) {
                    style.fontChoice.fontFamily
                }
            } else {
                style.fontChoice.fontFamily
            }
        } else {
            style.fontChoice.fontFamily
        }
    }
}

@Composable
fun LyricDisplayView(
    currentLine: LrcLine?,
    nextLine: LrcLine?,
    currentPositionMs: Long,
    isPlaying: Boolean,
    style: LyricStyle,
    modifier: Modifier = Modifier
) {
    val line = currentLine ?: LrcLine(0L, 5000L, "♪ ♪ ♪")
    val lineDuration = (line.endMs - line.startMs).coerceAtLeast(1000L)
    val elapsed = (currentPositionMs - line.startMs).coerceIn(0L, lineDuration)
    val progress = (elapsed.toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)

    val activeFontFamily = rememberLyricFontFamily(style)

    // Pulse animation for glow/pulse modes
    val infiniteTransition = rememberInfiniteTransition(label = "lyric_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying && style.animationType == LyricAnimationType.GLOW_PULSE) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 1. Timestamp Tag: [00:12.35]
        if (style.showTimestamp) {
            val min = line.startMs / 60000
            val sec = (line.startMs % 60000) / 1000
            val hundredths = (line.startMs % 1000) / 10
            val timeTag = String.format("[%02d:%02d.%02d]", min, sec, hundredths)

            Text(
                text = timeTag,
                color = Color(0x99FFFFFF),
                fontSize = 11.sp,
                fontFamily = activeFontFamily,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // 2. Main Animated Lyric Line
        AnimatedContent(
            targetState = line,
            transitionSpec = {
                when (style.animationType) {
                    LyricAnimationType.BOUNCE -> {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)))
                            .togetherWith(fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 1.1f))
                    }
                    LyricAnimationType.SMOOTH_FADE -> {
                        fadeIn(animationSpec = tween(350, easing = EaseInOutCubic))
                            .togetherWith(fadeOut(animationSpec = tween(250, easing = EaseInOutCubic)))
                    }
                    else -> {
                        fadeIn(animationSpec = tween(200))
                            .togetherWith(fadeOut(animationSpec = tween(150)))
                    }
                }
            },
            label = "main_lyric_transition"
        ) { targetLine ->
            Box(
                modifier = Modifier
                    .scale(pulseScale)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                when (style.animationType) {
                    LyricAnimationType.KARAOKE_FILL -> {
                        KaraokeAnimatedText(
                            line = targetLine,
                            progress = progress,
                            style = style,
                            fontFamily = activeFontFamily
                        )
                    }
                    LyricAnimationType.TYPEWRITER -> {
                        TypewriterAnimatedText(
                            text = targetLine.text,
                            progress = progress,
                            style = style,
                            fontFamily = activeFontFamily
                        )
                    }
                    else -> {
                        StandardAnimatedText(
                            line = targetLine,
                            progress = progress,
                            style = style,
                            fontFamily = activeFontFamily
                        )
                    }
                }
            }
        }

        // 3. Subtitle / Next Line Preview
        if (style.showNextLinePreview && nextLine != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = nextLine.text,
                color = style.secondaryTextColor,
                fontSize = (style.fontSizeSp * 0.65f).sp,
                fontFamily = activeFontFamily,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.alpha(0.65f)
            )
        }
    }
}

@Composable
private fun KaraokeAnimatedText(
    line: LrcLine,
    progress: Float,
    style: LyricStyle,
    fontFamily: FontFamily
) {
    val words = line.words
    val annotatedString = buildAnnotatedString {
        if (words.isNotEmpty()) {
            val totalWords = words.size
            val activeWordIndex = (progress * totalWords).toInt().coerceIn(0, totalWords - 1)

            words.forEachIndexed { index, word ->
                val isHighlighted = index <= activeWordIndex
                val isCurrentExact = index == activeWordIndex

                withStyle(
                    style = SpanStyle(
                        color = if (isHighlighted) style.highlightColor else style.primaryTextColor.copy(alpha = 0.65f),
                        fontWeight = if (isCurrentExact) FontWeight.ExtraBold else FontWeight.Bold,
                        fontStyle = if (style.italicAccent && isHighlighted) FontStyle.Italic else FontStyle.Normal
                    )
                ) {
                    append(word.text)
                }
                if (index < words.size - 1) {
                    append(" ")
                }
            }
        } else {
            // Character based progressive fill if no word timestamps
            val totalChars = line.text.length
            val activeChars = (progress * totalChars).toInt().coerceIn(0, totalChars)
            val highlightedPart = line.text.take(activeChars)
            val remainingPart = line.text.drop(activeChars)

            withStyle(
                style = SpanStyle(
                    color = style.highlightColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = if (style.italicAccent) FontStyle.Italic else FontStyle.Normal
                )
            ) {
                append(highlightedPart)
            }
            withStyle(
                style = SpanStyle(
                    color = style.primaryTextColor.copy(alpha = 0.65f),
                    fontWeight = FontWeight.Normal
                )
            ) {
                append(remainingPart)
            }
        }
    }

    Text(
        text = annotatedString,
        fontSize = style.fontSizeSp.sp,
        fontFamily = fontFamily,
        fontStyle = style.fontChoice.fontStyle,
        textAlign = TextAlign.Center,
        style = TextStyle(
            shadow = Shadow(
                color = style.glowColor.copy(alpha = 0.6f),
                offset = Offset(0f, 2f),
                blurRadius = style.textShadowRadius
            )
        )
    )
}

@Composable
private fun TypewriterAnimatedText(
    text: String,
    progress: Float,
    style: LyricStyle,
    fontFamily: FontFamily
) {
    val charCount = (progress * text.length).toInt().coerceIn(0, text.length)
    val visibleText = text.take(charCount)
    val remainingText = text.drop(charCount)

    val annotatedString = buildAnnotatedString {
        withStyle(
            style = SpanStyle(
                color = style.highlightColor,
                fontWeight = FontWeight.Bold,
                fontStyle = if (style.italicAccent) FontStyle.Italic else FontStyle.Normal
            )
        ) {
            append(visibleText)
        }
        withStyle(
            style = SpanStyle(
                color = Color.Transparent
            )
        ) {
            append(remainingText)
        }
    }

    Text(
        text = annotatedString,
        fontSize = style.fontSizeSp.sp,
        fontFamily = fontFamily,
        textAlign = TextAlign.Center,
        style = TextStyle(
            shadow = Shadow(
                color = style.glowColor.copy(alpha = 0.5f),
                offset = Offset(0f, 2f),
                blurRadius = style.textShadowRadius
            )
        )
    )
}

@Composable
private fun StandardAnimatedText(
    line: LrcLine,
    progress: Float,
    style: LyricStyle,
    fontFamily: FontFamily
) {
    val words = line.text.split(" ")
    val annotatedString = buildAnnotatedString {
        if (words.size > 1) {
            val mainPart = words.dropLast(1).joinToString(" ")
            val lastWord = words.last()

            withStyle(
                style = SpanStyle(
                    color = style.primaryTextColor,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append("$mainPart ")
            }

            withStyle(
                style = SpanStyle(
                    color = style.highlightColor,
                    fontWeight = FontWeight.Bold,
                    fontStyle = if (style.italicAccent) FontStyle.Italic else FontStyle.Normal
                )
            ) {
                append(lastWord)
            }
        } else {
            withStyle(
                style = SpanStyle(
                    color = style.highlightColor,
                    fontWeight = FontWeight.Bold,
                    fontStyle = if (style.italicAccent) FontStyle.Italic else FontStyle.Normal
                )
            ) {
                append(line.text)
            }
        }
    }

    Text(
        text = annotatedString,
        fontSize = style.fontSizeSp.sp,
        fontFamily = fontFamily,
        textAlign = TextAlign.Center,
        style = TextStyle(
            shadow = Shadow(
                color = style.glowColor.copy(alpha = 0.55f),
                offset = Offset(0f, 2f),
                blurRadius = style.textShadowRadius
            )
        )
    )
}
