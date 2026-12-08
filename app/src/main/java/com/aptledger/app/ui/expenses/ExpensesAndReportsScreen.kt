package com.aptledger.app.ui.expenses

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.ExpenseCategory
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.components.ConfirmDialog
import com.aptledger.app.ui.components.DateInputWithPicker
import com.aptledger.app.ui.components.EmptyStateView
import com.aptledger.app.ui.components.ErrorBanner
import com.aptledger.app.ui.components.InfoCard
import com.aptledger.app.ui.components.KeyValueRow
import com.aptledger.app.ui.components.MoneyTextField
import com.aptledger.app.ui.components.MonthSelectorBar
import com.aptledger.app.ui.components.SectionHeader
import com.aptledger.app.ui.components.StatusBadge
import com.aptledger.app.ui.components.YearSelectorBar
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.PrimaryContainerBlue
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusSuccessGreen
import com.aptledger.app.ui.theme.StatusWarningAmber
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ExpensesAndReportsScreen(
    viewModel: ExpensesReportsViewModel,
    openAddExpenseInitially: Boolean = false,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddExpenseDialog by remember(openAddExpenseInitially) { mutableStateOf(openAddExpenseInitially) }
    var expenseToDelete by remember { mutableStateOf<ExpenseRecordEntity?>(null) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            onShowMessage(msg)
            viewModel.clearFeedback()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_expenses_reports")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExpensesTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ExpensesTab.entries.size
                        ),
                        modifier = Modifier.testTag("tab_expenses_${tab.name}")
                    ) {
                        Text(tab.label, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        when (state.activeTab) {
            ExpensesTab.EXPENSES -> DailyExpensesContent(
                state = state,
                onPrevMonth = viewModel::prevExpenseMonth,
                onNextMonth = viewModel::nextExpenseMonth,
                onResetMonth = viewModel::resetExpenseMonth,
                onOpenAdd = { showAddExpenseDialog = true },
                onRequestDelete = { expenseToDelete = it }
            )
            ExpensesTab.REPORTS -> ReportsContent(
                state = state,
                onSelectMode = viewModel::selectReportMode,
                onPrevYear = viewModel::prevReportYear,
                onNextYear = viewModel::nextReportYear,
                onSelectMonth = viewModel::selectReportMonth
            )
        }
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            buildings = state.buildings,
            rooms = state.rooms,
            today = viewModel.clockProvider.today(),
            isSubmitting = state.isSubmitting,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { category, amountCents, date, bId, rId, desc, onError ->
                viewModel.recordExpense(
                    category = category,
                    amountCents = amountCents,
                    expenseDate = date,
                    buildingId = bId,
                    roomId = rId,
                    description = desc,
                    onSuccess = { showAddExpenseDialog = false },
                    onError = onError
                )
            }
        )
    }

    expenseToDelete?.let { target ->
        ConfirmDialog(
            title = "删除支出记录",
            message = "确认删除“${target.category.displayName} ${MoneyUtils.formatYuan(target.amountCents)}”（${target.expenseDate}）吗？",
            confirmText = "确认删除",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteExpense(target.id)
                expenseToDelete = null
            },
            onDismiss = { expenseToDelete = null }
        )
    }
}

