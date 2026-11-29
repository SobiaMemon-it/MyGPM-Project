package com.example.mygpmadmin.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The schedule card showed Postgres times verbatim, so 13:30 read as "13:30" while the
 * rest of the app used 12-hour times. These pin the conversion, including the two hours
 * that are easy to get wrong: midnight and noon.
 */
class ScheduleTimeFormatTest {

    private fun format(value: String) =
        formatScheduleTime(value)

    @Test
    fun `afternoon and evening hours drop below twelve`() {
        assertEquals("1:00 PM", format("13:00:00"))
        assertEquals("1:30 PM", format("13:30:00"))
        assertEquals("5:30 PM", format("17:30:00"))
        assertEquals("11:59 PM", format("23:59:00"))
    }

    @Test
    fun `morning hours keep their hour and gain an AM suffix`() {
        assertEquals("8:00 AM", format("08:00:00"))
        assertEquals("9:30 AM", format("09:30:00"))
        assertEquals("11:00 AM", format("11:00:00"))
    }

    @Test
    fun `midnight is twelve AM, not zero`() {
        // 00:00 is the classic off-by-telve: rendering "0:00 AM" is wrong.
        assertEquals("12:00 AM", format("00:00:00"))
        assertEquals("12:30 AM", format("00:30:00"))
    }

    @Test
    fun `noon stays twelve PM, not zero PM`() {
        assertEquals("12:00 PM", format("12:00:00"))
        assertEquals("12:45 PM", format("12:45:00"))
    }

    @Test
    fun `inputs without seconds are handled`() {
        assertEquals("2:15 PM", format("14:15"))
        assertEquals("9:05 AM", format("09:05"))
    }

    @Test
    fun `a malformed time is passed through rather than guessed at`() {
        // Better a visible odd value than a plausible-looking wrong lecture time.
        assertEquals("--:--", format(""))
        assertEquals("nonsense", format("nonsense"))
        assertEquals("25:00", format("25:00"))
    }
}