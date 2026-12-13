package com.aptledger.app.ui.properties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.CheckoutSettlementPreview
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.model.LeaseStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.model.RoomStatusInfo
import com.aptledger.app.domain.model.ValidationResult
import com.aptledger.app.domain.service.CheckoutSettlementEngine
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.MoneyUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PropertiesUiState(
    val buildings: List<BuildingEntity> = emptyList(),
    val rooms: List<RoomStatusInfo> = emptyList(),
    val selectedBuildingId: Long? = null,
    val selectedStatusFilter: RoomStatus? = null,
    val showArchived: Boolean = false,
    val archivedRoomCount: Int = 0,
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null
)

data class RoomDetailUiState(
    val room: RoomEntity? = null,
    val building: BuildingEntity? = null,
    val statusInfo: RoomStatusInfo? = null,
    val activeLease: LeaseEntity? = null,
    val historicalLeases: List<LeaseEntity> = emptyList(),
    val roomBills: List<BillEntity> = emptyList(),
    val prevWaterHundredths: Long = 0L,
    val prevElectricityHundredths: Long = 0L,
    val checkoutPreview: CheckoutSettlementPreview? = null,
    val checkoutPreviewError: String? = null,
    val billForPayment: BillDetailItem? = null,
    val isSubmitting: Boolean = false,
    val isDeleted: Boolean = false,
    val feedbackMessage: String? = null
)

