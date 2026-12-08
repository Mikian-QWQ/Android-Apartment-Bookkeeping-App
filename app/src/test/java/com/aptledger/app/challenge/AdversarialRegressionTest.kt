package com.aptledger.app.challenge

import android.content.Context
import android.graphics.Bitmap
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
import com.aptledger.app.domain.model.AlertType
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.MonthlyReportRow
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.service.DashboardCalculator
import com.aptledger.app.domain.service.MeterBillingEngine
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.service.RoomStatusResolver
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.export.ExportSnapshot
import com.aptledger.app.export.XlsxExporter
import com.aptledger.app.share.BillImageGenerator
import com.aptledger.app.share.BillTextFormatter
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
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.zip.ZipInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdversarialRegressionTest {

    private class MutableClockProvider(
        private var currentDate: LocalDate = LocalDate.of(2026, 1, 1),
        private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    ) : ClockProvider {
        fun setDate(date: LocalDate) {
            currentDate = date
        }

        fun setDate(year: Int, month: Int, day: Int) {
            currentDate = LocalDate.of(year, month, day)
        }

        override fun today(): LocalDate = currentDate
        override fun currentMonth(): YearMonth = YearMonth.from(currentDate)
        override fun nowMillis(): Long = currentDate.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        override fun zoneId(): ZoneId = zone
    }

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var clock: MutableClockProvider
    private lateinit var roomStatusResolver: RoomStatusResolver
    private lateinit var meterBillingEngine: MeterBillingEngine
    private lateinit var dashboardCalculator: DashboardCalculator
    private lateinit var checkoutSettlementEngine: CheckoutSettlementEngine
    private lateinit var reportAggregator: ReportAggregator
    private lateinit var repo: ApartmentRepository
    private lateinit var csvExporter: CsvExporter
    private lateinit var xlsxExporter: XlsxExporter
    private lateinit var exportCoordinator: ExportCoordinator
    private lateinit var backupManager: BackupManager
    private lateinit var billImageGenerator: BillImageGenerator
    private lateinit var billTextFormatter: BillTextFormatter

    @OptIn(ExperimentalSerializationApi::class)
    private val canonicalJson = Json {
        encodeDefaults = true
        explicitNulls = true
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.buildInMemory(context)
        clock = MutableClockProvider(LocalDate.of(2024, 2, 1))
        roomStatusResolver = RoomStatusResolver()
        meterBillingEngine = MeterBillingEngine()
        dashboardCalculator = DashboardCalculator(roomStatusResolver)
        checkoutSettlementEngine = CheckoutSettlementEngine(meterBillingEngine)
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
            meterBillingEngine = meterBillingEngine,
            dashboardCalculator = dashboardCalculator,
            checkoutSettlementEngine = checkoutSettlementEngine,
            reportAggregator = reportAggregator
        )

        csvExporter = CsvExporter()
        xlsxExporter = XlsxExporter()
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
            xlsxExporter = xlsxExporter,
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

        billImageGenerator = BillImageGenerator(context = context, clockProvider = clock)
        billTextFormatter = BillTextFormatter()
    }

    @After
    fun tearDown() {
        db.close()
    }

    // -------------------------------------------------------------------------
    // 1. Boundary & Calendar Edge Cases
    // -------------------------------------------------------------------------

    @Test
    fun day31MonthlyRentDay_clampsAcrossLeapFebNonLeapFebAnd30DayMonth_andExactDueSoonOverdueBoundaries() = runTest {
        clock.setDate(2024, 1, 15)
        val buildingId = (repo.saveBuilding(name = "日历边界楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "3101",
            floor = 3,
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L
        ) as AppResult.Success).data

        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "边界租客",
            tenantPhone = "13800138031",
            startDate = "2024-01-01",
            endDate = "2027-12-31",
            paymentCycleMonths = 1,
            monthlyRentDay = 31,
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data

        // --- A. Leap year Feb 2024 -> clamped to 2024-02-29 ---
        clock.setDate(2024, 2, 23) // dueDate - 6 (before unbilled due-soon window)
        var statusBeforeBill = resolveSingleRoomStatus(roomId)
        assertFalse(statusBeforeBill.hasUnbilledRentDueSoon)
        assertEquals(RoomStatus.RENTED, statusBeforeBill.primaryStatus)

        clock.setDate(2024, 2, 24) // dueDate - 5 (exact unbilled due-soon boundary)
        statusBeforeBill = resolveSingleRoomStatus(roomId)
        assertTrue(statusBeforeBill.hasUnbilledRentDueSoon)

        val feb2024Gen = (repo.generateMonthlyBills(YearMonth.of(2024, 2)) as AppResult.Success).data
        assertEquals(1, feb2024Gen.createdCount)
        val feb2024Bill = db.billDao().getByLeaseAndMonth(leaseId, "2024-02")!!
        assertEquals("2024-02-29", feb2024Bill.dueDate)

        // dueDate - 6: outside 5-day due-soon window
        clock.setDate(2024, 2, 23)
        var status = resolveSingleRoomStatus(roomId)
        assertFalse(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.RENTED, status.primaryStatus)

        // dueDate - 5: exact start of 5-day due-soon window
        clock.setDate(2024, 2, 24)
        status = resolveSingleRoomStatus(roomId)
        assertTrue(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)
        assertEquals(5L, repo.getDashboardSnapshot(YearMonth.of(2024, 2)).alerts.single { it.type == AlertType.DUE_SOON_RENT }.daysValue)

        // dueDate (2024-02-29): still due-soon, NOT overdue
        clock.setDate(2024, 2, 29)
        status = resolveSingleRoomStatus(roomId)
        assertTrue(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)
        assertEquals(0L, repo.getDashboardSnapshot(YearMonth.of(2024, 2)).alerts.single { it.type == AlertType.DUE_SOON_RENT }.daysValue)

        // dueDate + 1 (2024-03-01): exact transition to overdue
        clock.setDate(2024, 3, 1)
        status = resolveSingleRoomStatus(roomId)
        assertFalse(status.isDueSoon)
        assertTrue(status.isOverdue)
        assertEquals(1L, status.overdueDays)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)
        assertEquals(1L, repo.getDashboardSnapshot(YearMonth.of(2024, 3)).alerts.single { it.type == AlertType.OVERDUE_RENT }.daysValue)

        assertTrue(repo.recordPayment(feb2024Bill.id, feb2024Bill.totalAmountCents, PaymentChannel.WECHAT) is AppResult.Success)

        // --- B. Non-leap Feb 2025 -> clamped to 2025-02-28 ---
        clock.setDate(2025, 2, 22) // dueDate - 6
        assertFalse(resolveSingleRoomStatus(roomId).hasUnbilledRentDueSoon)
        clock.setDate(2025, 2, 23) // dueDate - 5
        assertTrue(resolveSingleRoomStatus(roomId).hasUnbilledRentDueSoon)

        assertTrue(repo.generateMonthlyBills(YearMonth.of(2025, 2)) is AppResult.Success)
        val feb2025Bill = db.billDao().getByLeaseAndMonth(leaseId, "2025-02")!!
        assertEquals("2025-02-28", feb2025Bill.dueDate)

        clock.setDate(2025, 2, 22)
        assertEquals(RoomStatus.RENTED, resolveSingleRoomStatus(roomId).primaryStatus)

        clock.setDate(2025, 2, 23) // dueDate - 5
        status = resolveSingleRoomStatus(roomId)
        assertTrue(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)

        clock.setDate(2025, 2, 28) // dueDate
        status = resolveSingleRoomStatus(roomId)
        assertTrue(status.isDueSoon)
        assertFalse(status.isOverdue)

        clock.setDate(2025, 3, 1) // dueDate + 1
        status = resolveSingleRoomStatus(roomId)
        assertFalse(status.isDueSoon)
        assertTrue(status.isOverdue)
        assertEquals(1L, status.overdueDays)

        assertTrue(repo.recordPayment(feb2025Bill.id, feb2025Bill.totalAmountCents, PaymentChannel.CASH) is AppResult.Success)

        // --- C. 30-day April 2026 -> clamped to 2026-04-30 ---
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 4)) is AppResult.Success)
        val apr2026Bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-04")!!
        assertEquals("2026-04-30", apr2026Bill.dueDate)

        clock.setDate(2026, 4, 24) // dueDate - 6
        status = resolveSingleRoomStatus(roomId)
        assertFalse(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.RENTED, status.primaryStatus)

        clock.setDate(2026, 4, 25) // dueDate - 5
        status = resolveSingleRoomStatus(roomId)
        assertTrue(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)

        clock.setDate(2026, 4, 30) // dueDate
        status = resolveSingleRoomStatus(roomId)
        assertTrue(status.isDueSoon)
        assertFalse(status.isOverdue)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)

        clock.setDate(2026, 5, 1) // dueDate + 1
        status = resolveSingleRoomStatus(roomId)
        assertFalse(status.isDueSoon)
        assertTrue(status.isOverdue)
        assertEquals(1L, status.overdueDays)
        assertEquals(RoomStatus.PENDING_RENT, status.primaryStatus)
    }

    @Test
    fun holdoverActiveLease_pastEndDate_flagsExpiringSoonAndPendingRentWithoutMaskingOverdue_andBillsCleanly() = runTest {
        clock.setDate(2025, 6, 1)
        val buildingId = (repo.saveBuilding(name = "超期滞留楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "404",
            floor = 4,
            standardMonthlyRentCents = 1800_00L,
            defaultDepositCents = 1800_00L,
            waterUnitPriceCents = 4_00L,
            electricityUnitPriceCents = 80L,
            internetFeeCents = 50_00L
        ) as AppResult.Success).data

        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "滞留租客",
            tenantPhone = "13900139404",
            startDate = "2025-06-01",
            endDate = "2026-03-15",
            paymentCycleMonths = 1,
            monthlyRentDay = 5,
            monthlyRentCents = 1800_00L,
            depositCents = 1800_00L
        ) as AppResult.Success).data

        // Advance to 2026-04-10 (26 days past endDate, lease still ACTIVE)
        clock.setDate(2026, 4, 10)

        // Holdover active lease must still be billed cleanly
        val genRes = (repo.generateMonthlyBills(YearMonth.of(2026, 4)) as AppResult.Success).data
        assertEquals(1, genRes.createdCount)
        val aprBill = db.billDao().getByLeaseAndMonth(leaseId, "2026-04")!!
        assertEquals("2026-04-05", aprBill.dueDate)
        assertEquals(1850_00L, aprBill.totalAmountCents)

        // Both EXPIRING_SOON and OVERDUE / PENDING_RENT must be preserved without masking
        val roomStatus = resolveSingleRoomStatus(roomId)
        assertEquals(RoomStatus.PENDING_RENT, roomStatus.primaryStatus)
        assertTrue(roomStatus.isOverdue)
        assertEquals(5L, roomStatus.overdueDays)
        assertTrue(roomStatus.isExpiringSoon)
        assertEquals(-26L, roomStatus.daysUntilLeaseEnd)

        val dashboard = repo.getDashboardSnapshot(YearMonth.of(2026, 4))
        val overdueAlert = dashboard.alerts.firstOrNull { it.type == AlertType.OVERDUE_RENT }
        val expiringAlert = dashboard.alerts.firstOrNull { it.type == AlertType.LEASE_EXPIRING_SOON }
        assertNotNull(overdueAlert)
        assertNotNull(expiringAlert)
        assertEquals(5L, overdueAlert!!.daysValue)
        assertEquals(1850_00L, overdueAlert.amountCents)
        assertEquals(-26L, expiringAlert!!.daysValue)

        // Once overdue bill is paid, primaryStatus drops to EXPIRING_SOON (still active past endDate)
        assertTrue(repo.recordPayment(aprBill.id, aprBill.totalAmountCents, PaymentChannel.ALIPAY) is AppResult.Success)
        val afterPayStatus = resolveSingleRoomStatus(roomId)
        assertFalse(afterPayStatus.isOverdue)
        assertTrue(afterPayStatus.isExpiringSoon)
        assertEquals(RoomStatus.EXPIRING_SOON, afterPayStatus.primaryStatus)
    }

    @Test
    fun multiMonthPaymentCycle3_billsMonths0To3_charges3xRentOnMonths0And3_andZeroRentOnMonths1And2() = runTest {
        clock.setDate(2026, 1, 10)
        val buildingId = (repo.saveBuilding(name = "季付楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "501",
            floor = 5,
            standardMonthlyRentCents = 1500_00L,
            defaultDepositCents = 3000_00L,
            waterUnitPriceCents = 4_00L,
            electricityUnitPriceCents = 1_00L,
            internetFeeCents = 60_00L,
            trashFeeCents = 20_00L
        ) as AppResult.Success).data

        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "季付租客",
            tenantPhone = "13700137501",
            startDate = "2026-01-10",
            endDate = "2026-12-31",
            paymentCycleMonths = 3,
            monthlyRentDay = 10,
            initialWaterHundredths = 10_00L,
            initialElectricityHundredths = 100_00L,
            monthlyRentCents = 1500_00L,
            depositCents = 3000_00L
        ) as AppResult.Success).data

        // Month 0 (2026-01): 3 * 1500 = 4500 rent + 20 water (5t*4) + 20 elec (20kwh*1) + 80 misc = 4620
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 15_00L, currElectricityHundredths = 120_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)
        val m0Bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        assertEquals(4500_00L, m0Bill.rentCents)
        assertEquals(20_00L, m0Bill.waterCents)
        assertEquals(20_00L, m0Bill.electricityCents)
        assertEquals(80_00L, m0Bill.fixedMiscCents)
        assertEquals(4620_00L, m0Bill.totalAmountCents)

        // Month 1 (2026-02): 0 rent + 12 water (3t*4) + 10 elec (10kwh*1) + 80 misc = 102
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 18_00L, currElectricityHundredths = 130_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)
        val m1Bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        assertEquals(0L, m1Bill.rentCents)
        assertEquals(12_00L, m1Bill.waterCents)
        assertEquals(10_00L, m1Bill.electricityCents)
        assertEquals(80_00L, m1Bill.fixedMiscCents)
        assertEquals(102_00L, m1Bill.totalAmountCents)

        // Month 2 (2026-03): 0 rent + 8 water (2t*4) + 10 elec (10kwh*1) + 80 misc = 98
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 3),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 20_00L, currElectricityHundredths = 140_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 3)) is AppResult.Success)
        val m2Bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-03")!!
        assertEquals(0L, m2Bill.rentCents)
        assertEquals(8_00L, m2Bill.waterCents)
        assertEquals(10_00L, m2Bill.electricityCents)
        assertEquals(80_00L, m2Bill.fixedMiscCents)
        assertEquals(98_00L, m2Bill.totalAmountCents)

        // Month 3 (2026-04): 3 * 1500 = 4500 rent + 20 water (5t*4) + 20 elec (20kwh*1) + 80 misc = 4620
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 4),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 25_00L, currElectricityHundredths = 160_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 4)) is AppResult.Success)
        val m3Bill = db.billDao().getByLeaseAndMonth(leaseId, "2026-04")!!
        assertEquals(4500_00L, m3Bill.rentCents)
        assertEquals(20_00L, m3Bill.waterCents)
        assertEquals(20_00L, m3Bill.electricityCents)
        assertEquals(80_00L, m3Bill.fixedMiscCents)
        assertEquals(4620_00L, m3Bill.totalAmountCents)
    }

    // -------------------------------------------------------------------------
    // 2. Financial & Checkout Cash-Basis Reconciliation
    // -------------------------------------------------------------------------

    @Test
    fun partialPaymentBlocksSilentOverwrite_unpaidRefreshesPreservingAdjustmentAndNotes_andCheckoutPlusPostCheckoutReconcilesCashBasis() = runTest {
        clock.setDate(2026, 1, 5)
        val buildingId = (repo.saveBuilding(name = "对账楼") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "601",
            floor = 6,
            standardMonthlyRentCents = 1500_00L,
            defaultDepositCents = 2500_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L,
            internetFeeCents = 50_00L
        ) as AppResult.Success).data

        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "对账租客",
            tenantPhone = "13600136601",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            paymentCycleMonths = 1,
            monthlyRentDay = 5,
            initialWaterHundredths = 10_00L,
            initialElectricityHundredths = 100_00L,
            monthlyRentCents = 1500_00L,
            depositCents = 2500_00L
        ) as AppResult.Success).data

        // 1. 2026-01 meter + bill -> adjust -> meter update on UNPAID -> verify preserved adjustment/notes
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 20_00L, currElectricityHundredths = 200_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 1)) is AppResult.Success)
        val janBillInitial = db.billDao().getByLeaseAndMonth(leaseId, "2026-01")!!
        // 1500 rent + 50 water (10t*5) + 100 elec (100*1) + 50 internet = 1700
        assertEquals(1700_00L, janBillInitial.totalAmountCents)

        assertTrue(repo.updateBillAdjustment(janBillInitial.id, -100_00L, "首月优惠100") is AppResult.Success)
        assertEquals(1600_00L, db.billDao().getById(janBillInitial.id)!!.totalAmountCents)

        // Update meter on UNPAID bill: water 20 -> 22 (+2t = +10.00), adjustment & notes MUST survive
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 22_00L, currElectricityHundredths = 200_00L))
            ) is AppResult.Success
        )
        val janBillRefreshed = db.billDao().getById(janBillInitial.id)!!
        assertEquals(60_00L, janBillRefreshed.waterCents)
        assertEquals(-100_00L, janBillRefreshed.otherAdjustmentCents)
        assertEquals("首月优惠100", janBillRefreshed.notes)
        assertEquals(1610_00L, janBillRefreshed.totalAmountCents)

        // 2. Partial payment via WECHAT on 2026-01-15 -> bill becomes PARTIAL (610 / 1610, remaining 1000)
        clock.setDate(2026, 1, 15)
        assertTrue(repo.recordPayment(janBillRefreshed.id, 610_00L, PaymentChannel.WECHAT, "微信部分收款") is AppResult.Success)
        val janBillPartial = db.billDao().getById(janBillRefreshed.id)!!
        assertEquals(BillStatus.PARTIAL, janBillPartial.status)
        assertEquals(610_00L, janBillPartial.paidAmountCents)

        // Update meter reading AFTER partial payment (water -> 30.00) and also invoke overwriteUnpaid = true:
        // BUG-09: fee-changing meter edits on a PARTIAL bill MUST be rejected so reading and bill stay consistent,
        // and overwriteUnpaid = true MUST NOT silently overwrite the PARTIAL bill!
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 1),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 30_00L, currElectricityHundredths = 200_00L))
            ) is AppResult.Error
        )
        assertEquals(22_00L, db.meterReadingDao().getByLeaseAndMonth(leaseId, "2026-01")!!.currWaterHundredths)
        val regenJan = (repo.generateMonthlyBills(YearMonth.of(2026, 1), overwriteUnpaid = true) as AppResult.Success).data
        assertEquals(1, regenJan.skippedExistingCount)
        assertEquals(0, regenJan.updatedUnpaidCount)

        val janAfterAttemptedOverwrite = db.billDao().getById(janBillRefreshed.id)!!
        assertEquals(BillStatus.PARTIAL, janAfterAttemptedOverwrite.status)
        assertEquals(60_00L, janAfterAttemptedOverwrite.waterCents)
        assertEquals(1610_00L, janAfterAttemptedOverwrite.totalAmountCents)
        assertEquals(610_00L, janAfterAttemptedOverwrite.paidAmountCents)

        // 3. 2026-02 meter + UNPAID bill -> adjustment -> meter update preserves adjustment & notes
        clock.setDate(2026, 2, 5)
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                // prior reading for 2026-01 remains 22_00L water, 200_00L elec (+10t water, +100kwh elec)
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 32_00L, currElectricityHundredths = 300_00L))
            ) is AppResult.Success
        )
        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 2)) is AppResult.Success)
        val febBill0 = db.billDao().getByLeaseAndMonth(leaseId, "2026-02")!!
        // 1500 + 50 + 100 + 50 = 1700
        assertEquals(1700_00L, febBill0.totalAmountCents)

        assertTrue(repo.updateBillAdjustment(febBill0.id, 50_00L, "增配书桌费") is AppResult.Success)
        // Update 2026-02 meter on UNPAID bill: water 32 -> 37 (+5t -> water 75.00), total = 1700 + 25 + 50 = 1775
        assertTrue(
            repo.saveBatchMeterReadings(
                YearMonth.of(2026, 2),
                listOf(BatchMeterEntryInput(leaseId, roomId, currWaterHundredths = 37_00L, currElectricityHundredths = 300_00L))
            ) is AppResult.Success
        )
        val febBillRefreshed = db.billDao().getById(febBill0.id)!!
        assertEquals(BillStatus.UNPAID, febBillRefreshed.status)
        assertEquals(75_00L, febBillRefreshed.waterCents)
        assertEquals(50_00L, febBillRefreshed.otherAdjustmentCents)
        assertEquals("增配书桌费", febBillRefreshed.notes)
        assertEquals(1775_00L, febBillRefreshed.totalAmountCents)

        // 4. Checkout on 2026-03-05: deposit = 2500.00
        // Final utilities: water 37 -> 42 (5t * 5 = 25.00), elec 300 -> 350 (50kwh * 1 = 50.00)
        // Deductions: 225.00 + 200.00 = 425.00 -> total checkout fees = 500.00
        // depositRemainingForBills = 2500 - 500 = 2000.00
        // Oldest unpaid bills: Jan (1000.00 remaining) -> fully PAID; Feb (1775.00 remaining) -> 1000.00 PARTIAL, 775.00 left
        clock.setDate(2026, 3, 5)
        val checkoutPreview = (repo.checkoutLease(
            leaseId = leaseId,
            checkoutDate = "2026-03-05",
            checkoutWaterHundredths = 42_00L,
            checkoutElectricityHundredths = 350_00L,
            deductions = listOf(
                DeductionItem("保洁费", 225_00L),
                DeductionItem("墙面修补", 200_00L)
            ),
            remarks = "押金不足部分需补缴"
        ) as AppResult.Success).data

        assertEquals(2000_00L, checkoutPreview.depositRemainingForBillsCents)
        assertEquals(-775_00L, checkoutPreview.depositRefundCents)

        val janAfterCheckout = db.billDao().getById(janBillRefreshed.id)!!
        val febAfterCheckout = db.billDao().getById(febBillRefreshed.id)!!
        assertEquals(BillStatus.PAID, janAfterCheckout.status)
        assertEquals(1610_00L, janAfterCheckout.paidAmountCents)
        assertEquals(BillStatus.PARTIAL, febAfterCheckout.status)
        assertEquals(1000_00L, febAfterCheckout.paidAmountCents)

        // Verify room is VACANT after checkout, while arrears still reflect 775.00
        assertEquals(RoomStatus.VACANT, resolveSingleRoomStatus(roomId).primaryStatus)
        assertEquals(775_00L, repo.getDashboardSnapshot(YearMonth.of(2026, 3)).totalArrearsCents)

        // 5. Post-checkout collection of remaining 775.00 via CASH on 2026-03-10
        clock.setDate(2026, 3, 10)
        assertTrue(repo.recordPayment(febAfterCheckout.id, 775_00L, PaymentChannel.CASH, "退房后补缴现金") is AppResult.Success)
        val febAfterFinalPay = db.billDao().getById(febBillRefreshed.id)!!
        assertEquals(BillStatus.PAID, febAfterFinalPay.status)
        assertEquals(1775_00L, febAfterFinalPay.paidAmountCents)

        // Record expense in March for net profit reconciliation
        clock.setDate(2026, 3, 12)
        assertTrue(
            repo.recordExpense(
                category = ExpenseCategory.REPAIR,
                amountCents = 300_00L,
                expenseDate = "2026-03-12",
                buildingId = buildingId,
                roomId = roomId,
                description = "退房后维修"
            ) is AppResult.Success
        )

        // 6. Cash-Basis Reconciliation: DashboardCalculator & ReportAggregator == exact sum of PaymentRecordEntity
        val allPayments = db.paymentRecordDao().getAll()
        assertEquals(4, allPayments.size)
        assertEquals(1, allPayments.count { it.channel == PaymentChannel.WECHAT })
        assertEquals(2, allPayments.count { it.channel == PaymentChannel.DEPOSIT_OFFSET })
        assertEquals(1, allPayments.count { it.channel == PaymentChannel.CASH })
        val exactPaymentSum = allPayments.sumOf { it.amountCents }
        assertEquals(610_00L + 1000_00L + 1000_00L + 775_00L, exactPaymentSum)
        assertEquals(3385_00L, exactPaymentSum)

        val marchDashboard = repo.getDashboardSnapshot(YearMonth.of(2026, 3))
        assertEquals(2775_00L, marchDashboard.monthCollectedCents) // 1000 + 1000 + 775 (March payments only)
        assertEquals(300_00L, marchDashboard.monthExpenseCents)
        assertEquals(2475_00L, marchDashboard.monthNetProfitCents)
        assertEquals(0L, marchDashboard.totalArrearsCents)

        val janDashboard = repo.getDashboardSnapshot(YearMonth.of(2026, 1))
        assertEquals(610_00L, janDashboard.monthCollectedCents)

        val yearReport = repo.getReportSnapshot(2026)
        assertEquals(exactPaymentSum, yearReport.totalCollectedCents)
        assertEquals(3385_00L, yearReport.totalReceivableCents)
        assertEquals(0L, yearReport.totalUnpaidCents)
        assertEquals(300_00L, yearReport.totalExpenseCents)
        assertEquals(3085_00L, yearReport.totalNetProfitCents)
        assertEquals(exactPaymentSum, yearReport.yearlyRows.single { it.year == 2026 }.collectedCents)
        assertEquals(610_00L, yearReport.monthlyRows.single { it.monthNumber == 1 }.collectedCents)
        assertEquals(0L, yearReport.monthlyRows.single { it.monthNumber == 2 }.collectedCents)
        assertEquals(2775_00L, yearReport.monthlyRows.single { it.monthNumber == 3 }.collectedCents)
        assertEquals(exactPaymentSum, yearReport.buildingRows.single().collectedCents)
    }

    // -------------------------------------------------------------------------
    // 3. Adversarial Input, Injection & Tamper Probes
    // -------------------------------------------------------------------------

    @Test
    fun maliciousStrings_parameterizedSafelyInRoom_csvNeutralizedWithNegativeNumbersPreserved_xlsxValidXml_andBillImageBounded() = runTest {
        clock.setDate(2026, 5, 10)

        // A. Room SQL injection probe + CSV formula payloads persisted via ApartmentRepository
        val sqliBuildingName = "'; DROP TABLE bills;--"
        val formulaTenantName = "=cmd|'/C calc'!A0"
        val spaceFormulaNote = "  +1+1"
        val minusFormulaDesc = "-2+3"

        val bId = (repo.saveBuilding(name = sqliBuildingName) as AppResult.Success).data
        val rId = (repo.saveRoom(
            buildingId = bId,
            roomNumber = "A-101",
            floor = 1,
            standardMonthlyRentCents = 1000_00L,
            defaultDepositCents = 1000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L,
            notes = "@SUM(1,2)"
        ) as AppResult.Success).data

        val lId = (repo.checkIn(
            roomId = rId,
            tenantName = formulaTenantName,
            tenantPhone = "13800138000",
            startDate = "2026-05-01",
            endDate = "2026-12-31",
            monthlyRentDay = 5,
            monthlyRentCents = 1000_00L,
            depositCents = 1000_00L
        ) as AppResult.Success).data

        assertTrue(repo.generateMonthlyBills(YearMonth.of(2026, 5)) is AppResult.Success)
        val bill = db.billDao().getByLeaseAndMonth(lId, "2026-05")!!
        // Apply negative adjustment (-500.00) and space-prefixed formula note ("  +1+1")
        assertTrue(repo.updateBillAdjustment(bill.id, -500_00L, spaceFormulaNote) is AppResult.Success)

        assertTrue(
            repo.recordExpense(
                category = ExpenseCategory.OTHER,
                amountCents = 500_00L,
                expenseDate = "2026-05-10",
                buildingId = bId,
                roomId = rId,
                description = minusFormulaDesc
            ) is AppResult.Success
        )

        // Reject ISO control char \u0001 cleanly without crashing or corrupting DB
        assertTrue(repo.saveBuilding(name = "Bad\u0001Building") is AppResult.Error)
        assertTrue(
            repo.recordExpense(
                category = ExpenseCategory.OTHER,
                amountCents = 100_00L,
                expenseDate = "2026-05-10",
                description = "<script>&\"'\u0001"
            ) is AppResult.Error
        )

        // Confirm bills table was NOT dropped and holds parameterized values verbatim
        val allBills = db.billDao().getAll()
        assertEquals(1, allBills.size)
        assertEquals(-500_00L, allBills.single().otherAdjustmentCents)
        assertEquals(sqliBuildingName, db.buildingDao().getById(bId)!!.name)
        assertEquals(formulaTenantName, db.leaseDao().getById(lId)!!.tenantName)

        // Export via ExportCoordinator (CSV & XLSX) from live DB
        val csvOut = ByteArrayOutputStream()
        assertTrue(exportCoordinator.exportCsvToStream(csvOut) is AppResult.Success)
        val csvText = csvOut.toString(Charsets.UTF_8.name())
        assertTrue(csvText.startsWith(CsvExporter.UTF8_BOM.toString()))
        assertTrue(csvText.contains("'=cmd|'/C calc'!A0"))
        // Repository trims notes before storage ("  +1+1" -> "+1+1"), which CsvExporter still neutralizes as "'+1+1"
        assertTrue(csvText.contains("'+1+1"))
        assertTrue(csvText.contains("'-2+3"))
        assertTrue(csvText.contains("'@SUM(1,2)"))
        // Negative numeric cells MUST remain plain unquoted numbers without leading '
        assertTrue(csvText.contains(",-500.00,"))
        assertFalse(csvText.contains("'-500.00"))

        val xlsxOut = ByteArrayOutputStream()
        assertTrue(exportCoordinator.exportXlsxToStream(xlsxOut) is AppResult.Success)
        assertAllXlsxXmlEntriesParseable(xlsxOut.toByteArray())

        // B. Direct adversarial CSV & XLSX probe with tab-prefixed formula "\t@SUM(1,2)" & XML control chars "<script>&\"'\u0001"
        val now = clock.nowMillis()
        val evilBuilding = BuildingEntity(
            id = 10L,
            name = "<script>&\"'\u0001楼",
            notes = "\t@SUM(1,2)",
            createdAt = now,
            updatedAt = now
        )
        val evilRoom = RoomEntity(
            id = 10L,
            buildingId = 10L,
            roomNumber = "\t@SUM(1,2)",
            floor = 1,
            standardMonthlyRentCents = 1000_00L,
            defaultDepositCents = 1000_00L,
            waterUnitPriceCents = 5_00L,
            electricityUnitPriceCents = 1_00L,
            notes = "=cmd|'/C calc'!A0",
            createdAt = now,
            updatedAt = now
        )
        val evilLease = LeaseEntity(
            id = 10L,
            roomId = 10L,
            tenantName = "=cmd|'/C calc'!A0",
            tenantPhone = "13800138000",
            startDate = "2026-05-01",
            endDate = "2026-12-31",
            monthlyRentCents = 1000_00L,
            depositCents = 1000_00L,
            status = LeaseStatus.CHECKED_OUT,
            checkoutDate = "2026-05-20",
            depositRefundCents = -500_00L,
            createdAt = now,
            updatedAt = now
        )
        val evilBill = BillEntity(
            id = 10L,
            leaseId = 10L,
            roomId = 10L,
            buildingId = 10L,
            billingMonth = "2026-05",
            dueDate = "2026-05-05",
            rentCents = 1000_00L,
            waterCents = 0L,
            electricityCents = 0L,
            fixedMiscCents = 0L,
            fixedMiscBreakdownJson = "{}",
            otherAdjustmentCents = -500_00L,
            totalAmountCents = 500_00L,
            paidAmountCents = 0L,
            status = BillStatus.UNPAID,
            notes = "  +1+1|<script>&\"'\u0001",
            createdAt = now,
            updatedAt = now
        )
        val evilExpense = ExpenseRecordEntity(
            id = 10L,
            buildingId = 10L,
            roomId = 10L,
            category = ExpenseCategory.REPAIR,
            amountCents = 500_00L,
            expenseDate = "2026-05-10",
            description = "-2+3|<script>&\"'\u0001",
            createdAt = now
        )
        val evilSnapshot = ExportSnapshot(
            buildings = listOf(evilBuilding),
            rooms = listOf(evilRoom),
            leases = listOf(evilLease),
            bills = listOf(evilBill),
            payments = emptyList(),
            expenses = listOf(evilExpense),
            monthlyRows = listOf(
                MonthlyReportRow(
                    billingMonth = "2026-05",
                    monthNumber = 5,
                    receivableCents = 500_00L,
                    collectedCents = 0L,
                    unpaidCents = 500_00L,
                    expenseCents = 500_00L,
                    netProfitCents = -500_00L
                )
            ),
            zoneId = clock.zoneId()
        )

        val directCsv = csvExporter.exportToString(evilSnapshot)
        assertTrue(directCsv.contains("\"'=cmd|'/C calc'!A0\"") || directCsv.contains("'=cmd|'/C calc'!A0"))
        assertTrue(directCsv.contains("\"'  +1+1|<script>&\"\"'\u0001\""))
        assertTrue(directCsv.contains("'\t@SUM(1,2)"))
        assertTrue(directCsv.contains("\"'-2+3|<script>&\"\"'\u0001\""))
        assertTrue(directCsv.contains(",-500.00,"))
        assertTrue(directCsv.endsWith(",-500.00\r\n"))
        assertFalse(directCsv.contains("'-500.00"))

        val directXlsxBytes = xlsxExporter.exportToBytes(evilSnapshot)
        val parsedXmlEntries = assertAllXlsxXmlEntriesParseable(directXlsxBytes)
        val sheet1Xml = parsedXmlEntries["xl/worksheets/sheet1.xml"]!!
        assertFalse("Control char \\u0001 must be stripped from XML", sheet1Xml.contains('\u0001'))
        assertTrue(sheet1Xml.contains("&lt;script&gt;&amp;&quot;&apos;"))

        // C. BillImageGenerator & BillTextFormatter with adversarial & >300-char notes
        val billDetail = BillDetailItem(
            bill = evilBill.copy(notes = ("<script>&\"'\n" + "测试长备注".repeat(80))),
            buildingName = evilBuilding.name,
            roomNumber = evilRoom.roomNumber,
            tenantName = evilLease.tenantName,
            tenantPhone = evilLease.tenantPhone,
            meterReading = null,
            payments = emptyList(),
            isOverdue = true,
            overdueDays = 5L
        )
        val formattedText = billTextFormatter.format(billDetail)
        assertTrue(formattedText.contains(formulaTenantName))
        val bitmap = billImageGenerator.renderBillBitmap(billDetail)
        assertEquals(BillImageGenerator.IMAGE_WIDTH, bitmap.width)
        assertTrue(bitmap.height in 800..BillImageGenerator.MAX_IMAGE_HEIGHT)
        bitmap.recycle()

        val savedPng = (billImageGenerator.saveBillImage(billDetail) as AppResult.Success).data
        assertTrue(savedPng.exists())
        val pngBytes = savedPng.readBytes()
        assertTrue(pngBytes.size > 8)
        assertEquals(0x89.toByte(), pngBytes[0])
        assertEquals('P'.code.toByte(), pngBytes[1])
        assertEquals('N'.code.toByte(), pngBytes[2])
        assertEquals('G'.code.toByte(), pngBytes[3])
        savedPng.delete()
    }

    @Test
    fun backupTamperAndStructuralProbes_allFailClosedWithoutModifyingLiveDb() = runTest {
        clock.setDate(2026, 3, 10)
        seedFullBackupDataset()

        val validBackupJson = (backupManager.exportBackupJson() as AppResult.Success).data
        assertTrue(validBackupJson.contains("\"totalAmountCents\":170000"))

        // Mutate live DB with an additional sentinel building AFTER export so we can verify
        // every failed restore leaves live DB 100% untouched.
        val now = clock.nowMillis()
        db.buildingDao().insert(
            BuildingEntity(
                id = 2L,
                name = "线上保留楼栋",
                createdAt = now,
                updatedAt = now
            )
        )
        assertEquals(2, db.buildingDao().getAll().size)

        // Probe 1: Modify 1 digit of an amount in backup JSON while keeping old sha256
        val oneDigitTampered = validBackupJson.replaceFirst(
            "\"totalAmountCents\":170000",
            "\"totalAmountCents\":170001"
        )
        assertFalse(oneDigitTampered == validBackupJson)
        val res1 = backupManager.restoreFromJson(oneDigitTampered)
        assertTrue(res1 is AppResult.Error)
        assertEquals(BackupManager.INTEGRITY_FAILURE_MESSAGE, (res1 as AppResult.Error).message)
        assertLiveDatasetIntact()

        // Probe 2: Truncate JSON
        val truncatedJson = validBackupJson.substring(0, validBackupJson.length / 2)
        val res2 = backupManager.restoreFromJson(truncatedJson)
        assertTrue(res2 is AppResult.Error)
        assertLiveDatasetIntact()

        // Probe 3: Duplicate ACTIVE lease for same room with recomputed valid SHA-256
        val baseEnvelope = canonicalJson.decodeFromString(BackupEnvelope.serializer(), validBackupJson)
        val lease1 = baseEnvelope.payload.leases.single()
        val dupLeasePayload = baseEnvelope.payload.copy(
            leases = listOf(
                lease1,
                lease1.copy(id = 2L, tenantName = "重复在租租客", tenantPhone = "13900139999")
            )
        )
        val dupLeaseSignedJson = buildSignedEnvelopeJson(dupLeasePayload)
        val res3 = backupManager.restoreFromJson(dupLeaseSignedJson)
        assertTrue(res3 is AppResult.Error)
        assertLiveDatasetIntact()

        // Probe 4a: Dangling room.buildingId FK with recomputed valid SHA-256
        val danglingRoomFkPayload = baseEnvelope.payload.copy(
            rooms = listOf(baseEnvelope.payload.rooms.single().copy(buildingId = 999L))
        )
        val res4a = backupManager.restoreFromJson(buildSignedEnvelopeJson(danglingRoomFkPayload))
        assertTrue(res4a is AppResult.Error)
        assertLiveDatasetIntact()

        // Probe 4b: Dangling bill.buildingId FK with recomputed valid SHA-256
        val danglingBillFkPayload = baseEnvelope.payload.copy(
            bills = listOf(baseEnvelope.payload.bills.single().copy(buildingId = 999L))
        )
        val res4b = backupManager.restoreFromJson(buildSignedEnvelopeJson(danglingBillFkPayload))
        assertTrue(res4b is AppResult.Error)
        assertLiveDatasetIntact()

        // Probe 4c: Dangling expense.buildingId FK with recomputed valid SHA-256
        val danglingExpenseFkPayload = baseEnvelope.payload.copy(
            expenseRecords = listOf(baseEnvelope.payload.expenseRecords.single().copy(buildingId = 999L))
        )
        val res4c = backupManager.restoreFromStream(
            ByteArrayInputStream(buildSignedEnvelopeJson(danglingExpenseFkPayload).toByteArray(Charsets.UTF_8))
        )
        assertTrue(res4c is AppResult.Error)
        assertLiveDatasetIntact()
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private suspend fun resolveSingleRoomStatus(roomId: Long) =
        roomStatusResolver.resolveAllRooms(
            buildings = db.buildingDao().getAll(),
            rooms = db.roomDao().getAll(),
            activeLeases = db.leaseDao().getActiveLeases(),
            bills = db.billDao().getAll(),
            today = clock.today(),
            currentMonth = clock.currentMonth()
        ).single { it.room.id == roomId }

    private fun assertAllXlsxXmlEntriesParseable(xlsxBytes: ByteArray): Map<String, String> {
        val entries = linkedMapOf<String, String>()
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        val builder = factory.newDocumentBuilder()

        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val bytes = zis.readBytes()
                val text = bytes.toString(Charsets.UTF_8)
                entries[entry.name] = text
                if (entry.name.endsWith(".xml") || entry.name.endsWith(".rels")) {
                    val doc = builder.parse(ByteArrayInputStream(bytes))
                    assertNotNull(doc.documentElement)
                }
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet6.xml"))
        return entries
    }

    private fun buildSignedEnvelopeJson(payload: BackupPayload): String {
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

    private suspend fun seedFullBackupDataset() {
        val now = clock.nowMillis()
        db.buildingDao().insert(
            BuildingEntity(
                id = 1L,
                name = "基准备份楼",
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
                electricityUnitPriceCents = 1_00L,
                internetFeeCents = 50_00L,
                createdAt = now,
                updatedAt = now
            )
        )
        db.leaseDao().insert(
            LeaseEntity(
                id = 1L,
                roomId = 1L,
                tenantName = "原始租客",
                tenantPhone = "13800138000",
                startDate = "2026-01-01",
                endDate = "2026-12-31",
                paymentCycleMonths = 1,
                monthlyRentDay = 5,
                initialWaterHundredths = 10_00L,
                initialElectricityHundredths = 100_00L,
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
                prevWaterHundredths = 10_00L,
                currWaterHundredths = 20_00L,
                waterUsageHundredths = 10_00L,
                waterUnitPriceCents = 5_00L,
                waterFeeCents = 50_00L,
                prevElectricityHundredths = 100_00L,
                currElectricityHundredths = 200_00L,
                electricityUsageHundredths = 100_00L,
                electricityUnitPriceCents = 1_00L,
                electricityFeeCents = 100_00L,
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
                electricityCents = 100_00L,
                fixedMiscCents = 50_00L,
                fixedMiscBreakdownJson = """{"internet":5000,"trash":0,"property":0,"shared":0,"other":0}""",
                otherAdjustmentCents = 0L,
                totalAmountCents = 1700_00L,
                paidAmountCents = 700_00L,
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
                amountCents = 700_00L,
                channel = PaymentChannel.WECHAT,
                paidAt = now,
                notes = "首笔收款"
            )
        )
        db.expenseRecordDao().insert(
            ExpenseRecordEntity(
                id = 1L,
                buildingId = 1L,
                roomId = 1L,
                category = ExpenseCategory.REPAIR,
                amountCents = 200_00L,
                expenseDate = "2026-03-08",
                description = "维修门锁",
                createdAt = now
            )
        )
    }

    private suspend fun assertLiveDatasetIntact() {
        val buildings = db.buildingDao().getAll()
        assertEquals(2, buildings.size)
        assertTrue(buildings.any { it.id == 1L && it.name == "基准备份楼" })
        assertTrue(buildings.any { it.id == 2L && it.name == "线上保留楼栋" })
        assertEquals(1, db.roomDao().getAll().size)
        assertEquals(1, db.leaseDao().getAll().size)
        assertEquals("原始租客", db.leaseDao().getAll().single().tenantName)
        assertEquals(1, db.meterReadingDao().getAll().size)
        assertEquals(1, db.billDao().getAll().size)
        assertEquals(1700_00L, db.billDao().getAll().single().totalAmountCents)
        assertEquals(1, db.paymentRecordDao().getAll().size)
        assertEquals(1, db.expenseRecordDao().getAll().size)
    }
}
