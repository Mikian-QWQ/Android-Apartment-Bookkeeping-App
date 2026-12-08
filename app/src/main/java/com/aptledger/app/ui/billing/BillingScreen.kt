package com.aptledger.app.ui.billing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.components.BillStatusBadge
import com.aptledger.app.ui.components.DecimalTextField
import com.aptledger.app.ui.components.EmptyStateView
import com.aptledger.app.ui.components.InfoCard
import com.aptledger.app.ui.components.MonthSelectorBar
import com.aptledger.app.ui.components.StatusBadge
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.StatusDangerBg
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusSuccessGreen

@Composable
fun BillingScreen(
    viewModel: BillingViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
            .imePadding()
            .testTag("screen_billing")
    ) {
        // Segmented Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                BillingTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = BillingTab.entries.size
                        ),
                        modifier = Modifier.testTag("tab_billing_${tab.name}")
                    ) {
                        Text(tab.label, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            MonthSelectorBar(
                month = state.selectedMonth,
                onPrevMonth = viewModel::prevMonth,
                onNextMonth = viewModel::nextMonth,
                onResetCurrentMonth = viewModel::resetCurrentMonth,
                testTagPrefix = "billing_month"
            )

            // Building Filter Chips
            if (state.buildings.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedBuildingId == null,
                        onClick = { viewModel.selectBuilding(null) },
                        label = { Text("全部楼栋") }
                    )
                    state.buildings.forEach { building ->
                        FilterChip(
                            selected = state.selectedBuildingId == building.id,
                            onClick = { viewModel.selectBuilding(building.id) },
                            label = { Text(building.name) }
                        )
                    }
                }
            }
        }

        when (state.activeTab) {
            BillingTab.BILLS -> MonthlyBillsContent(
                state = state,
                onSelectStatus = viewModel::selectStatusFilter,
                onGenerateBills = { overwrite -> viewModel.generateMonthlyBills(overwrite) },
                onOpenPay = viewModel::openPaymentDialog,
                onOpenAdjust = viewModel::openAdjustmentDialog,
                onOpenShare = viewModel::openShareSheet
            )
            BillingTab.BATCH_METER -> BatchMeterContent(
                state = state,
                onWaterChange = viewModel::updateMeterWaterInput,
                onElecChange = viewModel::updateMeterElecInput,
                onToggleWaterReset = viewModel::toggleWaterReset,
                onToggleElecReset = viewModel::toggleElecReset,
                onSaveAll = viewModel::saveAllBatchMeterReadings
            )
        }
    }

    state.billForPayment?.let { billDetail ->
        PaymentWriteOffDialog(
            billDetail = billDetail,
            isSubmitting = state.isSubmitting,
            onDismiss = viewModel::dismissPaymentDialog,
            onConfirm = { amountCents: Long, channel: PaymentChannel, notes: String, onError: (String) -> Unit ->
                viewModel.submitPayment(billDetail.bill.id, amountCents, channel, notes, onError)
            }
        )
    }

    state.billForAdjustment?.let { billDetail ->
        BillAdjustmentDialog(
            billDetail = billDetail,
            isSubmitting = state.isSubmitting,
            onDismiss = viewModel::dismissAdjustmentDialog,
            onConfirm = { adjustmentCents, notes, onError ->
                viewModel.submitAdjustment(billDetail.bill.id, adjustmentCents, notes, onError)
            }
        )
    }

    state.shareSheetState?.let { shareState ->
        BillShareBottomSheet(
            shareState = shareState,
            isBusy = state.isBusy,
            onDismiss = viewModel::dismissShareSheet,
            onCopyText = viewModel::copyBillText,
            onShareText = { text -> viewModel.shareBillTextToWeChat(context, text) },
            onShareImage = { bill -> viewModel.shareBillImageToWeChat(bill) }
        )
    }
}

