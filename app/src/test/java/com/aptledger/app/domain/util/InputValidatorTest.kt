package com.aptledger.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorTest {

    @Test
    fun validateRequiredName_checksBlankLengthAndControlChars() {
        assertTrue(InputValidator.validateRequiredName("阳光公寓A栋", "楼栋名称").isValid)
        assertFalse(InputValidator.validateRequiredName("   ", "楼栋名称").isValid)
        assertFalse(InputValidator.validateRequiredName("a".repeat(65), "楼栋名称").isValid)
        assertTrue(InputValidator.validateRequiredName("a".repeat(64), "楼栋名称").isValid)
        assertFalse(InputValidator.validateRequiredName("Room\u0000101", "房号").isValid)
    }

    @Test
    fun validatePhone_supportsValidAndRejectsInvalid() {
        assertTrue(InputValidator.validatePhone("13800138000").isValid)
        assertTrue(InputValidator.validatePhone("010-88886666").isValid)
        assertTrue(InputValidator.validatePhone("+86 13800138000").isValid)

        assertFalse(InputValidator.validatePhone("").isValid)
        assertFalse(InputValidator.validatePhone("12345").isValid)
        assertFalse(InputValidator.validatePhone("138abc12345").isValid)
        assertFalse(InputValidator.validatePhone("123456789012345678901").isValid)
        assertFalse(InputValidator.validatePhone("-------").isValid)
    }

    @Test
    fun validateMoneyHelpers_checkBoundsAndSigns() {
        assertTrue(InputValidator.validateNonNegativeMoney("0", "押金").isValid)
        assertFalse(InputValidator.validatePositiveMoney("0", "收款金额").isValid)
        assertTrue(InputValidator.validatePositiveMoney("0.01", "收款金额").isValid)
        assertFalse(InputValidator.validateNonNegativeMoney("-10", "水费").isValid)
        assertFalse(InputValidator.validateNonNegativeMoney("10.123", "水费").isValid)
    }

    @Test
    fun validateMeterReadingPair_handlesRollbackAndReset() {
        assertTrue(InputValidator.validateMeterReadingPair(10000L, 12500L, isReset = false, meterLabel = "水表").isValid)
        assertTrue(InputValidator.validateMeterReadingPair(10000L, 10000L, isReset = false, meterLabel = "水表").isValid)

        val rollback = InputValidator.validateMeterReadingPair(10000L, 9000L, isReset = false, meterLabel = "水表")
        assertFalse(rollback.isValid)
        assertEquals("本期水表读数不能小于上期读数", rollback.errorMessageOrNull)

        assertTrue(InputValidator.validateMeterReadingPair(10000L, 500L, isReset = true, meterLabel = "水表").isValid)
        assertFalse(InputValidator.validateMeterReadingPair(10000L, -100L, isReset = true, meterLabel = "水表").isValid)
    }

    @Test
    fun validateLeaseInput_checksDatesCycleRentDayAndAmounts() {
        assertTrue(
            InputValidator.validateLeaseInput(
                tenantName = "张三",
                tenantPhone = "13800138000",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                paymentCycleMonths = 1,
                monthlyRentDay = 5,
                monthlyRentCents = 250000L,
                depositCents = 250000L,
                initialWaterHundredths = 1000L,
                initialElectricityHundredths = 5000L
            ).isValid
        )

        assertFalse(
            InputValidator.validateLeaseInput(
                tenantName = "张三",
                tenantPhone = "13800138000",
                startDate = "2026-05-01",
                endDate = "2026-04-30",
                paymentCycleMonths = 1,
                monthlyRentDay = 5,
                monthlyRentCents = 250000L,
                depositCents = 250000L,
                initialWaterHundredths = 1000L,
                initialElectricityHundredths = 5000L
            ).isValid
        )

        assertFalse(
            InputValidator.validateLeaseInput(
                tenantName = "张三",
                tenantPhone = "13800138000",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                paymentCycleMonths = 0,
                monthlyRentDay = 32,
                monthlyRentCents = 250000L,
                depositCents = 250000L,
                initialWaterHundredths = 1000L,
                initialElectricityHundredths = 5000L
            ).isValid
        )
    }

    @Test
    fun sanitizeFileName_cleansUnsafeChars() {
        assertEquals("公寓账单_2026-02.csv", InputValidator.sanitizeFileName("公寓账单/2026-02.csv"))
        assertEquals("export", InputValidator.sanitizeFileName("   "))
    }
}
