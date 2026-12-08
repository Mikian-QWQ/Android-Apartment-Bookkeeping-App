package com.aptledger.app.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.data.repository.ApartmentRepository
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.model.ReportSnapshot
import com.aptledger.app.domain.model.ValidationResult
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

enum class ExpensesTab(val label: String) {
    EXPENSES("日常支出"),
    REPORTS("收支报表")
}

enum class ReportMode(val label: String) {
    MONTHLY("按月"),
    YEARLY("按年")
}

data class ExpenseDisplayItem(
    val expense: ExpenseRecordEntity,
    val buildingName: String?,
    val roomNumber: String?
)

data class ExpensesReportsUiState(
    val activeTab: ExpensesTab = ExpensesTab.EXPENSES,
    val expenseMonth: YearMonth,
    val expenses: List<ExpenseDisplayItem> = emptyList(),
    val expenseMonthTotalCents: Long = 0L,
    val buildings: List<BuildingEntity> = emptyList(),
    val rooms: List<RoomEntity> = emptyList(),
    val reportMode: ReportMode = ReportMode.MONTHLY,
    val reportYear: Int,
    val reportSelectedMonth: String? = null,
    val reportSnapshot: ReportSnapshot? = null,
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesReportsViewModel(
    private val repository: ApartmentRepository,
    val clockProvider: ClockProvider,
    initialTab: ExpensesTab = ExpensesTab.EXPENSES
) : ViewModel() {

    private val activeTabFlow = MutableStateFlow(initialTab)
    private val expenseMonthFlow = MutableStateFlow(clockProvider.currentMonth())
    private val reportModeFlow = MutableStateFlow(ReportMode.MONTHLY)
    private val reportYearFlow = MutableStateFlow(clockProvider.currentMonth().year)
    private val reportSelectedMonthFlow = MutableStateFlow<String?>(null)
    private val isSubmittingFlow = MutableStateFlow(false)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private val expensesFlow = expenseMonthFlow.flatMapLatest { month ->
        repository.observeExpenses(month)
    }

    private val reportSnapshotFlow = combine(
        reportModeFlow,
        reportYearFlow,
        reportSelectedMonthFlow
    ) { mode, year, selectedMonth ->
        Triple(mode, year, if (mode == ReportMode.MONTHLY) selectedMonth else null)
    }.flatMapLatest { (_, year, selectedMonth) ->
        repository.observeReportSnapshot(year = year, selectedMonth = selectedMonth)
    }

    val uiState: StateFlow<ExpensesReportsUiState> = combine(
        combine(
            activeTabFlow,
            expenseMonthFlow,
            expensesFlow,
            repository.observeBuildings(),
            repository.observeRooms()
        ) { tab, month, expenses, buildings, rooms ->
            arrayOf(tab, month, expenses, buildings, rooms)
        },
        combine(
            reportModeFlow,
            reportYearFlow,
            reportSelectedMonthFlow,
            reportSnapshotFlow,
            isSubmittingFlow
        ) { mode, year, selMonth, report, submitting ->
            arrayOf(mode, year, selMonth, report, submitting)
        },
        feedbackFlow
    ) { part1, part2, feedback ->
        @Suppress("UNCHECKED_CAST")
        val tab = part1[0] as ExpensesTab
        val month = part1[1] as YearMonth
        @Suppress("UNCHECKED_CAST")
        val expenses = part1[2] as List<ExpenseRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val buildings = part1[3] as List<BuildingEntity>
        @Suppress("UNCHECKED_CAST")
        val rooms = part1[4] as List<RoomEntity>

        val mode = part2[0] as ReportMode
        val year = part2[1] as Int
        val selMonth = part2[2] as String?
        val report = part2[3] as ReportSnapshot?
        val submitting = part2[4] as Boolean

        val buildingsById = buildings.associateBy { it.id }
        val roomsById = rooms.associateBy { it.id }
        val displayExpenses = expenses.map { e ->
            val room = e.roomId?.let { roomsById[it] }
            val bId = e.buildingId ?: room?.buildingId
            ExpenseDisplayItem(
                expense = e,
                buildingName = bId?.let { buildingsById[it]?.name },
                roomNumber = room?.roomNumber
            )
        }

        ExpensesReportsUiState(
            activeTab = tab,
            expenseMonth = month,
            expenses = displayExpenses,
            expenseMonthTotalCents = expenses.sumOf { it.amountCents },
            buildings = buildings,
            rooms = rooms,
            reportMode = mode,
            reportYear = year,
            reportSelectedMonth = selMonth,
            reportSnapshot = report,
            isSubmitting = submitting,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpensesReportsUiState(
            activeTab = initialTab,
            expenseMonth = clockProvider.currentMonth(),
            reportYear = clockProvider.currentMonth().year
        )
    )

    fun selectTab(tab: ExpensesTab) {
        activeTabFlow.value = tab
    }

    fun prevExpenseMonth() {
        expenseMonthFlow.update { it.minusMonths(1) }
    }

    fun nextExpenseMonth() {
        expenseMonthFlow.update { it.plusMonths(1) }
    }

    fun resetExpenseMonth() {
        expenseMonthFlow.value = clockProvider.currentMonth()
    }

    fun selectReportMode(mode: ReportMode) {
        reportModeFlow.value = mode
        if (mode == ReportMode.YEARLY) {
            reportSelectedMonthFlow.value = null
        }
    }

    fun prevReportYear() {
        reportYearFlow.update { it - 1 }
        reportSelectedMonthFlow.value = null
    }

    fun nextReportYear() {
        reportYearFlow.update { it + 1 }
        reportSelectedMonthFlow.value = null
    }

    fun selectReportMonth(monthString: String?) {
        reportSelectedMonthFlow.value = monthString
    }

    fun recordExpense(
        category: ExpenseCategory,
        amountCents: Long,
        expenseDate: String,
        buildingId: Long?,
        roomId: Long?,
        description: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isSubmittingFlow.value) return
        viewModelScope.launch {
            isSubmittingFlow.value = true
            try {
                when (val res = repository.recordExpense(
                    category = category,
                    amountCents = amountCents,
                    expenseDate = expenseDate,
                    buildingId = buildingId,
                    roomId = roomId,
                    description = description
                )) {
                    is AppResult.Error -> onError(res.message)
                    is AppResult.Success -> {
                        feedbackFlow.value = "支出已记账"
                        onSuccess()
                    }
                }
            } finally {
                isSubmittingFlow.value = false
            }
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            when (val res = repository.deleteExpense(expenseId)) {
                is ValidationResult.Error -> feedbackFlow.value = res.message
                ValidationResult.Valid -> feedbackFlow.value = "支出记录已删除"
            }
        }
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    companion object {
        fun factory(
            repository: ApartmentRepository,
            clockProvider: ClockProvider,
            initialTab: ExpensesTab = ExpensesTab.EXPENSES
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ExpensesReportsViewModel(repository, clockProvider, initialTab) as T
            }
        }
    }
}
