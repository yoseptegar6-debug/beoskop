package com.beoskop.player.data.tmdb

import com.beoskop.player.util.ManualEditFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TmdbMatcherTest {

    @Test
    fun evaluateCandidates_exactTitleAndYearAutoMatches() {
        val c1 = TmdbCandidate(10, "Inception", "Inception", 2010, null, null, null, 8.4f, false)
        val c2 = TmdbCandidate(11, "Inception", "Inception", 2022, null, null, null, 6.1f, false)

        val outcome = TmdbMatcher.evaluateCandidates("Inception", 2010, listOf(c1, c2))
        assertTrue(outcome is TmdbMatchOutcome.ExactMatch)
        assertEquals(10, (outcome as TmdbMatchOutcome.ExactMatch).candidate.tmdbId)
    }

    @Test
    fun evaluateCandidates_multipleAmbiguousCapsAtThree() {
        val list = (1..5).map { i ->
            TmdbCandidate(i, "Dune $i", null, 2020 + i, null, null, null, 7.5f, false)
        }
        val outcome = TmdbMatcher.evaluateCandidates("Dune", null, list)
        assertTrue(outcome is TmdbMatchOutcome.MultipleCandidates)
        assertEquals(3, (outcome as TmdbMatchOutcome.MultipleCandidates).candidates.size)
    }

    @Test
    fun evaluateCandidates_emptyReturnsNotFound() {
        assertEquals(TmdbMatchOutcome.NotFound, TmdbMatcher.evaluateCandidates("Unknown", 2025, emptyList()))
    }

    @Test
    fun mapTmdbGenreName_mapsIndonesianToBuiltin() {
        assertEquals("Action", TmdbMatcher.mapTmdbGenreName("Aksi"))
        assertEquals("Science Fiction", TmdbMatcher.mapTmdbGenreName("Cerita Fiksi"))
        assertEquals("Horror", TmdbMatcher.mapTmdbGenreName("Horor"))
        assertEquals("Cyberpunk", TmdbMatcher.mapTmdbGenreName("Cyberpunk"))
    }

    @Test
    fun manualEditFlags_preservesAndChecksFields() {
        var flags = ""
        flags = ManualEditFlags.add(flags, ManualEditFlags.POSTER, ManualEditFlags.GENRE)
        assertTrue(ManualEditFlags.has(flags, ManualEditFlags.POSTER))
        assertTrue(ManualEditFlags.has(flags, ManualEditFlags.GENRE))
        assertFalse(ManualEditFlags.has(flags, ManualEditFlags.SINOPSIS))
    }
}
