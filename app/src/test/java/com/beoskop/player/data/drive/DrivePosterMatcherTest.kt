package com.beoskop.player.data.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrivePosterMatcherTest {

    @Test
    fun matchesExactVideoStemCaseInsensitively() {
        val images = listOf(
            DriveImageCandidate("1", "other.jpg"),
            DriveImageCandidate("2", "Film Langka (2024).PNG")
        )
        val matched = DrivePosterMatcher.findMatchingImage("film langka (2024).mkv", images)
        assertEquals("2", matched?.id)
    }

    @Test
    fun matchesPosterSuffixForMovieWithoutLeakingGenericPoster() {
        val images = listOf(
            DriveImageCandidate("1", "poster.jpg"),
            DriveImageCandidate("2", "Indie Movie-poster.webp")
        )
        val matched = DrivePosterMatcher.findMatchingImage("Indie Movie.mp4", images)
        assertEquals("2", matched?.id)

        val unmatched = DrivePosterMatcher.findMatchingImage("Another Movie.mp4", images)
        assertNull(unmatched)
    }

    @Test
    fun matchesSeriesTitleOrGenericPosterForSerials() {
        val images = listOf(
            DriveImageCandidate("1", "poster.jpg")
        )
        val matched = DrivePosterMatcher.findMatchingImage(
            videoFileName = "Breaking Bad S01E01.mkv",
            imagesInSameFolder = images,
            serialTitle = "Breaking Bad"
        )
        assertEquals("1", matched?.id)
    }

    @Test
    fun upgradesGoogleDriveThumbnailResolution() {
        val raw = "https://lh3.googleusercontent.com/drive-storage/abc123=s220"
        assertEquals(
            "https://lh3.googleusercontent.com/drive-storage/abc123=s640",
            DrivePosterMatcher.upgradeThumbnailSize(raw, 640)
        )
    }
}
