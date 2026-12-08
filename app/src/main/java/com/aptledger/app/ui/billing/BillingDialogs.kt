package com.aptledger.app.ui.billing

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aptledger.app.domain.model.BillDetailItem
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.components.ErrorBanner
import com.aptledger.app.ui.components.KeyValueRow
import com.aptledger.app.ui.components.MoneyTextField
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.StatusDangerRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentWriteOffDialog(
    billDetail: BillDetailItem,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amountCents: Long, channel: PaymentChannel, notes: String, onError: (String) -> Unit) -> Unit
) {
    val bill = billDetail.bill
    val remainingCents = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
    var amountInput by remember(bill.id) { mutableStateOf(MoneyUtils.formatPlainYuan(remainingCents)) }
    var selectedChannel by remember(bill.id) { mutableStateOf(PaymentChannel.WECHAT) }
    var notesInput by remember(bill.id) { mutableStateOf("") }
    var localError by remember(bill.id) { mutableStateOf<String?>(null) }

    val selectableChannels = remember {
        listOf(
            PaymentChannel.WECHAT,
            PaymentChannel.ALIPAY,
            PaymentChannel.BANK_CARD,
            PaymentChannel.CASH,
            PaymentChannel.OTHER
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text("收款销账 · ${billDetail.roomNumber}", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${billDetail.buildingName} ${billDetail.roomNumber} (${billDetail.tenantName}) · ${bill.billingMonth}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                KeyValueRow("账单总额", MoneyUtils.formatYuan(bill.totalAmountCents))
                KeyValueRow("已收金额", MoneyUtils.formatYuan(bill.paidAmountCents))
                KeyValueRow(
                    "待收余额",
                    MoneyUtils.formatYuan(remainingCents),
                    valueColor = StatusDangerRed,
                    boldValue = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoneyTextField(
                        value = amountInput,
                        onValueChange = {
                            amountInput = it
                            localError = null
                        },
                        label = "本次收款金额",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_payment_amount")
                    )
                    TextButton(
                        onClick = {
                            amountInput = MoneyUtils.formatPlainYuan(remainingCents)
                            localError = null
                        },
                        enabled = !isSubmitting
                    ) {
                        Text("全额")
                    }
                }

                Text(
                    text = "收款渠道",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectableChannels.forEach { channel ->
                        FilterChip(
                            selected = selectedChannel == channel,
                            onClick = { selectedChannel = channel },
                            label = { Text(channel.displayName) },
                            modifier = Modifier.testTag("chip_channel_${channel.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it; localError = null },
                    label = { Text("收款备注（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = MoneyUtils.parseYuanToCents(amountInput, allowNegative = false)
                    when {
                        cents == null || cents <= 0L -> localError = "请输入大于 0 的有效收款金额"
                        cents > remainingCents -> localError = "收款金额不能超过待收余额 ${MoneyUtils.formatYuan(remainingCents)}"
                        else -> onConfirm(cents, selectedChannel, notesInput) { errMsg ->
                            localError = errMsg
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_payment")
            ) {
                Text(if (isSubmitting) "提交中..." else "确认收款")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("取消")
            }
        }
    )
}

@Composable
fun BillAdjustmentDialog(
    billDetail: BillDetailItem,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (adjustmentCents: Long, notes: String, onError: (String) -> Unit) -> Unit
) {
    val bill = billDetail.bill
    var adjustmentInput by remember(bill.id) {
        mutableStateOf(
            if (bill.otherAdjustmentCents == 0L) "0.00" else MoneyUtils.formatPlainYuan(bill.otherAdjustmentCents)
        )
    }
    var notesInput by remember(bill.id) { mutableStateOf(bill.notes) }
    var localError by remember(bill.id) { mutableStateOf<String?>(null) }

    val baseAmount = bill.rentCents + bill.waterCents + bill.electricityCents + bill.fixedMiscCents
    val parsedAdj = MoneyUtils.parseYuanToCents(adjustmentInput, allowNegative = true)
    val previewTotal = parsedAdj?.let { baseAmount + it }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("调整账单与备注 · ${billDetail.roomNumber}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyValueRow("基础费用合计", MoneyUtils.formatYuan(baseAmount))
                MoneyTextField(
                    value = adjustmentInput,
                    onValueChange = {
                        adjustmentInput = it
                        localError = null
                    },
                    label = "其他调整金额（可输负数减免）",
                    allowNegative = true,
                    modifier = Modifier.testTag("input_bill_adjustment")
                )
                if (previewTotal != null) {
                    KeyValueRow(
                        label = "调整后总额",
                        value = MoneyUtils.formatYuan(previewTotal),
                        valueColor = if (previewTotal < bill.paidAmountCents) StatusDangerRed else PrimaryBlue,
                        boldValue = true
                    )
                }
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it; localError = null },
                    label = { Text("账单备注") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_bill_notes")
                )
                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val adj = MoneyUtils.parseYuanToCents(adjustmentInput, allowNegative = true)
                    if (adj == null) {
                        localError = "请输入有效的调整金额（如 50 或 -20.00）"
                        return@Button
                    }
                    val total = baseAmount + adj
                    if (total < 0L) {
                        localError = "调整后账单总额不能小于 0"
                        return@Button
                    }
                    if (total < bill.paidAmountCents) {
                        localError = "调整后总额不能低于已收金额 ${MoneyUtils.formatYuan(bill.paidAmountCents)}"
                        return@Button
                    }
                    onConfirm(adj, notesInput) { errMsg ->
                        localError = errMsg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_adjustment")
            ) {
                Text(if (isSubmitting) "保存中..." else "保存调整")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillShareBottomSheet(
    shareState: ShareSheetState,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onShareImage: (BillDetailItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "分享账单到微信 · ${shareState.billDetail.buildingName} ${shareState.billDetail.roomNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Formatted Text Preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = shareState.formattedText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopyText(shareState.formattedText) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_copy_bill_text")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("复制文本")
                }
                Button(
                    onClick = { onShareText(shareState.formattedText) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_share_bill_text")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("分享文本到微信")
                }
            }

            Text(
                text = "账单长图预览",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 360.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    shareState.isGeneratingImage -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text("正在生成高清账单长图...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    shareState.imageError != null -> {
                        Text(
                            text = shareState.imageError,
                            color = StatusDangerRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    shareState.previewBitmap != null -> {
                        Image(
                            bitmap = shareState.previewBitmap.asImageBitmap(),
                            contentDescription = "账单长图预览",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .testTag("img_bill_preview")
                        )
                    }
                }
            }

            Button(
                onClick = { onShareImage(shareState.billDetail) },
                enabled = shareState.previewBitmap != null && !shareState.isGeneratingImage && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_share_bill_image")
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBusy) "正在生成并分享..." else "分享账单长图到微信")
            }
        }
    }
}
