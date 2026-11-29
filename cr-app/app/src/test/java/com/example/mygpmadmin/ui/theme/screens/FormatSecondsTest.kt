package com.example.mygpmadmin.ui.theme.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatSecondsTest {

    @Test
    fun secondsUnderAMinuteRenderBare() {
        assertEquals("0s", formatSeconds(0))
        assertEquals("9s", formatSeconds(9))
        assertEquals("59s", formatSeconds(59))
    }

    @Test
    fun minutesPadTheSeconds() {
        assertEquals("1m 00s", formatSeconds(60))
        assertEquals("1m 05s", formatSeconds(65))
        assertEquals("10m 00s", formatSeconds(600))
        assertEquals("9m 59s", formatSeconds(599))
    }

    @Test
    fun negativesClampToZero() {
        assertEquals("0s", formatSeconds(-1))
        assertEquals("0s", formatSeconds(Int.MIN_VALUE))
    }
}
