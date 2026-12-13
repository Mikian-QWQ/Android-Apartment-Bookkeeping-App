package com.aptledger.app.backup

import android.content.Context
import androidx.room.withTransaction
import com.aptledger.app.BuildConfig
import com.aptledger.app.data.db.AppDatabase
import com.aptledger.app.data.db.dao.BillDao
import com.aptledger.app.data.db.dao.BuildingDao
import com.aptledger.app.data.db.dao.ExpenseRecordDao
import com.aptledger.app.data.db.dao.LeaseDao
import com.aptledger.app.data.db.dao.MeterReadingDao
import com.aptledger.app.data.db.dao.PaymentRecordDao
import com.aptledger.app.data.db.dao.RoomDao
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
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.abs

class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val buildingDao: BuildingDao,
    private val roomDao: RoomDao,
    private val leaseDao: LeaseDao,
    private val meterReadingDao: MeterReadingDao,
    private val billDao: BillDao,
    private val paymentRecordDao: PaymentRecordDao,
    private val expenseRecordDao: ExpenseRecordDao,
    private val clockProvider: ClockProvider,
    private val appVersion: String = BuildConfig.VERSION_NAME
) {
    @OptIn(ExperimentalSerializationApi::class)
    private val canonicalJson = Json {
        encodeDefaults = true
        explicitNulls = true
    }

    private data class ValidatedEntities(
        val summary: BackupSummary,
        val buildings: List<BuildingEntity>,
        val rooms: List<RoomEntity>,
        val leases: List<LeaseEntity>,
        val meterReadings: List<MeterReadingEntity>,
        val bills: List<BillEntity>,
        val paymentRecords: List<PaymentRecordEntity>,
        val expenseRecords: List<ExpenseRecordEntity>
    )

    suspend fun exportBackupJson(): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val payload = database.withTransaction {
                BackupPayload(
                    buildings = buildingDao.getAll().sortedBy { it.id }.map { it.toDto() },
                    rooms = roomDao.getAll().sortedBy { it.id }.map { it.toDto() },
                    leases = leaseDao.getAll().sortedBy { it.id }.map { it.toDto() },
                    meterReadings = meterReadingDao.getAll().sortedBy { it.id }.map { it.toDto() },
                    bills = billDao.getAll().sortedBy { it.id }.map { it.toDto() },
                    paymentRecords = paymentRecordDao.getAll().sortedBy { it.id }.map { it.toDto() },
                    expenseRecords = expenseRecordDao.getAll().sortedBy { it.id }.map { it.toDto() }
                )
            }
            val canonicalPayload = canonicalJson.encodeToString(BackupPayload.serializer(), payload)
            val sha256 = ChecksumUtils.sha256Hex(canonicalPayload.toByteArray(Charsets.UTF_8))
            val envelope = BackupEnvelope(
                formatVersion = CURRENT_FORMAT_VERSION,
                schemaVersion = AppDatabase.CURRENT_DB_VERSION,
                appVersion = appVersion,
                exportedAt = clockProvider.nowMillis(),
                sha256 = sha256,
                payload = payload
            )
            AppResult.Success(canonicalJson.encodeToString(BackupEnvelope.serializer(), envelope))
        } catch (e: Exception) {
            AppResult.Error("生成备份失败：${e.message ?: "数据序列化异常"}")
        }
    }

    suspend fun writeBackupToStream(outputStream: OutputStream): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            when (val res = exportBackupJson()) {
                is AppResult.Error -> AppResult.Error(res.message)
                is AppResult.Success -> try {
                    outputStream.write(res.data.toByteArray(Charsets.UTF_8))
                    outputStream.flush()
                    AppResult.Success(Unit)
                } catch (e: Exception) {
                    AppResult.Error("写入备份文件失败：${e.message ?: "IO异常"}")
                }
            }
        }

    suspend fun exportBackupToFile(fileNamePrefix: String = "apt_ledger_backup"): AppResult<File> =
        withContext(Dispatchers.IO) {
            when (val res = exportBackupJson()) {
                is AppResult.Error -> AppResult.Error(res.message)
                is AppResult.Success -> try {
                    val backupsDir = File(context.filesDir, BACKUPS_DIR_NAME).apply {
                        if (!exists()) mkdirs()
                    }
                    val safePrefix = InputValidator.sanitizeFileName(fileNamePrefix)
                    val targetFile = File(backupsDir, "${safePrefix}_${clockProvider.nowMillis()}.json")
                    FileOutputStream(targetFile).use { fos ->
                        fos.write(res.data.toByteArray(Charsets.UTF_8))
                        fos.flush()
                    }
                    AppResult.Success(targetFile)
                } catch (e: Exception) {
                    AppResult.Error("保存备份文件失败：${e.message ?: "存储异常"}")
                }
            }
        }

    fun inspectBackup(rawJson: String): AppResult<BackupSummary> {
        return when (val validated = verifyAndValidate(rawJson)) {
            is AppResult.Error -> AppResult.Error(validated.message)
            is AppResult.Success -> AppResult.Success(validated.data.summary)
        }
    }

    suspend fun restoreFromStream(inputStream: InputStream): AppResult<BackupSummary> =
        withContext(Dispatchers.IO) {
            try {
                val rawJson = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                restoreFromJson(rawJson)
            } catch (e: Exception) {
                AppResult.Error("读取备份文件失败：${e.message ?: "IO异常"}")
            }
        }

    suspend fun restoreFromJson(rawJson: String): AppResult<BackupSummary> =
        withContext(Dispatchers.IO) {
            val validated = when (val result = verifyAndValidate(rawJson)) {
                is AppResult.Error -> return@withContext AppResult.Error(result.message)
                is AppResult.Success -> result.data
            }

            try {
                database.withTransaction {
                    // Exact DELETE order (child-to-parent)
                    paymentRecordDao.deleteAll()
                    billDao.deleteAll()
                    meterReadingDao.deleteAll()
                    expenseRecordDao.deleteAll()
                    leaseDao.deleteAll()
                    roomDao.deleteAll()
                    buildingDao.deleteAll()

                    // Exact INSERT order (parent-to-child)
                    if (validated.buildings.isNotEmpty()) {
                        buildingDao.insertAll(validated.buildings)
                    }
                    if (validated.rooms.isNotEmpty()) {
                        roomDao.insertAll(validated.rooms)
                    }
                    if (validated.leases.isNotEmpty()) {
                        leaseDao.insertAll(validated.leases)
                    }
                    if (validated.meterReadings.isNotEmpty()) {
                        meterReadingDao.insertAll(validated.meterReadings)
                    }
                    if (validated.bills.isNotEmpty()) {
                        billDao.insertAll(validated.bills)
                    }
                    if (validated.paymentRecords.isNotEmpty()) {
                        paymentRecordDao.insertAll(validated.paymentRecords)
                    }
                    if (validated.expenseRecords.isNotEmpty()) {
                        expenseRecordDao.insertAll(validated.expenseRecords)
                    }
                }
                AppResult.Success(validated.summary)
            } catch (e: Exception) {
                AppResult.Error("恢复备份失败，已自动回滚：${e.message ?: "数据库写入异常"}")
            }
        }

    private fun verifyAndValidate(rawJson: String): AppResult<ValidatedEntities> {
        val envelope = try {
            canonicalJson.decodeFromString(BackupEnvelope.serializer(), rawJson)
        } catch (_: Exception) {
            return AppResult.Error("备份文件格式无效，无法解析 JSON")
        }

        if (envelope.formatVersion != CURRENT_FORMAT_VERSION) {
            return AppResult.Error("不支持的备份格式版本：v${envelope.formatVersion}")
        }
        if (envelope.schemaVersion !in 1..AppDatabase.CURRENT_DB_VERSION) {
            return AppResult.Error("备份数据结构版本不兼容：v${envelope.schemaVersion}")
        }

        // Canonical payload checksum verification BEFORE structural validation or DB writes
        val canonicalPayload = canonicalJson.encodeToString(
            BackupPayload.serializer(),
            envelope.payload
        )
        var checksumValid = ChecksumUtils.verifySha256ConstantTime(
            expectedHex = envelope.sha256,
            bytes = canonicalPayload.toByteArray(Charsets.UTF_8)
        )
        if (!checksumValid && envelope.schemaVersion < AppDatabase.CURRENT_DB_VERSION) {
            // Backward compatibility: older schema v1 backups omitted newly added v2 default fields
            // (e.g. RoomDto.isArchived, LeaseDto.tenantIdCard) when computing their SHA-256.
            val rawPayloadElement = try {
                canonicalJson.parseToJsonElement(rawJson).jsonObject["payload"]
            } catch (_: Exception) {
                null
            }
            if (rawPayloadElement != null) {
                val rawCanonicalPayload = canonicalJson.encodeToString(
                    JsonElement.serializer(),
                    rawPayloadElement
                )
                checksumValid = ChecksumUtils.verifySha256ConstantTime(
                    expectedHex = envelope.sha256,
                    bytes = rawCanonicalPayload.toByteArray(Charsets.UTF_8)
                )
            }
        }
        if (!checksumValid) {
            return AppResult.Error(INTEGRITY_FAILURE_MESSAGE)
        }

        return validatePayloadStructure(envelope)
    }

    private fun validatePayloadStructure(envelope: BackupEnvelope): AppResult<ValidatedEntities> {
        val payload = envelope.payload

        // 1. Buildings
        val buildingIds = HashSet<Long>(payload.buildings.size)
        val buildingNames = HashSet<String>(payload.buildings.size)
        val buildingEntities = ArrayList<BuildingEntity>(payload.buildings.size)
        for (b in payload.buildings.sortedBy { it.id }) {
            if (b.id <= 0L || !buildingIds.add(b.id)) {
                return AppResult.Error("楼栋记录主键无效或重复（id=${b.id}）")
            }
            InputValidator.validateRequiredName(b.name, "楼栋名称").let {
                if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "楼栋名称无效")
            }
            if (!buildingNames.add(b.name.trim())) {
                return AppResult.Error("备份中存在重复楼栋名称：${b.name}")
            }
            if (b.totalFloors !in 1..200) {
                return AppResult.Error("楼栋“${b.name}”楼层数无效")
            }
            buildingEntities += b.toEntity()
        }

        // 2. Rooms
        val roomsById = HashMap<Long, RoomEntity>(payload.rooms.size)
        val roomKeys = HashSet<Pair<Long, String>>(payload.rooms.size)
        val roomEntities = ArrayList<RoomEntity>(payload.rooms.size)
        for (r in payload.rooms.sortedBy { it.id }) {
            if (r.id <= 0L || roomsById.containsKey(r.id)) {
                return AppResult.Error("房间记录主键无效或重复（id=${r.id}）")
            }
            if (r.buildingId !in buildingIds) {
                return AppResult.Error("房间（id=${r.id}）引用了不存在的楼栋（buildingId=${r.buildingId}）")
            }
            InputValidator.validateRequiredName(r.roomNumber, "房号").let {
                if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "房号无效")
            }
            if (!roomKeys.add(r.buildingId to r.roomNumber.trim())) {
                return AppResult.Error("同一楼栋下存在重复房号：${r.roomNumber}")
            }
            if (r.floor !in 1..200) {
                return AppResult.Error("房间“${r.roomNumber}”楼层无效")
            }
            val moneyFields = listOf(
                r.standardMonthlyRentCents,
                r.defaultDepositCents,
                r.waterUnitPriceCents,
                r.electricityUnitPriceCents,
                r.internetFeeCents,
                r.trashFeeCents,
                r.propertyFeeCents,
                r.sharedFeeCents,
                r.otherFixedFeeCents
            )
            if (moneyFields.any { it < 0L || it > MoneyUtils.MAX_MONEY_CENTS }) {
                return AppResult.Error("房间“${r.roomNumber}”价格或杂费金额越界")
            }
            val entity = r.toEntity()
            roomsById[entity.id] = entity
            roomEntities += entity
        }

        // 3. Leases
        val leasesById = HashMap<Long, LeaseEntity>(payload.leases.size)
        val activeRoomIds = HashSet<Long>()
        val leaseEntities = ArrayList<LeaseEntity>(payload.leases.size)
        for (l in payload.leases.sortedBy { it.id }) {
            if (l.id <= 0L || leasesById.containsKey(l.id)) {
                return AppResult.Error("租约记录主键无效或重复（id=${l.id}）")
            }
            val room = roomsById[l.roomId]
                ?: return AppResult.Error("租约（id=${l.id}）引用了不存在的房间（roomId=${l.roomId}）")
            val leaseStatus = parseEnumOrNull<LeaseStatus>(l.status)
                ?: return AppResult.Error("租约（id=${l.id}）状态枚举无效：${l.status}")
            if (leaseStatus == LeaseStatus.ACTIVE && room.isArchived) {
                return AppResult.Error("已归档房间（roomId=${l.roomId}）不能存在在租租约")
            }
            if (leaseStatus == LeaseStatus.ACTIVE && !activeRoomIds.add(l.roomId)) {
                return AppResult.Error("房间（roomId=${l.roomId}）存在多条在租租约，违反唯一约束")
            }
            InputValidator.validateLeaseInput(
                tenantName = l.tenantName,
                tenantPhone = l.tenantPhone,
                startDate = l.startDate,
                endDate = l.endDate,
                paymentCycleMonths = l.paymentCycleMonths,
                monthlyRentDay = l.monthlyRentDay,
                monthlyRentCents = l.monthlyRentCents,
                depositCents = l.depositCents,
                initialWaterHundredths = l.initialWaterHundredths,
                initialElectricityHundredths = l.initialElectricityHundredths,
                tenantIdCard = l.tenantIdCard
            ).let {
                if (!it.isValid) return AppResult.Error("租约（id=${l.id}）数据无效：${it.errorMessageOrNull}")
            }
            if (l.checkoutDate != null) {
                InputValidator.validateDateOrder(
                    startDateStr = l.startDate,
                    endDateStr = l.checkoutDate,
                    startLabel = "起租日期",
                    endLabel = "退房日期"
                ).let {
                    if (!it.isValid) return AppResult.Error("租约（id=${l.id}）退房日期无效")
                }
            }
            if ((l.checkoutWaterHundredths != null && l.checkoutWaterHundredths !in 0L..MoneyUtils.MAX_READING_HUNDREDTHS) ||
                (l.checkoutElectricityHundredths != null && l.checkoutElectricityHundredths !in 0L..MoneyUtils.MAX_READING_HUNDREDTHS)
            ) {
                return AppResult.Error("租约（id=${l.id}）退房水电读数越界")
            }
            if ((l.checkoutWaterFeeCents != null && l.checkoutWaterFeeCents !in 0L..MoneyUtils.MAX_MONEY_CENTS) ||
                (l.checkoutElectricityFeeCents != null && l.checkoutElectricityFeeCents !in 0L..MoneyUtils.MAX_MONEY_CENTS) ||
                (l.checkoutUnpaidBillsCents != null && l.checkoutUnpaidBillsCents !in 0L..MoneyUtils.MAX_MONEY_CENTS) ||
                (l.checkoutDeductionCents != null && l.checkoutDeductionCents !in 0L..MoneyUtils.MAX_MONEY_CENTS) ||
                (l.depositRefundCents != null && abs(l.depositRefundCents) > MoneyUtils.MAX_MONEY_CENTS)
            ) {
                return AppResult.Error("租约（id=${l.id}）退房结算金额越界")
            }
            val entity = l.toEntity()
            leasesById[entity.id] = entity
            leaseEntities += entity
        }

        // 4. MeterReadings
        val meterIds = HashSet<Long>(payload.meterReadings.size)
        val meterKeys = HashSet<Pair<Long, String>>(payload.meterReadings.size)
        val meterEntities = ArrayList<MeterReadingEntity>(payload.meterReadings.size)
        for (m in payload.meterReadings.sortedBy { it.id }) {
            if (m.id <= 0L || !meterIds.add(m.id)) {
                return AppResult.Error("抄表记录主键无效或重复（id=${m.id}）")
            }
            if (!roomsById.containsKey(m.roomId)) {
                return AppResult.Error("抄表记录（id=${m.id}）引用了不存在的房间（roomId=${m.roomId}）")
            }
            val lease = leasesById[m.leaseId]
                ?: return AppResult.Error("抄表记录（id=${m.id}）引用了不存在的租约（leaseId=${m.leaseId}）")
            if (m.roomId != lease.roomId) {
                return AppResult.Error(
                    "抄表记录（id=${m.id}）的房间（roomId=${m.roomId}）与所属租约的房间（roomId=${lease.roomId}）不一致"
                )
            }
            if (DateUtils.parseYearMonthOrNull(m.billingMonth) == null) {
                return AppResult.Error("抄表记录（id=${m.id}）月份格式无效：${m.billingMonth}")
            }
            if (!meterKeys.add(m.leaseId to m.billingMonth)) {
                return AppResult.Error("存在重复的租约月份抄表记录（leaseId=${m.leaseId}, month=${m.billingMonth}）")
            }
            val readings = listOf(
                m.prevWaterHundredths,
                m.currWaterHundredths,
                m.waterUsageHundredths,
                m.prevElectricityHundredths,
                m.currElectricityHundredths,
                m.electricityUsageHundredths
            )
            if (readings.any { it < 0L || it > MoneyUtils.MAX_READING_HUNDREDTHS }) {
                return AppResult.Error("抄表记录（id=${m.id}）读数或用量越界")
            }
            val fees = listOf(
                m.waterUnitPriceCents,
                m.waterFeeCents,
                m.electricityUnitPriceCents,
                m.electricityFeeCents
            )
            if (fees.any { it < 0L || it > MoneyUtils.MAX_MONEY_CENTS }) {
                return AppResult.Error("抄表记录（id=${m.id}）单价或水电费越界")
            }
            meterEntities += m.toEntity()
        }

        // 5. Bills
        val billsById = HashMap<Long, BillEntity>(payload.bills.size)
        val billKeys = HashSet<Pair<Long, String>>(payload.bills.size)
        val rawBillEntities = ArrayList<BillEntity>(payload.bills.size)
        var legacyCrossBuildingBillCount = 0
        for (bill in payload.bills.sortedBy { it.id }) {
            if (bill.id <= 0L || billsById.containsKey(bill.id)) {
                return AppResult.Error("账单主键无效或重复（id=${bill.id}）")
            }
            val lease = leasesById[bill.leaseId]
                ?: return AppResult.Error("账单（id=${bill.id}）引用了不存在的租约（leaseId=${bill.leaseId}）")
            val room = roomsById[bill.roomId]
                ?: return AppResult.Error("账单（id=${bill.id}）引用了不存在的房间（roomId=${bill.roomId}）")
            if (bill.buildingId !in buildingIds) {
                return AppResult.Error("账单（id=${bill.id}）引用了不存在的楼栋（buildingId=${bill.buildingId}）")
            }
            if (bill.roomId != lease.roomId) {
                return AppResult.Error(
                    "账单（id=${bill.id}）的房间（roomId=${bill.roomId}）与所属租约的房间（roomId=${lease.roomId}）不一致"
                )
            }
            // BUG-11 compatibility: preserve historical bill buildingId snapshots created before
            // room cross-building moves were blocked, as long as buildingId references a valid building.
            if (bill.buildingId != room.buildingId) {
                legacyCrossBuildingBillCount++
            }
            if (DateUtils.parseYearMonthOrNull(bill.billingMonth) == null) {
                return AppResult.Error("账单（id=${bill.id}）月份格式无效：${bill.billingMonth}")
            }
            if (DateUtils.parseLocalDateOrNull(bill.dueDate) == null) {
                return AppResult.Error("账单（id=${bill.id}）截止日期格式无效：${bill.dueDate}")
            }
            if (!billKeys.add(bill.leaseId to bill.billingMonth)) {
                return AppResult.Error("存在重复的租约月份账单（leaseId=${bill.leaseId}, month=${bill.billingMonth}）")
            }
            val parsedStatus = parseEnumOrNull<BillStatus>(bill.status)
                ?: return AppResult.Error("账单（id=${bill.id}）状态枚举无效：${bill.status}")
            val nonNegAmounts = listOf(
                bill.rentCents,
                bill.waterCents,
                bill.electricityCents,
                bill.fixedMiscCents,
                bill.totalAmountCents,
                bill.paidAmountCents
            )
            if (nonNegAmounts.any { it < 0L || it > MoneyUtils.MAX_MONEY_CENTS } ||
                abs(bill.otherAdjustmentCents) > MoneyUtils.MAX_MONEY_CENTS
            ) {
                return AppResult.Error("账单（id=${bill.id}）金额越界")
            }
            val expectedTotal = (
                bill.rentCents +
                    bill.waterCents +
                    bill.electricityCents +
                    bill.fixedMiscCents +
                    bill.otherAdjustmentCents
                ).coerceAtLeast(0L)
            if (bill.totalAmountCents != expectedTotal) {
                return AppResult.Error(
                    "账单（id=${bill.id}）应收总额（${bill.totalAmountCents}）与各项费用明细合计（$expectedTotal）不一致"
                )
            }
            if (bill.paidAmountCents > bill.totalAmountCents) {
                return AppResult.Error("账单（id=${bill.id}）已收金额不能超过应收总额")
            }
            // Compatibility with legacy v1 backups that stored 0-yuan bills as UNPAID: normalize to PAID
            val normalizedEntity = bill.toEntity().let { entity ->
                if (entity.totalAmountCents == 0L && entity.paidAmountCents == 0L && parsedStatus == BillStatus.UNPAID) {
                    entity.copy(status = BillStatus.PAID)
                } else {
                    entity
                }
            }
            billsById[normalizedEntity.id] = normalizedEntity
            rawBillEntities += normalizedEntity
        }

        // 6. PaymentRecords
        val paymentIds = HashSet<Long>(payload.paymentRecords.size)
        val paymentEntities = ArrayList<PaymentRecordEntity>(payload.paymentRecords.size)
        val paymentSumByBillId = HashMap<Long, Long>()
        for (p in payload.paymentRecords.sortedBy { it.id }) {
            if (p.id <= 0L || !paymentIds.add(p.id)) {
                return AppResult.Error("收款记录主键无效或重复（id=${p.id}）")
            }
            val bill = billsById[p.billId]
                ?: return AppResult.Error("收款记录（id=${p.id}）引用了不存在的账单（billId=${p.billId}）")
            if (!leasesById.containsKey(p.leaseId)) {
                return AppResult.Error("收款记录（id=${p.id}）引用了不存在的租约（leaseId=${p.leaseId}）")
            }
            if (p.leaseId != bill.leaseId) {
                return AppResult.Error(
                    "收款记录（id=${p.id}）的租约（leaseId=${p.leaseId}）与所属账单的租约（leaseId=${bill.leaseId}）不一致"
                )
            }
            if (parseEnumOrNull<PaymentChannel>(p.channel) == null) {
                return AppResult.Error("收款记录（id=${p.id}）渠道枚举无效：${p.channel}")
            }
            if (p.amountCents <= 0L || p.amountCents > MoneyUtils.MAX_MONEY_CENTS) {
                return AppResult.Error("收款记录（id=${p.id}）金额无效")
            }
            val currentSum = paymentSumByBillId[p.billId] ?: 0L
            if (currentSum > MoneyUtils.MAX_MONEY_CENTS - p.amountCents) {
                return AppResult.Error("账单（id=${p.billId}）收款记录合计越界")
            }
            paymentSumByBillId[p.billId] = currentSum + p.amountCents
            paymentEntities += p.toEntity()
        }

        // 6b. Cross-check each bill's paidAmountCents and status against summed PaymentRecords
        val billEntities = ArrayList<BillEntity>(rawBillEntities.size)
        for (bill in rawBillEntities) {
            val recordedPaid = paymentSumByBillId[bill.id] ?: 0L
            if (bill.paidAmountCents != recordedPaid) {
                return AppResult.Error(
                    "账单（id=${bill.id}）已收金额（${bill.paidAmountCents}）与收款记录合计（$recordedPaid）不一致"
                )
            }
            val expectedStatus = when {
                bill.totalAmountCents == 0L -> BillStatus.PAID
                bill.paidAmountCents >= bill.totalAmountCents -> BillStatus.PAID
                bill.paidAmountCents > 0L -> BillStatus.PARTIAL
                else -> BillStatus.UNPAID
            }
            if (bill.status != expectedStatus) {
                return AppResult.Error(
                    "账单（id=${bill.id}）状态（${bill.status}）与收款进度不一致（预期 $expectedStatus）"
                )
            }
            billEntities += bill
        }

        // 7. ExpenseRecords
        val expenseIds = HashSet<Long>(payload.expenseRecords.size)
        val expenseEntities = ArrayList<ExpenseRecordEntity>(payload.expenseRecords.size)
        var legacyCrossBuildingExpenseCount = 0
        for (e in payload.expenseRecords.sortedBy { it.id }) {
            if (e.id <= 0L || !expenseIds.add(e.id)) {
                return AppResult.Error("支出记录主键无效或重复（id=${e.id}）")
            }
            if (e.buildingId != null && e.buildingId !in buildingIds) {
                return AppResult.Error("支出记录（id=${e.id}）引用了不存在的楼栋（buildingId=${e.buildingId}）")
            }
            if (e.roomId != null) {
                val room = roomsById[e.roomId]
                    ?: return AppResult.Error("支出记录（id=${e.id}）引用了不存在的房间（roomId=${e.roomId}）")
                // BUG-11 compatibility: preserve historical expense buildingId snapshot when room moved previously
                if (e.buildingId != null && e.buildingId != room.buildingId) {
                    legacyCrossBuildingExpenseCount++
                }
            }
            if (parseEnumOrNull<ExpenseCategory>(e.category) == null) {
                return AppResult.Error("支出记录（id=${e.id}）分类枚举无效：${e.category}")
            }
            if (e.amountCents <= 0L || e.amountCents > MoneyUtils.MAX_MONEY_CENTS) {
                return AppResult.Error("支出记录（id=${e.id}）金额无效")
            }
            if (DateUtils.parseLocalDateOrNull(e.expenseDate) == null) {
                return AppResult.Error("支出记录（id=${e.id}）日期格式无效：${e.expenseDate}")
            }
            expenseEntities += e.toEntity()
        }

        val summary = BackupSummary(
            formatVersion = envelope.formatVersion,
            schemaVersion = envelope.schemaVersion,
            appVersion = envelope.appVersion,
            exportedAt = envelope.exportedAt,
            buildingCount = buildingEntities.size,
            roomCount = roomEntities.size,
            leaseCount = leaseEntities.size,
            meterReadingCount = meterEntities.size,
            billCount = billEntities.size,
            paymentRecordCount = paymentEntities.size,
            expenseRecordCount = expenseEntities.size,
            legacyCrossBuildingBillCount = legacyCrossBuildingBillCount,
            legacyCrossBuildingExpenseCount = legacyCrossBuildingExpenseCount
        )

        return AppResult.Success(
            ValidatedEntities(
                summary = summary,
                buildings = buildingEntities,
                rooms = roomEntities,
                leases = leaseEntities,
                meterReadings = meterEntities,
                bills = billEntities,
                paymentRecords = paymentEntities,
                expenseRecords = expenseEntities
            )
        )
    }

    private inline fun <reified T : Enum<T>> parseEnumOrNull(raw: String): T? =
        try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            null
        }

    companion object {
        const val CURRENT_FORMAT_VERSION = 1
        const val BACKUPS_DIR_NAME = "backups"
        const val MIME_JSON = "application/json"
        const val INTEGRITY_FAILURE_MESSAGE = "备份文件完整性校验失败，文件可能已损坏或被篡改"
    }
}
