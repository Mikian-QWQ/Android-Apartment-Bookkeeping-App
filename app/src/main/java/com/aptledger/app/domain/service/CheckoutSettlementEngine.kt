package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.CheckoutDeductionNotesPayload
import com.aptledger.app.domain.model.CheckoutSettlementPreview
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.YearMonth

class CheckoutSettlementEngine(
    private val meterBillingEngine: MeterBillingEngine
) {
    private val json = Json {
        encodeDefaults = true
    }

    data class BillOffsetAllocation(
        val bill: BillEntity,
        val offsetCents: Long
    )

    fun calculatePreview(
        lease: LeaseEntity,
        room: RoomEntity,
        unpaidOrPartialBills: List<BillEntity>,
        prevWaterHundredths: Long,
        prevElectricityHundredths: Long,
        checkoutDate: String,
        checkoutWaterHundredths: Long,
        checkoutElectricityHundredths: Long,
        isWaterMeterReset: Boolean = false,
        isElectricityMeterReset: Boolean = false,
        deductions: List<DeductionItem> = emptyList(),
        remarks: String = ""
    ): AppResult<CheckoutSettlementPreview> {
        if (lease.status != LeaseStatus.ACTIVE) {
            return AppResult.Error("该租约已退房，不能重复结算")
        }

        val dateValidation = InputValidator.validateDateOrder(
            startDateStr = lease.startDate,
            endDateStr = checkoutDate,
            startLabel = "起租日期",
            endLabel = "退房日期"
        )
        if (!dateValidation.isValid) {
            return AppResult.Error(dateValidation.errorMessageOrNull ?: "退房日期无效")
        }

        val checkoutLocalDate = DateUtils.parseLocalDateOrNull(checkoutDate)
            ?: return AppResult.Error("退房日期格式无效")
        val checkoutMonthStr = YearMonth.from(checkoutLocalDate).toString()
        val postCheckoutBills = unpaidOrPartialBills
            .filter { it.leaseId == lease.id && it.billingMonth > checkoutMonthStr }
        if (postCheckoutBills.isNotEmpty()) {
            val conflictMonths = postCheckoutBills.map { it.billingMonth }.distinct().sorted()
            return AppResult.Error(
                "存在晚于退房月份（$checkoutMonthStr）的账单记录（${conflictMonths.joinToString("、")}），请先调整退房日期"
            )
        }

        val waterValidation = InputValidator.validateMeterReadingPair(
            prevHundredths = prevWaterHundredths,
            currHundredths = checkoutWaterHundredths,
            isReset = isWaterMeterReset,
            meterLabel = "水表"
        )
        if (!waterValidation.isValid) {
            return AppResult.Error(waterValidation.errorMessageOrNull ?: "退房水表读数无效")
        }

        val electricityValidation = InputValidator.validateMeterReadingPair(
            prevHundredths = prevElectricityHundredths,
            currHundredths = checkoutElectricityHundredths,
            isReset = isElectricityMeterReset,
            meterLabel = "电表"
        )
        if (!electricityValidation.isValid) {
            return AppResult.Error(electricityValidation.errorMessageOrNull ?: "退房电表读数无效")
        }

        val normalizedDeductions = mutableListOf<DeductionItem>()
        for (item in deductions) {
            val titleValidation = InputValidator.validateRequiredName(item.title, "扣费项目名称")
            if (!titleValidation.isValid) {
                return AppResult.Error(titleValidation.errorMessageOrNull ?: "扣费项目名称无效")
            }
            if (item.amountCents < 0L || item.amountCents > MoneyUtils.MAX_MONEY_CENTS) {
                return AppResult.Error("扣费项目“${item.title.trim()}”金额无效")
            }
            normalizedDeductions += DeductionItem(
                title = item.title.trim(),
                amountCents = item.amountCents
            )
        }

        val remarksValidation = InputValidator.validateOptionalText(remarks, "退房备注")
        if (!remarksValidation.isValid) {
            return AppResult.Error(remarksValidation.errorMessageOrNull ?: "退房备注无效")
        }

        val waterUsage = if (isWaterMeterReset) {
            checkoutWaterHundredths
        } else {
            checkoutWaterHundredths - prevWaterHundredths
        }
        val electricityUsage = if (isElectricityMeterReset) {
            checkoutElectricityHundredths
        } else {
            checkoutElectricityHundredths - prevElectricityHundredths
        }

        val finalWaterFeeCents = meterBillingEngine.computeUtilityFeeCents(
            usageHundredths = waterUsage,
            unitPriceCents = room.waterUnitPriceCents
        )
        val finalElectricityFeeCents = meterBillingEngine.computeUtilityFeeCents(
            usageHundredths = electricityUsage,
            unitPriceCents = room.electricityUnitPriceCents
        )

        val unpaidBillsCents = unpaidOrPartialBills
            .filter { it.leaseId == lease.id && it.status != BillStatus.PAID }
            .sumOf { (it.totalAmountCents - it.paidAmountCents).coerceAtLeast(0L) }

        val totalDeductionsCents = normalizedDeductions.sumOf { it.amountCents }
        val totalSettlementChargesCents =
            unpaidBillsCents + finalWaterFeeCents + finalElectricityFeeCents + totalDeductionsCents
        val depositRemainingForBillsCents = maxOf(
            0L,
            lease.depositCents - finalWaterFeeCents - finalElectricityFeeCents - totalDeductionsCents
        )
        val depositRefundCents = lease.depositCents - totalSettlementChargesCents

        return AppResult.Success(
            CheckoutSettlementPreview(
                leaseId = lease.id,
                roomId = room.id,
                checkoutDate = checkoutDate.trim(),
                prevWaterHundredths = prevWaterHundredths,
                checkoutWaterHundredths = checkoutWaterHundredths,
                waterUsageHundredths = waterUsage,
                waterUnitPriceCents = room.waterUnitPriceCents,
                finalWaterFeeCents = finalWaterFeeCents,
                prevElectricityHundredths = prevElectricityHundredths,
                checkoutElectricityHundredths = checkoutElectricityHundredths,
                electricityUsageHundredths = electricityUsage,
                electricityUnitPriceCents = room.electricityUnitPriceCents,
                finalElectricityFeeCents = finalElectricityFeeCents,
                unpaidBillsCents = unpaidBillsCents,
                deductions = normalizedDeductions,
                totalDeductionsCents = totalDeductionsCents,
                totalSettlementChargesCents = totalSettlementChargesCents,
                depositCents = lease.depositCents,
                depositRemainingForBillsCents = depositRemainingForBillsCents,
                depositRefundCents = depositRefundCents,
                remarks = remarks.trim()
            )
        )
    }

    fun computeBillOffsets(
        unpaidOrPartialBills: List<BillEntity>,
        depositRemainingForBillsCents: Long,
        maxBillingMonth: String? = null
    ): List<BillOffsetAllocation> {
        if (depositRemainingForBillsCents <= 0L) return emptyList()

        val sortedBills = unpaidOrPartialBills
            .filter { it.status != BillStatus.PAID && (maxBillingMonth == null || it.billingMonth <= maxBillingMonth) }
            .sortedWith(compareBy<BillEntity> { it.billingMonth }.thenBy { it.id })

        var remainingBudget = depositRemainingForBillsCents
        val allocations = mutableListOf<BillOffsetAllocation>()

        for (bill in sortedBills) {
            if (remainingBudget <= 0L) break
            val billUnpaid = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
            if (billUnpaid <= 0L) continue
            val offset = minOf(billUnpaid, remainingBudget)
            allocations += BillOffsetAllocation(bill = bill, offsetCents = offset)
            remainingBudget -= offset
        }

        return allocations
    }

    fun encodeDeductionNotes(deductions: List<DeductionItem>, remarks: String): String {
        val payload = CheckoutDeductionNotesPayload(
            items = deductions,
            remarks = remarks.trim()
        )
        return json.encodeToString(payload)
    }

    fun decodeDeductionNotes(raw: String?): CheckoutDeductionNotesPayload? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString<CheckoutDeductionNotesPayload>(raw)
        } catch (_: Exception) {
            null
        }
    }
}
