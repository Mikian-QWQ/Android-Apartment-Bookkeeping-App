package com.aptledger.app.export

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.MonthlyReportRow
import java.time.ZoneId

data class ExportSnapshot(
    val buildings: List<BuildingEntity>,
    val rooms: List<RoomEntity>,
    val leases: List<LeaseEntity>,
    val bills: List<BillEntity>,
    val payments: List<PaymentRecordEntity>,
    val expenses: List<ExpenseRecordEntity>,
    val monthlyRows: List<MonthlyReportRow>,
    val zoneId: ZoneId
)

internal sealed interface ExportCell {
    data class Text(val value: String) : ExportCell
    data class Number(val value: String) : ExportCell
    data class SpreadsheetText(val value: String) : ExportCell
}

internal data class ExportSection(
    val title: String,
    val headers: List<String>,
    val rows: List<List<ExportCell>>
)

internal object ExportSectionBuilder {
    val SECTION_TITLES = listOf(
        "账单明细",
        "收款记录",
        "支出明细",
        "租约台账",
        "房源配置",
        "月度汇总"
    )

    fun buildSections(snapshot: ExportSnapshot): List<ExportSection> {
        val buildingsById = snapshot.buildings.associateBy { it.id }
        val roomsById = snapshot.rooms.associateBy { it.id }
        val leasesById = snapshot.leases.associateBy { it.id }
        val billsById = snapshot.bills.associateBy { it.id }

        val billSection = buildBillsSection(snapshot.bills, buildingsById, roomsById, leasesById)
        val paymentSection = buildPaymentsSection(
            snapshot.payments,
            billsById,
            leasesById,
            roomsById,
            buildingsById,
            snapshot.zoneId
        )
        val expenseSection = buildExpensesSection(snapshot.expenses, buildingsById, roomsById)
        val leaseSection = buildLeasesSection(snapshot.leases, buildingsById, roomsById)
        val roomSection = buildRoomsSection(snapshot.rooms, buildingsById)
        val monthlySection = buildMonthlySection(snapshot.monthlyRows)

        return listOf(
            billSection,
            paymentSection,
            expenseSection,
            leaseSection,
            roomSection,
            monthlySection
        )
    }

