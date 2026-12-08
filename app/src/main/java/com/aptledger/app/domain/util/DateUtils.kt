package com.aptledger.app.domain.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

object DateUtils {
    private val STRICT_DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)
    private val STRICT_MONTH_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("uuuu-MM").withResolverStyle(ResolverStyle.STRICT)
    private val DISPLAY_DATETIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun parseLocalDateOrNull(input: String): LocalDate? {
        val trimmed = input.trim()
        if (trimmed.length != 10) return null
        return try {
            LocalDate.parse(trimmed, STRICT_DATE_FORMATTER)
        } catch (_: Exception) {
            null
        }
    }

    fun parseYearMonthOrNull(input: String): YearMonth? {
        val trimmed = input.trim()
        if (trimmed.length != 7) return null
        return try {
            YearMonth.parse(trimmed, STRICT_MONTH_FORMATTER)
        } catch (_: Exception) {
            null
        }
    }

    fun clampedDueDate(billingMonth: YearMonth, monthlyRentDay: Int): LocalDate {
        val clampedInputDay = monthlyRentDay.coerceIn(1, 31)
        val day = minOf(clampedInputDay, billingMonth.lengthOfMonth())
        return billingMonth.atDay(day)
    }

    fun clampedDueDateString(billingMonthStr: String, monthlyRentDay: Int): String? {
        val ym = parseYearMonthOrNull(billingMonthStr) ?: return null
        return clampedDueDate(ym, monthlyRentDay).toString()
    }

    fun yearMonthFromEpochMillis(epochMillis: Long, zoneId: ZoneId): YearMonth {
        val localDate = localDateFromEpochMillis(epochMillis, zoneId)
        return YearMonth.from(localDate)
    }

    fun localDateFromEpochMillis(epochMillis: Long, zoneId: ZoneId): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    fun isWithinDateRange(
        date: LocalDate,
        startInclusive: LocalDate,
        endInclusive: LocalDate
    ): Boolean = !date.isBefore(startInclusive) && !date.isAfter(endInclusive)

    fun daysBetween(from: LocalDate, to: LocalDate): Long =
        ChronoUnit.DAYS.between(from, to)

    fun monthsBetween(from: YearMonth, to: YearMonth): Long =
        ChronoUnit.MONTHS.between(from, to)

    fun formatDateTimeDisplay(epochMillis: Long, zoneId: ZoneId): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(DISPLAY_DATETIME_FORMATTER)
}
