package com.aptledger.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aptledger.app.backup.BackupManager
import com.aptledger.app.backup.BackupSummary
import com.aptledger.app.domain.model.AppResult
import com.aptledger.app.domain.util.ClockProvider
import com.aptledger.app.domain.util.DateUtils
import com.aptledger.app.export.ExportCoordinator
import com.aptledger.app.share.ShareHelper
import com.aptledger.app.share.ShareLaunchOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PendingRestoreState(
    val rawJson: String,
    val summary: BackupSummary,
    val exportedTimeText: String
)

data class SettingsBackupUiState(
    val isBusy: Boolean = false,
    val lastResultMessage: String? = null,
    val snackbarMessage: String? = null,
    val lastErrorMessage: String? = null,
    val lastSavedFile: File? = null,
    val lastSavedMimeType: String? = null,
    val pendingRestore: PendingRestoreState? = null
)

class SettingsBackupViewModel(
    private val appContext: Context,
    private val exportCoordinator: ExportCoordinator,
    private val backupManager: BackupManager,
    private val shareHelper: ShareHelper,
    private val clockProvider: ClockProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsBackupUiState())
    val uiState: StateFlow<SettingsBackupUiState> = _uiState.asStateFlow()

    fun exportXlsxToSafUri(uri: Uri) {
        runBusyTask {
            val res = withContext(Dispatchers.IO) {
                try {
                    appContext.contentResolver.openOutputStream(uri)?.use { os ->
                        exportCoordinator.exportXlsxToStream(os)
                    } ?: AppResult.Error("无法打开目标文件输出流")
                } catch (e: Exception) {
                    AppResult.Error("导出Excel失败：${e.message ?: "无法写入目标路径"}")
                }
            }
            when (res) {
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        lastErrorMessage = res.message,
                        lastResultMessage = null,
                        snackbarMessage = null
                    )
                }
                is AppResult.Success -> _uiState.update {
                    val msg = "Excel (.xlsx) 账务报表导出成功"
                    it.copy(
                        lastResultMessage = msg,
                        snackbarMessage = msg,
                        lastErrorMessage = null
                    )
                }
            }
        }
    }

    fun exportXlsxLocalAndShare() {
        runBusyTask {
            when (val res = exportCoordinator.exportXlsxToFile()) {
                is AppResult.Error -> _uiState.update {
                    it.copy(lastErrorMessage = res.message, lastResultMessage = null, snackbarMessage = null)
                }
                is AppResult.Success -> {
                    val msg = "Excel 已保存至本地：${res.data.name}"
                    _uiState.update {
                        it.copy(
                            lastSavedFile = res.data,
                            lastSavedMimeType = ExportCoordinator.MIME_XLSX,
                            lastResultMessage = msg,
                            snackbarMessage = msg,
                            lastErrorMessage = null
                        )
                    }
                    shareFileInternal(res.data, ExportCoordinator.MIME_XLSX, "分享 Excel 报表")
                }
            }
        }
    }

    fun exportCsvToSafUri(uri: Uri) {
        runBusyTask {
            val res = withContext(Dispatchers.IO) {
                try {
                    appContext.contentResolver.openOutputStream(uri)?.use { os ->
                        exportCoordinator.exportCsvToStream(os)
                    } ?: AppResult.Error("无法打开目标文件输出流")
                } catch (e: Exception) {
                    AppResult.Error("导出CSV失败：${e.message ?: "无法写入目标路径"}")
                }
            }
            when (res) {
                is AppResult.Error -> _uiState.update {
                    it.copy(lastErrorMessage = res.message, lastResultMessage = null, snackbarMessage = null)
                }
                is AppResult.Success -> _uiState.update {
                    val msg = "CSV (.csv) 账务明细导出成功"
                    it.copy(
                        lastResultMessage = msg,
                        snackbarMessage = msg,
                        lastErrorMessage = null
                    )
                }
            }
        }
    }

    fun exportCsvLocalAndShare() {
        runBusyTask {
            when (val res = exportCoordinator.exportCsvToFile()) {
                is AppResult.Error -> _uiState.update {
                    it.copy(lastErrorMessage = res.message, lastResultMessage = null, snackbarMessage = null)
                }
                is AppResult.Success -> {
                    val msg = "CSV 已保存至本地：${res.data.name}"
                    _uiState.update {
                        it.copy(
                            lastSavedFile = res.data,
                            lastSavedMimeType = ExportCoordinator.MIME_CSV,
                            lastResultMessage = msg,
                            snackbarMessage = msg,
                            lastErrorMessage = null
                        )
                    }
                    shareFileInternal(res.data, ExportCoordinator.MIME_CSV, "分享 CSV 明细")
                }
            }
        }
    }

    fun exportBackupToSafUri(uri: Uri) {
        runBusyTask {
            val res = withContext(Dispatchers.IO) {
                try {
                    appContext.contentResolver.openOutputStream(uri)?.use { os ->
                        backupManager.writeBackupToStream(os)
                    } ?: AppResult.Error("无法打开备份文件输出流")
                } catch (e: Exception) {
                    AppResult.Error("写入备份文件失败：${e.message ?: "无法写入目标路径"}")
                }
            }
            when (res) {
                is AppResult.Error -> _uiState.update {
                    it.copy(lastErrorMessage = res.message, lastResultMessage = null, snackbarMessage = null)
                }
                is AppResult.Success -> _uiState.update {
                    val msg = "本地加密校验备份 (.json) 导出成功"
                    it.copy(
                        lastResultMessage = msg,
                        snackbarMessage = msg,
                        lastErrorMessage = null
                    )
                }
            }
        }
    }

    fun exportBackupLocalAndShare() {
        runBusyTask {
            when (val res = backupManager.exportBackupToFile()) {
                is AppResult.Error -> _uiState.update {
                    it.copy(lastErrorMessage = res.message, lastResultMessage = null, snackbarMessage = null)
                }
                is AppResult.Success -> {
                    val msg = "备份已保存至本地：${res.data.name}"
                    _uiState.update {
                        it.copy(
                            lastSavedFile = res.data,
                            lastSavedMimeType = BackupManager.MIME_JSON,
                            lastResultMessage = msg,
                            snackbarMessage = msg,
                            lastErrorMessage = null
                        )
                    }
                    shareFileInternal(res.data, BackupManager.MIME_JSON, "分享本地备份文件")
                }
            }
        }
    }

    fun inspectBackupFromUri(uri: Uri) {
        runBusyTask {
            val readResult = withContext(Dispatchers.IO) {
                try {
                    val rawJson = appContext.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: return@withContext AppResult.Error("无法读取所选备份文件")
                    when (val inspect = backupManager.inspectBackup(rawJson)) {
                        is AppResult.Error -> AppResult.Error(inspect.message)
                        is AppResult.Success -> AppResult.Success(rawJson to inspect.data)
                    }
                } catch (e: Exception) {
                    AppResult.Error("读取备份文件失败：${e.message ?: "IO异常"}")
                }
            }

            when (readResult) {
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        pendingRestore = null,
                        lastErrorMessage = readResult.message,
                        lastResultMessage = null,
                        snackbarMessage = null
                    )
                }
                is AppResult.Success -> {
                    val (rawJson, summary) = readResult.data
                    val timeText = DateUtils.formatDateTimeDisplay(summary.exportedAt, clockProvider.zoneId())
                    _uiState.update {
                        it.copy(
                            pendingRestore = PendingRestoreState(
                                rawJson = rawJson,
                                summary = summary,
                                exportedTimeText = timeText
                            ),
                            lastErrorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun dismissPendingRestore() {
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun confirmRestore() {
        val pending = _uiState.value.pendingRestore ?: return
        runBusyTask {
            when (val res = backupManager.restoreFromJson(pending.rawJson)) {
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        pendingRestore = null,
                        lastErrorMessage = res.message,
                        lastResultMessage = null,
                        snackbarMessage = null
                    )
                }
                is AppResult.Success -> {
                    val s = res.data
                    val msg = "备份恢复成功：楼栋${s.buildingCount}、房间${s.roomCount}、租约${s.leaseCount}、账单${s.billCount}、收款${s.paymentRecordCount}、支出${s.expenseRecordCount}"
                    _uiState.update {
                        it.copy(
                            pendingRestore = null,
                            lastErrorMessage = null,
                            lastResultMessage = msg,
                            snackbarMessage = msg
                        )
                    }
                }
            }
        }
    }

    fun shareLastSavedFile() {
        val file = _uiState.value.lastSavedFile ?: return
        val mime = _uiState.value.lastSavedMimeType ?: "*/*"
        shareFileInternal(file, mime, "分享导出文件")
    }

    private fun shareFileInternal(
        file: File,
        mimeType: String,
        title: String
    ) {
        val res = shareHelper.shareFile(
            launcherContext = appContext,
            file = file,
            mimeType = mimeType,
            preferWeChat = false,
            chooserTitle = title
        )
        if (res.outcome == ShareLaunchOutcome.FAILED) {
            _uiState.update { it.copy(lastErrorMessage = res.message ?: "打开系统分享失败") }
        }
    }

    fun consumeSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearNotices() {
        _uiState.update {
            it.copy(lastResultMessage = null, snackbarMessage = null, lastErrorMessage = null)
        }
    }

    private inline fun runBusyTask(crossinline block: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                block()
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    companion object {
        fun factory(
            appContext: Context,
            exportCoordinator: ExportCoordinator,
            backupManager: BackupManager,
            shareHelper: ShareHelper,
            clockProvider: ClockProvider
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsBackupViewModel(
                    appContext = appContext,
                    exportCoordinator = exportCoordinator,
                    backupManager = backupManager,
                    shareHelper = shareHelper,
                    clockProvider = clockProvider
                ) as T
            }
        }
    }
}
