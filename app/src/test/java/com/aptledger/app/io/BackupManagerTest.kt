package com.aptledger.app.io

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.aptledger.app.backup.BackupEnvelope
import com.aptledger.app.backup.BackupManager
import com.aptledger.app.backup.BackupPayload
import com.aptledger.app.backup.ChecksumUtils
import com.aptledger.app.backup.toDto
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.share.ShareHelper
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {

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
    private lateinit var backupManager: BackupManager

    @OptIn(ExperimentalSerializationApi::class)
    private val canonicalJson = Json {
        encodeDefaults = true
        explicitNulls = true
    }

    @Before
    fun setUp() {
        FileProviderTestHelper.clearCache()
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.buildInMemory(context)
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
            clockProvider = FixedClockProvider(),
            appVersion = "1.0.0"
        )
    }

    @After
    fun tearDown() {
        db.close()
        FileProviderTestHelper.clearCache()
    }

    @Test
    fun checksumUtils_computesLowercase64HexAndVerifiesConstantTime() {
        val data = "apt-ledger-backup-payload".toByteArray(Charsets.UTF_8)
        val hex = ChecksumUtils.sha256Hex(data)
        assertEquals(64, hex.length)
        assertEquals(hex.lowercase(), hex)
        assertTrue(ChecksumUtils.verifySha256ConstantTime(hex, data))
        assertFalse(ChecksumUtils.verifySha256ConstantTime("0".repeat(64), data))
        assertFalse(ChecksumUtils.verifySha256ConstantTime("not-hex", data))
    }

    @Test
    fun exportAndRestore_roundTripAcrossAllSevenTables_restoresWipedAndModifiedDb() = runTest {
        seedFullDataset()

        val exportRes = backupManager.exportBackupJson()
        assertTrue(exportRes is AppResult.Success)
        val backupJson = (exportRes as AppResult.Success).data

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

        // Wipe and replace live DB with totally different data
        db.paymentRecordDao().deleteAll()
        db.billDao().deleteAll()
        db.meterReadingDao().deleteAll()
        db.expenseRecordDao().deleteAll()
        db.leaseDao().deleteAll()
        db.roomDao().deleteAll()
        db.buildingDao().deleteAll()
        db.buildingDao().insert(
            BuildingEntity(
                id = 99L,
                name = "临时覆盖楼栋",
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        assertEquals("临时覆盖楼栋", db.buildingDao().getAll().single().name)

        // Restore from backup stream
        val restoreRes = backupManager.restoreFromStream(
            ByteArrayInputStream(backupJson.toByteArray(Charsets.UTF_8))
        )
        assertTrue(restoreRes is AppResult.Success)

        val restoredBuildings = db.buildingDao().getAll()
        assertEquals(1, restoredBuildings.size)
        assertEquals("阳光公寓A栋", restoredBuildings.single().name)
        assertEquals(1, db.roomDao().getAll().size)
        assertEquals(1, db.leaseDao().getAll().size)
        assertEquals(1, db.meterReadingDao().getAll().size)
        assertEquals(1, db.billDao().getAll().size)
        assertEquals(1, db.paymentRecordDao().getAll().size)
        assertEquals(1, db.expenseRecordDao().getAll().size)
    }

    @Test
    fun restoreFromJson_rejectsTamperedPayloadOrChecksum_withoutTouchingLiveDb() = runTest {
        seedFullDataset()
        val originalJson = (backupManager.exportBackupJson() as AppResult.Success).data

        // Modify live DB so we can verify it remains untouched on tamper rejection
        val now = 1773115200000L
        db.buildingDao().insert(
            BuildingEntity(
                id = 2L,
                name = "保留楼栋B",
                createdAt = now,
                updatedAt = now
            )
        )
        assertEquals(2, db.buildingDao().getAll().size)

        // Tamper payload field without updating sha256
        val tamperedJson = originalJson.replace("阳光公寓A栋", "被篡改的公寓")
        val tamperedRes = backupManager.restoreFromJson(tamperedJson)
        assertTrue(tamperedRes is AppResult.Error)
        assertEquals(
            BackupManager.INTEGRITY_FAILURE_MESSAGE,
            (tamperedRes as AppResult.Error).message
        )

        // Live DB must be completely untouched
        val currentBuildings = db.buildingDao().getAll()
        assertEquals(2, currentBuildings.size)
        assertTrue(currentBuildings.any { it.name == "保留楼栋B" })
    }

    @Test
    fun restoreFromJson_rejectsBrokenForeignKeyAndDuplicateActiveLease_beforeTouchingLiveDb() = runTest {
        seedFullDataset()
        val now = 1773115200000L

        // 1. Broken FK (room referencing nonexistent buildingId = 999) with valid SHA-256
        val badFkPayload = BackupPayload(
            buildings = db.buildingDao().getAll().map { it.toDto() },
            rooms = listOf(
                RoomEntity(
                    id = 1L,
                    buildingId = 999L,
                    roomNumber = "101",
                    floor = 1,
                    standardMonthlyRentCents = 1500_00L,
                    defaultDepositCents = 1500_00L,
                    waterUnitPriceCents = 5_00L,
                    electricityUnitPriceCents = 85L,
                    createdAt = now,
                    updatedAt = now
                ).toDto()
            )
        )
        val badFkEnvelopeJson = buildSignedEnvelopeJson(badFkPayload)
        val badFkRes = backupManager.restoreFromJson(badFkEnvelopeJson)
        assertTrue(badFkRes is AppResult.Error)
        assertEquals(1, db.buildingDao().getAll().size)
        assertEquals(1, db.roomDao().getAll().size)
        assertEquals(1, db.billDao().getAll().size)

        // 2. Duplicate ACTIVE leases for the same roomId with valid SHA-256
        val dupLeasePayload = BackupPayload(
            buildings = db.buildingDao().getAll().map { it.toDto() },
            rooms = db.roomDao().getAll().map { it.toDto() },
            leases = listOf(
                LeaseEntity(
                    id = 1L,
                    roomId = 1L,
                    tenantName = "租客甲",
                    tenantPhone = "13800138000",
                    startDate = "2026-01-01",
                    endDate = "2026-12-31",
                    monthlyRentCents = 1500_00L,
                    depositCents = 1500_00L,
                    status = LeaseStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now
                ).toDto(),
                LeaseEntity(
                    id = 2L,
                    roomId = 1L,
                    tenantName = "租客乙",
                    tenantPhone = "13900139000",
                    startDate = "2026-02-01",
                    endDate = "2026-12-31",
                    monthlyRentCents = 1500_00L,
                    depositCents = 1500_00L,
                    status = LeaseStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now
                ).toDto()
            )
        )
        val dupLeaseJson = buildSignedEnvelopeJson(dupLeasePayload)
        val dupLeaseRes = backupManager.restoreFromJson(dupLeaseJson)
        assertTrue(dupLeaseRes is AppResult.Error)

        // Live DB remains intact
        assertEquals(1, db.leaseDao().getAll().size)
        assertEquals("张三", db.leaseDao().getAll().single().tenantName)
        assertEquals(1, db.billDao().getAll().size)
    }

    @Test
    fun exportBackupToFile_createsJsonFileInFilesDirBackups() = runTest {
        seedFullDataset()
        val fileRes = backupManager.exportBackupToFile("test_backup")
        assertTrue(fileRes is AppResult.Success)
        val file = (fileRes as AppResult.Success).data
        assertTrue(file.exists())
        assertTrue(file.parentFile?.name == BackupManager.BACKUPS_DIR_NAME)
        val inspectRes = backupManager.inspectBackup(file.readText(Charsets.UTF_8))
        assertTrue(inspectRes is AppResult.Success)
        file.delete()
    }

    @Test
    fun exportBackupToFile_resolvesViaFileProviderAndBuildsShareIntent() = runTest {
        seedFullDataset()
        val fileRes = backupManager.exportBackupToFile("share_backup")
        assertTrue(fileRes is AppResult.Success)
        val backupFile = (fileRes as AppResult.Success).data

        val shareHelper = ShareHelper(context)
        val uri = shareHelper.getShareUri(backupFile)
        assertEquals("${context.packageName}.fileprovider", uri.authority)
        assertTrue(uri.toString().startsWith("content://${context.packageName}.fileprovider/"))

        val intent = shareHelper.buildFileShareIntent(
            file = backupFile,
            mimeType = BackupManager.MIME_JSON,
            targetWeChat = false
        )
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(BackupManager.MIME_JSON, intent.type)
        assertTrue((intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        assertNotNull(intent.clipData)
        assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
        backupFile.delete()
    }

    private fun buildSignedEnvelopeJson(payload: BackupPayload): String {
        val canonicalPayload = canonicalJson.encodeToString(BackupPayload.serializer(), payload)
        val sha256 = ChecksumUtils.sha256Hex(canonicalPayload.toByteArray(Charsets.UTF_8))
        val envelope = BackupEnvelope(
            formatVersion = BackupManager.CURRENT_FORMAT_VERSION,
            schemaVersion = AppDatabase.CURRENT_DB_VERSION,
            appVersion = "1.0.0",
            exportedAt = 1773115200000L,
            sha256 = sha256,
            payload = payload
        )
        return canonicalJson.encodeToString(BackupEnvelope.serializer(), envelope)
    }

    private suspend fun seedFullDataset() {
        val now = 1773115200000L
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
                notes = "部分转账"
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
                description = "修水龙头",
                createdAt = now
            )
        )
    }
}
