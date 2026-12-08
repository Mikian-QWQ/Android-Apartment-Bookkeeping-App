package com.aptledger.app.domain.service

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BillGenerationResult
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.FixedMiscBreakdown
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.YearMonth

class MeterBillingEngine {
    private val json = Json {
        encodeDefaults = true
    }

    data class BillPlanResult(
        val toInsert: List<BillEntity>,
        val toUpdate: List<BillEntity>,
        val summary: BillGenerationResult
    )

    fun computeUtilityFeeCents(usageHundredths: Long, unitPriceCents: Long): Long =
        MoneyUtils.computeUtilityFeeCents(usageHundredths, unitPriceCents)

    fun resolvePreviousReadings(
        lease: LeaseEntity,
        latestPriorReading: MeterReadingEntity?
    ): Pair<Long, Long> {
        return if (latestPriorReading != null) {
            latestPriorReading.currWaterHundredths to latestPriorReading.currElectricityHundredths
        } else {
            lease.initialWaterHundredths to lease.initialElectricityHundredths
        }
    }

    fun computeMeterReading(
        room: RoomEntity,
        leaseId: Long,
        billingMonth: YearMonth,
        prevWaterHundredths: Long,
        prevElectricityHundredths: Long,
        input: BatchMeterEntryInput,
        recordedAt: Long,
        existingId: Long = 0L
    ): AppResult<MeterReadingEntity> {
        val waterValidation = InputValidator.validateMeterReadingPair(
            prevHundredths = prevWaterHundredths,
            currHundredths = input.currWaterHundredths,
            isReset = input.isWaterMeterReset,
            meterLabel = "水表"
        )
        if (!waterValidation.isValid) {
            return AppResult.Error(waterValidation.errorMessageOrNull ?: "水表读数无效")
        }

        val electricityValidation = InputValidator.validateMeterReadingPair(
            prevHundredths = prevElectricityHundredths,
            currHundredths = input.currElectricityHundredths,
            isReset = input.isElectricityMeterReset,
            meterLabel = "电表"
        )
        if (!electricityValidation.isValid) {
            return AppResult.Error(electricityValidation.errorMessageOrNull ?: "电表读数无效")
        }

        val waterUsage = if (input.isWaterMeterReset) {
            input.currWaterHundredths
        } else {
            input.currWaterHundredths - prevWaterHundredths
        }

        val electricityUsage = if (input.isElectricityMeterReset) {
            input.currElectricityHundredths
        } else {
            input.currElectricityHundredths - prevElectricityHundredths
        }

        val waterFeeCents = computeUtilityFeeCents(waterUsage, room.waterUnitPriceCents)
        val electricityFeeCents = computeUtilityFeeCents(electricityUsage, room.electricityUnitPriceCents)

        return AppResult.Success(
            MeterReadingEntity(
                id = existingId,
                roomId = room.id,
                leaseId = leaseId,
                billingMonth = billingMonth.toString(),
                prevWaterHundredths = prevWaterHundredths,
                currWaterHundredths = input.currWaterHundredths,
                waterUsageHundredths = waterUsage,
                waterUnitPriceCents = room.waterUnitPriceCents,
                waterFeeCents = waterFeeCents,
                prevElectricityHundredths = prevElectricityHundredths,
                currElectricityHundredths = input.currElectricityHundredths,
                electricityUsageHundredths = electricityUsage,
                electricityUnitPriceCents = room.electricityUnitPriceCents,
                electricityFeeCents = electricityFeeCents,
                isWaterMeterReset = input.isWaterMeterReset,
                isElectricityMeterReset = input.isElectricityMeterReset,
                recordedAt = recordedAt
            )
        )
    }

