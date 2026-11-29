package com.beoskop.player.util

import java.util.Locale

enum class DetectedMediaKind {
    FILM,
    SERIAL
}

data class ParsedMediaInfo(
    val kind: DetectedMediaKind,
    val displayTitle: String,
    val seriesTitle: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val year: Int? = null
)

/**
 * Parses video filenames into Film or Serial metadata (season, episode, year, cleaned title)
 * without ever modifying the original filename on disk.
 */
object MediaFilenameParser {

    // Pattern 1: S01E02, S1E2, S01.E02, S01_E02, S01-E02, S01 E02
    private val seasonEpisodeRegex = Regex(
        """(?i)(?:^|[\s._\-\[\(])S(\d{1,2})[\s._\-]*E(\d{1,3})(?:$|[\s._\-\]\)])"""
    )

    // Pattern 2: 1x02, 01x12
    private val xFormatRegex = Regex(
        """(?i)(?:^|[\s._\-\[\(])(\d{1,2})x(\d{1,3})(?:$|[\s._\-\]\)])"""
    )

    // Pattern 3: Season 1 Episode 2 / Season.01.Ep.02
    private val verboseSeasonEpRegex = Regex(
        """(?i)(?:^|[\s._\-])Season[\s._\-]*(\d{1,2})[\s._\-]*(?:Episode|Ep)[\s._\-]*(\d{1,3})(?:$|[\s._\-\]\)])"""
    )

    // Pattern 4: Standalone Episode 05 / Ep 05 / EP05 (defaults to Season 1)
    private val episodeOnlyRegex = Regex(
        """(?i)(?:^|[\s._\-\[\(])(?:Episode|Ep)[\s._\-]*(\d{1,3})(?:$|[\s._\-\]\)])"""
    )

    // Year pattern: (2021), [2021], or standalone 1920..2039
    private val yearInBracketsRegex = Regex("""[\(\[]\s*((?:19|20)\d{2})\s*[\)\]]""")
    private val yearStandaloneRegex = Regex("""(?:^|[\s._\-])((?:19[2-9]\d|20[0-3]\d))(?:$|[\s._\-\]\)])""")

    // Common technical release tags to strip from display titles
    private val techTagsRegex = Regex(
        """(?i)\b(?:2160p|1440p|1080p|720p|576p|480p|360p|4k|uhd|fhd|hd|sd|web[\s\-]?dl|webrip|web|bluray|blu[\s\-]?ray|bdrip|brrip|hdrip|dvdrip|hdtv|camrip|hdcam|ts|telesync|remux|x264|x265|h[\s.]?264|h[\s.]?265|hevc|av1|xvid|divx|10bit|8bit|hdr10\+?|hdr|dv|dolby|atmos|aac|aac2|aac5\.1|ac3|ddp5\.1|dd5\.1|dts|dts[\s\-]?hd|truehd|flac|mp3|nf|amzn|dsnp|hmax|atvp|proper|repack|extended|unrated|directors[\s.]?cut|sub[\s.]?indo|indo[\s.]?sub|subbed|dubbed|dual[\s.]?audio|multi)\b"""
    )

    private val bracketNoiseRegex = Regex("""\[[^\]]*\]|\([^)]*(?:1080p|720p|4k|web|bluray|x264|x265|hevc|sub|rip)[^)]*\)""", RegexOption.IGNORE_CASE)

    fun parse(fileName: String): ParsedMediaInfo {
        val rawStem = fileName.substringBeforeLast('.', fileName).trim()
        if (rawStem.isBlank()) {
            return ParsedMediaInfo(kind = DetectedMediaKind.FILM, displayTitle = fileName)
        }

        // Extract year first (from brackets or standalone)
        val detectedYear = extractYear(rawStem)

        // Check serial patterns in priority order
        val serialMatch = findSerialMatch(rawStem)
        if (serialMatch != null) {
            val (beforeToken, season, episode) = serialMatch
            val cleanedSeries = cleanTitleSegment(beforeToken, stripYear = true)
                .ifBlank { cleanTitleSegment(rawStem, stripYear = true) }
                .ifBlank { rawStem }
            val epLabel = String.format(Locale.US, "S%02dE%02d", season, episode)
            return ParsedMediaInfo(
                kind = DetectedMediaKind.SERIAL,
                displayTitle = "$cleanedSeries $epLabel",
                seriesTitle = cleanedSeries,
                season = season,
                episode = episode,
                year = detectedYear
            )
        }

        // Otherwise Film
        val cleanedFilm = cleanTitleSegment(rawStem, stripYear = true)
            .ifBlank { cleanTitleSegment(rawStem, stripYear = false) }
            .ifBlank { rawStem }

        return ParsedMediaInfo(
            kind = DetectedMediaKind.FILM,
            displayTitle = cleanedFilm,
            seriesTitle = null,
            season = null,
            episode = null,
            year = detectedYear
        )
    }

