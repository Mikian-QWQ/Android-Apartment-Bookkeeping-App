package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.PaymentChannel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ReportAggregatorTest {
    private val aggregator = ReportAggregator()

    @Test
    fun aggregate_buildsTwelveMonths_yearlySummary_categoryAndBuildingBreakdowns() {
        val zone = ZoneId.of("Asia/Shanghai")
        val buildings = listOf(
            BuildingEntity(id = 1L, name = "1号楼", createdAt = 1L, updatedAt = 1L),
            BuildingEntity(id = 2L, name = "2号楼", createdAt = 1L, updatedAt = 1L)
        )
        val rooms = listOf(
            RoomEntity(
                id = 10L, buildingId = 1L, roomNumber = "101",
                standardMonthlyRentCents = 2000_00L, defaultDepositCents = 2000_00L,
                waterUnitPriceCents = 300L, electricityUnitPriceCents = 100L,
                createdAt = 1L, updatedAt = 1L
            ),
            RoomEntity(
                id = 20L, buildingId = 2L, roomNumber = "201",
                standardMonthlyRentCents = 3000_00L, defaultDepositCents = 3000_00L,
                waterUnitPriceCents = 300L, electricityUnitPriceCents = 100L,
                createdAt = 1L, updatedAt = 1L
            )
        )

        val bills = listOf(
            BillEntity(
                id = 1L, leaseId = 1L, roomId = 10L, buildingId = 1L,
                billingMonth = "2026-01", dueDate = "2026-01-05",
                rentCents = 2000_00L, waterCents = 0L, electricityCents = 0L,
                fixedMiscCents = 0L, fixedMiscBreakdownJson = "{}",
                totalAmountCents = 2000_00L, paidAmountCents = 2000_00L,
                status = BillStatus.PAID, createdAt = 1L, updatedAt = 1L
            ),
            BillEntity(
                id = 2L, leaseId = 2L, roomId = 20L, buildingId = 2L,
                billingMonth = "2026-01", dueDate = "2026-01-05",
                rentCents = 3000_00L, waterCents = 0L, electricityCents = 0L,
                fixedMiscCents = 0L, fixedMiscBreakdownJson = "{}",
                totalAmountCents = 3000_00L, paidAmountCents = 1000_00L,
                status = BillStatus.PARTIAL, createdAt = 1L, updatedAt = 1L
            ),
            BillEntity(
                id = 3L, leaseId = 1L, roomId = 10L, buildingId = 1L,
                billingMonth = "2025-12", dueDate = "2025-12-05",
                rentCents = 1800_00L, waterCents = 0L, electricityCents = 0L,
                fixedMiscCents = 0L, fixedMiscBreakdownJson = "{}",
                totalAmountCents = 1800_00L, paidAmountCents = 1800_00L,
                status = BillStatus.PAID, createdAt = 1L, updatedAt = 1L
            )
        )

        val janPay1 = Instant.parse("2026-01-05T04:00:00Z").toEpochMilli()
        val janPay2 = Instant.parse("2026-01-10T04:00:00Z").toEpochMilli()
        val dec2025Pay = Instant.parse("2025-12-10T04:00:00Z").toEpochMilli()

        val payments = listOf(
            PaymentRecordEntity(1L, 1L, 1L, 2000_00L, PaymentChannel.WECHAT, janPay1),
            PaymentRecordEntity(2L, 2L, 2L, 1000_00L, PaymentChannel.ALIPAY, janPay2),
            PaymentRecordEntity(3L, 3L, 1L, 1800_00L, PaymentChannel.CASH, dec2025Pay)
        )

        val expenses = listOf(
            ExpenseRecordEntity(1L, null, 10L, ExpenseCategory.REPAIR, 200_00L, "2026-01-12", "水龙头", 1L),
            ExpenseRecordEntity(2L, 2L, null, ExpenseCategory.CLEANING, 150_00L, "2026-01-18", "楼道保洁", 1L),
            ExpenseRecordEntity(3L, null, null, ExpenseCategory.AGENCY_FEE, 500_00L, "2026-01-20", "通用中介费", 1L),
            ExpenseRecordEntity(4L, 1L, null, ExpenseCategory.OTHER, 100_00L, "2025-12-15", "杂项", 1L)
        )

        val snapshot = aggregator.aggregate(
            year = 2026,
            selectedMonth = "2026-01",
            zoneId = zone,
            buildings = buildings,
            rooms = rooms,
            bills = bills,
            payments = payments,
            expenses = expenses
        )

        assertEquals(12, snapshot.monthlyRows.size)
        assertEquals("2026-01", snapshot.monthlyRows[0].billingMonth)
        assertEquals("2026-12", snapshot.monthlyRows[11].billingMonth)

        val janRow = snapshot.monthlyRows[0]
        assertEquals(5000_00L, janRow.receivableCents)
        assertEquals(3000_00L, janRow.collectedCents)
        assertEquals(2000_00L, janRow.unpaidCents)
        assertEquals(850_00L, janRow.expenseCents)
        assertEquals(2150_00L, janRow.netProfitCents)

        // Check Feb row is all zeros
        assertEquals(0L, snapshot.monthlyRows[1].receivableCents)
        assertEquals(0L, snapshot.monthlyRows[1].collectedCents)

        // Yearly rows include 2025 and 2026
        assertEquals(2, snapshot.yearlyRows.size)
        assertEquals(2025, snapshot.yearlyRows[0].year)
        assertEquals(1700_00L, snapshot.yearlyRows[0].netProfitCents)
        assertEquals(2026, snapshot.yearlyRows[1].year)
        assertEquals(2150_00L, snapshot.yearlyRows[1].netProfitCents)

        // Category breakdown for selectedMonth 2026-01
        assertEquals(200_00L, snapshot.expenseByCategory[ExpenseCategory.REPAIR])
        assertEquals(150_00L, snapshot.expenseByCategory[ExpenseCategory.CLEANING])
        assertEquals(500_00L, snapshot.expenseByCategory[ExpenseCategory.AGENCY_FEE])
        assertEquals(0L, snapshot.expenseByCategory[ExpenseCategory.MASTER_LANDLORD_RENT])

        // Building breakdown: room-linked expense attributed to Building 1; Building 2 has 150 expense
        assertEquals(2, snapshot.buildingRows.size)
        val b1 = snapshot.buildingRows[0]
        assertEquals(2000_00L, b1.receivableCents)
        assertEquals(2000_00L, b1.collectedCents)
        assertEquals(200_00L, b1.expenseCents)
        assertEquals(1800_00L, b1.netProfitCents)

        val b2 = snapshot.buildingRows[1]
        assertEquals(3000_00L, b2.receivableCents)
        assertEquals(1000_00L, b2.collectedCents)
        assertEquals(2000_00L, b2.unpaidCents)
        assertEquals(150_00L, b2.expenseCents)
        assertEquals(850_00L, b2.netProfitCents)
    }

    @Test
    fun aggregate_zeroDataYearProducesTwelveZeroRowsAndEmptyTotals() {
        val snapshot = aggregator.aggregate(
            year = 2027,
            selectedMonth = null,
            zoneId = ZoneId.of("UTC"),
            buildings = emptyList(),
            rooms = emptyList(),
            bills = emptyList(),
            payments = emptyList(),
            expenses = emptyList()
        )

        assertEquals(12, snapshot.monthlyRows.size)
        assertEquals("2027-01", snapshot.monthlyRows.first().billingMonth)
        assertEquals("2027-12", snapshot.monthlyRows.last().billingMonth)
        assertEquals(0L, snapshot.monthlyRows.sumOf { it.receivableCents })
        assertEquals(0L, snapshot.monthlyRows.sumOf { it.netProfitCents })
        assertEquals(1, snapshot.yearlyRows.size)
        assertEquals(2027, snapshot.yearlyRows.first().year)
        assertEquals(0L, snapshot.totalNetProfitCents)
        assertEquals(0L, snapshot.expenseByCategory.values.sum())
        assertEquals(0, snapshot.buildingRows.size)
    }
}
