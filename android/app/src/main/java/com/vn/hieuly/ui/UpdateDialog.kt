package com.vn.hieuly.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.core.update.AppUpdateInfo
import com.vn.hieuly.core.update.AppUpdater
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AppUpdateDialog(
    update: AppUpdateInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = {
            Text(
                text = "Có bản cập nhật mới: v${update.version}",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = update.releaseNotes.ifBlank { "Cải thiện hiệu năng, sửa lỗi và bổ sung tính năng mới." },
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = "Cài đè trực tiếp lên bản cũ — giữ nguyên 100% dữ liệu & không cần đăng nhập lại.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.accent
                )
                if (downloading) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.accent
                    )
                    Text(
                        text = "Đang tải APK: ${(progress * 100).toInt()}%",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                if (statusText != null) {
                    Text(
                        text = statusText!!,
                        fontSize = 12.sp,
                        color = palette.accent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !downloading,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                onClick = {
                    val existing = downloadedApk
                    if (existing != null && existing.exists()) {
                        val started = AppUpdater.installApk(context, existing)
                        if (!started) {
                            statusText = "Hãy bật \"Cho phép từ nguồn này\", sau đó quay lại bấm Cài đặt ngay."
                        }
                        return@Button
                    }
                    scope.launch {
                        downloading = true
                        progress = 0f
                        statusText = null
                        AppUpdater.downloadApk(
                            context = context,
                            okHttp = container.api.okHttp,
                            downloadUrl = update.downloadUrl,
                            fileName = update.assetName.ifBlank { "HIEULY-v${update.version}-release.apk" },
                            onProgress = { progress = it }
                        ).onSuccess { apkFile ->
                            downloadedApk = apkFile
                            val started = AppUpdater.installApk(context, apkFile)
                            statusText = if (started) {
                                "Đã mở trình cài đặt — chọn \"Cập nhật\" để cài đè."
                            } else {
                                "Hãy bật \"Cho phép từ nguồn này\", sau đó quay lại bấm Cài đặt ngay."
                            }
                        }.onFailure { err ->
                            statusText = "Không tải trực tiếp được (${err.message}). Bạn có thể bấm Mở GitHub bên dưới."
                        }
                        downloading = false
                    }
                }
            ) {
                Text(
                    text = when {
                        downloading -> "Đang tải..."
                        downloadedApk != null -> "Cài đặt ngay"
                        else -> "Cập nhật ngay"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!downloading) {
                if (statusText != null && update.htmlUrl.isNotBlank()) {
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(update.htmlUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }) {
                        Text("Mở GitHub")
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Để sau")
                    }
                }
            }
        }
    )
}
