package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.model.LeaseStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutSettlementEngineTest {
    private val meterEngine = MeterBillingEngine()
    private val engine = CheckoutSettlementEngine(meterEngine)

    private fun room() = RoomEntity(
        id = 1L,
        buildingId = 1L,
        roomNumber = "301",
        standardMonthlyRentCents = 2000_00L,
        defaultDepositCents = 2000_00L,
        waterUnitPriceCents = 400L, // 4.00/ton
        electricityUnitPriceCents = 100L, // 1.00/kWh
        createdAt = 1L,
        updatedAt = 1L
    )

    private fun lease(depositCents: Long = 2000_00L, status: LeaseStatus = LeaseStatus.ACTIVE) = LeaseEntity(
        id = 10L,
        roomId = 1L,
        tenantName = "王五",
        tenantPhone = "13700137000",
        startDate = "2026-01-01",
        endDate = "2026-12-31",
        initialWaterHundredths = 1000L,
        initialElectricityHundredths = 2000L,
        monthlyRentCents = 2000_00L,
        depositCents = depositCents,
        status = status,
        createdAt = 1L,
        updatedAt = 1L
    )

    private fun unpaidBill(id: Long, month: String, total: Long, paid: Long = 0L) = BillEntity(
        id = id,
        leaseId = 10L,
        roomId = 1L,
        buildingId = 1L,
        billingMonth = month,
        dueDate = "$month-01",
        rentCents = total,
        waterCents = 0L,
        electricityCents = 0L,
        fixedMiscCents = 0L,
        fixedMiscBreakdownJson = "{}",
        totalAmountCents = total,
        paidAmountCents = paid,
        status = if (paid > 0L) BillStatus.PARTIAL else BillStatus.UNPAID,
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test
    fun calculatePreview_positiveRefundAndOffsetsOldestBillsFirst() {
        // Deposit = 2000.00
        // Final water: (15.00 - 10.00) * 4.00 = 20.00
        // Final electricity: (70.00 - 20.00) * 1.00 = 50.00
        // Deduction: 保洁费 100.00
        // Remaining deposit for bills = 2000 - 20 - 50 - 100 = 1830.00
        // Unpaid bills: Feb 800.00 + Mar 500.00 = 1300.00
        // Refund = 2000 - (1300 + 20 + 50 + 100) = 530.00
        val bills = listOf(
            unpaidBill(2L, "2026-03", 500_00L),
            unpaidBill(1L, "2026-02", 800_00L)
        )
        val result = engine.calculatePreview(
            lease = lease(depositCents = 2000_00L),
            room = room(),
            unpaidOrPartialBills = bills,
            prevWaterHundredths = 1000L,
            prevElectricityHundredths = 2000L,
            checkoutDate = "2026-03-20",
            checkoutWaterHundredths = 1500L,
            checkoutElectricityHundredths = 7000L,
            deductions = listOf(DeductionItem("保洁费", 100_00L)),
            remarks = "正常退房"
        )

        assertTrue(result is AppResult.Success)
        val preview = (result as AppResult.Success).data
        assertEquals(20_00L, preview.finalWaterFeeCents)
        assertEquals(50_00L, preview.finalElectricityFeeCents)
        assertEquals(100_00L, preview.totalDeductionsCents)
        assertEquals(1300_00L, preview.unpaidBillsCents)
        assertEquals(1470_00L, preview.totalSettlementChargesCents)
        assertEquals(1830_00L, preview.depositRemainingForBillsCents)
        assertEquals(530_00L, preview.depositRefundCents)

        val offsets = engine.computeBillOffsets(bills, preview.depositRemainingForBillsCents)
        assertEquals(2, offsets.size)
        assertEquals(1L, offsets[0].bill.id) // oldest Feb bill first
        assertEquals(800_00L, offsets[0].offsetCents)
        assertEquals(2L, offsets[1].bill.id)
        assertEquals(500_00L, offsets[1].offsetCents)

        val encoded = engine.encodeDeductionNotes(preview.deductions, preview.remarks)
        val decoded = engine.decodeDeductionNotes(encoded)
        assertEquals(preview.deductions, decoded?.items)
        assertEquals("正常退房", decoded?.remarks)
    }

    @Test
    fun calculatePreview_negativeRefund_partialOffsetAndRemainderLeftUnpaid() {
        // Deposit = 1000.00
        // Final water = 100.00, Final elec = 100.00, Deduction = 200.00 -> 400.00 consumed first
        // Remaining deposit for bills = 1000 - 400 = 600.00
        // Unpaid bills: Feb 500.00, Mar 400.00, Apr 300.00 (total 1200.00)
        // Total charges = 1600.00 -> depositRefund = -600.00 (tenant owes 600.00)
        val bills = listOf(
            unpaidBill(3L, "2026-04", 300_00L),
            unpaidBill(1L, "2026-02", 500_00L),
            unpaidBill(2L, "2026-03", 400_00L)
        )
        val result = engine.calculatePreview(
            lease = lease(depositCents = 1000_00L),
            room = room(),
            unpaidOrPartialBills = bills,
            prevWaterHundredths = 1000L,
            prevElectricityHundredths = 2000L,
            checkoutDate = "2026-04-05",
            checkoutWaterHundredths = 3500L, // +25 * 4 = 100.00
            checkoutElectricityHundredths = 12000L, // +100 * 1 = 100.00
            deductions = listOf(DeductionItem("墙面修补", 200_00L))
        )

        assertTrue(result is AppResult.Success)
        val preview = (result as AppResult.Success).data
        assertEquals(600_00L, preview.depositRemainingForBillsCents)
        assertEquals(-600_00L, preview.depositRefundCents)

        val offsets = engine.computeBillOffsets(bills, preview.depositRemainingForBillsCents)
        assertEquals(2, offsets.size)
        assertEquals(1L, offsets[0].bill.id)
        assertEquals(500_00L, offsets[0].offsetCents)
        assertEquals(2L, offsets[1].bill.id)
        assertEquals(100_00L, offsets[1].offsetCents) // Partial offset; Apr bill gets 0
    }

    @Test
    fun calculatePreview_supportsMeterResetAndRejectsInvalidInputs() {
        val resetResult = engine.calculatePreview(
            lease = lease(),
            room = room(),
            unpaidOrPartialBills = emptyList(),
            prevWaterHundredths = 5000L,
            prevElectricityHundredths = 8000L,
            checkoutDate = "2026-02-15",
            checkoutWaterHundredths = 200L,
            checkoutElectricityHundredths = 500L,
            isWaterMeterReset = true,
            isElectricityMeterReset = true
        )
        assertTrue(resetResult is AppResult.Success)
        val resetPreview = (resetResult as AppResult.Success).data
        assertEquals(200L, resetPreview.waterUsageHundredths)
        assertEquals(800L, resetPreview.finalWaterFeeCents)
        assertEquals(500L, resetPreview.electricityUsageHundredths)
        assertEquals(500L, resetPreview.finalElectricityFeeCents)

        // Already checked out
        assertTrue(
            engine.calculatePreview(
                lease = lease(status = LeaseStatus.CHECKED_OUT),
                room = room(),
                unpaidOrPartialBills = emptyList(),
                prevWaterHundredths = 0L,
                prevElectricityHundredths = 0L,
                checkoutDate = "2026-02-15",
                checkoutWaterHundredths = 100L,
                checkoutElectricityHundredths = 100L
            ) is AppResult.Error
        )

        // Checkout date before startDate
        assertTrue(
            engine.calculatePreview(
                lease = lease(),
                room = room(),
                unpaidOrPartialBills = emptyList(),
                prevWaterHundredths = 0L,
                prevElectricityHundredths = 0L,
                checkoutDate = "2025-12-31",
                checkoutWaterHundredths = 100L,
                checkoutElectricityHundredths = 100L
            ) is AppResult.Error
        )

        // Meter rollback without reset flag
        assertTrue(
            engine.calculatePreview(
                lease = lease(),
                room = room(),
                unpaidOrPartialBills = emptyList(),
                prevWaterHundredths = 500L,
                prevElectricityHundredths = 500L,
                checkoutDate = "2026-02-15",
                checkoutWaterHundredths = 400L,
                checkoutElectricityHundredths = 600L
            ) is AppResult.Error
        )

        // Blank deduction title or negative amount
        assertTrue(
            engine.calculatePreview(
                lease = lease(),
                room = room(),
                unpaidOrPartialBills = emptyList(),
                prevWaterHundredths = 0L,
                prevElectricityHundredths = 0L,
                checkoutDate = "2026-02-15",
                checkoutWaterHundredths = 100L,
                checkoutElectricityHundredths = 100L,
                deductions = listOf(DeductionItem("  ", 100L))
            ) is AppResult.Error
        )
        assertTrue(
            engine.calculatePreview(
                lease = lease(),
                room = room(),
                unpaidOrPartialBills = emptyList(),
                prevWaterHundredths = 0L,
                prevElectricityHundredths = 0L,
                checkoutDate = "2026-02-15",
                checkoutWaterHundredths = 100L,
                checkoutElectricityHundredths = 100L,
                deductions = listOf(DeductionItem("损坏", -100L))
            ) is AppResult.Error
        )
    }
}
