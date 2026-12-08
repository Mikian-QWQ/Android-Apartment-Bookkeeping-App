package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AlertType
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.DashboardAlert
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.model.RoomStatusInfo
import com.aptledger.app.domain.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth

class RoomStatusResolver(
    private val dueSoonWindowDays: Long = DEFAULT_DUE_SOON_WINDOW_DAYS,
    private val expiringWindowDays: Long = DEFAULT_EXPIRING_WINDOW_DAYS
) {
    fun resolveRoom(
        room: RoomEntity,
        buildingName: String,
        activeLease: LeaseEntity?,
        leaseBills: List<BillEntity>,
        today: LocalDate,
        currentMonth: YearMonth = YearMonth.from(today)
    ): RoomStatusInfo {
        if (activeLease == null || activeLease.status != LeaseStatus.ACTIVE) {
            return RoomStatusInfo(
                room = room,
                buildingName = buildingName,
                activeLease = null,
                primaryStatus = RoomStatus.VACANT,
                isOverdue = false,
                isDueSoon = false,
                isExpiringSoon = false,
                overdueDays = 0L,
                overdueAmountCents = 0L,
                dueSoonAmountCents = 0L,
                unpaidAmountCents = 0L,
                daysUntilLeaseEnd = null,
                hasUnbilledRentDueSoon = false
            )
        }

        val dueSoonCutoff = today.plusDays(dueSoonWindowDays)
        var hasOverdueBill = false
        var hasDueSoonBill = false
        var maxOverdueDays = 0L
        var overdueAmountCents = 0L
        var dueSoonAmountCents = 0L
        var unpaidAmountCents = 0L

        for (bill in leaseBills) {
            if (bill.leaseId != activeLease.id || bill.status == BillStatus.PAID) continue
            val remaining = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
            if (remaining <= 0L) continue

            unpaidAmountCents += remaining
            val dueDate = DateUtils.parseLocalDateOrNull(bill.dueDate) ?: continue
            if (dueDate.isBefore(today)) {
                hasOverdueBill = true
                overdueAmountCents += remaining
                val daysOverdue = DateUtils.daysBetween(dueDate, today)
                if (daysOverdue > maxOverdueDays) {
                    maxOverdueDays = daysOverdue
                }
            } else if (!dueDate.isAfter(dueSoonCutoff)) {
                hasDueSoonBill = true
                dueSoonAmountCents += remaining
            }
        }

        val endDate = DateUtils.parseLocalDateOrNull(activeLease.endDate)
        val daysUntilLeaseEnd = endDate?.let { DateUtils.daysBetween(today, it) }
        val isExpiringSoon = endDate != null && !endDate.isAfter(today.plusDays(expiringWindowDays))

        val primaryStatus = when {
            hasOverdueBill || hasDueSoonBill -> RoomStatus.PENDING_RENT
            isExpiringSoon -> RoomStatus.EXPIRING_SOON
            else -> RoomStatus.RENTED
        }

        val hasUnbilledRentDueSoon = computeHasUnbilledRentDueSoon(
            activeLease = activeLease,
            leaseBills = leaseBills,
            today = today,
            currentMonth = currentMonth
        )

        return RoomStatusInfo(
            room = room,
            buildingName = buildingName,
            activeLease = activeLease,
            primaryStatus = primaryStatus,
            isOverdue = hasOverdueBill,
            isDueSoon = hasDueSoonBill,
            isExpiringSoon = isExpiringSoon,
            overdueDays = maxOverdueDays,
            overdueAmountCents = overdueAmountCents,
            dueSoonAmountCents = dueSoonAmountCents,
            unpaidAmountCents = unpaidAmountCents,
            daysUntilLeaseEnd = daysUntilLeaseEnd,
            hasUnbilledRentDueSoon = hasUnbilledRentDueSoon
        )
    }

    fun resolveAllRooms(
        buildings: List<BuildingEntity>,
        rooms: List<RoomEntity>,
        activeLeases: List<LeaseEntity>,
        bills: List<BillEntity>,
        today: LocalDate,
        currentMonth: YearMonth = YearMonth.from(today)
    ): List<RoomStatusInfo> {
        val buildingNamesById = buildings.associate { it.id to it.name }
        val activeLeaseByRoomId = activeLeases
            .filter { it.status == LeaseStatus.ACTIVE }
            .associateBy { it.roomId }
        val billsByLeaseId = bills.groupBy { it.leaseId }

        return rooms.map { room ->
            val buildingName = buildingNamesById[room.buildingId].orEmpty()
            val activeLease = activeLeaseByRoomId[room.id]
            val leaseBills = if (activeLease != null) billsByLeaseId[activeLease.id].orEmpty() else emptyList()
            resolveRoom(
                room = room,
                buildingName = buildingName,
                activeLease = activeLease,
                leaseBills = leaseBills,
                today = today,
                currentMonth = currentMonth
            )
        }
    }

    fun buildAlerts(
        buildings: List<BuildingEntity>,
        rooms: List<RoomEntity>,
        activeLeases: List<LeaseEntity>,
        bills: List<BillEntity>,
        today: LocalDate,
        currentMonth: YearMonth = YearMonth.from(today)
    ): List<DashboardAlert> {
        val buildingNamesById = buildings.associate { it.id to it.name }
        val roomsById = rooms.associateBy { it.id }
        val billsByLeaseId = bills.groupBy { it.leaseId }
        val dueSoonCutoff = today.plusDays(dueSoonWindowDays)
        val expiringCutoff = today.plusDays(expiringWindowDays)
        val currentMonthStr = currentMonth.toString()

        val overdueAlerts = mutableListOf<DashboardAlert>()
        val dueSoonAlerts = mutableListOf<DashboardAlert>()
        val unbilledAlerts = mutableListOf<DashboardAlert>()
        val expiringAlerts = mutableListOf<DashboardAlert>()

        for (lease in activeLeases) {
            if (lease.status != LeaseStatus.ACTIVE) continue
            val room = roomsById[lease.roomId] ?: continue
            val buildingName = buildingNamesById[room.buildingId].orEmpty()
            val leaseBills = billsByLeaseId[lease.id].orEmpty()

            for (bill in leaseBills) {
                if (bill.status == BillStatus.PAID) continue
                val remaining = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
                if (remaining <= 0L) continue
                val dueDate = DateUtils.parseLocalDateOrNull(bill.dueDate) ?: continue

                if (dueDate.isBefore(today)) {
                    overdueAlerts += DashboardAlert(
                        type = AlertType.OVERDUE_RENT,
                        roomId = room.id,
                        buildingId = room.buildingId,
                        buildingName = buildingName,
                        roomNumber = room.roomNumber,
                        leaseId = lease.id,
                        tenantName = lease.tenantName,
                        billId = bill.id,
                        amountCents = remaining,
                        daysValue = DateUtils.daysBetween(dueDate, today),
                        dueDate = bill.dueDate
                    )
                } else if (!dueDate.isAfter(dueSoonCutoff)) {
                    dueSoonAlerts += DashboardAlert(
                        type = AlertType.DUE_SOON_RENT,
                        roomId = room.id,
                        buildingId = room.buildingId,
                        buildingName = buildingName,
                        roomNumber = room.roomNumber,
                        leaseId = lease.id,
                        tenantName = lease.tenantName,
                        billId = bill.id,
                        amountCents = remaining,
                        daysValue = DateUtils.daysBetween(today, dueDate),
                        dueDate = bill.dueDate
                    )
                }
            }

            if (computeHasUnbilledRentDueSoon(lease, leaseBills, today, currentMonth)) {
                val dueDateThisMonth = DateUtils.clampedDueDate(currentMonth, lease.monthlyRentDay)
                unbilledAlerts += DashboardAlert(
                    type = AlertType.UNBILLED_MONTH_RENT,
                    roomId = room.id,
                    buildingId = room.buildingId,
                    buildingName = buildingName,
                    roomNumber = room.roomNumber,
                    leaseId = lease.id,
                    tenantName = lease.tenantName,
                    billId = null,
                    amountCents = lease.monthlyRentCents,
                    daysValue = DateUtils.daysBetween(today, dueDateThisMonth),
                    dueDate = dueDateThisMonth.toString()
                )
            }

            val endDate = DateUtils.parseLocalDateOrNull(lease.endDate)
            if (endDate != null && !endDate.isAfter(expiringCutoff)) {
                expiringAlerts += DashboardAlert(
                    type = AlertType.LEASE_EXPIRING_SOON,
                    roomId = room.id,
                    buildingId = room.buildingId,
                    buildingName = buildingName,
                    roomNumber = room.roomNumber,
                    leaseId = lease.id,
                    tenantName = lease.tenantName,
                    billId = null,
                    amountCents = 0L,
                    daysValue = DateUtils.daysBetween(today, endDate),
                    endDate = lease.endDate
                )
            }
        }

        val sortedOverdue = overdueAlerts.sortedWith(
            compareByDescending<DashboardAlert> { it.daysValue }.thenBy { it.roomNumber }
        )
        val sortedDueSoon = dueSoonAlerts.sortedWith(
            compareBy<DashboardAlert> { it.daysValue }.thenBy { it.roomNumber }
        )
        val sortedUnbilled = unbilledAlerts.sortedWith(
            compareBy<DashboardAlert> { it.daysValue }.thenBy { it.roomNumber }
        )
        val sortedExpiring = expiringAlerts.sortedWith(
            compareBy<DashboardAlert> { it.daysValue }.thenBy { it.roomNumber }
        )

        return sortedOverdue + sortedDueSoon + sortedUnbilled + sortedExpiring
    }

    private fun computeHasUnbilledRentDueSoon(
        activeLease: LeaseEntity,
        leaseBills: List<BillEntity>,
        today: LocalDate,
        currentMonth: YearMonth
    ): Boolean {
        val startDate = DateUtils.parseLocalDateOrNull(activeLease.startDate) ?: return false
        val startMonth = YearMonth.from(startDate)
        if (startMonth.isAfter(currentMonth)) return false

        val currentMonthStr = currentMonth.toString()
        val hasCurrentMonthBill = leaseBills.any {
            it.leaseId == activeLease.id && it.billingMonth == currentMonthStr
        }
        if (hasCurrentMonthBill) return false

        val dueDateThisMonth = DateUtils.clampedDueDate(currentMonth, activeLease.monthlyRentDay)
        return !today.isBefore(dueDateThisMonth.minusDays(dueSoonWindowDays))
    }

    companion object {
        const val DEFAULT_DUE_SOON_WINDOW_DAYS = 5L
        const val DEFAULT_EXPIRING_WINDOW_DAYS = 30L
    }
}
