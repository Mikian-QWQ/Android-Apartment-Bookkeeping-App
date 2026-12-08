package com.aptledger.app.domain.model

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import kotlinx.serialization.Serializable

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Error(val message: String) : ValidationResult

    val isValid: Boolean
        get() = this is Valid

    val errorMessageOrNull: String?
        get() = (this as? Error)?.message
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String) : AppResult<Nothing>
}

@Serializable
data class DeductionItem(
    val title: String,
    val amountCents: Long
)

@Serializable
data class CheckoutDeductionNotesPayload(
    val items: List<DeductionItem> = emptyList(),
    val remarks: String = ""
)

@Serializable
data class FixedMiscBreakdown(
    val internet: Long = 0L,
    val trash: Long = 0L,
    val property: Long = 0L,
    val shared: Long = 0L,
    val other: Long = 0L
) {
    val totalCents: Long
        get() = internet + trash + property + shared + other
}

data class RoomStatusInfo(
    val room: RoomEntity,
    val buildingName: String,
    val activeLease: LeaseEntity?,
    val primaryStatus: RoomStatus,
    val isOverdue: Boolean,
    val isDueSoon: Boolean,
    val isExpiringSoon: Boolean,
    val overdueDays: Long,
    val overdueAmountCents: Long,
    val dueSoonAmountCents: Long,
    val unpaidAmountCents: Long,
    val daysUntilLeaseEnd: Long?,
    val hasUnbilledRentDueSoon: Boolean
)

enum class AlertType {
    OVERDUE_RENT,
    DUE_SOON_RENT,
    UNBILLED_MONTH_RENT,
    LEASE_EXPIRING_SOON
}

data class DashboardAlert(
    val type: AlertType,
    val roomId: Long,
    val buildingId: Long,
    val buildingName: String,
    val roomNumber: String,
    val leaseId: Long,
    val tenantName: String,
    val billId: Long? = null,
    val amountCents: Long = 0L,
    val daysValue: Long = 0L,
    val dueDate: String? = null,
    val endDate: String? = null
)

data class DashboardSnapshot(
    val billingMonth: String,
    val monthReceivableCents: Long,
    val monthCollectedCents: Long,
    val monthUnpaidCents: Long,
    val totalArrearsCents: Long,
    val monthExpenseCents: Long,
    val monthNetProfitCents: Long,
    val totalRooms: Int,
    val vacantRooms: Int,
    val rentedRooms: Int,
    val vacancyRatePercent: Double,
    val alerts: List<DashboardAlert>
)

data class BillGenerationResult(
    val billingMonth: String,
    val createdCount: Int,
    val updatedUnpaidCount: Int,
    val skippedExistingCount: Int,
    val missingMeterLeaseIds: List<Long>
)

data class BatchMeterEntryInput(
    val leaseId: Long,
    val roomId: Long,
    val currWaterHundredths: Long,
    val currElectricityHundredths: Long,
    val isWaterMeterReset: Boolean = false,
    val isElectricityMeterReset: Boolean = false
)

data class BatchMeterRowState(
    val leaseId: Long,
    val roomId: Long,
    val buildingId: Long,
    val buildingName: String,
    val roomNumber: String,
    val tenantName: String,
    val prevWaterHundredths: Long,
    val prevElectricityHundredths: Long,
    val waterUnitPriceCents: Long,
    val electricityUnitPriceCents: Long,
    val existingReadingId: Long?,
    val currWaterHundredths: Long?,
    val currElectricityHundredths: Long?,
    val isWaterMeterReset: Boolean = false,
    val isElectricityMeterReset: Boolean = false
)

data class BillDetailItem(
    val bill: BillEntity,
    val buildingName: String,
    val roomNumber: String,
    val tenantName: String,
    val tenantPhone: String,
    val meterReading: MeterReadingEntity?,
    val payments: List<PaymentRecordEntity>,
    val isOverdue: Boolean,
    val overdueDays: Long
)

data class CheckoutSettlementPreview(
    val leaseId: Long,
    val roomId: Long,
    val checkoutDate: String,
    val prevWaterHundredths: Long,
    val checkoutWaterHundredths: Long,
    val waterUsageHundredths: Long,
    val waterUnitPriceCents: Long,
    val finalWaterFeeCents: Long,
    val prevElectricityHundredths: Long,
    val checkoutElectricityHundredths: Long,
    val electricityUsageHundredths: Long,
    val electricityUnitPriceCents: Long,
    val finalElectricityFeeCents: Long,
    val unpaidBillsCents: Long,
    val deductions: List<DeductionItem>,
    val totalDeductionsCents: Long,
    val totalSettlementChargesCents: Long,
    val depositCents: Long,
    val depositRemainingForBillsCents: Long,
    val depositRefundCents: Long,
    val remarks: String
)

data class MonthlyReportRow(
    val billingMonth: String,
    val monthNumber: Int,
    val receivableCents: Long,
    val collectedCents: Long,
    val unpaidCents: Long,
    val expenseCents: Long,
    val netProfitCents: Long
)

data class YearlyReportRow(
    val year: Int,
    val receivableCents: Long,
    val collectedCents: Long,
    val unpaidCents: Long,
    val expenseCents: Long,
    val netProfitCents: Long
)

data class BuildingReportRow(
    val buildingId: Long,
    val buildingName: String,
    val receivableCents: Long,
    val collectedCents: Long,
    val unpaidCents: Long,
    val expenseCents: Long,
    val netProfitCents: Long
)

data class ReportSnapshot(
    val year: Int,
    val selectedMonth: String?,
    val totalReceivableCents: Long,
    val totalCollectedCents: Long,
    val totalUnpaidCents: Long,
    val totalExpenseCents: Long,
    val totalNetProfitCents: Long,
    val monthlyRows: List<MonthlyReportRow>,
    val yearlyRows: List<YearlyReportRow>,
    val expenseByCategory: Map<ExpenseCategory, Long>,
    val buildingRows: List<BuildingReportRow>
)
