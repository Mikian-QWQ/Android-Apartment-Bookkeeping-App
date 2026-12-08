package com.aptledger.app.share

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

enum class ShareLaunchOutcome {
    LAUNCHED_WECHAT,
    LAUNCHED_CHOOSER,
    FAILED
}

data class ShareLaunchResult(
    val outcome: ShareLaunchOutcome,
    val message: String? = null
)

class ShareHelper(
    private val context: Context
) {

    fun copyToClipboard(label: String = "账单信息", text: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getShareUri(file: File): Uri {
        val authority = "${context.packageName}$FILE_PROVIDER_SUFFIX"
        return FileProvider.getUriForFile(context, authority, file)
    }

    fun isWeChatInstalled(): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    WECHAT_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(WECHAT_PACKAGE, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun buildTextShareIntent(text: String, targetWeChat: Boolean = true): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (targetWeChat && isWeChatInstalled()) {
                setPackage(WECHAT_PACKAGE)
            }
        }
    }

    fun buildFileShareIntent(
        file: File,
        mimeType: String,
        targetWeChat: Boolean = true
    ): Intent {
        val uri = getShareUri(file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetWeChat && isWeChatInstalled()) {
                setPackage(WECHAT_PACKAGE)
            }
        }
    }

    fun shareText(
        launcherContext: Context = context,
        text: String,
        preferWeChat: Boolean = true,
        chooserTitle: String = "分享账单文本",
        copyToClipboardFirst: Boolean = true
    ): ShareLaunchResult {
        if (copyToClipboardFirst) {
            copyToClipboard(text = text)
        }
        val weChatAvailable = preferWeChat && isWeChatInstalled()
        val sendIntent = buildTextShareIntent(text = text, targetWeChat = weChatAvailable)
        return launchShareIntent(
            launcherContext = launcherContext,
            sendIntent = sendIntent,
            preferWeChat = preferWeChat,
            weChatAvailable = weChatAvailable,
            chooserTitle = chooserTitle
        )
    }

    fun shareFile(
        launcherContext: Context = context,
        file: File,
        mimeType: String,
        preferWeChat: Boolean = true,
        chooserTitle: String = "分享文件"
    ): ShareLaunchResult {
        val weChatAvailable = preferWeChat && isWeChatInstalled()
        val sendIntent = try {
            buildFileShareIntent(
                file = file,
                mimeType = mimeType,
                targetWeChat = weChatAvailable
            )
        } catch (e: Exception) {
            return ShareLaunchResult(
                outcome = ShareLaunchOutcome.FAILED,
                message = "生成分享链接失败：${e.message ?: "路径未配置"}"
            )
        }

        return launchShareIntent(
            launcherContext = launcherContext,
            sendIntent = sendIntent,
            preferWeChat = preferWeChat,
            weChatAvailable = weChatAvailable,
            chooserTitle = chooserTitle
        )
    }

    private fun launchShareIntent(
        launcherContext: Context,
        sendIntent: Intent,
        preferWeChat: Boolean,
        weChatAvailable: Boolean,
        chooserTitle: String
    ): ShareLaunchResult {
        return try {
            if (weChatAvailable) {
                if (launcherContext !is Activity) {
                    sendIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                launcherContext.startActivity(sendIntent)
                ShareLaunchResult(ShareLaunchOutcome.LAUNCHED_WECHAT)
            } else {
                if (preferWeChat) {
                    Toast.makeText(
                        launcherContext,
                        "未检测到微信，已打开系统分享",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                    if (launcherContext !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                launcherContext.startActivity(chooser)
                ShareLaunchResult(
                    outcome = ShareLaunchOutcome.LAUNCHED_CHOOSER,
                    message = if (preferWeChat) "未检测到微信，已打开系统分享" else null
                )
            }
        } catch (e: Exception) {
            ShareLaunchResult(
                outcome = ShareLaunchOutcome.FAILED,
                message = "拉起分享失败：${e.message ?: "未找到可用应用"}"
            )
        }
    }

    companion object {
        const val WECHAT_PACKAGE = "com.tencent.mm"
        const val FILE_PROVIDER_SUFFIX = ".fileprovider"
        const val MIME_PNG = "image/png"
    }
}
