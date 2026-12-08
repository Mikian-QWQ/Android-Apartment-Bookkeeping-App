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
import com.aptledger.app.export.ExportSnapshot
import com.aptledger.app.export.XlsxExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.time.ZoneId
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxExporterTest {

    private val exporter = XlsxExporter()

    @Test
    fun exportToBytes_producesValidZipWithAllExpectedOoxmlEntriesAndSixSheets() {
        val bytes = exporter.exportToBytes(createSampleSnapshot())
        val entries = unzipEntries(bytes)

        val expectedEntries = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
            "xl/worksheets/sheet3.xml",
            "xl/worksheets/sheet4.xml",
            "xl/worksheets/sheet5.xml",
            "xl/worksheets/sheet6.xml"
        )
        expectedEntries.forEach { entryName ->
            assertTrue("Missing ZIP entry: $entryName", entries.containsKey(entryName))
        }

        // Verify every XML entry parses cleanly with DocumentBuilderFactory
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.forEach { (name, xmlBytes) ->
            val doc = dbf.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            assertTrue("Empty XML root for $name", doc.documentElement.nodeName.isNotEmpty())
        }

        // Verify 6 sheet names in xl/workbook.xml
        val workbookDoc = dbf.newDocumentBuilder()
            .parse(ByteArrayInputStream(entries.getValue("xl/workbook.xml")))
        val sheetNodes = workbookDoc.getElementsByTagName("sheet")
        assertEquals(6, sheetNodes.length)
        val sheetNames = (0 until sheetNodes.length).map { idx ->
            (sheetNodes.item(idx) as Element).getAttribute("name")
        }
        assertEquals(
            listOf("账单明细", "收款记录", "支出明细", "租约台账", "房源配置", "月度汇总"),
            sheetNames
        )
    }

    @Test
    fun exportToBytes_usesInlineStrWithXmlEscaping_andNumericCells() {
        val bytes = exporter.exportToBytes(createSampleSnapshot())
        val entries = unzipEntries(bytes)
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }

        // Check sheet1 (账单明细) for XML escaping, control char stripping, inlineStr vs n
        val sheet1Bytes = entries.getValue("xl/worksheets/sheet1.xml")
        val sheet1Text = sheet1Bytes.toString(Charsets.UTF_8)
        assertFalse("Control char should be stripped", sheet1Text.contains('\u0007'))
        assertFalse("Formula tag <f> must never be emitted", sheet1Text.contains("<f>"))

        val sheet1Doc = dbf.newDocumentBuilder().parse(ByteArrayInputStream(sheet1Bytes))
        val cells = sheet1Doc.getElementsByTagName("c")
        val cellMap = mutableMapOf<String, Pair<String, String>>()
        for (i in 0 until cells.length) {
            val cellEl = cells.item(i) as Element
            val ref = cellEl.getAttribute("r")
            val type = cellEl.getAttribute("t")
            val text = cellEl.textContent
            cellMap[ref] = type to text
        }

        // Row 2 column C (楼栋) should have decoded special XML chars and stripped control char
        assertEquals("inlineStr" to "A&B<栋>\"1\"'楼", cellMap["C2"])
        // Row 2 column G (房租) should be numeric 1500.00
        assertEquals("n" to "1500.00", cellMap["G2"])
        // Row 2 column K (其他调整) should be numeric -50.00
        assertEquals("n" to "-50.00", cellMap["K2"])
        // Row 2 column P (备注) with formula-like text stays inlineStr
        assertEquals("inlineStr" to "=1+1 & <ok>", cellMap["P2"])

        // Check sheet6 (月度汇总) negative net profit cell
        val sheet6Doc = dbf.newDocumentBuilder()
            .parse(ByteArrayInputStream(entries.getValue("xl/worksheets/sheet6.xml")))
        val sheet6Cells = sheet6Doc.getElementsByTagName("c")
        var foundNegativeNetProfit = false
        for (i in 0 until sheet6Cells.length) {
            val cellEl = sheet6Cells.item(i) as Element
            if (cellEl.getAttribute("r") == "F2") {
                assertEquals("n", cellEl.getAttribute("t"))
                assertEquals("-500.00", cellEl.textContent)
                foundNegativeNetProfit = true
            }
        }
        assertTrue(foundNegativeNetProfit)
    }

    private fun unzipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val map = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    map[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return map
    }

    private fun createSampleSnapshot(): ExportSnapshot {
        val now = 1773115200000L
        val building = BuildingEntity(
            id = 1L,
            name = "A&B<栋>\"1\"'楼\u0007",
            address = "建设路88号",
            totalFloors = 5,
            notes = "",
            createdAt = now,
            updatedAt = now
        )
        val room = RoomEntity(
            id = 1L,
            buildingId = 1L,
            roomNumber = "201",
            floor = 2,
            standardMonthlyRentCents = 1500_00L,
            defaultDepositCents = 1500_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 85L,
            createdAt = now,
            updatedAt = now
        )
        val lease = LeaseEntity(
            id = 1L,
            roomId = 1L,
            tenantName = "李四",
            tenantPhone = "13800138000",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            monthlyRentCents = 1500_00L,
            depositCents = 1500_00L,
            status = LeaseStatus.ACTIVE,
            createdAt = now,
            updatedAt = now
        )
        val bill = BillEntity(
            id = 1L,
            leaseId = 1L,
            roomId = 1L,
            buildingId = 1L,
            billingMonth = "2026-03",
            dueDate = "2026-03-01",
            rentCents = 1500_00L,
            waterCents = 25_00L,
            electricityCents = 42_50L,
            fixedMiscCents = 0L,
            fixedMiscBreakdownJson = "{}",
            otherAdjustmentCents = -50_00L,
            totalAmountCents = 1517_50L,
            paidAmountCents = 1000_00L,
            status = BillStatus.PARTIAL,
            notes = "=1+1 & <ok>",
            createdAt = now,
            updatedAt = now
        )
        val payment = PaymentRecordEntity(
            id = 1L,
            billId = 1L,
            leaseId = 1L,
            amountCents = 1000_00L,
            channel = PaymentChannel.ALIPAY,
            paidAt = now,
            notes = "支付宝收款"
        )
        val expense = ExpenseRecordEntity(
            id = 1L,
            buildingId = 1L,
            roomId = null,
            category = ExpenseCategory.CLEANING,
            amountCents = 1500_00L,
            expenseDate = "2026-03-05",
            description = "保洁费用",
            createdAt = now
        )
        val monthlyRow = MonthlyReportRow(
            billingMonth = "2026-03",
            monthNumber = 3,
            receivableCents = 1517_50L,
            collectedCents = 1000_00L,
            unpaidCents = 517_50L,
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
