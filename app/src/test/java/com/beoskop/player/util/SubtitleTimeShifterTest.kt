package com.beoskop.player.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleTimeShifterTest {

    @Test
    fun shiftContent_shiftsSrtForward() {
        val srt = """
            1
            00:00:01,500 --> 00:00:03,000
            Halo BEOSKOP!
        """.trimIndent()

        val expected = """
            1
            00:00:02,000 --> 00:00:03,500
            Halo BEOSKOP!
        """.trimIndent()

        assertEquals(expected, SubtitleTimeShifter.shiftContent(srt, 500L))
    }

    @Test
    fun shiftContent_clampsNegativeShiftAtZero() {
        val srt = "00:00:00,200 --> 00:00:01,000"
        assertEquals("00:00:00,000 --> 00:00:00,500", SubtitleTimeShifter.shiftContent(srt, -500L))
    }

    @Test
    fun shiftContent_shiftsWebVttShortAndLongAndPreservesCueSettings() {
        val vtt = """
            WEBVTT

            00:10.000 --> 00:12.500 align:center
            Baris pertama

            01:00:00.000 --> 01:00:02.000
            Baris kedua
        """.trimIndent()

        val expected = """
            WEBVTT

            00:00:11.000 --> 00:00:13.500 align:center
            Baris pertama

            01:00:01.000 --> 01:00:03.000
            Baris kedua
        """.trimIndent()

        assertEquals(expected, SubtitleTimeShifter.shiftContent(vtt, 1000L))
    }
}
