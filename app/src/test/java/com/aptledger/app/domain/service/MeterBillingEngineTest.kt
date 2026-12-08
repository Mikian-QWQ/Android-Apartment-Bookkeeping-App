package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.FixedMiscBreakdown
import com.aptledger.app.domain.model.LeaseStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class MeterBillingEngineTest {
    private val engine = MeterBillingEngine()

    private fun sampleRoom(
        id: Long = 10L,
        buildingId: Long = 1L,
        waterPriceCents: Long = 350L,
        electricityPriceCents: Long = 85L
    ) = RoomEntity(
        id = id,
        buildingId = buildingId,
        roomNumber = "201",
        floor = 2,
        standardMonthlyRentCents = 2500_00L,
        defaultDepositCents = 2500_00L,
        waterUnitPriceCents = waterPriceCents,
        electricityUnitPriceCents = electricityPriceCents,
        internetFeeCents = 50_00L,
        trashFeeCents = 15_00L,
        propertyFeeCents = 80_00L,
        sharedFeeCents = 25_00L,
        otherFixedFeeCents = 10_00L,
        createdAt = 1000L,
        updatedAt = 1000L
    )

    private fun sampleLease(
        id: Long = 100L,
        roomId: Long = 10L,
        startDate: String = "2026-01-15",
        endDate: String = "2026-12-31",
        paymentCycleMonths: Int = 1,
        monthlyRentDay: Int = 5,
        initialWaterHundredths: Long = 1000L,
        initialElectricityHundredths: Long = 5000L,
        monthlyRentCents: Long = 2500_00L,
        status: LeaseStatus = LeaseStatus.ACTIVE
    ) = LeaseEntity(
        id = id,
        roomId = roomId,
        tenantName = "张三",
        tenantPhone = "13800138000",
        startDate = startDate,
        endDate = endDate,
        paymentCycleMonths = paymentCycleMonths,
        monthlyRentDay = monthlyRentDay,
        initialWaterHundredths = initialWaterHundredths,
        initialElectricityHundredths = initialElectricityHundredths,
        monthlyRentCents = monthlyRentCents,
        depositCents = 2500_00L,
        status = status,
        createdAt = 1000L,
        updatedAt = 1000L
    )

    @Test
    fun computeMeterReading_calculatesUsageAndHalfUpFees() {
        val room = sampleRoom(waterPriceCents = 350L, electricityPriceCents = 85L)
        // Water usage = 12.00 tons -> 12 * 3.50 = 42.00 (4200 cents)
        // Electricity usage = 25.50 kWh -> 25.50 * 0.85 = 21.675 -> HALF_UP = 2168 cents
        val result = engine.computeMeterReading(
            room = room,
            leaseId = 100L,
            billingMonth = YearMonth.of(2026, 2),
            prevWaterHundredths = 1000L,
            prevElectricityHundredths = 5000L,
            input = BatchMeterEntryInput(
                leaseId = 100L,
                roomId = 10L,
                currWaterHundredths = 2200L,
                currElectricityHundredths = 7550L
            ),
            recordedAt = 2000L
        )

        assertTrue(result is AppResult.Success)
        val entity = (result as AppResult.Success).data
        assertEquals(1200L, entity.waterUsageHundredths)
        assertEquals(4200L, entity.waterFeeCents)
        assertEquals(2550L, entity.electricityUsageHundredths)
        assertEquals(2168L, entity.electricityFeeCents)
    }

    @Test
    fun computeMeterReading_handlesMeterResetAndRejectsRollbackWithoutReset() {
        val room = sampleRoom()

        val rollbackError = engine.computeMeterReading(
            room = room,
            leaseId = 100L,
            billingMonth = YearMonth.of(2026, 2),
            prevWaterHundredths = 2000L,
            prevElectricityHundredths = 5000L,
            input = BatchMeterEntryInput(
                leaseId = 100L,
                roomId = 10L,
                currWaterHundredths = 1500L,
                currElectricityHundredths = 5100L,
                isWaterMeterReset = false
            ),
            recordedAt = 2000L
        )
        assertTrue(rollbackError is AppResult.Error)
        assertEquals("本期水表读数不能小于上期读数", (rollbackError as AppResult.Error).message)

        val elecRollbackError = engine.computeMeterReading(
            room = room,
            leaseId = 100L,
            billingMonth = YearMonth.of(2026, 2),
            prevWaterHundredths = 2000L,
            prevElectricityHundredths = 5000L,
            input = BatchMeterEntryInput(
                leaseId = 100L,
                roomId = 10L,
                currWaterHundredths = 2500L,
                currElectricityHundredths = 4900L,
                isElectricityMeterReset = false
            ),
            recordedAt = 2000L
        )
        assertTrue(elecRollbackError is AppResult.Error)
        assertEquals("本期电表读数不能小于上期读数", (elecRollbackError as AppResult.Error).message)

        val resetSuccess = engine.computeMeterReading(
            room = room,
            leaseId = 100L,
            billingMonth = YearMonth.of(2026, 2),
            prevWaterHundredths = 2000L,
            prevElectricityHundredths = 5000L,
            input = BatchMeterEntryInput(
                leaseId = 100L,
                roomId = 10L,
                currWaterHundredths = 300L,
                currElectricityHundredths = 1000L,
                isWaterMeterReset = true,
                isElectricityMeterReset = true
            ),
            recordedAt = 2000L
        )
        assertTrue(resetSuccess is AppResult.Success)
        val reading = (resetSuccess as AppResult.Success).data
        assertEquals(300L, reading.waterUsageHundredths)
        assertEquals(1000L, reading.electricityUsageHundredths)
        assertEquals(1050L, reading.waterFeeCents)
        assertEquals(850L, reading.electricityFeeCents)
    }

    @Test
    fun computeRentForMonth_handlesMultiMonthPaymentCycle() {
        val quarterlyLease = sampleLease(
            startDate = "2026-01-15",
            paymentCycleMonths = 3,
            monthlyRentCents = 2000_00L
        )

        assertEquals(0L, engine.computeRentForMonth(quarterlyLease, YearMonth.of(2025, 12)))
        assertEquals(6000_00L, engine.computeRentForMonth(quarterlyLease, YearMonth.of(2026, 1)))
        assertEquals(0L, engine.computeRentForMonth(quarterlyLease, YearMonth.of(2026, 2)))
        assertEquals(0L, engine.computeRentForMonth(quarterlyLease, YearMonth.of(2026, 3)))
        assertEquals(6000_00L, engine.computeRentForMonth(quarterlyLease, YearMonth.of(2026, 4)))
    }

    @Test
    fun computeFixedMisc_serializesAndParsesBreakdownJson() {
        val room = sampleRoom()
        val (total, jsonStr) = engine.computeFixedMisc(room)
        assertEquals(180_00L, total)
        val parsed = engine.parseFixedMiscBreakdown(jsonStr)
        assertNotNull(parsed)
        assertEquals(
            FixedMiscBreakdown(
                internet = 50_00L,
                trash = 15_00L,
                property = 80_00L,
                shared = 25_00L,
                other = 10_00L
            ),
            parsed
        )
        assertEquals(total, parsed!!.totalCents)
    }

    @Test
    fun planMonthlyBills_clampsDueDate_handlesHoldover_andIsIdempotent() {
        val room1 = sampleRoom(id = 10L, buildingId = 1L)
        val room2 = sampleRoom(id = 20L, buildingId = 2L)
        val lease1 = sampleLease(
            id = 100L,
            roomId = 10L,
            startDate = "2025-01-01",
            endDate = "2025-12-31", // holdover active lease in 2026-02
            monthlyRentDay = 31
        )
        val lease2 = sampleLease(
            id = 200L,
            roomId = 20L,
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            monthlyRentDay = 15
        )
        val reading1 = MeterReadingEntity(
            id = 1L,
            roomId = 10L,
            leaseId = 100L,
            billingMonth = "2026-02",
            prevWaterHundredths = 1000L,
            currWaterHundredths = 2000L,
            waterUsageHundredths = 1000L,
            waterUnitPriceCents = 350L,
            waterFeeCents = 3500L,
            prevElectricityHundredths = 5000L,
            currElectricityHundredths = 6000L,
            electricityUsageHundredths = 1000L,
            electricityUnitPriceCents = 85L,
            electricityFeeCents = 850L,
            recordedAt = 5000L
        )

        val plan1 = engine.planMonthlyBills(
            billingMonth = YearMonth.of(2026, 2),
            activeLeases = listOf(lease1, lease2),
            roomsById = mapOf(10L to room1, 20L to room2),
            meterReadingsByLeaseId = mapOf(100L to reading1),
            existingBillsByLeaseId = emptyMap(),
            nowMillis = 9000L
        )

        assertEquals(2, plan1.summary.createdCount)
        assertEquals(0, plan1.summary.skippedExistingCount)
        assertEquals(listOf(200L), plan1.summary.missingMeterLeaseIds)

        val bill1 = plan1.toInsert.first { it.leaseId == 100L }
        assertEquals("2026-02-28", bill1.dueDate)
        assertEquals(2500_00L + 3500L + 850L + 180_00L, bill1.totalAmountCents)

        val bill2 = plan1.toInsert.first { it.leaseId == 200L }
        assertEquals(0L, bill2.waterCents)
        assertEquals(0L, bill2.electricityCents)

        // Idempotency check: re-running with overwriteUnpaid = false skips both
        val plan2 = engine.planMonthlyBills(
            billingMonth = YearMonth.of(2026, 2),
            activeLeases = listOf(lease1, lease2),
            roomsById = mapOf(10L to room1, 20L to room2),
            meterReadingsByLeaseId = mapOf(100L to reading1),
            existingBillsByLeaseId = mapOf(100L to bill1, 200L to bill2),
            overwriteUnpaid = false,
            nowMillis = 10000L
        )
        assertEquals(0, plan2.summary.createdCount)
        assertEquals(2, plan2.summary.skippedExistingCount)
        assertTrue(plan2.toInsert.isEmpty())
        assertTrue(plan2.toUpdate.isEmpty())
    }

    @Test
    fun planMonthlyBills_refreshesUnpaidPreservingAdjustmentsAndSkipsPaidAndPartial() {
        val room = sampleRoom(id = 10L)
        val leaseUnpaid = sampleLease(id = 100L, roomId = 10L)
        val leasePartial = sampleLease(id = 101L, roomId = 10L)
        val leasePaid = sampleLease(id = 102L, roomId = 10L)

        val unpaidExisting = BillEntity(
            id = 1L,
            leaseId = 100L,
            roomId = 10L,
            buildingId = 1L,
            billingMonth = "2026-03",
            dueDate = "2026-03-05",
            rentCents = 2500_00L,
            waterCents = 0L,
            electricityCents = 0L,
            fixedMiscCents = 180_00L,
            fixedMiscBreakdownJson = "{}",
            otherAdjustmentCents = -50_00L,
            totalAmountCents = 2630_00L,
            paidAmountCents = 0L,
            status = BillStatus.UNPAID,
            notes = "老租客优惠50",
            createdAt = 1111L,
            updatedAt = 1111L
        )
        val partialExisting = unpaidExisting.copy(
            id = 2L,
            leaseId = 101L,
            paidAmountCents = 1000_00L,
            status = BillStatus.PARTIAL
        )
        val paidExisting = unpaidExisting.copy(
            id = 3L,
            leaseId = 102L,
            paidAmountCents = 2630_00L,
            status = BillStatus.PAID
        )

        val newReading = MeterReadingEntity(
            id = 10L,
            roomId = 10L,
            leaseId = 100L,
            billingMonth = "2026-03",
            prevWaterHundredths = 0L,
            currWaterHundredths = 1000L,
            waterUsageHundredths = 1000L,
            waterUnitPriceCents = 350L,
            waterFeeCents = 3500L,
            prevElectricityHundredths = 0L,
            currElectricityHundredths = 2000L,
            electricityUsageHundredths = 2000L,
            electricityUnitPriceCents = 85L,
            electricityFeeCents = 1700L,
            recordedAt = 8888L
        )

        val plan = engine.planMonthlyBills(
            billingMonth = YearMonth.of(2026, 3),
            activeLeases = listOf(leaseUnpaid, leasePartial, leasePaid),
            roomsById = mapOf(10L to room),
            meterReadingsByLeaseId = mapOf(
                100L to newReading,
                101L to newReading.copy(leaseId = 101L),
                102L to newReading.copy(leaseId = 102L)
            ),
            existingBillsByLeaseId = mapOf(
                100L to unpaidExisting,
                101L to partialExisting,
                102L to paidExisting
            ),
            overwriteUnpaid = true,
            nowMillis = 9999L
        )

        assertEquals(0, plan.summary.createdCount)
        assertEquals(1, plan.summary.updatedUnpaidCount)
        assertEquals(2, plan.summary.skippedExistingCount)
        assertEquals(1, plan.toUpdate.size)

        val updated = plan.toUpdate.first()
        assertEquals(1L, updated.id)
        assertEquals(3500L, updated.waterCents)
        assertEquals(1700L, updated.electricityCents)
        assertEquals(-50_00L, updated.otherAdjustmentCents)
        assertEquals("老租客优惠50", updated.notes)
        assertEquals(1111L, updated.createdAt)
        assertEquals(9999L, updated.updatedAt)
        assertEquals(2500_00L + 3500L + 1700L + 180_00L - 50_00L, updated.totalAmountCents)
    }
}
