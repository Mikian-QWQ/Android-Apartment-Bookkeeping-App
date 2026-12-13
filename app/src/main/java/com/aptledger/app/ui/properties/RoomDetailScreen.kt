package com.aptledger.app.ui.properties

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.PaymentChannel
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.billing.PaymentWriteOffDialog
import com.aptledger.app.ui.components.BillStatusBadge
import com.aptledger.app.ui.components.ConfirmDialog
import com.aptledger.app.ui.components.InfoCard
import com.aptledger.app.ui.components.KeyValueRow
import com.aptledger.app.ui.components.RoomStatusBadges
import com.aptledger.app.ui.components.SectionHeader
import com.aptledger.app.ui.components.StatusBadge
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusOrange
import com.aptledger.app.ui.theme.StatusSuccessGreen

@Composable
fun RoomDetailScreen(
    roomId: Long,
    viewModel: PropertiesViewModel,
    onNavigateBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState by viewModel.listUiState.collectAsStateWithLifecycle()
    val detailStateFlow = remember(roomId) { viewModel.observeRoomDetail(roomId) }
    val state by detailStateFlow.collectAsStateWithLifecycle()

    var showEditRoomDialog by remember { mutableStateOf(false) }
    var showDeleteRoomConfirm by remember { mutableStateOf(false) }
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var editingTenantLease by remember { mutableStateOf<LeaseEntity?>(null) }
    var leaseToDelete by remember { mutableStateOf<LeaseEntity?>(null) }
    var revealedIdCardLeaseIds by remember { mutableStateOf(setOf<Long>()) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            onShowMessage(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(roomId, state.isDeleted) {
        if (state.isDeleted) {
            viewModel.consumeRoomDeleted(roomId)
            onNavigateBack()
        }
    }

    val room = state.room
    val building = state.building
    val statusInfo = state.statusInfo

    if (room == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("正在加载房间详情...", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val fixedMiscTotal = room.internetFeeCents +
        room.trashFeeCents +
        room.propertyFeeCents +
        room.sharedFeeCents +
        room.otherFixedFeeCents

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_room_detail"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Room Config Card
        item {
            InfoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${building?.name.orEmpty()} · ${room.roomNumber}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "所在楼层：${room.floor}楼",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (statusInfo != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    RoomStatusBadges(info = statusInfo)
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(10.dp))

                KeyValueRow("标准月租", "${MoneyUtils.formatYuan(room.standardMonthlyRentCents)}/月", boldValue = true)
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow("默认押金", MoneyUtils.formatYuan(room.defaultDepositCents))
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow(
                    "水电单价",
                    "水 ${MoneyUtils.formatYuan(room.waterUnitPriceCents)}/吨 · 电 ${MoneyUtils.formatYuan(room.electricityUnitPriceCents)}/度"
                )
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow("固定杂费合计", "${MoneyUtils.formatYuan(fixedMiscTotal)}/月")
                if (fixedMiscTotal > 0L) {
                    val parts = buildList {
                        if (room.internetFeeCents > 0L) add("网费 ${MoneyUtils.formatYuan(room.internetFeeCents)}")
                        if (room.trashFeeCents > 0L) add("垃圾费 ${MoneyUtils.formatYuan(room.trashFeeCents)}")
                        if (room.propertyFeeCents > 0L) add("物业费 ${MoneyUtils.formatYuan(room.propertyFeeCents)}")
                        if (room.sharedFeeCents > 0L) add("公摊 ${MoneyUtils.formatYuan(room.sharedFeeCents)}")
                        if (room.otherFixedFeeCents > 0L) add("其他 ${MoneyUtils.formatYuan(room.otherFixedFeeCents)}")
                    }
                    Text(
                        text = parts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (room.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "备注：${room.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (room.isArchived) {
                    StatusBadge(
                        text = "已归档停用",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditRoomDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_edit_room")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("编辑", style = MaterialTheme.typography.labelLarge)
                    }
                    if (state.activeLease == null) {
                        OutlinedButton(
                            onClick = { viewModel.setRoomArchived(room.id, !room.isArchived) },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(if (room.isArchived) "btn_unarchive_room" else "btn_archive_room")
                        ) {
                            Icon(
                                imageVector = if (room.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (room.isArchived) "恢复" else "归档",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showDeleteRoomConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDangerRed),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_delete_room")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("删除", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Active Lease or Vacant Check-in Card
        item {
            val activeLease = state.activeLease
            if (activeLease != null) {
                val idRevealed = activeLease.id in revealedIdCardLeaseIds
                InfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "当前在租租约",
                            subtitle = "${activeLease.startDate} 至 ${activeLease.endDate}",
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { editingTenantLease = activeLease },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.testTag("btn_edit_active_tenant")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("编辑信息", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    KeyValueRow("租客姓名", activeLease.tenantName, boldValue = true)
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("联系电话", activeLease.tenantPhone)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "身份证号",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (activeLease.tenantIdCard.isBlank()) {
                                    "未填写"
                                } else if (idRevealed) {
                                    activeLease.tenantIdCard
                                } else {
                                    InputValidator.maskIdCard(activeLease.tenantIdCard)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (activeLease.tenantIdCard.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.testTag("text_active_tenant_idcard")
                            )
                            if (activeLease.tenantIdCard.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        revealedIdCardLeaseIds = if (idRevealed) {
                                            revealedIdCardLeaseIds - activeLease.id
                                        } else {
                                            revealedIdCardLeaseIds + activeLease.id
                                        }
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("btn_toggle_active_idcard")
                                ) {
                                    Icon(
                                        imageVector = if (idRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (idRevealed) "隐藏身份证号" else "查看完整身份证号",
                                        modifier = Modifier.size(16.dp),
                                        tint = PrimaryBlue
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("约定月租 / 实收押金", "${MoneyUtils.formatYuan(activeLease.monthlyRentCents)} / ${MoneyUtils.formatYuan(activeLease.depositCents)}")
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("付款周期 / 收租日", "每${activeLease.paymentCycleMonths}月 · 每月${activeLease.monthlyRentDay}日")
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow(
                        "最近水/电底数",
                        "水 ${MoneyUtils.formatReading(state.prevWaterHundredths)}吨 · 电 ${MoneyUtils.formatReading(state.prevElectricityHundredths)}度"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showCheckoutSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_open_checkout")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("退房结算")
                    }
                }
            } else if (room.isArchived) {
                InfoCard {
                    SectionHeader(
                        title = "房间已归档停用",
                        subtitle = "已从日常房源列表与空置率统计中隐藏，历史收支报表完整保留"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.setRoomArchived(room.id, false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_unarchive_room_card")
                    ) {
                        Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("恢复启用房间")
                    }
                }
            } else {
                InfoCard {
                    SectionHeader(
                        title = "房间当前空置",
                        subtitle = "可登记新租客入住并设置起止租期与初始水电底数"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showCheckInDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_open_checkin")
                    ) {
                        Icon(Icons.Default.AddHome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("办理入住")
                    }
                }
            }
        }

        // Room Bills
        item {
            SectionHeader(
                title = "房间账单 (${state.roomBills.size})",
                subtitle = "按账单月份倒序排列"
            )
        }
        if (state.roomBills.isEmpty()) {
            item {
                InfoCard {
                    Text(
                        text = "暂无账单记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.roomBills, key = { "bill_${it.id}" }) { bill ->
                val remaining = (bill.totalAmountCents - bill.paidAmountCents).coerceAtLeast(0L)
                InfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${bill.billingMonth} 账单",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "应收日 ${bill.dueDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BillStatusBadge(status = bill.status)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    KeyValueRow("应收合计", MoneyUtils.formatYuan(bill.totalAmountCents), boldValue = true)
                    KeyValueRow(
                        label = "已收 / 待付",
                        value = "${MoneyUtils.formatYuan(bill.paidAmountCents)} / ${MoneyUtils.formatYuan(remaining)}",
                        valueColor = if (remaining > 0L) StatusDangerRed else StatusSuccessGreen
                    )
                    if (bill.status != BillStatus.PAID) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.openDetailPayment(bill.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("去收款", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Historical Leases
        if (state.historicalLeases.isNotEmpty()) {
            item {
                SectionHeader(title = "历史租约与退房记录 (${state.historicalLeases.size})")
            }
            items(state.historicalLeases, key = { "lease_${it.id}" }) { lease ->
                val refund = lease.depositRefundCents ?: 0L
                val decodedNotes = viewModel.checkoutSettlementEngine.decodeDeductionNotes(lease.checkoutDeductionNotes)
                val histIdRevealed = lease.id in revealedIdCardLeaseIds
                InfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${lease.tenantName} (${lease.tenantPhone})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "已退房 ${lease.checkoutDate ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (lease.tenantIdCard.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "身份证号",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (histIdRevealed) {
                                        lease.tenantIdCard
                                    } else {
                                        InputValidator.maskIdCard(lease.tenantIdCard)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = {
                                        revealedIdCardLeaseIds = if (histIdRevealed) {
                                            revealedIdCardLeaseIds - lease.id
                                        } else {
                                            revealedIdCardLeaseIds + lease.id
                                        }
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (histIdRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (histIdRevealed) "隐藏身份证号" else "查看完整身份证号",
                                        modifier = Modifier.size(15.dp),
                                        tint = PrimaryBlue
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    KeyValueRow("租期", "${lease.startDate} ~ ${lease.endDate}")
                    KeyValueRow("退房水/电费", "${MoneyUtils.formatYuan(lease.checkoutWaterFeeCents ?: 0L)} / ${MoneyUtils.formatYuan(lease.checkoutElectricityFeeCents ?: 0L)}")
                    KeyValueRow("其他扣费", MoneyUtils.formatYuan(lease.checkoutDeductionCents ?: 0L))
                    if (decodedNotes != null && decodedNotes.items.isNotEmpty()) {
                        Text(
                            text = "扣费明细：" + decodedNotes.items.joinToString("，") { "${it.title} ${MoneyUtils.formatYuan(it.amountCents)}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!decodedNotes?.remarks.isNullOrBlank()) {
                        Text(
                            text = "退房备注：${decodedNotes?.remarks}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    KeyValueRow(
                        label = if (refund >= 0L) "实退押金" else "租客补缴",
                        value = MoneyUtils.formatYuan(kotlin.math.abs(refund)),
                        valueColor = if (refund >= 0L) StatusSuccessGreen else StatusDangerRed,
                        boldValue = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { editingTenantLease = lease },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.testTag("btn_edit_lease_${lease.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("编辑信息", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = { leaseToDelete = lease },
                            colors = ButtonDefaults.textButtonColors(contentColor = StatusDangerRed),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.testTag("btn_delete_lease_${lease.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("删除记录", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEditRoomDialog) {
        RoomDialog(
            buildings = listState.buildings,
            initialRoom = room,
            defaultBuildingId = room.buildingId,
            canChangeBuilding = state.activeLease == null &&
                state.historicalLeases.isEmpty() &&
                state.roomBills.isEmpty(),
            isSubmitting = state.isSubmitting,
            onDismiss = { showEditRoomDialog = false },
            onConfirm = { id, bId, num, floor, rent, dep, wPrice, ePrice, net, trash, prop, shared, other, notes, onError ->
                viewModel.saveRoom(
                    id = id,
                    buildingId = bId,
                    roomNumber = num,
                    floor = floor,
                    standardMonthlyRentCents = rent,
                    defaultDepositCents = dep,
                    waterUnitPriceCents = wPrice,
                    electricityUnitPriceCents = ePrice,
                    internetFeeCents = net,
                    trashFeeCents = trash,
                    propertyFeeCents = prop,
                    sharedFeeCents = shared,
                    otherFixedFeeCents = other,
                    notes = notes,
                    onSuccess = { showEditRoomDialog = false },
                    onError = onError
                )
            }
        )
    }

    if (showDeleteRoomConfirm) {
        val hasHistory = state.historicalLeases.isNotEmpty() || state.roomBills.isNotEmpty()
        if (state.activeLease != null) {
            ConfirmDialog(
                title = "无法删除在租房间",
                message = "房间“${room.roomNumber}”当前仍有在租租约，请先办理退房结算后再归档或删除。",
                confirmText = "知道了",
                onConfirm = { showDeleteRoomConfirm = false },
                onDismiss = { showDeleteRoomConfirm = false }
            )
        } else if (!hasHistory) {
            ConfirmDialog(
                title = "删除房间",
                message = "确认删除房间“${room.roomNumber}”吗？该操作不可恢复。",
                confirmText = "确认删除",
                isDestructive = true,
                onConfirm = {
                    showDeleteRoomConfirm = false
                    viewModel.deleteRoom(room.id, forceDeleteHistory = false)
                },
                onDismiss = { showDeleteRoomConfirm = false }
            )
        } else {
            AlertDialog(
                onDismissRequest = { showDeleteRoomConfirm = false },
                title = { Text("处理含历史记录的房间", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        text = "房间“${room.roomNumber}”存在历史租约或账单记录：\n\n" +
                            "• 归档停用（推荐）：从房源列表和空置率中隐藏，完整保留历史收支报表。\n" +
                            "• 彻底删除：同步清除该房间的历史租约、抄表、账单和收款记录（会影响对应月份的历史报表且不可恢复）。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!room.isArchived) {
                            OutlinedButton(
                                onClick = {
                                    showDeleteRoomConfirm = false
                                    viewModel.setRoomArchived(room.id, true)
                                },
                                modifier = Modifier.testTag("btn_dialog_archive_room")
                            ) {
                                Text("归档停用")
                            }
                        }
                        Button(
                            onClick = {
                                showDeleteRoomConfirm = false
                                viewModel.deleteRoom(room.id, forceDeleteHistory = true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDangerRed),
                            modifier = Modifier.testTag("btn_force_delete_room")
                        ) {
                            Text("彻底删除")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteRoomConfirm = false }) { Text("取消") }
                }
            )
        }
    }

    leaseToDelete?.let { targetLease ->
        ConfirmDialog(
            title = "删除历史租约记录",
            message = "确认删除租客“${targetLease.tenantName}”（${targetLease.startDate} ~ ${targetLease.checkoutDate ?: targetLease.endDate}）的历史记录吗？将同步清理该租约关联的抄表、账单和收款记录，可能影响对应月份的历史收支报表，且不可恢复。",
            confirmText = "彻底删除",
            isDestructive = true,
            onConfirm = {
                leaseToDelete = null
                viewModel.deleteHistoricalLease(targetLease.id)
            },
            onDismiss = { leaseToDelete = null }
        )
    }

    editingTenantLease?.let { targetLease ->
        EditTenantInfoDialog(
            lease = targetLease,
            isSubmitting = state.isSubmitting,
            onDismiss = { editingTenantLease = null },
            onConfirm = { name, phone, idCard, onError ->
                viewModel.updateTenantInfo(
                    leaseId = targetLease.id,
                    tenantName = name,
                    tenantPhone = phone,
                    tenantIdCard = idCard,
                    onSuccess = { editingTenantLease = null },
                    onError = onError
                )
            }
        )
    }

    if (showCheckInDialog) {
        CheckInDialog(
            room = room,
            today = viewModel.clockProvider.today(),
            isSubmitting = state.isSubmitting,
            onDismiss = { showCheckInDialog = false },
            onConfirm = { name, phone, idCard, start, end, cycle, rentDay, water, elec, rent, deposit, onError ->
                viewModel.checkIn(
                    roomId = room.id,
                    tenantName = name,
                    tenantPhone = phone,
                    tenantIdCard = idCard,
                    startDate = start,
                    endDate = end,
                    paymentCycleMonths = cycle,
                    monthlyRentDay = rentDay,
                    initialWaterHundredths = water,
                    initialElectricityHundredths = elec,
                    monthlyRentCents = rent,
                    depositCents = deposit,
                    onSuccess = { showCheckInDialog = false },
                    onError = onError
                )
            }
        )
    }

    val activeLease = state.activeLease
    if (showCheckoutSheet && activeLease != null) {
        CheckoutSettlementSheet(
            roomNumber = room.roomNumber,
            lease = activeLease,
            prevWaterHundredths = state.prevWaterHundredths,
            prevElectricityHundredths = state.prevElectricityHundredths,
            today = viewModel.clockProvider.today(),
            preview = state.checkoutPreview,
            previewError = state.checkoutPreviewError,
            isSubmitting = state.isSubmitting,
            onPreviewChanged = { date, wText, eText, wReset, eReset, deductions, remarks ->
                viewModel.updateCheckoutPreview(
                    leaseId = activeLease.id,
                    checkoutDate = date,
                    checkoutWaterText = wText,
                    checkoutElectricityText = eText,
                    isWaterReset = wReset,
                    isElectricityReset = eReset,
                    deductions = deductions,
                    remarks = remarks
                )
            },
            onDismiss = { showCheckoutSheet = false },
            onConfirmCheckout = { date, waterH, elecH, wReset, eReset, deductions, remarks, onError ->
                viewModel.confirmCheckout(
                    roomId = room.id,
                    leaseId = activeLease.id,
                    checkoutDate = date,
                    checkoutWaterHundredths = waterH,
                    checkoutElectricityHundredths = elecH,
                    isWaterReset = wReset,
                    isElectricityReset = eReset,
                    deductions = deductions,
                    remarks = remarks,
                    onSuccess = { showCheckoutSheet = false },
                    onError = onError
                )
            }
        )
    }

    state.billForPayment?.let { billDetail ->
        PaymentWriteOffDialog(
            billDetail = billDetail,
            isSubmitting = state.isSubmitting,
            onDismiss = viewModel::dismissDetailPayment,
            onConfirm = { amountCents: Long, channel: PaymentChannel, notes: String, onError: (String) -> Unit ->
                viewModel.submitDetailPayment(billDetail.bill.id, amountCents, channel, notes, onError)
            }
        )
    }
}