    fun computeRentForMonth(lease: LeaseEntity, billingMonth: YearMonth): Long {
        val startDate = DateUtils.parseLocalDateOrNull(lease.startDate) ?: return 0L
        val startMonth = YearMonth.from(startDate)
        val monthsSinceStart = DateUtils.monthsBetween(startMonth, billingMonth)
        if (monthsSinceStart < 0L) return 0L

        val cycle = lease.paymentCycleMonths
        return if (cycle <= 1) {
            lease.monthlyRentCents
        } else if (monthsSinceStart % cycle.toLong() == 0L) {
            lease.monthlyRentCents * cycle.toLong()
        } else {
            0L
        }
    }

    fun computeFixedMisc(room: RoomEntity): Pair<Long, String> {
        val breakdown = FixedMiscBreakdown(
            internet = room.internetFeeCents,
            trash = room.trashFeeCents,
            property = room.propertyFeeCents,
            shared = room.sharedFeeCents,
            other = room.otherFixedFeeCents
        )
        return breakdown.totalCents to json.encodeToString(breakdown)
    }

    fun parseFixedMiscBreakdown(breakdownJson: String): FixedMiscBreakdown? {
        return try {
            json.decodeFromString<FixedMiscBreakdown>(breakdownJson)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveBillStatus(totalAmountCents: Long, paidAmountCents: Long): BillStatus = when {
        totalAmountCents <= 0L -> BillStatus.PAID
        paidAmountCents >= totalAmountCents -> BillStatus.PAID
        paidAmountCents > 0L -> BillStatus.PARTIAL
        else -> BillStatus.UNPAID
    }

    /**
     * A 0-yuan bill with no payments and no manual adjustment (e.g., quarterly off-month bill
     * generated before meter readings were entered) is auto-settled as PAID, yet may still be
     * refreshed when meter readings arrive without overwriting any payment fact.
     */
    fun isZeroAutoSettledBill(bill: BillEntity): Boolean =
        bill.status == BillStatus.PAID &&
            bill.totalAmountCents == 0L &&
            bill.paidAmountCents == 0L &&
            bill.otherAdjustmentCents == 0L

    fun isRefreshableOnMeterOrRegenerate(bill: BillEntity): Boolean =
        bill.status == BillStatus.UNPAID || isZeroAutoSettledBill(bill)

    fun refreshUnpaidBill(
        existingBill: BillEntity,
        lease: LeaseEntity,
        room: RoomEntity,
        billingMonth: YearMonth,
        meterReading: MeterReadingEntity?,
        nowMillis: Long
    ): BillEntity {
        val rentCents = computeRentForMonth(lease, billingMonth)
        val waterCents = meterReading?.waterFeeCents ?: 0L
        val electricityCents = meterReading?.electricityFeeCents ?: 0L
        val (fixedMiscCents, fixedMiscBreakdownJson) = computeFixedMisc(room)
        val dueDate = DateUtils.clampedDueDate(billingMonth, lease.monthlyRentDay).toString()
        val totalAmountCents = (
            rentCents +
                waterCents +
                electricityCents +
                fixedMiscCents +
                existingBill.otherAdjustmentCents
            ).coerceAtLeast(0L)
        val newStatus = resolveBillStatus(totalAmountCents, existingBill.paidAmountCents)

        return existingBill.copy(
            dueDate = dueDate,
            rentCents = rentCents,
            waterCents = waterCents,
            electricityCents = electricityCents,
            fixedMiscCents = fixedMiscCents,
            fixedMiscBreakdownJson = fixedMiscBreakdownJson,
            totalAmountCents = totalAmountCents,
            status = newStatus,
            updatedAt = nowMillis
        )
    }

    fun planMonthlyBills(
        billingMonth: YearMonth,
        activeLeases: List<LeaseEntity>,
        roomsById: Map<Long, RoomEntity>,
        meterReadingsByLeaseId: Map<Long, MeterReadingEntity>,
        existingBillsByLeaseId: Map<Long, BillEntity>,
        buildingIdFilter: Long? = null,
        overwriteUnpaid: Boolean = false,
        nowMillis: Long
    ): BillPlanResult {
        val monthStr = billingMonth.toString()
        val toInsert = mutableListOf<BillEntity>()
        val toUpdate = mutableListOf<BillEntity>()
        val missingMeterLeaseIds = mutableListOf<Long>()
        val billedRoomIdsByOtherLease = existingBillsByLeaseId.values
            .groupBy { it.roomId }
            .mapValues { (_, list) -> list.map { it.leaseId }.toMutableSet() }
            .toMutableMap()
        var createdCount = 0
        var updatedUnpaidCount = 0
        var skippedExistingCount = 0

        for (lease in activeLeases) {
            if (lease.status != LeaseStatus.ACTIVE) continue
            val room = roomsById[lease.roomId] ?: continue
            if (buildingIdFilter != null && room.buildingId != buildingIdFilter) continue

            val startDate = DateUtils.parseLocalDateOrNull(lease.startDate) ?: continue
            val startMonth = YearMonth.from(startDate)
            if (startMonth.isAfter(billingMonth)) continue

            val meterReading = meterReadingsByLeaseId[lease.id]
            if (meterReading == null) {
                missingMeterLeaseIds += lease.id
            }

            val existing = existingBillsByLeaseId[lease.id]
            if (existing == null) {
                // Prevent duplicate full-month bills for the same room when another lease
                // (e.g., prior checked-out tenant or legacy overlap) already billed this month.
                val roomLeaseIds = billedRoomIdsByOtherLease[room.id]
                if (roomLeaseIds != null && roomLeaseIds.any { it != lease.id }) {
                    skippedExistingCount++
                    continue
                }

                val rentCents = computeRentForMonth(lease, billingMonth)
                val waterCents = meterReading?.waterFeeCents ?: 0L
                val electricityCents = meterReading?.electricityFeeCents ?: 0L
                val (fixedMiscCents, fixedMiscBreakdownJson) = computeFixedMisc(room)
                val dueDate = DateUtils.clampedDueDate(billingMonth, lease.monthlyRentDay).toString()
                val totalAmountCents = rentCents + waterCents + electricityCents + fixedMiscCents
                val initialStatus = resolveBillStatus(totalAmountCents, 0L)

                toInsert += BillEntity(
                    leaseId = lease.id,
                    roomId = room.id,
                    buildingId = room.buildingId,
                    billingMonth = monthStr,
                    dueDate = dueDate,
                    rentCents = rentCents,
                    waterCents = waterCents,
                    electricityCents = electricityCents,
                    fixedMiscCents = fixedMiscCents,
                    fixedMiscBreakdownJson = fixedMiscBreakdownJson,
                    otherAdjustmentCents = 0L,
                    totalAmountCents = totalAmountCents,
                    paidAmountCents = 0L,
                    status = initialStatus,
                    notes = "",
                    createdAt = nowMillis,
                    updatedAt = nowMillis
                )
                billedRoomIdsByOtherLease.getOrPut(room.id) { mutableSetOf() }.add(lease.id)
                createdCount++
            } else if (!isRefreshableOnMeterOrRegenerate(existing)) {
                skippedExistingCount++
            } else if (!overwriteUnpaid) {
                skippedExistingCount++
            } else {
                toUpdate += refreshUnpaidBill(
                    existingBill = existing,
                    lease = lease,
                    room = room,
                    billingMonth = billingMonth,
                    meterReading = meterReading,
                    nowMillis = nowMillis
                )
                updatedUnpaidCount++
            }
        }

        return BillPlanResult(
            toInsert = toInsert,
            toUpdate = toUpdate,
            summary = BillGenerationResult(
                billingMonth = monthStr,
                createdCount = createdCount,
                updatedUnpaidCount = updatedUnpaidCount,
                skippedExistingCount = skippedExistingCount,
                missingMeterLeaseIds = missingMeterLeaseIds
            )
        )
    }
}
