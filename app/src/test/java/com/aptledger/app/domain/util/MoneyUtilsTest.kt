package com.aptledger.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parseYuanToCents_validFormats() {
        assertEquals(0L, MoneyUtils.parseYuanToCents("0"))
        assertEquals(0L, MoneyUtils.parseYuanToCents("0.00"))
        assertEquals(150000L, MoneyUtils.parseYuanToCents("1500"))
        assertEquals(150050L, MoneyUtils.parseYuanToCents("1500.5"))
        assertEquals(150055L, MoneyUtils.parseYuanToCents(" 1500.55 "))
        assertEquals(5L, MoneyUtils.parseYuanToCents("0.05"))
        assertEquals(MoneyUtils.MAX_MONEY_CENTS, MoneyUtils.parseYuanToCents("100000000.00"))
    }

    @Test
    fun parseYuanToCents_rejectsInvalidOrOverflow() {
        assertNull(MoneyUtils.parseYuanToCents(""))
        assertNull(MoneyUtils.parseYuanToCents("   "))
        assertNull(MoneyUtils.parseYuanToCents("abc"))
        assertNull(MoneyUtils.parseYuanToCents("NaN"))
        assertNull(MoneyUtils.parseYuanToCents("Infinity"))
        assertNull(MoneyUtils.parseYuanToCents("1e5"))
        assertNull(MoneyUtils.parseYuanToCents("10.123"))
        assertNull(MoneyUtils.parseYuanToCents("-10.00", allowNegative = false))
        assertNull(MoneyUtils.parseYuanToCents("100000000.01"))
        assertNull(MoneyUtils.parseYuanToCents("99999999999999999999999999"))
    }

    @Test
    fun parseYuanToCents_negativeAllowed() {
        assertEquals(-50025L, MoneyUtils.parseYuanToCents("-500.25", allowNegative = true))
        assertNull(MoneyUtils.parseYuanToCents("-100000000.01", allowNegative = true))
    }

    @Test
    fun formatYuan_formatsCorrectly() {
        assertEquals("¥1,500.50", MoneyUtils.formatYuan(150050L))
        assertEquals("-¥500.00", MoneyUtils.formatYuan(-50000L))
        assertEquals("¥0.00", MoneyUtils.formatYuan(0L))
        assertEquals("¥0.05", MoneyUtils.formatYuan(5L))
        assertEquals("1500.50", MoneyUtils.formatPlainYuan(150050L))
        assertEquals("-500.00", MoneyUtils.formatPlainYuan(-50000L))
    }

    @Test
    fun parseReadingToHundredths_validAndInvalid() {
        assertEquals(0L, MoneyUtils.parseReadingToHundredths("0"))
        assertEquals(12550L, MoneyUtils.parseReadingToHundredths("125.5"))
        assertEquals(4000L, MoneyUtils.parseReadingToHundredths("40"))
        assertEquals(9999999999L, MoneyUtils.parseReadingToHundredths("99999999.99"))

        assertNull(MoneyUtils.parseReadingToHundredths(""))
        assertNull(MoneyUtils.parseReadingToHundredths("-1"))
        assertNull(MoneyUtils.parseReadingToHundredths("12.345"))
        assertNull(MoneyUtils.parseReadingToHundredths("100000000.00"))
        assertNull(MoneyUtils.parseReadingToHundredths("1e2"))
    }

    @Test
    fun computeUtilityFeeCents_roundsHalfUpAccurately() {
        // 25.50 * 0.85 = 21.675 -> 21.68 (2168 cents)
        assertEquals(2168L, MoneyUtils.computeUtilityFeeCents(2550L, 85L))
        // 10.00 * 3.50 = 35.00 -> 3500 cents
        assertEquals(3500L, MoneyUtils.computeUtilityFeeCents(1000L, 350L))
        assertEquals(0L, MoneyUtils.computeUtilityFeeCents(0L, 350L))
        assertEquals(0L, MoneyUtils.computeUtilityFeeCents(1000L, 0L))
    }
}
