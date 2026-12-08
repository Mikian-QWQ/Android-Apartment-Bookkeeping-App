package com.aptledger.app.ui.billing

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BatchMeterEntryInput
import com.aptledger.app.domain.model.BatchMeterRowState
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.share.BillImageGenerator
import com.aptledger.app.share.BillTextFormatter
import com.aptledger.app.share.ShareHelper
import com.aptledger.app.share.ShareLaunchOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth

enum class BillingTab(val label: String) {
    BILLS("月度账单"),
    BATCH_METER("批量抄表")
}

data class EditableMeterRow(
    val row: BatchMeterRowState,
    val currWaterInput: String,
    val currElecInput: String,
    val isWaterReset: Boolean,
    val isElecReset: Boolean
) {
    val parsedWaterHundredths: Long?
        get() = if (currWaterInput.isBlank()) null else MoneyUtils.parseReadingToHundredths(currWaterInput)

    val parsedElecHundredths: Long?
        get() = if (currElecInput.isBlank()) null else MoneyUtils.parseReadingToHundredths(currElecInput)

    val waterError: String?
        get() {
            if (currWaterInput.isBlank()) return null
            val curr = parsedWaterHundredths ?: return "水表格式无效"
            return InputValidator.validateMeterReadingPair(
                prevHundredths = row.prevWaterHundredths,
                currHundredths = curr,
                isReset = isWaterReset,
                meterLabel = "水表"
            ).errorMessageOrNull
        }

    val elecError: String?
        get() {
            if (currElecInput.isBlank()) return null
            val curr = parsedElecHundredths ?: return "电表格式无效"
            return InputValidator.validateMeterReadingPair(
                prevHundredths = row.prevElectricityHundredths,
                currHundredths = curr,
                isReset = isElecReset,
                meterLabel = "电表"
            ).errorMessageOrNull
        }

    val waterUsageHundredths: Long?
        get() {
            val curr = parsedWaterHundredths ?: return null
            if (waterError != null) return null
            return if (isWaterReset) curr else curr - row.prevWaterHundredths
        }

    val elecUsageHundredths: Long?
        get() {
            val curr = parsedElecHundredths ?: return null
            if (elecError != null) return null
            return if (isElecReset) curr else curr - row.prevElectricityHundredths
        }

    val waterFeeCents: Long?
        get() = waterUsageHundredths?.let { MoneyUtils.computeUtilityFeeCents(it, row.waterUnitPriceCents) }

    val elecFeeCents: Long?
        get() = elecUsageHundredths?.let { MoneyUtils.computeUtilityFeeCents(it, row.electricityUnitPriceCents) }
}

data class ShareSheetState(
    val billDetail: BillDetailItem,
    val formattedText: String,
    val previewBitmap: Bitmap? = null,
    val isGeneratingImage: Boolean = false,
    val imageError: String? = null
)

