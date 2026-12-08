package com.aptledger.app.di

import android.content.Context
import com.aptledger.app.backup.BackupManager
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.db.dao.BillDao
import com.aptledger.app.data.db.dao.BuildingDao
import com.aptledger.app.data.db.dao.ExpenseRecordDao
import com.aptledger.app.data.db.dao.LeaseDao
import com.aptledger.app.data.db.dao.MeterReadingDao
import com.aptledger.app.data.db.dao.PaymentRecordDao
import com.aptledger.app.data.db.dao.RoomDao
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.service.DashboardCalculator
import com.aptledger.app.domain.service.MeterBillingEngine
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.service.RoomStatusResolver
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.SystemClockProvider
import com.aptledger.app.export.CsvExporter
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.export.XlsxExporter
import com.aptledger.app.share.BillImageGenerator
import com.aptledger.app.share.BillTextFormatter
import com.aptledger.app.share.ShareHelper

/**
 * Manual DI container wiring M1 (DB/DAOs), M2 (domain engines + repository),
 * and M3 (export, backup/restore, WeChat share helpers).
 */
class AppContainer(
    context: Context,
    val clockProvider: ClockProvider = SystemClockProvider()
) {
    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy {
        AppDatabase.build(appContext)
    }

    val buildingDao: BuildingDao get() = database.buildingDao()
    val roomDao: RoomDao get() = database.roomDao()
    val leaseDao: LeaseDao get() = database.leaseDao()
    val meterReadingDao: MeterReadingDao get() = database.meterReadingDao()
    val billDao: BillDao get() = database.billDao()
    val paymentRecordDao: PaymentRecordDao get() = database.paymentRecordDao()
    val expenseRecordDao: ExpenseRecordDao get() = database.expenseRecordDao()

    // --- M2 Domain Engines & Repository ---

    val roomStatusResolver: RoomStatusResolver by lazy {
        RoomStatusResolver()
    }

    val meterBillingEngine: MeterBillingEngine by lazy {
        MeterBillingEngine()
    }

    val dashboardCalculator: DashboardCalculator by lazy {
        DashboardCalculator(roomStatusResolver = roomStatusResolver)
    }

    val checkoutSettlementEngine: CheckoutSettlementEngine by lazy {
        CheckoutSettlementEngine(meterBillingEngine = meterBillingEngine)
    }

    val reportAggregator: ReportAggregator by lazy {
        ReportAggregator()
    }

    val apartmentRepository: ApartmentRepository by lazy {
        ApartmentRepository(
            database = database,
            buildingDao = buildingDao,
            roomDao = roomDao,
            leaseDao = leaseDao,
            meterReadingDao = meterReadingDao,
            billDao = billDao,
            paymentRecordDao = paymentRecordDao,
            expenseRecordDao = expenseRecordDao,
            clockProvider = clockProvider,
            roomStatusResolver = roomStatusResolver,
            meterBillingEngine = meterBillingEngine,
            dashboardCalculator = dashboardCalculator,
            checkoutSettlementEngine = checkoutSettlementEngine,
            reportAggregator = reportAggregator
        )
    }

    // --- M3 Export, Backup/Restore & Share ---

    val csvExporter: CsvExporter by lazy {
        CsvExporter()
    }

    val xlsxExporter: XlsxExporter by lazy {
        XlsxExporter()
    }

    val exportCoordinator: ExportCoordinator by lazy {
        ExportCoordinator(
            context = appContext,
            database = database,
            buildingDao = buildingDao,
            roomDao = roomDao,
            leaseDao = leaseDao,
            billDao = billDao,
            paymentRecordDao = paymentRecordDao,
            expenseRecordDao = expenseRecordDao,
            reportAggregator = reportAggregator,
            csvExporter = csvExporter,
            xlsxExporter = xlsxExporter,
            clockProvider = clockProvider
        )
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            context = appContext,
            database = database,
            buildingDao = buildingDao,
            roomDao = roomDao,
            leaseDao = leaseDao,
            meterReadingDao = meterReadingDao,
            billDao = billDao,
            paymentRecordDao = paymentRecordDao,
            expenseRecordDao = expenseRecordDao,
            clockProvider = clockProvider
        )
    }

    val billTextFormatter: BillTextFormatter by lazy {
        BillTextFormatter()
    }

    val billImageGenerator: BillImageGenerator by lazy {
        BillImageGenerator(
            context = appContext,
            clockProvider = clockProvider
        )
    }

    val shareHelper: ShareHelper by lazy {
        ShareHelper(context = appContext)
    }
}
