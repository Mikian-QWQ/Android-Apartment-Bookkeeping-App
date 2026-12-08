package com.aptledger.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class DateUtilsTest {

    @Test
    fun parseLocalDateOrNull_strictValidation() {
        assertEquals(LocalDate.of(2026, 2, 28), DateUtils.parseLocalDateOrNull("2026-02-28"))
        assertEquals(LocalDate.of(2024, 2, 29), DateUtils.parseLocalDateOrNull("2024-02-29"))
        assertNull(DateUtils.parseLocalDateOrNull("2025-02-29"))
        assertNull(DateUtils.parseLocalDateOrNull("2026-13-01"))
        assertNull(DateUtils.parseLocalDateOrNull("2026/02/01"))
        assertNull(DateUtils.parseLocalDateOrNull("2026-2-1"))
    }

    @Test
    fun parseYearMonthOrNull_strictValidation() {
        assertEquals(YearMonth.of(2026, 2), DateUtils.parseYearMonthOrNull("2026-02"))
        assertNull(DateUtils.parseYearMonthOrNull("2026-13"))
        assertNull(DateUtils.parseYearMonthOrNull("2026-2"))
    }

    @Test
    fun clampedDueDate_clampsDay31InShortMonthsAndFeb() {
        assertEquals(LocalDate.of(2025, 2, 28), DateUtils.clampedDueDate(YearMonth.of(2025, 2), 31))
        assertEquals(LocalDate.of(2024, 2, 29), DateUtils.clampedDueDate(YearMonth.of(2024, 2), 31))
        assertEquals(LocalDate.of(2026, 4, 30), DateUtils.clampedDueDate(YearMonth.of(2026, 4), 31))
        assertEquals(LocalDate.of(2026, 1, 31), DateUtils.clampedDueDate(YearMonth.of(2026, 1), 31))
        assertEquals(LocalDate.of(2026, 2, 15), DateUtils.clampedDueDate(YearMonth.of(2026, 2), 15))
        assertEquals("2025-02-28", DateUtils.clampedDueDateString("2025-02", 31))
    }

    @Test
    fun zoneAwareEpochMillisConversion() {
        // 2026-02-28T20:00:00Z is 2026-03-01T04:00:00+08:00 in Asia/Shanghai
        val instantMillis = Instant.parse("2026-02-28T20:00:00Z").toEpochMilli()
        assertEquals(YearMonth.of(2026, 2), DateUtils.yearMonthFromEpochMillis(instantMillis, ZoneId.of("UTC")))
        assertEquals(YearMonth.of(2026, 3), DateUtils.yearMonthFromEpochMillis(instantMillis, ZoneId.of("Asia/Shanghai")))
        assertEquals(LocalDate.of(2026, 3, 1), DateUtils.localDateFromEpochMillis(instantMillis, ZoneId.of("Asia/Shanghai")))
    }

    @Test
    fun dateRangeAndDiffHelpers() {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 1, 31)
        assertTrue(DateUtils.isWithinDateRange(start, start, end))
        assertTrue(DateUtils.isWithinDateRange(end, start, end))
        assertFalse(DateUtils.isWithinDateRange(LocalDate.of(2026, 2, 1), start, end))
        assertEquals(30L, DateUtils.daysBetween(start, end))
        assertEquals(12L, DateUtils.monthsBetween(YearMonth.of(2025, 1), YearMonth.of(2026, 1)))
        assertNotNull(DateUtils.formatDateTimeDisplay(0L, ZoneId.of("UTC")))
    }
}
