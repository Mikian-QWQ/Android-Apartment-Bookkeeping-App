package com.aptledger.app.challenge

import android.content.Context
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
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.ValidationResult
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.service.DashboardCalculator
import com.aptledger.app.domain.service.MeterBillingEngine
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.service.RoomStatusResolver
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.export.XlsxExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
 * Regression test suite covering BUG-01 through BUG-08 from BUG_REVIEW.md.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BugReviewRegressionTest {

    private class FixedClock(
        private val instant: Instant = Instant.parse("2026-04-10T04:00:00Z"),
        private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    ) : ClockProvider {
        override fun today(): LocalDate = instant.atZone(zone).toLocalDate()
        override fun currentMonth(): YearMonth = YearMonth.from(today())
        override fun nowMillis(): Long = instant.toEpochMilli()
        override fun zoneId(): ZoneId = zone
    }

    @OptIn(ExperimentalSerializationApi::class)
    private val canonicalJson = Json {
        encodeDefaults = true
        explicitNulls = true
    }

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var clock: FixedClock
    private lateinit var meterEngine: MeterBillingEngine
    private lateinit var checkoutEngine: CheckoutSettlementEngine
    private lateinit var reportAggregator: ReportAggregator
    private lateinit var repo: ApartmentRepository
    private lateinit var backupManager: BackupManager
    private lateinit var exportCoordinator: ExportCoordinator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.buildInMemory(context)
        clock = FixedClock()
        val roomStatusResolver = RoomStatusResolver()
        meterEngine = MeterBillingEngine()
        val dashboardCalculator = DashboardCalculator(roomStatusResolver)
        checkoutEngine = CheckoutSettlementEngine(meterEngine)
        reportAggregator = ReportAggregator()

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
            appVersion = "1.0.0"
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
            csvExporter = CsvExporter(),
            xlsxExporter = XlsxExporter(),
            clockProvider = clock
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    // -------------------------------------------------------------------------
    // BUG-01: Modifying historical meter readings cascades to subsequent months
    // -------------------------------------------------------------------------

    @Test
    fun bug01_editHistoricalMeter_recalculatesSubsequentReadingAndUnpaidBill() = runTest {
        val (roomId, leaseId) = createBasicActiveLease(
            initialWater = 100_00L,
            initialElec = 100_00L,
            waterPrice = 5_00L,
            elecPrice = 1_00L
        )

        // Jan: 100 -> 120 (water 20 * 5 = 100), elec 100 -> 150 (50 * 1 = 50)
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 120_00L, 150_00L))
            ) is AppResult.Success
        )
        // Feb: 120 -> 150 (water 30 * 5 = 150), elec 150 -> 200 (50 * 1 = 50)
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(BatchMeterEntryInput(leaseId, roomId, 150_00L, 200_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)

        // Edit Jan water 120 -> 130 (water +50 yuan in Jan, -50 yuan in Feb)
        val editRes = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(BatchMeterEntryInput(leaseId, roomId, 130_00L, 150_00L))
        )
        assertTrue(editRes is AppResult.Success)

        val janReading = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        val febReading = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(130_00L, janReading.currWaterHundredths)
        assertEquals(30_00L, janReading.waterUsageHundredths)
        assertEquals(150_00L, janReading.waterFeeCents)

        assertEquals(130_00L, febReading.prevWaterHundredths)
        assertEquals(150_00L, febReading.currWaterHundredths)
        assertEquals(20_00L, febReading.waterUsageHundredths)
        assertEquals(100_00L, febReading.waterFeeCents)

        val janBill = db.billDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        val febBill = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(150_00L, janBill.waterCents)
        assertEquals(2000_00L + 150_00L + 50_00L, janBill.totalAmountCents)
        assertEquals(100_00L, febBill.waterCents)
        assertEquals(2000_00L + 100_00L + 50_00L, febBill.totalAmountCents)
    }

    @Test
    fun bug01_editHistoricalMeter_rollsBackOnDownstreamConflictOrPaidBill() = runTest {
        val (roomId, leaseId) = createBasicActiveLease(initialWater = 100_00L, initialElec = 100_00L)

        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 120_00L, 150_00L))
            ) is AppResult.Success
        )
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(BatchMeterEntryInput(leaseId, roomId, 150_00L, 200_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)

        // 1. Setting Jan water to 160 > Feb curr 150 (without Feb reset) must fail atomically
        val rollbackConflict = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(BatchMeterEntryInput(leaseId, roomId, 160_00L, 150_00L))
        )
        assertTrue(rollbackConflict is AppResult.Error)
        // Jan must remain untouched at 120
        assertEquals(120_00L, db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!.currWaterHundredths)

        // 2. Partial payment on Feb bill locks Feb utility fees -> editing Jan water must fail without partial update
        val febBill = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertTrue(repo.recordPayment(febBill.id, 500_00L, PaymentChannel.WECHAT) is AppResult.Success)

        val lockedConflict = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(BatchMeterEntryInput(leaseId, roomId, 130_00L, 150_00L))
        )
        assertTrue(lockedConflict is AppResult.Error)
        assertEquals(120_00L, db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!.currWaterHundredths)
        assertEquals(500_00L, db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!.paidAmountCents)
    }

    @Test
    fun bug01_editHistoricalMeter_preservesMeterResetDownstreamEvenWhenPaid() = runTest {
        val (roomId, leaseId) = createBasicActiveLease(initialWater = 100_00L, initialElec = 100_00L)

        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 120_00L, 150_00L))
            ) is AppResult.Success
        )
        // Feb had a water meter reset -> water usage = 15.00 regardless of Jan currWater
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(
                    BatchMeterEntryInput(
                        leaseId = leaseId,
                        roomId = roomId,
                        currWaterHundredths = 15_00L,
                        currElectricityHundredths = 200_00L,
                        isWaterMeterReset = true,
                        isElectricityMeterReset = false
                    )
                )
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)
        val febBill = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertTrue(repo.recordPayment(febBill.id, febBill.totalAmountCents, PaymentChannel.ALIPAY) is AppResult.Success)

        // Changing Jan water (not elec) does NOT change Feb fees because Feb water was reset
        val res = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(BatchMeterEntryInput(leaseId, roomId, 130_00L, 150_00L))
        )
        assertTrue(res is AppResult.Success)
        val febReading = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(130_00L, febReading.prevWaterHundredths)
        assertEquals(15_00L, febReading.waterUsageHundredths)
        assertEquals(febBill.totalAmountCents, db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!.paidAmountCents)
    }

    // -------------------------------------------------------------------------
    // BUG-02: Checkout date rejects / truncates post-checkout readings & bills
    // -------------------------------------------------------------------------

    @Test
    fun bug02_checkoutBeforePostCheckoutReadingsOrBills_isBlockedConsistently() = runTest {
        val (roomId, leaseId) = createBasicActiveLease(initialWater = 10_00L, initialElec = 100_00L)

        // Create March and April meter readings + bills
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 3),
                listOf(BatchMeterEntryInput(leaseId, roomId, 20_00L, 200_00L))
            ) is AppResult.Success
        )
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 4),
                listOf(BatchMeterEntryInput(leaseId, roomId, 35_00L, 350_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 3)) is AppResult.Success)
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 4)) is AppResult.Success)

        // Both previewCheckout and checkoutLease on 2026-03-31 must fail due to 2026-04 records
        val previewErr = repo.previewCheckout(
            leaseId = leaseId,
            checkoutDate = "2026-03-31",
            checkoutWaterHundredths = 22_00L,
            checkoutElectricityHundredths = 220_00L
        )
        assertTrue(previewErr is AppResult.Error)
        assertTrue((previewErr as AppResult.Error).message.contains("2026-04"))

        val commitErr = repo.checkoutLease(
            leaseId = leaseId,
            checkoutDate = "2026-03-31",
            checkoutWaterHundredths = 22_00L,
            checkoutElectricityHundredths = 220_00L
        )
        assertTrue(commitErr is AppResult.Error)
        assertEquals(LeaseStatus.ACTIVE, db.leaseDao().getById(leaseId)!!.status)
        assertEquals(0L, db.billDao().getByLeaseAndMonth(leaseId, "2026-04")!!.paidAmountCents)

        // Paying the April bill still blocks checking out on 2026-03-31
        val aprilBill = db.billDao().getByLeaseAndMonth(leaseId, "2026-04")!!
        assertTrue(repo.recordPayment(aprilBill.id, aprilBill.totalAmountCents, PaymentChannel.WECHAT) is AppResult.Success)
        val paidConflict = repo.previewCheckout(
            leaseId = leaseId,
            checkoutDate = "2026-03-31",
            checkoutWaterHundredths = 22_00L,
            checkoutElectricityHundredths = 220_00L
        )
        assertTrue(paidConflict is AppResult.Error)

        // Adjusting checkoutDate to 2026-04-30 succeeds and preview == commit
        val validPreview = repo.previewCheckout(
            leaseId = leaseId,
            checkoutDate = "2026-04-30",
            checkoutWaterHundredths = 40_00L,
            checkoutElectricityHundredths = 400_00L
        )
        assertTrue(validPreview is AppResult.Success)
        val validCommit = repo.checkoutLease(
            leaseId = leaseId,
            checkoutDate = "2026-04-30",
            checkoutWaterHundredths = 40_00L,
            checkoutElectricityHundredths = 400_00L
        )
        assertTrue(validCommit is AppResult.Success)
        assertEquals(
            (validPreview as AppResult.Success).data.depositRefundCents,
            (validCommit as AppResult.Success).data.depositRefundCents
        )
    }

    // -------------------------------------------------------------------------
    // BUG-03: New lease cannot overlap prior checked-out lease occupancy period
    // -------------------------------------------------------------------------

    @Test
    fun bug03_checkInRejectsOverlapWithCheckoutDate_allowsSameDay_andPreventsDuplicateMonthBill() = runTest {
        val (roomId, lease1Id) = createBasicActiveLease(
            startDate = "2026-01-01",
            endDate = "2026-12-31"
        )
        // Generate March bill for lease 1 and check out on 2026-03-10
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 3)) is AppResult.Success)
        assertTrue(
            repo.checkoutLease(
                leaseId = lease1Id,
                checkoutDate = "2026-03-10",
                checkoutWaterHundredths = 10_00L,
                checkoutElectricityHundredths = 100_00L
            ) is AppResult.Success
        )

        // Start date before actual checkoutDate (2026-03-10) -> rejected
        val overlapBefore = repo.checkIn(
            roomId = roomId,
            tenantName = "李四",
            tenantPhone = "13900139000",
            startDate = "2026-03-01",
            endDate = "2026-12-31",
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        )
        assertTrue(overlapBefore is AppResult.Error)

        val overlapDayBefore = repo.checkIn(
            roomId = roomId,
            tenantName = "李四",
            tenantPhone = "13900139000",
            startDate = "2026-03-09",
            endDate = "2026-12-31",
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        )
        assertTrue(overlapDayBefore is AppResult.Error)

        // Same-day turnover (2026-03-10) -> allowed
        val sameDayCheckIn = repo.checkIn(
            roomId = roomId,
            tenantName = "李四",
            tenantPhone = "13900139000",
            startDate = "2026-03-10",
            endDate = "2026-12-31",
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        )
        assertTrue(sameDayCheckIn is AppResult.Success)
        val lease2Id = (sameDayCheckIn as AppResult.Success).data

        // Generating 2026-03 bills must NOT silently create a duplicate March bill for room 301
        val marchGen = repo.generateMonthlyBills(YearMonth.of(2026, 3))
        assertTrue(marchGen is AppResult.Success)
        assertEquals(0, (marchGen as AppResult.Success).data.createdCount)
        assertEquals(1, db.billDao().getByMonth("2026-03").size)

        // April bill generates normally for lease 2
        val aprilGen = repo.generateMonthlyBills(YearMonth.of(2026, 4))
        assertTrue(aprilGen is AppResult.Success)
        assertEquals(1, (aprilGen as AppResult.Success).data.createdCount)
        assertNotNull(db.billDao().getByLeaseAndMonth(lease2Id, "2026-04"))
    }

    // -------------------------------------------------------------------------
    // BUG-04: Prevent moving rooms with history & safe delete building checks
    // -------------------------------------------------------------------------

    @Test
    fun bug04_roomWithHistoryCannotChangeBuilding_andReferencedBuildingCannotBeDeleted() = runTest {
        val bA = (repo.saveBuilding(name = "楼栋A") as AppResult.Success).data
        val bB = (repo.saveBuilding(name = "楼栋B") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = bA,
            roomNumber = "101",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        // Clean room (no history) CAN move from A to B and back to A
        val cleanMove = repo.saveRoom(
            id = roomId,
            buildingId = bB,
            roomNumber = "101",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        )
        assertTrue(cleanMove is AppResult.Success)
        assertTrue(
            repo.saveRoom(
                id = roomId,
                buildingId = bA,
                roomNumber = "101",
                standardMonthlyRentCents = 2000_00L,
                defaultDepositCents = 2000_00L,
                waterUnitPriceCents = 5_00L,
                electricityUnitPriceCents = 1_00L
            ) is AppResult.Success
        )

        // Once room has lease & bill, moving to bB must be rejected
        assertTrue(
            repo.checkIn(
                roomId = roomId,
                tenantName = "张三",
                tenantPhone = "13800138000",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                monthlyRentCents = 2000_00L,
                depositCents = 2000_00L
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 3)) is AppResult.Success)

        val blockedMove = repo.saveRoom(
            id = roomId,
            buildingId = bB,
            roomNumber = "101",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        )
        assertTrue(blockedMove is AppResult.Error)

        // Building B has no rooms, but once an expense references Building B, deleting B must fail gracefully
        val expId = (repo.recordExpense(
            category = ExpenseCategory.REPAIR,
            amountCents = 100_00L,
            expenseDate = "2026-03-10",
            buildingId = bB,
            description = "外墙维修"
        ) as AppResult.Success).data
        val blockedDelB = repo.deleteBuilding(bB)
        assertTrue(blockedDelB is ValidationResult.Error)

        // After deleting expense, Building B can be deleted
        assertTrue(repo.deleteExpense(expId) is ValidationResult.Valid)
        assertTrue(repo.deleteBuilding(bB) is ValidationResult.Valid)
    }

    // -------------------------------------------------------------------------
    // BUG-05: Zero-amount bills auto-settle as PAID consistently across all paths
    // -------------------------------------------------------------------------

    @Test
    fun bug05_zeroAmountBills_autoSettleOnCreateAdjustAndRefreshWithoutFakePayments() = runTest {
        val buildingId = (repo.saveBuilding(name = "零元测试楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "201",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        // Quarterly lease: Jan = 6000 rent, Feb = 0 rent, 0 misc
        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "季付租客",
            tenantPhone = "13800138001",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            paymentCycleMonths = 3,
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data

        // 1. Create 0-yuan bill in Feb (no meter yet) -> immediately PAID, 0 payment records
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)
        val febBill0 = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(0L, febBill0.totalAmountCents)
        assertEquals(0L, febBill0.paidAmountCents)
        assertEquals(BillStatus.PAID, febBill0.status)
        assertTrue(db.paymentRecordDao().getByBillId(febBill0.id).isEmpty())

        // 2. When Feb meter readings arrive later (+10 tons = 50.00), auto-settled 0-yuan bill refreshes to UNPAID
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(BatchMeterEntryInput(leaseId, roomId, 10_00L, 0L))
            ) is AppResult.Success
        )
        val febBillAfterMeter = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(50_00L, febBillAfterMeter.totalAmountCents)
        assertEquals(BillStatus.UNPAID, febBillAfterMeter.status)

        // 3. Adjusting unpaid bill down to 0 -> becomes PAID with no 0-yuan payment record
        assertTrue(
            repo.updateBillAdjustment(
                billId = febBillAfterMeter.id,
                otherAdjustmentCents = -50_00L,
                notes = "全额减免"
            ) is AppResult.Success
        )
        val febBillAfterAdj = db.billDao().getById(febBillAfterMeter.id)!!
        assertEquals(0L, febBillAfterAdj.totalAmountCents)
        assertEquals(BillStatus.PAID, febBillAfterAdj.status)
        assertTrue(db.paymentRecordDao().getByBillId(febBillAfterAdj.id).isEmpty())

        // Dashboard/Report unpaid is 0
        val report = repo.getReportSnapshot(2026, "2026-02")
        assertEquals(0L, report.totalUnpaidCents)
    }

    // -------------------------------------------------------------------------
    // BUG-06: Backup restore validates cross-entity & payment consistency
    // -------------------------------------------------------------------------

    @Test
    fun bug06_restoreRejectsCrossEntityMismatchesAndAllowsLegacyZeroYuanUnpaidBill() = runTest {
        val now = clock.nowMillis()
        val b1 = BuildingEntity(id = 1L, name = "A栋", createdAt = now, updatedAt = now)
        val b2 = BuildingEntity(id = 2L, name = "B栋", createdAt = now, updatedAt = now)
        val r1 = RoomEntity(
            id = 1L, buildingId = 1L, roomNumber = "101", floor = 1,
            standardMonthlyRentCents = 1000_00L, defaultDepositCents = 1000_00L,
            waterUnitPriceCents = 5_00L, electricityUnitPriceCents = 1_00L,
            createdAt = now, updatedAt = now
        )
        val r2 = r1.copy(id = 2L, buildingId = 2L, roomNumber = "201")
        val l1 = LeaseEntity(
            id = 1L, roomId = 1L, tenantName = "甲", tenantPhone = "13800000001",
            startDate = "2026-01-01", endDate = "2026-12-31",
            monthlyRentCents = 1000_00L, depositCents = 1000_00L,
            status = LeaseStatus.ACTIVE, createdAt = now, updatedAt = now
        )
        val l2 = l1.copy(id = 2L, roomId = 2L, tenantName = "乙", tenantPhone = "13800000002")
        val validBill1 = BillEntity(
            id = 1L, leaseId = 1L, roomId = 1L, buildingId = 1L,
            billingMonth = "2026-03", dueDate = "2026-03-05",
            rentCents = 1000_00L, waterCents = 0L, electricityCents = 0L, fixedMiscCents = 0L,
            fixedMiscBreakdownJson = "{}", otherAdjustmentCents = 0L,
            totalAmountCents = 1000_00L, paidAmountCents = 500_00L,
            status = BillStatus.PARTIAL, notes = "", createdAt = now, updatedAt = now
        )
        val validPay1 = PaymentRecordEntity(
            id = 1L, billId = 1L, leaseId = 1L, amountCents = 500_00L,
            channel = PaymentChannel.WECHAT, paidAt = now, notes = ""
        )

        val basePayload = BackupPayload(
            buildings = listOf(b1.toDto(), b2.toDto()),
            rooms = listOf(r1.toDto(), r2.toDto()),
            leases = listOf(l1.toDto(), l2.toDto()),
            bills = listOf(validBill1.toDto()),
            paymentRecords = listOf(validPay1.toDto())
        )

        // 1. Cross-lease payment (payment.leaseId = 2, bill.leaseId = 1) -> REJECTED
        val crossLeasePay = basePayload.copy(
            paymentRecords = listOf(validPay1.copy(leaseId = 2L).toDto())
        )
        assertTrue(backupManager.restoreFromJson(signPayload(crossLeasePay)) is AppResult.Error)

        // 2. Cross-room meter reading (meter.roomId = 2, lease.roomId = 1) -> REJECTED
        val crossRoomMeter = basePayload.copy(
            meterReadings = listOf(
                MeterReadingEntity(
                    id = 1L, roomId = 2L, leaseId = 1L, billingMonth = "2026-03",
                    prevWaterHundredths = 0L, currWaterHundredths = 10_00L, waterUsageHundredths = 10_00L,
                    waterUnitPriceCents = 5_00L, waterFeeCents = 50_00L,
                    prevElectricityHundredths = 0L, currElectricityHundredths = 0L, electricityUsageHundredths = 0L,
                    electricityUnitPriceCents = 1_00L, electricityFeeCents = 0L, recordedAt = now
                ).toDto()
            )
        )
        assertTrue(backupManager.restoreFromJson(signPayload(crossRoomMeter)) is AppResult.Error)

        // 3. Cross-room bill (bill.roomId = 2, lease.roomId = 1) -> REJECTED
        val crossRoomBill = basePayload.copy(
            bills = listOf(validBill1.copy(roomId = 2L, buildingId = 2L).toDto())
        )
        assertTrue(backupManager.restoreFromJson(signPayload(crossRoomBill)) is AppResult.Error)

        // 3b. Bill referencing nonexistent building -> REJECTED
        val missingBuildingBill = basePayload.copy(
            bills = listOf(validBill1.copy(buildingId = 999L).toDto())
        )
        assertTrue(backupManager.restoreFromJson(signPayload(missingBuildingBill)) is AppResult.Error)

        // 4. Paid amount mismatch with payment sum -> REJECTED
        val paidSumMismatch = basePayload.copy(
            paymentRecords = listOf(validPay1.copy(amountCents = 400_00L).toDto())
        )
        assertTrue(backupManager.restoreFromJson(signPayload(paidSumMismatch)) is AppResult.Error)

        // 5. Status contradicts paid amount (paid = 500 < 1000, status = PAID) -> REJECTED
        val statusMismatch = basePayload.copy(
            bills = listOf(validBill1.copy(status = BillStatus.PAID).toDto())
        )
        assertTrue(backupManager.restoreFromJson(signPayload(statusMismatch)) is AppResult.Error)

        // 6. Expense referencing nonexistent room or building -> REJECTED
        val missingBuildingExpense = basePayload.copy(
            expenseRecords = listOf(
                ExpenseRecordEntity(
                    id = 1L, buildingId = 999L, roomId = 1L, category = ExpenseCategory.REPAIR,
                    amountCents = 100_00L, expenseDate = "2026-03-10", description = "维修", createdAt = now
                ).toDto()
            )
        )
        assertTrue(backupManager.restoreFromJson(signPayload(missingBuildingExpense)) is AppResult.Error)

        // 7. Legacy v1 backup with 0-yuan bill stored as UNPAID -> compatibly restored & normalized to PAID
        val legacyZeroBill = validBill1.copy(
            id = 2L,
            leaseId = 2L,
            roomId = 2L,
            buildingId = 2L,
            rentCents = 0L,
            totalAmountCents = 0L,
            paidAmountCents = 0L,
            status = BillStatus.UNPAID
        )
        val legacyPayload = basePayload.copy(
            bills = listOf(validBill1.toDto(), legacyZeroBill.toDto())
        )
        val legacyRestore = backupManager.restoreFromJson(signPayload(legacyPayload))
        assertTrue(legacyRestore is AppResult.Success)
        assertEquals(BillStatus.PAID, db.billDao().getById(2L)!!.status)
    }

    // -------------------------------------------------------------------------
    // BUG-07: Backup & Export snapshots remain transactionally consistent under concurrent writes
    // -------------------------------------------------------------------------

    @Test
    fun bug07_concurrentPaymentsDuringBackupAndExport_alwaysProduceConsistentSnapshots() = runBlocking {
        val (roomId, leaseId) = createBasicActiveLease()
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 3)) is AppResult.Success)
        val bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-03")!!

        val writer = async(Dispatchers.IO) {
            repeat(20) {
                repo.recordPayment(bill.id, 100_00L, PaymentChannel.WECHAT, "并发收款$it")
            }
        }
        val backupReader = async(Dispatchers.IO) {
            repeat(20) {
                val res = backupManager.exportBackupJson()
                assertTrue(res is AppResult.Success)
                val json = (res as AppResult.Success).data
                // inspectBackup verifies SHA-256 + bill.paidAmountCents == sum(payments) + status match
                val inspect = backupManager.inspectBackup(json)
                assertTrue("Snapshot inconsistent: $inspect", inspect is AppResult.Success)
            }
        }
        val exportReader = async(Dispatchers.IO) {
            repeat(20) {
                val snapshot = exportCoordinator.collectSnapshot()
                val paymentsByBill = snapshot.payments.groupBy { it.billId }
                    .mapValues { (_, list) -> list.sumOf { it.amountCents } }
                for (b in snapshot.bills) {
                    assertEquals(paymentsByBill[b.id] ?: 0L, b.paidAmountCents)
                }
            }
        }

        awaitAll(writer, backupReader, exportReader)
        assertEquals(BillStatus.PAID, db.billDao().getById(bill.id)!!.status)
    }

    // -------------------------------------------------------------------------
    // BUG-09: Target month paid/partial bill blocks meter fee change atomically
    // -------------------------------------------------------------------------

    @Test
    fun bug09_targetMonthPaidOrPartialBill_blocksMeterFeeChangeAndRollsBackWholeBatch() = runTest {
        val (room1Id, lease1Id) = createBasicActiveLease(initialWater = 100_00L, initialElec = 100_00L)
        val (room2Id, lease2Id) = createBasicActiveLease(initialWater = 100_00L, initialElec = 100_00L)

        // Save Jan readings & generate Jan bills for both rooms
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(
                    BatchMeterEntryInput(lease1Id, room1Id, 120_00L, 150_00L),
                    BatchMeterEntryInput(lease2Id, room2Id, 110_00L, 120_00L)
                )
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)
        val bill1 = db.billDao().getByLeaseAndMonth(lease1Id, "2026-01")!!
        val bill2 = db.billDao().getByLeaseAndMonth(lease2Id, "2026-01")!!

        // Partial payment on room1's Jan bill -> locks room1's Jan utility fees
        assertTrue(repo.recordPayment(bill1.id, 500_00L, PaymentChannel.WECHAT) is AppResult.Success)

        // Batch edit changing room2 (unpaid) AND room1 (partial, water fee changes) -> MUST fail & roll back BOTH
        val partialConflict = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(
                BatchMeterEntryInput(lease2Id, room2Id, 115_00L, 125_00L),
                BatchMeterEntryInput(lease1Id, room1Id, 130_00L, 150_00L)
            )
        )
        assertTrue("Expected error when modifying target month with PARTIAL bill", partialConflict is AppResult.Error)
        // Room 1 and Room 2 must remain untouched
        assertEquals(120_00L, db.meterReadingDao().getByLeaseAndMonth(lease1Id, "2026-01")!!.currWaterHundredths)
        assertEquals(110_00L, db.meterReadingDao().getByLeaseAndMonth(lease2Id, "2026-01")!!.currWaterHundredths)
        assertEquals(bill1.waterCents, db.billDao().getById(bill1.id)!!.waterCents)
        assertEquals(bill2.waterCents, db.billDao().getById(bill2.id)!!.waterCents)

        // Pay room1 in full -> PAID bill must also reject fee-changing meter edits
        val remaining = bill1.totalAmountCents - 500_00L
        assertTrue(repo.recordPayment(bill1.id, remaining, PaymentChannel.ALIPAY) is AppResult.Success)
        val paidConflict = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(BatchMeterEntryInput(lease1Id, room1Id, 125_00L, 150_00L))
        )
        assertTrue("Expected error when modifying target month with PAID bill", paidConflict is AppResult.Error)
        assertEquals(120_00L, db.meterReadingDao().getByLeaseAndMonth(lease1Id, "2026-01")!!.currWaterHundredths)
    }

    @Test
    fun bug09_targetMonthPaidBill_allowsMeterResetWhenUtilityFeesUnchanged() = runTest {
        val (roomId, leaseId) = createBasicActiveLease(initialWater = 100_00L, initialElec = 100_00L)
        // Water usage = 20 tons (fee 100.00), Elec usage = 50 kWh (fee 50.00)
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 120_00L, 150_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)
        val bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        assertTrue(repo.recordPayment(bill.id, bill.totalAmountCents, PaymentChannel.WECHAT) is AppResult.Success)

        // Switch to meter reset with currWater = 20.00 -> usage is still 20.00, fee is still 100.00 -> allowed
        val resetSameFee = repo.saveBatchMeterReadings(
            YearMonth.of(2026, 1),
            listOf(
                BatchMeterEntryInput(
                    leaseId = leaseId,
                    roomId = roomId,
                    currWaterHundredths = 20_00L,
                    currElectricityHundredths = 150_00L,
                    isWaterMeterReset = true,
                    isElectricityMeterReset = false
                )
            )
        )
        assertTrue(resetSameFee is AppResult.Success)
        val updatedReading = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        assertTrue(updatedReading.isWaterMeterReset)
        assertEquals(100_00L, updatedReading.waterFeeCents)
        assertEquals(bill.totalAmountCents, db.billDao().getById(bill.id)!!.paidAmountCents)
    }

    // -------------------------------------------------------------------------
    // BUG-10: Editing existing historical reading preserves historical unit prices
    // -------------------------------------------------------------------------

    @Test
    fun bug10_editHistoricalTargetMeter_preservesHistoricalPricesOnSaveAndPreview() = runTest {
        val buildingId = (repo.saveBuilding(name = "调价测试楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "401",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data
        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "调价租客",
            tenantPhone = "13800138009",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            initialWaterHundredths = 100_00L,
            initialElectricityHundredths = 100_00L,
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data

        // Save Jan at water=5.00, elec=1.00 & generate Jan bill
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 120_00L, 150_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)

        // 1. Raise ONLY water price to 6.00 -> Jan preview & re-save must preserve water=5.00
        assertTrue(
            repo.saveRoom(
                id = roomId,
                buildingId = buildingId,
                roomNumber = "401",
                standardMonthlyRentCents = 2000_00L,
                defaultDepositCents = 2000_00L,
                waterUnitPriceCents = 6_00L,
                electricityUnitPriceCents = 1_00L
            ) is AppResult.Success
        )
        val janRowAfterWaterRaise = repo.getBatchMeterRows(YearMonth.of(2026, 1)).single()
        assertEquals(5_00L, janRowAfterWaterRaise.waterUnitPriceCents)
        assertEquals(1_00L, janRowAfterWaterRaise.electricityUnitPriceCents)
        val febRowPreview = repo.getBatchMeterRows(YearMonth.of(2026, 2)).single()
        assertEquals(6_00L, febRowPreview.waterUnitPriceCents)

        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 130_00L, 150_00L))
            ) is AppResult.Success
        )
        val janAfterWaterEdit = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        assertEquals(5_00L, janAfterWaterEdit.waterUnitPriceCents)
        assertEquals(150_00L, janAfterWaterEdit.waterFeeCents) // 30 * 5.00, NOT 30 * 6.00

        // 2. Raise ONLY electricity price to 1.50 -> Jan re-save must preserve elec=1.00
        assertTrue(
            repo.saveRoom(
                id = roomId,
                buildingId = buildingId,
                roomNumber = "401",
                standardMonthlyRentCents = 2000_00L,
                defaultDepositCents = 2000_00L,
                waterUnitPriceCents = 6_00L,
                electricityUnitPriceCents = 1_50L
            ) is AppResult.Success
        )
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 130_00L, 160_00L))
            ) is AppResult.Success
        )
        val janAfterElecEdit = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        assertEquals(1_00L, janAfterElecEdit.electricityUnitPriceCents)
        assertEquals(60_00L, janAfterElecEdit.electricityFeeCents) // 60 * 1.00, NOT 60 * 1.50

        // 3. Raise BOTH water (7.00) & elec (2.00) -> Jan keeps 5.00/1.00, new Feb uses 7.00/2.00
        assertTrue(
            repo.saveRoom(
                id = roomId,
                buildingId = buildingId,
                roomNumber = "401",
                standardMonthlyRentCents = 2000_00L,
                defaultDepositCents = 2000_00L,
                waterUnitPriceCents = 7_00L,
                electricityUnitPriceCents = 2_00L
            ) is AppResult.Success
        )
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, 135_00L, 170_00L))
            ) is AppResult.Success
        )
        val janAfterBoth = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        assertEquals(5_00L, janAfterBoth.waterUnitPriceCents)
        assertEquals(1_00L, janAfterBoth.electricityUnitPriceCents)
        assertEquals(175_00L, janAfterBoth.waterFeeCents) // 35 * 5.00
        assertEquals(70_00L, janAfterBoth.electricityFeeCents) // 70 * 1.00

        // Brand-new Feb reading uses currently effective room prices (7.00 / 2.00)
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(BatchMeterEntryInput(leaseId, roomId, 145_00L, 190_00L))
            ) is AppResult.Success
        )
        val febNew = db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(7_00L, febNew.waterUnitPriceCents)
        assertEquals(2_00L, febNew.electricityUnitPriceCents)
        assertEquals(70_00L, febNew.waterFeeCents) // 10 * 7.00
        assertEquals(40_00L, febNew.electricityFeeCents) // 20 * 2.00
    }

    // -------------------------------------------------------------------------
    // BUG-11: Legacy cross-building historical data round-trips backup/restore
    // -------------------------------------------------------------------------

    @Test
    fun bug11_legacyCrossBuildingRoomBillsAndExpenses_roundTripBackupAndPreserveReports() = runTest {
        val now = clock.nowMillis()
        // Simulate an upgraded legacy DB where Room 1 moved from Building A (1) to Building B (2),
        // while historical Bill 1 and Expense 1 still hold Building A (1) as point-in-time snapshots.
        db.buildingDao().insert(BuildingEntity(id = 1L, name = "原楼栋A", createdAt = now, updatedAt = now))
        db.buildingDao().insert(BuildingEntity(id = 2L, name = "新楼栋B", createdAt = now, updatedAt = now))
        db.roomDao().insert(
            RoomEntity(
                id = 1L,
                buildingId = 2L, // Currently in Building B
                roomNumber = "101",
                floor = 1,
                standardMonthlyRentCents = 1000_00L,
                defaultDepositCents = 1000_00L,
                waterUnitPriceCents = 5_00L,
                electricityUnitPriceCents = 1_00L,
                createdAt = now,
                updatedAt = now
            )
        )
        db.leaseDao().insert(
            LeaseEntity(
                id = 1L,
                roomId = 1L,
                tenantName = "老租客",
                tenantPhone = "13800138011",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                monthlyRentCents = 1000_00L,
                depositCents = 1000_00L,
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
                buildingId = 1L, // Historical Building A snapshot
                billingMonth = "2026-02",
                dueDate = "2026-02-05",
                rentCents = 1000_00L,
                waterCents = 0L,
                electricityCents = 0L,
                fixedMiscCents = 0L,
                fixedMiscBreakdownJson = "{}",
                otherAdjustmentCents = 0L,
                totalAmountCents = 1000_00L,
                paidAmountCents = 1000_00L,
                status = BillStatus.PAID,
                notes = "迁移前账单",
                createdAt = now,
                updatedAt = now
            )
        )
        db.paymentRecordDao().insert(
            PaymentRecordEntity(
                id = 1L,
                billId = 1L,
                leaseId = 1L,
                amountCents = 1000_00L,
                channel = PaymentChannel.WECHAT,
                paidAt = now,
                notes = "迁移前收款"
            )
        )
        db.expenseRecordDao().insert(
            ExpenseRecordEntity(
                id = 1L,
                buildingId = 1L, // Historical Building A snapshot
                roomId = 1L,
                category = ExpenseCategory.REPAIR,
                amountCents = 200_00L,
                expenseDate = "2026-02-10",
                description = "迁移前维修",
                createdAt = now
            )
        )
        db.billDao().insert(
            BillEntity(
                id = 2L,
                leaseId = 1L,
                roomId = 1L,
                buildingId = 2L, // Post-move Building B bill
                billingMonth = "2026-03",
                dueDate = "2026-03-05",
                rentCents = 1000_00L,
                waterCents = 0L,
                electricityCents = 0L,
                fixedMiscCents = 0L,
                fixedMiscBreakdownJson = "{}",
                otherAdjustmentCents = 0L,
                totalAmountCents = 1000_00L,
                paidAmountCents = 0L,
                status = BillStatus.UNPAID,
                notes = "迁移后账单",
                createdAt = now,
                updatedAt = now
            )
        )

        val reportBefore = repo.getReportSnapshot(2026, null)

        // Export from upgraded legacy DB -> inspect -> wipe -> restore must all succeed
        val exported = backupManager.exportBackupJson()
        assertTrue(exported is AppResult.Success)
        val backupJson = (exported as AppResult.Success).data

        val inspected = backupManager.inspectBackup(backupJson)
        assertTrue("Upgraded DB export must pass inspectBackup: $inspected", inspected is AppResult.Success)
        val summary = (inspected as AppResult.Success).data
        assertEquals(1, summary.legacyCrossBuildingBillCount)
        assertEquals(1, summary.legacyCrossBuildingExpenseCount)

        // Wipe DB and restore
        db.clearAllTables()
        val restored = backupManager.restoreFromJson(backupJson)
        assertTrue("Upgraded DB export must restore cleanly: $restored", restored is AppResult.Success)

        // Historical building attribution & per-building reports must remain identical (no silent mutation)
        assertEquals(1L, db.billDao().getById(1L)!!.buildingId)
        assertEquals(2L, db.billDao().getById(2L)!!.buildingId)
        assertEquals(1L, db.expenseRecordDao().getById(1L)!!.buildingId)

        val reportAfter = repo.getReportSnapshot(2026, null)
        assertEquals(reportBefore.buildingRows, reportAfter.buildingRows)

        // Old Building A is still protected against deletion after restore
        assertTrue(repo.deleteBuilding(1L) is ValidationResult.Error)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private suspend fun createBasicActiveLease(
        startDate: String = "2026-01-01",
        endDate: String = "2026-12-31",
        initialWater: Long = 10_00L,
        initialElec: Long = 100_00L,
        waterPrice: Long = 5_00L,
        elecPrice: Long = 1_00L
    ): Pair<Long, Long> {
        val buildingId = (repo.saveBuilding(name = "测试公寓_${System.nanoTime()}") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "301",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = waterPrice,
            electricityUnitPriceCents = elecPrice
        ) as AppResult.Success).data
        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "张三",
            tenantPhone = "13800138000",
            startDate = startDate,
            endDate = endDate,
            initialWaterHundredths = initialWater,
            initialElectricityHundredths = initialElec,
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data
        return roomId to leaseId
    }

    private fun signPayload(payload: BackupPayload): String {
        val canonicalPayload = canonicalJson.encodeToString(BackupPayload.serializer(), payload)
        val sha256 = ChecksumUtils.sha256Hex(canonicalPayload.toByteArray(Charsets.UTF_8))
        val envelope = BackupEnvelope(
            formatVersion = BackupManager.CURRENT_FORMAT_VERSION,
            schemaVersion = AppDatabase.CURRENT_DB_VERSION,
            appVersion = "1.0.0",
            exportedAt = clock.nowMillis(),
            sha256 = sha256,
            payload = payload
        )
        return canonicalJson.encodeToString(BackupEnvelope.serializer(), envelope)
    }
}
