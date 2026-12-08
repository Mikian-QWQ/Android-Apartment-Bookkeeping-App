package com.aptledger.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aptledger.app.domain.model.BillStatus
import com.aptledger.app.domain.model.RoomStatus
import com.aptledger.app.domain.model.RoomStatusInfo
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.PrimaryContainerBlue
import com.aptledger.app.ui.theme.StatusDangerBg
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusNeutralBg
import com.aptledger.app.ui.theme.StatusNeutralGray
import com.aptledger.app.ui.theme.StatusOrange
import com.aptledger.app.ui.theme.StatusOrangeBg
import com.aptledger.app.ui.theme.StatusSuccessBg
import com.aptledger.app.ui.theme.StatusSuccessGreen
import com.aptledger.app.ui.theme.StatusWarningAmber
import com.aptledger.app.ui.theme.StatusWarningBg
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun RoomPrimaryStatusBadge(
    status: RoomStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        RoomStatus.VACANT -> StatusNeutralBg to StatusNeutralGray
        RoomStatus.RENTED -> StatusSuccessBg to StatusSuccessGreen
        RoomStatus.PENDING_RENT -> StatusWarningBg to StatusWarningAmber
        RoomStatus.EXPIRING_SOON -> StatusOrangeBg to StatusOrange
    }
    StatusBadge(
        text = status.displayName,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@Composable
fun BillStatusBadge(
    status: BillStatus,
    isOverdue: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (label, bg, fg) = when {
        isOverdue && status != BillStatus.PAID -> Triple("逾期${status.displayName}", StatusDangerBg, StatusDangerRed)
        status == BillStatus.PAID -> Triple(status.displayName, StatusSuccessBg, StatusSuccessGreen)
        status == BillStatus.PARTIAL -> Triple(status.displayName, StatusWarningBg, StatusWarningAmber)
        else -> Triple(status.displayName, PrimaryContainerBlue, PrimaryBlue)
    }
    StatusBadge(
        text = label,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomStatusBadges(
    info: RoomStatusInfo,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RoomPrimaryStatusBadge(status = info.primaryStatus)
        if (info.isOverdue) {
            StatusBadge(
                text = if (info.overdueDays > 0) "逾期${info.overdueDays}天" else "逾期",
                containerColor = StatusDangerBg,
                contentColor = StatusDangerRed
            )
        }
        if (info.isDueSoon) {
            StatusBadge(
                text = "临近交租",
                containerColor = StatusWarningBg,
                contentColor = StatusWarningAmber
            )
        }
        if (info.isExpiringSoon && info.primaryStatus != RoomStatus.EXPIRING_SOON) {
            StatusBadge(
                text = "即将到期",
                containerColor = StatusOrangeBg,
                contentColor = StatusOrange
            )
        }
        if (info.hasUnbilledRentDueSoon) {
            StatusBadge(
                text = "待出账",
                containerColor = PrimaryContainerBlue,
                contentColor = PrimaryBlue
            )
        }
    }
}

@Composable
fun MonthSelectorBar(
    month: YearMonth,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetCurrentMonth: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "month_selector"
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier.testTag("${testTagPrefix}_prev")
            ) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "上个月")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${month.year}年${month.monthValue.toString().padStart(2, '0')}月",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("${testTagPrefix}_label")
                )
                if (onResetCurrentMonth != null) {
                    TextButton(
                        onClick = onResetCurrentMonth,
                        modifier = Modifier.testTag("${testTagPrefix}_today")
                    ) {
                        Text("本月", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.testTag("${testTagPrefix}_next")
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = "下个月")
            }
        }
    }
}

@Composable
fun YearSelectorBar(
    year: Int,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "year_selector"
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevYear,
                modifier = Modifier.testTag("${testTagPrefix}_prev")
            ) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "上一年")
            }
            Text(
                text = "${year}年度",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("${testTagPrefix}_label")
            )
            IconButton(
                onClick = onNextYear,
                modifier = Modifier.testTag("${testTagPrefix}_next")
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = "下一年")
            }
        }
    }
}

@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = {
                Column(
                    modifier = Modifier.padding(14.dp),
                    content = content
                )
            }
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = {
                Column(
                    modifier = Modifier.padding(14.dp),
                    content = content
                )
            }
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    boldValue: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = if (boldValue) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确认",
    dismissText: String = "取消",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.textButtonColors(contentColor = StatusDangerRed)
                } else {
                    ButtonDefaults.textButtonColors()
                }
            ) {
                Text(confirmText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateInputWithPicker(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("YYYY-MM-DD") },
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { msg -> { Text(msg) } },
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(Icons.Default.CalendarMonth, contentDescription = "选择日期")
            }
        },
        modifier = modifier.fillMaxWidth()
    )

    if (showPicker) {
        val initialMillis = remember(value) {
            val parsed = DateUtils.parseLocalDateOrNull(value) ?: LocalDate.now()
            parsed.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onValueChange(date.toString())
                    }
                    showPicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun MoneyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    prefixSymbol: String = "¥",
    suffixText: String? = "元",
    allowNegative: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = sanitizeDecimalInput(raw, allowNegative = allowNegative)
            onValueChange(filtered)
        },
        label = { Text(label) },
        prefix = if (prefixSymbol.isNotEmpty()) {
            { Text(prefixSymbol) }
        } else null,
        suffix = suffixText?.let { s -> { Text(s) } },
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DecimalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffixText: String? = null,
    isError: Boolean = false,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(sanitizeDecimalInput(raw, allowNegative = false))
        },
        label = { Text(label) },
        suffix = suffixText?.let { s -> { Text(s) } },
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

fun sanitizeDecimalInput(raw: String, allowNegative: Boolean = false): String {
    val sb = StringBuilder()
    var hasDot = false
    var decimals = 0
    raw.forEachIndexed { index, ch ->
        when {
            ch.isDigit() -> {
                if (hasDot) {
                    if (decimals < 2) {
                        sb.append(ch)
                        decimals++
                    }
                } else {
                    sb.append(ch)
                }
            }
            ch == '.' && !hasDot -> {
                if (sb.isEmpty() || (sb.length == 1 && sb[0] == '-')) {
                    sb.append('0')
                }
                sb.append('.')
                hasDot = true
            }
            allowNegative && ch == '-' && index == 0 && sb.isEmpty() -> {
                sb.append('-')
            }
        }
    }
    return sb.toString()
}

@Composable
fun ErrorBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    if (!message.isNullOrBlank()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = StatusDangerBg,
            contentColor = StatusDangerRed,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun ColorDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(8.dp)
            .background(color, shape = RoundedCornerShape(4.dp))
    )
}
