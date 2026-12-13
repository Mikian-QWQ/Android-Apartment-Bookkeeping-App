package com.aptledger.app.ui.properties

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.RoomEntity
import com.aptledger.app.domain.model.CheckoutSettlementPreview
import com.aptledger.app.domain.model.DeductionItem
import com.aptledger.app.domain.util.InputValidator
import com.aptledger.app.domain.util.MoneyUtils
import com.aptledger.app.ui.components.DateInputWithPicker
import com.aptledger.app.ui.components.DecimalTextField
import com.aptledger.app.ui.components.ErrorBanner
import com.aptledger.app.ui.components.KeyValueRow
import com.aptledger.app.ui.components.MoneyTextField
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.StatusDangerBg
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusSuccessBg
import com.aptledger.app.ui.theme.StatusSuccessGreen
import java.time.LocalDate

@Composable
fun BuildingDialog(
    initialBuilding: BuildingEntity?,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (id: Long, name: String, address: String, totalFloors: Int, notes: String, onError: (String) -> Unit) -> Unit
) {
    var name by remember(initialBuilding?.id) { mutableStateOf(initialBuilding?.name ?: "") }
    var address by remember(initialBuilding?.id) { mutableStateOf(initialBuilding?.address ?: "") }
    var totalFloorsText by remember(initialBuilding?.id) {
        mutableStateOf((initialBuilding?.totalFloors ?: 6).toString())
    }
    var notes by remember(initialBuilding?.id) { mutableStateOf(initialBuilding?.notes ?: "") }
    var localError by remember(initialBuilding?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = if (initialBuilding == null) "新增楼栋/小区" else "编辑楼栋",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        localError = null
                    },
                    label = { Text("楼栋/小区名称 *") },
                    placeholder = { Text("例如：阳光公寓A栋") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_building_name")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("地址（选填）") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_building_address")
                )
                OutlinedTextField(
                    value = totalFloorsText,
                    onValueChange = { raw ->
                        totalFloorsText = raw.filter { it.isDigit() }
                        localError = null
                    },
                    label = { Text("总楼层数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_building_floors")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注（选填）") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nameRes = InputValidator.validateRequiredName(name, "楼栋名称")
                    if (!nameRes.isValid) {
                        localError = nameRes.errorMessageOrNull
                        return@Button
                    }
                    val floors = totalFloorsText.toIntOrNull()
                    if (floors == null || floors !in 1..200) {
                        localError = "楼层数必须在 1 到 200 之间"
                        return@Button
                    }
                    onConfirm(initialBuilding?.id ?: 0L, name, address, floors, notes) { errMsg ->
                        localError = errMsg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_building")
            ) {
                Text(if (isSubmitting) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("取消") }
        }
    )
}

