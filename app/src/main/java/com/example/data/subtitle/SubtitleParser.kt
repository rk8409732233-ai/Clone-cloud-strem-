package com.example.data.subtitle

import com.example.data.model.SubtitleCue

object SubtitleParser {

    private val timecodeRegex = Regex(
        """(?:(\d{1,2}):)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(?:(\d{1,2}):)?(\d{2}):(\d{2})[.,](\d{3})"""
    )
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val assStyleRegex = Regex("""\{[^}]+\}""")

    fun parse(rawText: String): List<SubtitleCue> {
        val cleaned = rawText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val blocks = cleaned.split(Regex("\n\\s*\n"))
        val cues = mutableListOf<SubtitleCue>()

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue

            val timeLineIndex = lines.indexOfFirst { timecodeRegex.containsMatchIn(it) }
            if (timeLineIndex < 0) continue

            val match = timecodeRegex.find(lines[timeLineIndex]) ?: continue
            val startMs = parseTimestampMs(
                hours = match.groupValues[1],
                minutes = match.groupValues[2],
                seconds = match.groupValues[3],
                millis = match.groupValues[4]
            )
            val endMs = parseTimestampMs(
                hours = match.groupValues[5],
                minutes = match.groupValues[6],
                seconds = match.groupValues[7],
                millis = match.groupValues[8]
            )
            val textLines = lines.drop(timeLineIndex + 1)
            if (textLines.isEmpty()) continue

            val formattedText = textLines.joinToString("\n")
                .replace(htmlTagRegex, "")
                .replace(assStyleRegex, "")
                .trim()

            if (formattedText.isNotEmpty() && endMs > startMs) {
                cues.add(SubtitleCue(startMs = startMs, endMs = endMs, text = formattedText))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun activeCuesAt(
        cues: List<SubtitleCue>,
        positionMs: Long,
        syncOffsetMs: Long
    ): String? {
        if (cues.isEmpty()) return null
        val adjustedPosition = positionMs - syncOffsetMs
        val active = cues.filter { adjustedPosition in it.startMs..it.endMs }
        if (active.isEmpty()) return null
        return active.joinToString("\n") { it.text }
    }

    private fun parseTimestampMs(
        hours: String,
        minutes: String,
        seconds: String,
        millis: String
    ): Long {
        val h = hours.toLongOrNull() ?: 0L
        val m = minutes.toLongOrNull() ?: 0L
        val s = seconds.toLongOrNull() ?: 0L
        val ms = millis.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L + ms
    }
}
