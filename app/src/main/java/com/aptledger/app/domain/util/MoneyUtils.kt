package com.aptledger.app.domain.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyUtils {
    const val MAX_MONEY_CENTS: Long = 100_000_000_00L // 1亿元
    const val MAX_READING_HUNDREDTHS: Long = 99_999_999_99L

    private val MONEY_REGEX = Regex("^[+-]?\\d+(\\.\\d{1,2})?$")
    private val READING_REGEX = Regex("^\\d+(\\.\\d{1,2})?$")
    private val MAX_MONEY_BD = BigDecimal.valueOf(MAX_MONEY_CENTS)
    private val MAX_READING_BD = BigDecimal.valueOf(MAX_READING_HUNDREDTHS)

    fun parseYuanToCents(input: String, allowNegative: Boolean = false): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || !MONEY_REGEX.matches(trimmed)) {
            return null
        }
        return try {
            val scaled = BigDecimal(trimmed).movePointRight(2)
            if (!allowNegative && scaled.signum() < 0) {
                return null
            }
            if (scaled.abs() > MAX_MONEY_BD) {
                return null
            }
            scaled.setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun formatYuan(
        cents: Long,
        withSymbol: Boolean = true,
        withGrouping: Boolean = true
    ): String {
        val isNegative = cents < 0L
        val absBd = BigDecimal.valueOf(cents).abs().movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY)
        val numberStr = if (withGrouping) {
            val symbols = DecimalFormatSymbols(Locale.US)
            val formatter = DecimalFormat("#,##0.00", symbols)
            formatter.format(absBd)
        } else {
            absBd.toPlainString()
        }
        return buildString {
            if (isNegative) append('-')
            if (withSymbol) append('¥')
            append(numberStr)
        }
    }

    fun formatPlainYuan(cents: Long): String =
        formatYuan(cents = cents, withSymbol = false, withGrouping = false)

    fun parseReadingToHundredths(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || !READING_REGEX.matches(trimmed)) {
            return null
        }
        return try {
            val scaled = BigDecimal(trimmed).movePointRight(2)
            if (scaled.signum() < 0 || scaled > MAX_READING_BD) {
                return null
            }
            scaled.setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun formatReading(hundredths: Long): String {
        val bd = BigDecimal.valueOf(hundredths).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY)
        return bd.toPlainString()
    }

    fun computeUtilityFeeCents(usageHundredths: Long, unitPriceCents: Long): Long {
        if (usageHundredths <= 0L || unitPriceCents <= 0L) return 0L
        return BigDecimal.valueOf(usageHundredths)
            .multiply(BigDecimal.valueOf(unitPriceCents))
            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.HALF_UP)
            .longValueExact()
    }
}