@Composable
private fun DailyExpensesContent(
    state: ExpensesReportsUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetMonth: () -> Unit,
    onOpenAdd: () -> Unit,
    onRequestDelete: (ExpenseRecordEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("list_expenses"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            MonthSelectorBar(
                month = state.expenseMonth,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth,
                onResetCurrentMonth = onResetMonth,
                testTagPrefix = "expenses_month"
            )
        }

        item {
            InfoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("本月支出合计", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = MoneyUtils.formatYuan(state.expenseMonthTotalCents),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusWarningAmber
                        )
                    }
                    Button(
                        onClick = onOpenAdd,
                        modifier = Modifier.testTag("btn_add_expense")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("记一笔支出")
                    }
                }
            }
        }

        if (state.expenses.isEmpty()) {
            item {
                InfoCard {
                    EmptyStateView(
                        title = "本月暂无支出记录",
                        subtitle = "维修费、保洁费、采购或大房东租金成本可点击右上角记账",
                        icon = Icons.Default.AccountBalanceWallet
                    )
                }
            }
        } else {
            items(state.expenses, key = { "expense_${it.expense.id}" }) { item ->
                val e = item.expense
                InfoCard(modifier = Modifier.testTag("expense_card_${e.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            StatusBadge(
                                text = e.category.displayName,
                                containerColor = PrimaryContainerBlue,
                                contentColor = PrimaryBlue
                            )
                            Text(
                                text = e.expenseDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "-${MoneyUtils.formatYuan(e.amountCents)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarningAmber
                            )
                            IconButton(
                                onClick = { onRequestDelete(e) },
                                modifier = Modifier.testTag("btn_delete_expense_${e.id}")
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "删除支出",
                                    tint = StatusDangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    val scopeTag = listOfNotNull(item.buildingName, item.roomNumber).joinToString(" · ")
                    if (scopeTag.isNotBlank() || e.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val descLine = buildString {
                            if (scopeTag.isNotBlank()) append("[$scopeTag] ")
                            if (e.description.isNotBlank()) append(e.description)
                        }
                        Text(
                            text = descLine.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ReportsContent(
    state: ExpensesReportsUiState,
    onSelectMode: (ReportMode) -> Unit,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onSelectMonth: (String?) -> Unit
) {
    val report = state.reportSnapshot

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("list_reports"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReportMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.reportMode == mode,
                        onClick = { onSelectMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ReportMode.entries.size),
                        modifier = Modifier.testTag("tab_report_${mode.name}")
                    ) {
                        Text(mode.label)
                    }
                }
            }
        }

        item {
            YearSelectorBar(
                year = state.reportYear,
                onPrevYear = onPrevYear,
                onNextYear = onNextYear,
                testTagPrefix = "report_year"
            )
        }

        if (state.reportMode == ReportMode.MONTHLY) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.reportSelectedMonth == null,
                        onClick = { onSelectMonth(null) },
                        label = { Text("全年汇总") }
                    )
                    (1..12).forEach { m ->
                        val monthStr = YearMonth.of(state.reportYear, m).toString()
                        FilterChip(
                            selected = state.reportSelectedMonth == monthStr,
                            onClick = { onSelectMonth(monthStr) },
                            label = { Text("${m}月") }
                        )
                    }
                }
            }
        }

        if (report != null) {
            // Summary KPI Card
            item {
                val periodLabel = if (state.reportMode == ReportMode.YEARLY) {
                    "${report.year}年 年度汇总"
                } else {
                    report.selectedMonth ?: "${report.year}年 全年汇总"
                }
                InfoCard(modifier = Modifier.testTag("card_report_summary")) {
                    SectionHeader(title = "收支汇总 · $periodLabel")
                    Spacer(modifier = Modifier.height(8.dp))
                    KeyValueRow("应收总额", MoneyUtils.formatYuan(report.totalReceivableCents), valueColor = PrimaryBlue)
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("实收总额", MoneyUtils.formatYuan(report.totalCollectedCents), valueColor = StatusSuccessGreen)
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("支出总额", MoneyUtils.formatYuan(report.totalExpenseCents), valueColor = StatusWarningAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("未收/欠款", MoneyUtils.formatYuan(report.totalUnpaidCents), valueColor = StatusDangerRed)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    KeyValueRow(
                        label = "净利润 (实收 - 支出)",
                        value = MoneyUtils.formatYuan(report.totalNetProfitCents),
                        valueColor = if (report.totalNetProfitCents >= 0L) StatusSuccessGreen else StatusDangerRed,
                        boldValue = true
                    )
                }
            }

            // Monthly (Jan-Dec) or Yearly Table
            if (state.reportMode == ReportMode.MONTHLY) {
                item {
                    InfoCard {
                        SectionHeader(title = "${report.year}年 月度明细 (1月–12月)")
                        Spacer(modifier = Modifier.height(8.dp))
                        report.monthlyRows.forEachIndexed { idx, row ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${row.monthNumber}月", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "净利 ${MoneyUtils.formatYuan(row.netProfitCents)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.netProfitCents >= 0L) StatusSuccessGreen else StatusDangerRed
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("应收 ${MoneyUtils.formatYuan(row.receivableCents)}", style = MaterialTheme.typography.bodySmall)
                                    Text("实收 ${MoneyUtils.formatYuan(row.collectedCents)}", style = MaterialTheme.typography.bodySmall)
                                    Text("支出 ${MoneyUtils.formatYuan(row.expenseCents)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (idx < report.monthlyRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            } else {
                item {
                    InfoCard {
                        SectionHeader(title = "年度对比汇总")
                        Spacer(modifier = Modifier.height(8.dp))
                        report.yearlyRows.forEachIndexed { idx, row ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${row.year}年", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "净利 ${MoneyUtils.formatYuan(row.netProfitCents)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.netProfitCents >= 0L) StatusSuccessGreen else StatusDangerRed
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("应收 ${MoneyUtils.formatYuan(row.receivableCents)}", style = MaterialTheme.typography.bodySmall)
                                    Text("实收 ${MoneyUtils.formatYuan(row.collectedCents)}", style = MaterialTheme.typography.bodySmall)
                                    Text("支出 ${MoneyUtils.formatYuan(row.expenseCents)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (idx < report.yearlyRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            }

            // Expense Category Breakdown
            item {
                val totalExp = report.totalExpenseCents.coerceAtLeast(1L)
                InfoCard {
                    SectionHeader(title = "支出分类占比")
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpenseCategory.entries.forEach { cat ->
                        val amount = report.expenseByCategory[cat] ?: 0L
                        val fraction = if (report.totalExpenseCents > 0L) {
                            (amount.toFloat() / totalExp.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            KeyValueRow(
                                label = cat.displayName,
                                value = MoneyUtils.formatYuan(amount),
                                valueColor = if (amount > 0L) StatusWarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = StatusWarningAmber,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }

            // Building Profit Breakdown
            if (report.buildingRows.isNotEmpty()) {
                item {
                    InfoCard {
                        SectionHeader(title = "分楼栋盈利情况")
                        Spacer(modifier = Modifier.height(8.dp))
                        report.buildingRows.forEachIndexed { idx, b ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(b.buildingName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "净利 ${MoneyUtils.formatYuan(b.netProfitCents)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (b.netProfitCents >= 0L) StatusSuccessGreen else StatusDangerRed
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("实收 ${MoneyUtils.formatYuan(b.collectedCents)}", style = MaterialTheme.typography.bodySmall)
                                    Text("支出 ${MoneyUtils.formatYuan(b.expenseCents)}", style = MaterialTheme.typography.bodySmall)
                                    Text("未收 ${MoneyUtils.formatYuan(b.unpaidCents)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (idx < report.buildingRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    buildings: List<BuildingEntity>,
    rooms: List<RoomEntity>,
    today: LocalDate,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (
        category: ExpenseCategory,
        amountCents: Long,
        expenseDate: String,
        buildingId: Long?,
        roomId: Long?,
        description: String,
        onError: (String) -> Unit
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.REPAIR) }
    var amountText by remember { mutableStateOf("") }
    var expenseDate by remember { mutableStateOf(today.toString()) }
    var selectedBuildingId by remember { mutableStateOf<Long?>(null) }
    var selectedRoomId by remember { mutableStateOf<Long?>(null) }
    var description by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val availableRooms = remember(selectedBuildingId, rooms) {
        if (selectedBuildingId == null) emptyList() else rooms.filter { it.buildingId == selectedBuildingId }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("记一笔支出", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("支出分类", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.testTag("chip_expense_cat_${cat.name}")
                        )
                    }
                }

                MoneyTextField(
                    value = amountText,
                    onValueChange = { amountText = it; localError = null },
                    label = "支出金额 *",
                    modifier = Modifier.testTag("input_expense_amount")
                )

                DateInputWithPicker(
                    value = expenseDate,
                    onValueChange = { expenseDate = it; localError = null },
                    label = "支出日期 *",
                    modifier = Modifier.testTag("input_expense_date")
                )

                if (buildings.isNotEmpty()) {
                    Text("关联楼栋（选填）", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedBuildingId == null,
                            onClick = {
                                selectedBuildingId = null
                                selectedRoomId = null
                            },
                            label = { Text("不关联楼栋") }
                        )
                        buildings.forEach { b ->
                            FilterChip(
                                selected = selectedBuildingId == b.id,
                                onClick = {
                                    selectedBuildingId = b.id
                                    if (rooms.none { it.id == selectedRoomId && it.buildingId == b.id }) {
                                        selectedRoomId = null
                                    }
                                },
                                label = { Text(b.name) }
                            )
                        }
                    }
                }

                if (availableRooms.isNotEmpty()) {
                    Text("关联房间（选填）", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedRoomId == null,
                            onClick = { selectedRoomId = null },
                            label = { Text("整栋公共") }
                        )
                        availableRooms.forEach { r ->
                            FilterChip(
                                selected = selectedRoomId == r.id,
                                onClick = { selectedRoomId = r.id },
                                label = { Text(r.roomNumber) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; localError = null },
                    label = { Text("支出说明（选填）") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_desc")
                )

                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = MoneyUtils.parseYuanToCents(amountText)
                    if (cents == null || cents <= 0L) {
                        localError = "请输入大于 0 的有效金额"
                        return@Button
                    }
                    if (DateUtils.parseLocalDateOrNull(expenseDate) == null) {
                        localError = "日期格式无效，需为 YYYY-MM-DD"
                        return@Button
                    }
                    onConfirm(selectedCategory, cents, expenseDate, selectedBuildingId, selectedRoomId, description) { errMsg ->
                        localError = errMsg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_expense")
            ) {
                Text(if (isSubmitting) "保存中..." else "保存支出")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("取消") }
        }
    )
}
