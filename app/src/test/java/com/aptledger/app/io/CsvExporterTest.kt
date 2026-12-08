package com.aptledger.app.io

import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.MonthlyReportRow
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class CsvExporterTest {

    private val exporter = CsvExporter()

    @Test
    fun exportToBytes_startsWithUtf8Bom_andContainsAllSixSections() {
        val snapshot = createSampleSnapshot()
        val bytes = exporter.exportToBytes(snapshot)

        assertTrue(bytes.size >= 3)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])

        val csv = bytes.toString(Charsets.UTF_8)
        assertTrue(csv.startsWith("\uFEFF"))
        listOf("账单明细", "收款记录", "支出明细", "租约台账", "房源配置", "月度汇总").forEach { section ->
            assertTrue("Missing section $section", csv.contains("【$section】"))
        }
    }

    @Test
    fun sanitizeTextCell_neutralizesFormulaInjectionTriggers_andQuotesRfc4180() {
        assertEquals("'=1+1", exporter.sanitizeTextCell("=1+1"))
        assertEquals("'+SUM(A1:A2)", exporter.sanitizeTextCell("+SUM(A1:A2)"))
        assertEquals("'-100", exporter.sanitizeTextCell("-100"))
        assertEquals("'@cmd", exporter.sanitizeTextCell("@cmd"))
        assertEquals("'\t=1+1", exporter.sanitizeTextCell("\t=1+1"))
        assertEquals("\"\'\r=1+1\"", exporter.sanitizeTextCell("\r=1+1"))
        assertEquals("'  =SUM(A1)", exporter.sanitizeTextCell("  =SUM(A1)"))
        assertEquals("\"\"\"'=1,2\"\"\"", "\"\"\"'=1,2\"\"\"") // sanity
        assertEquals("\"'=A1,\"\"B\"\"\"", exporter.sanitizeTextCell("=A1,\"B\""))
        assertEquals("普通文本", exporter.sanitizeTextCell("普通文本"))
    }

    @Test
    fun exportToString_neutralizesDangerousTextCells_whilePreservingPlainNumericCells() {
        val snapshot = createSampleSnapshot()
        val csv = exporter.exportToString(snapshot)

        // Text cells with formula prefixes MUST be escaped with leading '
        assertTrue(csv.contains("'=CMD|'/C calc'!A0"))
        assertTrue(csv.contains("'+86-13800138000"))
        assertTrue(csv.contains("'-异常备注"))
        assertTrue(csv.contains("'@admin"))
        assertTrue(csv.contains("'\t=TAB"))

        // Numeric cells MUST NOT have leading ' (including negative numbers)
        assertTrue(csv.contains(",-50.00,"))
        assertFalse(csv.contains(",'-50.00,"))

        assertTrue(csv.contains(",-200.00\r\n") || csv.contains(",-200.00"))
        assertFalse(csv.contains("'-200.00"))

        assertTrue(csv.contains(",-500.00"))
        assertFalse(csv.contains("'-500.00"))

        assertTrue(csv.contains(",1500.00,"))
        assertFalse(csv.contains("'1500.00"))
    }

    private fun createSampleSnapshot(): ExportSnapshot {
        val now = 1773115200000L
        val building = BuildingEntity(
            id = 1L,
            name = "=CMD|'/C calc'!A0",
            address = "建设路88号",
            totalFloors = 5,
            notes = "",
            createdAt = now,
            updatedAt = now
        )
        val room = RoomEntity(
            id = 1L,
            buildingId = 1L,
            roomNumber = "@admin",
            floor = 2,
            standardMonthlyRentCents = 1500_00L,
            defaultDepositCents = 1500_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 85L,
            internetFeeCents = 50_00L,
            trashFeeCents = 10_00L,
            propertyFeeCents = 0L,
            sharedFeeCents = 0L,
            otherFixedFeeCents = 0L,
            notes = "\t=TAB",
            createdAt = now,
            updatedAt = now
        )
        val lease = LeaseEntity(
            id = 1L,
            roomId = 1L,
            tenantName = "张三",
            tenantPhone = "+86-13800138000",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            paymentCycleMonths = 1,
            monthlyRentDay = 5,
            initialWaterHundredths = 1000L,
            initialElectricityHundredths = 2000L,
            monthlyRentCents = 1500_00L,
            depositCents = 1500_00L,
            status = LeaseStatus.CHECKED_OUT,
            checkoutDate = "2026-03-10",
            depositRefundCents = -200_00L,
            createdAt = now,
            updatedAt = now
        )
        val bill = BillEntity(
            id = 1L,
            leaseId = 1L,
            roomId = 1L,
            buildingId = 1L,
            billingMonth = "2026-03",
            dueDate = "2026-03-05",
            rentCents = 1500_00L,
            waterCents = 50_00L,
            electricityCents = 85_00L,
            fixedMiscCents = 60_00L,
            fixedMiscBreakdownJson = """{"internet":5000,"trash":1000,"property":0,"shared":0,"other":0}""",
            otherAdjustmentCents = -50_00L,
            totalAmountCents = 1645_00L,
            paidAmountCents = 1000_00L,
            status = BillStatus.PARTIAL,
            notes = "-异常备注",
            createdAt = now,
            updatedAt = now
        )
        val payment = PaymentRecordEntity(
            id = 1L,
            billId = 1L,
            leaseId = 1L,
            amountCents = 1000_00L,
            channel = PaymentChannel.WECHAT,
            paidAt = now,
            notes = "首笔收款"
        )
        val expense = ExpenseRecordEntity(
            id = 1L,
            buildingId = 1L,
            roomId = 1L,
            category = ExpenseCategory.REPAIR,
            amountCents = 1500_00L,
            expenseDate = "2026-03-08",
            description = "更换门锁",
            createdAt = now
        )
        val monthlyRow = MonthlyReportRow(
            billingMonth = "2026-03",
            monthNumber = 3,
            receivableCents = 1645_00L,
            collectedCents = 1000_00L,
            unpaidCents = 645_00L,
            expenseCents = 1500_00L,
            netProfitCents = -500_00L
        )
        return ExportSnapshot(
            buildings = listOf(building),
            rooms = listOf(room),
            leases = listOf(lease),
            bills = listOf(bill),
            payments = listOf(payment),
            expenses = listOf(expense),
            monthlyRows = listOf(monthlyRow),
            zoneId = ZoneId.of("Asia/Shanghai")
        )
    }
}
