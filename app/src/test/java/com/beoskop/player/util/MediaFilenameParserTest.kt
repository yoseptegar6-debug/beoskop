package com.beoskop.player.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaFilenameParserTest {

    @Test
    fun parse_standardSeasonEpisodePattern() {
        val result = MediaFilenameParser.parse("Judul.Serial.S01E02.1080p.WEB-DL.x264.mkv")
        assertEquals(DetectedMediaKind.SERIAL, result.kind)
        assertEquals("Judul Serial", result.seriesTitle)
        assertEquals(1, result.season)
        assertEquals(2, result.episode)
        assertEquals("Judul Serial S01E02", result.displayTitle)
    }

    @Test
    fun parse_xFormatEpisodePattern() {
        val result = MediaFilenameParser.parse("Breaking Bad 1x05.mp4")
        assertEquals(DetectedMediaKind.SERIAL, result.kind)
        assertEquals("Breaking Bad", result.seriesTitle)
        assertEquals(1, result.season)
        assertEquals(5, result.episode)
    }

    @Test
    fun parse_verboseSeasonAndEpisode() {
        val result = MediaFilenameParser.parse("Attack_on_Titan_Season_2_Episode_12_720p.mkv")
        assertEquals(DetectedMediaKind.SERIAL, result.kind)
        assertEquals("Attack on Titan", result.seriesTitle)
        assertEquals(2, result.season)
        assertEquals(12, result.episode)
    }

    @Test
    fun parse_filmWithBracketYear() {
        val result = MediaFilenameParser.parse("Judul Film (2021).mp4")
        assertEquals(DetectedMediaKind.FILM, result.kind)
        assertEquals("Judul Film", result.displayTitle)
        assertEquals(2021, result.year)
        assertNull(result.seriesTitle)
    }

    @Test
    fun parse_filmWithDotYearAndTechnicalTags() {
        val result = MediaFilenameParser.parse("Interstellar.2014.1080p.BluRay.x264.AAC.mp4")
        assertEquals(DetectedMediaKind.FILM, result.kind)
        assertEquals("Interstellar", result.displayTitle)
        assertEquals(2014, result.year)
    }

    @Test
    fun parse_plainFilenameDefaultsToFilm() {
        val result = MediaFilenameParser.parse("Liburan_Bali.mp4")
        assertEquals(DetectedMediaKind.FILM, result.kind)
        assertEquals("Liburan Bali", result.displayTitle)
        assertNull(result.year)
    }
}
