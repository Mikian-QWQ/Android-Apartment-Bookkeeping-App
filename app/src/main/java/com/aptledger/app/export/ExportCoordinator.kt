package com.aptledger.app.export

import android.content.Context
import androidx.room.withTransaction
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.db.dao.BillDao
import com.aptledger.app.data.db.dao.BuildingDao
import com.aptledger.app.data.db.dao.ExpenseRecordDao
import com.aptledger.app.data.db.dao.LeaseDao
import com.aptledger.app.data.db.dao.PaymentRecordDao
import com.aptledger.app.data.db.dao.RoomDao
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.InputValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class ExportCoordinator(
    private val context: Context,
    private val database: AppDatabase,
    private val buildingDao: BuildingDao,
    private val roomDao: RoomDao,
    private val leaseDao: LeaseDao,
    private val billDao: BillDao,
    private val paymentRecordDao: PaymentRecordDao,
    private val expenseRecordDao: ExpenseRecordDao,
    private val reportAggregator: ReportAggregator,
    private val csvExporter: CsvExporter,
    private val xlsxExporter: XlsxExporter,
    private val clockProvider: ClockProvider
) {

    private data class RawSnapshot(
        val buildings: List<BuildingEntity>,
        val rooms: List<RoomEntity>,
        val leases: List<LeaseEntity>,
        val bills: List<BillEntity>,
        val payments: List<PaymentRecordEntity>,
        val expenses: List<ExpenseRecordEntity>
    )

    suspend fun collectSnapshot(): ExportSnapshot = withContext(Dispatchers.IO) {
        val zoneId = clockProvider.zoneId()
        val raw = database.withTransaction {
            RawSnapshot(
                buildings = buildingDao.getAll(),
                rooms = roomDao.getAll(),
                leases = leaseDao.getAll(),
                bills = billDao.getAll(),
                payments = paymentRecordDao.getAll(),
                expenses = expenseRecordDao.getAll()
            )
        }
        val buildings = raw.buildings
        val rooms = raw.rooms
        val leases = raw.leases
        val bills = raw.bills
        val payments = raw.payments
        val expenses = raw.expenses

        val years = buildSet {
            add(clockProvider.currentMonth().year)
            bills.forEach { bill ->
                DateUtils.parseYearMonthOrNull(bill.billingMonth)?.year?.let { add(it) }
            }
            payments.forEach { payment ->
                add(DateUtils.yearMonthFromEpochMillis(payment.paidAt, zoneId).year)
            }
            expenses.forEach { expense ->
                DateUtils.parseLocalDateOrNull(expense.expenseDate)?.year?.let { add(it) }
            }
        }.sorted()

        val monthlyRows = years.flatMap { y ->
            reportAggregator.aggregate(
                year = y,
                selectedMonth = null,
                zoneId = zoneId,
                buildings = buildings,
                rooms = rooms,
                bills = bills,
                payments = payments,
                expenses = expenses
            ).monthlyRows
        }

        ExportSnapshot(
            buildings = buildings,
            rooms = rooms,
            leases = leases,
            bills = bills,
            payments = payments,
            expenses = expenses,
            monthlyRows = monthlyRows,
            zoneId = zoneId
        )
    }

    suspend fun exportCsvToStream(outputStream: OutputStream): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val snapshot = collectSnapshot()
                csvExporter.write(snapshot, outputStream)
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error("导出CSV失败：${e.message ?: "写入异常"}")
            }
        }

    suspend fun exportXlsxToStream(outputStream: OutputStream): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val snapshot = collectSnapshot()
                xlsxExporter.write(snapshot, outputStream)
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error("导出Excel失败：${e.message ?: "写入异常"}")
            }
        }

    suspend fun exportCsvToFile(fileNamePrefix: String = "apt_ledger"): AppResult<File> =
        exportToInternalFile(fileNamePrefix = fileNamePrefix, extension = "csv") { snapshot, out ->
            csvExporter.write(snapshot, out)
        }

    suspend fun exportXlsxToFile(fileNamePrefix: String = "apt_ledger"): AppResult<File> =
        exportToInternalFile(fileNamePrefix = fileNamePrefix, extension = "xlsx") { snapshot, out ->
            xlsxExporter.write(snapshot, out)
        }

    private suspend inline fun exportToInternalFile(
        fileNamePrefix: String,
        extension: String,
        crossinline writer: (ExportSnapshot, OutputStream) -> Unit
    ): AppResult<File> = withContext(Dispatchers.IO) {
        try {
            val snapshot = collectSnapshot()
            val exportsDir = File(context.filesDir, EXPORTS_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            val safePrefix = InputValidator.sanitizeFileName(fileNamePrefix)
            val fileName = "${safePrefix}_${clockProvider.nowMillis()}.$extension"
            val targetFile = File(exportsDir, fileName)
            FileOutputStream(targetFile).use { fos ->
                writer(snapshot, fos)
            }
            AppResult.Success(targetFile)
        } catch (e: Exception) {
            AppResult.Error("导出文件失败：${e.message ?: "存储异常"}")
        }
    }

    companion object {
        const val EXPORTS_DIR_NAME = "exports"
        const val MIME_CSV = "text/csv"
        const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    }
}
