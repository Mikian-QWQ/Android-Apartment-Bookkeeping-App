package com.aptledger.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aptledger.app.BuildConfig
import com.aptledger.app.backup.BackupManager
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.ui.components.ErrorBanner
import com.aptledger.app.ui.components.InfoCard
import com.aptledger.app.ui.components.KeyValueRow
import com.aptledger.app.ui.components.SectionHeader
import com.aptledger.app.ui.theme.PrimaryBlue
import com.aptledger.app.ui.theme.StatusDangerRed
import com.aptledger.app.ui.theme.StatusSuccessBg
import com.aptledger.app.ui.theme.StatusSuccessGreen

@Composable
fun SettingsBackupScreen(
    viewModel: SettingsBackupViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val createXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportCoordinator.MIME_XLSX)
    ) { uri ->
        uri?.let { viewModel.exportXlsxToSafUri(it) }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportCoordinator.MIME_CSV)
    ) { uri ->
        uri?.let { viewModel.exportCsvToSafUri(it) }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupManager.MIME_JSON)
    ) { uri ->
        uri?.let { viewModel.exportBackupToSafUri(it) }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.inspectBackupFromUri(it) }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            onShowMessage(msg)
            viewModel.consumeSnackbarMessage()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_settings_backup"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.isBusy) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (!state.lastErrorMessage.isNullOrBlank()) {
            item {
                ErrorBanner(state.lastErrorMessage)
            }
        }

        if (!state.lastResultMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = StatusSuccessBg,
                    contentColor = StatusSuccessGreen,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.lastResultMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        if (state.lastSavedFile != null) {
                            TextButton(
                                onClick = viewModel::shareLastSavedFile,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("再次分享该文件")
                            }
                        }
                    }
                }
            }
        }

        // Export Card
        item {
            InfoCard {
                SectionHeader(
                    title = "账务数据导出",
                    subtitle = "导出全部账单明细、收款记录、支出明细、租约台账、房源配置与月度汇总"
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Excel 多工作表 (.xlsx)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { createXlsxLauncher.launch("公寓记账报表_${System.currentTimeMillis()}.xlsx") },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_export_xlsx_saf")
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("导出 Excel (.xlsx)")
                    }
                    OutlinedButton(
                        onClick = viewModel::exportXlsxLocalAndShare,
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("btn_export_xlsx_local")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("本地分享")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("通用表格 (.csv，UTF-8 BOM)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { createCsvLauncher.launch("公寓记账明细_${System.currentTimeMillis()}.csv") },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_export_csv_saf")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("导出 CSV (.csv)")
                    }
                    OutlinedButton(
                        onClick = viewModel::exportCsvLocalAndShare,
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("btn_export_csv_local")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("本地分享")
                    }
                }
            }
        }

        // Local Backup & Restore Card
        item {
            InfoCard {
                SectionHeader(
                    title = "本地备份与恢复",
                    subtitle = "备份文件内置 SHA-256 完整性摘要校验，防止文件损坏或篡改"
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { createBackupLauncher.launch("公寓记账备份_${System.currentTimeMillis()}.json") },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_backup_json_saf")
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("生成本地备份 (.json)")
                    }
                    OutlinedButton(
                        onClick = viewModel::exportBackupLocalAndShare,
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("btn_backup_json_local")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("本地保存")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { openBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_restore_backup")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("从本地备份恢复")
                }
            }
        }

        // Privacy & Security Status Card
        item {
            InfoCard(modifier = Modifier.testTag("card_privacy_security")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = StatusSuccessGreen)
                    Text(
                        text = "离线隐私与数据安全状态",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                KeyValueRow("运行模式", "纯离线本地运行（零联网权限）", valueColor = StatusSuccessGreen, boldValue = true)
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow("数据库引擎", "本地 SQLite (Room 事务一致性)")
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow("系统自动云备份", "已禁用 (allowBackup = false)")
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow("备份校验算法", "SHA-256 恒定时间摘要校验")
                Spacer(modifier = Modifier.height(4.dp))
                KeyValueRow("应用版本", "v${BuildConfig.VERSION_NAME}")
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Restore Confirmation Dialog
    val pending = state.pendingRestore
    if (pending != null) {
        val s = pending.summary
        AlertDialog(
            onDismissRequest = viewModel::dismissPendingRestore,
            title = { Text("确认从备份恢复数据", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = StatusSuccessBg,
                        contentColor = StatusSuccessGreen,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SHA-256 完整性校验已通过",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    KeyValueRow("备份时间", pending.exportedTimeText)
                    KeyValueRow("楼栋 / 房间数", "${s.buildingCount} 栋 / ${s.roomCount} 间")
                    KeyValueRow("租约 / 抄表数", "${s.leaseCount} 份 / ${s.meterReadingCount} 条")
                    KeyValueRow("账单 / 收款数", "${s.billCount} 笔 / ${s.paymentRecordCount} 笔")
                    KeyValueRow("支出记录数", "${s.expenseRecordCount} 笔")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "注意：恢复操作将在原子事务中覆盖当前应用内全部现有数据，建议先备份当前数据。",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDangerRed
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmRestore,
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.testTag("btn_confirm_restore")
                ) {
                    Text("确认覆盖恢复")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissPendingRestore,
                    enabled = !state.isBusy
                ) {
                    Text("取消")
                }
            }
        )
    }
}