class PropertiesViewModel(
    private val repository: ApartmentRepository,
    val clockProvider: ClockProvider,
    val checkoutSettlementEngine: CheckoutSettlementEngine
) : ViewModel() {

    private val selectedBuildingIdFlow = MutableStateFlow<Long?>(null)
    private val selectedStatusFilterFlow = MutableStateFlow<RoomStatus?>(null)
    private val showArchivedFlow = MutableStateFlow(false)
    private val isSubmittingFlow = MutableStateFlow(false)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private var prevReadingsJob: Job? = null
    private var checkoutPreviewJob: Job? = null

    val listUiState: StateFlow<PropertiesUiState> = combine(
        combine(
            repository.observeBuildings(),
            repository.observeRoomStatuses(),
            selectedBuildingIdFlow,
            selectedStatusFilterFlow,
            showArchivedFlow
        ) { buildings, allRooms, buildingId, statusFilter, showArchived ->
            arrayOf(buildings, allRooms, buildingId, statusFilter, showArchived)
        },
        isSubmittingFlow,
        feedbackFlow
    ) { part1, submitting, feedback ->
        @Suppress("UNCHECKED_CAST")
        val buildings = part1[0] as List<BuildingEntity>
        @Suppress("UNCHECKED_CAST")
        val allRooms = part1[1] as List<RoomStatusInfo>
        val buildingId = part1[2] as Long?
        val statusFilter = part1[3] as RoomStatus?
        val showArchived = part1[4] as Boolean

        val archivedCount = allRooms.count { info ->
            info.room.isArchived && (buildingId == null || info.room.buildingId == buildingId)
        }
        val filtered = allRooms.filter { info ->
            val matchBuilding = buildingId == null || info.room.buildingId == buildingId
            val matchArchive = if (showArchived) info.room.isArchived else !info.room.isArchived
            val matchStatus = showArchived || statusFilter == null || info.primaryStatus == statusFilter
            matchBuilding && matchArchive && matchStatus
        }.sortedWith(compareBy<RoomStatusInfo> { it.buildingName }.thenBy { it.room.roomNumber })

        PropertiesUiState(
            buildings = buildings,
            rooms = filtered,
            selectedBuildingId = buildingId,
            selectedStatusFilter = statusFilter,
            showArchived = showArchived,
            archivedRoomCount = archivedCount,
            isSubmitting = submitting,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PropertiesUiState()
    )

    fun selectBuilding(buildingId: Long?) {
        selectedBuildingIdFlow.value = buildingId
    }

    fun selectStatusFilter(status: RoomStatus?) {
        showArchivedFlow.value = false
        selectedStatusFilterFlow.value = status
    }

    fun setShowArchived(show: Boolean) {
        showArchivedFlow.value = show
    }

    fun saveBuilding(
        id: Long = 0L,
        name: String,
        address: String,
        totalFloors: Int,
        notes: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                when (val res = repository.saveBuilding(id, name, address, totalFloors, notes)) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        feedbackFlow.value = if (id == 0L) "楼栋添加成功" else "楼栋已更新"
                        onSuccess()
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun deleteBuilding(buildingId: Long) {
        viewModelScope.launch {
            try {
                when (val res = repository.deleteBuilding(buildingId)) {
                    is ValidationResult.Error -> feedbackFlow.value = res.message
                    ValidationResult.Valid -> {
                        if (selectedBuildingIdFlow.value == buildingId) {
                            selectedBuildingIdFlow.value = null
                        }
                        feedbackFlow.value = "楼栋已删除"
                    }
                }
            } catch (e: Exception) {
                feedbackFlow.value = "删除楼栋失败：${e.message ?: "该楼栋仍被业务记录引用"}"
            }
        }
    }

    fun saveRoom(
        id: Long = 0L,
        buildingId: Long,
        roomNumber: String,
        floor: Int,
        standardMonthlyRentCents: Long,
        defaultDepositCents: Long,
        waterUnitPriceCents: Long,
        electricityUnitPriceCents: Long,
        internetFeeCents: Long,
        trashFeeCents: Long,
        propertyFeeCents: Long,
        sharedFeeCents: Long,
        otherFixedFeeCents: Long,
        notes: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                val res = repository.saveRoom(
                    id = id,
                    buildingId = buildingId,
                    roomNumber = roomNumber,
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
                    notes = notes
                )
                when (res) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        feedbackFlow.value = if (id == 0L) "房间添加成功" else "房间配置已更新"
                        onSuccess()
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    // --- Room Detail Operations ---

    private val detailPrevReadingsFlow = MutableStateFlow(0L to 0L)
    private val checkoutPreviewFlow = MutableStateFlow<CheckoutSettlementPreview?>(null)
    private val checkoutPreviewErrorFlow = MutableStateFlow<String?>(null)
    private val detailBillToPayFlow = MutableStateFlow<BillDetailItem?>(null)
    private val deletedRoomIdFlow = MutableStateFlow<Long?>(null)

    fun observeRoomDetail(roomId: Long): StateFlow<RoomDetailUiState> {
        // Reset stale transient state belonging to previously viewed rooms without clearing
        // an unconsumed deletion event for this specific roomId.
        checkoutPreviewFlow.value = null
        checkoutPreviewErrorFlow.value = null
        detailBillToPayFlow.value = null
        if (deletedRoomIdFlow.value != null && deletedRoomIdFlow.value != roomId) {
            deletedRoomIdFlow.value = null
        }

        refreshPrevReadingsForRoom(roomId)
        val reactiveLeasesFlow = repository.observeLeasesByRoom(roomId).onEach {
            refreshPrevReadingsForRoom(roomId)
        }
        val reactiveBillsAndMetersFlow = repository.observeBillDetails(null).onEach {
            refreshPrevReadingsForRoom(roomId)
        }
        return combine(
            combine(
                repository.observeBuildings(),
                repository.observeRoomStatuses(),
                reactiveLeasesFlow,
                repository.observeBillsByRoom(roomId),
                reactiveBillsAndMetersFlow
            ) { buildings, statuses, leases, bills, _ ->
                arrayOf(buildings, statuses, leases, bills)
            },
            combine(
                detailPrevReadingsFlow,
                checkoutPreviewFlow,
                checkoutPreviewErrorFlow,
                detailBillToPayFlow,
                deletedRoomIdFlow
            ) { prev, preview, previewErr, payBill, deletedRoomId ->
                arrayOf(prev, preview, previewErr, payBill, deletedRoomId)
            },
            isSubmittingFlow,
            feedbackFlow
        ) { part1, part2, submitting, feedback ->
            @Suppress("UNCHECKED_CAST")
            val buildings = part1[0] as List<BuildingEntity>
            @Suppress("UNCHECKED_CAST")
            val statuses = part1[1] as List<RoomStatusInfo>
            @Suppress("UNCHECKED_CAST")
            val leases = part1[2] as List<LeaseEntity>
            @Suppress("UNCHECKED_CAST")
            val bills = part1[3] as List<BillEntity>

            @Suppress("UNCHECKED_CAST")
            val prevPair = part2[0] as Pair<Long, Long>
            val preview = part2[1] as CheckoutSettlementPreview?
            val previewErr = part2[2] as String?
            val payBill = part2[3] as BillDetailItem?
            val deletedRoomId = part2[4] as Long?

            val statusInfo = statuses.find { it.room.id == roomId }
            val room = statusInfo?.room
            val building = room?.let { r -> buildings.find { it.id == r.buildingId } }
            val activeLease = leases.firstOrNull { it.status == LeaseStatus.ACTIVE }
            val historicalLeases = leases.filter { it.status == LeaseStatus.CHECKED_OUT }
                .sortedByDescending { it.checkoutDate ?: it.endDate }

            RoomDetailUiState(
                room = room,
                building = building,
                statusInfo = statusInfo,
                activeLease = activeLease,
                historicalLeases = historicalLeases,
                roomBills = bills.sortedByDescending { it.billingMonth },
                prevWaterHundredths = prevPair.first,
                prevElectricityHundredths = prevPair.second,
                checkoutPreview = preview,
                checkoutPreviewError = previewErr,
                billForPayment = payBill,
                isSubmitting = submitting,
                isDeleted = deletedRoomId == roomId,
                feedbackMessage = feedback
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RoomDetailUiState()
        )
    }

    fun refreshPrevReadingsForRoom(roomId: Long) {
        prevReadingsJob?.cancel()
        prevReadingsJob = viewModelScope.launch {
            val active = repository.getActiveLeaseByRoom(roomId)
            if (active != null) {
                val pair = repository.getLatestReadingsForLease(active.id) ?: (0L to 0L)
                detailPrevReadingsFlow.value = pair
            } else {
                detailPrevReadingsFlow.value = 0L to 0L
            }
        }
    }

    fun setRoomArchived(roomId: Long, archived: Boolean) {
        viewModelScope.launch {
            try {
                when (val res = repository.setRoomArchived(roomId, archived)) {
                    is ValidationResult.Error -> feedbackFlow.value = res.message
                    ValidationResult.Valid -> {
                        feedbackFlow.value = if (archived) "房间已归档停用（历史报表已保留）" else "房间已恢复启用"
                    }
                }
            } catch (e: Exception) {
                feedbackFlow.value = "操作失败：${e.message ?: "请稍后重试"}"
            }
        }
    }

    fun consumeRoomDeleted(roomId: Long) {
        if (deletedRoomIdFlow.value == roomId) {
            deletedRoomIdFlow.value = null
        }
    }

    fun deleteRoom(roomId: Long, forceDeleteHistory: Boolean = false) {
        viewModelScope.launch {
            try {
                when (val res = repository.deleteRoom(roomId, forceDeleteHistory)) {
                    is ValidationResult.Error -> feedbackFlow.value = res.message
                    ValidationResult.Valid -> {
                        deletedRoomIdFlow.value = roomId
                        feedbackFlow.value = if (forceDeleteHistory) "房间及历史记录已彻底删除" else "房间已删除"
                    }
                }
            } catch (e: Exception) {
                feedbackFlow.value = "删除房间失败：${e.message ?: "请稍后重试"}"
            }
        }
    }

    fun deleteHistoricalLease(leaseId: Long) {
        viewModelScope.launch {
            try {
                when (val res = repository.deleteHistoricalLease(leaseId)) {
                    is ValidationResult.Error -> feedbackFlow.value = res.message
                    ValidationResult.Valid -> {
                        feedbackFlow.value = "历史租约及关联记录已删除"
                    }
                }
            } catch (e: Exception) {
                feedbackFlow.value = "删除历史租约失败：${e.message ?: "请稍后重试"}"
            }
        }
    }

    fun updateTenantInfo(
        leaseId: Long,
        tenantName: String,
        tenantPhone: String,
        tenantIdCard: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                when (
                    val res = repository.updateLeaseTenantInfo(
                        leaseId = leaseId,
                        tenantName = tenantName,
                        tenantPhone = tenantPhone,
                        tenantIdCard = tenantIdCard
                    )
                ) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        feedbackFlow.value = "租客信息已更新"
                        onSuccess()
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun checkIn(
        roomId: Long,
        tenantName: String,
        tenantPhone: String,
        tenantIdCard: String = "",
        startDate: String,
        endDate: String,
        paymentCycleMonths: Int,
        monthlyRentDay: Int,
        initialWaterHundredths: Long,
        initialElectricityHundredths: Long,
        monthlyRentCents: Long,
        depositCents: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                val res = repository.checkIn(
                    roomId = roomId,
                    tenantName = tenantName,
                    tenantPhone = tenantPhone,
                    tenantIdCard = tenantIdCard,
                    startDate = startDate,
                    endDate = endDate,
                    paymentCycleMonths = paymentCycleMonths,
                    monthlyRentDay = monthlyRentDay,
                    initialWaterHundredths = initialWaterHundredths,
                    initialElectricityHundredths = initialElectricityHundredths,
                    monthlyRentCents = monthlyRentCents,
                    depositCents = depositCents
                )
                when (res) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        refreshPrevReadingsForRoom(roomId)
                        feedbackFlow.value = "办理入住成功"
                        onSuccess()
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun updateCheckoutPreview(
        leaseId: Long,
        checkoutDate: String,
        checkoutWaterText: String,
        checkoutElectricityText: String,
        isWaterReset: Boolean,
        isElectricityReset: Boolean,
        deductions: List<DeductionItem>,
        remarks: String
    ) {
        checkoutPreviewJob?.cancel()
        val waterHundredths = MoneyUtils.parseReadingToHundredths(checkoutWaterText)
        val elecHundredths = MoneyUtils.parseReadingToHundredths(checkoutElectricityText)
        if (waterHundredths == null || elecHundredths == null) {
            checkoutPreviewFlow.value = null
            checkoutPreviewErrorFlow.value = if (checkoutWaterText.isBlank() || checkoutElectricityText.isBlank()) {
                null
            } else {
                "水电表读数格式无效"
            }
            return
        }
        checkoutPreviewJob = viewModelScope.launch {
            when (val res = repository.previewCheckout(
                leaseId = leaseId,
                checkoutDate = checkoutDate,
                checkoutWaterHundredths = waterHundredths,
                checkoutElectricityHundredths = elecHundredths,
                isWaterMeterReset = isWaterReset,
                isElectricityMeterReset = isElectricityReset,
                deductions = deductions,
                remarks = remarks
            )) {
                is AppResult.Error -> {
                    checkoutPreviewFlow.value = null
                    checkoutPreviewErrorFlow.value = res.message
                }
                is AppResult.Success -> {
                    checkoutPreviewFlow.value = res.data
                    checkoutPreviewErrorFlow.value = null
                }
            }
        }
    }

    fun confirmCheckout(
        roomId: Long,
        leaseId: Long,
        checkoutDate: String,
        checkoutWaterHundredths: Long,
        checkoutElectricityHundredths: Long,
        isWaterReset: Boolean,
        isElectricityReset: Boolean,
        deductions: List<DeductionItem>,
        remarks: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                when (val res = repository.checkoutLease(
                    leaseId = leaseId,
                    checkoutDate = checkoutDate,
                    checkoutWaterHundredths = checkoutWaterHundredths,
                    checkoutElectricityHundredths = checkoutElectricityHundredths,
                    isWaterMeterReset = isWaterReset,
                    isElectricityMeterReset = isElectricityReset,
                    deductions = deductions,
                    remarks = remarks
                )) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        checkoutPreviewFlow.value = null
                        checkoutPreviewErrorFlow.value = null
                        refreshPrevReadingsForRoom(roomId)
                        val refund = res.data.depositRefundCents
                        val refundHint = if (refund >= 0L) {
                            "应退押金 ${MoneyUtils.formatYuan(refund)}"
                        } else {
                            "租客需补缴 ${MoneyUtils.formatYuan(-refund)}"
                        }
                        feedbackFlow.value = "退房结算已完成（$refundHint）"
                        onSuccess()
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun openDetailPayment(billId: Long) {
        viewModelScope.launch {
            detailBillToPayFlow.value = repository.getBillDetailById(billId)
        }
    }

    fun dismissDetailPayment() {
        detailBillToPayFlow.value = null
    }

    fun submitDetailPayment(
        billId: Long,
        amountCents: Long,
        channel: PaymentChannel,
        notes: String,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                when (val res = repository.recordPayment(billId, amountCents, channel, notes)) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        detailBillToPayFlow.value = null
                        feedbackFlow.value = "收款登记成功"
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    override fun onCleared() {
        prevReadingsJob?.cancel()
        checkoutPreviewJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(
            repository: ApartmentRepository,
            clockProvider: ClockProvider,
            checkoutSettlementEngine: CheckoutSettlementEngine
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PropertiesViewModel(repository, clockProvider, checkoutSettlementEngine) as T
            }
        }
    }
}
