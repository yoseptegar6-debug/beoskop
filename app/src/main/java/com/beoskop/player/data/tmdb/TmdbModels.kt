package com.beoskop.player.data.tmdb

data class TmdbCandidate(
    val tmdbId: Int,
    val title: String,
    val originalTitle: String?,
    val year: Int?,
    val overview: String?,
    val posterUrl: String?,
    val posterPath: String?,
    val rating: Float?,
    val isTv: Boolean
)

data class TmdbDetailResult(
    val tmdbId: Int,
    val title: String,
    val year: Int?,
    val country: String?,
    val synopsis: String?,
    val rating: Float?,
    val genres: List<String>,
    val posterPath: String?,
    val posterUrl: String?,
    val isTv: Boolean
)

sealed interface TmdbMatchOutcome {
    data class ExactMatch(val candidate: TmdbCandidate) : TmdbMatchOutcome
    data class MultipleCandidates(val candidates: List<TmdbCandidate>) : TmdbMatchOutcome
    data object NotFound : TmdbMatchOutcome
}
