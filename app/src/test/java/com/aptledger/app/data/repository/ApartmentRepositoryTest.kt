package com.aptledger.app.data.repository

import androidx.test.core.app.ApplicationProvider
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.model.ValidationResult
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.service.DashboardCalculator
import com.aptledger.app.domain.service.MeterBillingEngine
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.service.RoomStatusResolver
import com.aptledger.app.domain.util.ClockProvider
import kotlinx.coroutines.flow.first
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
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApartmentRepositoryTest {

    private class FakeClockProvider(
        private var instant: Instant,
        private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    ) : ClockProvider {
        fun setInstant(newInstant: Instant) {
            instant = newInstant
        }

        override fun today(): LocalDate = instant.atZone(zone).toLocalDate()
        override fun currentMonth(): YearMonth = YearMonth.from(today())
        override fun nowMillis(): Long = instant.toEpochMilli()
        override fun zoneId(): ZoneId = zone
    }

    private lateinit var db: AppDatabase
    private lateinit var clock: FakeClockProvider
    private lateinit var repo: ApartmentRepository

    @Before
    fun setUp() {
        db = AppDatabase.buildInMemory(ApplicationProvider.getApplicationContext())
        clock = FakeClockProvider(Instant.parse("2026-03-10T04:00:00Z"))
        val roomStatusResolver = RoomStatusResolver()
        val meterBillingEngine = MeterBillingEngine()
        val dashboardCalculator = DashboardCalculator(roomStatusResolver)
        val checkoutSettlementEngine = CheckoutSettlementEngine(meterBillingEngine)
        val reportAggregator = ReportAggregator()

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
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun buildingAndRoomCrud_andSafeDeleteInvariants() = runTest {
        val b1Res = repo.saveBuilding(name = "阳光公寓A栋", address = "建设路88号", totalFloors = 6)
        assertTrue(b1Res is AppResult.Success)
        val buildingId = (b1Res as AppResult.Success).data

        // Duplicate building name rejected
        val dupBuilding = repo.saveBuilding(name = "阳光公寓A栋")
        assertTrue(dupBuilding is AppResult.Error)

        val r1Res = repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "201",
            floor = 2,
            standardMonthlyRentCents = 2200_00L,
            defaultDepositCents = 2200_00L,
            waterUnitPriceCents = 350L,
            electricityUnitPriceCents = 85L,
            internetFeeCents = 50_00L
        )
        assertTrue(r1Res is AppResult.Success)
        val roomId = (r1Res as AppResult.Success).data

        // Duplicate room number in same building rejected
        val dupRoom = repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "201",
            floor = 2,
            standardMonthlyRentCents = 2200_00L,
            defaultDepositCents = 2200_00L,
            waterUnitPriceCents = 350L,
            electricityUnitPriceCents = 85L
        )
        assertTrue(dupRoom is AppResult.Error)

        // Safe delete building rejected while room exists
        val deleteBuildingBlocked = repo.deleteBuilding(buildingId)
        assertTrue(deleteBuildingBlocked is ValidationResult.Error)

        // Check in creates lease -> safe delete room rejected
        val checkInRes = repo.checkIn(
            roomId = roomId,
            tenantName = "张三",
            tenantPhone = "13800138000",
            startDate = "2026-03-01",
            endDate = "2026-08-31",
            monthlyRentCents = 2200_00L,
            depositCents = 2200_00L
        )
        assertTrue(checkInRes is AppResult.Success)
        val deleteRoomBlocked = repo.deleteRoom(roomId)
        assertTrue(deleteRoomBlocked is ValidationResult.Error)

        // Clean room & building can be deleted
        val cleanRoomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "202",
            floor = 2,
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 350L,
            electricityUnitPriceCents = 85L
        ) as AppResult.Success).data
        assertTrue(repo.deleteRoom(cleanRoomId) is ValidationResult.Valid)
    }

    @Test
    fun checkIn_enforcesSingleActiveLeasePerRoom() = runTest {
        val buildingId = (repo.saveBuilding(name = "B栋") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "101",
            standardMonthlyRentCents = 1800_00L,
            defaultDepositCents = 1800_00L,
            waterUnitPriceCents = 300L,
            electricityUnitPriceCents = 100L
        ) as AppResult.Success).data

        val firstLease = repo.checkIn(
            roomId = roomId,
            tenantName = "赵一",
            tenantPhone = "13800138001",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            monthlyRentCents = 1800_00L,
            depositCents = 1800_00L
        )
        assertTrue(firstLease is AppResult.Success)
        val leaseId = (firstLease as AppResult.Success).data

        val secondLease = repo.checkIn(
            roomId = roomId,
            tenantName = "钱二",
            tenantPhone = "13800138002",
            startDate = "2026-03-01",
            endDate = "2026-12-31",
            monthlyRentCents = 1800_00L,
            depositCents = 1800_00L
        )
        assertTrue(secondLease is AppResult.Error)

        // After checkout, room is vacant and a new tenant can check in
        val checkoutRes = repo.checkoutLease(
            leaseId = leaseId,
            checkoutDate = "2026-03-10",
            checkoutWaterHundredths = 0L,
            checkoutElectricityHundredths = 0L
        )
        assertTrue(checkoutRes is AppResult.Success)

        val statuses = repo.observeRoomStatuses().first()
        assertEquals(RoomStatus.VACANT, statuses.first().primaryStatus)

        val nextTenant = repo.checkIn(
            roomId = roomId,
            tenantName = "钱二",
            tenantPhone = "13800138002",
            startDate = "2026-03-11",
            endDate = "2026-12-31",
            monthlyRentCents = 1800_00L,
            depositCents = 1800_00L
        )
        assertTrue(nextTenant is AppResult.Success)
    }

    @Test
    fun batchMeterSave_autoRefreshesUnpaidBillPreservingAdjustmentAndNotes() = runTest {
        val buildingId = (repo.saveBuilding(name = "C栋") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "301",
            standardMonthlyRentCents = 2000_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 300L,
            electricityUnitPriceCents = 100L,
            internetFeeCents = 50_00L
        ) as AppResult.Success).data

        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "孙三",
            tenantPhone = "13800138003",
            startDate = "2026-02-01",
            endDate = "2026-12-31",
            monthlyRentDay = 5,
            initialWaterHundredths = 1000L,
            initialElectricityHundredths = 2000L,
            monthlyRentCents = 2000_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data

        // Generate 2026-03 bill BEFORE meter reading -> water=0, elec=0
        val genRes = repo.generateMonthlyBills(YearMonth.of(2026, 3))
        assertTrue(genRes is AppResult.Success)
        assertEquals(1, (genRes as AppResult.Success).data.createdCount)

        val initialBill = repo.getBillDetails(YearMonth.of(2026, 3)).first().bill
        assertEquals(2050_00L, initialBill.totalAmountCents)

        // Add manual adjustment & note on the unpaid bill
        val adjRes = repo.updateBillAdjustment(
            billId = initialBill.id,
            otherAdjustmentCents = -50_00L,
            notes = "减免50元"
        )
        assertTrue(adjRes is AppResult.Success)

        // Save batch meter reading for 2026-03 -> should auto-refresh the UNPAID bill!
        val batchRes = repo.saveBatchMeterReadings(
            billingMonth = YearMonth.of(2026, 3),
            entries = listOf(
                BatchMeterEntryInput(
                    leaseId = leaseId,
                    roomId = roomId,
                    currWaterHundredths = 2000L, // +10 tons * 3.00 = 30.00
                    currElectricityHundredths = 7000L // +50 kWh * 1.00 = 50.00
                )
            )
        )
        assertTrue(batchRes is AppResult.Success)

        val refreshedDetail = repo.getBillDetailById(initialBill.id)
        assertNotNull(refreshedDetail)
        val refreshedBill = refreshedDetail!!.bill
        assertEquals(30_00L, refreshedBill.waterCents)
        assertEquals(50_00L, refreshedBill.electricityCents)
        assertEquals(-50_00L, refreshedBill.otherAdjustmentCents)
        assertEquals("减免50元", refreshedBill.notes)
        assertEquals(initialBill.createdAt, refreshedBill.createdAt)
        assertEquals(2000_00L + 30_00L + 50_00L + 50_00L - 50_00L, refreshedBill.totalAmountCents)

        // Next month's batch meter rows pre-fill prevWater=2000, prevElec=7000
        val aprilRows = repo.getBatchMeterRows(YearMonth.of(2026, 4))
        assertEquals(1, aprilRows.size)
        assertEquals(2000L, aprilRows.first().prevWaterHundredths)
        assertEquals(7000L, aprilRows.first().prevElectricityHundredths)
    }

    @Test
    fun paymentWriteOff_checkoutDepositOffset_andExpenseReportingConsistency() = runTest {
        val buildingId = (repo.saveBuilding(name = "D栋") as AppResult.Success).data
        val roomId = (repo.saveRoom(
            buildingId = buildingId,
            roomNumber = "501",
            standardMonthlyRentCents = 1500_00L,
            defaultDepositCents = 2000_00L,
            waterUnitPriceCents = 400L,
            electricityUnitPriceCents = 100L
        ) as AppResult.Success).data

        val leaseId = (repo.checkIn(
            roomId = roomId,
            tenantName = "周四",
            tenantPhone = "13800138004",
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            monthlyRentDay = 5,
            initialWaterHundredths = 0L,
            initialElectricityHundredths = 0L,
            monthlyRentCents = 1500_00L,
            depositCents = 2000_00L
        ) as AppResult.Success).data

        // Generate Jan & Feb bills (1500.00 each)
        repo.generateMonthlyBills(YearMonth.of(2026, 1))
        repo.generateMonthlyBills(YearMonth.of(2026, 2))
        val janBill = repo.getBillDetails(YearMonth.of(2026, 1)).first().bill
        val febBill = repo.getBillDetails(YearMonth.of(2026, 2)).first().bill

        // Partial payment on Jan bill (500.00), leaving 1000.00 unpaid on Jan + 1500.00 on Feb
        val pay1 = repo.recordPayment(janBill.id, 500_00L, PaymentChannel.WECHAT, "部分付款")
        assertTrue(pay1 is AppResult.Success)
        assertEquals(BillStatus.PARTIAL, repo.getBillDetailById(janBill.id)!!.bill.status)

        // Overpayment rejected
        val overpay = repo.recordPayment(janBill.id, 1100_00L, PaymentChannel.WECHAT)
        assertTrue(overpay is AppResult.Error)

        // Checkout on 2026-03-10 with 10 tons water (40.00), 60 kWh elec (60.00), deduction 100.00
        // Deposit = 2000.00; utilities + deduction = 200.00 -> 1800.00 left to offset unpaid bills
        // Jan remaining 1000.00 -> PAID via DEPOSIT_OFFSET (1000.00)
        // Feb 1500.00 -> PARTIAL via DEPOSIT_OFFSET (800.00), leaving 700.00 arrears
        // Deposit refund = 2000 - (2500 + 200) = -700.00
        val checkoutRes = repo.checkoutLease(
            leaseId = leaseId,
            checkoutDate = "2026-03-10",
            checkoutWaterHundredths = 1000L,
            checkoutElectricityHundredths = 6000L,
            deductions = listOf(DeductionItem("损坏赔偿", 100_00L)),
            remarks = "押金不足"
        )
        assertTrue(checkoutRes is AppResult.Success)
        val preview = (checkoutRes as AppResult.Success).data
        assertEquals(-700_00L, preview.depositRefundCents)

        val updatedLease = db.leaseDao().getById(leaseId)!!
        assertEquals(LeaseStatus.CHECKED_OUT, updatedLease.status)
        assertEquals(-700_00L, updatedLease.depositRefundCents)

        val updatedJan = repo.getBillDetailById(janBill.id)!!.bill
        val updatedFeb = repo.getBillDetailById(febBill.id)!!.bill
        assertEquals(BillStatus.PAID, updatedJan.status)
        assertEquals(BillStatus.PARTIAL, updatedFeb.status)
        assertEquals(800_00L, updatedFeb.paidAmountCents)

        // Record an expense in March
        val expRes = repo.recordExpense(
            category = ExpenseCategory.REPAIR,
            amountCents = 300_00L,
            expenseDate = "2026-03-10",
            roomId = roomId,
            description = "维修门锁"
        )
        assertTrue(expRes is AppResult.Success)

        // Verify Dashboard & Report cash-basis consistency in 2026-03:
        // Collected in 2026-03 = 500.00 + 1000.00 + 800.00 = 2300.00
        // Expense in 2026-03 = 300.00 -> Net Profit = 2000.00
        // Total Arrears = 700.00 (remaining on Feb bill)
        val dashboard = repo.getDashboardSnapshot(YearMonth.of(2026, 3))
        assertEquals(2300_00L, dashboard.monthCollectedCents)
        assertEquals(300_00L, dashboard.monthExpenseCents)
        assertEquals(2000_00L, dashboard.monthNetProfitCents)
        assertEquals(700_00L, dashboard.totalArrearsCents)

        val report = repo.getReportSnapshot(2026, "2026-03")
        assertEquals(dashboard.monthCollectedCents, report.totalCollectedCents)
        assertEquals(dashboard.monthExpenseCents, report.totalExpenseCents)
        assertEquals(dashboard.monthNetProfitCents, report.totalNetProfitCents)

        // Post-checkout payment on remaining Feb balance (700.00) works cleanly
        val postCheckoutPay = repo.recordPayment(febBill.id, 700_00L, PaymentChannel.CASH, "补缴尾款")
        assertTrue(postCheckoutPay is AppResult.Success)
        assertEquals(BillStatus.PAID, repo.getBillDetailById(febBill.id)!!.bill.status)
        assertEquals(0L, repo.getDashboardSnapshot(YearMonth.of(2026, 3)).totalArrearsCents)

        // Delete expense works
        assertTrue(repo.deleteExpense((expRes as AppResult.Success).data) is ValidationResult.Valid)
        assertEquals(0L, repo.getDashboardSnapshot(YearMonth.of(2026, 3)).monthExpenseCents)
    }
}
