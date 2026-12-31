package com.vn.hieuly.feature.cycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.cycle.CycleDayKind
import com.vn.hieuly.core.cycle.CyclePhase
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.CycleLog
import com.vn.hieuly.core.model.CyclePeriod
import com.vn.hieuly.core.model.CyclePhaseOverrides
import com.vn.hieuly.core.model.CycleProfile
import com.vn.hieuly.core.model.CycleResponse
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.notifications.PeriodSelfCareReminder
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.feature.extras.WidgetStore
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private data class CalendarDayCell(
    val day: Int,
    val date: LocalDate,
    val kind: CycleDayKind,
    val log: CycleLog?,
    val isToday: Boolean,
)

private val PHYSICAL_SYMPTOM_OPTIONS = listOf(
    "Đau bụng dưới",
    "Đau mỏi lưng",
    "Mệt mỏi",
    "Đau đầu",
    "Căng ngực",
    "Đầy hơi",
    "Thèm đồ ngọt",
    "Khó ngủ",
    "Nổi mụn",
    "Chóng mặt",
)

private val MOOD_TAG_OPTIONS = listOf(
    "Nhạy cảm",
    "Dễ tủi thân",
    "Cáu gắt nhẹ",
    "Lo lắng",
    "Muốn được ôm",
    "Bình yên",
    "Vui vẻ",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var profileState by remember { mutableStateOf<CycleProfile?>(container.cachedCycleProfile) }
    var logs by remember { mutableStateOf(container.cachedCycleLogs) }
    var periods by remember { mutableStateOf(container.cachedCyclePeriods) }
    var initialLoading by remember { mutableStateOf(profileState == null && !container.cachedCycleLoaded) }

    var month by remember { mutableStateOf(YearMonth.now()) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showStartPeriodDialog by remember { mutableStateOf(false) }
    var showEndPeriodDialog by remember { mutableStateOf(false) }
    var showUpcomingDialog by remember { mutableStateOf(false) }
    var showPhasesDialog by remember { mutableStateOf(false) }
    var initialPhaseFocusKey by remember { mutableStateOf("") }
    var showReliefGuide by remember { mutableStateOf(false) }
    var inspectedDate by remember { mutableStateOf<LocalDate?>(null) }

    var actionBusy by remember { mutableStateOf(false) }
    var statusBannerMsg by remember { mutableStateOf<String?>(null) }
    var savedMsg by remember { mutableStateOf<String?>(null) }
    var careMsg by remember { mutableStateOf<String?>(null) }
    var herSosMsg by remember { mutableStateOf<String?>(null) }

    var aiDraft by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    val aiMessages = remember { mutableStateListOf<Pair<Boolean, String>>() }
    val checklistState = remember { mutableStateMapOf<String, Boolean>() }

    val selfCare by PeriodSelfCareReminder.state.collectAsStateWithLifecycle()
    val myNick = couple.myCoupleNickname(user.id)
    val partnerNick = couple.partnerCoupleNickname(user.id)
    val canEditCycle = user.isFemale
    val today = remember { LocalDate.now() }
    val todayIso = remember(today) { today.toString() }
    val ddMmFmt = remember { DateTimeFormatter.ofPattern("dd/MM") }
    val ddMmYyyyFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val hhMmFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    fun applyCycleResponse(resp: CycleResponse) {
        resp.profile?.let { p ->
            profileState = p
            container.cachedCycleProfile = p
        }
        logs = resp.logs
        periods = resp.periods
        container.cachedCycleLogs = resp.logs
        container.cachedCyclePeriods = resp.periods
        container.cachedCycleLoaded = true
        initialLoading = false

        val todayLog = resp.logs.firstOrNull { it.logDate == todayIso }
        if (todayLog != null && canEditCycle) {
            PeriodSelfCareReminder.syncFromServerLogIfHigher(
                context = context,
                dateIso = todayIso,
                serverWater = todayLog.waterCups,
                serverPads = todayLog.padChanges,
            )
        }

        container.appScope.launch {
            container.sessionStore.saveCycleData(resp.profile, resp.periods)
            WidgetStore.refreshCycleWidgetOnly(context)
        }
    }

    fun refreshCycle() {
        scope.launch {
            container.api.getCycle().onSuccess { resp ->
                applyCycleResponse(resp)
            }.onFailure {
                initialLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (canEditCycle) PeriodSelfCareReminder.refreshSnapshot(context, todayIso)
        refreshCycle()
    }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "cycle_updated") refreshCycle()
        }
    }

    // Show clean clockwise loading spinner only if no cached cycle data exists yet — NEVER flash fake default dates!
    if (profileState == null && initialLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HieulyTopBar(title = "Chu kỳ & Nhắc chăm sóc", onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent, strokeWidth = 3.5.dp, modifier = Modifier.size(40.dp))
            }
        }
        return
    }

    val profile = profileState ?: CycleProfile(
        coupleId = couple.id,
        trackerUserId = user.id,
        lastPeriodStart = today.minusDays(12).toString(),
        cycleLength = 28,
        periodLength = 5,
        lutealLength = 14,
        partnerReminders = true,
        shareSymptoms = true,
        irregularMode = true,
        cycleVariationDays = 3,
    )

    val prediction = remember(profile, periods, today) {
        CycleCalculator.predict(profile, periods, today)
    }
    val phaseColor = Color(prediction.phase.colorHex)
    val logsByDate = remember(logs) { logs.associateBy { it.logDate } }
    val todayLog = logsByDate[todayIso]

    // Quick Today Logger state synced from today's existing record so edits upsert cleanly
    var quickFlow by remember(todayLog?.id, todayLog?.flowLevel, prediction.isCurrentlyBleeding) {
        mutableIntStateOf(todayLog?.flowLevel ?: if (prediction.isCurrentlyBleeding) 3 else 0)
    }
    var quickPain by remember(todayLog?.id, todayLog?.painLevel) {
        mutableIntStateOf(todayLog?.painLevel ?: 0)
    }
    val selectedSymptoms = remember(todayLog?.id) {
        mutableStateListOf<String>().apply { todayLog?.symptoms?.let(::addAll) }
    }
    val selectedMoods = remember(todayLog?.id) {
        mutableStateListOf<String>().apply { todayLog?.moodTags?.let(::addAll) }
    }

    // Precompute the entire monthly calendar grid once per change for 0-allocation 120Hz scrolling!
    val calendarRows = remember(month, profile, periods, logs, today) {
        val firstDayOffset = month.atDay(1).dayOfWeek.value - 1
        val daysInMonth = month.lengthOfMonth()
        val totalCells = firstDayOffset + daysInMonth
        val rowCount = (totalCells + 6) / 7
        List(rowCount) { r ->
            List(7) { c ->
                val dayNum = r * 7 + c - firstDayOffset + 1
                if (dayNum !in 1..daysInMonth) {
                    null
                } else {
                    val d = month.atDay(dayNum)
                    CalendarDayCell(
                        day = dayNum,
                        date = d,
                        kind = CycleCalculator.dayKind(d, profile, periods, logs, today),
                        log = logsByDate[d.toString()],
                        isToday = d == today,
                    )
                }
            }
        }
    }

    val topSymptoms = remember(logs) {
        logs.flatMap { it.symptoms + it.moodTags }
            .filter { !it.startsWith("Đau bụng mức") }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
    }

    fun pushTodaySelfCareToServer(newWater: Int, newPads: Int) {
        scope.launch {
            container.api.addCycleLog(
                logDate = todayIso,
                flowLevel = todayLog?.flowLevel ?: if (prediction.isCurrentlyBleeding) 3 else 0,
                painLevel = todayLog?.painLevel ?: 0,
                symptoms = todayLog?.symptoms ?: emptyList(),
                moodTags = todayLog?.moodTags,
                factors = profile.cycleFactors,
                waterCups = newWater,
                padChanges = newPads,
                note = todayLog?.note.orEmpty(),
                autoStartPeriod = false,
            ).onSuccess { res ->
                val updated = listOf(res.item) + logs.filterNot { it.logDate == todayIso }
                logs = updated.sortedByDescending { it.logDate }
                container.cachedCycleLogs = logs
            }
        }
    }

    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(
            title = "Chu kỳ & Nhắc chăm sóc",
            onBack = onBack,
            actions = {
                if (canEditCycle) {
                    GlassCircleIconButton(onClick = { showConfigDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Chỉnh chu kỳ", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        )

        // 1. Hero Cycle Ring + Real Period Start/End & Upcoming Period Status Updater
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(192.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 16.dp.toPx()
                        drawArc(
                            color = phaseColor.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(strokeW, cap = StrokeCap.Round)
                        )
                        val denom = maxOf(profile.cycleLength.coerceAtLeast(21), prediction.currentDayOfCycle)
                        val progress = (prediction.currentDayOfCycle.toFloat() / denom.toFloat()).coerceIn(0.04f, 1f)
                        drawArc(
                            color = phaseColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = if (prediction.isCurrentlyBleeding) "Đang hành kinh" else prediction.phase.titleVi,
                            fontSize = 12.sp,
                            color = phaseColor,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (prediction.isCurrentlyBleeding) {
                                "Ngày ${prediction.currentPeriodDay}"
                            } else {
                                "Ngày ${prediction.currentDayOfCycle}"
                            },
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        val ringSub = when {
                            prediction.hasManualPhaseOverride ->
                                if (prediction.menstrualStageLabelVi.isNotBlank() && prediction.phase == CyclePhase.MENSTRUAL) {
                                    prediction.menstrualStageLabelVi
                                } else {
                                    "Tự cập nhật • Chu kỳ ngày ${prediction.currentDayOfCycle}"
                                }
                            prediction.isCurrentlyBleeding ->
                                if (prediction.menstrualStageLabelVi.isNotBlank()) prediction.menstrualStageLabelVi
                                else "Chu kỳ ngày ${prediction.currentDayOfCycle}"
                            prediction.isDueToday -> "Dự kiến đến kỳ hôm nay"
                            prediction.isLate && prediction.isWithinIrregularWindow ->
                                "Chậm ${prediction.lateDays} ngày (±${prediction.variationDays}n)"
                            prediction.isLate -> "Trễ dự kiến ${prediction.lateDays} ngày"
                            else -> "Còn ~${prediction.daysUntilNextPeriod} ngày (±${prediction.variationDays}n)"
                        }
                        Text(
                            text = ringSub,
                            fontSize = 11.5.sp,
                            color = if (prediction.isLate || prediction.isDueToday) Color(0xFFF59E0B) else palette.textSecondary,
                            fontWeight = if (prediction.isLate || prediction.isDueToday) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Status badges (Late / Due today / Manual override / Irregular window)
                if (prediction.isLate || prediction.isDueToday) {
                    val badgeColor = if (prediction.isWithinIrregularWindow) palette.accent else Color(0xFFF59E0B)
                    Row(
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = badgeColor, modifier = Modifier.size(15.dp))
                        Text(
                            text = when {
                                prediction.isDueToday -> "Hôm nay nằm ở tâm khung dự báo kỳ tới (±${prediction.variationDays} ngày)"
                                prediction.isWithinIrregularWindow ->
                                    "Lệch +${prediction.lateDays} ngày — vẫn trong dao động tự nhiên ±${prediction.variationDays} ngày"
                                else -> "Kỳ kinh đang trễ ${prediction.lateDays} ngày so với dự kiến"
                            },
                            fontSize = 11.5.sp,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (prediction.customPhaseCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(palette.accent.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "✨ Đã tùy chỉnh ${prediction.customPhaseCount} giai đoạn (mốc khác giữ mặc định)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Text(
                    text = "Dự kiến kỳ tới: ${prediction.nextPeriodStart.format(ddMmFmt)} (khung ${prediction.forecastWindowStart.format(ddMmFmt)} – ${prediction.forecastWindowEnd.format(ddMmFmt)}) • Rụng trứng: ${prediction.ovulationDay.format(ddMmFmt)}",
                    fontSize = 11.8.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                // Male partner view of recorded external factors (when shareSymptoms is on)
                if (!canEditCycle && profile.shareSymptoms && profile.cycleFactors.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.42f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "🌿 Yếu tố ảnh hưởng $partnerNick ghi nhận: ${profile.cycleFactors.joinToString(" • ")}",
                            fontSize = 11.5.sp,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // FEMALE PERIOD STATUS & UPCOMING PERIOD UPDATER CONTROLS
                if (canEditCycle) {
                    Spacer(Modifier.height(14.dp))

                    if (prediction.needsEndPeriodConfirm) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF10B981).copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("✨", fontSize = 16.sp)
                            Text(
                                text = "Đã sang ngày thứ ${prediction.currentPeriodDay} của kỳ kinh — nếu đã hết hãy bấm 'Đã sạch kinh' bên dưới nhé!",
                                fontSize = 11.5.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    if (prediction.isCurrentlyBleeding) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showEndPeriodDialog = true },
                                enabled = !actionBusy,
                                modifier = Modifier.weight(1.25f),
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                            ) {
                                Text("✨ Đã sạch kinh", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { showStartPeriodDialog = true },
                                enabled = !actionBusy,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Sửa ngày bắt đầu", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    } else {
                        Button(
                            onClick = { showStartPeriodDialog = true },
                            enabled = !actionBusy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                        ) {
                            Text("🩸 Bắt đầu đến tháng", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showUpcomingDialog = true },
                            enabled = !actionBusy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(
                                Icons.Default.EditCalendar,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Cập nhật tình trạng kỳ tới (sớm / trễ / dời ngày)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.2.sp,
                                color = palette.textPrimary
                            )
                        }
                        // Allow 1-tap reopen if she accidentally closed her period within the last 6 days
                        val lastEndLocal = CycleCalculator.parseDateOrNull(profile.lastPeriodEnd)
                        if (lastEndLocal != null && java.time.temporal.ChronoUnit.DAYS.between(lastEndLocal, today) in 0..5) {
                            TextButton(
                                onClick = {
                                    actionBusy = true
                                    scope.launch {
                                        container.api.performCyclePeriodAction(action = "reopen_period")
                                            .onSuccess { resp ->
                                                applyCycleResponse(resp)
                                                statusBannerMsg = "Đã mở lại kỳ kinh hiện tại!"
                                            }
                                            .onFailure { statusBannerMsg = it.message }
                                        actionBusy = false
                                    }
                                },
                                contentPadding = PaddingValues(vertical = 2.dp, horizontal = 8.dp)
                            ) {
                                Text("Vẫn còn ra kinh? Chạm để mở lại kỳ vừa kết thúc", fontSize = 11.5.sp, color = palette.accent)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            initialPhaseFocusKey = ""
                            showPhasesDialog = true
                        },
                        enabled = !actionBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = if (prediction.customPhaseCount > 0) {
                                "🗓️ Cập nhật các giai đoạn chu kỳ (${prediction.customPhaseCount} đang chỉnh)"
                            } else {
                                "🗓️ Cập nhật các giai đoạn chu kỳ (giữ mặc định nếu bỏ trống)"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (statusBannerMsg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = statusBannerMsg!!,
                            fontSize = 12.sp,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 1b. Multi-Phase Cycle Roadmap (read-only for male, tap any stage to edit for female!)
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            val ov = profile.phaseOverrides
            val periodStartD = CycleCalculator.parseDate(profile.lastPeriodStart)
            val periodEndD = CycleCalculator.parseDateOrNull(profile.lastPeriodEnd)
            val phaseRows = listOf(
                Triple(
                    "MENSTRUAL",
                    "🩸 Kỳ hành kinh",
                    if (periodEndD != null) "${periodStartD.format(ddMmFmt)} – ${periodEndD.format(ddMmFmt)}"
                    else "${periodStartD.format(ddMmFmt)} – Đang diễn ra"
                ) to (ov.menstrualStage.isNotBlank() || prediction.isCurrentlyBleeding),
                Triple(
                    "FOLLICULAR",
                    "🌱 Nang trứng",
                    "${prediction.follicularStart.format(ddMmFmt)} – ${prediction.fertileStart.minusDays(1).format(ddMmFmt)}"
                ) to ov.follicularStart.isNotBlank(),
                Triple(
                    "FERTILE",
                    "💚 Dễ thụ thai",
                    "${prediction.fertileStart.format(ddMmFmt)} – ${prediction.fertileEnd.format(ddMmFmt)}"
                ) to (ov.fertileStart.isNotBlank() || ov.fertileEnd.isNotBlank()),
                Triple(
                    "OVULATION",
                    "💧 Rụng trứng",
                    buildString {
                        append(prediction.ovulationDay.format(ddMmFmt))
                        if (prediction.ovulationSignalLabelVi.isNotBlank()) append(" • ${prediction.ovulationSignalLabelVi}")
                    }
                ) to ov.ovulationDate.isNotBlank(),
                Triple(
                    "LUTEAL",
                    "🌙 Hoàng thể",
                    "${prediction.lutealStart.format(ddMmFmt)} – ${prediction.pmsStart.minusDays(1).format(ddMmFmt)}"
                ) to ov.lutealStart.isNotBlank(),
                Triple(
                    "PMS",
                    "⚡ Tiền kinh (PMS)",
                    "${prediction.pmsStart.format(ddMmFmt)} – ${prediction.nextPeriodStart.minusDays(1).format(ddMmFmt)}"
                ) to ov.pmsStart.isNotBlank(),
                Triple(
                    "UPCOMING",
                    "📅 Dự kiến kỳ tới",
                    "${prediction.nextPeriodStart.format(ddMmFmt)} (±${prediction.variationDays} ngày)"
                ) to prediction.hasManualUpcomingOverride,
            )

            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Các giai đoạn chu kỳ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = palette.textPrimary
                    )
                    if (canEditCycle) {
                        Text(
                            text = "Chỉnh sửa",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.clickable {
                                initialPhaseFocusKey = ""
                                showPhasesDialog = true
                            }
                        )
                    }
                }
                Text(
                    text = if (canEditCycle) {
                        "Chạm bất kỳ giai đoạn nào để cập nhật riêng hoặc nhiều mục cùng lúc. Mục không sửa sẽ giữ nguyên mặc định."
                    } else {
                        "Đồng bộ trực tiếp theo lịch và các mốc $partnerNick đã cập nhật."
                    },
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
                phaseRows.forEach { (info, isCustom) ->
                    val (phaseKey, label, dateRange) = info
                    val isCurrent = phaseKey == prediction.phase.name
                    val accentCol = when (phaseKey) {
                        "MENSTRUAL" -> Color(0xFFF43F5E)
                        "FOLLICULAR" -> Color(0xFF8B5CF6)
                        "FERTILE" -> Color(0xFF10B981)
                        "OVULATION" -> Color(0xFF06B6D4)
                        "LUTEAL" -> Color(0xFFA78BFA)
                        "PMS" -> Color(0xFFF59E0B)
                        else -> palette.accent
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isCurrent) accentCol.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.34f)
                            )
                            .then(
                                if (isCurrent) Modifier.border(1.dp, accentCol.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                else Modifier
                            )
                            .clickable(enabled = canEditCycle) {
                                initialPhaseFocusKey = phaseKey
                                showPhasesDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.6.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .background(accentCol, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("Hiện tại", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                            Text(
                                text = dateRange,
                                fontSize = 11.4.sp,
                                color = palette.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isCustom && phaseKey != "MENSTRUAL") palette.accent.copy(alpha = 0.18f)
                                    else if (phaseKey == "MENSTRUAL" && ov.menstrualStage.isNotBlank()) Color(0xFFF43F5E).copy(alpha = 0.18f)
                                    else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.55f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            val badgeText = when {
                                phaseKey == "MENSTRUAL" && ov.menstrualStage.isNotBlank() ->
                                    CycleCalculator.menstrualStageLabelVi(ov.menstrualStage).substringAfter(" ").ifBlank { "Tự chỉnh" }
                                phaseKey == "MENSTRUAL" -> if (prediction.isCurrentlyBleeding) "Đang diễn ra" else "Đã ghi"
                                isCustom -> "Tự chỉnh"
                                else -> "Mặc định"
                            }
                            Text(
                                text = badgeText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCustom) palette.accent else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. Female Only: External Cycle Disruptors (Stress, Sleep, Meds, Travel, Diet...)
        if (canEditCycle) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "🌿 Yếu tố bên ngoài ảnh hưởng chu kỳ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.textPrimary
                        )
                        if (profile.cycleFactors.isNotEmpty()) {
                            Text(
                                text = "Xóa chọn",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent,
                                modifier = Modifier.clickable {
                                    val updated = profile.copy(cycleFactors = emptyList())
                                    profileState = updated
                                    container.cachedCycleProfile = updated
                                    scope.launch {
                                        container.api.performCyclePeriodAction(
                                            action = "update_factors",
                                            factors = emptyList()
                                        ).onSuccess(::applyCycleResponse)
                                    }
                                }
                            )
                        }
                    }
                    Text(
                        text = "Chu kỳ không đều do áp lực, thức khuya, thuốc hay đổi sinh hoạt là rất phổ biến. Chọn yếu tố hiện tại để app dự báo linh hoạt hơn:",
                        fontSize = 11.8.sp,
                        color = palette.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CycleCalculator.EXTERNAL_FACTORS.forEach { (emoji, label) ->
                            val selected = label in profile.cycleFactors
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val nextFactors = if (selected) {
                                        profile.cycleFactors - label
                                    } else {
                                        profile.cycleFactors + label
                                    }
                                    val optimistic = profile.copy(cycleFactors = nextFactors)
                                    profileState = optimistic
                                    container.cachedCycleProfile = optimistic
                                    scope.launch {
                                        container.api.performCyclePeriodAction(
                                            action = "update_factors",
                                            factors = nextFactors
                                        ).onSuccess(::applyCycleResponse)
                                    }
                                },
                                label = { Text("$emoji $label", fontSize = 11.5.sp) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Female Only: Period Self-Care & Comfort Hub (SOS to Boyfriend + Pad Timer + Warm Water + Cramp Relief Guide)
        if (canEditCycle) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0xFFF43F5E).copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Spa, contentDescription = null, tint = Color(0xFFF43F5E), modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Góc chăm sóc riêng cho bạn ngày đèn đỏ",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.2.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = prediction.dailyTipForHer,
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    // A. 1-Tap SOS / Comfort Signals to Boyfriend
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "💌 Nhắn $partnerNick chiều chuộng ngay (1 chạm)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF43F5E)
                        )
                        val sosOptions = listOf(
                            Triple(
                                "period_here",
                                "🩸 Em vừa đến tháng",
                                "$myNick vừa bắt đầu kỳ dâu 🩸" to "Em vừa đến tháng rồi, người hơi mệt xíu — nhớ thương và chiều em nha ❤️"
                            ),
                            Triple(
                                "cramps",
                                "😣 Đang đau bụng lắm",
                                "$myNick đang đau bụng kỳ kinh 😣" to "Bụng em đang âm ỉ đau lắm, anh dỗ em hoặc chuẩn bị đồ ấm giúp em nhé 🥺"
                            ),
                            Triple(
                                "craving",
                                "🧋 Thèm đồ ấm / ngọt",
                                "$myNick đang thèm đồ ấm 🧋🍫" to "Em đang thèm chút trà ấm hoặc đồ ngọt nho nhỏ quá 💕"
                            ),
                            Triple(
                                "need_hug",
                                "🤗 Cần ôm & dỗ dành",
                                "$myNick cần một cái ôm 🤗" to "Hôm nay em hơi nhạy cảm, chỉ cần anh ôm và nói lời dịu dàng thôi ❤️"
                            ),
                            Triple(
                                "rest_early",
                                "😴 Mệt đi nghỉ sớm",
                                "$myNick đi nằm nghỉ sớm 😴" to "Em hơi mệt nên nằm nghỉ trước một lát nha, lát khỏe hơn em nhắn anh ❤️"
                            ),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            sosOptions.forEach { (key, chipLabel, payloadPair) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF43F5E).copy(alpha = 0.13f))
                                        .clickable {
                                            scope.launch {
                                                container.api.sendCycleCare(
                                                    action = key,
                                                    title = payloadPair.first,
                                                    message = payloadPair.second
                                                ).onSuccess {
                                                    herSosMsg = "Đã gửi tín hiệu '$chipLabel' tới $partnerNick ❤️"
                                                }.onFailure {
                                                    herSosMsg = it.message
                                                }
                                            }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Text(chipLabel, fontSize = 11.8.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                }
                            }
                        }
                        if (herSosMsg != null) {
                            Text(herSosMsg!!, fontSize = 11.8.sp, color = Color(0xFFF43F5E), fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // B. Private Pad / Tampon / Cup Change Timer & Counter (ONLY notifies her phone!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.42f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Nhắc thay băng / cốc (chỉ riêng máy bạn)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = "${selfCare.padChanges} lần hôm nay",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF43F5E)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "Tắt", 3 to "3 giờ", 4 to "4 giờ", 6 to "6 giờ").forEach { (hrs, label) ->
                                val active = selfCare.intervalHours == hrs
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (active) palette.accent
                                            else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.65f)
                                        )
                                        .clickable { PeriodSelfCareReminder.setReminderIntervalHours(context, hrs) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else palette.textPrimary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val nextText = if (selfCare.intervalHours > 0 && selfCare.nextReminderAtMillis > System.currentTimeMillis()) {
                                "Nhắc tiếp lúc ${hhMmFmt.format(Date(selfCare.nextReminderAtMillis))} (tự nghỉ ban đêm)"
                            } else {
                                "Bật 3–4 giờ để tránh quên thay trong ngày đầu"
                            }
                            Text(
                                text = nextText,
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selfCare.padChanges > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = if (palette.isDark) 0.15f else 0.7f))
                                            .clickable {
                                                val snap = PeriodSelfCareReminder.decrementPadChanges(context, todayIso)
                                                pushTodaySelfCareToServer(snap.waterCups, snap.padChanges)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Giảm", tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF43F5E))
                                        .clickable {
                                            val snap = PeriodSelfCareReminder.recordPadChangedNow(context, todayIso)
                                            pushTodaySelfCareToServer(snap.waterCups, snap.padChanges)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("+ Vừa thay mới", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }

                    // C. Warm Water Tracker (250ml x 8 cups)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.42f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = "Nước ấm hôm nay: ${selfCare.waterCups}/8 cốc (${selfCare.waterCups * 250}ml)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Uống ấm đều giúp dịu co thắt bụng & giảm mệt mỏi",
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.7f))
                                    .clickable(enabled = selfCare.waterCups > 0) {
                                        val snap = PeriodSelfCareReminder.setWaterCups(context, selfCare.waterCups - 1, todayIso)
                                        pushTodaySelfCareToServer(snap.waterCups, snap.padChanges)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Bớt cốc", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF06B6D4))
                                    .clickable {
                                        val snap = PeriodSelfCareReminder.setWaterCups(context, selfCare.waterCups + 1, todayIso)
                                        pushTodaySelfCareToServer(snap.waterCups, snap.padChanges)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Thêm cốc nước ấm", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    // D. Expandable Cramp-Relief, Nutrition & Medical Red-Flag Guide
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.accent.copy(alpha = 0.12f))
                            .clickable { showReliefGuide = !showReliefGuide }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "📖 Bí kíp giảm đau bụng kinh nhanh & dấu hiệu cần lưu ý",
                                fontSize = 12.3.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showReliefGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = palette.accent
                            )
                        }
                        AnimatedVisibility(visible = showReliefGuide) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("🔥 Giảm đau tự nhiên trong 15 phút", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("• Chườm ấm 40–45°C vùng bụng dưới hoặc thắt lưng 15–20 phút giúp giãn cơ tử cung ngay.", fontSize = 11.5.sp, color = palette.textSecondary)
                                Text("• Nằm nghiêng co nhẹ hai gối (tư thế bào thai) hoặc tư thế em bé (Child's Pose) giảm áp lực lưng dưới.", fontSize = 11.5.sp, color = palette.textSecondary)
                                Text("• Day ấn nhẹ huyệt Tam Âm Giao (trên mắt cá chân trong khoảng 4 ngón tay khép lại) mỗi bên 2 phút.", fontSize = 11.5.sp, color = palette.textSecondary)
                                Text("🍲 Thực phẩm nên ưu tiên & hạn chế", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("• Nên dùng: Trà gừng mật ong ấm, cháo/súp nóng, socola đen ≥70%, chuối, cá hồi, thịt bò mềm, rau xanh đậm (bù sắt & magie).", fontSize = 11.5.sp, color = palette.textSecondary)
                                Text("• Hạn chế: Nước đá lạnh, cà phê đậm, trà sữa nhiều đá, đồ quá mặn hoặc cay gắt vì dễ tăng co thắt & giữ nước.", fontSize = 11.5.sp, color = palette.textSecondary)
                                Text("🩺 Khi nào cần đi khám bác sĩ?", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF43F5E))
                                Text("• Ra máu quá nhiều (ướt đẫm băng mỗi 1 giờ liên tiếp ≥2 giờ), kỳ kinh kéo dài >8 ngày, đau bụng dữ dội kèm sốt/choáng hoặc trễ kinh >14 ngày chưa rõ nguyên nhân.", fontSize = 11.5.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // 4. Male Partner Quick Care 1-tap buttons & Phase Care Guide + AI Cycle Assistant (ONLY visible for male partner!)
        if (!canEditCycle) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 22.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).background(Color(0xFFF43F5E).copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFF43F5E), modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lời nhắc dành cho bạn",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = prediction.partnerCareTip,
                                fontSize = 12.5.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Text("Gửi quan tâm nhanh (1 chạm)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                    val careActions = listOf(
                        Triple("tea", "🍵 Trà ấm", "Anh vừa nhắc em uống trà gừng ấm giữ bụng nhé ❤️"),
                        Triple("heatpack", "🔥 Túi chườm", "Đừng quên chườm ấm bụng cho đỡ đau nha em!"),
                        Triple("sweet", "🍫 Đồ ngọt", "Tối nay anh mua socola/đồ ngọt em thích nha 💕"),
                        Triple("hug", "🤗 Ôm em", "Thương em nhiều lắm, nghỉ ngơi nhé — luôn có anh ở đây!")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        careActions.forEach { (actionKey, label, message) ->
                            OutlinedButton(
                                shape = RoundedCornerShape(18.dp),
                                onClick = {
                                    scope.launch {
                                        container.api.sendCycleCare(actionKey, message)
                                            .onSuccess { careMsg = "Đã gửi thông báo quan tâm tới $partnerNick!" }
                                            .onFailure { careMsg = it.message }
                                    }
                                }
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (careMsg != null) {
                        Text(careMsg!!, fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.Medium)
                    }
                }
            }

            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            ) {
                val guide = prediction.careGuide
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cẩm nang chăm sóc • ${prediction.phase.titleVi}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = palette.textPrimary
                    )
                    Text("✅ Nên làm", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0E9F6E))
                    guide.doList.forEach { item ->
                        Text("• $item", fontSize = 12.sp, color = palette.textSecondary)
                    }
                    Text("🚫 Nên tránh", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF43F5E))
                    guide.dontList.forEach { item ->
                        Text("• $item", fontSize = 12.sp, color = palette.textSecondary)
                    }
                    Text("🍵 Gợi ý đồ ăn & thức uống", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        guide.foodTips.forEach { food ->
                            Box(
                                modifier = Modifier
                                    .background(palette.accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(food, fontSize = 11.5.sp, color = palette.textPrimary)
                            }
                        }
                    }
                    if (guide.checklistItems.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text("📋 Checklist quan tâm", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        guide.checklistItems.forEach { task ->
                            val checked = checklistState[task] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { checklistState[task] = !checked }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (checked) Color(0xFF10B981) else palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(task, fontSize = 12.5.sp, color = if (checked) palette.textSecondary else palette.textPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "🤖 Trợ lý AI phân tích & tư vấn",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Text(
                        text = "Hỏi AI để nhận gợi ý ăn uống, cách an ủi và chăm sóc theo đúng chu kỳ hiện tại của $partnerNick.",
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )

                    fun askAi(q: String) {
                        val trimmed = q.trim()
                        if (trimmed.isEmpty() || aiBusy) return
                        aiMessages.add(true to trimmed)
                        aiDraft = ""
                        aiBusy = true
                        scope.launch {
                            container.api.askCycleAi(trimmed)
                                .onSuccess { resp ->
                                    aiMessages.add(false to resp.reply)
                                }
                                .onFailure { err ->
                                    aiMessages.add(false to (err.message ?: "Không kết nối được trợ lý AI lúc này."))
                                }
                            aiBusy = false
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Phân tích kỳ này",
                            "Nên ăn uống gì?",
                            "An ủi em thế nào?",
                            "Sao kỳ này trễ?",
                            "Chuẩn bị gì sắp tới?",
                        ).forEach { chip ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.accent.copy(alpha = 0.14f))
                                    .clickable(enabled = !aiBusy) { askAi(chip) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(chip, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                            }
                        }
                    }

                    if (aiMessages.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            aiMessages.forEach { (isUser, msgText) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 260.dp)
                                            .background(
                                                if (isUser) palette.accent else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.78f),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = msgText,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = if (isUser) Color.White else palette.textPrimary
                                        )
                                    }
                                }
                            }
                            if (aiBusy) {
                                Text("AI đang phân tích chu kỳ...", fontSize = 11.5.sp, color = palette.accent)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = aiDraft,
                            onValueChange = { aiDraft = it },
                            placeholder = { Text("Hỏi AI cách chăm sóc...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        Button(
                            onClick = { askAi(aiDraft) },
                            enabled = !aiBusy && aiDraft.isNotBlank(),
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gửi", modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "Lưu ý: Gợi ý AI chỉ mang tính tham khảo chăm sóc, không thay thế tư vấn bác sĩ.",
                        fontSize = 10.sp,
                        color = palette.textSecondary.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // 5. Interactive 120Hz Monthly Calendar (Memoized grid + clear Actual vs Predicted Period distinction!)
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước")
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { month = YearMonth.now() }
                    ) {
                        Text("Tháng ${month.monthValue}, ${month.year}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                        Text(
                            text = if (canEditCycle) "Chạm vào ngày bất kỳ để ghi nhật ký / đánh dấu kỳ" else "Chạm vào từng ngày để xem",
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach { d ->
                        Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))

                calendarRows.forEach { rowCells ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowCells.forEach { cell ->
                            if (cell == null) {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val bg = when (cell.kind) {
                                    CycleDayKind.ACTUAL_PERIOD -> Color(0xFFF43F5E)
                                    CycleDayKind.PREDICTED_PERIOD -> Color(0xFFF43F5E).copy(alpha = 0.16f)
                                    CycleDayKind.SPOTTING -> Color(0xFFFB7185).copy(alpha = 0.25f)
                                    CycleDayKind.OVULATION -> Color(0xFF06B6D4)
                                    CycleDayKind.FERTILE -> Color(0xFF10B981).copy(alpha = 0.24f)
                                    CycleDayKind.PMS -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                    CycleDayKind.NORMAL -> Color.Transparent
                                }
                                val fg = when (cell.kind) {
                                    CycleDayKind.ACTUAL_PERIOD, CycleDayKind.OVULATION -> Color.White
                                    else -> palette.textPrimary
                                }
                                val ringModifier = when {
                                    cell.isToday -> Modifier.border(1.8.dp, palette.accent, CircleShape)
                                    cell.kind == CycleDayKind.PREDICTED_PERIOD ->
                                        Modifier.border(1.2.dp, Color(0xFFF43F5E).copy(alpha = 0.72f), CircleShape)
                                    else -> Modifier
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .background(bg, CircleShape)
                                        .then(ringModifier)
                                        .clip(CircleShape)
                                        .clickable { inspectedDate = cell.date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = cell.day.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (cell.isToday || cell.kind != CycleDayKind.NORMAL) FontWeight.Bold else FontWeight.Normal,
                                            color = fg
                                        )
                                        if (cell.log != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(if (fg == Color.White) Color.White else palette.accent, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LegendDot(Color(0xFFF43F5E), "Kỳ thực tế")
                    LegendOutlineDot(Color(0xFFF43F5E), "Dự kiến")
                    LegendDot(Color(0xFF10B981), "Dễ thụ thai")
                    LegendDot(Color(0xFF06B6D4), "Rụng trứng")
                    LegendDot(Color(0xFFF59E0B), "PMS")
                }
            }
        }

        // 6. Quick Today Symptom, Flow & Cramp Logger (Female only — Upserted cleanly!)
        if (canEditCycle) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ghi nhận nhanh hôm nay (${today.format(ddMmFmt)})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.textPrimary
                        )
                        if (todayLog != null) {
                            Text("Đã ghi hôm nay ✓", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF10B981))
                        }
                    }

                    Text("Lượng kinh hôm nay:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            0 to "Không",
                            1 to "Máu báo",
                            2 to "Ít",
                            3 to "Vừa",
                            4 to "Nhiều",
                            5 to "Rất nhiều",
                        ).forEach { (lv, lbl) ->
                            FilterChip(
                                selected = quickFlow == lv,
                                onClick = { quickFlow = lv },
                                label = { Text(lbl, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Text("Mức đau bụng:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            0 to "Không đau",
                            1 to "Nhẹ",
                            2 to "Vừa",
                            3 to "Đau nhiều",
                        ).forEach { (lv, lbl) ->
                            FilterChip(
                                selected = quickPain == lv,
                                onClick = { quickPain = lv },
                                label = { Text(lbl, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Text("Triệu chứng cơ thể:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PHYSICAL_SYMPTOM_OPTIONS.forEach { s ->
                            val active = s in selectedSymptoms
                            FilterChip(
                                selected = active,
                                onClick = { if (active) selectedSymptoms.remove(s) else selectedSymptoms.add(s) },
                                label = { Text(s, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Text("Tâm trạng:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        MOOD_TAG_OPTIONS.forEach { m ->
                            val active = m in selectedMoods
                            FilterChip(
                                selected = active,
                                onClick = { if (active) selectedMoods.remove(m) else selectedMoods.add(m) },
                                label = { Text(m, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                container.api.addCycleLog(
                                    logDate = todayIso,
                                    flowLevel = quickFlow,
                                    painLevel = quickPain,
                                    symptoms = selectedSymptoms.toList(),
                                    moodTags = selectedMoods.toList(),
                                    factors = profile.cycleFactors,
                                    waterCups = selfCare.waterCups,
                                    padChanges = selfCare.padChanges,
                                    note = todayLog?.note.orEmpty(),
                                    autoStartPeriod = true,
                                ).onSuccess { res ->
                                    if (res.autoStartedPeriod && res.profile != null) {
                                        profileState = res.profile
                                        periods = res.periods
                                        container.cachedCycleProfile = res.profile
                                        container.cachedCyclePeriods = res.periods
                                        container.appScope.launch {
                                            container.sessionStore.saveCycleData(res.profile, res.periods)
                                            WidgetStore.refreshCycleWidgetOnly(context)
                                        }
                                        savedMsg = "Đã lưu nhật ký & tự động bắt đầu kỳ kinh mới hôm nay!"
                                    } else {
                                        savedMsg = "Đã lưu nhật ký hôm nay!"
                                    }
                                    val updated = listOf(res.item) + logs.filterNot { it.logDate == todayIso }
                                    logs = updated.sortedByDescending { it.logDate }
                                    container.cachedCycleLogs = logs
                                }.onFailure { savedMsg = it.message }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text("Lưu nhật ký hôm nay", fontWeight = FontWeight.Bold)
                    }
                    if (savedMsg != null) {
                        Text(savedMsg!!, fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // 7. Cycle Stats, Irregularity Analysis & Recorded Period Episodes
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Thống kê & lịch sử các kỳ kinh", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.textPrimary)
                    Box(
                        modifier = Modifier
                            .background(palette.accent.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(prediction.regularityLabelVi, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("Chu kỳ TB", "${profile.cycleLength} ngày", Modifier.weight(1f))
                    StatMiniBox("Dao động", "±${prediction.variationDays} ngày", Modifier.weight(1f))
                    StatMiniBox("Hành kinh", "${profile.periodLength} ngày", Modifier.weight(1f))
                }

                if (periods.isNotEmpty()) {
                    Text("Các kỳ kinh đã ghi nhận:", fontSize = 12.2.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                    periods.take(6).forEach { ep ->
                        val startFmt = CycleCalculator.parseDateOrNull(ep.startDate)?.format(ddMmYyyyFmt) ?: ep.startDate
                        val endFmt = CycleCalculator.parseDateOrNull(ep.endDate)?.format(ddMmYyyyFmt)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.36f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (endFmt != null) "$startFmt – $endFmt" else "$startFmt – Đang diễn ra",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                val metaParts = buildList {
                                    if (ep.periodLengthDays > 0) add("Kéo dài ${ep.periodLengthDays} ngày")
                                    if (ep.cycleLengthDays in 18..60) add("Chu kỳ ${ep.cycleLengthDays} ngày")
                                    if (ep.factors.isNotEmpty()) add(ep.factors.take(2).joinToString(", "))
                                }
                                if (metaParts.isNotEmpty()) {
                                    Text(
                                        text = metaParts.joinToString(" • "),
                                        fontSize = 11.2.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (canEditCycle && periods.size > 1) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            container.api.performCyclePeriodAction(
                                                action = "delete_period",
                                                periodId = ep.id
                                            ).onSuccess { resp ->
                                                applyCycleResponse(resp)
                                                statusBannerMsg = "Đã xóa kỳ kinh $startFmt"
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Xóa kỳ kinh này",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (topSymptoms.isNotEmpty() && (canEditCycle || profile.shareSymptoms)) {
                    Text("Triệu chứng & tâm trạng thường gặp:", fontSize = 12.sp, color = palette.textSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topSymptoms.forEach { (sym, count) ->
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFF43F5E).copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("$sym ($count)", fontSize = 11.5.sp, color = palette.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // 8. Daily Symptom Log History (Respects Clue-Connect privacy setting!)
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (canEditCycle) "Nhật ký chi tiết theo ngày" else "Nhật ký gần đây của $partnerNick",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.textPrimary
                )
                if (!canEditCycle && !profile.shareSymptoms) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.accent.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$partnerNick đang bật chế độ riêng tư — chỉ hiển thị giai đoạn chu kỳ & ngày dự kiến.",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    if (!canEditCycle) {
                        Text(
                            text = "Chế độ chỉ xem — chỉ bạn nữ mới có thể cập nhật ngày đến tháng và triệu chứng.",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    if (logs.isEmpty()) {
                        Text("Chưa có nhật ký ngày nào được ghi nhận.", fontSize = 13.sp, color = palette.textSecondary)
                    } else {
                        logs.take(12).forEach { log ->
                            val flowLabel = if (log.flowLevel > 0) CycleCalculator.flowLabelVi(log.flowLevel) else ""
                            val painLabel = if (log.painLevel > 0) CycleCalculator.painLabelVi(log.painLevel) else ""
                            val allTags = (log.symptoms + log.moodTags).distinct()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.36f))
                                    .clickable {
                                        CycleCalculator.parseDateOrNull(log.logDate)?.let { inspectedDate = it }
                                    }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.logDate, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.accent)
                                    val rightBadges = buildList {
                                        if (flowLabel.isNotBlank()) add("Kinh: $flowLabel")
                                        if (painLabel.isNotBlank()) add(painLabel)
                                        if (log.waterCups > 0) add("💧${log.waterCups}")
                                    }
                                    if (rightBadges.isNotEmpty()) {
                                        Text(
                                            text = rightBadges.joinToString(" • "),
                                            fontSize = 11.sp,
                                            color = Color(0xFFF43F5E),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (allTags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        allTags.forEach { sym ->
                                            Box(
                                                modifier = Modifier
                                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.50f), RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(sym, fontSize = 11.sp, color = palette.textPrimary)
                                            }
                                        }
                                    }
                                }
                                if (log.note.isNotBlank()) {
                                    Text(log.note, fontSize = 12.sp, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== DIALOG 1: START PERIOD (1-Tap Today / Yesterday / Custom Date + Factors) ====================
    if (canEditCycle && showStartPeriodDialog) {
        var pickedStart by remember {
            mutableStateOf(if (prediction.isCurrentlyBleeding) profile.lastPeriodStart.take(10) else todayIso)
        }
        val dialogFactors = remember { mutableStateListOf<String>().apply { addAll(profile.cycleFactors) } }
        var periodNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showStartPeriodDialog = false },
            title = {
                Text(
                    text = if (prediction.isCurrentlyBleeding) "Chỉnh ngày bắt đầu kỳ kinh" else "🩸 Bắt đầu đến tháng",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Chọn nhanh ngày bắt đầu ra kinh:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            today to "Hôm nay\n(${today.format(ddMmFmt)})",
                            today.minusDays(1) to "Hôm qua\n(${today.minusDays(1).format(ddMmFmt)})",
                            today.minusDays(2) to "Hôm kia\n(${today.minusDays(2).format(ddMmFmt)})",
                        ).forEach { (d, label) ->
                            val dIso = d.toString()
                            val active = pickedStart == dIso
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) Color(0xFFF43F5E) else palette.accent.copy(alpha = 0.12f))
                                    .clickable { pickedStart = dIso }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else palette.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    DateStepperRow(
                        label = "Ngày đầu kỳ (YYYY-MM-DD)",
                        dateIso = pickedStart,
                        onDateChange = { pickedStart = it }
                    )

                    Text("Yếu tố ảnh hưởng kỳ này (nếu có):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CycleCalculator.EXTERNAL_FACTORS.forEach { (emoji, fac) ->
                            val sel = fac in dialogFactors
                            FilterChip(
                                selected = sel,
                                onClick = { if (sel) dialogFactors.remove(fac) else dialogFactors.add(fac) },
                                label = { Text("$emoji $fac", fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = periodNote,
                        onValueChange = { periodNote = it },
                        label = { Text("Ghi chú kỳ này (tuỳ chọn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        actionBusy = true
                        scope.launch {
                            container.api.performCyclePeriodAction(
                                action = "start_period",
                                date = pickedStart,
                                factors = dialogFactors.toList(),
                                note = periodNote.trim(),
                            ).onSuccess { resp ->
                                applyCycleResponse(resp)
                                showStartPeriodDialog = false
                                statusBannerMsg = "Đã cập nhật bắt đầu kỳ kinh ($pickedStart)!"
                            }.onFailure {
                                statusBannerMsg = it.message
                            }
                            actionBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Text("Xác nhận", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartPeriodDialog = false }) { Text("Hủy") }
            }
        )
    }

    // ==================== DIALOG 2: END PERIOD ("✨ Đã sạch kinh") ====================
    if (canEditCycle && showEndPeriodDialog) {
        val minStart = CycleCalculator.parseDate(profile.lastPeriodStart)
        val defaultLastBleed = if (today.isAfter(minStart)) today.minusDays(1) else today
        var pickedEnd by remember { mutableStateOf(defaultLastBleed.toString()) }

        AlertDialog(
            onDismissRequest = { showEndPeriodDialog = false },
            title = { Text("✨ Xác nhận đã sạch kinh", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Chọn ngày cuối cùng còn ra kinh (app sẽ tự tắt nhắc thay băng và tính lại độ dài kỳ kinh chính xác):",
                        fontSize = 12.5.sp,
                        color = palette.textSecondary
                    )
                    val endPresets = buildList {
                        if (!today.minusDays(1).isBefore(minStart)) {
                            add(today.minusDays(1) to "Sạch từ hôm nay (kết thúc hôm qua ${today.minusDays(1).format(ddMmFmt)})")
                        }
                        add(today to "Vừa hết trong hôm nay (${today.format(ddMmFmt)})")
                        if (!today.minusDays(2).isBefore(minStart)) {
                            add(today.minusDays(2) to "Đã sạch từ hôm qua (kết thúc ${today.minusDays(2).format(ddMmFmt)})")
                        }
                    }
                    endPresets.forEach { (d, label) ->
                        val dIso = d.toString()
                        val active = pickedEnd == dIso
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) Color(0xFF10B981) else Color(0xFF10B981).copy(alpha = 0.12f))
                                .clickable { pickedEnd = dIso }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else palette.textPrimary
                            )
                        }
                    }

                    DateStepperRow(
                        label = "Ngày cuối kỳ kinh (YYYY-MM-DD)",
                        dateIso = pickedEnd,
                        onDateChange = { cand ->
                            val parsed = CycleCalculator.parseDateOrNull(cand)
                            pickedEnd = if (parsed != null && parsed.isBefore(minStart)) minStart.toString() else cand
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        actionBusy = true
                        scope.launch {
                            container.api.performCyclePeriodAction(
                                action = "end_period",
                                date = pickedEnd,
                            ).onSuccess { resp ->
                                PeriodSelfCareReminder.stopWhenPeriodEnded(context)
                                applyCycleResponse(resp)
                                showEndPeriodDialog = false
                                statusBannerMsg = "Đã lưu kết thúc kỳ kinh ($pickedEnd) ✨"
                            }.onFailure {
                                statusBannerMsg = it.message
                            }
                            actionBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text("Lưu sạch kinh", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndPeriodDialog = false }) { Text("Hủy") }
            }
        )
    }

    // ==================== DIALOG 3: UPDATE UPCOMING PERIOD STATUS (Solves "tình trạng đến tháng tới không thể cập nhật") ====================
    if (canEditCycle && showUpcomingDialog) {
        val baseExpected = maxOf(today, prediction.nextPeriodStart)
        var targetExpected by remember { mutableStateOf(baseExpected.toString()) }
        var irregularToggle by remember { mutableStateOf(profile.irregularMode) }
        val upcomingFactors = remember { mutableStateListOf<String>().apply { addAll(profile.cycleFactors) } }

        AlertDialog(
            onDismissRequest = { showUpcomingDialog = false },
            title = { Text("📅 Cập nhật tình trạng kỳ tới", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Khi cơ thể có dấu hiệu đến sớm hoặc bị trễ do stress / sinh hoạt, bạn có thể điều chỉnh ngay ngày dự kiến kỳ tới:",
                        fontSize = 12.2.sp,
                        color = palette.textSecondary
                    )

                    Text("Chọn nhanh tình trạng:", fontSize = 12.3.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickShifts = listOf(
                            today.plusDays(1) to "⚡ Sắp đến (ngày mai)",
                            today.plusDays(2) to "⚡ Khoảng 2 ngày nữa",
                            baseExpected.plusDays(2) to "⏳ Trễ / Dời +2 ngày",
                            baseExpected.plusDays(4) to "⏳ Dời +4 ngày",
                            baseExpected.plusDays(7) to "⏳ Dời +7 ngày",
                        )
                        quickShifts.forEach { (candDate, label) ->
                            val iso = candDate.toString()
                            val active = targetExpected == iso
                            FilterChip(
                                selected = active,
                                onClick = { targetExpected = iso },
                                label = { Text(label, fontSize = 11.3.sp) }
                            )
                        }
                    }

                    DateStepperRow(
                        label = "Ngày dự kiến kỳ tới (YYYY-MM-DD)",
                        dateIso = targetExpected,
                        onDateChange = { targetExpected = it }
                    )

                    if (prediction.hasManualUpcomingOverride) {
                        TextButton(
                            onClick = {
                                actionBusy = true
                                scope.launch {
                                    container.api.performCyclePeriodAction(
                                        action = "update_upcoming",
                                        expectedDate = "",
                                        factors = upcomingFactors.toList(),
                                        irregularMode = irregularToggle,
                                    ).onSuccess { resp ->
                                        applyCycleResponse(resp)
                                        showUpcomingDialog = false
                                        statusBannerMsg = "Đã đặt lại theo ngày dự báo tự động (${prediction.autoNextPeriodStart})!"
                                    }.onFailure { statusBannerMsg = it.message }
                                    actionBusy = false
                                }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = "🔄 Đặt lại dự báo tự động (${prediction.autoNextPeriodStart.format(ddMmYyyyFmt)})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Chế độ chu kỳ không đều", fontSize = 12.8.sp, fontWeight = FontWeight.SemiBold)
                            Text("Hiển thị khung dao động ±${prediction.variationDays} ngày linh hoạt", fontSize = 11.sp, color = palette.textSecondary)
                        }
                        Switch(checked = irregularToggle, onCheckedChange = { irregularToggle = it })
                    }

                    Text("Nguyên nhân làm kỳ này thay đổi:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CycleCalculator.EXTERNAL_FACTORS.forEach { (emoji, fac) ->
                            val sel = fac in upcomingFactors
                            FilterChip(
                                selected = sel,
                                onClick = { if (sel) upcomingFactors.remove(fac) else upcomingFactors.add(fac) },
                                label = { Text("$emoji $fac", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        actionBusy = true
                        scope.launch {
                            container.api.performCyclePeriodAction(
                                action = "update_upcoming",
                                expectedDate = targetExpected,
                                factors = upcomingFactors.toList(),
                                irregularMode = irregularToggle,
                            ).onSuccess { resp ->
                                applyCycleResponse(resp)
                                showUpcomingDialog = false
                                statusBannerMsg = "Đã cập nhật dự kiến kỳ tới: $targetExpected!"
                            }.onFailure {
                                statusBannerMsg = it.message
                            }
                            actionBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Lưu cập nhật", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpcomingDialog = false }) { Text("Hủy") }
            }
        )
    }

    // ==================== DIALOG 4: PER-DAY CALENDAR INSPECT & LOG UPSERT ====================
    inspectedDate?.let { d ->
        val dIso = d.toString()
        val existingLog = logsByDate[dIso]
        var flow by remember(d) { mutableIntStateOf(existingLog?.flowLevel ?: 0) }
        var painLevel by remember(d) { mutableIntStateOf(existingLog?.painLevel ?: 0) }
        val daySymptoms = remember(d) { mutableStateListOf<String>().apply { existingLog?.symptoms?.let(::addAll) } }
        val dayMoods = remember(d) { mutableStateListOf<String>().apply { existingLog?.moodTags?.let(::addAll) } }
        var note by remember(d) { mutableStateOf(existingLog?.note.orEmpty()) }

        AlertDialog(
            onDismissRequest = { inspectedDate = null },
            title = { Text("Ngày ${d.format(ddMmYyyyFmt)}", fontWeight = FontWeight.Bold) },
            text = {
                if (!canEditCycle) {
                    if (!profile.shareSymptoms) {
                        Text("$partnerNick đang bật chế độ riêng tư cho triệu chứng chi tiết ngày này.")
                    } else if (existingLog == null) {
                        val kind = CycleCalculator.dayKind(d, profile, periods, logs, today)
                        val kindDesc = when (kind) {
                            CycleDayKind.ACTUAL_PERIOD -> "Ngày trong kỳ kinh thực tế của $partnerNick."
                            CycleDayKind.PREDICTED_PERIOD -> "Ngày dự kiến kỳ kinh tiếp theo (±${prediction.variationDays} ngày)."
                            CycleDayKind.OVULATION -> "Ngày rụng trứng."
                            CycleDayKind.FERTILE -> "Khung ngày dễ thụ thai."
                            CycleDayKind.PMS -> "Giai đoạn tiền kinh nguyệt (PMS)."
                            else -> "Chưa có triệu chứng nào được ghi nhận trong ngày này."
                        }
                        Text(kindDesc)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (existingLog.flowLevel > 0) {
                                Text("• Lượng kinh: ${CycleCalculator.flowLabelVi(existingLog.flowLevel)}", fontSize = 13.sp)
                            }
                            if (existingLog.painLevel > 0) {
                                Text("• Đau bụng: ${CycleCalculator.painLabelVi(existingLog.painLevel)}", fontSize = 13.sp)
                            }
                            val tags = (existingLog.symptoms + existingLog.moodTags).distinct()
                            if (tags.isNotEmpty()) Text("• Ghi nhận: ${tags.joinToString(", ")}", fontSize = 13.sp)
                            if (existingLog.note.isNotBlank()) Text("• Ghi chú: ${existingLog.note}", fontSize = 13.sp)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Direct 1-tap shortcuts to mark this exact calendar date for period/phases!
                        if (!d.isAfter(today)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            container.api.performCyclePeriodAction(action = "start_period", date = dIso)
                                                .onSuccess { resp ->
                                                    applyCycleResponse(resp)
                                                    inspectedDate = null
                                                    statusBannerMsg = "Đã đặt $dIso là ngày bắt đầu kỳ kinh!"
                                                }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Text("🩸 Đầu kỳ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            container.api.performCyclePeriodAction(action = "end_period", date = dIso)
                                                .onSuccess { resp ->
                                                    PeriodSelfCareReminder.stopWhenPeriodEnded(context)
                                                    applyCycleResponse(resp)
                                                    inspectedDate = null
                                                    statusBannerMsg = "Đã đặt $dIso là ngày cuối kỳ kinh!"
                                                }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Text("✨ Cuối kỳ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        container.api.performCyclePeriodAction(action = "update_upcoming", expectedDate = dIso)
                                            .onSuccess { resp ->
                                                applyCycleResponse(resp)
                                                inspectedDate = null
                                                statusBannerMsg = "Đã dời ngày dự kiến kỳ tới sang $dIso!"
                                            }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("📅 Đặt $dIso làm ngày dự kiến kỳ tới", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val nextOv = profile.phaseOverrides.copy(ovulationDate = dIso)
                                        container.api.performCyclePeriodAction(action = "update_phases", phaseOverrides = nextOv)
                                            .onSuccess { resp ->
                                                applyCycleResponse(resp)
                                                inspectedDate = null
                                                statusBannerMsg = "Đã cập nhật ngày rụng trứng: $dIso!"
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text("💧 Rụng trứng", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val nextOv = profile.phaseOverrides.copy(pmsStart = dIso)
                                        container.api.performCyclePeriodAction(action = "update_phases", phaseOverrides = nextOv)
                                            .onSuccess { resp ->
                                                applyCycleResponse(resp)
                                                inspectedDate = null
                                                statusBannerMsg = "Đã cập nhật bắt đầu PMS: $dIso!"
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text("⚡ Bắt đầu PMS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text("Lượng kinh:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                0 to "Không",
                                1 to "Máu báo",
                                2 to "Ít",
                                3 to "Vừa",
                                4 to "Nhiều",
                                5 to "Rất nhiều",
                            ).forEach { (lv, lbl) ->
                                FilterChip(selected = flow == lv, onClick = { flow = lv }, label = { Text(lbl, fontSize = 11.sp) })
                            }
                        }
                        Text("Mức đau bụng:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Không đau", 1 to "Nhẹ", 2 to "Vừa", 3 to "Đau nhiều").forEach { (lv, lbl) ->
                                FilterChip(selected = painLevel == lv, onClick = { painLevel = lv }, label = { Text(lbl, fontSize = 11.sp) })
                            }
                        }
                        Text("Triệu chứng cơ thể:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PHYSICAL_SYMPTOM_OPTIONS.forEach { s ->
                                val active = s in daySymptoms
                                FilterChip(
                                    selected = active,
                                    onClick = { if (active) daySymptoms.remove(s) else daySymptoms.add(s) },
                                    label = { Text(s, fontSize = 11.sp) }
                                )
                            }
                        }
                        Text("Tâm trạng:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MOOD_TAG_OPTIONS.forEach { m ->
                                val active = m in dayMoods
                                FilterChip(
                                    selected = active,
                                    onClick = { if (active) dayMoods.remove(m) else dayMoods.add(m) },
                                    label = { Text(m, fontSize = 11.sp) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Ghi chú thêm") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (canEditCycle) {
                    TextButton(onClick = {
                        scope.launch {
                            container.api.addCycleLog(
                                logDate = dIso,
                                flowLevel = flow,
                                painLevel = painLevel,
                                symptoms = daySymptoms.toList(),
                                moodTags = dayMoods.toList(),
                                factors = profile.cycleFactors,
                                note = note.trim(),
                                autoStartPeriod = !d.isAfter(today),
                            ).onSuccess { res ->
                                if (res.autoStartedPeriod && res.profile != null) {
                                    profileState = res.profile
                                    periods = res.periods
                                    container.cachedCycleProfile = res.profile
                                    container.cachedCyclePeriods = res.periods
                                    container.appScope.launch {
                                        container.sessionStore.saveCycleData(res.profile, res.periods)
                                        WidgetStore.refreshCycleWidgetOnly(context)
                                    }
                                }
                                val updated = listOf(res.item) + logs.filterNot { it.logDate == dIso }
                                logs = updated.sortedByDescending { it.logDate }
                                container.cachedCycleLogs = logs
                                savedMsg = "Đã lưu chi tiết ngày $dIso!"
                                inspectedDate = null
                            }.onFailure { savedMsg = it.message }
                        }
                    }) { Text("Lưu", fontWeight = FontWeight.Bold) }
                } else {
                    TextButton(onClick = { inspectedDate = null }) { Text("Đóng") }
                }
            },
            dismissButton = if (canEditCycle) {
                { TextButton(onClick = { inspectedDate = null }) { Text("Hủy") } }
            } else null
        )
    }

    // ==================== DIALOG 6: MULTI-PHASE CYCLE EDITOR (Leave untouched phases at DEFAULT!) ====================
    if (canEditCycle && showPhasesDialog) {
        val initialOv = profile.phaseOverrides
        var editCurrentPhase by remember { mutableStateOf(initialOv.currentPhase) }
        var editMenstrualStage by remember { mutableStateOf(initialOv.menstrualStage) }
        var editBleedingNow by remember { mutableStateOf(prediction.isCurrentlyBleeding) }
        var editPeriodStart by remember { mutableStateOf(profile.lastPeriodStart.take(10)) }
        var editPeriodEnd by remember { mutableStateOf(profile.lastPeriodEnd.take(10)) }

        var editFollicularStart by remember { mutableStateOf(initialOv.follicularStart) }
        var editFertileStart by remember { mutableStateOf(initialOv.fertileStart) }
        var editFertileEnd by remember { mutableStateOf(initialOv.fertileEnd) }
        var editOvulationDate by remember { mutableStateOf(initialOv.ovulationDate) }
        var editOvulationSignal by remember { mutableStateOf(initialOv.ovulationSignal) }
        var editLutealStart by remember { mutableStateOf(initialOv.lutealStart) }
        var editPmsStart by remember { mutableStateOf(initialOv.pmsStart) }
        var editUpcomingDate by remember { mutableStateOf(profile.expectedNextOverride) }

        val expandedSet = remember {
            mutableStateMapOf<String, Boolean>().apply {
                if (initialPhaseFocusKey.isNotBlank()) put(initialPhaseFocusKey, true)
            }
        }

        AlertDialog(
            onDismissRequest = { showPhasesDialog = false },
            title = { Text("🗓️ Cập nhật các giai đoạn chu kỳ", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Bạn có thể sửa 1 hoặc nhiều giai đoạn cùng lúc. Mục nào không chỉnh sẽ giữ nguyên mặc định tự động.",
                        fontSize = 11.8.sp,
                        color = palette.textSecondary
                    )

                    // Optional: override which phase she is in RIGHT NOW (empty = automatic default)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.accent.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Giai đoạn hiện tại hôm nay:", fontSize = 12.2.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                "" to "Mặc định",
                                "MENSTRUAL" to "🩸 Đèn đỏ",
                                "FOLLICULAR" to "🌱 Nang trứng",
                                "FERTILE" to "💚 Dễ thụ thai",
                                "OVULATION" to "💧 Rụng trứng",
                                "LUTEAL" to "🌙 Hoàng thể",
                                "PMS" to "⚡ PMS",
                            ).forEach { (key, lbl) ->
                                FilterChip(
                                    selected = editCurrentPhase == key,
                                    onClick = { editCurrentPhase = key },
                                    label = { Text(lbl, fontSize = 10.8.sp) }
                                )
                            }
                        }
                    }

                    // 1. Menstrual Period & Bleeding Sub-Stage
                    PhaseAccordionCard(
                        title = "🩸 Kỳ hành kinh",
                        summary = if (editBleedingNow) "Đang diễn ra từ $editPeriodStart" else "$editPeriodStart – ${editPeriodEnd.ifBlank { "chưa đặt ngày kết thúc" }}",
                        isCustom = editMenstrualStage.isNotBlank(),
                        expanded = expandedSet["MENSTRUAL"] == true,
                        onToggle = { expandedSet["MENSTRUAL"] = !(expandedSet["MENSTRUAL"] ?: false) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hiện đang hành kinh", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = editBleedingNow,
                                onCheckedChange = { active ->
                                    editBleedingNow = active
                                    if (active) editPeriodEnd = ""
                                    else if (editPeriodEnd.isBlank()) editPeriodEnd = todayIso
                                }
                            )
                        }
                        DateStepperRow("Ngày bắt đầu kỳ", editPeriodStart) { editPeriodStart = it }
                        if (!editBleedingNow) {
                            DateStepperRow("Ngày cuối kỳ kinh", editPeriodEnd.ifBlank { todayIso }) { editPeriodEnd = it }
                        }
                        Text("Diễn biến trong kỳ (tùy chọn):", fontSize = 11.8.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = editMenstrualStage.isBlank(),
                                onClick = { editMenstrualStage = "" },
                                label = { Text("Mặc định", fontSize = 10.8.sp) }
                            )
                            CycleCalculator.MENSTRUAL_STAGES.forEach { (k, label, _) ->
                                FilterChip(
                                    selected = editMenstrualStage == k,
                                    onClick = { editMenstrualStage = k },
                                    label = { Text(label, fontSize = 10.8.sp) }
                                )
                            }
                        }
                    }

                    // 2. Follicular Phase
                    PhaseAccordionCard(
                        title = "🌱 Giai đoạn nang trứng",
                        summary = if (editFollicularStart.isNotBlank()) "Bắt đầu: $editFollicularStart" else "Mặc định: ${prediction.autoFollicularStart.format(ddMmFmt)}",
                        isCustom = editFollicularStart.isNotBlank(),
                        expanded = expandedSet["FOLLICULAR"] == true,
                        onToggle = { expandedSet["FOLLICULAR"] = !(expandedSet["FOLLICULAR"] ?: false) }
                    ) {
                        OptionalPhaseDatePicker(
                            label = "Ngày bắt đầu nang trứng",
                            value = editFollicularStart,
                            defaultDate = prediction.autoFollicularStart,
                            onChange = { editFollicularStart = it }
                        )
                    }

                    // 3. Fertile Window
                    PhaseAccordionCard(
                        title = "💚 Cửa sổ dễ thụ thai",
                        summary = if (editFertileStart.isNotBlank() || editFertileEnd.isNotBlank()) {
                            "${editFertileStart.ifBlank { prediction.autoFertileStart.toString() }} – ${editFertileEnd.ifBlank { prediction.autoFertileEnd.toString() }}"
                        } else {
                            "Mặc định: ${prediction.autoFertileStart.format(ddMmFmt)} – ${prediction.autoFertileEnd.format(ddMmFmt)}"
                        },
                        isCustom = editFertileStart.isNotBlank() || editFertileEnd.isNotBlank(),
                        expanded = expandedSet["FERTILE"] == true,
                        onToggle = { expandedSet["FERTILE"] = !(expandedSet["FERTILE"] ?: false) }
                    ) {
                        OptionalPhaseDatePicker(
                            label = "Ngày bắt đầu dễ thụ thai",
                            value = editFertileStart,
                            defaultDate = prediction.autoFertileStart,
                            onChange = { editFertileStart = it }
                        )
                        OptionalPhaseDatePicker(
                            label = "Ngày kết thúc dễ thụ thai",
                            value = editFertileEnd,
                            defaultDate = prediction.autoFertileEnd,
                            onChange = { editFertileEnd = it }
                        )
                    }

                    // 4. Ovulation Day
                    PhaseAccordionCard(
                        title = "💧 Ngày rụng trứng",
                        summary = if (editOvulationDate.isNotBlank()) "Đã chọn: $editOvulationDate" else "Mặc định: ${prediction.autoOvulationDay.format(ddMmFmt)}",
                        isCustom = editOvulationDate.isNotBlank() || editOvulationSignal.isNotBlank(),
                        expanded = expandedSet["OVULATION"] == true,
                        onToggle = { expandedSet["OVULATION"] = !(expandedSet["OVULATION"] ?: false) }
                    ) {
                        OptionalPhaseDatePicker(
                            label = "Ngày rụng trứng",
                            value = editOvulationDate,
                            defaultDate = prediction.autoOvulationDay,
                            onChange = { editOvulationDate = it }
                        )
                        Text("Dấu hiệu nhận biết (tùy chọn):", fontSize = 11.8.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = editOvulationSignal.isBlank(),
                                onClick = { editOvulationSignal = "" },
                                label = { Text("Không chọn", fontSize = 10.8.sp) }
                            )
                            CycleCalculator.OVULATION_SIGNALS.forEach { (k, label) ->
                                FilterChip(
                                    selected = editOvulationSignal == k,
                                    onClick = { editOvulationSignal = k },
                                    label = { Text(label, fontSize = 10.8.sp) }
                                )
                            }
                        }
                    }

                    // 5. Luteal Phase
                    PhaseAccordionCard(
                        title = "🌙 Giai đoạn hoàng thể",
                        summary = if (editLutealStart.isNotBlank()) "Bắt đầu: $editLutealStart" else "Mặc định: ${prediction.autoLutealStart.format(ddMmFmt)}",
                        isCustom = editLutealStart.isNotBlank(),
                        expanded = expandedSet["LUTEAL"] == true,
                        onToggle = { expandedSet["LUTEAL"] = !(expandedSet["LUTEAL"] ?: false) }
                    ) {
                        OptionalPhaseDatePicker(
                            label = "Ngày bắt đầu hoàng thể",
                            value = editLutealStart,
                            defaultDate = prediction.autoLutealStart,
                            onChange = { editLutealStart = it }
                        )
                    }

                    // 6. PMS Window
                    PhaseAccordionCard(
                        title = "⚡ Tiền kinh nguyệt (PMS)",
                        summary = if (editPmsStart.isNotBlank()) "Bắt đầu: $editPmsStart" else "Mặc định: ${prediction.autoPmsStart.format(ddMmFmt)}",
                        isCustom = editPmsStart.isNotBlank(),
                        expanded = expandedSet["PMS"] == true,
                        onToggle = { expandedSet["PMS"] = !(expandedSet["PMS"] ?: false) }
                    ) {
                        OptionalPhaseDatePicker(
                            label = "Ngày bắt đầu PMS",
                            value = editPmsStart,
                            defaultDate = prediction.autoPmsStart,
                            onChange = { editPmsStart = it }
                        )
                    }

                    // 7. Next Expected Period
                    PhaseAccordionCard(
                        title = "📅 Dự kiến kỳ tới",
                        summary = if (editUpcomingDate.isNotBlank()) "Đã chọn: $editUpcomingDate" else "Mặc định: ${prediction.autoNextPeriodStart.format(ddMmFmt)}",
                        isCustom = editUpcomingDate.isNotBlank(),
                        expanded = expandedSet["UPCOMING"] == true,
                        onToggle = { expandedSet["UPCOMING"] = !(expandedSet["UPCOMING"] ?: false) }
                    ) {
                        OptionalPhaseDatePicker(
                            label = "Ngày dự kiến kỳ tới",
                            value = editUpcomingDate,
                            defaultDate = prediction.autoNextPeriodStart,
                            onChange = { editUpcomingDate = it }
                        )
                    }

                    if (prediction.customPhaseCount > 0) {
                        TextButton(
                            onClick = {
                                actionBusy = true
                                scope.launch {
                                    container.api.performCyclePeriodAction(
                                        action = "reset_phases",
                                        resetUpcoming = true
                                    ).onSuccess { resp ->
                                        applyCycleResponse(resp)
                                        showPhasesDialog = false
                                        statusBannerMsg = "Đã đặt lại tất cả các giai đoạn về mặc định tự động!"
                                    }.onFailure { statusBannerMsg = it.message }
                                    actionBusy = false
                                }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("🔄 Đặt lại tất cả về mặc định tự động", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.danger)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !actionBusy,
                    onClick = {
                        actionBusy = true
                        val nextOverrides = CyclePhaseOverrides(
                            follicularStart = editFollicularStart,
                            fertileStart = editFertileStart,
                            fertileEnd = editFertileEnd,
                            ovulationDate = editOvulationDate,
                            lutealStart = editLutealStart,
                            pmsStart = editPmsStart,
                            currentPhase = editCurrentPhase,
                            menstrualStage = editMenstrualStage,
                            ovulationSignal = editOvulationSignal,
                        )
                        val mappedFlow = if (editMenstrualStage.isNotBlank()) {
                            CycleCalculator.MENSTRUAL_STAGES.firstOrNull { it.first == editMenstrualStage }?.third
                        } else null
                        scope.launch {
                            container.api.performCyclePeriodAction(
                                action = "update_phases",
                                lastPeriodStart = editPeriodStart,
                                lastPeriodEnd = if (editBleedingNow) "" else editPeriodEnd,
                                periodIsActive = editBleedingNow,
                                expectedDate = editUpcomingDate,
                                phaseOverrides = nextOverrides,
                                todayFlowLevel = mappedFlow,
                            ).onSuccess { resp ->
                                if (!editBleedingNow) {
                                    PeriodSelfCareReminder.stopWhenPeriodEnded(context)
                                }
                                applyCycleResponse(resp)
                                showPhasesDialog = false
                                statusBannerMsg = "Đã cập nhật các giai đoạn chu kỳ (mục không chỉnh giữ mặc định)!"
                            }.onFailure { statusBannerMsg = it.message }
                            actionBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Lưu thay đổi", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhasesDialog = false }) { Text("Hủy") }
            }
        )
    }

    // ==================== DIALOG 5: FULL CYCLE SETTINGS (With Irregular Mode & Variation Window!) ====================
    if (canEditCycle && showConfigDialog) {
        var lastStart by remember { mutableStateOf(profile.lastPeriodStart.take(10)) }
        var cycleLen by remember { mutableStateOf(profile.cycleLength.toString()) }
        var periodLen by remember { mutableStateOf(profile.periodLength.toString()) }
        var irregular by remember { mutableStateOf(profile.irregularMode) }
        var variation by remember { mutableStateOf(profile.cycleVariationDays.toString()) }
        var remind by remember { mutableStateOf(profile.partnerReminders) }
        var shareDetails by remember { mutableStateOf(profile.shareSymptoms) }

        AlertDialog(
            onDismissRequest = { showConfigDialog = false },
            title = { Text("Cài đặt chu kỳ", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateStepperRow(
                        label = "Ngày đầu kỳ gần nhất",
                        dateIso = lastStart,
                        onDateChange = { lastStart = it }
                    )
                    OutlinedTextField(
                        value = cycleLen,
                        onValueChange = { cycleLen = it.filter(Char::isDigit).take(2) },
                        label = { Text("Độ dài chu kỳ TB (20–48 ngày, thường 28)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = periodLen,
                        onValueChange = { periodLen = it.filter(Char::isDigit).take(2) },
                        label = { Text("Số ngày hành kinh TB (2–10, thường 5)") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Chu kỳ không đều / dao động", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Tự tính trung bình trượt & khung dự báo ±ngày", fontSize = 11.sp, color = palette.textSecondary)
                        }
                        Switch(checked = irregular, onCheckedChange = { irregular = it })
                    }
                    if (irregular) {
                        OutlinedTextField(
                            value = variation,
                            onValueChange = { variation = it.filter(Char::isDigit).take(2) },
                            label = { Text("Biên độ dao động dự kiến (±1 đến ±10 ngày)") },
                            singleLine = true
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Nhắc tự động cho người yêu", fontSize = 13.sp)
                        Switch(checked = remind, onCheckedChange = { remind = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Chia sẻ triệu chứng & yếu tố", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Tắt nếu chỉ muốn hiện giai đoạn & ngày dự kiến", fontSize = 11.sp, color = palette.textSecondary)
                        }
                        Switch(checked = shareDetails, onCheckedChange = { shareDetails = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.api.saveCycleProfile(
                            lastPeriodStart = lastStart,
                            cycleLength = (cycleLen.toIntOrNull() ?: 28).coerceIn(20, 48),
                            periodLength = (periodLen.toIntOrNull() ?: 5).coerceIn(2, 10),
                            partnerReminders = remind,
                            shareSymptoms = shareDetails,
                            irregularMode = irregular,
                            cycleVariationDays = (variation.toIntOrNull() ?: 3).coerceIn(1, 10),
                        ).onSuccess { resp ->
                            applyCycleResponse(resp)
                            showConfigDialog = false
                            statusBannerMsg = "Đã lưu cài đặt chu kỳ!"
                        }
                    }
                }) { Text("Lưu", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showConfigDialog = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun DateStepperRow(
    label: String,
    dateIso: String,
    onDateChange: (String) -> Unit,
) {
    val palette = LocalHlyPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = {
                val cur = CycleCalculator.parseDate(dateIso)
                onDateChange(cur.minusDays(1).toString())
            },
            modifier = Modifier
                .size(38.dp)
                .background(palette.accent.copy(alpha = 0.12f), CircleShape)
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Lùi 1 ngày", tint = palette.accent, modifier = Modifier.size(18.dp))
        }
        OutlinedTextField(
            value = dateIso,
            onValueChange = onDateChange,
            label = { Text(label, fontSize = 11.5.sp) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = {
                val cur = CycleCalculator.parseDate(dateIso)
                onDateChange(cur.plusDays(1).toString())
            },
            modifier = Modifier
                .size(38.dp)
                .background(palette.accent.copy(alpha = 0.12f), CircleShape)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Tăng 1 ngày", tint = palette.accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PhaseAccordionCard(
    title: String,
    summary: String,
    isCustom: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalHlyPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.45f))
            .border(
                1.dp,
                if (isCustom) palette.accent.copy(alpha = 0.55f) else palette.textSecondary.copy(alpha = 0.16f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                Text(title, fontSize = 12.6.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text(summary, fontSize = 11.sp, color = if (isCustom) palette.accent else palette.textSecondary)
            }
            Box(
                modifier = Modifier
                    .background(
                        if (isCustom) palette.accent.copy(alpha = 0.16f) else palette.textSecondary.copy(alpha = 0.10f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isCustom) "Tự chỉnh" else "Mặc định",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCustom) palette.accent else palette.textSecondary
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun OptionalPhaseDatePicker(
    label: String,
    value: String,
    defaultDate: LocalDate,
    onChange: (String) -> Unit,
) {
    val palette = LocalHlyPalette.current
    if (value.isBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Đang dùng mặc định: $defaultDate",
                fontSize = 11.5.sp,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = { onChange(defaultDate.toString()) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Tự chỉnh", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
            }
        }
    } else {
        DateStepperRow(label = label, dateIso = value, onDateChange = onChange)
        TextButton(
            onClick = { onChange("") },
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
        ) {
            Text("↩ Giữ mặc định ($defaultDate)", fontSize = 11.sp, color = palette.textSecondary)
        }
    }
}

@Composable
private fun StatMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalHlyPalette.current
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.40f), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = palette.accent)
        Text(label, fontSize = 11.sp, color = palette.textSecondary)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(label, fontSize = 10.5.sp, color = LocalHlyPalette.current.textSecondary)
    }
}

@Composable
private fun LegendOutlineDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier
                .size(10.dp)
                .background(color.copy(alpha = 0.18f), CircleShape)
                .border(1.3.dp, color, CircleShape)
        )
        Text(label, fontSize = 10.5.sp, color = LocalHlyPalette.current.textSecondary)
    }
}