    private fun buildBillsSection(
        bills: List<BillEntity>,
        buildingsById: Map<Long, BuildingEntity>,
        roomsById: Map<Long, RoomEntity>,
        leasesById: Map<Long, LeaseEntity>
    ): ExportSection {
        val headers = listOf(
            "账单ID",
            "账单月份",
            "楼栋",
            "房号",
            "租客",
            "交租截止日",
            "房租(元)",
            "水费(元)",
            "电费(元)",
            "固定杂费(元)",
            "其他调整(元)",
            "合计应收(元)",
            "已收金额(元)",
            "待付金额(元)",
            "账单状态",
            "备注"
        )
        val rows = bills.sortedWith(compareBy<BillEntity> { it.billingMonth }.thenBy { it.id })
            .map { bill ->
                val building = buildingsById[bill.buildingId]
                val room = roomsById[bill.roomId]
                val lease = leasesById[bill.leaseId]
                val unpaidCents = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
                listOf(
                    ExportCell.Number(bill.id.toString()),
                    ExportCell.Text(bill.billingMonth),
                    ExportCell.Text(building?.name.orEmpty()),
                    ExportCell.Text(room?.roomNumber.orEmpty()),
                    ExportCell.Text(lease?.tenantName.orEmpty()),
                    ExportCell.Text(bill.dueDate),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.rentCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.waterCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.electricityCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.fixedMiscCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.otherAdjustmentCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.totalAmountCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(bill.paidAmountCents)),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(unpaidCents)),
                    ExportCell.Text(bill.status.displayName),
                    ExportCell.Text(bill.notes)
                )
            }
        return ExportSection("账单明细", headers, rows)
    }

    private fun buildPaymentsSection(
        payments: List<PaymentRecordEntity>,
        billsById: Map<Long, BillEntity>,
        leasesById: Map<Long, LeaseEntity>,
        roomsById: Map<Long, RoomEntity>,
        buildingsById: Map<Long, BuildingEntity>,
        zoneId: ZoneId
    ): ExportSection {
        val headers = listOf(
            "收款ID",
            "账单ID",
            "账单月份",
            "楼栋",
            "房号",
            "租客",
            "收款金额(元)",
            "收款方式",
            "收款时间",
            "备注"
        )
        val rows = payments.sortedWith(compareBy<PaymentRecordEntity> { it.paidAt }.thenBy { it.id })
            .map { payment ->
                val bill = billsById[payment.billId]
                val lease = leasesById[payment.leaseId]
                val room = (bill?.roomId ?: lease?.roomId)?.let { roomsById[it] }
                val building = (bill?.buildingId ?: room?.buildingId)?.let { buildingsById[it] }
                listOf(
                    ExportCell.Number(payment.id.toString()),
                    ExportCell.Number(payment.billId.toString()),
                    ExportCell.Text(bill?.billingMonth.orEmpty()),
                    ExportCell.Text(building?.name.orEmpty()),
                    ExportCell.Text(room?.roomNumber.orEmpty()),
                    ExportCell.Text(lease?.tenantName.orEmpty()),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(payment.amountCents)),
                    ExportCell.Text(payment.channel.displayName),
                    ExportCell.Text(
                        com.aptledger.app.domain.util.DateUtils.formatDateTimeDisplay(
                            payment.paidAt,
                            zoneId
                        )
                    ),
                    ExportCell.Text(payment.notes)
                )
            }
        return ExportSection("收款记录", headers, rows)
    }

    private fun buildExpensesSection(
        expenses: List<ExpenseRecordEntity>,
        buildingsById: Map<Long, BuildingEntity>,
        roomsById: Map<Long, RoomEntity>
    ): ExportSection {
        val headers = listOf(
            "支出ID",
            "支出日期",
            "支出分类",
            "关联楼栋",
            "关联房号",
            "支出金额(元)",
            "说明"
        )
        val rows = expenses.sortedWith(compareBy<ExpenseRecordEntity> { it.expenseDate }.thenBy { it.id })
            .map { expense ->
                val room = expense.roomId?.let { roomsById[it] }
                val resolvedBuildingId = expense.buildingId ?: room?.buildingId
                val building = resolvedBuildingId?.let { buildingsById[it] }
                listOf(
                    ExportCell.Number(expense.id.toString()),
                    ExportCell.Text(expense.expenseDate),
                    ExportCell.Text(expense.category.displayName),
                    ExportCell.Text(building?.name.orEmpty()),
                    ExportCell.Text(room?.roomNumber.orEmpty()),
                    ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(expense.amountCents)),
                    ExportCell.Text(expense.description)
                )
            }
        return ExportSection("支出明细", headers, rows)
    }

    private fun buildLeasesSection(
        leases: List<LeaseEntity>,
        buildingsById: Map<Long, BuildingEntity>,
        roomsById: Map<Long, RoomEntity>
    ): ExportSection {
        val headers = listOf(
            "租约ID",
            "楼栋",
            "房号",
            "租客",
            "手机号",
            "身份证号",
            "起租日期",
            "到期日期",
            "付款周期(月)",
            "收租日",
            "约定月租(元)",
            "押金(元)",
            "初始水表",
            "初始电表",
            "状态",
            "退房日期",
            "应退押金(元)"
        )
        val rows = leases.sortedBy { it.id }.map { lease ->
            val room = roomsById[lease.roomId]
            val building = room?.let { buildingsById[it.buildingId] }
            val refundCell = if (lease.depositRefundCents != null) {
                ExportCell.Number(
                    com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(lease.depositRefundCents)
                )
            } else {
                ExportCell.Text("")
            }
            listOf(
                ExportCell.Number(lease.id.toString()),
                ExportCell.Text(building?.name.orEmpty()),
                ExportCell.Text(room?.roomNumber.orEmpty()),
                ExportCell.Text(lease.tenantName),
                ExportCell.Text(lease.tenantPhone),
                ExportCell.SpreadsheetText(lease.tenantIdCard),
                ExportCell.Text(lease.startDate),
                ExportCell.Text(lease.endDate),
                ExportCell.Number(lease.paymentCycleMonths.toString()),
                ExportCell.Number(lease.monthlyRentDay.toString()),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(lease.monthlyRentCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(lease.depositCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatReading(lease.initialWaterHundredths)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatReading(lease.initialElectricityHundredths)),
                ExportCell.Text(lease.status.displayName),
                ExportCell.Text(lease.checkoutDate.orEmpty()),
                refundCell
            )
        }
        return ExportSection("租约台账", headers, rows)
    }

    private fun buildRoomsSection(
        rooms: List<RoomEntity>,
        buildingsById: Map<Long, BuildingEntity>
    ): ExportSection {
        val headers = listOf(
            "房间ID",
            "楼栋",
            "房号",
            "楼层",
            "标准月租(元)",
            "默认押金(元)",
            "水费单价(元/吨)",
            "电费单价(元/度)",
            "网费(元)",
            "垃圾费(元)",
            "物业费(元)",
            "公摊费(元)",
            "其他固定杂费(元)",
            "房源状态",
            "备注"
        )
        val rows = rooms.sortedWith(
            compareBy<RoomEntity> { buildingsById[it.buildingId]?.name.orEmpty() }
                .thenBy { it.floor }
                .thenBy { it.roomNumber }
                .thenBy { it.id }
        ).map { room ->
            val building = buildingsById[room.buildingId]
            listOf(
                ExportCell.Number(room.id.toString()),
                ExportCell.Text(building?.name.orEmpty()),
                ExportCell.Text(room.roomNumber),
                ExportCell.Number(room.floor.toString()),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.standardMonthlyRentCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.defaultDepositCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.waterUnitPriceCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.electricityUnitPriceCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.internetFeeCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.trashFeeCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.propertyFeeCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.sharedFeeCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(room.otherFixedFeeCents)),
                ExportCell.Text(if (room.isArchived) "已归档" else "启用中"),
                ExportCell.Text(room.notes)
            )
        }
        return ExportSection("房源配置", headers, rows)
    }

    private fun buildMonthlySection(monthlyRows: List<MonthlyReportRow>): ExportSection {
        val headers = listOf(
            "月份",
            "应收(元)",
            "实收(元)",
            "未收(元)",
            "支出(元)",
            "净利润(元)"
        )
        val rows = monthlyRows.sortedBy { it.billingMonth }.map { row ->
            listOf(
                ExportCell.Text(row.billingMonth),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(row.receivableCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(row.collectedCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(row.unpaidCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(row.expenseCents)),
                ExportCell.Number(com.aptledger.app.domain.util.MoneyUtils.formatPlainYuan(row.netProfitCents))
            )
        }
        return ExportSection("月度汇总", headers, rows)
    }
}
