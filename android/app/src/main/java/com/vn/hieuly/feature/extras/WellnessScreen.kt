package com.vn.hieuly.feature.extras

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

private enum class WellnessTab(val title: String) {
    OVERVIEW("Sức khỏe & Dùng máy"),
    SCREEN_TIME("Thời gian dùng màn hình"),
    STEPS("Số bước chân hôm nay"),
    SLEEP("Giấc ngủ đêm qua"),
}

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
    val lifecycleOwner = LocalLifecycleOwner.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var activeTab by remember { mutableStateOf(WellnessTab.OVERVIEW) }
    var mine by remember { mutableStateOf(WellnessStats()) }
    var partner by remember { mutableStateOf(WellnessStats()) }
    var syncing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }

    var hasUsage by remember { mutableStateOf(WellnessSyncHelper.hasUsageAccess(context)) }
    var hasActivity by remember { mutableStateOf(WellnessSyncHelper.hasActivityPermission(context)) }
    var hasHealthConnect by remember { mutableStateOf(false) }
    val hcAvailable = remember { WellnessSyncHelper.isHealthConnectAvailable(context) }
    val healthLabel = remember { WellnessSyncHelper.detectHealthAppLabel(context) }

    fun loadRemote() {
        scope.launch {
            container.api.getWellness().onSuccess { resp ->
                mine = resp.mine
                partner = resp.partner
            }
        }
    }

    fun refreshPermFlags() {
        hasUsage = WellnessSyncHelper.hasUsageAccess(context)
        hasActivity = WellnessSyncHelper.hasActivityPermission(context)
        scope.launch { hasHealthConnect = WellnessSyncHelper.hasHealthConnectPermissions(context) }
    }

    fun syncNow(overrideSteps: Int? = null, overrideSleepMins: Int? = null) {
        scope.launch {
            syncing = true
            val snap = WellnessSyncHelper.collectTodaySnapshot(context)
            hasHealthConnect = snap.healthPermissionGranted
            val stepsToSend = overrideSteps ?: if (snap.steps > 0) snap.steps else mine.steps
            val sleepToSend = overrideSleepMins ?: if (snap.sleepMinutes > 0) snap.sleepMinutes else mine.sleepMinutes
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

    // REAL Android Health Connect permission launcher (aggregates OPPO Health & Samsung Health!)
    val hcPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        hasHealthConnect = granted.containsAll(WellnessSyncHelper.HEALTH_PERMISSIONS)
        if (hasHealthConnect) {
            status = "Đã cấp quyền $healthLabel (Health Connect)!"
            syncNow()
        } else {
            status = "Chưa cấp đủ quyền Bước chân & Giấc ngủ."
        }
    }

    val activityPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivity = granted
        if (granted) {
            status = "Đã cấp quyền cảm biến bước chân!"
            syncNow()
        } else {
            status = "Bạn chưa cấp quyền đếm bước."
        }
    }

    fun requestHealthPermissions() {
        if (hcAvailable) {
            hcPermissionLauncher.launch(WellnessSyncHelper.HEALTH_PERMISSIONS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasActivity) {
            activityPermLauncher.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            WellnessSyncHelper.openHealthConnectSettings(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermFlags()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        refreshPermFlags()
        loadRemote()
        if (WellnessSyncHelper.hasUsageAccess(context) || WellnessSyncHelper.hasActivityPermission(context)) {
            syncNow()
        }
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
        HieulyTopBar(
            title = activeTab.title,
            onBack = {
                if (activeTab == WellnessTab.OVERVIEW) onBack() else activeTab = WellnessTab.OVERVIEW
            },
            actions = {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = "Đồng bộ ngay",
                    tint = palette.accent,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                )
            }
        )

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "wellnessTab"
        ) { tab ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    WellnessTab.OVERVIEW -> {
                        // 3 BIG tappable Liquid Glass cards!
                        BigWellnessCard(
                            icon = Icons.Rounded.PhoneAndroid,
                            accent = Color(0xFF8B5CF6),
                            title = "Thời gian sử dụng màn hình",
                            myValue = fmtMinutes(mine.screenTimeMinutes),
                            myProgress = (mine.screenTimeMinutes / 480f).coerceIn(0f, 1f),
                            partnerName = partnerName,
                            partnerValue = fmtMinutes(partner.screenTimeMinutes),
                            partnerProgress = (partner.screenTimeMinutes / 480f).coerceIn(0f, 1f),
                            subtitle = if (hasUsage) "Tính chính xác hôm nay • Chạm xem chi tiết ứng dụng" else "Cần cấp quyền Usage Access để đồng bộ",
                            onClick = { activeTab = WellnessTab.SCREEN_TIME }
                        )

                        BigWellnessCard(
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            accent = Color(0xFF10B981),
                            title = "Số bước chân hôm nay",
                            myValue = "${mine.steps} bước",
                            myProgress = (mine.steps / 8000f).coerceIn(0f, 1f),
                            partnerName = partnerName,
                            partnerValue = "${partner.steps} bước",
                            partnerProgress = (partner.steps / 8000f).coerceIn(0f, 1f),
                            subtitle = "Mục tiêu 8.000 bước • Nguồn: $healthLabel",
                            onClick = { activeTab = WellnessTab.STEPS }
                        )

                        BigWellnessCard(
                            icon = Icons.Rounded.NightlightRound,
                            accent = Color(0xFF6366F1),
                            title = "Giấc ngủ đêm qua",
                            myValue = fmtMinutes(mine.sleepMinutes),
                            myProgress = (mine.sleepMinutes / 480f).coerceIn(0f, 1f),
                            partnerName = partnerName,
                            partnerValue = fmtMinutes(partner.sleepMinutes),
                            partnerProgress = (partner.sleepMinutes / 480f).coerceIn(0f, 1f),
                            subtitle = "Khuyến nghị 8 giờ • Liên kết $healthLabel",
                            onClick = { activeTab = WellnessTab.SLEEP }
                        )

                        // Quick Sync & Permission Card
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            cornerRadius = 22.dp
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = { WellnessSyncHelper.openUsageAccessSettings(context) }
                                    ) { Text(if (hasUsage) "TG dùng ✓" else "Quyền TG dùng", fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = { requestHealthPermissions() }
                                    ) {
                                        Text(
                                            if (hasHealthConnect) "Health ✓" else "Kết nối $healthLabel",
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    enabled = !syncing,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    onClick = { syncNow() }
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (syncing) "Đang đồng bộ..." else "Đồng bộ dữ liệu hôm nay", maxLines = 1, softWrap = false)
                                }
                                if (status != null) {
                                    Text(status!!, fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    WellnessTab.SCREEN_TIME -> {
                        DetailComparisonBanner(
                            myLabel = "Bạn hôm nay",
                            myBig = fmtMinutes(mine.screenTimeMinutes),
                            partnerLabel = partnerName,
                            partnerBig = fmtMinutes(partner.screenTimeMinutes),
                            accent = Color(0xFF8B5CF6)
                        )
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                onClick = { WellnessSyncHelper.openUsageAccessSettings(context) }
                            ) { Text(if (hasUsage) "Đã cấp quyền ✓" else "Cấp quyền TG dùng", fontSize = 12.sp, maxLines = 1) }
                            Button(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                enabled = !syncing,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                onClick = { syncNow() }
                            ) { Text(if (syncing) "Đang đọc..." else "Cập nhật ngay", fontSize = 12.sp, maxLines = 1) }
                        }
                        WellnessAppsCard("Ứng dụng bạn dùng nhiều hôm nay", mine)
                        WellnessAppsCard("Ứng dụng $partnerName dùng nhiều hôm nay", partner)
                    }

                    WellnessTab.STEPS -> {
                        val myKm = String.format(Locale.US, "%.2f km", mine.steps * 0.00075)
                        val myKcal = (mine.steps * 0.04).toInt()
                        val pKm = String.format(Locale.US, "%.2f km", partner.steps * 0.00075)
                        val pKcal = (partner.steps * 0.04).toInt()
                        DetailComparisonBanner(
                            myLabel = "Bạn ($myKm • ~$myKcal kcal)",
                            myBig = "${mine.steps}",
                            partnerLabel = "$partnerName ($pKm • ~$pKcal kcal)",
                            partnerBig = "${partner.steps}",
                            accent = Color(0xFF10B981)
                        )
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 22.dp) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Liên kết $healthLabel (qua Health Connect)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
                                Text(
                                    "Trên máy OPPO/Samsung, hãy bật đồng bộ OPPO Health / Samsung Health vào Health Connect để HIEULY đọc tự động số bước.",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        onClick = { requestHealthPermissions() }
                                    ) { Text(if (hasHealthConnect) "Đã kết nối ✓" else "Xin quyền Health", fontSize = 12.sp, maxLines = 1) }
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = { showManualDialog = true }
                                    ) { Text("Nhập tay", fontSize = 12.sp, maxLines = 1) }
                                }
                            }
                        }
                    }

                    WellnessTab.SLEEP -> {
                        val myQuality = when {
                            mine.sleepMinutes >= 420 -> "Ngủ đủ giấc ✨"
                            mine.sleepMinutes >= 300 -> "Hơi ít, nhớ nghỉ sớm nhé"
                            mine.sleepMinutes > 0 -> "Thiếu ngủ ⚠️"
                            else -> "Chưa có dữ liệu"
                        }
                        DetailComparisonBanner(
                            myLabel = "Bạn • $myQuality",
                            myBig = fmtMinutes(mine.sleepMinutes),
                            partnerLabel = partnerName,
                            partnerBig = fmtMinutes(partner.sleepMinutes),
                            accent = Color(0xFF6366F1)
                        )
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 22.dp) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Nguồn giấc ngủ: $healthLabel", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
                                Text(
                                    "Nhấn \"Xin quyền Health\" để mở hộp thoại cấp quyền đọc giấc ngủ chính thức của Android Health Connect.",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                                        onClick = { requestHealthPermissions() }
                                    ) { Text(if (hasHealthConnect) "Đã kết nối ✓" else "Xin quyền Health", fontSize = 12.sp, maxLines = 1) }
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = { showManualDialog = true }
                                    ) { Text("Nhập giờ ngủ", fontSize = 12.sp, maxLines = 1) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        var stepsDraft by remember { mutableStateOf(if (mine.steps > 0) mine.steps.toString() else "") }
        var sleepHrsDraft by remember { mutableStateOf(if (mine.sleepMinutes > 0) String.format(Locale.US, "%.1f", mine.sleepMinutes / 60f) else "") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Cập nhật bước chân & giấc ngủ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    showManualDialog = false
                    syncNow(overrideSteps = s, overrideSleepMins = sleepMins)
                }) { Text("Lưu & gửi") }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun BigWellnessCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    myValue: String,
    myProgress: Float,
    partnerName: String,
    partnerValue: String,
    partnerProgress: Float,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        cornerRadius = 26.dp,
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(40.dp).background(accent.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Xem chi tiết", tint = palette.textSecondary)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Bạn", fontSize = 11.5.sp, color = palette.textSecondary)
                    Text(myValue, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary, maxLines = 1, softWrap = false)
                    LinearProgressIndicator(
                        progress = { myProgress },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(7.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f),
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(partnerName, fontSize = 11.5.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(partnerValue, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary, maxLines = 1, softWrap = false)
                    LinearProgressIndicator(
                        progress = { partnerProgress },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(7.dp)),
                        color = Color(0xFFEC4899),
                        trackColor = Color(0xFFEC4899).copy(alpha = 0.16f),
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )
                }
            }

            Text(subtitle, fontSize = 11.5.sp, color = palette.textSecondary)
        }
    }
}

@Composable
private fun DetailComparisonBanner(
    myLabel: String,
    myBig: String,
    partnerLabel: String,
    partnerBig: String,
    accent: Color,
) {
    val palette = LocalHlyPalette.current
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(myLabel, fontSize = 11.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(myBig, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1, softWrap = false)
            }
        }
        LiquidGlassCard(modifier = Modifier.weight(1f), cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(partnerLabel, fontSize = 11.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(partnerBig, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFEC4899), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun WellnessAppsCard(title: String, stats: WellnessStats) {
    val palette = LocalHlyPalette.current
    val maxMins = (stats.topApps.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1)
    LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 22.dp) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
            if (stats.topApps.isEmpty()) {
                Text("Chưa có dữ liệu ứng dụng hôm nay. Hãy cấp quyền Usage Access và nhấn Cập nhật ngay.", fontSize = 12.sp, color = palette.textSecondary)
            } else {
                stats.topApps.forEach { app ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.appName, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Text(fmtMinutes(app.minutes), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.accent, maxLines = 1, softWrap = false)
                        }
                        LinearProgressIndicator(
                            progress = { (app.minutes.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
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
