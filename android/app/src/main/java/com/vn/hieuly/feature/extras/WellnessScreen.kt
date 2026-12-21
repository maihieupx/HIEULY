package com.vn.hieuly.feature.extras

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.model.WellnessStats
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun fmtMinutes(mins: Int): String {
    if (mins <= 0) return "0p"
    val h = mins / 60
    val m = mins % 60
    return if (h > 0) "${h}g ${m}p" else "${m}p"
}

@Composable
fun WellnessScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var mine by remember { mutableStateOf(WellnessStats()) }
    var partner by remember { mutableStateOf(WellnessStats()) }
    var syncing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var showSleepStepsDialog by remember { mutableStateOf(false) }

    val hasUsage = WellnessSyncHelper.hasUsageAccess(context)
    val hasActivity = WellnessSyncHelper.hasActivityPermission(context)
    val healthLabel = remember { WellnessSyncHelper.detectHealthAppLabel(context) }

    val activityPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        status = if (granted) "Đã cấp quyền cảm biến bước chân!" else "Bạn chưa cấp quyền đếm bước."
    }

    fun loadRemote() {
        scope.launch {
            container.api.getWellness().onSuccess { resp ->
                mine = resp.mine
                partner = resp.partner
            }
        }
    }

    fun syncNow(overrideSteps: Int? = null, overrideSleepMins: Int? = null) {
        scope.launch {
            syncing = true
            val snap = WellnessSyncHelper.collectTodaySnapshot(context)
            val stepsToSend = overrideSteps ?: if (snap.steps > 0) snap.steps else mine.steps
            val sleepToSend = overrideSleepMins ?: mine.sleepMinutes
            container.api.syncWellness(
                screenTimeMinutes = snap.screenTimeMinutes,
                topApps = snap.topApps,
                steps = stepsToSend,
                sleepMinutes = sleepToSend,
                healthSource = snap.healthSource
            ).onSuccess { resp ->
                mine = resp.mine
                status = "Đã đồng bộ (${timeFmt.format(Date())})!"
            }.onFailure {
                status = it.message
            }
            syncing = false
        }
    }

    LaunchedEffect(Unit) {
        loadRemote()
        if (hasUsage || hasActivity) syncNow()
    }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "wellness_updated") loadRemote()
        }
    }

    val partnerName = couple.partnerCoupleNickname(user.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(title = "Sức khỏe & Thời gian dùng", onBack = onBack)

        // Permissions & Sync Control Card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quyền đồng bộ & Ứng dụng sức khỏe", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                Text(
                    text = "Phát hiện nguồn: $healthLabel • Usage Access: ${if (hasUsage) "Đã bật ✓" else "Chưa bật"} • Bước chân: ${if (hasActivity) "Đã bật ✓" else "Chưa bật"}",
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        onClick = { WellnessSyncHelper.openUsageAccessSettings(context) }
                    ) { Text("📱 Quyền TG dùng", fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasActivity) {
                                activityPermLauncher.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
                            } else {
                                WellnessSyncHelper.openHealthSettings(context)
                            }
                        }
                    ) { Text("❤️ $healthLabel", fontSize = 11.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        enabled = !syncing,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        onClick = { syncNow() }
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (syncing) "Đang đồng bộ..." else "Đồng bộ ngay", maxLines = 1, softWrap = false, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { showSleepStepsDialog = true }
                    ) { Text("😴 Nhập ngủ/bước", maxLines = 1, softWrap = false, fontSize = 12.sp) }
                }
                if (status != null) {
                    Text(status!!, fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Side-by-side Comparison Cards (Mine vs Partner)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WellnessSummaryCard(Modifier.weight(1f), "Bạn", mine, Color(0xFF8B5CF6))
            WellnessSummaryCard(Modifier.weight(1f), partnerName, partner, Color(0xFFEC4899))
        }

        // Top Apps Used Today
        WellnessAppsCard("Ứng dụng bạn dùng nhiều hôm nay", mine)
        WellnessAppsCard("Ứng dụng $partnerName dùng nhiều", partner)
    }

    if (showSleepStepsDialog) {
        var stepsDraft by remember { mutableStateOf(if (mine.steps > 0) mine.steps.toString() else "") }
        var sleepHrsDraft by remember { mutableStateOf(if (mine.sleepMinutes > 0) String.format(Locale.US, "%.1f", mine.sleepMinutes / 60f) else "") }
        AlertDialog(
            onDismissRequest = { showSleepStepsDialog = false },
            title = { Text("Cập nhật bước chân & giấc ngủ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Nếu $healthLabel chưa bật chia sẻ qua Health Connect, bạn có thể nhập nhanh số liệu từ ứng dụng Sức khỏe của máy.",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = stepsDraft,
                        onValueChange = { stepsDraft = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Số bước hôm nay") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sleepHrsDraft,
                        onValueChange = { sleepHrsDraft = it },
                        label = { Text("Số giờ ngủ (ví dụ: 7.5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = stepsDraft.toIntOrNull()
                    val sleepMins = sleepHrsDraft.replace(',', '.').toFloatOrNull()?.let { (it * 60f).toInt().coerceIn(0, 1200) }
                    showSleepStepsDialog = false
                    syncNow(overrideSteps = s, overrideSleepMins = sleepMins)
                }) { Text("Lưu & gửi") }
            },
            dismissButton = { TextButton(onClick = { showSleepStepsDialog = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun WellnessSummaryCard(
    modifier: Modifier,
    title: String,
    stats: WellnessStats,
    accent: Color,
) {
    val palette = LocalHlyPalette.current
    LiquidGlassCard(modifier = modifier, cornerRadius = 22.dp) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = accent, modifier = Modifier.size(16.dp))
                Text(fmtMinutes(stats.screenTimeMinutes), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
            LinearProgressIndicator(
                progress = { (stats.screenTimeMinutes / 480f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.DirectionsWalk, null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                Text("${stats.steps} bước", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, softWrap = false)
            }
            LinearProgressIndicator(
                progress = { (stats.steps / 8000f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                color = Color(0xFF10B981),
                trackColor = Color(0xFF10B981).copy(alpha = 0.16f),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.NightlightRound, null, tint = Color(0xFF6366F1), modifier = Modifier.size(16.dp))
                Text(fmtMinutes(stats.sleepMinutes), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            }
            LinearProgressIndicator(
                progress = { (stats.sleepMinutes / 480f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                color = Color(0xFF6366F1),
                trackColor = Color(0xFF6366F1).copy(alpha = 0.16f),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            if (stats.healthSource.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Favorite, null, tint = Color(0xFFEC4899), modifier = Modifier.size(12.dp))
                    Text(stats.healthSource, fontSize = 10.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun WellnessAppsCard(title: String, stats: WellnessStats) {
    val palette = LocalHlyPalette.current
    val maxMins = (stats.topApps.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1)
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        cornerRadius = 22.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
            if (stats.topApps.isEmpty()) {
                Text("Chưa có dữ liệu ứng dụng. Hãy cấp quyền Thời gian dùng máy và nhấn Đồng bộ ngay.", fontSize = 12.sp, color = palette.textSecondary)
            } else {
                stats.topApps.forEach { app ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.appName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Text(fmtMinutes(app.minutes), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.accent, maxLines = 1, softWrap = false)
                        }
                        LinearProgressIndicator(
                            progress = { (app.minutes.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)),
                            color = palette.accent,
                            trackColor = palette.accent.copy(alpha = 0.14f),
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}
