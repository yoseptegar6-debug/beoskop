package com.beoskop.player.util

import java.util.Locale

object Formatters {

    fun cleanTitleFromFileName(fileName: String): String {
        val withoutExt = fileName.substringBeforeLast('.', fileName)
        val replaced = withoutExt
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (replaced.isBlank()) fileName else replaced
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "00:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatResolution(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return "—"
        val shortEdge = minOf(width, height)
        val badge = when {
            shortEdge >= 2160 -> "4K"
            shortEdge >= 1440 -> "1440p"
            shortEdge >= 1080 -> "1080p"
            shortEdge >= 720 -> "720p"
            shortEdge >= 480 -> "480p"
            else -> "${shortEdge}p"
        }
        return "$badge (${width}×${height})"
    }

    fun formatExtension(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").uppercase(Locale.US)
        return if (ext.isBlank()) "VIDEO" else ext
    }

    fun formatSpeed(speed: Float): String {
        return when (speed) {
            0.5f -> "0.5x"
            0.75f -> "0.75x"
            1.0f -> "1x"
            1.25f -> "1.25x"
            1.5f -> "1.5x"
            2.0f -> "2x"
            else -> String.format(Locale.US, "%.2gx", speed)
        }
    }

    fun formatSubtitleDelay(delayMs: Long): String {
        if (delayMs == 0L) return "0 ms"
        val sign = if (delayMs > 0L) "+" else ""
        return if (kotlin.math.abs(delayMs) >= 1000L && delayMs % 100L == 0L) {
            String.format(Locale.US, "%s%.1f dtk", sign, delayMs / 1000.0)
        } else {
            "${sign}${delayMs} ms"
        }
    }

    fun readableFolderName(treeUriString: String): String {
        val decoded = android.net.Uri.decode(treeUriString)
        val afterTree = decoded.substringAfter("/tree/", decoded)
        return afterTree
            .substringAfter("primary:", afterTree)
            .replace(':', '/')
            .trim('/')
            .ifBlank { decoded }
    }
}
