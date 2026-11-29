package com.beoskop.player.data.tmdb

import java.util.Locale

/**
 * Pure-Kotlin matching & genre mapping rules for TMDB auto-fill (PRD v1.2 Section 5).
 */
object TmdbMatcher {

    private val indonesianToBuiltinGenre = mapOf(
        "aksi" to "Action",
        "petualangan" to "Adventure",
        "animasi" to "Animation",
        "komedi" to "Comedy",
        "kejahatan" to "Crime",
        "dokumenter" to "Documentary",
        "drama" to "Drama",
        "keluarga" to "Family",
        "fantasi" to "Fantasy",
        "sejarah" to "History",
        "horor" to "Horror",
        "anak-anak" to "Kids",
        "musik" to "Music",
        "misteri" to "Mystery",
        "realitas" to "Reality",
        "romansa" to "Romance",
        "cerita fiksi" to "Science Fiction",
        "fiksi ilmiah" to "Science Fiction",
        "sci-fi & fantasy" to "Science Fiction",
        "action & adventure" to "Action",
        "war & politics" to "War",
        "cerita seru" to "Thriller",
        "perang" to "War",
        "barat" to "Western"
    )

    fun evaluateCandidates(
        queryTitle: String,
        queryYear: Int?,
        candidates: List<TmdbCandidate>
    ): TmdbMatchOutcome {
        if (candidates.isEmpty()) return TmdbMatchOutcome.NotFound

        val normQuery = normalize(queryTitle)

        // Rule 1: Exact match (same normalized title & same year, and unique exact match)
        val exactMatches = candidates.filter { c ->
            val titleMatch = normalize(c.title) == normQuery ||
                (!c.originalTitle.isNullOrBlank() && normalize(c.originalTitle) == normQuery)
            val yearMatch = queryYear != null && c.year == queryYear
            titleMatch && yearMatch
        }
        if (exactMatches.size == 1) {
            return TmdbMatchOutcome.ExactMatch(exactMatches.first())
        }

        // Also auto-match if there is literally 1 result and its title matches with year matching or no year mismatch
        if (candidates.size == 1) {
            val only = candidates.first()
            val titleMatch = normalize(only.title) == normQuery ||
                (!only.originalTitle.isNullOrBlank() && normalize(only.originalTitle) == normQuery)
            if (titleMatch && (queryYear == null || only.year == queryYear)) {
                return TmdbMatchOutcome.ExactMatch(only)
            }
        }

        // Rule 2: Multiple candidates or uncertain year -> show up to 3 candidates
        return TmdbMatchOutcome.MultipleCandidates(candidates.take(3))
    }

    fun mapTmdbGenreName(tmdbGenre: String): String {
        val trimmed = tmdbGenre.trim()
        val key = trimmed.lowercase(Locale.US)
        return indonesianToBuiltinGenre[key] ?: trimmed
    }

    private fun normalize(text: String): String {
        return text
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
