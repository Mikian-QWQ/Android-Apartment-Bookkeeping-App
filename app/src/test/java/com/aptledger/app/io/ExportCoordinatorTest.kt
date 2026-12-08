package com.aptledger.app.io

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.di.AppContainer
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.export.XlsxExporter
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExportCoordinatorTest {

    private class FixedClockProvider(
        private val instant: Instant = Instant.parse("2026-03-10T04:00:00Z"),
        private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    ) : ClockProvider {
        override fun today(): LocalDate = instant.atZone(zone).toLocalDate()
        override fun currentMonth(): YearMonth = YearMonth.from(today())
        override fun nowMillis(): Long = instant.toEpochMilli()
        override fun zoneId(): ZoneId = zone
    }

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var coordinator: ExportCoordinator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.buildInMemory(context)
        coordinator = ExportCoordinator(
            context = context,
            database = db,
            buildingDao = db.buildingDao(),
            roomDao = db.roomDao(),
            leaseDao = db.leaseDao(),
            billDao = db.billDao(),
            paymentRecordDao = db.paymentRecordDao(),
            expenseRecordDao = db.expenseRecordDao(),
            reportAggregator = ReportAggregator(),
            csvExporter = CsvExporter(),
            xlsxExporter = XlsxExporter(),
            clockProvider = FixedClockProvider()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun exportCsvAndXlsx_toStreamAndFile_succeedsWithLiveDbData() = runTest {
        val now = 1773115200000L
        db.buildingDao().insert(
            BuildingEntity(id = 1L, name = "A栋", createdAt = now, updatedAt = now)
        )
        db.roomDao().insert(
            RoomEntity(
                id = 1L,
                buildingId = 1L,
                roomNumber = "101",
                standardMonthlyRentCents = 1200_00L,
                defaultDepositCents = 1200_00L,
                waterUnitPriceCents = 5_00L,
                electricityUnitPriceCents = 85L,
                createdAt = now,
                updatedAt = now
            )
        )
        db.leaseDao().insert(
            LeaseEntity(
                id = 1L,
                roomId = 1L,
                tenantName = "赵六",
                tenantPhone = "13800138000",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                monthlyRentCents = 1200_00L,
                depositCents = 1200_00L,
                status = LeaseStatus.ACTIVE,
                createdAt = now,
                updatedAt = now
            )
        )
        db.billDao().insert(
            BillEntity(
                id = 1L,
                leaseId = 1L,
                roomId = 1L,
                buildingId = 1L,
                billingMonth = "2026-03",
                dueDate = "2026-03-01",
                rentCents = 1200_00L,
                waterCents = 20_00L,
                electricityCents = 30_00L,
                fixedMiscCents = 0L,
                fixedMiscBreakdownJson = "{}",
                totalAmountCents = 1250_00L,
                paidAmountCents = 1250_00L,
                status = BillStatus.PAID,
                createdAt = now,
                updatedAt = now
            )
        )
        db.paymentRecordDao().insert(
            PaymentRecordEntity(
                id = 1L,
                billId = 1L,
                leaseId = 1L,
                amountCents = 1250_00L,
                channel = PaymentChannel.WECHAT,
                paidAt = now
            )
        )
        db.expenseRecordDao().insert(
            ExpenseRecordEntity(
                id = 1L,
                buildingId = 1L,
                roomId = 1L,
                category = ExpenseCategory.REPAIR,
                amountCents = 100_00L,
                expenseDate = "2026-03-04",
                description = "换灯泡",
                createdAt = now
            )
        )

        val csvStream = ByteArrayOutputStream()
        assertTrue(coordinator.exportCsvToStream(csvStream) is AppResult.Success)
        val csvContent = csvStream.toByteArray().toString(Charsets.UTF_8)
        assertTrue(csvContent.startsWith("\uFEFF"))
        assertTrue(csvContent.contains("赵六"))
        assertTrue(csvContent.contains("1250.00"))
        assertTrue(csvContent.contains("1150.00")) // net profit 1250 - 100

        val xlsxStream = ByteArrayOutputStream()
        assertTrue(coordinator.exportXlsxToStream(xlsxStream) is AppResult.Success)
        val zipEntries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(xlsxStream.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                zipEntries += entry.name
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertTrue(zipEntries.contains("xl/worksheets/sheet6.xml"))

        val csvFileRes = coordinator.exportCsvToFile("demo/bad*name")
        assertTrue(csvFileRes is AppResult.Success)
        val csvFile = (csvFileRes as AppResult.Success).data
        assertTrue(csvFile.exists())
        assertEquals(ExportCoordinator.EXPORTS_DIR_NAME, csvFile.parentFile?.name)
        assertTrue(csvFile.name.startsWith("demo_bad_name_"))
        csvFile.delete()

        val xlsxFileRes = coordinator.exportXlsxToFile("ledger")
        assertTrue(xlsxFileRes is AppResult.Success)
        val xlsxFile = (xlsxFileRes as AppResult.Success).data
        assertTrue(xlsxFile.exists())
        xlsxFile.delete()
    }

    @Test
    fun appContainer_wiresAllM2AndM3Dependencies() {
        val container = AppContainer(context, FixedClockProvider())
        assertNotNull(container.roomStatusResolver)
        assertNotNull(container.meterBillingEngine)
        assertNotNull(container.dashboardCalculator)
        assertNotNull(container.checkoutSettlementEngine)
        assertNotNull(container.reportAggregator)
        assertNotNull(container.apartmentRepository)
        assertNotNull(container.csvExporter)
        assertNotNull(container.xlsxExporter)
        assertNotNull(container.exportCoordinator)
        assertNotNull(container.backupManager)
        assertNotNull(container.billTextFormatter)
        assertNotNull(container.billImageGenerator)
        assertNotNull(container.shareHelper)
    }
}
