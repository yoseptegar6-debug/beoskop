package com.beoskop.player.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun cleanTitleFromFileName_stripsExtensionAndSeparators() {
        assertEquals("Interstellar 2014 1080p", Formatters.cleanTitleFromFileName("Interstellar.2014_1080p.mkv"))
        assertEquals("My Movie", Formatters.cleanTitleFromFileName("My-Movie.mp4"))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("00:00", Formatters.formatDuration(0L))
        assertEquals("02:05", Formatters.formatDuration(125_000L))
        assertEquals("1:05:09", Formatters.formatDuration(3_909_000L))
    }

    @Test
    fun formatResolution_mapsCommonBadges() {
        assertEquals("1080p (1920×1080)", Formatters.formatResolution(1920, 1080))
        assertEquals("4K (3840×2160)", Formatters.formatResolution(3840, 2160))
        assertEquals("720p (1280×720)", Formatters.formatResolution(1280, 720))
    }

    @Test
    fun formatSubtitleDelay_handlesZeroPositiveAndNegative() {
        assertEquals("0 ms", Formatters.formatSubtitleDelay(0L))
        assertEquals("+500 ms", Formatters.formatSubtitleDelay(500L))
        assertEquals("-1.5 dtk", Formatters.formatSubtitleDelay(-1500L))
    }
}
