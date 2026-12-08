package com.aptledger.app.share

import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.FixedMiscBreakdown
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.serialization.json.Json

class BillTextFormatter {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun format(item: BillDetailItem): String {
        val bill = item.bill
        val unpaidCents = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
        val breakdown = parseBreakdown(bill.fixedMiscBreakdownJson)

        return buildString {
            appendLine("【房屋租金账单】")
            appendLine("房源：${item.buildingName} ${item.roomNumber}".trim())
            if (item.tenantName.isNotBlank()) {
                appendLine("租客：${item.tenantName}")
            }
            appendLine("账单月份：${bill.billingMonth}")
            appendLine("交租截止日：${bill.dueDate}")
            appendLine("------------------------------")
            appendLine("房租：${MoneyUtils.formatYuan(bill.rentCents)}")

            val mr = item.meterReading
            if (mr != null) {
                val waterReset = if (mr.isWaterMeterReset) "，已换表重置" else ""
                appendLine(
                    "水费：${MoneyUtils.formatYuan(bill.waterCents)}" +
                        "（起止 ${MoneyUtils.formatReading(mr.prevWaterHundredths)} -> " +
                        "${MoneyUtils.formatReading(mr.currWaterHundredths)}，" +
                        "用量 ${MoneyUtils.formatReading(mr.waterUsageHundredths)}吨 × " +
                        "${MoneyUtils.formatYuan(mr.waterUnitPriceCents)}/吨$waterReset）"
                )
                val elecReset = if (mr.isElectricityMeterReset) "，已换表重置" else ""
                appendLine(
                    "电费：${MoneyUtils.formatYuan(bill.electricityCents)}" +
                        "（起止 ${MoneyUtils.formatReading(mr.prevElectricityHundredths)} -> " +
                        "${MoneyUtils.formatReading(mr.currElectricityHundredths)}，" +
                        "用量 ${MoneyUtils.formatReading(mr.electricityUsageHundredths)}度 × " +
                        "${MoneyUtils.formatYuan(mr.electricityUnitPriceCents)}/度$elecReset）"
                )
            } else {
                appendLine("水费：${MoneyUtils.formatYuan(bill.waterCents)}")
                appendLine("电费：${MoneyUtils.formatYuan(bill.electricityCents)}")
            }

            if (breakdown != null && breakdown.totalCents > 0L) {
                val parts = buildList {
                    if (breakdown.internet > 0L) add("网费 ${MoneyUtils.formatYuan(breakdown.internet)}")
                    if (breakdown.trash > 0L) add("垃圾费 ${MoneyUtils.formatYuan(breakdown.trash)}")
                    if (breakdown.property > 0L) add("物业费 ${MoneyUtils.formatYuan(breakdown.property)}")
                    if (breakdown.shared > 0L) add("公摊费 ${MoneyUtils.formatYuan(breakdown.shared)}")
                    if (breakdown.other > 0L) add("其他 ${MoneyUtils.formatYuan(breakdown.other)}")
                }
                val detailSuffix = if (parts.isNotEmpty()) "（${parts.joinToString("，")}）" else ""
                appendLine("固定杂费：${MoneyUtils.formatYuan(bill.fixedMiscCents)}$detailSuffix")
            } else {
                appendLine("固定杂费：${MoneyUtils.formatYuan(bill.fixedMiscCents)}")
            }

            if (bill.otherAdjustmentCents != 0L) {
                appendLine("其他调整：${MoneyUtils.formatYuan(bill.otherAdjustmentCents)}")
            }

            appendLine("------------------------------")
            appendLine("合计应收：${MoneyUtils.formatYuan(bill.totalAmountCents)}")
            appendLine("已收金额：${MoneyUtils.formatYuan(bill.paidAmountCents)}")
            appendLine("待付金额：${MoneyUtils.formatYuan(unpaidCents)}")
            append("账单状态：${bill.status.displayName}")
            if (bill.notes.isNotBlank()) {
                appendLine()
                append("备注：${bill.notes.trim()}")
            }
        }
    }

    internal fun parseBreakdown(rawJson: String): FixedMiscBreakdown? = try {
        json.decodeFromString<FixedMiscBreakdown>(rawJson)
    } catch (_: Exception) {
        null
    }
}