    private fun findSerialMatch(rawStem: String): Triple<String, Int, Int>? {
        seasonEpisodeRegex.find(rawStem)?.let { m ->
            val season = m.groupValues[1].toIntOrNull() ?: return@let
            val episode = m.groupValues[2].toIntOrNull() ?: return@let
            return Triple(rawStem.substring(0, m.range.first), season.coerceAtLeast(1), episode.coerceAtLeast(1))
        }
        xFormatRegex.find(rawStem)?.let { m ->
            val season = m.groupValues[1].toIntOrNull() ?: return@let
            val episode = m.groupValues[2].toIntOrNull() ?: return@let
            return Triple(rawStem.substring(0, m.range.first), season.coerceAtLeast(1), episode.coerceAtLeast(1))
        }
        verboseSeasonEpRegex.find(rawStem)?.let { m ->
            val season = m.groupValues[1].toIntOrNull() ?: return@let
            val episode = m.groupValues[2].toIntOrNull() ?: return@let
            return Triple(rawStem.substring(0, m.range.first), season.coerceAtLeast(1), episode.coerceAtLeast(1))
        }
        episodeOnlyRegex.find(rawStem)?.let { m ->
            val episode = m.groupValues[1].toIntOrNull() ?: return@let
            val prefix = rawStem.substring(0, m.range.first)
            if (prefix.trim(' ', '.', '_', '-').isNotEmpty()) {
                return Triple(prefix, 1, episode.coerceAtLeast(1))
            }
        }
        return null
    }

    private fun extractYear(rawStem: String): Int? {
        yearInBracketsRegex.find(rawStem)?.let { m ->
            val y = m.groupValues[1].toIntOrNull()
            if (y != null && y in 1920..2039) return y
        }
        // Prefer the last plausible standalone year not at index 0 (e.g., "2012" movie title itself)
        val matches = yearStandaloneRegex.findAll(rawStem).toList()
        for (m in matches.asReversed()) {
            val y = m.groupValues[1].toIntOrNull()
            val prefixBeforeYear = rawStem.substring(0, m.range.first).trim(' ', '.', '_', '-')
            if (y != null && y in 1920..2039 && prefixBeforeYear.isNotEmpty()) {
                return y
            }
        }
        return null
    }

    private fun cleanTitleSegment(segment: String, stripYear: Boolean): String {
        var s = segment
        // Remove noisy release group brackets like [SubsPlease] or (1080p WEB-DL)
        s = bracketNoiseRegex.replace(s, " ")
        if (stripYear) {
            s = yearInBracketsRegex.replace(s, " ")
            // Cut everything from standalone year onwards if there is a title before it
            val yearMatch = yearStandaloneRegex.find(s)
            if (yearMatch != null) {
                val beforeYear = s.substring(0, yearMatch.range.first).trim(' ', '.', '_', '-')
                if (beforeYear.isNotEmpty()) {
                    s = beforeYear
                }
            }
        }
        // Replace separators with spaces
        s = s.replace('.', ' ')
            .replace('_', ' ')
            .replace(Regex("""\s*-\s*$"""), " ")

        // Cut at first technical tag if preceded by title text
        val firstTech = techTagsRegex.find(s)
        if (firstTech != null) {
            val beforeTech = s.substring(0, firstTech.range.first).trim(' ', '-', '(', '[')
            if (beforeTech.isNotEmpty()) {
                s = beforeTech
            } else {
                s = techTagsRegex.replace(s, " ")
            }
        }

        return s
            .replace(Regex("""[\(\[\]\)]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', '_', '.')
    }
}
