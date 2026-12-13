package com.aptledger.app.backup

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import kotlinx.serialization.Serializable

class BackupIntegrityException(message: String) : Exception(message)

@Serializable
data class BackupEnvelope(
    val formatVersion: Int,
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val sha256: String,
    val payload: BackupPayload
)

@Serializable
data class BackupPayload(
    val buildings: List<BuildingDto> = emptyList(),
    val rooms: List<RoomDto> = emptyList(),
    val leases: List<LeaseDto> = emptyList(),
    val meterReadings: List<MeterReadingDto> = emptyList(),
    val bills: List<BillDto> = emptyList(),
    val paymentRecords: List<PaymentRecordDto> = emptyList(),
    val expenseRecords: List<ExpenseRecordDto> = emptyList()
)

@Serializable
data class BuildingDto(
    val id: Long,
    val name: String,
    val address: String = "",
    val totalFloors: Int = 1,
    val notes: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class RoomDto(
    val id: Long,
    val buildingId: Long,
    val roomNumber: String,
    val floor: Int = 1,
    val standardMonthlyRentCents: Long,
    val defaultDepositCents: Long,
    val waterUnitPriceCents: Long,
    val electricityUnitPriceCents: Long,
    val internetFeeCents: Long = 0L,
    val trashFeeCents: Long = 0L,
    val propertyFeeCents: Long = 0L,
    val sharedFeeCents: Long = 0L,
    val otherFixedFeeCents: Long = 0L,
    val notes: String = "",
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class LeaseDto(
    val id: Long,
    val roomId: Long,
    val tenantName: String,
    val tenantPhone: String,
    val tenantIdCard: String = "",
    val startDate: String,
    val endDate: String,
    val paymentCycleMonths: Int = 1,
    val monthlyRentDay: Int = 1,
    val initialWaterHundredths: Long = 0L,
    val initialElectricityHundredths: Long = 0L,
    val monthlyRentCents: Long,
    val depositCents: Long,
    val status: String = LeaseStatus.ACTIVE.name,
    val checkoutDate: String? = null,
    val checkoutWaterHundredths: Long? = null,
    val checkoutElectricityHundredths: Long? = null,
    val checkoutWaterFeeCents: Long? = null,
    val checkoutElectricityFeeCents: Long? = null,
    val checkoutUnpaidBillsCents: Long? = null,
    val checkoutDeductionCents: Long? = null,
    val checkoutDeductionNotes: String? = null,
    val depositRefundCents: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class MeterReadingDto(
    val id: Long,
    val roomId: Long,
    val leaseId: Long,
    val billingMonth: String,
    val prevWaterHundredths: Long,
    val currWaterHundredths: Long,
    val waterUsageHundredths: Long,
    val waterUnitPriceCents: Long,
    val waterFeeCents: Long,
    val prevElectricityHundredths: Long,
    val currElectricityHundredths: Long,
    val electricityUsageHundredths: Long,
    val electricityUnitPriceCents: Long,
    val electricityFeeCents: Long,
    val isWaterMeterReset: Boolean = false,
    val isElectricityMeterReset: Boolean = false,
    val recordedAt: Long
)

@Serializable
data class BillDto(
    val id: Long,
    val leaseId: Long,
    val roomId: Long,
    val buildingId: Long,
    val billingMonth: String,
    val dueDate: String,
    val rentCents: Long,
    val waterCents: Long,
    val electricityCents: Long,
    val fixedMiscCents: Long,
    val fixedMiscBreakdownJson: String,
    val otherAdjustmentCents: Long = 0L,
    val totalAmountCents: Long,
    val paidAmountCents: Long = 0L,
    val status: String = BillStatus.UNPAID.name,
    val notes: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class PaymentRecordDto(
    val id: Long,
    val billId: Long,
    val leaseId: Long,
    val amountCents: Long,
    val channel: String,
    val paidAt: Long,
    val notes: String = ""
)

@Serializable
data class ExpenseRecordDto(
    val id: Long,
    val buildingId: Long? = null,
    val roomId: Long? = null,
    val category: String,
    val amountCents: Long,
    val expenseDate: String,
    val description: String = "",
    val createdAt: Long
)

data class BackupSummary(
    val formatVersion: Int,
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val buildingCount: Int,
    val roomCount: Int,
    val leaseCount: Int,
    val meterReadingCount: Int,
    val billCount: Int,
    val paymentRecordCount: Int,
    val expenseRecordCount: Int,
    val legacyCrossBuildingBillCount: Int = 0,
    val legacyCrossBuildingExpenseCount: Int = 0
)

fun BuildingEntity.toDto(): BuildingDto = BuildingDto(
    id = id,
    name = name,
    address = address,
    totalFloors = totalFloors,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BuildingDto.toEntity(): BuildingEntity = BuildingEntity(
    id = id,
    name = name,
    address = address,
    totalFloors = totalFloors,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun RoomEntity.toDto(): RoomDto = RoomDto(
    id = id,
    buildingId = buildingId,
    roomNumber = roomNumber,
    floor = floor,
    standardMonthlyRentCents = standardMonthlyRentCents,
    defaultDepositCents = defaultDepositCents,
    waterUnitPriceCents = waterUnitPriceCents,
    electricityUnitPriceCents = electricityUnitPriceCents,
    internetFeeCents = internetFeeCents,
    trashFeeCents = trashFeeCents,
    propertyFeeCents = propertyFeeCents,
    sharedFeeCents = sharedFeeCents,
    otherFixedFeeCents = otherFixedFeeCents,
    notes = notes,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun RoomDto.toEntity(): RoomEntity = RoomEntity(
    id = id,
    buildingId = buildingId,
    roomNumber = roomNumber,
    floor = floor,
    standardMonthlyRentCents = standardMonthlyRentCents,
    defaultDepositCents = defaultDepositCents,
    waterUnitPriceCents = waterUnitPriceCents,
    electricityUnitPriceCents = electricityUnitPriceCents,
    internetFeeCents = internetFeeCents,
    trashFeeCents = trashFeeCents,
    propertyFeeCents = propertyFeeCents,
    sharedFeeCents = sharedFeeCents,
    otherFixedFeeCents = otherFixedFeeCents,
    notes = notes,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun LeaseEntity.toDto(): LeaseDto = LeaseDto(
    id = id,
    roomId = roomId,
    tenantName = tenantName,
    tenantPhone = tenantPhone,
    tenantIdCard = tenantIdCard,
    startDate = startDate,
    endDate = endDate,
    paymentCycleMonths = paymentCycleMonths,
    monthlyRentDay = monthlyRentDay,
    initialWaterHundredths = initialWaterHundredths,
    initialElectricityHundredths = initialElectricityHundredths,
    monthlyRentCents = monthlyRentCents,
    depositCents = depositCents,
    status = status.name,
    checkoutDate = checkoutDate,
    checkoutWaterHundredths = checkoutWaterHundredths,
    checkoutElectricityHundredths = checkoutElectricityHundredths,
    checkoutWaterFeeCents = checkoutWaterFeeCents,
    checkoutElectricityFeeCents = checkoutElectricityFeeCents,
    checkoutUnpaidBillsCents = checkoutUnpaidBillsCents,
    checkoutDeductionCents = checkoutDeductionCents,
    checkoutDeductionNotes = checkoutDeductionNotes,
    depositRefundCents = depositRefundCents,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun LeaseDto.toEntity(): LeaseEntity = LeaseEntity(
    id = id,
    roomId = roomId,
    tenantName = tenantName,
    tenantPhone = tenantPhone,
    tenantIdCard = tenantIdCard,
    startDate = startDate,
    endDate = endDate,
    paymentCycleMonths = paymentCycleMonths,
    monthlyRentDay = monthlyRentDay,
    initialWaterHundredths = initialWaterHundredths,
    initialElectricityHundredths = initialElectricityHundredths,
    monthlyRentCents = monthlyRentCents,
    depositCents = depositCents,
    status = LeaseStatus.valueOf(status),
    checkoutDate = checkoutDate,
    checkoutWaterHundredths = checkoutWaterHundredths,
    checkoutElectricityHundredths = checkoutElectricityHundredths,
    checkoutWaterFeeCents = checkoutWaterFeeCents,
    checkoutElectricityFeeCents = checkoutElectricityFeeCents,
    checkoutUnpaidBillsCents = checkoutUnpaidBillsCents,
    checkoutDeductionCents = checkoutDeductionCents,
    checkoutDeductionNotes = checkoutDeductionNotes,
    depositRefundCents = depositRefundCents,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MeterReadingEntity.toDto(): MeterReadingDto = MeterReadingDto(
    id = id,
    roomId = roomId,
    leaseId = leaseId,
    billingMonth = billingMonth,
    prevWaterHundredths = prevWaterHundredths,
    currWaterHundredths = currWaterHundredths,
    waterUsageHundredths = waterUsageHundredths,
    waterUnitPriceCents = waterUnitPriceCents,
    waterFeeCents = waterFeeCents,
    prevElectricityHundredths = prevElectricityHundredths,
    currElectricityHundredths = currElectricityHundredths,
    electricityUsageHundredths = electricityUsageHundredths,
    electricityUnitPriceCents = electricityUnitPriceCents,
    electricityFeeCents = electricityFeeCents,
    isWaterMeterReset = isWaterMeterReset,
    isElectricityMeterReset = isElectricityMeterReset,
    recordedAt = recordedAt
)

fun MeterReadingDto.toEntity(): MeterReadingEntity = MeterReadingEntity(
    id = id,
    roomId = roomId,
    leaseId = leaseId,
    billingMonth = billingMonth,
    prevWaterHundredths = prevWaterHundredths,
    currWaterHundredths = currWaterHundredths,
    waterUsageHundredths = waterUsageHundredths,
    waterUnitPriceCents = waterUnitPriceCents,
    waterFeeCents = waterFeeCents,
    prevElectricityHundredths = prevElectricityHundredths,
    currElectricityHundredths = currElectricityHundredths,
    electricityUsageHundredths = electricityUsageHundredths,
    electricityUnitPriceCents = electricityUnitPriceCents,
    electricityFeeCents = electricityFeeCents,
    isWaterMeterReset = isWaterMeterReset,
    isElectricityMeterReset = isElectricityMeterReset,
    recordedAt = recordedAt
)

fun BillEntity.toDto(): BillDto = BillDto(
    id = id,
    leaseId = leaseId,
    roomId = roomId,
    buildingId = buildingId,
    billingMonth = billingMonth,
    dueDate = dueDate,
    rentCents = rentCents,
    waterCents = waterCents,
    electricityCents = electricityCents,
    fixedMiscCents = fixedMiscCents,
    fixedMiscBreakdownJson = fixedMiscBreakdownJson,
    otherAdjustmentCents = otherAdjustmentCents,
    totalAmountCents = totalAmountCents,
    paidAmountCents = paidAmountCents,
    status = status.name,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BillDto.toEntity(): BillEntity = BillEntity(
    id = id,
    leaseId = leaseId,
    roomId = roomId,
    buildingId = buildingId,
    billingMonth = billingMonth,
    dueDate = dueDate,
    rentCents = rentCents,
    waterCents = waterCents,
    electricityCents = electricityCents,
    fixedMiscCents = fixedMiscCents,
    fixedMiscBreakdownJson = fixedMiscBreakdownJson,
    otherAdjustmentCents = otherAdjustmentCents,
    totalAmountCents = totalAmountCents,
    paidAmountCents = paidAmountCents,
    status = BillStatus.valueOf(status),
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PaymentRecordEntity.toDto(): PaymentRecordDto = PaymentRecordDto(
    id = id,
    billId = billId,
    leaseId = leaseId,
    amountCents = amountCents,
    channel = channel.name,
    paidAt = paidAt,
    notes = notes
)

fun PaymentRecordDto.toEntity(): PaymentRecordEntity = PaymentRecordEntity(
    id = id,
    billId = billId,
    leaseId = leaseId,
    amountCents = amountCents,
    channel = PaymentChannel.valueOf(channel),
    paidAt = paidAt,
    notes = notes
)

fun ExpenseRecordEntity.toDto(): ExpenseRecordDto = ExpenseRecordDto(
    id = id,
    buildingId = buildingId,
    roomId = roomId,
    category = category.name,
    amountCents = amountCents,
    expenseDate = expenseDate,
    description = description,
    createdAt = createdAt
)

fun ExpenseRecordDto.toEntity(): ExpenseRecordEntity = ExpenseRecordEntity(
    id = id,
    buildingId = buildingId,
    roomId = roomId,
    category = ExpenseCategory.valueOf(category),
    amountCents = amountCents,
    expenseDate = expenseDate,
    description = description,
    createdAt = createdAt
)
