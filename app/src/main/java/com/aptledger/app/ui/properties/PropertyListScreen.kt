package com.aptledger.app.ui.properties

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.model.RoomStatusInfo
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.components.ConfirmDialog
import com.aptledger.app.ui.components.EmptyStateView
import com.aptledger.app.ui.components.InfoCard
import com.aptledger.app.ui.components.RoomStatusBadges
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.StatusDangerRed

@Composable
fun PropertyListScreen(
    viewModel: PropertiesViewModel,
    onNavigateToRoom: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.listUiState.collectAsStateWithLifecycle()

    var showManageBuildings by remember { mutableStateOf(false) }
    var editingBuilding by remember { mutableStateOf<BuildingEntity?>(null) }
    var showBuildingDialog by remember { mutableStateOf(false) }
    var buildingToDelete by remember { mutableStateOf<BuildingEntity?>(null) }
    var showRoomDialog by remember { mutableStateOf(false) }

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
            .testTag("screen_properties")
    ) {
        // Action Bar & Filter Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showManageBuildings = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_manage_buildings")
                ) {
                    Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("管理楼栋 (${state.buildings.size})")
                }
                Button(
                    onClick = {
                        if (state.buildings.isEmpty()) {
                            editingBuilding = null
                            showBuildingDialog = true
                        } else {
                            showRoomDialog = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_add_room")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.buildings.isEmpty()) "先建楼栋" else "新增房间")
                }
            }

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
                        label = { Text("全部楼栋") },
                        modifier = Modifier.testTag("chip_building_all")
                    )
                    state.buildings.forEach { building ->
                        FilterChip(
                            selected = state.selectedBuildingId == building.id,
                            onClick = { viewModel.selectBuilding(building.id) },
                            label = { Text(building.name) },
                            modifier = Modifier.testTag("chip_building_${building.id}")
                        )
                    }
                }
            }

            // Room Status Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !state.showArchived && state.selectedStatusFilter == null,
                    onClick = { viewModel.selectStatusFilter(null) },
                    label = { Text("全部状态") },
                    modifier = Modifier.testTag("chip_status_all")
                )
                listOf(
                    RoomStatus.RENTED,
                    RoomStatus.PENDING_RENT,
                    RoomStatus.EXPIRING_SOON,
                    RoomStatus.VACANT
                ).forEach { status ->
                    FilterChip(
                        selected = !state.showArchived && state.selectedStatusFilter == status,
                        onClick = { viewModel.selectStatusFilter(status) },
                        label = { Text(status.displayName) },
                        modifier = Modifier.testTag("chip_status_${status.name}")
                    )
                }
                if (state.archivedRoomCount > 0 || state.showArchived) {
                    FilterChip(
                        selected = state.showArchived,
                        onClick = { viewModel.setShowArchived(!state.showArchived) },
                        label = { Text("已归档 (${state.archivedRoomCount})") },
                        modifier = Modifier.testTag("chip_show_archived")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("list_rooms"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.rooms.isEmpty()) {
                item {
                    InfoCard {
                        EmptyStateView(
                            title = if (state.buildings.isEmpty()) "尚未添加楼栋与房间" else "暂无符合筛选条件的房间",
                            subtitle = if (state.buildings.isEmpty()) {
                                "请先新增楼栋/小区，再添加房间并办理租客入住"
                            } else {
                                "可切换筛选条件或点击“新增房间”录入房源"
                            },
                            icon = Icons.Default.MeetingRoom,
                            actionLabel = if (state.buildings.isEmpty()) "立即新增楼栋" else "新增房间",
                            onAction = {
                                if (state.buildings.isEmpty()) {
                                    editingBuilding = null
                                    showBuildingDialog = true
                                } else {
                                    showRoomDialog = true
                                }
                            }
                        )
                    }
                }
            } else {
                items(state.rooms, key = { "room_${it.room.id}" }) { info ->
                    RoomStatusCard(
                        info = info,
                        onClick = { onNavigateToRoom(info.room.id) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showManageBuildings) {
        ManageBuildingsDialog(
            buildings = state.buildings,
            onAddBuilding = {
                editingBuilding = null
                showBuildingDialog = true
            },
            onEditBuilding = { b ->
                editingBuilding = b
                showBuildingDialog = true
            },
            onDeleteBuilding = { b ->
                buildingToDelete = b
            },
            onDismiss = { showManageBuildings = false }
        )
    }

    if (showBuildingDialog) {
        BuildingDialog(
            initialBuilding = editingBuilding,
            isSubmitting = state.isSubmitting,
            onDismiss = { showBuildingDialog = false },
            onConfirm = { id, name, address, floors, notes, onError ->
                viewModel.saveBuilding(
                    id = id,
                    name = name,
                    address = address,
                    totalFloors = floors,
                    notes = notes,
                    onSuccess = { showBuildingDialog = false },
                    onError = onError
                )
            }
        )
    }

    buildingToDelete?.let { target ->
        ConfirmDialog(
            title = "删除楼栋",
            message = "确认删除楼栋“${target.name}”吗？若楼栋下仍有房间则不可删除。",
            confirmText = "确认删除",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteBuilding(target.id)
                buildingToDelete = null
            },
            onDismiss = { buildingToDelete = null }
        )
    }

    if (showRoomDialog) {
        RoomDialog(
            buildings = state.buildings,
            initialRoom = null,
            defaultBuildingId = state.selectedBuildingId,
            isSubmitting = state.isSubmitting,
            onDismiss = { showRoomDialog = false },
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
                    onSuccess = { showRoomDialog = false },
                    onError = onError
                )
            }
        )
    }
}

@Composable
private fun RoomStatusCard(
    info: RoomStatusInfo,
    onClick: () -> Unit
) {
    val room = info.room
    val activeLease = info.activeLease
    InfoCard(
        onClick = onClick,
        modifier = Modifier.testTag("room_card_${room.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${info.buildingName} · ${room.roomNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${room.floor}楼 · 租金 ${MoneyUtils.formatYuan(activeLease?.monthlyRentCents ?: room.standardMonthlyRentCents)}/月",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (info.unpaidAmountCents > 0L) {
                Text(
                    text = "待收 ${MoneyUtils.formatYuan(info.unpaidAmountCents)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusDangerRed
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        RoomStatusBadges(info = info)

        Spacer(modifier = Modifier.height(8.dp))
        if (room.isArchived) {
            Text(
                text = "已归档停用 · 点击查看历史记录或恢复启用",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (activeLease != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "租客：${activeLease.tenantName} (${activeLease.tenantPhone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "至 ${activeLease.endDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                text = "当前空置 · 点击进入详情办理入住",
                style = MaterialTheme.typography.bodySmall,
                color = PrimaryBlue
            )
        }
    }
}
