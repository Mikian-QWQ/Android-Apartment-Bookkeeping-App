package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.BuildingReportRow
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.MonthlyReportRow
import com.aptledger.app.domain.model.ReportSnapshot
import com.aptledger.app.domain.model.YearlyReportRow
import com.aptledger.app.domain.util.DateUtils
import java.time.YearMonth
import java.time.ZoneId

class ReportAggregator {

    fun aggregate(
        year: Int,
        selectedMonth: String? = null,
        zoneId: ZoneId,
        buildings: List<BuildingEntity>,
        rooms: List<RoomEntity>,
        bills: List<BillEntity>,
        payments: List<PaymentRecordEntity>,
        expenses: List<ExpenseRecordEntity>
    ): ReportSnapshot {
        val normalizedSelectedMonth = selectedMonth?.trim()?.takeIf { it.isNotEmpty() }
        val billsById = bills.associateBy { it.id }
        val roomsById = rooms.associateBy { it.id }

        val paymentsWithMonth = payments.map { payment ->
            payment to DateUtils.yearMonthFromEpochMillis(payment.paidAt, zoneId)
        }

        val monthlyRows = (1..12).map { monthNumber ->
            val ym = YearMonth.of(year, monthNumber)
            val monthStr = ym.toString()

            val monthBills = bills.filter { it.billingMonth == monthStr }
            val receivableCents = monthBills.sumOf { it.totalAmountCents }
            val unpaidCents = monthBills
                .filter { it.status != BillStatus.PAID }
                .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }
            val collectedCents = paymentsWithMonth
                .filter { (_, paidMonth) -> paidMonth == ym }
                .sumOf { (payment, _) -> payment.amountCents }
            val expenseCents = expenses
                .filter { it.expenseDate.startsWith("$monthStr-") || it.expenseDate == monthStr }
                .sumOf { it.amountCents }
            val netProfitCents = collectedCents - expenseCents

            MonthlyReportRow(
                billingMonth = monthStr,
                monthNumber = monthNumber,
                receivableCents = receivableCents,
                collectedCents = collectedCents,
                unpaidCents = unpaidCents,
                expenseCents = expenseCents,
                netProfitCents = netProfitCents
            )
        }

        val years = buildSet {
            add(year)
            bills.forEach { bill ->
                DateUtils.parseYearMonthOrNull(bill.billingMonth)?.year?.let { add(it) }
            }
            paymentsWithMonth.forEach { (_, paidMonth) ->
                add(paidMonth.year)
            }
            expenses.forEach { expense ->
                DateUtils.parseLocalDateOrNull(expense.expenseDate)?.year?.let { add(it) }
            }
        }.sorted()

        val yearlyRows = years.map { y ->
            val yearPrefix = "$y-"
            val yearBills = bills.filter { it.billingMonth.startsWith(yearPrefix) }
            val receivableCents = yearBills.sumOf { it.totalAmountCents }
            val unpaidCents = yearBills
                .filter { it.status != BillStatus.PAID }
                .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }
            val collectedCents = paymentsWithMonth
                .filter { (_, paidMonth) -> paidMonth.year == y }
                .sumOf { (payment, _) -> payment.amountCents }
            val expenseCents = expenses
                .filter { it.expenseDate.startsWith(yearPrefix) }
                .sumOf { it.amountCents }

            YearlyReportRow(
                year = y,
                receivableCents = receivableCents,
                collectedCents = collectedCents,
                unpaidCents = unpaidCents,
                expenseCents = expenseCents,
                netProfitCents = collectedCents - expenseCents
            )
        }

        val selectedYearMonth = normalizedSelectedMonth?.let { DateUtils.parseYearMonthOrNull(it) }
        val periodPrefix = if (normalizedSelectedMonth != null) "$normalizedSelectedMonth-" else "$year-"

        val periodBills = if (normalizedSelectedMonth != null) {
            bills.filter { it.billingMonth == normalizedSelectedMonth }
        } else {
            bills.filter { it.billingMonth.startsWith("$year-") }
        }

        val periodPayments = if (selectedYearMonth != null) {
            paymentsWithMonth
                .filter { (_, paidMonth) -> paidMonth == selectedYearMonth }
                .map { (payment, _) -> payment }
        } else if (normalizedSelectedMonth != null) {
            emptyList()
        } else {
            paymentsWithMonth
                .filter { (_, paidMonth) -> paidMonth.year == year }
                .map { (payment, _) -> payment }
        }

        val periodExpenses = expenses.filter {
            it.expenseDate.startsWith(periodPrefix) ||
                (normalizedSelectedMonth != null && it.expenseDate == normalizedSelectedMonth)
        }

        val totalReceivableCents = periodBills.sumOf { it.totalAmountCents }
        val totalUnpaidCents = periodBills
            .filter { it.status != BillStatus.PAID }
            .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }
        val totalCollectedCents = periodPayments.sumOf { it.amountCents }
        val totalExpenseCents = periodExpenses.sumOf { it.amountCents }
        val totalNetProfitCents = totalCollectedCents - totalExpenseCents

        val expenseSums = periodExpenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
        val expenseByCategory = ExpenseCategory.entries.associateWith { category ->
            expenseSums[category] ?: 0L
        }

        val buildingRows = buildings
            .sortedWith(compareBy<BuildingEntity> { it.name }.thenBy { it.id })
            .map { building ->
                val bBills = periodBills.filter { it.buildingId == building.id }
                val bReceivable = bBills.sumOf { it.totalAmountCents }
                val bUnpaid = bBills
                    .filter { it.status != BillStatus.PAID }
                    .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }
                val bCollected = periodPayments
                    .filter { payment -> billsById[payment.billId]?.buildingId == building.id }
                    .sumOf { it.amountCents }
                val bExpense = periodExpenses
                    .filter { expense ->
                        val resolvedBuildingId = expense.buildingId
                            ?: expense.roomId?.let { roomsById[it]?.buildingId }
                        resolvedBuildingId == building.id
                    }
                    .sumOf { it.amountCents }

                BuildingReportRow(
                    buildingId = building.id,
                    buildingName = building.name,
                    receivableCents = bReceivable,
                    collectedCents = bCollected,
                    unpaidCents = bUnpaid,
                    expenseCents = bExpense,
                    netProfitCents = bCollected - bExpense
                )
            }

        return ReportSnapshot(
            year = year,
            selectedMonth = normalizedSelectedMonth,
            totalReceivableCents = totalReceivableCents,
            totalCollectedCents = totalCollectedCents,
            totalUnpaidCents = totalUnpaidCents,
            totalExpenseCents = totalExpenseCents,
            totalNetProfitCents = totalNetProfitCents,
            monthlyRows = monthlyRows,
            yearlyRows = yearlyRows,
            expenseByCategory = expenseByCategory,
            buildingRows = buildingRows
        )
    }
}
