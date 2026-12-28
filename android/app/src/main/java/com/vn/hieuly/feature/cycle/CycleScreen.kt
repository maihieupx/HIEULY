package com.vn.hieuly.feature.cycle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

    var profileState by remember {
        mutableStateOf<CycleProfile?>(container.cachedCycleProfile)
    }
    var initialLoading by remember { mutableStateOf(profileState == null && !container.cachedCycleLoaded) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var logs by remember { mutableStateOf(container.cachedCycleLogs) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var inspectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var savedMsg by remember { mutableStateOf<String?>(null) }
    var careMsg by remember { mutableStateOf<String?>(null) }
    var aiDraft by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    val aiMessages = remember { mutableStateListOf<Pair<Boolean, String>>() }
    val checklistState = remember { mutableStateMapOf<String, Boolean>() }

    val selectedSymptoms = remember { mutableStateListOf<String>() }
    val symptomOptions = listOf("Đau bụng", "Mệt mỏi", "Đau đầu", "Thèm đồ ngọt", "Nhạy cảm", "Căng ngực", "Khó ngủ", "Chóng mặt")
    val partnerNick = couple.partnerCoupleNickname(user.id)
    val canEditCycle = user.isFemale

    fun refreshCycle() {
        scope.launch {
            container.api.getCycle().onSuccess { resp ->
                resp.profile?.let {
                    profileState = it
                    container.cachedCycleProfile = it
                    container.sessionStore.saveCycleProfile(it)
                }
                logs = resp.logs
                container.cachedCycleLogs = resp.logs
                container.cachedCycleLoaded = true
                initialLoading = false
            }.onFailure {
                initialLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { refreshCycle() }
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
        lastPeriodStart = LocalDate.now().minusDays(12).toString(),
        cycleLength = 28,
        periodLength = 5,
        lutealLength = 14,
        partnerReminders = true,
        shareSymptoms = true
    )

    val prediction = remember(profile) { CycleCalculator.predict(profile) }
    val phaseColor = Color(prediction.phase.colorHex)
    val logsByDate = remember(logs) { logs.groupBy { it.logDate } }
    val topSymptoms = remember(logs) {
        logs.flatMap { it.symptoms }
            .filter { !it.startsWith("Đau ") || it == "Đau bụng" || it == "Đau đầu" }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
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

        // 1. Cycle Ring Card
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
                            text = if (prediction.isLate) "Trễ dự kiến ${prediction.lateDays} ngày" else "Còn ${prediction.daysUntilNextPeriod} ngày tới kỳ",
                            fontSize = 12.5.sp,
                            color = if (prediction.isLate) Color(0xFFF59E0B) else palette.textSecondary,
                            fontWeight = if (prediction.isLate) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (prediction.isLate) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFFF59E0B).copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                        Text("Kỳ kinh đang trễ khoảng ${prediction.lateDays} ngày", fontSize = 12.sp, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = "Kỳ tiếp theo dự kiến: ${prediction.nextPeriodStart} • Rụng trứng: ${prediction.ovulationDay}",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 2. Quick Care 1-tap buttons (especially for male partner, visible to send warmth anytime)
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
                            text = if (canEditCycle) "Lời khuyên hôm nay dành cho bạn" else "Lời nhắc dành cho bạn",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (canEditCycle) prediction.dailyTipForHer else prediction.partnerCareTip,
                            fontSize = 12.5.sp,
                            color = palette.textSecondary
                        )
                    }
                }
                if (!canEditCycle) {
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
        }

        // 3. Phase Care Guide & AI Cycle Assistant (ONLY visible for male partner!)
        if (!canEditCycle) {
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

                // Embedded AI Cycle Care Chat (analyzes partner's real cycle & symptoms!)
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
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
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
        } // end male-only Care Guide + AI assistant

        // 4. Interactive Monthly Calendar (Tap any day to log / view details!)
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tháng ${month.monthValue}, ${month.year}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                        Text(
                            text = if (canEditCycle) "Chạm vào từng ngày để ghi chi tiết" else "Chạm vào từng ngày để xem",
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
                                val hasLog = logsByDate[date.toString()]?.isNotEmpty() == true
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
                                            if (date == today) Modifier.border(1.5.dp, palette.accent, CircleShape) else Modifier
                                        )
                                        .clickable { inspectedDate = date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = idx.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (date == today || kind != CycleDayKind.NORMAL) FontWeight.Bold else FontWeight.Normal,
                                            color = fg
                                        )
                                        if (hasLog) {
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

        // 5. Cycle Stats & Insights
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Thống kê & phân tích chu kỳ", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("Chu kỳ TB", "${profile.cycleLength} ngày", Modifier.weight(1f))
                    StatMiniBox("Hành kinh", "${profile.periodLength} ngày", Modifier.weight(1f))
                    StatMiniBox("Đã ghi", "${logs.size} lần", Modifier.weight(1f))
                }
                if (topSymptoms.isNotEmpty() && (canEditCycle || profile.shareSymptoms)) {
                    Text("Triệu chứng hay gặp nhất:", fontSize = 12.sp, color = palette.textSecondary)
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

        // 6. Quick Today Symptom Logger (Female only)
        if (canEditCycle) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 24.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ghi nhận nhanh triệu chứng hôm nay", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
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
        }

        // 7. Symptom History (Respects Clue-Connect privacy setting!)
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (canEditCycle) "Lịch sử triệu chứng đã ghi" else "Triệu chứng gần đây của $partnerNick",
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
                            text = "Chế độ chỉ xem — chỉ bạn nữ mới có thể nhập dữ liệu ngày đến tháng và triệu chứng.",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    if (logs.isEmpty()) {
                        Text("Chưa có triệu chứng nào được ghi nhận.", fontSize = 13.sp, color = palette.textSecondary)
                    } else {
                        logs.take(12).forEach { log ->
                            val flowLabel = when (log.flowLevel) {
                                1 -> "Ít"
                                2 -> "Vừa"
                                3 -> "Nhiều"
                                4 -> "Rất nhiều"
                                else -> ""
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.36f), RoundedCornerShape(16.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(log.logDate, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.accent)
                                    if (flowLabel.isNotBlank()) {
                                        Text("Lượng kinh: $flowLabel", fontSize = 11.sp, color = Color(0xFFF43F5E), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (log.symptoms.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        log.symptoms.forEach { sym ->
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

    // Per-day Detail & Log Dialog
    inspectedDate?.let { d ->
        val dayLogs = logsByDate[d.toString()].orEmpty()
        var flow by remember(d) { mutableIntStateOf(dayLogs.firstOrNull()?.flowLevel ?: 0) }
        var painLevel by remember(d) { mutableIntStateOf(0) }
        val daySymptoms = remember(d) { mutableStateListOf<String>().apply { dayLogs.firstOrNull()?.symptoms?.let(::addAll) } }
        var note by remember(d) { mutableStateOf(dayLogs.firstOrNull()?.note.orEmpty()) }

        AlertDialog(
            onDismissRequest = { inspectedDate = null },
            title = { Text("Ngày $d", fontWeight = FontWeight.Bold) },
            text = {
                if (!canEditCycle) {
                    if (!profile.shareSymptoms) {
                        Text("$partnerNick đang bật chế độ riêng tư cho triệu chứng chi tiết ngày này.")
                    } else if (dayLogs.isEmpty()) {
                        Text("Chưa có dữ liệu ghi nhận trong ngày này.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dayLogs.forEach { log ->
                                Text("• Lượng kinh: ${log.flowLevel}/4", fontSize = 13.sp)
                                if (log.symptoms.isNotEmpty()) Text("Triệu chứng: ${log.symptoms.joinToString(", ")}", fontSize = 13.sp)
                                if (log.note.isNotBlank()) Text("Ghi chú: ${log.note}", fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Lượng kinh (0 – 4):", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Không", 1 to "Ít", 2 to "Vừa", 3 to "Nhiều", 4 to "Rất nhiều").forEach { (lv, lbl) ->
                                FilterChip(selected = flow == lv, onClick = { flow = lv }, label = { Text(lbl, fontSize = 11.sp) })
                            }
                        }
                        Text("Mức đau bụng (0 – 3):", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Không đau", 1 to "Nhẹ", 2 to "Vừa", 3 to "Nhiều").forEach { (lv, lbl) ->
                                FilterChip(selected = painLevel == lv, onClick = { painLevel = lv }, label = { Text(lbl, fontSize = 11.sp) })
                            }
                        }
                        Text("Triệu chứng & tâm trạng:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            symptomOptions.forEach { s ->
                                val active = s in daySymptoms
                                FilterChip(
                                    selected = active,
                                    onClick = { if (active) daySymptoms.remove(s) else daySymptoms.add(s) },
                                    label = { Text(s, fontSize = 11.sp) }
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
                        val finalSymptoms = daySymptoms.toMutableList()
                        if (painLevel > 0) finalSymptoms.add("Đau bụng mức $painLevel/3")
                        scope.launch {
                            container.api.addCycleLog(d.toString(), flow, finalSymptoms.distinct(), note.trim())
                                .onSuccess {
                                    savedMsg = "Đã lưu chi tiết ngày $d!"
                                    inspectedDate = null
                                    refreshCycle()
                                }
                                .onFailure { savedMsg = it.message }
                        }
                    }) { Text("Lưu") }
                } else {
                    TextButton(onClick = { inspectedDate = null }) { Text("Đóng") }
                }
            },
            dismissButton = if (canEditCycle) {
                { TextButton(onClick = { inspectedDate = null }) { Text("Hủy") } }
            } else null
        )
    }

    // Cycle Config Dialog (with Clue-Connect privacy toggle!)
    if (canEditCycle && showConfigDialog) {
        var lastStart by remember { mutableStateOf(profile.lastPeriodStart) }
        var cycleLen by remember { mutableStateOf(profile.cycleLength.toString()) }
        var periodLen by remember { mutableStateOf(profile.periodLength.toString()) }
        var remind by remember { mutableStateOf(profile.partnerReminders) }
        var shareDetails by remember { mutableStateOf(profile.shareSymptoms) }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Chia sẻ triệu chứng chi tiết", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                            cycleLength = cycleLen.toIntOrNull() ?: 28,
                            periodLength = periodLen.toIntOrNull() ?: 5,
                            partnerReminders = remind,
                            shareSymptoms = shareDetails
                        ).onSuccess { saved ->
                            profileState = saved
                            container.cachedCycleProfile = saved
                            container.sessionStore.saveCycleProfile(saved)
                            container.appScope.launch {
                                com.vn.hieuly.feature.extras.WidgetStore.refreshCycleWidgetOnly(context)
                            }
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
        Text(label, fontSize = 11.sp, color = LocalHlyPalette.current.textSecondary)
    }
}