@Composable
private fun MonthlyBillsContent(
    state: BillingUiState,
    onSelectStatus: (BillStatus?) -> Unit,
    onGenerateBills: (Boolean) -> Unit,
    onOpenPay: (BillDetailItem) -> Unit,
    onOpenAdjust: (BillDetailItem) -> Unit,
    onOpenShare: (BillDetailItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("list_monthly_bills"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedStatusFilter == null,
                    onClick = { onSelectStatus(null) },
                    label = { Text("全部") }
                )
                BillStatus.entries.forEach { status ->
                    FilterChip(
                        selected = state.selectedStatusFilter == status,
                        onClick = { onSelectStatus(status) },
                        label = { Text(status.displayName) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onGenerateBills(false) },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_generate_monthly_bills")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("一键生成本月账单")
                }
                OutlinedButton(
                    onClick = { onGenerateBills(true) },
                    enabled = !state.isBusy,
                    modifier = Modifier.testTag("btn_refresh_unpaid_bills")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("重算未付")
                }
            }
        }

        if (state.bills.isEmpty()) {
            item {
                InfoCard {
                    EmptyStateView(
                        title = "本月暂无账单",
                        subtitle = "可先在“批量抄表”录入水电读数，再点击“一键生成本月账单”",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong
                    )
                }
            }
        } else {
            items(state.bills, key = { "bill_${it.bill.id}" }) { item ->
                BillCard(
                    item = item,
                    onPay = { onOpenPay(item) },
                    onAdjust = { onOpenAdjust(item) },
                    onShare = { onOpenShare(item) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BillCard(
    item: BillDetailItem,
    onPay: () -> Unit,
    onAdjust: () -> Unit,
    onShare: () -> Unit
) {
    val bill = item.bill
    val unpaidCents = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
    val isOverdue = item.isOverdue

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bill_card_${bill.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverdue) StatusDangerBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isOverdue) 1.5.dp else 1.dp,
            color = if (isOverdue) StatusDangerRed.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.buildingName} ${item.roomNumber} · ${item.tenantName}".trim(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "应收日 ${bill.dueDate}" + if (isOverdue) "（已逾期 ${item.overdueDays} 天）" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) StatusDangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BillStatusBadge(status = bill.status, isOverdue = isOverdue)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("房租 ${MoneyUtils.formatYuan(bill.rentCents)}", style = MaterialTheme.typography.bodySmall)
                Text("水费 ${MoneyUtils.formatYuan(bill.waterCents)}", style = MaterialTheme.typography.bodySmall)
                Text("电费 ${MoneyUtils.formatYuan(bill.electricityCents)}", style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("固定杂费 ${MoneyUtils.formatYuan(bill.fixedMiscCents)}", style = MaterialTheme.typography.bodySmall)
                if (bill.otherAdjustmentCents != 0L) {
                    Text("调整 ${MoneyUtils.formatYuan(bill.otherAdjustmentCents)}", style = MaterialTheme.typography.bodySmall)
                }
                if (item.meterReading == null) {
                    StatusBadge(
                        text = "未抄表",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (bill.notes.isNotBlank()) {
                Text(
                    text = "备注：${bill.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "合计 ${MoneyUtils.formatYuan(bill.totalAmountCents)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                    Text(
                        text = if (unpaidCents > 0L) {
                            "已收 ${MoneyUtils.formatYuan(bill.paidAmountCents)} · 待付 ${MoneyUtils.formatYuan(unpaidCents)}"
                        } else {
                            "已全额结清"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unpaidCents > 0L) StatusDangerRed else StatusSuccessGreen,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (bill.status != BillStatus.PAID) {
                        TextButton(
                            onClick = onAdjust,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.testTag("btn_bill_adjust_${bill.id}")
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("调整", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onShare,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("btn_bill_share_${bill.id}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("分享", style = MaterialTheme.typography.labelMedium)
                    }
                    if (bill.status != BillStatus.PAID) {
                        Button(
                            onClick = onPay,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("btn_bill_pay_${bill.id}")
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("收款", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchMeterContent(
    state: BillingUiState,
    onWaterChange: (Long, String) -> Unit,
    onElecChange: (Long, String) -> Unit,
    onToggleWaterReset: (Long, Boolean) -> Unit,
    onToggleElecReset: (Long, Boolean) -> Unit,
    onSaveAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .testTag("list_batch_meter"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.meterRows.isEmpty()) {
                item {
                    InfoCard {
                        EmptyStateView(
                            title = if (state.isLoadingMeters) "正在加载抄表列表..." else "暂无可抄表的在租房间",
                            subtitle = "房间办理入住后，即可在此统一录入当月水电表读数",
                            icon = Icons.Default.ElectricMeter
                        )
                    }
                }
            } else {
                items(state.meterRows, key = { "meter_${it.row.leaseId}" }) { item ->
                    BatchMeterRoomCard(
                        item = item,
                        onWaterChange = { onWaterChange(item.row.leaseId, it) },
                        onElecChange = { onElecChange(item.row.leaseId, it) },
                        onToggleWaterReset = { onToggleWaterReset(item.row.leaseId, it) },
                        onToggleElecReset = { onToggleElecReset(item.row.leaseId, it) }
                    )
                }
            }
        }

        if (state.meterRows.isNotEmpty()) {
            Button(
                onClick = onSaveAll,
                enabled = !state.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("btn_save_all_meters")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("保存全部抄表")
            }
        }
    }
}

@Composable
private fun BatchMeterRoomCard(
    item: EditableMeterRow,
    onWaterChange: (String) -> Unit,
    onElecChange: (String) -> Unit,
    onToggleWaterReset: (Boolean) -> Unit,
    onToggleElecReset: (Boolean) -> Unit
) {
    val row = item.row
    InfoCard(
        modifier = Modifier.testTag("meter_row_${row.roomId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${row.buildingName} ${row.roomNumber} · ${row.tenantName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (row.existingReadingId != null) {
                StatusBadge(
                    text = "已抄表",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = PrimaryBlue
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Water Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "上期水表：${MoneyUtils.formatReading(row.prevWaterHundredths)} 吨 (${MoneyUtils.formatYuan(row.waterUnitPriceCents)}/吨)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.isWaterReset,
                    onCheckedChange = onToggleWaterReset
                )
                Text("换表重置", style = MaterialTheme.typography.bodySmall)
            }
        }
        DecimalTextField(
            value = item.currWaterInput,
            onValueChange = onWaterChange,
            label = "本期水表读数",
            suffixText = "吨",
            isError = item.waterError != null,
            supportingText = item.waterError ?: run {
                val usage = item.waterUsageHundredths
                val fee = item.waterFeeCents
                if (usage != null && fee != null) {
                    "本期用量 ${MoneyUtils.formatReading(usage)} 吨 · 预估水费 ${MoneyUtils.formatYuan(fee)}"
                } else null
            },
            modifier = Modifier.testTag("input_meter_water_${row.roomId}")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Electricity Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "上期电表：${MoneyUtils.formatReading(row.prevElectricityHundredths)} 度 (${MoneyUtils.formatYuan(row.electricityUnitPriceCents)}/度)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.isElecReset,
                    onCheckedChange = onToggleElecReset
                )
                Text("换表重置", style = MaterialTheme.typography.bodySmall)
            }
        }
        DecimalTextField(
            value = item.currElecInput,
            onValueChange = onElecChange,
            label = "本期电表读数",
            suffixText = "度",
            isError = item.elecError != null,
            supportingText = item.elecError ?: run {
                val usage = item.elecUsageHundredths
                val fee = item.elecFeeCents
                if (usage != null && fee != null) {
                    "本期用量 ${MoneyUtils.formatReading(usage)} 度 · 预估电费 ${MoneyUtils.formatYuan(fee)}"
                } else null
            },
            modifier = Modifier.testTag("input_meter_elec_${row.roomId}")
        )
    }
}
