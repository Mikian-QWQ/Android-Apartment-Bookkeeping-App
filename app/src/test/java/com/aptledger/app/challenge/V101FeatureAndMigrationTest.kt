package com.aptledger.app.challenge

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aptledger.app.backup.BackupManager
import com.aptledger.app.backup.ChecksumUtils
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.ValidationResult
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.service.DashboardCalculator
import com.aptledger.app.domain.service.MeterBillingEngine
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.service.RoomStatusResolver
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.export.XlsxExporter
import com.aptledger.app.ui.properties.PropertiesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Tests for v1.0.1 features:
 * - Room DB Migration 1 -> 2
 * - Tenant 18-digit ID card validation, masking, check-in persistence, and post-check-in editing
 * - Room archive/unarchive (dashboard vacancy exclusion + historical report preservation)
 * - Cascade deletion of historical leases and vacant rooms with history
 * - Legacy v1 backup SHA-256 compatibility and v2 backup round-trip
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V101FeatureAndMigrationTest {

    private class FixedClock(
        private val instant: Instant = Instant.parse("2026-04-10T04:00:00Z"),
        private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    ) : ClockProvider {
        override fun today(): LocalDate = instant.atZone(zone).toLocalDate()
        override fun currentMonth(): YearMonth = YearMonth.from(today())
        override fun nowMillis(): Long = instant.toEpochMilli()
        override fun zoneId(): ZoneId = zone
    }

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var clock: FixedClock
    private lateinit var repo: ApartmentRepository
    private lateinit var backupManager: BackupManager
    private lateinit var exportCoordinator: ExportCoordinator
    private lateinit var csvExporter: CsvExporter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.buildInMemory(context)
        clock = FixedClock()
        val roomStatusResolver = RoomStatusResolver()
        val meterEngine = MeterBillingEngine()
        val dashboardCalculator = DashboardCalculator(roomStatusResolver)
        val checkoutEngine = CheckoutSettlementEngine(meterEngine)
        val reportAggregator = ReportAggregator()
        csvExporter = CsvExporter()

        repo = ApartmentRepository(
            database = db,
            buildingDao = db.buildingDao(),
            roomDao = db.roomDao(),
            leaseDao = db.leaseDao(),
            meterReadingDao = db.meterReadingDao(),
            billDao = db.billDao(),
            paymentRecordDao = db.paymentRecordDao(),
            expenseRecordDao = db.expenseRecordDao(),
            clockProvider = clock,
            roomStatusResolver = roomStatusResolver,
            meterBillingEngine = meterEngine,
            dashboardCalculator = dashboardCalculator,
            checkoutSettlementEngine = checkoutEngine,
            reportAggregator = reportAggregator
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
            appVersion = "1.0.1"
        )
        exportCoordinator = ExportCoordinator(
            context = context,
            database = db,
            buildingDao = db.buildingDao(),
            roomDao = db.roomDao(),
            leaseDao = db.leaseDao(),
            billDao = db.billDao(),
            paymentRecordDao = db.paymentRecordDao(),
            expenseRecordDao = db.expenseRecordDao(),
            reportAggregator = reportAggregator,
            csvExporter = csvExporter,
            xlsxExporter = XlsxExporter(),
            clockProvider = clock
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun idCardValidationAndMasking_enforces18DigitChecksumAndOptionalBlank() {
        assertTrue(InputValidator.validateOptionalIdCard("").isValid)
        assertTrue(InputValidator.validateOptionalIdCard("   ").isValid)
        // Standard test IDs with valid ISO 7064 MOD 11-2 checksum (numeric and 'X')
        assertTrue(InputValidator.validateOptionalIdCard("11010519491231002X").isValid)
        assertTrue(InputValidator.validateOptionalIdCard("11010519491231002x").isValid)
        assertTrue(InputValidator.validateOptionalIdCard("440524188001010014").isValid.not()) // year 1880 not 19/20
        assertTrue(InputValidator.validateOptionalIdCard("11010519900230001X") is ValidationResult.Error) // Feb 30 invalid
        assertTrue(InputValidator.validateOptionalIdCard("110105194912310029") is ValidationResult.Error) // bad checksum
        assertTrue(InputValidator.validateOptionalIdCard("12345") is ValidationResult.Error)

        assertEquals("未填写", InputValidator.maskIdCard(""))
        assertEquals("110105********002X", InputValidator.maskIdCard("11010519491231002x"))
    }

    @Test
    fun checkInWithIdCard_andPostCheckInEdit_persistsAndExportsCorrectly() = runTest {
        val buildingId = (repo.saveBuilding(name = "合同测试楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "301",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        // Invalid ID card rejected
        val invalidCheckIn = repo.checkIn(
            roomId = roomId,
            tenantName = "张三",
            tenantPhone = "13800138000",
            tenantIdCard = "110105194912310020",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        )
        assertTrue(invalidCheckIn is AppResult.Error)

        // Check in without ID card (optional), then supplement later via updateLeaseTenantInfo
        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "张三",
            tenantPhone = "13800138000",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data
        assertEquals("", db.leaseDao().getById(leaseId)!!.tenantIdCard)

        val updateRes = repo.updateLeaseTenantInfo(
            leaseId = leaseId,
            tenantName = "张三丰",
            tenantPhone = "13900139000",
            tenantIdCard = "11010519491231002x"
        )
        assertTrue(updateRes is AppResult.Success)
        val updated = db.leaseDao().getById(leaseId)!!
        assertEquals("张三丰", updated.tenantName)
        assertEquals("13900139000", updated.tenantPhone)
        assertEquals("11010519491231002X", updated.tenantIdCard)

        // Verify CSV export contains ID card header & value
        val csv = csvExporter.exportToString(exportCoordinator.collectSnapshot())
        assertTrue(csv.contains("身份证号"))
        assertTrue(csv.contains("11010519491231002X"))
    }

    @Test
    fun roomArchive_hidesFromVacancyRateWhilePreservingHistoricalFinancials() = runTest {
        val buildingId = (repo.saveBuilding(name = "归档测试楼") as AppResult.Success).data
        val room1 = (repo.saveRoom(
            buildingId = buildingId, roomNumber = "101",
            standardMonthlyRentCents = 2000_00L, defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data
        val room2 = (repo.saveRoom(
            buildingId = buildingId, roomNumber = "102",
            standardMonthlyRentCents = 2000_00L, defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        val lease1 = (repo.checkIn(
            roomId = room1, tenantName = "租客甲", tenantPhone = "13800138001",
            startDate = "2026-01-01", endDate = "2026-12-31",
            monthlyRentCents = 2000_00L, depositCents = 2000_00L
        ) as AppResult.Success).data
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 4)) is AppResult.Success)
        val bill1 = db.billDao().getByLeaseAndMonth(lease1, "2026-04")!!
        assertTrue(repo.recordPayment(bill1.id, 2000_00L, PaymentChannel.WECHAT) is AppResult.Success)

        // Active room cannot be archived
        assertTrue(repo.setRoomArchived(room1, true) is ValidationResult.Error)

        // Check out room1 -> now 2 vacant rooms (100% vacancy)
        assertTrue(
            repo.checkoutLease(
                leaseId = lease1, checkoutDate = "2026-04-10",
                checkoutWaterHundredths = 0L, checkoutElectricityHundredths = 0L
            ) is AppResult.Success
        )

        // Archive room1 -> only room2 remains in active count; historical revenue 2000.00 is preserved
        assertTrue(repo.setRoomArchived(room1, true) is ValidationResult.Valid)
        assertTrue(db.roomDao().getById(room1)!!.isArchived)

        val dashboard = repo.getDashboardSnapshot(YearMonth.of(2026, 4))
        assertEquals(1, dashboard.totalRooms)
        assertEquals(1, dashboard.vacantRooms)
        assertEquals(2000_00L, dashboard.monthCollectedCents)
        assertEquals(2000_00L, repo.getReportSnapshot(2026, "2026-04").totalCollectedCents)

        // Cannot check into an archived room
        assertTrue(
            repo.checkIn(
                roomId = room1, tenantName = "新租客", tenantPhone = "13800138002",
                startDate = "2026-04-15", endDate = "2026-12-31",
                monthlyRentCents = 2000_00L, depositCents = 2000_00L
            ) is AppResult.Error
        )

        // Restore room1 -> back to 2 active rooms and check-in works again
        assertTrue(repo.setRoomArchived(room1, false) is ValidationResult.Valid)
        assertFalse(db.roomDao().getById(room1)!!.isArchived)
        assertEquals(2, repo.getDashboardSnapshot(YearMonth.of(2026, 4)).totalRooms)
    }

    @Test
    fun cascadeDelete_historicalLeaseAndVacantRoomWithHistory_cleansAllChildRecords() = runTest {
        val buildingId = (repo.saveBuilding(name = "清理测试楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId, roomNumber = "501",
            standardMonthlyRentCents = 1800_00L, defaultDepositCents = 1800_00L,
            waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        val lease1 = (repo.checkIn(
            roomId = roomId, tenantName = "历史租客1", tenantPhone = "13800138001",
            startDate = "2026-01-01", endDate = "2026-06-30",
            monthlyRentCents = 1800_00L, depositCents = 1800_00L
        ) as AppResult.Success).data
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(lease1, roomId, 10_00L, 100_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)
        val bill1 = db.billDao().getByLeaseAndMonth(lease1, "2026-01")!!
        assertTrue(repo.recordPayment(bill1.id, 1800_00L, PaymentChannel.ALIPAY) is AppResult.Success)

        // Active lease cannot be deleted directly; active room cannot be force-deleted
        assertTrue(repo.deleteHistoricalLease(lease1) is ValidationResult.Error)
        assertTrue(repo.deleteRoom(roomId, forceDeleteHistory = true) is ValidationResult.Error)

        // Check out lease1 -> now lease1 can be deleted with cascade cleanup
        assertTrue(
            repo.checkoutLease(
                leaseId = lease1, checkoutDate = "2026-01-31",
                checkoutWaterHundredths = 10_00L, checkoutElectricityHundredths = 100_00L
            ) is AppResult.Success
        )
        assertTrue(repo.deleteHistoricalLease(lease1) is ValidationResult.Valid)
        assertNull(db.leaseDao().getById(lease1))
        assertTrue(db.billDao().getByLeaseId(lease1).isEmpty())
        assertTrue(db.meterReadingDao().getByLeaseId(lease1).isEmpty())
        assertTrue(db.paymentRecordDao().getByLeaseId(lease1).isEmpty())

        // Create second tenant + history + room expense -> checkout -> force delete room
        val lease2 = (repo.checkIn(
            roomId = roomId, tenantName = "历史租客2", tenantPhone = "13800138002",
            startDate = "2026-02-01", endDate = "2026-12-31",
            monthlyRentCents = 1800_00L, depositCents = 1800_00L
        ) as AppResult.Success).data
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)
        val expId = (repo.recordExpense(
            category = ExpenseCategory.REPAIR,
            amountCents = 120_00L,
            expenseDate = "2026-02-10",
            roomId = roomId,
            description = "修门"
        ) as AppResult.Success).data
        assertTrue(
            repo.checkoutLease(
                leaseId = lease2, checkoutDate = "2026-02-28",
                checkoutWaterHundredths = 0L, checkoutElectricityHundredths = 0L
            ) is AppResult.Success
        )

        // Non-force delete still protects by default; force delete succeeds & clears room ref on expense
        assertTrue(repo.deleteRoom(roomId, forceDeleteHistory = false) is ValidationResult.Error)
        assertTrue(repo.deleteRoom(roomId, forceDeleteHistory = true) is ValidationResult.Valid)
        assertNull(db.roomDao().getById(roomId))
        assertTrue(db.leaseDao().getAll().isEmpty())
        assertTrue(db.billDao().getAll().isEmpty())
        assertTrue(db.paymentRecordDao().getAll().isEmpty())
        val keptExpense = db.expenseRecordDao().getById(expId)
        assertNotNull(keptExpense)
        assertNull(keptExpense!!.roomId)
    }

    @Test
    fun backupRestore_supportsLegacyV1JsonWithoutNewFields_andV2RoundTrip() = runTest {
        // Real v1.0.0 payload JSON WITHOUT "isArchived" on rooms and WITHOUT "tenantIdCard" on leases
        val v1PayloadJson =
            """{"buildings":[{"id":1,"name":"老版本A栋","address":"老路1号","totalFloors":5,"notes":"","createdAt":1000,"updatedAt":1000}],"rooms":[{"id":1,"buildingId":1,"roomNumber":"101","floor":1,"standardMonthlyRentCents":150000,"defaultDepositCents":150000,"waterUnitPriceCents":500,"electricityUnitPriceCents":100,"internetFeeCents":0,"trashFeeCents":0,"propertyFeeCents":0,"sharedFeeCents":0,"otherFixedFeeCents":0,"notes":"","createdAt":1000,"updatedAt":1000}],"leases":[{"id":1,"roomId":1,"tenantName":"老租客","tenantPhone":"13800138000","startDate":"2026-01-01","endDate":"2026-12-31","paymentCycleMonths":1,"monthlyRentDay":5,"initialWaterHundredths":0,"initialElectricityHundredths":0,"monthlyRentCents":150000,"depositCents":150000,"status":"ACTIVE","checkoutDate":null,"checkoutWaterHundredths":null,"checkoutElectricityHundredths":null,"checkoutWaterFeeCents":null,"checkoutElectricityFeeCents":null,"checkoutUnpaidBillsCents":null,"checkoutDeductionCents":null,"checkoutDeductionNotes":null,"depositRefundCents":null,"createdAt":1000,"updatedAt":1000}],"meterReadings":[],"bills":[],"paymentRecords":[],"expenseRecords":[]}"""
        val v1Sha256 = ChecksumUtils.sha256Hex(v1PayloadJson.toByteArray(Charsets.UTF_8))
        val v1EnvelopeJson =
            """{"formatVersion":1,"schemaVersion":1,"appVersion":"1.0.0","exportedAt":2000,"sha256":"$v1Sha256","payload":$v1PayloadJson}"""

        // Tampered v1 backup MUST fail SHA-256
        val tamperedV1 = v1EnvelopeJson.replace("老租客", "篡改者")
        assertTrue(backupManager.restoreFromJson(tamperedV1) is AppResult.Error)

        // Genuine v1 backup restores cleanly with default v2 fields
        val v1Restore = backupManager.restoreFromJson(v1EnvelopeJson)
        assertTrue("Expected v1 backup restore success, got: $v1Restore", v1Restore is AppResult.Success)
        assertFalse(db.roomDao().getById(1L)!!.isArchived)
        assertEquals("", db.leaseDao().getById(1L)!!.tenantIdCard)

        // Update to v2 fields (ID card + archive after checkout) and verify v2 export -> restore round-trip
        assertTrue(
            repo.updateLeaseTenantInfo(1L, "老租客", "13800138000", "11010519491231002X") is AppResult.Success
        )
        assertTrue(repo.checkoutLease(1L, "2026-03-31", 0L, 0L) is AppResult.Success)
        assertTrue(repo.setRoomArchived(1L, true) is ValidationResult.Valid)

        val v2Json = (backupManager.exportBackupJson() as AppResult.Success).data
        db.clearAllTables()
        assertTrue(backupManager.restoreFromJson(v2Json) is AppResult.Success)
        assertTrue(db.roomDao().getById(1L)!!.isArchived)
        assertEquals("11010519491231002X", db.leaseDao().getById(1L)!!.tenantIdCard)
    }

    @Test
    fun roomMigration1To2_preservesExistingRowsAndAddsNewColumns() = runTest {
        val dbName = "test_migration_1_to_2.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v1 SQLite database matching schema v1
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 1
            sqlite.execSQL(
                """CREATE TABLE buildings (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL, address TEXT NOT NULL, totalFloors INTEGER NOT NULL,
                    notes TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL
                )"""
            )
            sqlite.execSQL("CREATE UNIQUE INDEX idx_buildings_name ON buildings(name)")
            sqlite.execSQL(
                """CREATE TABLE rooms (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    buildingId INTEGER NOT NULL, roomNumber TEXT NOT NULL, floor INTEGER NOT NULL,
                    standardMonthlyRentCents INTEGER NOT NULL, defaultDepositCents INTEGER NOT NULL,
                    waterUnitPriceCents INTEGER NOT NULL, electricityUnitPriceCents INTEGER NOT NULL,
                    internetFeeCents INTEGER NOT NULL, trashFeeCents INTEGER NOT NULL,
                    propertyFeeCents INTEGER NOT NULL, sharedFeeCents INTEGER NOT NULL,
                    otherFixedFeeCents INTEGER NOT NULL, notes TEXT NOT NULL,
                    createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                    FOREIGN KEY(buildingId) REFERENCES buildings(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                )"""
            )
            sqlite.execSQL("CREATE UNIQUE INDEX idx_rooms_building_number ON rooms(buildingId, roomNumber)")
            sqlite.execSQL("CREATE INDEX index_rooms_buildingId ON rooms(buildingId)")
            sqlite.execSQL(
                """CREATE TABLE leases (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    roomId INTEGER NOT NULL, tenantName TEXT NOT NULL, tenantPhone TEXT NOT NULL,
                    startDate TEXT NOT NULL, endDate TEXT NOT NULL, paymentCycleMonths INTEGER NOT NULL,
                    monthlyRentDay INTEGER NOT NULL, initialWaterHundredths INTEGER NOT NULL,
                    initialElectricityHundredths INTEGER NOT NULL, monthlyRentCents INTEGER NOT NULL,
                    depositCents INTEGER NOT NULL, status TEXT NOT NULL,
                    checkoutDate TEXT, checkoutWaterHundredths INTEGER, checkoutElectricityHundredths INTEGER,
                    checkoutWaterFeeCents INTEGER, checkoutElectricityFeeCents INTEGER,
                    checkoutUnpaidBillsCents INTEGER, checkoutDeductionCents INTEGER,
                    checkoutDeductionNotes TEXT, depositRefundCents INTEGER,
                    createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                    FOREIGN KEY(roomId) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                )"""
            )
            sqlite.execSQL("CREATE INDEX index_leases_roomId ON leases(roomId)")
            sqlite.execSQL("CREATE INDEX index_leases_status ON leases(status)")
            sqlite.execSQL(AppDatabase.CREATE_SINGLE_ACTIVE_LEASE_INDEX_SQL)
            sqlite.execSQL(
                """CREATE TABLE meter_readings (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    roomId INTEGER NOT NULL, leaseId INTEGER NOT NULL, billingMonth TEXT NOT NULL,
                    prevWaterHundredths INTEGER NOT NULL, currWaterHundredths INTEGER NOT NULL,
                    waterUsageHundredths INTEGER NOT NULL, waterUnitPriceCents INTEGER NOT NULL,
                    waterFeeCents INTEGER NOT NULL, prevElectricityHundredths INTEGER NOT NULL,
                    currElectricityHundredths INTEGER NOT NULL, electricityUsageHundredths INTEGER NOT NULL,
                    electricityUnitPriceCents INTEGER NOT NULL, electricityFeeCents INTEGER NOT NULL,
                    isWaterMeterReset INTEGER NOT NULL, isElectricityMeterReset INTEGER NOT NULL,
                    recordedAt INTEGER NOT NULL,
                    FOREIGN KEY(roomId) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(leaseId) REFERENCES leases(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                )"""
            )
            sqlite.execSQL("CREATE UNIQUE INDEX idx_meter_lease_month ON meter_readings(leaseId, billingMonth)")
            sqlite.execSQL("CREATE INDEX index_meter_readings_roomId ON meter_readings(roomId)")
            sqlite.execSQL("CREATE INDEX index_meter_readings_billingMonth ON meter_readings(billingMonth)")
            sqlite.execSQL(
                """CREATE TABLE bills (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    leaseId INTEGER NOT NULL, roomId INTEGER NOT NULL, buildingId INTEGER NOT NULL,
                    billingMonth TEXT NOT NULL, dueDate TEXT NOT NULL, rentCents INTEGER NOT NULL,
                    waterCents INTEGER NOT NULL, electricityCents INTEGER NOT NULL, fixedMiscCents INTEGER NOT NULL,
                    fixedMiscBreakdownJson TEXT NOT NULL, otherAdjustmentCents INTEGER NOT NULL,
                    totalAmountCents INTEGER NOT NULL, paidAmountCents INTEGER NOT NULL,
                    status TEXT NOT NULL, notes TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                    FOREIGN KEY(leaseId) REFERENCES leases(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(roomId) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(buildingId) REFERENCES buildings(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                )"""
            )
            sqlite.execSQL("CREATE UNIQUE INDEX idx_bills_lease_month ON bills(leaseId, billingMonth)")
            sqlite.execSQL("CREATE INDEX index_bills_roomId ON bills(roomId)")
            sqlite.execSQL("CREATE INDEX index_bills_buildingId ON bills(buildingId)")
            sqlite.execSQL("CREATE INDEX index_bills_billingMonth ON bills(billingMonth)")
            sqlite.execSQL("CREATE INDEX index_bills_status ON bills(status)")
            sqlite.execSQL(
                """CREATE TABLE payment_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    billId INTEGER NOT NULL, leaseId INTEGER NOT NULL, amountCents INTEGER NOT NULL,
                    channel TEXT NOT NULL, paidAt INTEGER NOT NULL, notes TEXT NOT NULL,
                    FOREIGN KEY(billId) REFERENCES bills(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(leaseId) REFERENCES leases(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                )"""
            )
            sqlite.execSQL("CREATE INDEX index_payment_records_billId ON payment_records(billId)")
            sqlite.execSQL("CREATE INDEX index_payment_records_leaseId ON payment_records(leaseId)")
            sqlite.execSQL("CREATE INDEX index_payment_records_paidAt ON payment_records(paidAt)")
            sqlite.execSQL(
                """CREATE TABLE expense_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    buildingId INTEGER, roomId INTEGER, category TEXT NOT NULL,
                    amountCents INTEGER NOT NULL, expenseDate TEXT NOT NULL,
                    description TEXT NOT NULL, createdAt INTEGER NOT NULL,
                    FOREIGN KEY(buildingId) REFERENCES buildings(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(roomId) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )"""
            )
            sqlite.execSQL("CREATE INDEX index_expense_records_buildingId ON expense_records(buildingId)")
            sqlite.execSQL("CREATE INDEX index_expense_records_roomId ON expense_records(roomId)")
            sqlite.execSQL("CREATE INDEX index_expense_records_expenseDate ON expense_records(expenseDate)")
            sqlite.execSQL("CREATE INDEX index_expense_records_category ON expense_records(category)")

            // Seed v1 rows
            sqlite.execSQL("INSERT INTO buildings VALUES (1, '旧版楼栋', '老街1号', 5, '', 1000, 1000)")
            sqlite.execSQL("INSERT INTO rooms VALUES (1, 1, '101', 1, 200000, 200000, 500, 100, 0, 0, 0, 0, 0, '', 1000, 1000)")
            sqlite.execSQL(
                """INSERT INTO leases VALUES (
                    1, 1, '迁移租客', '13800138000', '2026-01-01', '2026-12-31', 1, 5, 0, 0,
                    200000, 200000, 'ACTIVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1000, 1000
                )"""
            )
        }

        // Open with Room v2 + MIGRATION_1_2 -> verify seamless upgrade
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .addCallback(object : androidx.room.RoomDatabase.Callback() {
                override fun onOpen(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    super.onOpen(db)
                    db.execSQL(AppDatabase.CREATE_SINGLE_ACTIVE_LEASE_INDEX_SQL)
                }
            })
            .build()
        try {
            val room = migratedDb.roomDao().getById(1L)!!
            assertEquals("101", room.roomNumber)
            assertFalse(room.isArchived)

            val lease = migratedDb.leaseDao().getById(1L)!!
            assertEquals("迁移租客", lease.tenantName)
            assertEquals("", lease.tenantIdCard)

            // Verify writing new v2 columns works on migrated DB
            migratedDb.leaseDao().update(lease.copy(tenantIdCard = "11010519491231002X"))
            assertEquals("11010519491231002X", migratedDb.leaseDao().getById(1L)!!.tenantIdCard)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun bug12_deleteRoomA_doesNotLeakIsDeletedToRoomBOrRoomC() = runBlocking {
        val mainDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(mainDispatcher)
        try {
            val buildingId = (repo.saveBuilding(name = "导航回归楼") as AppResult.Success).data
            val roomA = (repo.saveRoom(
                buildingId = buildingId, roomNumber = "101",
                standardMonthlyRentCents = 1500_00L, defaultDepositCents = 1500_00L,
                waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
            ) as AppResult.Success).data
            val roomB = (repo.saveRoom(
                buildingId = buildingId, roomNumber = "102",
                standardMonthlyRentCents = 1500_00L, defaultDepositCents = 1500_00L,
                waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
            ) as AppResult.Success).data
            val roomC = (repo.saveRoom(
                buildingId = buildingId, roomNumber = "103",
                standardMonthlyRentCents = 1500_00L, defaultDepositCents = 1500_00L,
                waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
            ) as AppResult.Success).data

            // Put an active lease on roomA to verify failed delete does NOT trigger isDeleted
            val leaseA = (repo.checkIn(
                roomId = roomA, tenantName = "在租租客", tenantPhone = "13800138001",
                startDate = "2026-01-01", endDate = "2026-12-31",
                monthlyRentCents = 1500_00L, depositCents = 1500_00L
            ) as AppResult.Success).data

            val viewModel = PropertiesViewModel(
                repository = repo,
                clockProvider = clock,
                checkoutSettlementEngine = CheckoutSettlementEngine(MeterBillingEngine())
            )

            // Collect roomA detail until loaded
            val detailAFlow = viewModel.observeRoomDetail(roomA)
            val loadedA = withTimeout(5_000L) { detailAFlow.first { it.room?.id == roomA } }
            assertFalse(loadedA.isDeleted)

            // Attempt delete while active -> fails with feedback, must NOT emit isDeleted = true
            viewModel.deleteRoom(roomA, forceDeleteHistory = true)
            val failedDeleteState = withTimeout(5_000L) {
                detailAFlow.first { it.feedbackMessage?.contains("退房") == true }
            }
            assertFalse(failedDeleteState.isDeleted)
            viewModel.clearFeedback()

            // Attempt delete non-existent room -> fails, must NOT emit isDeleted = true
            viewModel.deleteRoom(99999L, forceDeleteHistory = false)
            val missingDeleteState = withTimeout(5_000L) {
                detailAFlow.first { it.feedbackMessage?.contains("不存在") == true }
            }
            assertFalse(missingDeleteState.isDeleted)
            viewModel.clearFeedback()

            // Check out roomA and force-delete roomA -> roomA emits isDeleted = true
            assertTrue(repo.checkoutLease(leaseA, "2026-04-10", 0L, 0L) is AppResult.Success)
            viewModel.deleteRoom(roomA, forceDeleteHistory = true)
            val deletedAState = withTimeout(5_000L) { detailAFlow.first { it.isDeleted } }
            assertTrue("Deleted room A should signal isDeleted=true", deletedAState.isDeleted)

            viewModel.consumeRoomDeleted(roomA)
            val consumedAState = withTimeout(5_000L) { detailAFlow.first { !it.isDeleted } }
            assertFalse("Consuming deletion event should clear isDeleted", consumedAState.isDeleted)

            // Open roomB on the SAME ViewModel instance -> roomB MUST NOT inherit roomA's isDeleted=true!
            val detailBFlow = viewModel.observeRoomDetail(roomB)
            val loadedB = withTimeout(5_000L) { detailBFlow.first { it.room?.id == roomB } }
            assertFalse("Room B must not be bounced back by Room A deletion", loadedB.isDeleted)
            assertEquals(roomB, loadedB.room?.id)

            // Delete roomB -> emits isDeleted = true for roomB (even without manual consume, opening C resets it)
            viewModel.deleteRoom(roomB, forceDeleteHistory = false)
            val deletedBState = withTimeout(5_000L) { detailBFlow.first { it.isDeleted } }
            assertTrue("Deleted room B should signal isDeleted=true", deletedBState.isDeleted)

            // Open roomC on the SAME ViewModel -> stays open with isDeleted = false
            val detailCFlow = viewModel.observeRoomDetail(roomC)
            val loadedC = withTimeout(5_000L) { detailCFlow.first { it.room?.id == roomC } }
            assertFalse("Room C must not be bounced back by Room B deletion", loadedC.isDeleted)
            assertEquals(roomC, loadedC.room?.id)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun bug13_csvProtectsNumericAndXEnding18DigitIdCards_andXlsxKeepsInlineStr() = runTest {
        val buildingId = (repo.saveBuilding(name = "身份证导出楼") as AppResult.Success).data
        val room1 = (repo.saveRoom(
            buildingId = buildingId, roomNumber = "201",
            standardMonthlyRentCents = 2000_00L, defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data
        val room2 = (repo.saveRoom(
            buildingId = buildingId, roomNumber = "202",
            standardMonthlyRentCents = 2200_00L, defaultDepositCents = 2200_00L,
            waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        // Numeric-ending valid 18-digit ID (110105199001010010) and X-ending valid 18-digit ID (11010519491231002X)
        val numericId = "110105199001010010"
        val xId = "11010519491231002X"
        assertTrue(InputValidator.validateOptionalIdCard(numericId).isValid)
        assertTrue(InputValidator.validateOptionalIdCard(xId).isValid)

        val l1 = (repo.checkIn(
            roomId = room1, tenantName = "纯数字证件租客", tenantPhone = "13800138010",
            tenantIdCard = numericId, startDate = "2026-01-01", endDate = "2026-12-31",
            monthlyRentCents = 2000_00L, depositCents = 2000_00L
        ) as AppResult.Success).data
        val l2 = (repo.checkIn(
            roomId = room2, tenantName = "末位X证件租客", tenantPhone = "13800138020",
            tenantIdCard = xId, startDate = "2026-01-01", endDate = "2026-12-31",
            monthlyRentCents = 2200_00L, depositCents = 2200_00L
        ) as AppResult.Success).data

        val snapshot = exportCoordinator.collectSnapshot()
        val csv = csvExporter.exportToString(snapshot)

        // CSV must wrap 18-digit ID cards with RFC-4180 Excel/WPS text-preserving literal ("=""...""")
        // so Excel/WPS does NOT convert 110105199001010010 to scientific notation or lose last 3 digits!
        assertTrue(
            "Numeric-ending 18-digit ID must be spreadsheet-text protected in CSV, got:\n$csv",
            csv.contains("\"=\"\"$numericId\"\"\"")
        )
        assertTrue(
            "X-ending 18-digit ID must also be spreadsheet-text protected in CSV, got:\n$csv",
            csv.contains("\"=\"\"$xId\"\"\"")
        )
        // Must NOT appear as an unprotected bare numeric CSV field
        assertFalse(csv.contains(",$numericId,"))
        // Monetary amounts remain plain unquoted numeric fields
        assertTrue(csv.contains(",2000.00,"))
        // Database values stay plain 18-digit strings
        assertEquals(numericId, db.leaseDao().getById(l1)!!.tenantIdCard)
        assertEquals(xId, db.leaseDao().getById(l2)!!.tenantIdCard)

        // XLSX keeps clean inlineStr text cells without '=' formula wrapper
        val xlsxBytes = XlsxExporter().exportToBytes(snapshot)
        var leaseSheetXml = ""
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "xl/worksheets/sheet4.xml") {
                    leaseSheetXml = zis.readBytes().toString(Charsets.UTF_8)
                    break
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertTrue(leaseSheetXml.contains("""t="inlineStr"><is><t xml:space="preserve">$numericId</t></is>"""))
        assertTrue(leaseSheetXml.contains("""t="inlineStr"><is><t xml:space="preserve">$xId</t></is>"""))
        assertFalse(leaseSheetXml.contains("""="$numericId""""))

        // Non-ID / malicious formula string passed to formatSpreadsheetTextCell MUST still be neutralized
        assertEquals("'=SUM(A1:A2)", csvExporter.formatSpreadsheetTextCell("=SUM(A1:A2)"))
        assertEquals("'=1+1", csvExporter.formatSpreadsheetTextCell("=1+1"))
        assertEquals("", csvExporter.formatSpreadsheetTextCell("   "))
    }
}
