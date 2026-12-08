package com.aptledger.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.DashboardSnapshot
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.model.RoomStatusInfo
import com.aptledger.app.domain.util.ClockProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class DashboardUiState(
    val selectedMonth: YearMonth,
    val snapshot: DashboardSnapshot? = null,
    val vacantRooms: List<RoomStatusInfo> = emptyList(),
    val billToPay: BillDetailItem? = null,
    val isBusy: Boolean = false,
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: ApartmentRepository,
    private val clockProvider: ClockProvider
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(clockProvider.currentMonth())
    private val billToPayFlow = MutableStateFlow<BillDetailItem?>(null)
    private val isBusyFlow = MutableStateFlow(false)
    private val isSubmittingFlow = MutableStateFlow(false)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private val snapshotFlow = selectedMonthFlow.flatMapLatest { month ->
        repository.observeDashboardSnapshot(month)
    }

    private val vacantRoomsFlow = repository.observeRoomStatuses()

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(selectedMonthFlow, snapshotFlow, vacantRoomsFlow) { month, snapshot, rooms ->
            Triple(month, snapshot, rooms.filter { it.primaryStatus == RoomStatus.VACANT })
        },
        combine(billToPayFlow, isBusyFlow, isSubmittingFlow, feedbackFlow) { bill, busy, submitting, feedback ->
            arrayOf(bill, busy, submitting, feedback)
        }
    ) { (month, snapshot, vacantRooms), part2 ->
        DashboardUiState(
            selectedMonth = month,
            snapshot = snapshot,
            vacantRooms = vacantRooms,
            billToPay = part2[0] as BillDetailItem?,
            isBusy = part2[1] as Boolean,
            isSubmitting = part2[2] as Boolean,
            feedbackMessage = part2[3] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(selectedMonth = clockProvider.currentMonth())
    )

    fun prevMonth() {
        selectedMonthFlow.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        selectedMonthFlow.update { it.plusMonths(1) }
    }

    fun resetToCurrentMonth() {
        selectedMonthFlow.value = clockProvider.currentMonth()
    }

    fun generateBillsForSelectedMonth() {
        if (isBusyFlow.value) return
        viewModelScope.launch {
            isBusyFlow.value = true
            try {
                val targetMonth = selectedMonthFlow.value
                when (val result = repository.generateMonthlyBills(billingMonth = targetMonth)) {
                    is AppResult.Error -> feedbackFlow.value = result.message
                    is AppResult.Success -> {
                        val s = result.data
                        val missingSuffix = if (s.missingMeterLeaseIds.isNotEmpty()) {
                            "（${s.missingMeterLeaseIds.size}间暂未抄表，水电按¥0.00计）"
                        } else ""
                        feedbackFlow.value =
                            "账单生成完成：新增 ${s.createdCount} 笔，跳过 ${s.skippedExistingCount} 笔$missingSuffix"
                    }
                }
            } finally {
                isBusyFlow.value = false
            }
        }
    }

    fun openQuickPay(billId: Long) {
        viewModelScope.launch {
            val detail = repository.getBillDetailById(billId)
            if (detail == null) {
                feedbackFlow.value = "账单不存在或已删除"
            } else {
                billToPayFlow.value = detail
            }
        }
    }

    fun dismissQuickPay() {
        billToPayFlow.value = null
    }

    fun submitQuickPayment(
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
                        billToPayFlow.value = null
                        feedbackFlow.value = "收款登记成功"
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

    companion object {
        fun factory(
            repository: ApartmentRepository,
            clockProvider: ClockProvider
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(repository, clockProvider) as T
            }
        }
    }
}
