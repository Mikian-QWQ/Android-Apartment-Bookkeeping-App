package com.aptledger.app

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aptledger.app.backup.BackupManager
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.export.XlsxExporter
import com.aptledger.app.share.BillImageGenerator
import com.aptledger.app.share.ShareHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileInputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.zip.ZipInputStream

@RunWith(AndroidJUnit4::class)
class DeviceExportBackupInstrumentedTest {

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
    private lateinit var exportCoordinator: ExportCoordinator
    private lateinit var backupManager: BackupManager
    private lateinit var billImageGenerator: BillImageGenerator
    private lateinit var shareHelper: ShareHelper
    private val clock = FixedClockProvider()

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(TEST_DB_NAME)
        db = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            TEST_DB_NAME
        ).build()

        exportCoordinator = ExportCoordinator(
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
            clockProvider = clock
        )

        backupManager = BackupManager(
            context = context,
            database = db,
            buildingDao = db.buildingDao(),
            roomDao = db.roomDao(),
            leaseDao = db.leaseDao(),
            meterReadingDao = db.meterReadingDao(),
            billDao = db.billDao(),
            paymentRecordDao = db.paymentRecordDao(),
            expenseRecordDao = db.expenseRecordDao(),
            clockProvider = clock,
            appVersion = "1.0.0"
        )

        billImageGenerator = BillImageGenerator(context, clock)
        shareHelper = ShareHelper(context)
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(TEST_DB_NAME)
    }

    @Test
    fun exportCoordinator_writesUtf8BomCsvAndValidZipXlsxOnAndroidRuntime() = runBlocking {
        seedFullDataset()

        val csvRes = exportCoordinator.exportCsvToFile("device_e2e_export")
        assertTrue(csvRes is AppResult.Success)
        val csvFile = (csvRes as AppResult.Success).data
        try {
            assertTrue(csvFile.exists())
            val rawBytes = csvFile.readBytes()
            // UTF-8 BOM: EF BB BF
            assertTrue(rawBytes.size > 3)
            assertArrayEquals(
                byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()),
                rawBytes.copyOfRange(0, 3)
            )
            val csvText = rawBytes.toString(Charsets.UTF_8)
            assertTrue(csvText.contains("账单明细"))
            assertTrue(csvText.contains("月度汇总"))
            assertTrue(csvText.contains("张三"))
            assertTrue(csvText.contains("1685.00"))
            // Verify CSV formula-injection neutralization on device
            assertTrue(csvText.contains("'=SUM(A1:A2)"))
        } finally {
            csvFile.delete()
        }

        val xlsxRes = exportCoordinator.exportXlsxToFile("device_e2e_export")
        assertTrue(xlsxRes is AppResult.Success)
        val xlsxFile = (xlsxRes as AppResult.Success).data
        try {
            assertTrue(xlsxFile.exists())
            val zipEntries = mutableMapOf<String, String>()
            ZipInputStream(FileInputStream(xlsxFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val bytes = zis.readBytes()
                    zipEntries[entry.name] = bytes.toString(Charsets.UTF_8)
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            assertTrue(zipEntries.containsKey("[Content_Types].xml"))
            assertTrue(zipEntries.containsKey("_rels/.rels"))
            assertTrue(zipEntries.containsKey("xl/workbook.xml"))
            assertTrue(zipEntries.containsKey("xl/_rels/workbook.xml.rels"))
            assertTrue(zipEntries.containsKey("xl/styles.xml"))
            for (i in 1..6) {
                assertTrue("Missing sheet$i.xml", zipEntries.containsKey("xl/worksheets/sheet$i.xml"))
            }
            val sheet1 = zipEntries.getValue("xl/worksheets/sheet1.xml")
            assertTrue(sheet1.contains("阳光公寓A栋"))
            assertTrue(sheet1.contains("1685.00"))
        } finally {
            xlsxFile.delete()
        }
    }

    @Test
    fun billImageGenerator_createsPngAndResolvesFileProviderUriOnDevice() = runBlocking {
        val now = clock.nowMillis()
        val mr = MeterReadingEntity(
            id = 1L,
            roomId = 1L,
            leaseId = 1L,
            billingMonth = "2026-03",
            prevWaterHundredths = 1000L,
            currWaterHundredths = 2000L,
            waterUsageHundredths = 1000L,
            waterUnitPriceCents = 5_00L,
            waterFeeCents = 50_00L,
            prevElectricityHundredths = 2000L,
            currElectricityHundredths = 12000L,
            electricityUsageHundredths = 10000L,
            electricityUnitPriceCents = 85L,
            electricityFeeCents = 85_00L,
            recordedAt = now
        )
        val bill = BillEntity(
            id = 42L,
            leaseId = 1L,
            roomId = 1L,
            buildingId = 1L,
            billingMonth = "2026-03",
            dueDate = "2026-03-05",
            rentCents = 1500_00L,
            waterCents = 50_00L,
            electricityCents = 85_00L,
            fixedMiscCents = 50_00L,
            fixedMiscBreakdownJson = """{"internet":5000,"trash":0,"property":0,"shared":0,"other":0}""",
            otherAdjustmentCents = 0L,
            totalAmountCents = 1685_00L,
            paidAmountCents = 685_00L,
            status = BillStatus.PARTIAL,
            notes = "真机设备图片渲染测试备注",
            createdAt = now,
            updatedAt = now
        )
        val detail = BillDetailItem(
            bill = bill,
            buildingName = "阳光公寓A栋",
            roomNumber = "101",
            tenantName = "张三",
            tenantPhone = "13800138000",
            meterReading = mr,
            payments = emptyList(),
            isOverdue = false,
            overdueDays = 0L
        )

        val saveRes = billImageGenerator.saveBillImage(detail)
        assertTrue(saveRes is AppResult.Success)
        val pngFile = (saveRes as AppResult.Success).data
        try {
            assertTrue(pngFile.exists())
            assertTrue(pngFile.parentFile?.name == BillImageGenerator.SHARED_BILLS_DIR_NAME)

            val bitmap = BitmapFactory.decodeFile(pngFile.absolutePath)
            assertNotNull(bitmap)
            assertEquals(BillImageGenerator.IMAGE_WIDTH, bitmap.width)
            assertTrue(bitmap.height in 800..BillImageGenerator.MAX_IMAGE_HEIGHT)
            bitmap.recycle()

            val uri = shareHelper.getShareUri(pngFile)
            assertEquals("${context.packageName}.fileprovider", uri.authority)

            // Verify ContentResolver can actually read PNG bytes via FileProvider URI
            val header = context.contentResolver.openInputStream(uri)?.use { stream ->
                ByteArray(4).also { buf -> stream.read(buf) }
            }
            assertNotNull(header)
            assertArrayEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47),
                header
            )

            val intent = shareHelper.buildFileShareIntent(
                file = pngFile,
                mimeType = ShareHelper.MIME_PNG,
                targetWeChat = true
            )
            assertEquals(Intent.ACTION_SEND, intent.action)
            assertEquals(ShareHelper.MIME_PNG, intent.type)
            assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
            assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
        } finally {
            pngFile.delete()
        }
    }

    @Test
    fun backupManager_exportMutateAndSha256VerifiedRestore_restoresOriginalSqliteDatabase() = runBlocking {
        seedFullDataset()

        val exportFileRes = backupManager.exportBackupToFile("device_backup")
        assertTrue(exportFileRes is AppResult.Success)
        val backupFile = (exportFileRes as AppResult.Success).data

        try {
            // Verify FileProvider URI resolution for backups/ path as well
            val backupUri = shareHelper.getShareUri(backupFile)
            assertEquals("${context.packageName}.fileprovider", backupUri.authority)
            val uriBytes = context.contentResolver.openInputStream(backupUri)?.use { it.readBytes() }
            assertNotNull(uriBytes)
            assertTrue((uriBytes?.size ?: 0) > 0)

            val backupJson = backupFile.readText(Charsets.UTF_8)
            val inspectRes = backupManager.inspectBackup(backupJson)
            assertTrue(inspectRes is AppResult.Success)
            val summary = (inspectRes as AppResult.Success).data
            assertEquals(1, summary.buildingCount)
            assertEquals(1, summary.roomCount)
            assertEquals(1, summary.leaseCount)
            assertEquals(1, summary.meterReadingCount)
            assertEquals(1, summary.billCount)
            assertEquals(1, summary.paymentRecordCount)
            assertEquals(1, summary.expenseRecordCount)

            // Mutate live SQLite DB
            db.paymentRecordDao().deleteAll()
            db.billDao().deleteAll()
            db.meterReadingDao().deleteAll()
            db.expenseRecordDao().deleteAll()
            db.leaseDao().deleteAll()
            db.roomDao().deleteAll()
            db.buildingDao().deleteAll()

            val now = clock.nowMillis()
            db.buildingDao().insert(
                BuildingEntity(id = 77L, name = "变更后的临时楼栋", createdAt = now, updatedAt = now)
            )
            assertEquals("变更后的临时楼栋", db.buildingDao().getAll().single().name)

            // Tampered backup MUST fail SHA-256 verification and leave live DB untouched
            val tamperedJson = backupJson.replace("阳光公寓A栋", "篡改楼栋")
            val tamperedRes = backupManager.restoreFromJson(tamperedJson)
            assertTrue(tamperedRes is AppResult.Error)
            assertEquals(BackupManager.INTEGRITY_FAILURE_MESSAGE, (tamperedRes as AppResult.Error).message)
            assertEquals("变更后的临时楼栋", db.buildingDao().getAll().single().name)

            // Restore from original valid backup file
            val restoreRes = FileInputStream(backupFile).use { fis ->
                backupManager.restoreFromStream(fis)
            }
            assertTrue(restoreRes is AppResult.Success)

            val restoredBuildings = db.buildingDao().getAll()
            assertEquals(1, restoredBuildings.size)
            assertEquals("阳光公寓A栋", restoredBuildings.single().name)
            assertEquals("101", db.roomDao().getAll().single().roomNumber)
            assertEquals("张三", db.leaseDao().getAll().single().tenantName)
            assertEquals(1, db.meterReadingDao().getAll().size)
            assertEquals(1685_00L, db.billDao().getAll().single().totalAmountCents)
            assertEquals(685_00L, db.paymentRecordDao().getAll().single().amountCents)
            assertEquals("=SUM(A1:A2)", db.expenseRecordDao().getAll().single().description)
        } finally {
            backupFile.delete()
        }
    }

    private suspend fun seedFullDataset() {
        val now = clock.nowMillis()
        db.buildingDao().insert(
            BuildingEntity(
                id = 1L,
                name = "阳光公寓A栋",
                address = "建设路88号",
                totalFloors = 6,
                notes = "主楼",
                createdAt = now,
                updatedAt = now
            )
        )
        db.roomDao().insert(
            RoomEntity(
                id = 1L,
                buildingId = 1L,
                roomNumber = "101",
                floor = 1,
                standardMonthlyRentCents = 1500_00L,
                defaultDepositCents = 1500_00L,
                waterUnitPriceCents = 5_00L,
                electricityUnitPriceCents = 85L,
                internetFeeCents = 50_00L,
                createdAt = now,
                updatedAt = now
            )
        )
        db.leaseDao().insert(
            LeaseEntity(
                id = 1L,
                roomId = 1L,
                tenantName = "张三",
                tenantPhone = "13800138000",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                paymentCycleMonths = 1,
                monthlyRentDay = 5,
                initialWaterHundredths = 1000L,
                initialElectricityHundredths = 2000L,
                monthlyRentCents = 1500_00L,
                depositCents = 1500_00L,
                status = LeaseStatus.ACTIVE,
                createdAt = now,
                updatedAt = now
            )
        )
        db.meterReadingDao().insert(
            MeterReadingEntity(
                id = 1L,
                roomId = 1L,
                leaseId = 1L,
                billingMonth = "2026-03",
                prevWaterHundredths = 1000L,
                currWaterHundredths = 2000L,
                waterUsageHundredths = 1000L,
                waterUnitPriceCents = 5_00L,
                waterFeeCents = 50_00L,
                prevElectricityHundredths = 2000L,
                currElectricityHundredths = 12000L,
                electricityUsageHundredths = 10000L,
                electricityUnitPriceCents = 85L,
                electricityFeeCents = 85_00L,
                recordedAt = now
            )
        )
        db.billDao().insert(
            BillEntity(
                id = 1L,
                leaseId = 1L,
                roomId = 1L,
                buildingId = 1L,
                billingMonth = "2026-03",
                dueDate = "2026-03-05",
                rentCents = 1500_00L,
                waterCents = 50_00L,
                electricityCents = 85_00L,
                fixedMiscCents = 50_00L,
                fixedMiscBreakdownJson = """{"internet":5000,"trash":0,"property":0,"shared":0,"other":0}""",
                otherAdjustmentCents = 0L,
                totalAmountCents = 1685_00L,
                paidAmountCents = 685_00L,
                status = BillStatus.PARTIAL,
                notes = "三月账单",
                createdAt = now,
                updatedAt = now
            )
        )
        db.paymentRecordDao().insert(
            PaymentRecordEntity(
                id = 1L,
                billId = 1L,
                leaseId = 1L,
                amountCents = 685_00L,
                channel = PaymentChannel.WECHAT,
                paidAt = now,
                notes = "部分收款"
            )
        )
        db.expenseRecordDao().insert(
            ExpenseRecordEntity(
                id = 1L,
                buildingId = 1L,
                roomId = 1L,
                category = ExpenseCategory.REPAIR,
                amountCents = 120_00L,
                expenseDate = "2026-03-09",
                description = "=SUM(A1:A2)",
                createdAt = now
            )
        )
    }

    companion object {
        private const val TEST_DB_NAME = "test_device_export_backup.db"
    }
}
