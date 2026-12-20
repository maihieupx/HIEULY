package com.vn.hieuly.feature.cycle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.cycle.CycleDayKind
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.CycleLog
import com.vn.hieuly.core.model.CycleProfile
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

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

    var profile by remember {
        mutableStateOf(
            CycleProfile(
                coupleId = couple.id,
                trackerUserId = user.id,
                lastPeriodStart = LocalDate.now().minusDays(12).toString(),
                cycleLength = 28,
                periodLength = 5,
                lutealLength = 14,
                partnerReminders = true
            )
        )
    }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var logs by remember { mutableStateOf<List<CycleLog>>(emptyList()) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var savedMsg by remember { mutableStateOf<String?>(null) }
    val selectedSymptoms = remember { mutableStateListOf<String>() }
    val symptomOptions = listOf("Đau bụng", "Mệt mỏi", "Đau đầu", "Thèm đồ ngọt", "Nhạy cảm", "Căng ngực", "Khó ngủ")
    val partnerNick = couple.partnerCoupleNickname(user.id)
    val canEditCycle = user.isFemale

    fun refreshCycle() {
        scope.launch {
            container.api.getCycle().onSuccess { resp ->
                resp.profile?.let {
                    profile = it
                    container.sessionStore.saveCycleProfile(it)
                }
                logs = resp.logs
            }
        }
    }

    LaunchedEffect(Unit) { refreshCycle() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "cycle_updated") refreshCycle()
        }
    }

    val prediction = remember(profile) { CycleCalculator.predict(profile) }
    val phaseColor = Color(prediction.phase.colorHex)

    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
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

        // Flo-style Cycle Ring Card
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 28.dp,
            tintAlpha = 0.72f,
            useShader = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 16.dp.toPx()
                        drawArc(
                            color = phaseColor.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(strokeW, cap = StrokeCap.Round)
                        )
                        val progress = (prediction.currentDayOfCycle.toFloat() / profile.cycleLength.coerceAtLeast(21)).coerceIn(0f, 1f)
                        drawArc(
                            color = phaseColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(prediction.phase.titleVi, fontSize = 12.sp, color = phaseColor, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Ngày ${prediction.currentDayOfCycle}",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Còn ${prediction.daysUntilNextPeriod} ngày tới kỳ",
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Kỳ tiếp theo dự kiến: ${prediction.nextPeriodStart}  •  Rụng trứng: ${prediction.ovulationDay}",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Partner Care Reminder Card
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 22.dp,
            tintAlpha = 0.72f
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(Color(0xFFF43F5E).copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFF43F5E))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lời nhắc dành cho người yêu", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(prediction.partnerCareTip, fontSize = 13.sp, color = palette.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Interactive Monthly Calendar
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.74f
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
                    Text("Tháng ${month.monthValue}, ${month.year}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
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

                val firstDayOffset = (month.atDay(1).dayOfWeek.value - 1)
                val totalCells = firstDayOffset + month.lengthOfMonth()
                val rows = (totalCells + 6) / 7
                val today = LocalDate.now()

                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..6) {
                            val idx = r * 7 + c - firstDayOffset + 1
                            if (idx !in 1..month.lengthOfMonth()) {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val date = month.atDay(idx)
                                val kind = CycleCalculator.dayKind(date, profile)
                                val bg = when (kind) {
                                    CycleDayKind.ACTUAL_PERIOD -> Color(0xFFF43F5E)
                                    CycleDayKind.PREDICTED_PERIOD -> Color(0xFFF43F5E).copy(alpha = 0.25f)
                                    CycleDayKind.OVULATION -> Color(0xFF06B6D4)
                                    CycleDayKind.FERTILE -> Color(0xFF10B981).copy(alpha = 0.24f)
                                    CycleDayKind.NORMAL -> Color.Transparent
                                }
                                val fg = when (kind) {
                                    CycleDayKind.ACTUAL_PERIOD, CycleDayKind.OVULATION -> Color.White
                                    else -> palette.textPrimary
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .background(bg, CircleShape)
                                        .then(
                                            if (date == today) Modifier.background(palette.accent.copy(alpha = 0.18f), CircleShape) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = idx.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = if (date == today || kind != CycleDayKind.NORMAL) FontWeight.Bold else FontWeight.Normal,
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot(Color(0xFFF43F5E), "Kỳ kinh")
                    LegendDot(Color(0xFF10B981), "Dễ thụ thai")
                    LegendDot(Color(0xFF06B6D4), "Rụng trứng")
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Female-only symptom logger OR Male/unset read-only viewer
        if (canEditCycle) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 24.dp,
                tintAlpha = 0.72f
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ghi nhận triệu chứng hôm nay", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        symptomOptions.forEach { s ->
                            val active = s in selectedSymptoms
                            FilterChip(
                                selected = active,
                                onClick = { if (active) selectedSymptoms.remove(s) else selectedSymptoms.add(s) },
                                label = { Text(s, fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                container.api.addCycleLog(LocalDate.now().toString(), 2, selectedSymptoms.toList(), "")
                                    .onSuccess {
                                        savedMsg = "Đã lưu triệu chứng hôm nay!"
                                        selectedSymptoms.clear()
                                        refreshCycle()
                                    }
                                    .onFailure { savedMsg = it.message }
                            }
                        },
                        enabled = selectedSymptoms.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text("Lưu triệu chứng", fontWeight = FontWeight.Bold)
                    }
                    if (savedMsg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(savedMsg!!, fontSize = 12.sp, color = palette.accent)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Shared read-only symptom history (visible to both partners)
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.72f
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (canEditCycle) "Lịch sử triệu chứng đã ghi" else "Triệu chứng gần đây của $partnerNick",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.textPrimary
                )
                if (!canEditCycle) {
                    Text(
                        text = if (user.gender.isBlank()) {
                            "Chế độ chỉ xem — bạn hãy chọn Giới tính trong Cài đặt (chỉ bạn nữ mới nhập ngày đến tháng & triệu chứng)."
                        } else {
                            "Chế độ chỉ xem — chỉ bạn nữ mới có thể nhập dữ liệu ngày đến tháng và triệu chứng."
                        },
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                if (logs.isEmpty()) {
                    Text("Chưa có triệu chứng nào được ghi nhận.", fontSize = 13.sp, color = palette.textSecondary)
                } else {
                    logs.take(10).forEach { log ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(log.logDate, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.accent)
                                if (log.symptoms.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        log.symptoms.forEach { sym ->
                                            Box(
                                                modifier = Modifier
                                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.42f), RoundedCornerShape(12.dp))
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

    if (canEditCycle && showConfigDialog) {
        var lastStart by remember { mutableStateOf(profile.lastPeriodStart) }
        var cycleLen by remember { mutableStateOf(profile.cycleLength.toString()) }
        var periodLen by remember { mutableStateOf(profile.periodLength.toString()) }
        var remind by remember { mutableStateOf(profile.partnerReminders) }

        AlertDialog(
            onDismissRequest = { showConfigDialog = false },
            title = { Text("Cài đặt chu kỳ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lastStart, onValueChange = { lastStart = it }, label = { Text("Ngày đầu kỳ gần nhất (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = cycleLen, onValueChange = { cycleLen = it.filter(Char::isDigit) }, label = { Text("Độ dài chu kỳ (ngày, thường 28)") }, singleLine = true)
                    OutlinedTextField(value = periodLen, onValueChange = { periodLen = it.filter(Char::isDigit) }, label = { Text("Số ngày hành kinh (thường 5)") }, singleLine = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Nhắc tự động cho người yêu", fontSize = 13.sp)
                        Switch(checked = remind, onCheckedChange = { remind = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.api.saveCycleProfile(
                            lastPeriodStart = lastStart,
                            cycleLength = cycleLen.toIntOrNull() ?: 28,
                            periodLength = periodLen.toIntOrNull() ?: 5,
                            partnerReminders = remind
                        ).onSuccess { saved ->
                            profile = saved
                            container.sessionStore.saveCycleProfile(saved)
                            showConfigDialog = false
                            savedMsg = "Đã cập nhật lịch chu kỳ!"
                        }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showConfigDialog = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(label, fontSize = 11.sp, color = LocalHlyPalette.current.textSecondary)
    }
}
