package com.vn.hieuly.feature.extras

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.vn.hieuly.ui.HieulyProgressBar
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CatBlue = Color(0xFF2196F3)
private val CatPurple = Color(0xFFA855F7)
private val CatOrange = Color(0xFFF97316)
private val CatGrey = Color(0xFF94A3B8)

private enum class WellnessTab(val title: String) {
    OVERVIEW("Sức khỏe & Dùng máy"),
    SCREEN_TIME("Thời gian sử dụng màn hình"),
    STEPS("Số bước chân hôm nay"),
    SLEEP("Giấc ngủ đêm qua"),
}

private fun fmtMinutesLong(mins: Int): String {
    if (mins <= 0) return "0 phút"
    val h = mins / 60
    val m = mins % 60
    return when {
        h > 0 && m > 0 -> "$h giờ $m phút"
        h > 0 -> "$h giờ"
        else -> "$m phút"
    }
}

private fun fmtMinutesShort(mins: Int): String {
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
    val cachedRemote = container.cachedWellnessToday
    var mine by remember { mutableStateOf(cachedRemote?.mine ?: WellnessStats()) }
    var partner by remember { mutableStateOf(cachedRemote?.partner ?: WellnessStats()) }
    var localDetailed by remember { mutableStateOf(container.cachedLocalScreenTime ?: DetailedScreenTime()) }
    var selectedDaysAgo by remember { mutableIntStateOf(0) }
    var dayPartnerStats by remember { mutableStateOf(cachedRemote?.partner ?: WellnessStats()) }
    var syncing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showUsagePrompt by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != WellnessTab.OVERVIEW) {
        activeTab = WellnessTab.OVERVIEW
    }

    var hasUsage by remember { mutableStateOf(WellnessSyncHelper.hasUsageAccess(context)) }
    var hasActivity by remember { mutableStateOf(WellnessSyncHelper.hasActivityPermission(context)) }
    var hasHealthConnect by remember { mutableStateOf(false) }
    val hcAvailable = remember { WellnessSyncHelper.isHealthConnectAvailable(context) }
    val healthLabel = remember { WellnessSyncHelper.detectHealthAppLabel(context) }

    fun loadRemote(dateStr: String? = null) {
        scope.launch {
            container.api.getWellness(dateStr).onSuccess { resp ->
                if (dateStr == null) {
                    container.cachedWellnessToday = resp
                    mine = resp.mine
                    partner = resp.partner
                    dayPartnerStats = resp.partner
                } else {
                    dayPartnerStats = resp.partner
                }
            }
        }
    }

    fun loadSelectedDay(daysAgo: Int) {
        val clamped = daysAgo.coerceIn(0, 6)
        selectedDaysAgo = clamped
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -clamped) }
        val apiDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        scope.launch {
            val computed = withContext(Dispatchers.Default) {
                WellnessSyncHelper.readDetailedScreenTimeForDay(context, clamped)
            }
            localDetailed = computed
            if (clamped == 0) container.cachedLocalScreenTime = computed
            loadRemote(if (clamped == 0) null else apiDate)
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
            localDetailed = snap.detailedScreenTime
            container.cachedLocalScreenTime = snap.detailedScreenTime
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
                container.cachedWellnessToday = (container.cachedWellnessToday ?: com.vn.hieuly.core.model.WellnessResponse()).copy(mine = resp.mine)
                status = "Đã đồng bộ (${timeFmt.format(Date())})!"
            }.onFailure {
                status = it.message
            }
            syncing = false
        }
    }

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
                val prevUsage = hasUsage
                refreshPermFlags()
                if (!prevUsage && WellnessSyncHelper.hasUsageAccess(context)) {
                    syncNow()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        refreshPermFlags()
        loadRemote()
        if (WellnessSyncHelper.hasUsageAccess(context)) {
            syncNow()
        } else {
            showUsagePrompt = true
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
                        .clickable {
                            if (!hasUsage) showUsagePrompt = true else syncNow()
                        }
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
                        BigWellnessCard(
                            icon = Icons.Rounded.PhoneAndroid,
                            accent = Color(0xFF8B5CF6),
                            title = "Thời gian sử dụng màn hình",
                            myValue = fmtMinutesShort(if (localDetailed.totalMinutes > 0) localDetailed.totalMinutes else mine.screenTimeMinutes),
                            myProgress = ((if (localDetailed.totalMinutes > 0) localDetailed.totalMinutes else mine.screenTimeMinutes) / 480f).coerceIn(0f, 1f),
                            partnerName = partnerName,
                            partnerValue = fmtMinutesShort(partner.screenTimeMinutes),
                            partnerProgress = (partner.screenTimeMinutes / 480f).coerceIn(0f, 1f),
                            subtitle = if (hasUsage) "Đã bỏ màn hình chính • Chạm xem biểu đồ & ứng dụng" else "Nhấn để liên kết & cấp quyền Usage Access",
                            onClick = {
                                if (!hasUsage) showUsagePrompt = true
                                activeTab = WellnessTab.SCREEN_TIME
                            }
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
                            myValue = fmtMinutesShort(mine.sleepMinutes),
                            myProgress = (mine.sleepMinutes / 480f).coerceIn(0f, 1f),
                            partnerName = partnerName,
                            partnerValue = fmtMinutesShort(partner.sleepMinutes),
                            partnerProgress = (partner.sleepMinutes / 480f).coerceIn(0f, 1f),
                            subtitle = "Khuyến nghị 8 giờ • Liên kết $healthLabel",
                            onClick = { activeTab = WellnessTab.SLEEP }
                        )

                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            cornerRadius = 22.dp
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = { showUsagePrompt = true }
                                    ) { Text(if (hasUsage) "Usage Access ✓" else "Quyền TG dùng", fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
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
                                    onClick = { if (!hasUsage) showUsagePrompt = true else syncNow() }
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
                        // Day switcher strip (Today + previous 6 days!)
                        val selCal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -selectedDaysAgo) }
                        val selLabel = when (selectedDaysAgo) {
                            0 -> "Hôm nay"
                            1 -> "Hôm qua"
                            else -> SimpleDateFormat("EEEE, dd/MM", Locale.forLanguageTag("vi-VN")).format(selCal.time)
                        }
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 18.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Ngày trước",
                                    tint = if (selectedDaysAgo < 6) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = selectedDaysAgo < 6) { loadSelectedDay(selectedDaysAgo + 1) }
                                        .padding(5.dp)
                                )
                                Text(
                                    text = selLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Ngày sau",
                                    tint = if (selectedDaysAgo > 0) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = selectedDaysAgo > 0) { loadSelectedDay(selectedDaysAgo - 1) }
                                        .padding(5.dp)
                                )
                            }
                        }

                        if (!hasUsage) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 22.dp) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Cần liên kết quyền Usage Access", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.textPrimary)
                                    Text(
                                        "Để hiển thị chính xác thời gian sử dụng và biểu tượng từng ứng dụng hôm nay (không tính màn hình chính), hãy cho phép HIEULY đọc Dữ liệu sử dụng.",
                                        fontSize = 12.5.sp,
                                        color = palette.textSecondary
                                    )
                                    Button(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        onClick = { WellnessSyncHelper.openUsageAccessSettings(context) }
                                    ) { Text("Cấp quyền Usage Access ngay", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }

                        // ColorOS Digital Wellbeing–style 24-hour Stacked Bar Chart Card!
                        DigitalWellbeingChartCard(
                            dayLabel = selLabel,
                            detailed = localDetailed,
                            fallbackTotalMins = if (selectedDaysAgo == 0) mine.screenTimeMinutes else 0
                        )

                        // App Breakdown Card with REAL launcher icons & display names!
                        val myApps = if (localDetailed.topApps.isNotEmpty() || selectedDaysAgo > 0) localDetailed.topApps else mine.topApps
                        DigitalWellbeingAppListCard(
                            header = "Chi tiết ứng dụng ($selLabel)",
                            apps = myApps,
                            emptyHint = if (selectedDaysAgo == 0) "Chưa có dữ liệu ứng dụng. Hãy cấp quyền Usage Access và nhấn Đồng bộ." else "Không có dữ liệu sử dụng được ghi nhận cho ngày này."
                        )

                        DigitalWellbeingAppListCard(
                            header = "Chi tiết ứng dụng của $partnerName (${fmtMinutesLong(dayPartnerStats.screenTimeMinutes)})",
                            apps = dayPartnerStats.topApps,
                            emptyHint = "$partnerName chưa đồng bộ thời gian sử dụng cho ngày này."
                        )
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
                            myBig = fmtMinutesShort(mine.sleepMinutes),
                            partnerLabel = partnerName,
                            partnerBig = fmtMinutesShort(partner.sleepMinutes),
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

    // Friendly Permission Explanation Dialog (Usage Access)
    if (showUsagePrompt) {
        AlertDialog(
            onDismissRequest = { showUsagePrompt = false },
            title = { Text("Cho phép đọc dữ liệu sử dụng?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "HIEULY cần quyền Truy cập dữ liệu sử dụng (Usage Access) để đọc chính xác thời gian mở từng ứng dụng hôm nay (không tính màn hình chính) và chia sẻ với người yêu của bạn.\n\nBạn chỉ cần bật công tắc cho HIEULY ở màn hình Cài đặt kế tiếp.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(onClick = {
                    showUsagePrompt = false
                    WellnessSyncHelper.openUsageAccessSettings(context)
                }) { Text("Mở Cài đặt & cấp quyền") }
            },
            dismissButton = {
                TextButton(onClick = { showUsagePrompt = false }) { Text("Để sau") }
            }
        )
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
private fun DigitalWellbeingChartCard(dayLabel: String, detailed: DetailedScreenTime, fallbackTotalMins: Int) {
    val palette = LocalHlyPalette.current
    val totalMins = if (detailed.totalMinutes > 0) detailed.totalMinutes else fallbackTotalMins
    val trackBg = if (palette.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        cornerRadius = 26.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(dayLabel, fontSize = 13.sp, color = palette.textSecondary, fontWeight = FontWeight.Medium)
            Text(fmtMinutesLong(totalMins), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)

            Row(modifier = Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.Bottom) {
                Canvas(modifier = Modifier.weight(1f).height(145.dp)) {
                    val barCount = 24
                    val slotW = size.width / barCount
                    val barW = slotW * 0.62f
                    val h = size.height
                    for (i in 0 until barCount) {
                        val x = i * slotW + (slotW - barW) * 0.5f
                        drawRoundRect(
                            color = trackBg,
                            topLeft = Offset(x, 0f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                        )
                        val b = detailed.hourlyBuckets.getOrNull(i) ?: continue
                        if (b.totalMins <= 0.1f) continue

                        var yBottom = h
                        listOf(
                            b.utilityMins to CatBlue,
                            b.socialMins to CatPurple,
                            b.videoMins to CatOrange,
                            b.otherMins to CatGrey,
                        ).forEach { (mins, color) ->
                            if (mins > 0.1f) {
                                val segH = ((mins / 60f).coerceIn(0f, 1f) * h).coerceAtLeast(3f)
                                val top = (yBottom - segH).coerceAtLeast(0f)
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(x, top),
                                    size = Size(barW, yBottom - top),
                                    cornerRadius = CornerRadius(barW * 0.45f, barW * 0.45f)
                                )
                                yBottom = top
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier.height(145.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text("60 phút", fontSize = 10.sp, color = palette.textSecondary)
                    Text("30 phút", fontSize = 10.sp, color = palette.textSecondary)
                    Text("0 phút", fontSize = 10.sp, color = palette.textSecondary)
                }
            }

            // X-axis labels
            Row(modifier = Modifier.fillMaxWidth().padding(end = 44.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0:00", "6:00", "12:00", "18:00", "24:00").forEach { lbl ->
                    Text(lbl, fontSize = 10.sp, color = palette.textSecondary)
                }
            }

            // 2x2 Category Legend (matches screenshot!)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryStatItem("Tiện ích / Khác", detailed.utilityMinutes, CatBlue)
                    CategoryStatItem("Giải trí / Video", detailed.videoMinutes, CatOrange)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryStatItem("Xã hội", detailed.socialMinutes, CatPurple)
                    CategoryStatItem("Chưa phân loại", detailed.otherMinutes, CatGrey)
                }
            }
        }
    }
}

@Composable
private fun CategoryStatItem(label: String, mins: Int, color: Color) {
    val palette = LocalHlyPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
        Text(fmtMinutesLong(mins), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun DigitalWellbeingAppListCard(
    header: String,
    apps: List<com.vn.hieuly.core.model.AppUsageEntry>,
    emptyHint: String,
) {
    val context = LocalContext.current
    val palette = LocalHlyPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(header, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
            Text("Ứng dụng", fontSize = 12.sp, color = palette.textSecondary)
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            if (apps.isEmpty()) {
                Text(emptyHint, fontSize = 12.5.sp, color = palette.textSecondary, modifier = Modifier.padding(16.dp))
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    apps.forEachIndexed { idx, app ->
                        val iconBmp = remember(app.packageName) {
                            WellnessSyncHelper.getAppIconBitmap(context, app.packageName)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp,
                                    contentDescription = app.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(palette.accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = app.appName.ifBlank { app.packageName },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = fmtMinutesLong(app.minutes),
                                    fontSize = 12.5.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                        }
                        if (idx < apps.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                                thickness = 0.6.dp,
                                color = palette.stroke.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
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
                    HieulyProgressBar(
                        progress = myProgress,
                        color = accent,
                        height = 7.dp
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(partnerName, fontSize = 11.5.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(partnerValue, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary, maxLines = 1, softWrap = false)
                    HieulyProgressBar(
                        progress = partnerProgress,
                        color = Color(0xFFEC4899),
                        height = 7.dp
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
