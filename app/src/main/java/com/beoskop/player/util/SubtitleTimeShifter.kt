package com.beoskop.player.util

import java.util.Locale

/**
 * Pure-Kotlin SRT & WebVTT timestamp shifter for subtitle sync/delay adjustment (F10).
 * Positive delayMs makes subtitles appear later; negative delayMs makes them appear earlier (clamped >= 0).
 */
object SubtitleTimeShifter {

    private val srtRangeRegex = Regex(
        """(\d{2}):(\d{2}):(\d{2}),(\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2}),(\d{3})(.*)"""
    )

    private val vttLongRangeRegex = Regex(
        """(\d{2}):(\d{2}):(\d{2})\.(\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})\.(\d{3})(.*)"""
    )

    private val vttShortRangeRegex = Regex(
        """(\d{2}):(\d{2})\.(\d{3})\s*-->\s*(\d{2}):(\d{2})\.(\d{3})(.*)"""
    )

    fun shiftContent(rawText: String, delayMs: Long): String {
        if (delayMs == 0L) return rawText
        return rawText.lines().joinToString("\n") { line ->
            shiftLine(line, delayMs)
        }
    }

    internal fun shiftLine(line: String, delayMs: Long): String {
        srtRangeRegex.matchEntire(line.trimEnd('\r'))?.let { m ->
            val start = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val end = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            val suffix = m.groupValues[9]
            val shiftedStart = (start + delayMs).coerceAtLeast(0L)
            val shiftedEnd = (end + delayMs).coerceAtLeast(shiftedStart + 100L)
            return "${formatSrt(shiftedStart)} --> ${formatSrt(shiftedEnd)}$suffix"
        }

        vttLongRangeRegex.matchEntire(line.trimEnd('\r'))?.let { m ->
            val start = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val end = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            val suffix = m.groupValues[9]
            val shiftedStart = (start + delayMs).coerceAtLeast(0L)
            val shiftedEnd = (end + delayMs).coerceAtLeast(shiftedStart + 100L)
            return "${formatVtt(shiftedStart)} --> ${formatVtt(shiftedEnd)}$suffix"
        }

        vttShortRangeRegex.matchEntire(line.trimEnd('\r'))?.let { m ->
            val start = toMs("00", m.groupValues[1], m.groupValues[2], m.groupValues[3])
            val end = toMs("00", m.groupValues[4], m.groupValues[5], m.groupValues[6])
            val suffix = m.groupValues[7]
            val shiftedStart = (start + delayMs).coerceAtLeast(0L)
            val shiftedEnd = (end + delayMs).coerceAtLeast(shiftedStart + 100L)
            return "${formatVtt(shiftedStart)} --> ${formatVtt(shiftedEnd)}$suffix"
        }

        return line
    }

    private fun toMs(h: String, m: String, s: String, ms: String): Long {
        return h.toLong() * 3_600_000L +
            m.toLong() * 60_000L +
            s.toLong() * 1_000L +
            ms.toLong()
    }

    private fun formatSrt(totalMs: Long): String {
        val h = totalMs / 3_600_000L
        val m = (totalMs % 3_600_000L) / 60_000L
        val s = (totalMs % 60_000L) / 1_000L
        val ms = totalMs % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, ms)
    }

    private fun formatVtt(totalMs: Long): String {
        val h = totalMs / 3_600_000L
        val m = (totalMs % 3_600_000L) / 60_000L
        val s = (totalMs % 60_000L) / 1_000L
        val ms = totalMs % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", h, m, s, ms)
    }
}
