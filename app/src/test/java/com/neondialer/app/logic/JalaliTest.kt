package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliTest {
    @Test fun knownDates() {
        assertEquals(JalaliDate(1357, 11, 22), Jalali.fromGregorian(1979, 2, 11)) // 22 Bahman 1357
        assertEquals(JalaliDate(1378, 10, 11), Jalali.fromGregorian(2000, 1, 1))
        assertEquals(JalaliDate(1403, 1, 1), Jalali.fromGregorian(2024, 3, 20)) // Nowruz 1403
        assertEquals(JalaliDate(1404, 1, 1), Jalali.fromGregorian(2025, 3, 21)) // Nowruz 1404
        assertEquals(JalaliDate(1405, 1, 1), Jalali.fromGregorian(2026, 3, 21)) // Nowruz 1405
        assertEquals(JalaliDate(1405, 9, 14), Jalali.fromGregorian(2026, 12, 5))
        assertEquals(JalaliDate(1403, 12, 30), Jalali.fromGregorian(2025, 3, 20)) // leap Esfand 30
    }

    @Test fun toGregorian() {
        assertEquals(LocalDate.of(2026, 3, 21), Jalali.toGregorian(1405, 1, 1))
        assertEquals(LocalDate.of(1979, 2, 11), Jalali.toGregorian(1357, 11, 22))
        assertEquals(LocalDate.of(2025, 3, 20), Jalali.toGregorian(1403, 12, 30))
    }

    @Test fun leapYears() {
        assertTrue(Jalali.isLeapYear(1399))
        assertTrue(Jalali.isLeapYear(1403))
        assertFalse(Jalali.isLeapYear(1404))
        assertFalse(Jalali.isLeapYear(1402))
        assertEquals(30, Jalali.monthLength(1403, 12))
        assertEquals(29, Jalali.monthLength(1404, 12))
        assertEquals(31, Jalali.monthLength(1404, 6))
        assertEquals(30, Jalali.monthLength(1404, 7))
    }

    @Test fun roundTripEveryDayFor40Years() {
        var d = LocalDate.of(1990, 1, 1)
        var prev: JalaliDate? = null
        while (d.year < 2030) {
            val j = Jalali.fromGregorian(d)
            assertEquals(d, Jalali.toGregorian(j.year, j.month, j.day))
            assertTrue(j.day in 1..Jalali.monthLength(j.year, j.month))
            if (prev != null) {
                // consecutive days: next day of the previous Jalali date
                val expected = if (prev.day < Jalali.monthLength(prev.year, prev.month)) prev.copy(day = prev.day + 1)
                else if (prev.month < 12) JalaliDate(prev.year, prev.month + 1, 1) else JalaliDate(prev.year + 1, 1, 1)
                assertEquals(expected, j)
            }
            prev = j
            d = d.plusDays(1)
        }
    }

    @Test fun formatting() {
        assertEquals("14 آذر 1405", Jalali.format(JalaliDate(1405, 9, 14), persianScript = true))
        assertEquals("14 Azar 1405", Jalali.format(JalaliDate(1405, 9, 14), persianScript = false))
        assertEquals("1 Farvardin", Jalali.format(JalaliDate(1405, 1, 1), persianScript = false, withYear = false))
    }
}
