package com.example.parser

import com.example.model.LrcLine
import com.example.model.LrcWord
import java.util.regex.Pattern

object LrcParser {

    private val TIME_TAG_PATTERN = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")
    private val WORD_TAG_PATTERN = Pattern.compile("<(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?>([^<]+)")

    fun parse(lrcContent: String): List<LrcLine> {
        val lines = lrcContent.lines()
        val parsedLines = mutableListOf<Pair<Long, String>>()

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            // Ignore header tags like [ti:Title], [ar:Artist], [al:Album]
            if (trimmed.startsWith("[ti:") || trimmed.startsWith("[ar:") ||
                trimmed.startsWith("[al:") || trimmed.startsWith("[by:") ||
                trimmed.startsWith("[offset:") || trimmed.startsWith("[re:")
            ) {
                continue
            }

            val matcher = TIME_TAG_PATTERN.matcher(trimmed)
            val lineTimes = mutableListOf<Long>()
            var lastMatchEnd = 0

            while (matcher.find()) {
                val minutes = matcher.group(1)?.toLongOrNull() ?: 0L
                val seconds = matcher.group(2)?.toLongOrNull() ?: 0L
                val fractionStr = matcher.group(3) ?: "0"
                val fractionMs = when (fractionStr.length) {
                    1 -> fractionStr.toLong() * 100L
                    2 -> fractionStr.toLong() * 10L
                    else -> fractionStr.take(3).toLong()
                }
                val timeMs = minutes * 60_000L + seconds * 1000L + fractionMs
                lineTimes.add(timeMs)
                lastMatchEnd = matcher.end()
            }

            if (lineTimes.isNotEmpty()) {
                val lyricText = trimmed.substring(lastMatchEnd).trim()
                for (time in lineTimes) {
                    parsedLines.add(time to lyricText)
                }
            }
        }

        // Sort by start timestamp
        val sorted = parsedLines.sortedBy { it.first }
        val result = mutableListOf<LrcLine>()

        for (i in sorted.indices) {
            val (startTime, text) = sorted[i]
            val nextStartTime = if (i + 1 < sorted.size) sorted[i + 1].first else startTime + 4000L
            val endTime = maxOf(startTime + 1500L, nextStartTime)

            val words = parseWords(text, startTime, endTime)
            // Strip out <tags> for display text if word tags were present
            val cleanText = text.replace(Regex("<\\d{1,2}:\\d{2}(?:\\.\\d{1,3})?>"), "").trim()

            result.add(
                LrcLine(
                    startMs = startTime,
                    endMs = endTime,
                    text = cleanText.ifEmpty { "♪ ♪ ♪" },
                    words = words
                )
            )
        }

        return result
    }

    private fun parseWords(rawText: String, lineStartMs: Long, lineEndMs: Long): List<LrcWord> {
        val wordMatcher = WORD_TAG_PATTERN.matcher(rawText)
        val words = mutableListOf<LrcWord>()

        while (wordMatcher.find()) {
            val minutes = wordMatcher.group(1)?.toLongOrNull() ?: 0L
            val seconds = wordMatcher.group(2)?.toLongOrNull() ?: 0L
            val fractionStr = wordMatcher.group(3) ?: "0"
            val fractionMs = when (fractionStr.length) {
                1 -> fractionStr.toLong() * 100L
                2 -> fractionStr.toLong() * 10L
                else -> fractionStr.take(3).toLong()
            }
            val wordStartMs = minutes * 60_000L + seconds * 1000L + fractionMs
            val wordText = wordMatcher.group(4) ?: ""
            words.add(LrcWord(wordText, wordStartMs, wordStartMs + 500L))
        }

        // If no word tags, generate proportional word timings for smooth karaoke wipe
        if (words.isEmpty()) {
            val cleanText = rawText.trim()
            val tokens = cleanText.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.isNotEmpty()) {
                val totalDuration = (lineEndMs - lineStartMs).coerceAtLeast(1000L)
                val perWordDuration = totalDuration / tokens.size
                tokens.forEachIndexed { index, token ->
                    val wStart = lineStartMs + (index * perWordDuration)
                    val wEnd = wStart + perWordDuration
                    words.add(LrcWord(token, wStart, wEnd))
                }
            }
        }

        return words
    }

    fun exportToLrcString(lines: List<LrcLine>, title: String, artist: String): String {
        val sb = StringBuilder()
        sb.appendLine("[ti:$title]")
        sb.appendLine("[ar:$artist]")
        sb.appendLine("[by:CassetteLyrics]")
        sb.appendLine()
        for (line in lines) {
            val min = line.startMs / 60000
            val sec = (line.startMs % 60000) / 1000
            val hundredths = (line.startMs % 1000) / 10
            sb.appendLine(String.format("[%02d:%02d.%02d]%s", min, sec, hundredths, line.text))
        }
        return sb.toString()
    }

    val DEFAULT_BLINDING_LIGHTS_LRC = """
        [ti:Blinding Lights]
        [ar:The Weeknd]
        [00:00.00]♪ Synth Intro ♪
        [00:04.50]Yeah
        [00:07.20]I've been on my own for long enough
        [00:11.80]Maybe you can show me how to love, maybe
        [00:16.50]I'm going through withdrawals
        [00:19.40]You don't even have to do too much
        [00:22.90]You can turn me on with just a touch, baby
        [00:28.10]I look around and Sin City's cold and empty
        [00:33.80]No one's around to judge me
        [00:37.00]I cannot see clearly when you're gone
        [00:41.20]I said, ooh, I'm blinded by the lights
        [00:48.50]No, I can't sleep until I feel your touch
        [00:54.60]I said, ooh, I'm drowning in the night
        [01:01.80]Oh, when I'm like this, you're the one I trust
        [01:08.20]Hey, hey, hey
        [01:14.50]I'm running out of time
        [01:17.80]'Cause I can see the sun light up the sky
        [01:21.90]So I hit the road in overdrive, baby, oh
        [01:28.50]The city's cold and empty
        [01:32.40]No one's around to judge me
        [01:35.80]I cannot see clearly when you're gone
        [01:40.20]I said, ooh, I'm blinded by the lights
        [01:47.50]No, I can't sleep until I feel your touch
        [01:53.60]I said, ooh, I'm drowning in the night
        [02:00.80]Oh, when I'm like this, you're the one I trust
    """.trimIndent()
}
