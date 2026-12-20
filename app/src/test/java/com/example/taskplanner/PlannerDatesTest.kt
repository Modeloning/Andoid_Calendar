package com.example.taskplanner

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class PlannerDatesTest {
    @Test fun februaryAccountsForLeapYears() {
        assertEquals(29, PlannerDates.cells(YearMonth.of(2024, 2)).filterNotNull().size)
        assertEquals(28, PlannerDates.cells(YearMonth.of(2100, 2)).filterNotNull().size)
    }

    @Test fun dayOneIsAlignedWithMondayFirstWeek() {
        assertEquals(1, PlannerDates.cells(YearMonth.of(2026, 6)).first()?.dayOfMonth)
        val sunday = PlannerDates.cells(YearMonth.of(2026, 3))
        assertTrue(sunday.take(6).all { it == null })
        assertEquals(1, sunday[6]?.dayOfMonth)
        assertEquals(31, sunday.last()?.dayOfMonth)
    }

    @Test fun oldStoredDatesUseStrictParsing() {
        assertEquals(LocalDate.of(2026, 10, 6), PlannerDates.parse("06.10.2026"))
        assertNull(PlannerDates.parse("29.02.2026"))
        assertNull(PlannerDates.parse(""))
    }

    @Test fun yearAndMonthNeverCollide() {
        val date = LocalDate.of(2026, 12, 31)
        assertEquals("12.2026", date.format(PlannerDates.monthKey))
        assertEquals("01.2027", date.plusDays(1).format(PlannerDates.monthKey))
        assertEquals("31.12.2026", date.format(PlannerDates.stored))
    }
}
