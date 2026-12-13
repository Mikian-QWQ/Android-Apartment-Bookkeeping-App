package com.aptledger.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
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
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BatchMeterRowState
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.BillGenerationResult
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.CheckoutSettlementPreview
import com.aptledger.app.domain.model.DashboardSnapshot
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.ReportSnapshot
import com.aptledger.app.domain.model.RoomStatusInfo
import com.aptledger.app.domain.model.ValidationResult
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.service.DashboardCalculator
import com.aptledger.app.domain.service.MeterBillingEngine
import com.aptledger.app.domain.service.ReportAggregator
import com.aptledger.app.domain.service.RoomStatusResolver
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.YearMonth

class ApartmentRepository(
    private val database: AppDatabase,
    private val buildingDao: BuildingDao,
    private val roomDao: RoomDao,
    private val leaseDao: LeaseDao,
    private val meterReadingDao: MeterReadingDao,
    private val billDao: BillDao,
    private val paymentRecordDao: PaymentRecordDao,
    private val expenseRecordDao: ExpenseRecordDao,
    private val clockProvider: ClockProvider,
    private val roomStatusResolver: RoomStatusResolver,
    private val meterBillingEngine: MeterBillingEngine,
    private val dashboardCalculator: DashboardCalculator,
    private val checkoutSettlementEngine: CheckoutSettlementEngine,
    private val reportAggregator: ReportAggregator
) {
    // --- Reactive Observations ---

    fun observeBuildings(): Flow<List<BuildingEntity>> = buildingDao.observeAll()

    fun observeRooms(): Flow<List<RoomEntity>> = roomDao.observeAll()

    fun observeRoomsByBuilding(buildingId: Long): Flow<List<RoomEntity>> =
        roomDao.observeByBuilding(buildingId)

    fun observeActiveLeases(): Flow<List<LeaseEntity>> = leaseDao.observeActiveLeases()

    fun observeLeasesByRoom(roomId: Long): Flow<List<LeaseEntity>> =
        leaseDao.observeByRoomId(roomId)

    fun observeMeterReadingsByMonth(billingMonth: YearMonth): Flow<List<MeterReadingEntity>> =
        meterReadingDao.observeByMonth(billingMonth.toString())

    fun observeBillsByRoom(roomId: Long): Flow<List<BillEntity>> =
        billDao.observeByRoomId(roomId)

    fun observeExpenses(billingMonth: YearMonth? = null): Flow<List<ExpenseRecordEntity>> =
        if (billingMonth == null) {
            expenseRecordDao.observeAll()
        } else {
            expenseRecordDao.observeByBillingMonth(billingMonth.toString())
        }

    fun observeRoomStatuses(
        today: LocalDate? = null,
        currentMonth: YearMonth? = null
    ): Flow<List<RoomStatusInfo>> = combine(
        buildingDao.observeAll(),
        roomDao.observeAll(),
        leaseDao.observeActiveLeases(),
        billDao.observeAll()
    ) { buildings, rooms, activeLeases, bills ->
        val effectiveToday = today ?: clockProvider.today()
        val effectiveMonth = currentMonth ?: clockProvider.currentMonth()
        roomStatusResolver.resolveAllRooms(
            buildings = buildings,
            rooms = rooms,
            activeLeases = activeLeases,
            bills = bills,
            today = effectiveToday,
            currentMonth = effectiveMonth
        )
    }

    fun observeDashboardSnapshot(billingMonth: YearMonth? = null): Flow<DashboardSnapshot> =
        combine(
            combine(
                buildingDao.observeAll(),
                roomDao.observeAll(),
                leaseDao.observeActiveLeases()
            ) { buildings, rooms, activeLeases ->
                Triple(buildings, rooms, activeLeases)
            },
            combine(
                billDao.observeAll(),
                paymentRecordDao.observeAll(),
                expenseRecordDao.observeAll()
            ) { bills, payments, expenses ->
                Triple(bills, payments, expenses)
            }
        ) { (buildings, rooms, activeLeases), (bills, payments, expenses) ->
            val effectiveMonth = billingMonth ?: clockProvider.currentMonth()
            dashboardCalculator.calculate(
                currentMonth = effectiveMonth,
                today = clockProvider.today(),
                zoneId = clockProvider.zoneId(),
                buildings = buildings,
                rooms = rooms,
                activeLeases = activeLeases,
                bills = bills,
                payments = payments,
                expenses = expenses
            )
        }

    fun observeBillDetails(billingMonth: YearMonth? = null): Flow<List<BillDetailItem>> =
        combine(
            combine(
                buildingDao.observeAll(),
                roomDao.observeAll(),
                leaseDao.observeAll()
            ) { buildings, rooms, leases ->
                Triple(buildings, rooms, leases)
            },
            combine(
                if (billingMonth == null) billDao.observeAll() else billDao.observeByMonth(billingMonth.toString()),
                meterReadingDao.observeAll(),
                paymentRecordDao.observeAll()
            ) { bills, readings, payments ->
                Triple(bills, readings, payments)
            }
        ) { (buildings, rooms, leases), (bills, readings, payments) ->
            assembleBillDetails(
                bills = bills,
                buildings = buildings,
                rooms = rooms,
                leases = leases,
                readings = readings,
                payments = payments,
                today = clockProvider.today()
            )
        }

    fun observeReportSnapshot(year: Int, selectedMonth: String? = null): Flow<ReportSnapshot> =
        combine(
            combine(
                buildingDao.observeAll(),
                roomDao.observeAll(),
                billDao.observeAll()
            ) { buildings, rooms, bills ->
                Triple(buildings, rooms, bills)
            },
            combine(
                paymentRecordDao.observeAll(),
                expenseRecordDao.observeAll()
            ) { payments, expenses ->
                payments to expenses
            }
        ) { (buildings, rooms, bills), (payments, expenses) ->
            reportAggregator.aggregate(
                year = year,
                selectedMonth = selectedMonth,
                zoneId = clockProvider.zoneId(),
                buildings = buildings,
                rooms = rooms,
                bills = bills,
                payments = payments,
                expenses = expenses
            )
        }

    // --- Suspend Snapshot Queries ---

    suspend fun getBuildings(): List<BuildingEntity> = buildingDao.getAll()

    suspend fun getRooms(): List<RoomEntity> = roomDao.getAll()

    suspend fun getRoomById(roomId: Long): RoomEntity? = roomDao.getById(roomId)

    suspend fun getActiveLeaseByRoom(roomId: Long): LeaseEntity? =
        leaseDao.getActiveLeaseByRoomId(roomId)

    suspend fun getLeasesByRoom(roomId: Long): List<LeaseEntity> =
        leaseDao.getByRoomId(roomId)

    suspend fun getLatestReadingsForLease(leaseId: Long): Pair<Long, Long>? {
        val lease = leaseDao.getById(leaseId) ?: return null
        val latest = meterReadingDao.getLatestForLease(leaseId)
        return meterBillingEngine.resolvePreviousReadings(lease, latest)
    }

    suspend fun getDashboardSnapshot(
        billingMonth: YearMonth = clockProvider.currentMonth()
    ): DashboardSnapshot = dashboardCalculator.calculate(
        currentMonth = billingMonth,
        today = clockProvider.today(),
        zoneId = clockProvider.zoneId(),
        buildings = buildingDao.getAll(),
        rooms = roomDao.getAll(),
        activeLeases = leaseDao.getActiveLeases(),
        bills = billDao.getAll(),
        payments = paymentRecordDao.getAll(),
        expenses = expenseRecordDao.getAll()
    )

    suspend fun getReportSnapshot(
        year: Int,
        selectedMonth: String? = null
    ): ReportSnapshot = reportAggregator.aggregate(
        year = year,
        selectedMonth = selectedMonth,
        zoneId = clockProvider.zoneId(),
        buildings = buildingDao.getAll(),
        rooms = roomDao.getAll(),
        bills = billDao.getAll(),
        payments = paymentRecordDao.getAll(),
        expenses = expenseRecordDao.getAll()
    )

    suspend fun getBillDetails(billingMonth: YearMonth? = null): List<BillDetailItem> {
        val bills = if (billingMonth == null) billDao.getAll() else billDao.getByMonth(billingMonth.toString())
        return assembleBillDetails(
            bills = bills,
            buildings = buildingDao.getAll(),
            rooms = roomDao.getAll(),
            leases = leaseDao.getAll(),
            readings = meterReadingDao.getAll(),
            payments = paymentRecordDao.getAll(),
            today = clockProvider.today()
        )
    }

    suspend fun getBillDetailById(billId: Long): BillDetailItem? {
        val bill = billDao.getById(billId) ?: return null
        val lease = leaseDao.getById(bill.leaseId)
        val room = roomDao.getById(bill.roomId)
        val building = buildingDao.getById(bill.buildingId)
        val reading = meterReadingDao.getByLeaseAndMonth(bill.leaseId, bill.billingMonth)
        val payments = paymentRecordDao.getByBillId(bill.id)
        val today = clockProvider.today()
        val (isOverdue, overdueDays) = computeBillOverdue(bill, today)
        return BillDetailItem(
            bill = bill,
            buildingName = building?.name.orEmpty(),
            roomNumber = room?.roomNumber.orEmpty(),
            tenantName = lease?.tenantName.orEmpty(),
            tenantPhone = lease?.tenantPhone.orEmpty(),
            meterReading = reading,
            payments = payments,
            isOverdue = isOverdue,
            overdueDays = overdueDays
        )
    }

    suspend fun getBatchMeterRows(
        billingMonth: YearMonth,
        buildingId: Long? = null
    ): List<BatchMeterRowState> {
        val monthStr = billingMonth.toString()
        val buildingsById = buildingDao.getAll().associateBy { it.id }
        val roomsById = roomDao.getAll().associateBy { it.id }
        val activeLeases = leaseDao.getActiveLeases()
        val existingMonthReadings = meterReadingDao.getByMonth(monthStr).associateBy { it.leaseId }

        val rows = mutableListOf<BatchMeterRowState>()
        for (lease in activeLeases) {
            val room = roomsById[lease.roomId] ?: continue
            if (buildingId != null && room.buildingId != buildingId) continue
            val startDate = DateUtils.parseLocalDateOrNull(lease.startDate) ?: continue
            if (YearMonth.from(startDate).isAfter(billingMonth)) continue

            val priorReading = meterReadingDao.getLatestBeforeMonth(lease.id, monthStr)
            val (prevWater, prevElectricity) = meterBillingEngine.resolvePreviousReadings(lease, priorReading)
            val existing = existingMonthReadings[lease.id]

            rows += BatchMeterRowState(
                leaseId = lease.id,
                roomId = room.id,
                buildingId = room.buildingId,
                buildingName = buildingsById[room.buildingId]?.name.orEmpty(),
                roomNumber = room.roomNumber,
                tenantName = lease.tenantName,
                prevWaterHundredths = prevWater,
                prevElectricityHundredths = prevElectricity,
                waterUnitPriceCents = existing?.waterUnitPriceCents ?: room.waterUnitPriceCents,
                electricityUnitPriceCents = existing?.electricityUnitPriceCents ?: room.electricityUnitPriceCents,
                existingReadingId = existing?.id,
                currWaterHundredths = existing?.currWaterHundredths,
                currElectricityHundredths = existing?.currElectricityHundredths,
                isWaterMeterReset = existing?.isWaterMeterReset ?: false,
                isElectricityMeterReset = existing?.isElectricityMeterReset ?: false
            )
        }

        return rows.sortedWith(
            compareBy<BatchMeterRowState> { it.buildingName }.thenBy { it.roomNumber }
        )
    }

    // --- Building & Room CRUD ---

    suspend fun saveBuilding(
        id: Long = 0L,
        name: String,
        address: String = "",
        totalFloors: Int = 1,
        notes: String = ""
    ): AppResult<Long> {
        InputValidator.validateRequiredName(name, "楼栋名称").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "楼栋名称无效")
        }
        InputValidator.validateOptionalText(address, "楼栋地址", 128).let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "楼栋地址无效")
        }
        InputValidator.validateOptionalText(notes, "备注").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "备注无效")
        }
        if (totalFloors < 1 || totalFloors > 200) {
            return AppResult.Error("楼层数必须在1到200之间")
        }

        val trimmedName = name.trim()
        val existingWithName = buildingDao.getByName(trimmedName)
        if (existingWithName != null && existingWithName.id != id) {
            return AppResult.Error("楼栋名称“${trimmedName}”已存在")
        }

        val now = clockProvider.nowMillis()
        return if (id == 0L) {
            val newId = buildingDao.insert(
                BuildingEntity(
                    name = trimmedName,
                    address = address.trim(),
                    totalFloors = totalFloors,
                    notes = notes.trim(),
                    createdAt = now,
                    updatedAt = now
                )
            )
            AppResult.Success(newId)
        } else {
            val current = buildingDao.getById(id)
                ?: return AppResult.Error("楼栋不存在")
            buildingDao.update(
                current.copy(
                    name = trimmedName,
                    address = address.trim(),
                    totalFloors = totalFloors,
                    notes = notes.trim(),
                    updatedAt = now
                )
            )
            AppResult.Success(id)
        }
    }

    suspend fun deleteBuilding(buildingId: Long): ValidationResult {
        return try {
            database.withTransaction {
                buildingDao.getById(buildingId)
                    ?: return@withTransaction ValidationResult.Error("楼栋不存在")
                if (roomDao.countByBuildingId(buildingId) > 0) {
                    return@withTransaction ValidationResult.Error("请先删除该楼栋下的全部房间")
                }
                if (billDao.countByBuildingId(buildingId) > 0) {
                    return@withTransaction ValidationResult.Error("该楼栋存在历史账单记录，不可删除")
                }
                if (expenseRecordDao.countByBuildingId(buildingId) > 0) {
                    return@withTransaction ValidationResult.Error("该楼栋存在关联支出记录，不可删除")
                }
                buildingDao.deleteById(buildingId)
                ValidationResult.Valid
            }
        } catch (_: SQLiteConstraintException) {
            ValidationResult.Error("该楼栋仍被历史业务记录引用，不可删除")
        }
    }

    suspend fun saveRoom(
        id: Long = 0L,
        buildingId: Long,
        roomNumber: String,
        floor: Int = 1,
        standardMonthlyRentCents: Long,
        defaultDepositCents: Long,
        waterUnitPriceCents: Long,
        electricityUnitPriceCents: Long,
        internetFeeCents: Long = 0L,
        trashFeeCents: Long = 0L,
        propertyFeeCents: Long = 0L,
        sharedFeeCents: Long = 0L,
        otherFixedFeeCents: Long = 0L,
        notes: String = ""
    ): AppResult<Long> {
        if (buildingDao.getById(buildingId) == null) {
            return AppResult.Error("所属楼栋不存在")
        }
        InputValidator.validateRequiredName(roomNumber, "房号").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "房号无效")
        }
        InputValidator.validateOptionalText(notes, "房间备注").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "房间备注无效")
        }
        if (floor < 1 || floor > 200) {
            return AppResult.Error("所在楼层必须在1到200之间")
        }
        val moneyChecks = listOf(
            "标准月租" to standardMonthlyRentCents,
            "默认押金" to defaultDepositCents,
            "水费单价" to waterUnitPriceCents,
            "电费单价" to electricityUnitPriceCents,
            "网费" to internetFeeCents,
            "垃圾费" to trashFeeCents,
            "物业费" to propertyFeeCents,
            "公摊费" to sharedFeeCents,
            "其他固定杂费" to otherFixedFeeCents
        )
        for ((label, amount) in moneyChecks) {
            if (amount < 0L || amount > MoneyUtils.MAX_MONEY_CENTS) {
                return AppResult.Error("${label}金额无效")
            }
        }

        val trimmedRoomNumber = roomNumber.trim()
        val now = clockProvider.nowMillis()
        return database.withTransaction {
            if (buildingDao.getById(buildingId) == null) {
                return@withTransaction AppResult.Error("所属楼栋不存在")
            }
            val duplicate = roomDao.getByBuildingAndNumber(buildingId, trimmedRoomNumber)
            if (duplicate != null && duplicate.id != id) {
                return@withTransaction AppResult.Error("该楼栋下已存在房号“${trimmedRoomNumber}”")
            }

            if (id == 0L) {
                val newId = roomDao.insert(
                    RoomEntity(
                        buildingId = buildingId,
                        roomNumber = trimmedRoomNumber,
                        floor = floor,
                        standardMonthlyRentCents = standardMonthlyRentCents,
                        defaultDepositCents = defaultDepositCents,
                        waterUnitPriceCents = waterUnitPriceCents,
                        electricityUnitPriceCents = electricityUnitPriceCents,
                        internetFeeCents = internetFeeCents,
                        trashFeeCents = trashFeeCents,
                        propertyFeeCents = propertyFeeCents,
                        sharedFeeCents = sharedFeeCents,
                        otherFixedFeeCents = otherFixedFeeCents,
                        notes = notes.trim(),
                        createdAt = now,
                        updatedAt = now
                    )
                )
                AppResult.Success(newId)
            } else {
                val current = roomDao.getById(id)
                    ?: return@withTransaction AppResult.Error("房间不存在")
                if (current.buildingId != buildingId) {
                    val hasHistory = leaseDao.countByRoomId(id) > 0 ||
                        billDao.countByRoomId(id) > 0 ||
                        meterReadingDao.countByRoomId(id) > 0 ||
                        expenseRecordDao.countByRoomId(id) > 0
                    if (hasHistory) {
                        return@withTransaction AppResult.Error(
                            "该房间已有租约、抄表、账单或支出记录，不可变更所属楼栋"
                        )
                    }
                }
                roomDao.update(
                    current.copy(
                        buildingId = buildingId,
                        roomNumber = trimmedRoomNumber,
                        floor = floor,
                        standardMonthlyRentCents = standardMonthlyRentCents,
                        defaultDepositCents = defaultDepositCents,
                        waterUnitPriceCents = waterUnitPriceCents,
                        electricityUnitPriceCents = electricityUnitPriceCents,
                        internetFeeCents = internetFeeCents,
                        trashFeeCents = trashFeeCents,
                        propertyFeeCents = propertyFeeCents,
                        sharedFeeCents = sharedFeeCents,
                        otherFixedFeeCents = otherFixedFeeCents,
                        notes = notes.trim(),
                        updatedAt = now
                    )
                )
                AppResult.Success(id)
            }
        }
    }

    suspend fun setRoomArchived(roomId: Long, archived: Boolean): ValidationResult {
        return database.withTransaction {
            val room = roomDao.getById(roomId)
                ?: return@withTransaction ValidationResult.Error("房间不存在")
            if (archived && leaseDao.getActiveLeaseByRoomId(roomId) != null) {
                return@withTransaction ValidationResult.Error("该房间当前在租，请先办理退房后再归档停用")
            }
            if (room.isArchived != archived) {
                roomDao.update(
                    room.copy(
                        isArchived = archived,
                        updatedAt = clockProvider.nowMillis()
                    )
                )
            }
            ValidationResult.Valid
        }
    }

    suspend fun deleteRoom(roomId: Long, forceDeleteHistory: Boolean = false): ValidationResult {
        return try {
            database.withTransaction {
                roomDao.getById(roomId)
                    ?: return@withTransaction ValidationResult.Error("房间不存在")
                if (leaseDao.getActiveLeaseByRoomId(roomId) != null) {
                    return@withTransaction ValidationResult.Error("该房间当前已有在租租约，请先办理退房后再删除")
                }
                val hasDependencies = leaseDao.countByRoomId(roomId) > 0 ||
                    billDao.countByRoomId(roomId) > 0 ||
                    meterReadingDao.countByRoomId(roomId) > 0
                if (hasDependencies && !forceDeleteHistory) {
                    return@withTransaction ValidationResult.Error("该房间存在租约、抄表或账单记录，不可直接删除")
                }
                if (hasDependencies) {
                    // Cascade delete child records in strict child-to-parent order
                    paymentRecordDao.deleteByRoomId(roomId)
                    billDao.deleteByRoomId(roomId)
                    meterReadingDao.deleteByRoomId(roomId)
                    leaseDao.deleteByRoomId(roomId)
                }
                expenseRecordDao.clearRoomReference(roomId)
                roomDao.deleteById(roomId)
                ValidationResult.Valid
            }
        } catch (_: SQLiteConstraintException) {
            ValidationResult.Error("该房间仍被业务记录引用，删除失败")
        }
    }

    suspend fun deleteHistoricalLease(leaseId: Long): ValidationResult {
        return try {
            database.withTransaction {
                val lease = leaseDao.getById(leaseId)
                    ?: return@withTransaction ValidationResult.Error("租约记录不存在")
                if (lease.status != LeaseStatus.CHECKED_OUT) {
                    return@withTransaction ValidationResult.Error("当前在租租约不可直接删除，请先办理退房")
                }
                paymentRecordDao.deleteByLeaseId(leaseId)
                billDao.deleteByLeaseId(leaseId)
                meterReadingDao.deleteByLeaseId(leaseId)
                leaseDao.deleteById(leaseId)
                ValidationResult.Valid
            }
        } catch (_: SQLiteConstraintException) {
            ValidationResult.Error("该历史租约仍被其他记录引用，删除失败")
        }
    }

    suspend fun updateLeaseTenantInfo(
        leaseId: Long,
        tenantName: String,
        tenantPhone: String,
        tenantIdCard: String = ""
    ): AppResult<Unit> {
        InputValidator.validateRequiredName(tenantName, "租客姓名").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "租客姓名无效")
        }
        InputValidator.validatePhone(tenantPhone).let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "手机号无效")
        }
        InputValidator.validateOptionalIdCard(tenantIdCard).let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "身份证号无效")
        }

        return database.withTransaction {
            val lease = leaseDao.getById(leaseId)
                ?: return@withTransaction AppResult.Error("租约记录不存在")
            leaseDao.update(
                lease.copy(
                    tenantName = tenantName.trim(),
                    tenantPhone = tenantPhone.trim(),
                    tenantIdCard = InputValidator.normalizeIdCard(tenantIdCard),
                    updatedAt = clockProvider.nowMillis()
                )
            )
            AppResult.Success(Unit)
        }
    }

    // --- Tenant Check-in ---

    suspend fun checkIn(
        roomId: Long,
        tenantName: String,
        tenantPhone: String,
        startDate: String,
        endDate: String,
        paymentCycleMonths: Int = 1,
        monthlyRentDay: Int = 1,
        initialWaterHundredths: Long = 0L,
        initialElectricityHundredths: Long = 0L,
        monthlyRentCents: Long,
        depositCents: Long,
        tenantIdCard: String = ""
    ): AppResult<Long> {
        InputValidator.validateLeaseInput(
            tenantName = tenantName,
            tenantPhone = tenantPhone,
            startDate = startDate,
            endDate = endDate,
            paymentCycleMonths = paymentCycleMonths,
            monthlyRentDay = monthlyRentDay,
            monthlyRentCents = monthlyRentCents,
            depositCents = depositCents,
            initialWaterHundredths = initialWaterHundredths,
            initialElectricityHundredths = initialElectricityHundredths,
            tenantIdCard = tenantIdCard
        ).let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "入住信息无效")
        }

        return database.withTransaction {
            val room = roomDao.getById(roomId)
                ?: return@withTransaction AppResult.Error("房间不存在")
            if (room.isArchived) {
                return@withTransaction AppResult.Error("该房间已归档停用，请先恢复启用后再办理入住")
            }
            val newStartDate = DateUtils.parseLocalDateOrNull(startDate)
                ?: return@withTransaction AppResult.Error("起租日期格式无效")
            val existingLeases = leaseDao.getByRoomId(roomId)
            for (existingLease in existingLeases) {
                if (existingLease.status == LeaseStatus.ACTIVE) {
                    return@withTransaction AppResult.Error("该房间当前已有在租租约，请先办理退房")
                }
                // Actual occupancy ends on checkoutDate (falling back to contract endDate if absent).
                // Same-day turnover (newStartDate == actualEndDate) is allowed; strictly earlier is rejected.
                val actualEndStr = existingLease.checkoutDate ?: existingLease.endDate
                val actualEndDate = DateUtils.parseLocalDateOrNull(actualEndStr) ?: continue
                if (newStartDate.isBefore(actualEndDate)) {
                    return@withTransaction AppResult.Error(
                        "新起租日期（${startDate.trim()}）不能早于历史租约的实际退房日期（$actualEndStr）"
                    )
                }
            }

            val now = clockProvider.nowMillis()
            val leaseId = leaseDao.insert(
                LeaseEntity(
                    roomId = roomId,
                    tenantName = tenantName.trim(),
                    tenantPhone = tenantPhone.trim(),
                    tenantIdCard = InputValidator.normalizeIdCard(tenantIdCard),
                    startDate = startDate.trim(),
                    endDate = endDate.trim(),
                    paymentCycleMonths = paymentCycleMonths,
                    monthlyRentDay = monthlyRentDay,
                    initialWaterHundredths = initialWaterHundredths,
                    initialElectricityHundredths = initialElectricityHundredths,
                    monthlyRentCents = monthlyRentCents,
                    depositCents = depositCents,
                    status = LeaseStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now
                )
            )
            AppResult.Success(leaseId)
        }
    }

    // --- Batch Meter Reading & Bill Generation ---

    private data class PreparedMeterSave(
        val reading: MeterReadingEntity,
        val existingReadingId: Long?,
        val lease: LeaseEntity,
        val room: RoomEntity,
        val billToUpdate: BillEntity?,
        val downstreamReadingsToUpdate: List<MeterReadingEntity>,
        val downstreamBillsToUpdate: List<BillEntity>
    )

    suspend fun saveBatchMeterReadings(
        billingMonth: YearMonth,
        entries: List<BatchMeterEntryInput>
    ): AppResult<Int> {
        if (entries.isEmpty()) {
            return AppResult.Success(0)
        }
        val seenLeases = HashSet<Long>(entries.size)
        for (entry in entries) {
            if (!seenLeases.add(entry.leaseId)) {
                return AppResult.Error("同一租约不能重复提交抄表记录")
            }
        }

        val monthStr = billingMonth.toString()
        val now = clockProvider.nowMillis()

        return database.withTransaction {
            val prepared = mutableListOf<PreparedMeterSave>()

            for (entry in entries) {
                val lease = leaseDao.getById(entry.leaseId)
                    ?: return@withTransaction AppResult.Error("租约不存在（ID=${entry.leaseId}）")
                if (lease.status != LeaseStatus.ACTIVE) {
                    return@withTransaction AppResult.Error("租客“${lease.tenantName}”租约已退房，不能批量抄表")
                }
                if (lease.roomId != entry.roomId) {
                    return@withTransaction AppResult.Error("房间与租约不匹配")
                }
                val room = roomDao.getById(entry.roomId)
                    ?: return@withTransaction AppResult.Error("房间不存在（ID=${entry.roomId}）")

                val prior = meterReadingDao.getLatestBeforeMonth(lease.id, monthStr)
                val (prevWater, prevElectricity) = meterBillingEngine.resolvePreviousReadings(lease, prior)
                val existingReading = meterReadingDao.getByLeaseAndMonth(lease.id, monthStr)

                // Preserve historical unit prices when editing an existing reading (BUG-10);
                // new readings use the room's currently effective prices.
                val effectiveRoomForTarget = if (existingReading != null) {
                    room.copy(
                        waterUnitPriceCents = existingReading.waterUnitPriceCents,
                        electricityUnitPriceCents = existingReading.electricityUnitPriceCents
                    )
                } else {
                    room
                }

                val computed = meterBillingEngine.computeMeterReading(
                    room = effectiveRoomForTarget,
                    leaseId = lease.id,
                    billingMonth = billingMonth,
                    prevWaterHundredths = prevWater,
                    prevElectricityHundredths = prevElectricity,
                    input = entry,
                    recordedAt = now,
                    existingId = existingReading?.id ?: 0L
                )
                val targetReading = when (computed) {
                    is AppResult.Error -> return@withTransaction AppResult.Error(computed.message)
                    is AppResult.Success -> computed.data
                }

                // Target month bill: protect locked (PARTIAL/PAID) bills from fee mismatch (BUG-09)
                val existingBill = billDao.getByLeaseAndMonth(lease.id, monthStr)
                val targetBillToUpdate = if (existingBill != null) {
                    if (meterBillingEngine.isRefreshableOnMeterOrRegenerate(existingBill)) {
                        meterBillingEngine.refreshUnpaidBill(
                            existingBill = existingBill,
                            lease = lease,
                            room = room,
                            billingMonth = billingMonth,
                            meterReading = targetReading,
                            nowMillis = now
                        )
                    } else {
                        val targetFeesConflict = targetReading.waterFeeCents != existingBill.waterCents ||
                            targetReading.electricityFeeCents != existingBill.electricityCents
                        if (targetFeesConflict) {
                            return@withTransaction AppResult.Error(
                                "当前月份（$monthStr）账单已收款或已锁定，修改抄表会导致该月水电费变动，已取消保存"
                            )
                        }
                        null
                    }
                } else {
                    null
                }

                // Rebuild downstream meter reading chain in chronological order (BUG-01)
                val laterReadings = meterReadingDao.getAfterMonth(lease.id, monthStr)
                val downstreamReadingsToUpdate = mutableListOf<MeterReadingEntity>()
                val downstreamBillsToUpdate = mutableListOf<BillEntity>()
                var chainPrevWater = targetReading.currWaterHundredths
                var chainPrevElectricity = targetReading.currElectricityHundredths

                for (later in laterReadings) {
                    val laterMonth = DateUtils.parseYearMonthOrNull(later.billingMonth)
                        ?: return@withTransaction AppResult.Error("后续抄表月份格式无效：${later.billingMonth}")
                    // Preserve the historical unit prices recorded on the downstream meter reading
                    val roomWithHistoricalPrices = room.copy(
                        waterUnitPriceCents = later.waterUnitPriceCents,
                        electricityUnitPriceCents = later.electricityUnitPriceCents
                    )
                    val recomputedResult = meterBillingEngine.computeMeterReading(
                        room = roomWithHistoricalPrices,
                        leaseId = lease.id,
                        billingMonth = laterMonth,
                        prevWaterHundredths = chainPrevWater,
                        prevElectricityHundredths = chainPrevElectricity,
                        input = BatchMeterEntryInput(
                            leaseId = later.leaseId,
                            roomId = later.roomId,
                            currWaterHundredths = later.currWaterHundredths,
                            currElectricityHundredths = later.currElectricityHundredths,
                            isWaterMeterReset = later.isWaterMeterReset,
                            isElectricityMeterReset = later.isElectricityMeterReset
                        ),
                        recordedAt = later.recordedAt,
                        existingId = later.id
                    )
                    val recomputed = when (recomputedResult) {
                        is AppResult.Error -> return@withTransaction AppResult.Error(
                            "修改后导致后续月份（${later.billingMonth}）抄表冲突：${recomputedResult.message}"
                        )
                        is AppResult.Success -> recomputedResult.data
                    }

                    val feesChanged = recomputed.waterFeeCents != later.waterFeeCents ||
                        recomputed.electricityFeeCents != later.electricityFeeCents
                    val readingChanged = recomputed != later

                    val laterBill = billDao.getByLeaseAndMonth(lease.id, later.billingMonth)
                    if (laterBill != null && feesChanged) {
                        if (!meterBillingEngine.isRefreshableOnMeterOrRegenerate(laterBill)) {
                            return@withTransaction AppResult.Error(
                                "后续月份（${later.billingMonth}）账单已收款或已锁定，修改历史抄表会导致该月水电费变动，已取消保存"
                            )
                        }
                        downstreamBillsToUpdate += meterBillingEngine.refreshUnpaidBill(
                            existingBill = laterBill,
                            lease = lease,
                            room = room,
                            billingMonth = laterMonth,
                            meterReading = recomputed,
                            nowMillis = now
                        )
                    }

                    if (readingChanged) {
                        downstreamReadingsToUpdate += recomputed
                    }
                    chainPrevWater = recomputed.currWaterHundredths
                    chainPrevElectricity = recomputed.currElectricityHundredths
                }

                prepared += PreparedMeterSave(
                    reading = targetReading,
                    existingReadingId = existingReading?.id,
                    lease = lease,
                    room = room,
                    billToUpdate = targetBillToUpdate,
                    downstreamReadingsToUpdate = downstreamReadingsToUpdate,
                    downstreamBillsToUpdate = downstreamBillsToUpdate
                )
            }

            // All entries and downstream chains validated cleanly; apply atomically within the transaction
            for (item in prepared) {
                if (item.existingReadingId == null) {
                    meterReadingDao.insert(item.reading)
                } else {
                    meterReadingDao.update(item.reading)
                }
                if (item.billToUpdate != null) {
                    billDao.update(item.billToUpdate)
                }
                for (downstreamReading in item.downstreamReadingsToUpdate) {
                    meterReadingDao.update(downstreamReading)
                }
                for (downstreamBill in item.downstreamBillsToUpdate) {
                    billDao.update(downstreamBill)
                }
            }

            AppResult.Success(prepared.size)
        }
    }

    suspend fun generateMonthlyBills(
        billingMonth: YearMonth,
        buildingId: Long? = null,
        overwriteUnpaid: Boolean = false
    ): AppResult<BillGenerationResult> {
        val monthStr = billingMonth.toString()
        val now = clockProvider.nowMillis()

        return database.withTransaction {
            val activeLeases = leaseDao.getActiveLeases()
            val roomsById = roomDao.getAll().associateBy { it.id }
            val readingsByLeaseId = meterReadingDao.getByMonth(monthStr).associateBy { it.leaseId }
            val existingBillsByLeaseId = billDao.getByMonth(monthStr).associateBy { it.leaseId }

            val plan = meterBillingEngine.planMonthlyBills(
                billingMonth = billingMonth,
                activeLeases = activeLeases,
                roomsById = roomsById,
                meterReadingsByLeaseId = readingsByLeaseId,
                existingBillsByLeaseId = existingBillsByLeaseId,
                buildingIdFilter = buildingId,
                overwriteUnpaid = overwriteUnpaid,
                nowMillis = now
            )

            if (plan.toInsert.isNotEmpty()) {
                billDao.insertAll(plan.toInsert)
            }
            for (updatedBill in plan.toUpdate) {
                billDao.update(updatedBill)
            }

            AppResult.Success(plan.summary)
        }
    }

    suspend fun updateBillAdjustment(
        billId: Long,
        otherAdjustmentCents: Long,
        notes: String
    ): AppResult<Unit> {
        InputValidator.validateOptionalText(notes, "账单备注").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "账单备注无效")
        }
        if (kotlin.math.abs(otherAdjustmentCents) > MoneyUtils.MAX_MONEY_CENTS) {
            return AppResult.Error("调整金额超出允许范围")
        }

        return database.withTransaction {
            val bill = billDao.getById(billId)
                ?: return@withTransaction AppResult.Error("账单不存在")
            if (bill.status == BillStatus.PAID) {
                return@withTransaction AppResult.Error("已结清账单不可调整金额")
            }

            val baseAmount = bill.rentCents + bill.waterCents + bill.electricityCents + bill.fixedMiscCents
            val newTotal = baseAmount + otherAdjustmentCents
            if (newTotal < 0L || newTotal > MoneyUtils.MAX_MONEY_CENTS) {
                return@withTransaction AppResult.Error("调整后账单总额无效")
            }
            if (newTotal < bill.paidAmountCents) {
                return@withTransaction AppResult.Error("调整后总额不能低于已收金额")
            }

            val newStatus = meterBillingEngine.resolveBillStatus(newTotal, bill.paidAmountCents)
            billDao.update(
                bill.copy(
                    otherAdjustmentCents = otherAdjustmentCents,
                    totalAmountCents = newTotal,
                    status = newStatus,
                    notes = notes.trim(),
                    updatedAt = clockProvider.nowMillis()
                )
            )
            AppResult.Success(Unit)
        }
    }

    // --- Payment Write-off ---

    suspend fun recordPayment(
        billId: Long,
        amountCents: Long,
        channel: PaymentChannel,
        notes: String = "",
        paidAtMillis: Long = clockProvider.nowMillis()
    ): AppResult<Long> {
        if (amountCents <= 0L || amountCents > MoneyUtils.MAX_MONEY_CENTS) {
            return AppResult.Error("收款金额必须大于0且不超过1亿元")
        }
        InputValidator.validateOptionalText(notes, "收款备注").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "收款备注无效")
        }

        return database.withTransaction {
            val bill = billDao.getById(billId)
                ?: return@withTransaction AppResult.Error("账单不存在")
            if (bill.status == BillStatus.PAID) {
                return@withTransaction AppResult.Error("该账单已全额结清")
            }

            val remaining = bill.totalAmountCents - bill.paidAmountCents
            if (amountCents > remaining) {
                return@withTransaction AppResult.Error("收款金额不能超过待收余额")
            }

            val paymentId = paymentRecordDao.insert(
                PaymentRecordEntity(
                    billId = bill.id,
                    leaseId = bill.leaseId,
                    amountCents = amountCents,
                    channel = channel,
                    paidAt = paidAtMillis,
                    notes = notes.trim()
                )
            )

            val newPaid = bill.paidAmountCents + amountCents
            val newStatus = meterBillingEngine.resolveBillStatus(bill.totalAmountCents, newPaid)
            billDao.update(
                bill.copy(
                    paidAmountCents = newPaid,
                    status = newStatus,
                    updatedAt = clockProvider.nowMillis()
                )
            )
            AppResult.Success(paymentId)
        }
    }

    // --- Checkout Settlement ---

    private data class CheckoutContext(
        val lease: LeaseEntity,
        val room: RoomEntity,
        val prevWaterHundredths: Long,
        val prevElectricityHundredths: Long,
        val unpaidBills: List<BillEntity>,
        val checkoutMonthStr: String
    )

    /**
     * Shared validation and data loader for both checkout preview and commit (BUG-02),
     * guaranteeing identical scope, meter reading cutoff, and conflict rejection.
     */
    private suspend fun loadCheckoutContext(
        leaseId: Long,
        checkoutDate: String
    ): AppResult<CheckoutContext> {
        val lease = leaseDao.getById(leaseId)
            ?: return AppResult.Error("租约不存在")
        if (lease.status != LeaseStatus.ACTIVE) {
            return AppResult.Error("该租约已退房，不能重复结算")
        }
        val room = roomDao.getById(lease.roomId)
            ?: return AppResult.Error("房间不存在")

        val dateValidation = InputValidator.validateDateOrder(
            startDateStr = lease.startDate,
            endDateStr = checkoutDate,
            startLabel = "起租日期",
            endLabel = "退房日期"
        )
        if (!dateValidation.isValid) {
            return AppResult.Error(dateValidation.errorMessageOrNull ?: "退房日期无效")
        }

        val checkoutLocalDate = DateUtils.parseLocalDateOrNull(checkoutDate)
            ?: return AppResult.Error("退房日期格式无效")
        val checkoutMonthStr = YearMonth.from(checkoutLocalDate).toString()

        val postCheckoutBills = billDao.getAfterMonthByLeaseId(leaseId, checkoutMonthStr)
        val postCheckoutReadings = meterReadingDao.getAfterMonth(leaseId, checkoutMonthStr)
        if (postCheckoutBills.isNotEmpty() || postCheckoutReadings.isNotEmpty()) {
            val conflictMonths = (
                postCheckoutBills.map { it.billingMonth } +
                    postCheckoutReadings.map { it.billingMonth }
                ).distinct().sorted()
            val maxConflictMonth = conflictMonths.last()
            val hasPaidPostBill = postCheckoutBills.any {
                it.paidAmountCents > 0L || it.status == BillStatus.PAID || it.status == BillStatus.PARTIAL
            }
            val msg = if (hasPaidPostBill) {
                "存在晚于退房月份（$checkoutMonthStr）的已收款或已结清账单（${conflictMonths.joinToString("、")}），请将退房日期调整至 $maxConflictMonth 或之后"
            } else {
                "存在晚于退房月份（$checkoutMonthStr）的抄表或账单记录（${conflictMonths.joinToString("、")}），请将退房日期调整至 $maxConflictMonth 或之后"
            }
            return AppResult.Error(msg)
        }

        val latestMeter = meterReadingDao.getLatestUpToMonth(leaseId, checkoutMonthStr)
        val (prevWater, prevElectricity) = meterBillingEngine.resolvePreviousReadings(lease, latestMeter)
        val unpaidBills = billDao.getUnpaidOrPartialUpToMonthByLeaseId(leaseId, checkoutMonthStr)

        return AppResult.Success(
            CheckoutContext(
                lease = lease,
                room = room,
                prevWaterHundredths = prevWater,
                prevElectricityHundredths = prevElectricity,
                unpaidBills = unpaidBills,
                checkoutMonthStr = checkoutMonthStr
            )
        )
    }

    suspend fun previewCheckout(
        leaseId: Long,
        checkoutDate: String,
        checkoutWaterHundredths: Long,
        checkoutElectricityHundredths: Long,
        isWaterMeterReset: Boolean = false,
        isElectricityMeterReset: Boolean = false,
        deductions: List<DeductionItem> = emptyList(),
        remarks: String = ""
    ): AppResult<CheckoutSettlementPreview> = database.withTransaction {
        val ctx = when (val loaded = loadCheckoutContext(leaseId, checkoutDate)) {
            is AppResult.Error -> return@withTransaction AppResult.Error(loaded.message)
            is AppResult.Success -> loaded.data
        }

        checkoutSettlementEngine.calculatePreview(
            lease = ctx.lease,
            room = ctx.room,
            unpaidOrPartialBills = ctx.unpaidBills,
            prevWaterHundredths = ctx.prevWaterHundredths,
            prevElectricityHundredths = ctx.prevElectricityHundredths,
            checkoutDate = checkoutDate,
            checkoutWaterHundredths = checkoutWaterHundredths,
            checkoutElectricityHundredths = checkoutElectricityHundredths,
            isWaterMeterReset = isWaterMeterReset,
            isElectricityMeterReset = isElectricityMeterReset,
            deductions = deductions,
            remarks = remarks
        )
    }

    suspend fun checkoutLease(
        leaseId: Long,
        checkoutDate: String,
        checkoutWaterHundredths: Long,
        checkoutElectricityHundredths: Long,
        isWaterMeterReset: Boolean = false,
        isElectricityMeterReset: Boolean = false,
        deductions: List<DeductionItem> = emptyList(),
        remarks: String = ""
    ): AppResult<CheckoutSettlementPreview> {
        return database.withTransaction {
            val ctx = when (val loaded = loadCheckoutContext(leaseId, checkoutDate)) {
                is AppResult.Error -> return@withTransaction AppResult.Error(loaded.message)
                is AppResult.Success -> loaded.data
            }
            val lease = ctx.lease
            val room = ctx.room
            val unpaidBills = ctx.unpaidBills

            val previewResult = checkoutSettlementEngine.calculatePreview(
                lease = lease,
                room = room,
                unpaidOrPartialBills = unpaidBills,
                prevWaterHundredths = ctx.prevWaterHundredths,
                prevElectricityHundredths = ctx.prevElectricityHundredths,
                checkoutDate = checkoutDate,
                checkoutWaterHundredths = checkoutWaterHundredths,
                checkoutElectricityHundredths = checkoutElectricityHundredths,
                isWaterMeterReset = isWaterMeterReset,
                isElectricityMeterReset = isElectricityMeterReset,
                deductions = deductions,
                remarks = remarks
            )
            val preview = when (previewResult) {
                is AppResult.Error -> return@withTransaction AppResult.Error(previewResult.message)
                is AppResult.Success -> previewResult.data
            }

            val now = clockProvider.nowMillis()
            val allocations = checkoutSettlementEngine.computeBillOffsets(
                unpaidOrPartialBills = unpaidBills,
                depositRemainingForBillsCents = preview.depositRemainingForBillsCents,
                maxBillingMonth = ctx.checkoutMonthStr
            )

            for (allocation in allocations) {
                if (allocation.offsetCents <= 0L) continue
                paymentRecordDao.insert(
                    PaymentRecordEntity(
                        billId = allocation.bill.id,
                        leaseId = lease.id,
                        amountCents = allocation.offsetCents,
                        channel = PaymentChannel.DEPOSIT_OFFSET,
                        paidAt = now,
                        notes = "退房押金抵扣"
                    )
                )
                val newPaid = allocation.bill.paidAmountCents + allocation.offsetCents
                val newStatus = if (newPaid >= allocation.bill.totalAmountCents) {
                    BillStatus.PAID
                } else {
                    BillStatus.PARTIAL
                }
                billDao.update(
                    allocation.bill.copy(
                        paidAmountCents = newPaid,
                        status = newStatus,
                        updatedAt = now
                    )
                )
            }

            val deductionNotesJson = checkoutSettlementEngine.encodeDeductionNotes(
                deductions = preview.deductions,
                remarks = preview.remarks
            )

            leaseDao.update(
                lease.copy(
                    status = LeaseStatus.CHECKED_OUT,
                    checkoutDate = preview.checkoutDate,
                    checkoutWaterHundredths = preview.checkoutWaterHundredths,
                    checkoutElectricityHundredths = preview.checkoutElectricityHundredths,
                    checkoutWaterFeeCents = preview.finalWaterFeeCents,
                    checkoutElectricityFeeCents = preview.finalElectricityFeeCents,
                    checkoutUnpaidBillsCents = preview.unpaidBillsCents,
                    checkoutDeductionCents = preview.totalDeductionsCents,
                    checkoutDeductionNotes = deductionNotesJson,
                    depositRefundCents = preview.depositRefundCents,
                    updatedAt = now
                )
            )

            AppResult.Success(preview)
        }
    }

    // --- Expense CRUD ---

    suspend fun recordExpense(
        category: ExpenseCategory,
        amountCents: Long,
        expenseDate: String,
        buildingId: Long? = null,
        roomId: Long? = null,
        description: String = ""
    ): AppResult<Long> {
        if (amountCents <= 0L || amountCents > MoneyUtils.MAX_MONEY_CENTS) {
            return AppResult.Error("支出金额必须大于0且不超过1亿元")
        }
        val parsedDate = DateUtils.parseLocalDateOrNull(expenseDate)
            ?: return AppResult.Error("支出日期格式无效（需为 YYYY-MM-DD）")
        InputValidator.validateOptionalText(description, "支出说明").let {
            if (!it.isValid) return AppResult.Error(it.errorMessageOrNull ?: "支出说明无效")
        }

        var resolvedBuildingId = buildingId
        if (roomId != null) {
            val room = roomDao.getById(roomId)
                ?: return AppResult.Error("关联房间不存在")
            if (resolvedBuildingId != null && resolvedBuildingId != room.buildingId) {
                return AppResult.Error("关联房间不属于所选楼栋")
            }
            resolvedBuildingId = room.buildingId
        } else if (resolvedBuildingId != null) {
            buildingDao.getById(resolvedBuildingId)
                ?: return AppResult.Error("关联楼栋不存在")
        }

        val id = expenseRecordDao.insert(
            ExpenseRecordEntity(
                buildingId = resolvedBuildingId,
                roomId = roomId,
                category = category,
                amountCents = amountCents,
                expenseDate = parsedDate.toString(),
                description = description.trim(),
                createdAt = clockProvider.nowMillis()
            )
        )
        return AppResult.Success(id)
    }

    suspend fun deleteExpense(expenseId: Long): ValidationResult {
        val deletedRows = expenseRecordDao.deleteById(expenseId)
        return if (deletedRows > 0) {
            ValidationResult.Valid
        } else {
            ValidationResult.Error("支出记录不存在")
        }
    }

    // --- Internal Helpers ---

    private fun assembleBillDetails(
        bills: List<BillEntity>,
        buildings: List<BuildingEntity>,
        rooms: List<RoomEntity>,
        leases: List<LeaseEntity>,
        readings: List<MeterReadingEntity>,
        payments: List<PaymentRecordEntity>,
        today: LocalDate
    ): List<BillDetailItem> {
        val buildingsById = buildings.associateBy { it.id }
        val roomsById = rooms.associateBy { it.id }
        val leasesById = leases.associateBy { it.id }
        val readingsByKey = readings.associateBy { it.leaseId to it.billingMonth }
        val paymentsByBillId = payments.groupBy { it.billId }

        return bills.map { bill ->
            val lease = leasesById[bill.leaseId]
            val room = roomsById[bill.roomId]
            val building = buildingsById[bill.buildingId]
            val reading = readingsByKey[bill.leaseId to bill.billingMonth]
            val billPayments = paymentsByBillId[bill.id].orEmpty()
            val (isOverdue, overdueDays) = computeBillOverdue(bill, today)
            BillDetailItem(
                bill = bill,
                buildingName = building?.name.orEmpty(),
                roomNumber = room?.roomNumber.orEmpty(),
                tenantName = lease?.tenantName.orEmpty(),
                tenantPhone = lease?.tenantPhone.orEmpty(),
                meterReading = reading,
                payments = billPayments,
                isOverdue = isOverdue,
                overdueDays = overdueDays
            )
        }
    }

    private fun computeBillOverdue(bill: BillEntity, today: LocalDate): Pair<Boolean, Long> {
        if (bill.status == BillStatus.PAID || bill.totalAmountCents <= bill.paidAmountCents) {
            return false to 0L
        }
        val dueDate = DateUtils.parseLocalDateOrNull(bill.dueDate) ?: return false to 0L
        return if (dueDate.isBefore(today)) {
            true to DateUtils.daysBetween(dueDate, today)
        } else {
            false to 0L
        }
    }
}
