package com.aptledger.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aptledger.app.domain.model.AlertType
import com.aptledger.app.domain.model.DashboardAlert
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.billing.PaymentWriteOffDialog
import com.aptledger.app.ui.components.EmptyStateView
import com.aptledger.app.ui.components.InfoCard
import com.aptledger.app.ui.components.MonthSelectorBar
import com.aptledger.app.ui.components.SectionHeader
import com.aptledger.app.ui.components.StatusBadge
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.PrimaryContainerBlue
import com.aptledger.app.ui.theme.StatusDangerBg
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusOrange
import com.aptledger.app.ui.theme.StatusOrangeBg
import com.aptledger.app.ui.theme.StatusSuccessBg
import com.aptledger.app.ui.theme.StatusSuccessGreen
import com.aptledger.app.ui.theme.StatusWarningAmber
import com.aptledger.app.ui.theme.StatusWarningBg
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToRoom: (Long) -> Unit,
    onNavigateToProperties: () -> Unit,
    onNavigateToBatchMeter: () -> Unit,
    onNavigateToAddExpense: () -> Unit,
    onNavigateToSettingsBackup: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCheckInRoomPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            onShowMessage(msg)
            viewModel.clearFeedback()
        }
    }

    val snapshot = state.snapshot

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_dashboard"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MonthSelectorBar(
                month = state.selectedMonth,
                onPrevMonth = viewModel::prevMonth,
                onNextMonth = viewModel::nextMonth,
                onResetCurrentMonth = viewModel::resetToCurrentMonth,
                testTagPrefix = "dashboard_month"
            )
        }

        // 6 KPI Cards in 2 columns x 3 rows
        item {
            val monthReceivable = snapshot?.monthReceivableCents ?: 0L
            val monthCollected = snapshot?.monthCollectedCents ?: 0L
            val monthUnpaid = snapshot?.monthUnpaidCents ?: 0L
            val totalArrears = snapshot?.totalArrearsCents ?: 0L
            val monthExpense = snapshot?.monthExpenseCents ?: 0L
            val monthNetProfit = snapshot?.monthNetProfitCents ?: 0L
            val vacancyPercent = snapshot?.vacancyRatePercent ?: 0.0
            val vacantCount = snapshot?.vacantRooms ?: 0
            val totalRooms = snapshot?.totalRooms ?: 0

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "本月应收",
                        value = MoneyUtils.formatYuan(monthReceivable),
                        subtitle = "当月账单合计",
                        valueColor = PrimaryBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_month_receivable")
                    )
                    KpiCard(
                        title = "本月已收",
                        value = MoneyUtils.formatYuan(monthCollected),
                        subtitle = "当月实收现金流",
                        valueColor = StatusSuccessGreen,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_month_collected")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "本月未收/欠租",
                        value = MoneyUtils.formatYuan(monthUnpaid),
                        subtitle = "累计欠租 ${MoneyUtils.formatYuan(totalArrears)}",
                        valueColor = if (totalArrears > 0L) StatusDangerRed else MaterialTheme.colorScheme.onSurface,
                        containerColor = if (totalArrears > 0L) StatusDangerBg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_month_unpaid")
                    )
                    KpiCard(
                        title = "本月支出",
                        value = MoneyUtils.formatYuan(monthExpense),
                        subtitle = "维修/采购/成本",
                        valueColor = StatusWarningAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_month_expense")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "本月净利润",
                        value = MoneyUtils.formatYuan(monthNetProfit),
                        subtitle = "本月已收 - 本月支出",
                        valueColor = if (monthNetProfit >= 0L) StatusSuccessGreen else StatusDangerRed,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_month_profit")
                    )
                    KpiCard(
                        title = "当前空置率",
                        value = String.format(Locale.US, "%.1f%%", vacancyPercent),
                        subtitle = "空置 $vacantCount / 共 $totalRooms 间",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_vacancy_rate")
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            InfoCard {
                SectionHeader(title = "快捷操作")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionButton(
                        label = "办理入住",
                        icon = Icons.Default.AddHome,
                        onClick = {
                            if (state.vacantRooms.isNotEmpty()) {
                                showCheckInRoomPicker = true
                            } else {
                                onNavigateToProperties()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_checkin")
                    )
                    QuickActionButton(
                        label = "批量抄表",
                        icon = Icons.Default.ElectricMeter,
                        onClick = onNavigateToBatchMeter,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_batch_meter")
                    )
                    QuickActionButton(
                        label = "记一笔支出",
                        icon = Icons.Default.AccountBalanceWallet,
                        onClick = onNavigateToAddExpense,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_add_expense")
                    )
                    QuickActionButton(
                        label = "导出/备份",
                        icon = Icons.Default.CloudDownload,
                        onClick = onNavigateToSettingsBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_export")
                    )
                }
            }
        }

        // Alerts Section Header
        item {
            val alerts = snapshot?.alerts.orEmpty()
            val hasUnbilled = alerts.any { it.type == AlertType.UNBILLED_MONTH_RENT }
            SectionHeader(
                title = "经营提醒 (${alerts.size})",
                subtitle = "逾期未交租、临近交租日、待出账与到期租约",
                trailing = if (hasUnbilled) {
                    {
                        FilledTonalButton(
                            onClick = viewModel::generateBillsForSelectedMonth,
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("btn_dashboard_generate_bills")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("立即生成本月账单", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else null
            )
        }

        val alerts = snapshot?.alerts.orEmpty()
        if (alerts.isEmpty()) {
            item {
                InfoCard {
                    EmptyStateView(
                        title = "当前暂无待办提醒",
                        subtitle = "所有账单与租约状态正常，可点击上方快捷操作办理业务",
                        icon = Icons.Default.NotificationsActive
                    )
                }
            }
        } else {
            items(
                items = alerts,
                key = { "alert_${it.type}_${it.roomId}_${it.leaseId}_${it.billId ?: 0L}" }
            ) { alert ->
                DashboardAlertCard(
                    alert = alert,
                    onQuickPay = { billId -> viewModel.openQuickPay(billId) },
                    onGenerateBill = viewModel::generateBillsForSelectedMonth,
                    onOpenRoom = { roomId -> onNavigateToRoom(roomId) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Quick Check-in Room Picker Dialog
    if (showCheckInRoomPicker) {
        AlertDialog(
            onDismissRequest = { showCheckInRoomPicker = false },
            title = { Text("选择空置房间办理入住", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.vacantRooms.take(8).forEach { roomInfo ->
                        Surface(
                            onClick = {
                                showCheckInRoomPicker = false
                                onNavigateToRoom(roomInfo.room.id)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${roomInfo.buildingName} ${roomInfo.room.roomNumber}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${MoneyUtils.formatYuan(roomInfo.room.standardMonthlyRentCents)}/月",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (state.vacantRooms.size > 8) {
                        Text(
                            text = "还有 ${state.vacantRooms.size - 8} 间空置房间，可前往“房源”查看全部",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCheckInRoomPicker = false
                    onNavigateToProperties()
                }) {
                    Text("前往房源列表")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCheckInRoomPicker = false }) {
                    Text("取消")
                }
            }
        )
    }

    // Quick Payment Write-Off Dialog
    val billToPay = state.billToPay
    if (billToPay != null) {
        PaymentWriteOffDialog(
            billDetail = billToPay,
            isSubmitting = state.isSubmitting,
            onDismiss = viewModel::dismissQuickPay,
            onConfirm = { amountCents: Long, channel: PaymentChannel, notes: String, onError: (String) -> Unit ->
                viewModel.submitQuickPayment(
                    billId = billToPay.bill.id,
                    amountCents = amountCents,
                    channel = channel,
                    notes = notes,
                    onError = onError
                )
            }
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface
) {
    InfoCard(
        modifier = modifier,
        containerColor = containerColor
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = PrimaryContainerBlue.copy(alpha = 0.55f),
        contentColor = PrimaryBlue
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardAlertCard(
    alert: DashboardAlert,
    onQuickPay: (Long) -> Unit,
    onGenerateBill: () -> Unit,
    onOpenRoom: (Long) -> Unit
) {
    val isOverdue = alert.type == AlertType.OVERDUE_RENT
    val (bgColor, borderColor, badgeBg, badgeFg, badgeText) = when (alert.type) {
        AlertType.OVERDUE_RENT -> listOf(
            StatusDangerBg.copy(alpha = 0.7f),
            StatusDangerRed.copy(alpha = 0.5f),
            StatusDangerRed,
            Color.White,
            "逾期${alert.daysValue}天"
        )
        AlertType.DUE_SOON_RENT -> listOf(
            StatusWarningBg.copy(alpha = 0.55f),
            StatusWarningAmber.copy(alpha = 0.4f),
            StatusWarningBg,
            StatusWarningAmber,
            if (alert.daysValue == 0L) "今日到期" else "${alert.daysValue}天后到期"
        )
        AlertType.UNBILLED_MONTH_RENT -> listOf(
            PrimaryContainerBlue.copy(alpha = 0.45f),
            PrimaryBlue.copy(alpha = 0.35f),
            PrimaryContainerBlue,
            PrimaryBlue,
            "待生成本月账单"
        )
        AlertType.LEASE_EXPIRING_SOON -> listOf(
            StatusOrangeBg.copy(alpha = 0.55f),
            StatusOrange.copy(alpha = 0.4f),
            StatusOrangeBg,
            StatusOrange,
            if (alert.daysValue < 0L) "租约已超期${-alert.daysValue}天" else "租约剩${alert.daysValue}天"
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alert_card_${alert.type.name}_${alert.roomId}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor as Color),
        border = BorderStroke(1.dp, borderColor as Color)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isOverdue) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = "逾期提醒",
                            tint = StatusDangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${alert.buildingName} ${alert.roomNumber} · ${alert.tenantName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverdue) StatusDangerRed else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = badgeText as String,
                    containerColor = badgeBg as Color,
                    contentColor = badgeFg as Color
                )
            }

            val detailText = when (alert.type) {
                AlertType.OVERDUE_RENT ->
                    "逾期未交租 ${MoneyUtils.formatYuan(alert.amountCents)}（应收日 ${alert.dueDate ?: "-"}）"
                AlertType.DUE_SOON_RENT ->
                    "待收账单 ${MoneyUtils.formatYuan(alert.amountCents)}（应收日 ${alert.dueDate ?: "-"}）"
                AlertType.UNBILLED_MONTH_RENT ->
                    "应收日 ${alert.dueDate ?: "-"}，月租参考 ${MoneyUtils.formatYuan(alert.amountCents)}"
                AlertType.LEASE_EXPIRING_SOON ->
                    "合同到期日 ${alert.endDate ?: "-"}，请确认续租或退房结算"
            }
            Text(
                text = detailText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isOverdue) StatusDangerRed else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onOpenRoom(alert.roomId) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("查看房间", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(modifier = Modifier.width(8.dp))
                when (alert.type) {
                    AlertType.OVERDUE_RENT, AlertType.DUE_SOON_RENT -> {
                        val billId = alert.billId
                        if (billId != null) {
                            Button(
                                onClick = { onQuickPay(billId) },
                                colors = if (isOverdue) {
                                    ButtonDefaults.buttonColors(containerColor = StatusDangerRed)
                                } else {
                                    ButtonDefaults.buttonColors()
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_alert_pay_$billId")
                            ) {
                                Text("去收款", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    AlertType.UNBILLED_MONTH_RENT -> {
                        Button(
                            onClick = onGenerateBill,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_alert_generate_${alert.leaseId}")
                        ) {
                            Text("立即生成本月账单", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    AlertType.LEASE_EXPIRING_SOON -> {
                        Button(
                            onClick = { onOpenRoom(alert.roomId) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusOrange),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("办理退房", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
