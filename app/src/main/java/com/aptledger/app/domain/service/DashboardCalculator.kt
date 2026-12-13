package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.DashboardSnapshot
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class DashboardCalculator(
    private val roomStatusResolver: RoomStatusResolver
) {
    fun calculate(
        currentMonth: YearMonth,
        today: LocalDate,
        zoneId: ZoneId,
        buildings: List<BuildingEntity>,
        rooms: List<RoomEntity>,
        activeLeases: List<LeaseEntity>,
        bills: List<BillEntity>,
        payments: List<PaymentRecordEntity>,
        expenses: List<ExpenseRecordEntity>
    ): DashboardSnapshot {
        val monthStr = currentMonth.toString()
        val monthBills = bills.filter { it.billingMonth == monthStr }

        val monthReceivableCents = monthBills.sumOf { it.totalAmountCents }
        val monthCollectedCents = payments
            .filter { DateUtils.yearMonthFromEpochMillis(it.paidAt, zoneId) == currentMonth }
            .sumOf { it.amountCents }
        val monthUnpaidCents = monthBills
            .filter { it.status != BillStatus.PAID }
            .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }
        val totalArrearsCents = bills
            .filter { it.status != BillStatus.PAID }
            .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }
        val monthExpenseCents = expenses
            .filter { it.expenseDate.startsWith("$monthStr-") || it.expenseDate == monthStr }
            .sumOf { it.amountCents }
        val monthNetProfitCents = monthCollectedCents - monthExpenseCents

        val activeRooms = rooms.filter { !it.isArchived }
        val roomStatuses = roomStatusResolver.resolveAllRooms(
            buildings = buildings,
            rooms = activeRooms,
            activeLeases = activeLeases,
            bills = bills,
            today = today,
            currentMonth = currentMonth
        )
        val totalRooms = activeRooms.size
        val vacantRooms = roomStatuses.count { it.primaryStatus == RoomStatus.VACANT }
        val rentedRooms = totalRooms - vacantRooms
        val vacancyRatePercent = if (totalRooms == 0) {
            0.0
        } else {
            (vacantRooms * 100.0) / totalRooms
        }

        val alerts = roomStatusResolver.buildAlerts(
            buildings = buildings,
            rooms = activeRooms,
            activeLeases = activeLeases,
            bills = bills,
            today = today,
            currentMonth = currentMonth
        )

        return DashboardSnapshot(
            billingMonth = monthStr,
            monthReceivableCents = monthReceivableCents,
            monthCollectedCents = monthCollectedCents,
            monthUnpaidCents = monthUnpaidCents,
            totalArrearsCents = totalArrearsCents,
            monthExpenseCents = monthExpenseCents,
            monthNetProfitCents = monthNetProfitCents,
            totalRooms = totalRooms,
            vacantRooms = vacantRooms,
            rentedRooms = rentedRooms,
            vacancyRatePercent = vacancyRatePercent,
            alerts = alerts
        )
    }
}
