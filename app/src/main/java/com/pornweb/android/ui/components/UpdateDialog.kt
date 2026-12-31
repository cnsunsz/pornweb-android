package com.pornweb.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pornweb.android.BuildConfig
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.AppUpdateInfo
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.LiquidGlassDialog
import com.pornweb.android.ui.theme.LiquidGlassSecondaryButton
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwSuccess
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun AppUpdateDialog(
    info: AppUpdateInfo,
    onDismiss: () -> Unit,
    allowIgnore: Boolean = true
) {
    val context = LocalContext.current
    val app = context.applicationContext as PornWebApp
    val updater = app.container.appUpdater
    val scope = rememberCoroutineScope()

    var downloadedFile by remember(info.version) {
        mutableStateOf<File?>(updater.existingDownloadedApk(info))
    }
    var downloading by remember { mutableStateOf(false) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(info.apkSizeBytes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose { downloadJob?.cancel() }
    }

    fun startDownload() {
        if (downloading) return
        errorMsg = null
        downloading = true
        downloadedBytes = 0L
        totalBytes = info.apkSizeBytes
        downloadJob = scope.launch {
            val res = updater.downloadApk(info) { dl, tot ->
                downloadedBytes = dl
                if (tot > 0L) totalBytes = tot
            }
            downloading = false
            res.onSuccess { file ->
                downloadedFile = file
                updater.installApk(context, file)
            }.onFailure { err ->
                errorMsg = err.localizedMessage ?: "下载失败，请尝试浏览器下载"
            }
        }
    }

    val progressFraction = if (totalBytes > 0L) {
        (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    LiquidGlassDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = "发现新版本",
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassBadge(
                    text = "v${BuildConfig.VERSION_NAME} → v${info.version}",
                    accent = PwAccentGlow,
                    leadingIcon = Icons.Rounded.SystemUpdate
                )
                if (info.apkSizeBytes > 0L) {
                    LiquidGlassBadge(text = formatApkSize(info.apkSizeBytes))
                }
            }

            Spacer(Modifier.height(12.dp))

            // Release notes frosted inner box
            val boxShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .clip(boxShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), boxShape)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = info.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = PwOnBg.copy(alpha = 0.88f),
                    lineHeight = 19.sp
                )
            }

            if (downloading) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalBytes > 0L) {
                            "下载中 ${formatApkSize(downloadedBytes)} / ${formatApkSize(totalBytes)}"
                        } else {
                            "下载中 ${formatApkSize(downloadedBytes)}…"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PwAccentGlow,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (totalBytes > 0L) {
                        Text(
                            text = "${(progressFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = PwOnBg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction.coerceAtLeast(0.03f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(PwAccent, PwAccentGlow)
                                )
                            )
                    )
                }
            } else if (downloadedFile != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "安装包已就绪，点击下方按钮立即覆盖安装（保留登录状态）",
                    style = MaterialTheme.typography.bodySmall,
                    color = PwSuccess
                )
            }

            if (errorMsg != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = PwDanger
                )
            }

            Spacer(Modifier.height(14.dp))

            // Primary action: Download or Install
            val readyFile = downloadedFile
            if (readyFile != null && !downloading) {
                LiquidGlassButton(
                    onClick = { updater.installApk(context, readyFile) },
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "立即安装 v${info.version}",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else if (!info.apkUrl.isNullOrBlank()) {
                LiquidGlassButton(
                    onClick = { startDownload() },
                    enabled = !downloading,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (downloading) "正在下载…" else "立即下载更新",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LiquidGlassSecondaryButton(
                onClick = {
                    updater.openInBrowser(context, info.apkUrl ?: info.htmlUrl)
                },
                height = 42.dp,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInBrowser,
                    contentDescription = null,
                    tint = PwOnBg,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("浏览器打开下载", color = PwOnBg, style = MaterialTheme.typography.labelLarge)
            }
        },
        actions = {
            if (downloading) {
                TextButton(
                    onClick = {
                        downloadJob?.cancel()
                        downloading = false
                    }
                ) {
                    Text("取消下载", color = PwDanger)
                }
            } else {
                if (allowIgnore) {
                    TextButton(
                        onClick = {
                            updater.ignoreVersion(info.version)
                            onDismiss()
                        }
                    ) {
                        Text("忽略此版本", color = PwMuted)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("稍后再说", color = PwOnBg)
                }
            }
        }
    )
}

private fun formatApkSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return "%.1f MB".format(mb)
}
