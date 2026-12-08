package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AlertType
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.RoomStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RoomStatusResolverTest {
    private val resolver = RoomStatusResolver()

    private fun room(id: Long = 1L, roomNumber: String = "101") = RoomEntity(
        id = id,
        buildingId = 1L,
        roomNumber = roomNumber,
        floor = 1,
        standardMonthlyRentCents = 2000_00L,
        defaultDepositCents = 2000_00L,
        waterUnitPriceCents = 300L,
        electricityUnitPriceCents = 100L,
        createdAt = 100L,
        updatedAt = 100L
    )

    private fun lease(
        id: Long = 10L,
        roomId: Long = 1L,
        startDate: String = "2026-01-01",
        endDate: String = "2026-12-31",
        monthlyRentDay: Int = 10,
        status: LeaseStatus = LeaseStatus.ACTIVE
    ) = LeaseEntity(
        id = id,
        roomId = roomId,
        tenantName = "李四",
        tenantPhone = "13900139000",
        startDate = startDate,
        endDate = endDate,
        monthlyRentDay = monthlyRentDay,
        monthlyRentCents = 2000_00L,
        depositCents = 2000_00L,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )

    private fun bill(
        id: Long = 100L,
        leaseId: Long = 10L,
        roomId: Long = 1L,
        billingMonth: String = "2026-03",
        dueDate: String = "2026-03-10",
        totalAmountCents: Long = 2000_00L,
        paidAmountCents: Long = 0L,
        status: BillStatus = BillStatus.UNPAID
    ) = BillEntity(
        id = id,
        leaseId = leaseId,
        roomId = roomId,
        buildingId = 1L,
        billingMonth = billingMonth,
        dueDate = dueDate,
        rentCents = totalAmountCents,
        waterCents = 0L,
        electricityCents = 0L,
        fixedMiscCents = 0L,
        fixedMiscBreakdownJson = "{}",
        totalAmountCents = totalAmountCents,
        paidAmountCents = paidAmountCents,
        status = status,
        createdAt = 100L,
        updatedAt = 100L
    )

    @Test
    fun resolveRoom_vacantWhenNoActiveLease() {
        val info = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = null,
            leaseBills = emptyList(),
            today = LocalDate.of(2026, 3, 5)
        )
        assertEquals(RoomStatus.VACANT, info.primaryStatus)
        assertFalse(info.isOverdue)
        assertFalse(info.isDueSoon)
        assertFalse(info.isExpiringSoon)
        assertNull(info.daysUntilLeaseEnd)
        assertFalse(info.hasUnbilledRentDueSoon)
    }

    @Test
    fun resolveRoom_rentedWhenActiveAndNoAlerts() {
        val today = LocalDate.of(2026, 3, 1)
        val activeLease = lease(endDate = "2026-12-31", monthlyRentDay = 15)
        val futureBill = bill(dueDate = "2026-03-15")
        val info = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = activeLease,
            leaseBills = listOf(futureBill),
            today = today
        )
        assertEquals(RoomStatus.RENTED, info.primaryStatus)
        assertFalse(info.isOverdue)
        assertFalse(info.isDueSoon)
        assertFalse(info.isExpiringSoon)
        assertEquals(2000_00L, info.unpaidAmountCents)
    }

    @Test
    fun resolveRoom_overdueAndDueSoonBoundaries() {
        val today = LocalDate.of(2026, 3, 10)
        val activeLease = lease(endDate = "2026-12-31", monthlyRentDay = 10)

        // Overdue by 3 days (partial payment left 500.00)
        val overdueBill = bill(
            id = 1L,
            dueDate = "2026-03-07",
            totalAmountCents = 2000_00L,
            paidAmountCents = 1500_00L,
            status = BillStatus.PARTIAL
        )
        val overdueInfo = resolver.resolveRoom(room(), "A栋", activeLease, listOf(overdueBill), today)
        assertEquals(RoomStatus.PENDING_RENT, overdueInfo.primaryStatus)
        assertTrue(overdueInfo.isOverdue)
        assertFalse(overdueInfo.isDueSoon)
        assertEquals(3L, overdueInfo.overdueDays)
        assertEquals(500_00L, overdueInfo.overdueAmountCents)

        // Due exactly in 5 days (2026-03-15) -> due soon
        val dueSoonBill = bill(id = 2L, dueDate = "2026-03-15", totalAmountCents = 1800_00L)
        val dueSoonInfo = resolver.resolveRoom(room(), "A栋", activeLease, listOf(dueSoonBill), today)
        assertEquals(RoomStatus.PENDING_RENT, dueSoonInfo.primaryStatus)
        assertFalse(dueSoonInfo.isOverdue)
        assertTrue(dueSoonInfo.isDueSoon)
        assertEquals(1800_00L, dueSoonInfo.dueSoonAmountCents)

        // Due in 6 days (2026-03-16) -> RENTED
        val laterBill = bill(id = 3L, dueDate = "2026-03-16", totalAmountCents = 1800_00L)
        val laterInfo = resolver.resolveRoom(room(), "A栋", activeLease, listOf(laterBill), today)
        assertEquals(RoomStatus.RENTED, laterInfo.primaryStatus)
        assertFalse(laterInfo.isDueSoon)
    }

    @Test
    fun resolveRoom_expiringSoonAndPastEndDateWhileActive_withoutMaskingBadges() {
        val today = LocalDate.of(2026, 3, 10)
        // Exactly 30 days remaining (2026-04-09)
        val expiringLease = lease(endDate = "2026-04-09", monthlyRentDay = 25)
        val paidBill = bill(dueDate = "2026-03-25", status = BillStatus.PAID, paidAmountCents = 2000_00L)
        val expiringInfo = resolver.resolveRoom(room(), "A栋", expiringLease, listOf(paidBill), today)
        assertEquals(RoomStatus.EXPIRING_SOON, expiringInfo.primaryStatus)
        assertTrue(expiringInfo.isExpiringSoon)
        assertEquals(30L, expiringInfo.daysUntilLeaseEnd)

        // Past endDate while active (-4 days), AND also has overdue + due-soon bills
        val holdoverLease = lease(endDate = "2026-03-06", monthlyRentDay = 12)
        val overdueBill = bill(id = 1L, dueDate = "2026-03-01", totalAmountCents = 2000_00L)
        val dueSoonBill = bill(id = 2L, dueDate = "2026-03-12", totalAmountCents = 1000_00L)
        val combinedInfo = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = holdoverLease,
            leaseBills = listOf(overdueBill, dueSoonBill),
            today = today
        )
        assertEquals(RoomStatus.PENDING_RENT, combinedInfo.primaryStatus)
        assertTrue(combinedInfo.isOverdue)
        assertTrue(combinedInfo.isDueSoon)
        assertTrue(combinedInfo.isExpiringSoon)
        assertEquals(-4L, combinedInfo.daysUntilLeaseEnd)

        // Verify buildAlerts surfaces all alerts without masking
        val building = BuildingEntity(id = 1L, name = "A栋", createdAt = 1L, updatedAt = 1L)
        val alerts = resolver.buildAlerts(
            buildings = listOf(building),
            rooms = listOf(room()),
            activeLeases = listOf(holdoverLease),
            bills = listOf(overdueBill, dueSoonBill),
            today = today,
            currentMonth = YearMonth.of(2026, 3)
        )
        assertTrue(alerts.any { it.type == AlertType.OVERDUE_RENT })
        assertTrue(alerts.any { it.type == AlertType.DUE_SOON_RENT })
        assertTrue(alerts.any { it.type == AlertType.LEASE_EXPIRING_SOON })
        assertEquals(AlertType.OVERDUE_RENT, alerts.first().type)
    }

    @Test
    fun resolveRoom_unbilledRentDueSoonWithLeapYearAnd31stClamping() {
        val activeLease = lease(
            startDate = "2024-01-01",
            endDate = "2026-12-31",
            monthlyRentDay = 31
        )

        // Leap year Feb 2024: 31st clamps to 2024-02-29; 5 days prior is 2024-02-24
        val beforeWindowLeap = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = activeLease,
            leaseBills = emptyList(),
            today = LocalDate.of(2024, 2, 23),
            currentMonth = YearMonth.of(2024, 2)
        )
        assertFalse(beforeWindowLeap.hasUnbilledRentDueSoon)

        val insideWindowLeap = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = activeLease,
            leaseBills = emptyList(),
            today = LocalDate.of(2024, 2, 24),
            currentMonth = YearMonth.of(2024, 2)
        )
        assertTrue(insideWindowLeap.hasUnbilledRentDueSoon)

        // Non-leap Feb 2025: 31st clamps to 2025-02-28; 5 days prior is 2025-02-23
        val insideWindowNonLeap = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = activeLease,
            leaseBills = emptyList(),
            today = LocalDate.of(2025, 2, 23),
            currentMonth = YearMonth.of(2025, 2)
        )
        assertTrue(insideWindowNonLeap.hasUnbilledRentDueSoon)

        // Once Feb 2025 bill exists, unbilled reminder clears
        val billed = resolver.resolveRoom(
            room = room(),
            buildingName = "A栋",
            activeLease = activeLease,
            leaseBills = listOf(bill(billingMonth = "2025-02", dueDate = "2025-02-28")),
            today = LocalDate.of(2025, 2, 23),
            currentMonth = YearMonth.of(2025, 2)
        )
        assertFalse(billed.hasUnbilledRentDueSoon)
    }
}