data class BillingUiState(
    val activeTab: BillingTab = BillingTab.BILLS,
    val selectedMonth: YearMonth,
    val buildings: List<BuildingEntity> = emptyList(),
    val selectedBuildingId: Long? = null,
    val selectedStatusFilter: BillStatus? = null,
    val bills: List<BillDetailItem> = emptyList(),
    val meterRows: List<EditableMeterRow> = emptyList(),
    val isLoadingMeters: Boolean = false,
    val isBusy: Boolean = false,
    val isSubmitting: Boolean = false,
    val billForPayment: BillDetailItem? = null,
    val billForAdjustment: BillDetailItem? = null,
    val shareSheetState: ShareSheetState? = null,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class BillingViewModel(
    private val repository: ApartmentRepository,
    private val clockProvider: ClockProvider,
    private val billTextFormatter: BillTextFormatter,
    private val billImageGenerator: BillImageGenerator,
    private val shareHelper: ShareHelper,
    initialTab: BillingTab = BillingTab.BILLS
) : ViewModel() {

    private val activeTabFlow = MutableStateFlow(initialTab)
    private val selectedMonthFlow = MutableStateFlow(clockProvider.currentMonth())
    private val selectedBuildingIdFlow = MutableStateFlow<Long?>(null)
    private val selectedStatusFilterFlow = MutableStateFlow<BillStatus?>(null)
    private val meterRowsFlow = MutableStateFlow<List<EditableMeterRow>>(emptyList())
    private val isLoadingMetersFlow = MutableStateFlow(false)
    private val isBusyFlow = MutableStateFlow(false)
    private val isSubmittingFlow = MutableStateFlow(false)
    private val billForPaymentFlow = MutableStateFlow<BillDetailItem?>(null)
    private val billForAdjustmentFlow = MutableStateFlow<BillDetailItem?>(null)
    private val shareSheetStateFlow = MutableStateFlow<ShareSheetState?>(null)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private var meterRefreshJob: Job? = null
    private var shareImageJob: Job? = null

    private val buildingsFlow = repository.observeBuildings()
    private val rawBillsFlow = selectedMonthFlow.flatMapLatest { month ->
        repository.observeBillDetails(month)
    }

    private val filteredBillsFlow = combine(
        rawBillsFlow,
        selectedBuildingIdFlow,
        selectedStatusFilterFlow
    ) { bills, buildingId, statusFilter ->
        bills.filter { item ->
            val matchBuilding = buildingId == null || item.bill.buildingId == buildingId
            val matchStatus = statusFilter == null || item.bill.status == statusFilter
            matchBuilding && matchStatus
        }.sortedWith(
            compareByDescending<BillDetailItem> { it.isOverdue }
                .thenBy { it.bill.status == BillStatus.PAID }
                .thenBy { it.buildingName }
                .thenBy { it.roomNumber }
        )
    }

    val uiState: StateFlow<BillingUiState> = combine(
        combine(
            activeTabFlow,
            selectedMonthFlow,
            buildingsFlow,
            selectedBuildingIdFlow,
            selectedStatusFilterFlow
        ) { tab, month, buildings, buildingId, statusFilter ->
            arrayOf(tab, month, buildings, buildingId, statusFilter)
        },
        combine(
            filteredBillsFlow,
            meterRowsFlow,
            isLoadingMetersFlow,
            isBusyFlow,
            isSubmittingFlow
        ) { bills, meterRows, loadingMeters, busy, submitting ->
            arrayOf(bills, meterRows, loadingMeters, busy, submitting)
        },
        combine(
            billForPaymentFlow,
            billForAdjustmentFlow,
            shareSheetStateFlow,
            feedbackFlow
        ) { payBill, adjBill, shareState, feedback ->
            arrayOf(payBill, adjBill, shareState, feedback)
        }
    ) { part1, part2, part3 ->
        @Suppress("UNCHECKED_CAST")
        BillingUiState(
            activeTab = part1[0] as BillingTab,
            selectedMonth = part1[1] as YearMonth,
            buildings = part1[2] as List<BuildingEntity>,
            selectedBuildingId = part1[3] as Long?,
            selectedStatusFilter = part1[4] as BillStatus?,
            bills = part2[0] as List<BillDetailItem>,
            meterRows = part2[1] as List<EditableMeterRow>,
            isLoadingMeters = part2[2] as Boolean,
            isBusy = part2[3] as Boolean,
            isSubmitting = part2[4] as Boolean,
            billForPayment = part3[0] as BillDetailItem?,
            billForAdjustment = part3[1] as BillDetailItem?,
            shareSheetState = part3[2] as ShareSheetState?,
            feedbackMessage = part3[3] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BillingUiState(
            activeTab = initialTab,
            selectedMonth = clockProvider.currentMonth()
        )
    )

    init {
        viewModelScope.launch {
            combine(
                selectedMonthFlow,
                selectedBuildingIdFlow,
                repository.observeBuildings(),
                repository.observeRooms(),
                repository.observeActiveLeases()
            ) { month, buildingId, _, _, _ ->
                month to buildingId
            }.flatMapLatest { (month, buildingId) ->
                repository.observeMeterReadingsByMonth(month).combine(
                    MutableStateFlow(month to buildingId)
                ) { _, pair -> pair }
            }.collect { (month, buildingId) ->
                refreshBatchMeterRowsInternal(month, buildingId)
            }
        }
    }

    fun selectTab(tab: BillingTab) {
        activeTabFlow.value = tab
        if (tab == BillingTab.BATCH_METER) {
            refreshBatchMeterRows()
        }
    }

    fun prevMonth() {
        selectedMonthFlow.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        selectedMonthFlow.update { it.plusMonths(1) }
    }

    fun resetCurrentMonth() {
        selectedMonthFlow.value = clockProvider.currentMonth()
    }

    fun selectBuilding(buildingId: Long?) {
        selectedBuildingIdFlow.value = buildingId
    }

    fun selectStatusFilter(status: BillStatus?) {
        selectedStatusFilterFlow.value = status
    }

    fun refreshBatchMeterRows() {
        refreshBatchMeterRowsInternal(
            billingMonth = selectedMonthFlow.value,
            buildingId = selectedBuildingIdFlow.value
        )
    }

    private fun refreshBatchMeterRowsInternal(
        billingMonth: YearMonth,
        buildingId: Long?
    ) {
        meterRefreshJob?.cancel()
        meterRefreshJob = viewModelScope.launch {
            isLoadingMetersFlow.value = true
            try {
                val rows = repository.getBatchMeterRows(
                    billingMonth = billingMonth,
                    buildingId = buildingId
                )
                meterRowsFlow.value = rows.map { r ->
                    EditableMeterRow(
                        row = r,
                        currWaterInput = r.currWaterHundredths?.let { MoneyUtils.formatReading(it) } ?: "",
                        currElecInput = r.currElectricityHundredths?.let { MoneyUtils.formatReading(it) } ?: "",
                        isWaterReset = r.isWaterMeterReset,
                        isElecReset = r.isElectricityMeterReset
                    )
                }
            } finally {
                isLoadingMetersFlow.value = false
            }
        }
    }

    fun updateMeterWaterInput(leaseId: Long, value: String) {
        meterRowsFlow.update { list ->
            list.map { item ->
                if (item.row.leaseId == leaseId) item.copy(currWaterInput = value) else item
            }
        }
    }

    fun updateMeterElecInput(leaseId: Long, value: String) {
        meterRowsFlow.update { list ->
            list.map { item ->
                if (item.row.leaseId == leaseId) item.copy(currElecInput = value) else item
            }
        }
    }

    fun toggleWaterReset(leaseId: Long, reset: Boolean) {
        meterRowsFlow.update { list ->
            list.map { item ->
                if (item.row.leaseId == leaseId) item.copy(isWaterReset = reset) else item
            }
        }
    }

    fun toggleElecReset(leaseId: Long, reset: Boolean) {
        meterRowsFlow.update { list ->
            list.map { item ->
                if (item.row.leaseId == leaseId) item.copy(isElecReset = reset) else item
            }
        }
    }

    fun saveAllBatchMeterReadings() {
        if (isBusyFlow.value) return
        val currentRows = meterRowsFlow.value
        if (currentRows.isEmpty()) {
            feedbackFlow.value = "当前暂无可抄表的在租房间"
            return
        }

        val entries = mutableListOf<BatchMeterEntryInput>()
        for (item in currentRows) {
            val wBlank = item.currWaterInput.isBlank()
            val eBlank = item.currElecInput.isBlank()
            if (wBlank && eBlank) continue
            if (wBlank || eBlank) {
                feedbackFlow.value = "${item.row.buildingName} ${item.row.roomNumber} 请同时填写水表和电表读数"
                return
            }
            val wErr = item.waterError
            if (wErr != null) {
                feedbackFlow.value = "${item.row.buildingName} ${item.row.roomNumber}：$wErr"
                return
            }
            val eErr = item.elecError
            if (eErr != null) {
                feedbackFlow.value = "${item.row.buildingName} ${item.row.roomNumber}：$eErr"
                return
            }
            val wVal = item.parsedWaterHundredths ?: continue
            val eVal = item.parsedElecHundredths ?: continue
            entries += BatchMeterEntryInput(
                leaseId = item.row.leaseId,
                roomId = item.row.roomId,
                currWaterHundredths = wVal,
                currElectricityHundredths = eVal,
                isWaterMeterReset = item.isWaterReset,
                isElectricityMeterReset = item.isElecReset
            )
        }

        if (entries.isEmpty()) {
            feedbackFlow.value = "请至少填写一间房的本期水电表读数"
            return
        }

        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                when (val res = repository.saveBatchMeterReadings(selectedMonthFlow.value, entries)) {
                    is AppResult.Error -> feedbackFlow.value = res.message
                    is AppResult.Success -> {
                        feedbackFlow.value = "已保存 ${res.data} 间房的水电抄表，未付账单已同步更新"
                    }
                }
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun generateMonthlyBills(overwriteUnpaid: Boolean = false) {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                when (val res = repository.generateMonthlyBills(
                    billingMonth = selectedMonthFlow.value,
                    buildingId = selectedBuildingIdFlow.value,
                    overwriteUnpaid = overwriteUnpaid
                )) {
                    is AppResult.Error -> feedbackFlow.value = res.message
                    is AppResult.Success -> {
                        val s = res.data
                        val missingHint = if (s.missingMeterLeaseIds.isNotEmpty()) {
                            "（${s.missingMeterLeaseIds.size}间未抄表，水电按¥0.00）"
                        } else ""
                        feedbackFlow.value =
                            "生成完成：新增 ${s.createdCount} 笔，更新 ${s.updatedUnpaidCount} 笔，跳过 ${s.skippedExistingCount} 笔$missingHint"
                    }
                }
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun openPaymentDialog(bill: BillDetailItem) {
        billForPaymentFlow.value = bill
    }

    fun dismissPaymentDialog() {
        billForPaymentFlow.value = null
    }

    fun submitPayment(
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
                when (val res = repository.recordPayment(
                    billId = billId,
                    amountCents = amountCents,
                    channel = channel,
                    notes = notes
                )) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        billForPaymentFlow.value = null
                        feedbackFlow.value = "收款销账成功"
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun openAdjustmentDialog(bill: BillDetailItem) {
        billForAdjustmentFlow.value = bill
    }

    fun dismissAdjustmentDialog() {
        billForAdjustmentFlow.value = null
    }

    fun submitAdjustment(
        billId: Long,
        adjustmentCents: Long,
        notes: String,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                when (val res = repository.updateBillAdjustment(billId, adjustmentCents, notes)) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        billForAdjustmentFlow.value = null
                        feedbackFlow.value = "账单调整已保存"
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun openShareSheet(bill: BillDetailItem) {
        shareImageJob?.cancel()
        val formattedText = billTextFormatter.format(bill)
        shareSheetStateFlow.value = ShareSheetState(
            billDetail = bill,
            formattedText = formattedText,
            previewBitmap = null,
            isGeneratingImage = true
        )
        shareImageJob = viewModelScope.launch {
            try {
                val bmp = withContext(Dispatchers.Default) {
                    billImageGenerator.renderBillBitmap(bill)
                }
                val current = shareSheetStateFlow.value
                if (current != null && current.billDetail.bill.id == bill.bill.id) {
                    shareSheetStateFlow.value = current.copy(
                        previewBitmap = bmp,
                        isGeneratingImage = false,
                        imageError = null
                    )
                }
            } catch (e: Exception) {
                val current = shareSheetStateFlow.value
                if (current != null && current.billDetail.bill.id == bill.bill.id) {
                    shareSheetStateFlow.value = current.copy(
                        isGeneratingImage = false,
                        imageError = "生成长图失败：${e.message ?: "渲染异常"}"
                    )
                }
            }
        }
    }

    fun dismissShareSheet() {
        shareImageJob?.cancel()
        shareSheetStateFlow.value = null
    }

    fun copyBillText(text: String) {
        val ok = shareHelper.copyToClipboard(label = "房屋租金账单", text = text)
        feedbackFlow.value = if (ok) "账单文本已复制到剪贴板" else "复制失败"
    }

    fun shareBillTextToWeChat(launcherContext: Context, text: String) {
        val res = shareHelper.shareText(
            launcherContext = launcherContext,
            text = text,
            preferWeChat = true,
            chooserTitle = "分享账单文本",
            copyToClipboardFirst = true
        )
        when (res.outcome) {
            ShareLaunchOutcome.LAUNCHED_WECHAT -> feedbackFlow.value = "文本已复制并拉起微信分享"
            ShareLaunchOutcome.LAUNCHED_CHOOSER -> feedbackFlow.value = res.message ?: "文本已复制，已打开系统分享"
            ShareLaunchOutcome.FAILED -> feedbackFlow.value = res.message ?: "分享失败"
        }
    }

    fun shareBillImageToWeChat(bill: BillDetailItem) {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                when (val fileResult = billImageGenerator.saveBillImage(bill)) {
                    is AppResult.Error -> feedbackFlow.value = fileResult.message
                    is AppResult.Success -> {
                        val shareRes = shareHelper.shareFile(
                            file = fileResult.data,
                            mimeType = ShareHelper.MIME_PNG,
                            preferWeChat = true,
                            chooserTitle = "分享账单长图"
                        )
                        if (shareRes.outcome == ShareLaunchOutcome.FAILED) {
                            feedbackFlow.value = shareRes.message ?: "分享长图失败"
                        } else if (shareRes.message != null) {
                            feedbackFlow.value = shareRes.message
                        }
                    }
                }
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    override fun onCleared() {
        meterRefreshJob?.cancel()
        shareImageJob?.cancel()
        shareSheetStateFlow.value = null
        super.onCleared()
    }

    companion object {
        fun factory(
            repository: ApartmentRepository,
            clockProvider: ClockProvider,
            billTextFormatter: BillTextFormatter,
            billImageGenerator: BillImageGenerator,
            shareHelper: ShareHelper,
            initialTab: BillingTab = BillingTab.BILLS
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BillingViewModel(
                    repository = repository,
                    clockProvider = clockProvider,
                    billTextFormatter = billTextFormatter,
                    billImageGenerator = billImageGenerator,
                    shareHelper = shareHelper,
                    initialTab = initialTab
                ) as T
            }
        }
    }
}