@Composable
fun ManageBuildingsDialog(
    buildings: List<BuildingEntity>,
    onAddBuilding: () -> Unit,
    onEditBuilding: (BuildingEntity) -> Unit,
    onDeleteBuilding: (BuildingEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("楼栋管理", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (buildings.isEmpty()) {
                    Text(
                        "暂无楼栋，请点击下方按钮添加",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    buildings.forEach { building ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(building.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    val sub = buildString {
                                        append("${building.totalFloors}层")
                                        if (building.address.isNotBlank()) append(" · ${building.address}")
                                    }
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(
                                        onClick = { onEditBuilding(building) },
                                        modifier = Modifier.testTag("btn_edit_building_${building.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "编辑楼栋", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteBuilding(building) },
                                        modifier = Modifier.testTag("btn_delete_building_${building.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "删除楼栋", tint = StatusDangerRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAddBuilding,
                modifier = Modifier.testTag("btn_manage_add_building")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("新增楼栋")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomDialog(
    buildings: List<BuildingEntity>,
    initialRoom: RoomEntity?,
    defaultBuildingId: Long?,
    canChangeBuilding: Boolean = true,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (
        id: Long,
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
        onError: (String) -> Unit
    ) -> Unit
) {
    var selectedBuildingId by remember(initialRoom?.id, defaultBuildingId) {
        mutableStateOf(initialRoom?.buildingId ?: defaultBuildingId ?: buildings.firstOrNull()?.id ?: 0L)
    }
    var roomNumber by remember(initialRoom?.id) { mutableStateOf(initialRoom?.roomNumber ?: "") }
    var floorText by remember(initialRoom?.id) { mutableStateOf((initialRoom?.floor ?: 1).toString()) }
    var rentText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.standardMonthlyRentCents) } ?: "1800.00")
    }
    var depositText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.defaultDepositCents) } ?: "1800.00")
    }
    var waterPriceText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.waterUnitPriceCents) } ?: "5.00")
    }
    var elecPriceText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.electricityUnitPriceCents) } ?: "1.00")
    }
    var internetText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.internetFeeCents) } ?: "0.00")
    }
    var trashText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.trashFeeCents) } ?: "0.00")
    }
    var propertyText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.propertyFeeCents) } ?: "0.00")
    }
    var sharedText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.sharedFeeCents) } ?: "0.00")
    }
    var otherFeeText by remember(initialRoom?.id) {
        mutableStateOf(initialRoom?.let { MoneyUtils.formatPlainYuan(it.otherFixedFeeCents) } ?: "0.00")
    }
    var notes by remember(initialRoom?.id) { mutableStateOf(initialRoom?.notes ?: "") }
    var localError by remember(initialRoom?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = if (initialRoom == null) "新增房间" else "编辑房间配置",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("所属楼栋", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    buildings.forEach { b ->
                        FilterChip(
                            selected = selectedBuildingId == b.id,
                            onClick = { if (canChangeBuilding) selectedBuildingId = b.id },
                            enabled = canChangeBuilding || selectedBuildingId == b.id,
                            label = { Text(b.name) }
                        )
                    }
                }
                if (!canChangeBuilding && initialRoom != null) {
                    Text(
                        text = "该房间已有历史业务记录，不可变更所属楼栋",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roomNumber,
                        onValueChange = {
                            roomNumber = it
                            localError = null
                        },
                        label = { Text("房号 *") },
                        placeholder = { Text("301") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("input_room_number")
                    )
                    OutlinedTextField(
                        value = floorText,
                        onValueChange = { floorText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("楼层") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("input_room_floor")
                    )
                }

                MoneyTextField(
                    value = rentText,
                    onValueChange = { rentText = it; localError = null },
                    label = "标准月租",
                    modifier = Modifier.testTag("input_room_rent")
                )
                MoneyTextField(
                    value = depositText,
                    onValueChange = { depositText = it; localError = null },
                    label = "默认押金",
                    modifier = Modifier.testTag("input_room_deposit")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyTextField(
                        value = waterPriceText,
                        onValueChange = { waterPriceText = it; localError = null },
                        label = "水费单价",
                        suffixText = "元/吨",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_room_water_price")
                    )
                    MoneyTextField(
                        value = elecPriceText,
                        onValueChange = { elecPriceText = it; localError = null },
                        label = "电费单价",
                        suffixText = "元/度",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_room_elec_price")
                    )
                }

                Text(
                    text = "固定杂费配置（每月自动带入账单）",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyTextField(
                        value = internetText,
                        onValueChange = { internetText = it },
                        label = "网费",
                        modifier = Modifier.weight(1f)
                    )
                    MoneyTextField(
                        value = trashText,
                        onValueChange = { trashText = it },
                        label = "垃圾费",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyTextField(
                        value = propertyText,
                        onValueChange = { propertyText = it },
                        label = "物业费",
                        modifier = Modifier.weight(1f)
                    )
                    MoneyTextField(
                        value = sharedText,
                        onValueChange = { sharedText = it },
                        label = "公摊费",
                        modifier = Modifier.weight(1f)
                    )
                }
                MoneyTextField(
                    value = otherFeeText,
                    onValueChange = { otherFeeText = it },
                    label = "其他固定杂费"
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("房间备注（选填）") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedBuildingId <= 0L) {
                        localError = "请先选择楼栋"
                        return@Button
                    }
                    val roomNumRes = InputValidator.validateRequiredName(roomNumber, "房号")
                    if (!roomNumRes.isValid) {
                        localError = roomNumRes.errorMessageOrNull
                        return@Button
                    }
                    val floor = floorText.toIntOrNull()
                    if (floor == null || floor !in 1..200) {
                        localError = "楼层必须在 1 到 200 之间"
                        return@Button
                    }
                    val rent = MoneyUtils.parseYuanToCents(rentText)
                    val deposit = MoneyUtils.parseYuanToCents(depositText)
                    val waterPrice = MoneyUtils.parseYuanToCents(waterPriceText)
                    val elecPrice = MoneyUtils.parseYuanToCents(elecPriceText)
                    val internet = MoneyUtils.parseYuanToCents(internetText.ifBlank { "0" })
                    val trash = MoneyUtils.parseYuanToCents(trashText.ifBlank { "0" })
                    val prop = MoneyUtils.parseYuanToCents(propertyText.ifBlank { "0" })
                    val shared = MoneyUtils.parseYuanToCents(sharedText.ifBlank { "0" })
                    val other = MoneyUtils.parseYuanToCents(otherFeeText.ifBlank { "0" })
                    if (rent == null || deposit == null || waterPrice == null || elecPrice == null ||
                        internet == null || trash == null || prop == null || shared == null || other == null
                    ) {
                        localError = "请检查金额输入格式（非负且最多两位小数）"
                        return@Button
                    }
                    onConfirm(
                        initialRoom?.id ?: 0L,
                        selectedBuildingId,
                        roomNumber,
                        floor,
                        rent,
                        deposit,
                        waterPrice,
                        elecPrice,
                        internet,
                        trash,
                        prop,
                        shared,
                        other,
                        notes
                    ) { errMsg ->
                        localError = errMsg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_room")
            ) {
                Text(if (isSubmitting) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("取消") }
        }
    )
}

@Composable
fun CheckInDialog(
    room: RoomEntity,
    today: LocalDate,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (
        tenantName: String,
        tenantPhone: String,
        tenantIdCard: String,
        startDate: String,
        endDate: String,
        paymentCycleMonths: Int,
        monthlyRentDay: Int,
        initialWaterHundredths: Long,
        initialElectricityHundredths: Long,
        monthlyRentCents: Long,
        depositCents: Long,
        onError: (String) -> Unit
    ) -> Unit
) {
    var tenantName by remember { mutableStateOf("") }
    var tenantPhone by remember { mutableStateOf("") }
    var tenantIdCard by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(today.toString()) }
    var endDate by remember { mutableStateOf(today.plusYears(1).minusDays(1).toString()) }
    var paymentCycleText by remember { mutableStateOf("1") }
    var monthlyRentDayText by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var initialWaterText by remember { mutableStateOf("0.00") }
    var initialElecText by remember { mutableStateOf("0.00") }
    var monthlyRentText by remember(room.id) {
        mutableStateOf(MoneyUtils.formatPlainYuan(room.standardMonthlyRentCents))
    }
    var depositText by remember(room.id) {
        mutableStateOf(MoneyUtils.formatPlainYuan(room.defaultDepositCents))
    }
    var localError by remember(room.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("办理入住 · ${room.roomNumber}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = tenantName,
                    onValueChange = { tenantName = it; localError = null },
                    label = { Text("租客姓名 *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_checkin_name")
                )
                OutlinedTextField(
                    value = tenantPhone,
                    onValueChange = { tenantPhone = it; localError = null },
                    label = { Text("手机号 *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_checkin_phone")
                )
                OutlinedTextField(
                    value = tenantIdCard,
                    onValueChange = {
                        tenantIdCard = it.filter { ch -> ch.isDigit() || ch == 'x' || ch == 'X' }.take(18)
                        localError = null
                    },
                    label = { Text("身份证号（选填，18位）") },
                    placeholder = { Text("选填，支持18位二代身份证校验") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_checkin_idcard")
                )
                DateInputWithPicker(
                    value = startDate,
                    onValueChange = { startDate = it; localError = null },
                    label = "起租日期 *",
                    modifier = Modifier.testTag("input_checkin_start")
                )
                DateInputWithPicker(
                    value = endDate,
                    onValueChange = { endDate = it; localError = null },
                    label = "到期日期 *",
                    modifier = Modifier.testTag("input_checkin_end")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paymentCycleText,
                        onValueChange = { paymentCycleText = it.filter { c -> c.isDigit() } },
                        label = { Text("付款周期(月)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_checkin_cycle")
                    )
                    OutlinedTextField(
                        value = monthlyRentDayText,
                        onValueChange = { monthlyRentDayText = it.filter { c -> c.isDigit() } },
                        label = { Text("每月收租日(1-31)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_checkin_rent_day")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalTextField(
                        value = initialWaterText,
                        onValueChange = { initialWaterText = it; localError = null },
                        label = "初始水表底数",
                        suffixText = "吨",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_checkin_water")
                    )
                    DecimalTextField(
                        value = initialElecText,
                        onValueChange = { initialElecText = it; localError = null },
                        label = "初始电表底数",
                        suffixText = "度",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_checkin_elec")
                    )
                }
                MoneyTextField(
                    value = monthlyRentText,
                    onValueChange = { monthlyRentText = it; localError = null },
                    label = "约定月租",
                    modifier = Modifier.testTag("input_checkin_rent")
                )
                MoneyTextField(
                    value = depositText,
                    onValueChange = { depositText = it; localError = null },
                    label = "实收押金",
                    modifier = Modifier.testTag("input_checkin_deposit")
                )
                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cycle = paymentCycleText.toIntOrNull()
                    val rentDay = monthlyRentDayText.toIntOrNull()
                    val water = MoneyUtils.parseReadingToHundredths(initialWaterText)
                    val elec = MoneyUtils.parseReadingToHundredths(initialElecText)
                    val rent = MoneyUtils.parseYuanToCents(monthlyRentText)
                    val deposit = MoneyUtils.parseYuanToCents(depositText)
                    if (cycle == null || rentDay == null || water == null || elec == null || rent == null || deposit == null) {
                        localError = "请填写完整有效的数字、读数与金额"
                        return@Button
                    }
                    val validation = InputValidator.validateLeaseInput(
                        tenantName = tenantName,
                        tenantPhone = tenantPhone,
                        tenantIdCard = tenantIdCard,
                        startDate = startDate,
                        endDate = endDate,
                        paymentCycleMonths = cycle,
                        monthlyRentDay = rentDay,
                        monthlyRentCents = rent,
                        depositCents = deposit,
                        initialWaterHundredths = water,
                        initialElectricityHundredths = elec
                    )
                    if (!validation.isValid) {
                        localError = validation.errorMessageOrNull
                        return@Button
                    }
                    onConfirm(
                        tenantName,
                        tenantPhone,
                        tenantIdCard,
                        startDate,
                        endDate,
                        cycle,
                        rentDay,
                        water,
                        elec,
                        rent,
                        deposit
                    ) { errMsg ->
                        localError = errMsg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_checkin")
            ) {
                Text(if (isSubmitting) "提交中..." else "确认入住")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("取消") }
        }
    )
}

@Composable
fun EditTenantInfoDialog(
    lease: LeaseEntity,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (
        tenantName: String,
        tenantPhone: String,
        tenantIdCard: String,
        onError: (String) -> Unit
    ) -> Unit
) {
    var tenantName by remember(lease.id) { mutableStateOf(lease.tenantName) }
    var tenantPhone by remember(lease.id) { mutableStateOf(lease.tenantPhone) }
    var tenantIdCard by remember(lease.id) { mutableStateOf(lease.tenantIdCard) }
    var localError by remember(lease.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("编辑租客信息", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = tenantName,
                    onValueChange = { tenantName = it; localError = null },
                    label = { Text("租客姓名 *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_tenant_name")
                )
                OutlinedTextField(
                    value = tenantPhone,
                    onValueChange = { tenantPhone = it; localError = null },
                    label = { Text("手机号 *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_tenant_phone")
                )
                OutlinedTextField(
                    value = tenantIdCard,
                    onValueChange = {
                        tenantIdCard = it.filter { ch -> ch.isDigit() || ch == 'x' || ch == 'X' }.take(18)
                        localError = null
                    },
                    label = { Text("身份证号（选填，18位）") },
                    placeholder = { Text("可随时补录或清空") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_tenant_idcard")
                )
                ErrorBanner(localError)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nameRes = InputValidator.validateRequiredName(tenantName, "租客姓名")
                    if (!nameRes.isValid) {
                        localError = nameRes.errorMessageOrNull
                        return@Button
                    }
                    val phoneRes = InputValidator.validatePhone(tenantPhone)
                    if (!phoneRes.isValid) {
                        localError = phoneRes.errorMessageOrNull
                        return@Button
                    }
                    val idRes = InputValidator.validateOptionalIdCard(tenantIdCard)
                    if (!idRes.isValid) {
                        localError = idRes.errorMessageOrNull
                        return@Button
                    }
                    onConfirm(tenantName, tenantPhone, tenantIdCard) { errMsg ->
                        localError = errMsg
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("btn_confirm_edit_tenant")
            ) {
                Text(if (isSubmitting) "保存中..." else "保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("取消") }
        }
    )
}

private data class EditableDeductionRow(
    val title: String,
    val amountText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSettlementSheet(
    roomNumber: String,
    lease: LeaseEntity,
    prevWaterHundredths: Long,
    prevElectricityHundredths: Long,
    today: LocalDate,
    preview: CheckoutSettlementPreview?,
    previewError: String?,
    isSubmitting: Boolean = false,
    onPreviewChanged: (
        checkoutDate: String,
        checkoutWaterText: String,
        checkoutElecText: String,
        isWaterReset: Boolean,
        isElecReset: Boolean,
        deductions: List<DeductionItem>,
        remarks: String
    ) -> Unit,
    onDismiss: () -> Unit,
    onConfirmCheckout: (
        checkoutDate: String,
        checkoutWaterHundredths: Long,
        checkoutElectricityHundredths: Long,
        isWaterReset: Boolean,
        isElecReset: Boolean,
        deductions: List<DeductionItem>,
        remarks: String,
        onError: (String) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var checkoutDate by remember(lease.id) { mutableStateOf(today.toString()) }
    var checkoutWaterText by remember(lease.id, prevWaterHundredths) {
        mutableStateOf(MoneyUtils.formatReading(prevWaterHundredths))
    }
    var checkoutElecText by remember(lease.id, prevElectricityHundredths) {
        mutableStateOf(MoneyUtils.formatReading(prevElectricityHundredths))
    }
    var isWaterReset by remember(lease.id) { mutableStateOf(false) }
    var isElecReset by remember(lease.id) { mutableStateOf(false) }
    var remarks by remember(lease.id) { mutableStateOf("") }
    val deductionRows = remember(lease.id) { mutableStateListOf<EditableDeductionRow>() }
    var localError by remember { mutableStateOf<String?>(null) }

    fun buildValidDeductionsOrNull(): List<DeductionItem>? {
        val list = mutableListOf<DeductionItem>()
        for (row in deductionRows) {
            if (row.title.isBlank() && row.amountText.isBlank()) continue
            val cents = MoneyUtils.parseYuanToCents(row.amountText.ifBlank { "0" }) ?: return null
            if (row.title.isBlank()) return null
            list += DeductionItem(title = row.title.trim(), amountCents = cents)
        }
        return list
    }

    LaunchedEffect(
        checkoutDate,
        checkoutWaterText,
        checkoutElecText,
        isWaterReset,
        isElecReset,
        remarks,
        deductionRows.toList()
    ) {
        val deductions = buildValidDeductionsOrNull() ?: emptyList()
        onPreviewChanged(
            checkoutDate,
            checkoutWaterText,
            checkoutElecText,
            isWaterReset,
            isElecReset,
            deductions,
            remarks
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "退房结算 · $roomNumber (${lease.tenantName})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            DateInputWithPicker(
                value = checkoutDate,
                onValueChange = { checkoutDate = it; localError = null },
                label = "退房日期",
                modifier = Modifier.testTag("input_checkout_date")
            )

            // Water Meter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "上期水表底数：${MoneyUtils.formatReading(prevWaterHundredths)} 吨",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isWaterReset, onCheckedChange = { isWaterReset = it })
                    Text("换表重置", style = MaterialTheme.typography.bodySmall)
                }
            }
            DecimalTextField(
                value = checkoutWaterText,
                onValueChange = { checkoutWaterText = it; localError = null },
                label = "退房水表读数",
                suffixText = "吨",
                modifier = Modifier.testTag("input_checkout_water")
            )

            // Electricity Meter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "上期电表底数：${MoneyUtils.formatReading(prevElectricityHundredths)} 度",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isElecReset, onCheckedChange = { isElecReset = it })
                    Text("换表重置", style = MaterialTheme.typography.bodySmall)
                }
            }
            DecimalTextField(
                value = checkoutElecText,
                onValueChange = { checkoutElecText = it; localError = null },
                label = "退房电表读数",
                suffixText = "度",
                modifier = Modifier.testTag("input_checkout_elec")
            )

            // Deductions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("其他扣费项", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = { deductionRows.add(EditableDeductionRow("", "0.00")) },
                    modifier = Modifier.testTag("btn_add_deduction")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("添加扣费")
                }
            }

            deductionRows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = row.title,
                        onValueChange = { deductionRows[index] = row.copy(title = it) },
                        label = { Text("项目名称") },
                        placeholder = { Text("如保洁费/损坏赔偿") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("input_deduction_title_$index")
                    )
                    MoneyTextField(
                        value = row.amountText,
                        onValueChange = { deductionRows[index] = row.copy(amountText = it) },
                        label = "金额",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_deduction_amount_$index")
                    )
                    IconButton(onClick = { deductionRows.removeAt(index) }) {
                        Icon(Icons.Default.Delete, contentDescription = "移除", tint = StatusDangerRed)
                    }
                }
            }

            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("退房结算备注（选填）") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Settlement Preview Card
            if (preview != null) {
                val isRefund = preview.depositRefundCents >= 0L
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isRefund) StatusSuccessBg.copy(alpha = 0.5f) else StatusDangerBg.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (isRefund) StatusSuccessGreen.copy(alpha = 0.4f) else StatusDangerRed.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_checkout_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("结算清单预览", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        KeyValueRow("原实收押金", MoneyUtils.formatYuan(preview.depositCents))
                        KeyValueRow("未结清账单合计", MoneyUtils.formatYuan(preview.unpaidBillsCents))
                        KeyValueRow(
                            "退房水费 (${MoneyUtils.formatReading(preview.waterUsageHundredths)}吨)",
                            MoneyUtils.formatYuan(preview.finalWaterFeeCents)
                        )
                        KeyValueRow(
                            "退房电费 (${MoneyUtils.formatReading(preview.electricityUsageHundredths)}度)",
                            MoneyUtils.formatYuan(preview.finalElectricityFeeCents)
                        )
                        KeyValueRow("扣费项合计", MoneyUtils.formatYuan(preview.totalDeductionsCents))
                        HorizontalDivider()
                        KeyValueRow("扣款总计", MoneyUtils.formatYuan(preview.totalSettlementChargesCents))
                        KeyValueRow(
                            label = if (isRefund) "应退租客押金" else "押金不足，租客需补缴",
                            value = MoneyUtils.formatYuan(kotlin.math.abs(preview.depositRefundCents)),
                            valueColor = if (isRefund) StatusSuccessGreen else StatusDangerRed,
                            boldValue = true
                        )
                    }
                }
            }

            ErrorBanner(localError ?: previewError)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("取消")
                }
                Button(
                    onClick = {
                        val water = MoneyUtils.parseReadingToHundredths(checkoutWaterText)
                        val elec = MoneyUtils.parseReadingToHundredths(checkoutElecText)
                        if (water == null || elec == null) {
                            localError = "请输入有效的退房水电表读数"
                            return@Button
                        }
                        val deductions = buildValidDeductionsOrNull()
                        if (deductions == null) {
                            localError = "请填写完整有效的扣费项目名称与金额"
                            return@Button
                        }
                        onConfirmCheckout(
                            checkoutDate,
                            water,
                            elec,
                            isWaterReset,
                            isElecReset,
                            deductions,
                            remarks
                        ) { errMsg ->
                            localError = errMsg
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("btn_confirm_checkout")
                ) {
                    Text(if (isSubmitting) "结算中..." else "确认退房结算")
                }
            }
        }
    }
}
