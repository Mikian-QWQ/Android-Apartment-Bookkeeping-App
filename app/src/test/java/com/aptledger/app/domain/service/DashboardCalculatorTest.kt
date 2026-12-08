package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class DashboardCalculatorTest {
    private val resolver = RoomStatusResolver()
    private val calculator = DashboardCalculator(resolver)

    private fun room(id: Long) = RoomEntity(
        id = id,
        buildingId = 1L,
        roomNumber = "10$id",
        standardMonthlyRentCents = 2000_00L,
        defaultDepositCents = 2000_00L,
        waterUnitPriceCents = 300L,
        electricityUnitPriceCents = 100L,
        createdAt = 1L,
        updatedAt = 1L
    )

    private fun lease(id: Long, roomId: Long) = LeaseEntity(
        id = id,
        roomId = roomId,
        tenantName = "租客$id",
        tenantPhone = "1380013800$id",
        startDate = "2026-01-01",
        endDate = "2026-12-31",
        monthlyRentCents = 2000_00L,
        depositCents = 2000_00L,
        status = LeaseStatus.ACTIVE,
        createdAt = 1L,
        updatedAt = 1L
    )

    private fun bill(
        id: Long,
        leaseId: Long,
        roomId: Long,
        billingMonth: String,
        dueDate: String,
        total: Long,
        paid: Long,
        status: BillStatus
    ) = BillEntity(
        id = id,
        leaseId = leaseId,
        roomId = roomId,
        buildingId = 1L,
        billingMonth = billingMonth,
        dueDate = dueDate,
        rentCents = total,
        waterCents = 0L,
        electricityCents = 0L,
        fixedMiscCents = 0L,
        fixedMiscBreakdownJson = "{}",
        totalAmountCents = total,
        paidAmountCents = paid,
        status = status,
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test
    fun calculate_computesAllSixKpisAndZoneCashBasisCorrectly() {
        val zone = ZoneId.of("Asia/Shanghai")
        val currentMonth = YearMonth.of(2026, 3)
        val today = LocalDate.of(2026, 3, 15)

        val buildings = listOf(BuildingEntity(id = 1L, name = "A栋", createdAt = 1L, updatedAt = 1L))
        val rooms = listOf(room(1L), room(2L), room(3L), room(4L))
        val leases = listOf(lease(10L, 1L), lease(20L, 2L), lease(30L, 3L)) // 4th room vacant -> 25%

        val bills = listOf(
            // Current month bills: 2000 + 2500 + 3000 = 7500 receivable; unpaid = 500 + 3000 = 3500
            bill(1L, 10L, 1L, "2026-03", "2026-03-05", 2000_00L, 2000_00L, BillStatus.PAID),
            bill(2L, 20L, 2L, "2026-03", "2026-03-10", 2500_00L, 2000_00L, BillStatus.PARTIAL),
            bill(3L, 30L, 3L, "2026-03", "2026-03-20", 3000_00L, 0L, BillStatus.UNPAID),
            // Prior month arrears: 1200 unpaid -> totalArrears = 3500 + 1200 = 4700
            bill(4L, 10L, 1L, "2026-02", "2026-02-05", 2000_00L, 800_00L, BillStatus.PARTIAL)
        )

        // 2026-02-28T20:00:00Z == 2026-03-01T04:00:00+08:00 in Asia/Shanghai -> counts in 2026-03!
        val crossBoundaryMillis = Instant.parse("2026-02-28T20:00:00Z").toEpochMilli()
        val midMarchMillis = Instant.parse("2026-03-10T06:00:00Z").toEpochMilli()
        val febMillis = Instant.parse("2026-02-10T06:00:00Z").toEpochMilli()

        val payments = listOf(
            PaymentRecordEntity(1L, 1L, 10L, 2000_00L, PaymentChannel.WECHAT, crossBoundaryMillis),
            PaymentRecordEntity(2L, 2L, 20L, 2000_00L, PaymentChannel.DEPOSIT_OFFSET, midMarchMillis),
            PaymentRecordEntity(3L, 4L, 10L, 800_00L, PaymentChannel.ALIPAY, febMillis)
        )

        val expenses = listOf(
            ExpenseRecordEntity(1L, 1L, 1L, ExpenseCategory.REPAIR, 500_00L, "2026-03-08", "修水管", 1L),
            ExpenseRecordEntity(2L, 1L, null, ExpenseCategory.CLEANING, 300_00L, "2026-03-12", "保洁", 1L),
            ExpenseRecordEntity(3L, 1L, null, ExpenseCategory.OTHER, 900_00L, "2026-02-20", "上月支出", 1L)
        )

        val snapshot = calculator.calculate(
            currentMonth = currentMonth,
            today = today,
            zoneId = zone,
            buildings = buildings,
            rooms = rooms,
            activeLeases = leases,
            bills = bills,
            payments = payments,
            expenses = expenses
        )

        assertEquals("2026-03", snapshot.billingMonth)
        assertEquals(7500_00L, snapshot.monthReceivableCents)
        assertEquals(4000_00L, snapshot.monthCollectedCents)
        assertEquals(3500_00L, snapshot.monthUnpaidCents)
        assertEquals(4700_00L, snapshot.totalArrearsCents)
        assertEquals(800_00L, snapshot.monthExpenseCents)
        assertEquals(3200_00L, snapshot.monthNetProfitCents)
        assertEquals(4, snapshot.totalRooms)
        assertEquals(1, snapshot.vacantRooms)
        assertEquals(3, snapshot.rentedRooms)
        assertEquals(25.0, snapshot.vacancyRatePercent, 0.0001)
    }

    @Test
    fun calculate_zeroRoomsProducesZeroVacancyRate() {
        val snapshot = calculator.calculate(
            currentMonth = YearMonth.of(2026, 3),
            today = LocalDate.of(2026, 3, 15),
            zoneId = ZoneId.of("UTC"),
            buildings = emptyList(),
            rooms = emptyList(),
            activeLeases = emptyList(),
            bills = emptyList(),
            payments = emptyList(),
            expenses = emptyList()
        )
        assertEquals(0, snapshot.totalRooms)
        assertEquals(0, snapshot.vacantRooms)
        assertEquals(0.0, snapshot.vacancyRatePercent, 0.0001)
        assertEquals(0L, snapshot.monthNetProfitCents)
    }
}
