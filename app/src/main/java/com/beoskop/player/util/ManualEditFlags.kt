package com.beoskop.player.util

/**
 * Tracks which metadata fields were edited manually by the user so TMDB auto-fill
 * NEVER overwrites manually edited fields (PRD v1.2 Section 5).
 */
object ManualEditFlags {
    const val GENRE = "genre"
    const val TAHUN = "tahun"
    const val NEGARA = "negara"
    const val POSTER = "poster"
    const val SINOPSIS = "sinopsis"

    fun parse(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun has(raw: String?, field: String): Boolean = field in parse(raw)

    fun add(raw: String?, vararg fields: String): String {
        val set = parse(raw).toMutableSet()
        fields.forEach { if (it.isNotBlank()) set.add(it) }
        return set.sorted().joinToString(",")
    }
}
